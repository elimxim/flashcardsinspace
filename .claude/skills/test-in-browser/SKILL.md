---
name: test-in-browser
description: Tests changes in the running Flashcards in Space app - drives the UI in Chrome and checks the result in the dev PostgreSQL database. Use when the user asks to test, try out or verify changes, a feature or a fix ("test it", "test this functionality", "check it in the app", "does it work?"). Not for writing or running unit tests only.
---

# Test changes in the browser and the database

Prove that a change works in the real app: do what a user would do, then compare the requests and the stored rows with what should have happened. A screen that looks right is not proof.

## Rules

- **Restart the backend and the frontend dev server only through IntelliJ IDEA**, as described in step 2, so that they stay in the user's IDE. Never start them from the shell.
- **Change only the flashcard set "Claude Playground".** Create it if it doesn't exist. Check the set name on screen before every action that writes.
- **The database is read-only for you.** Change data through the UI or the API, never with SQL.
- Never print or type passwords, tokens or cookies. If the app isn't logged in, ask the user to log in.
- Delete nothing without the user's yes, the playground set included.

## 1. Plan

Read the diff and list what to check: the main path, the edge cases of this change, and what must **not** change. For each, note the expected UI, requests and rows. Include combinations with neighbouring features on the same data and the same day: that is where bugs hide.

## 2. Check that the app runs the current code

```bash
curl -s localhost:5174/actuator/health   # UP: both servers run
ps -o lstart= -p "$(lsof -ti tcp:8442 -sTCP:LISTEN)"   # when the backend started
```

- **Frontend not running, or started before the last change of `frontend/package-lock.json`:** restart it.
- **Backend older than the last backend change** (compare with the modification times of the changed files), or not running: restart it. The frontend picks up code edits itself.
- **New Liquibase changeset** that isn't in `databasechangelog` yet: it will change the dev database for good, so ask the user before the restart.

To restart the backend (run configuration `App`):

1. If it runs, stop the process on port 8442 with a plain `kill <pid>`, never `-9`, and wait until it has ended. Check first that IDEA started it: its parent process is `idea`.
2. Start it with the tool `mcp__idea__execute_run_configuration` (`configurationName: App`, `waitForExit: false`). IDEA asks the user to click **Allow**, so say so before the call.
3. Wait until the health check returns `UP`, and look for errors in `logs/app.log`.

To restart the frontend dev server (port 5174):

1. If it runs, check that one of its parent processes is `idea`, then stop it with `kill -INT <pid>`.
2. Start it with the tool `mcp__idea__execute_terminal_command` (`command: cd <repo>/frontend && npm run dev`, `executeInShell: true`, `timeout: 15000`). The call reports a timeout, but the server keeps running.

Without the `idea` tools (IDEA's MCP server is off, or the session started before it was added), ask the user to restart them and end your turn.

## 3. Record the starting point

Save the rows you'll compare with, and the highest `review_session` id if reviews are involved:

```bash
.claude/skills/test-in-browser/scripts/db.sh "select id, name from flashcard_set order by id"
.claude/skills/test-in-browser/scripts/db.sh "select id, front_side, stage, times_reviewed, times_attempted, last_review_date, review_history from flashcard where flashcard_set_id = <id> order by id"
```

Tables are in the schema `public`. For columns: `db.sh "\d flashcard"`.

## 4. Drive the UI

Load the `claude-in-chrome` skill and its tools, then open `http://localhost:5174/control-panel` in your own tab.

- **Selected set:** it's kept in a cookie shared with the user's tabs on localhost, so another set may be open, and it may change between runs. Note which one was selected, and select it again at the end.
- **Batch** predictable steps with `browser_batch`. Take a screenshot before clicking by coordinates, and after each important step.
- **Reviews:** the arrow keys answer. In Lightspeed and quizzes, ← is "Don't know" and → "Know"; in the other reviews, ← is Prev and → Next. Esc opens the summary, and Esc there leaves. Wait about 600 ms between answers, as the deck ignores input during a swipe. Reviews save in the background about every 2 seconds.
- **Hold buttons** ("Move back", "Remove") need `mousedown`, a wait a bit longer than the button's `hold-time` in the code (1 to 4 s), then `mouseup`.
- **Test data:** create sets and flashcards through the UI when that is what you test, otherwise with `fetch` in the page, which uses its login. New flashcards always start in the Waiting Room.
- **Next day:** `POST /api/flashcard-sets/<id>/chrono/sync/next` moves a set one day ahead (admins only). Use it only on the playground set. It's the way to check due dates and `lastReviewDate`, which look the same within one day.

Record the requests with `javascript_tool`. Run it again after every page load, as a reload removes it:

```js
window.__rec = []
const open = XMLHttpRequest.prototype.open, send = XMLHttpRequest.prototype.send
XMLHttpRequest.prototype.open = function (m, u, ...r) { this.__m = m.toUpperCase(); this.__u = u; return open.call(this, m, u, ...r) }
XMLHttpRequest.prototype.send = function (b) {
  if (this.__m !== 'GET' && !this.__u.includes('/auth/')) {
    const e = { m: this.__m, u: this.__u.split('?')[0], body: typeof b === 'string' ? b.slice(0, 500) : undefined }
    window.__rec.push(e)
    this.addEventListener('loadend', () => { e.status = this.status })
  }
  return send.call(this, b)
}
```

Read it with `JSON.stringify(window.__rec.splice(0))`. To test failures or slow saves, make this wrapper fail or delay the matching request.

## 5. Check the database

After every scenario, query the same rows and compare **every** row with the plan, including the ones that shouldn't have changed. Also check that nothing was written to other sets, and look for errors in `logs/app.log` and the browser console.

## 6. If something is wrong

1. Find the cause in the code; don't retry until it passes.
2. If the bug is in the change being tested, write a failing test, fix it in the simplest way, run the tests, restart the backend if it changed, and repeat the scenario. If it's older or the fix is a design choice, report it and ask.
3. Re-read files before editing: the user edits and commits in parallel.

## 7. Clean up and report

Select the user's set again and close your tab.

Report briefly:
- whether it works, with any bug first, explained with a concrete example
- a table: what you did, and the result
- what you didn't test, and anything done with simulated input or through the API
- what is left in the playground set (flashcards added, days moved ahead)
