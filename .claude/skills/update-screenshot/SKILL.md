---
name: update-screenshot
description: Retakes the website's public screenshot (src/main/vue/public/screenshot.png) - the control panel filled with made-up demo data. Use when the user asks to update, retake, refresh or change the screenshot, or the set names and numbers shown on it. Not for screenshots taken while testing.
---

# Update the website screenshot

`src/main/vue/public/screenshot.png` shows the control panel with the learning stages expanded. Only the structured data for search engines in `src/main/vue/index.html` links to it, so keep the file name.

`scripts/screenshot.mjs` opens the dev site in a separate headless Chrome with an empty profile and answers every backend request with `scripts/demo-data.mjs`. Nothing is read from or written to the database, and the user's login and selected set stay as they are.

## Rules

- **Only made-up data.** The picture is public: no real sets, names or emails. So don't take it with the Claude in Chrome tools, which use the user's own login.
- **Never start, stop or restart the Vite dev server** (port 5174). If it's down, ask the user to start it. The backend isn't needed.
- **Keep what the user likes**, unless they ask to change it: the 42-day streak and the funny set names, "Kanji, Send Help" included.
- Don't stage or commit the file.

## Steps

1. If the user wants other names or numbers, edit `scripts/demo-data.mjs`.
2. Take the picture into the scratchpad, not over the old one:
   ```bash
   node .claude/skills/update-screenshot/scripts/screenshot.mjs <scratchpad>/screenshot.png
   ```
   It needs macOS with Chrome and Node 22+, and takes about 10 seconds.
3. Fix everything it lists under `problems`, and run it again.
4. **Look at the picture** with Read, next to the current one. Check that nothing is cut off, empty, still loading or covered by a toast, and that no set name is shortened.
5. Copy it over `src/main/vue/public/screenshot.png`.
6. Tell the user what changed on it, and that the file isn't staged.

If the user only asks for ideas, suggest them and wait for their choice.

## Demo data

The numbers have to fit together, because people who know the app will notice:

- **The open set is the first one in `sets`.** Its count is the number of flashcards in `flashcardGroups`; the other sets only show the count they are given. The sidebar sorts sets by name.
- **Set names** fit on one line up to about 19 characters. Six sets fill the sidebar.
- **Today's stages follow from `DAY`** by the rules of `LightspeedSchedule.kt`, copied in `stagesOn`. A day reviews stage 1 and at most one other stage: 4 and 1 on day 100. If the schedule changes in the backend, change the copy.
- **A flashcard counts for today** only if its stage is on today's list and it has rested long enough (`minDaysInStage` in `flashcard-due.ts`). That is why stage 4 has two groups: one is due, the other was reviewed 2 days ago.
- **Attempted** are stage 1 flashcards reviewed today, so today has to be `IN_PROGRESS`.
- **The streak** needs a missed day right before it, which `chronodays` adds.
- **Time of day:** the browser gets a timezone where it's morning. In the last 6 hours before midnight the calendar shows a red "Don't forget to do your review" badge.

## When something breaks

- **`no demo answer: GET /api/...`**: the page calls a new endpoint. Add it to `answers` in `demo-data.mjs`, in the shape of the frontend type it's loaded into, or `null` for an empty 204 answer.
- **`not found: .some-class`**: the component was renamed or moved. Update the selectors at the top of `screenshot.mjs`.
- **`Outer Space is cut off`**: the page got taller. Raise `HEIGHT` to the value it prints. The picture is twice the page size (1280×740 gives 2560×1480).
- **A redirect to login**: the shape of `/users/me` changed, or the login check in `router/index.ts` did.
