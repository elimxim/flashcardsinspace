# End-to-end tests

Playwright (TypeScript) drives the whole app in Chromium: the real frontend, backend and PostgreSQL. `playwright.config.ts` starts the app from `app/`: the released one with its own database on port 8450 and a `Mailbox` that takes the emails instead of Brevo. It needs Docker, and the dev app isn't touched.

- `SPECS.md` — every scenario, and which test covers it
- `tests/features/<feature>/<spec>.spec.ts` — the tests, named as the Feature and Spec columns of `SPECS.md`. Features are named as in `frontend/src/features`, plus `shared` for what spans the whole app. The calendar is a widget, so it's in `control-panel/widgets`. A spec like "Lightspeed: answers" is in a subfolder: `review/lightspeed/answers.spec.ts`
- `tests/helpers/` — what they share
- `app/` — the app under test, with `E2eController`

## Commands

```bash
./gradlew :e2e:playwright   # everything, from the root

# from e2e/
npm test                    # the same; add -- -g "part of a name" for one test, -- --headed to watch it
npm run ui                  # UI mode, for writing tests
npm run report              # the last run, with traces of failed tests
npx playwright test         # without building the app: only when nothing but the tests changed
npm run lint && npm run type-check
```

CI splits the tests evenly over several machines (`-Pshard=1/4`, the `e2e-tests` job in `pr-guard.yml`). If some fail, the summary page of the run links to the merged report, and to a zip that has the traces too.

## Rules

1. **Prepare with shortcuts**: `createSet` and the app's API. What the API can't do (get an emailed code, let days pass, put flashcards into a stage) goes through `E2eController`, called from `helpers/e2e-api.ts`. It only prepares, never checks. It has no login check, so keep it out of `src/main`.
2. **Act only through the UI**: click, type, swipe, press keys.
3. **Check what the user sees**, and again after a reload if something was saved. Never read the database, the stores or the API to check.
4. **Find elements by role and accessible name**, never by CSS class. If one has no name, give it one in the frontend.
5. **Import `test` from `helpers/test.ts`.** It starts logged in as the well-known user of the parallel worker, without flashcard sets, so tests run in any order. Only the specs in `tests/features/auth` sign up, log in, log out or reset a password: they use `visitorTest` and a new email each.
6. **Every test fails on an unexpected error**: a console error, an uncaught exception or a 5xx. If the scenario causes one, list a part of its text with `test.use({ allowedErrors: ['status of 409'] })` for that test only.
7. **Fake the network only for failures.**
8. **Never wait for a fixed time.** Expect the text or button that appears. For a saved answer that shows nothing, wait for its response.
9. **Share helpers**: what a second spec needs moves to `helpers/`, into the file of its screen.

Not covered here, as unit and integration tests do it faster: every wrong value of every field, access to other users' data, simultaneous requests, the formula of the Lightspeed Schedule, the look of emails and animations.

Screens: desktop 1280 × 720, phone 390 × 844 with touch. Layout scenarios also run on a tablet (820 × 1180) and the smallest phone (360 × 640).

## Good to know

- The launch day has no review: `createSet` launches today, and `openLater` opens the set on the next day.
- The review order is random, so `answer` takes all front sides and finds the one that is shown.
- Opening a set on a day with nothing due completes that day.
- A spec that records needs `test.use(FAKE_MICROPHONE)` at its top. `expectPlaying` tells the voices apart by their length, so give two voices different ones.
- "Don't know" always sends a flashcard back to S1, and from S3 on it rests for some days before it is due again.

## Cover a spec

One spec at a time, in the order of `SPECS.md`:

1. **Double check** the spec first: read its components and server rules, and try the unclear cases in the app. Add the scenarios that are missing, corner cases included.
2. **Write the tests and fix the bugs** they find.
3. **Triple check** that the spec is covered enough, as writing the tests may reveal more. Close the gaps.
4. **Report** the covered spec with every fixed bug, and stop there.

## Add a test

1. Find the scenario in `SPECS.md`, or add a row for it. One test may cover several rows.
2. Read the component for names, hold times and texts, and `helpers/` for helpers that exist.
3. Name the test `should …`, by what the user gets.
4. Break the expectation once and see the test fail, as a loose check passes with anything.
5. Run it with `--repeat-each=5`, then everything, lint and types.
6. In the row, set ✅ and the exact test name as code. Number the rows again if you added or removed one.

## Change and fix

- **The UI changed on purpose**: change the helper or the test, and the row in `SPECS.md` if the scenario is different now. Renaming or removing a test changes its row too.
- **A test fails**: open its trace (`npm run report`) and the app log (`build/logs`) first. If the app is wrong, fix the app, never the expectation.
- **It fails only sometimes**: find what it doesn't wait for. No retries, longer timeouts or pauses to hide it.
