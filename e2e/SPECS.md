# End-to-end specs

✅ has a test, ⬜ doesn't have one yet, 📱 also runs on a phone screen with touch. **Feature** is a folder in `frontend/src/features`, or Shared for what spans the whole app. How to write the tests: [CLAUDE.md](CLAUDE.md).

| Done | Feature | Area | Scenario | Phone | Spec | Test |
|:---:|---|---|---|:---:|---|---|
| ✅ | Auth | Sign up | Sign up, enter the emailed code, and land on the user page as a verified user |  | [sign-up](tests/features/auth/sign-up.spec.ts) | should sign up with the emailed code |
| ✅ | Auth | Sign up | Spaces around the name and the email and capital letters in the email are not saved |  | [sign-up](tests/features/auth/sign-up.spec.ts) | should save the name and the email without spaces and capital letters |
| ✅ | Auth | Sign up | An empty form marks every field and sends nothing; a mark disappears once its field is filled |  | [sign-up](tests/features/auth/sign-up.spec.ts) | should mark every empty field and send nothing |
| ✅ | Auth | Sign up | A name with other symbols or too long, a wrong email format, a short, long or non-English password and a wrong confirmation each show their message, until the field is changed |  | [sign-up](tests/features/auth/sign-up.spec.ts) | should explain every wrong value until it is changed |
| ✅ | Auth | Sign up | A password changed after its confirmation is noticed |  | [sign-up](tests/features/auth/sign-up.spec.ts) | should notice that the password was changed after its confirmation |
| ✅ | Auth | Sign up | Both passwords can be shown and hidden separately |  | [sign-up](tests/features/auth/sign-up.spec.ts) | should show and hide the password |
| ✅ | Auth | Sign up | The language is found by typing a part of its name, and an unknown one says so |  | [sign-up](tests/features/auth/sign-up.spec.ts) | should find the language by a part of its name |
| ✅ | Auth | Sign up | The language is picked with the keyboard, and Enter there does not send the form |  | [sign-up](tests/features/auth/sign-up.spec.ts) | should pick the language with the keyboard |
| ✅ | Auth | Sign up | Closing the language list with Escape or a click elsewhere keeps the chosen language |  | [sign-up](tests/features/auth/sign-up.spec.ts) | should keep the chosen language when the list is closed |
| ✅ | Auth | Sign up | A double click signs up once |  | [sign-up](tests/features/auth/sign-up.spec.ts) | should sign up once on a double click |
| ✅ | Auth | Sign up | Enter sends the form, and only once when it is pressed twice |  | [sign-up](tests/features/auth/sign-up.spec.ts) | should sign up with Enter, and once when it is pressed twice |
| ✅ | Auth | Sign up | An email that is already taken shows an error, the form keeps its values, and another email works |  | [sign-up](tests/features/auth/sign-up.spec.ts) | should refuse a taken email and keep the form |
| ✅ | Auth | Sign up | Without connection it shows an error, the form keeps its values, and it works once the connection is back |  | [sign-up](tests/features/auth/sign-up.spec.ts) | should keep the form without connection and sign up when it is back |
| ✅ | Auth | Sign up | If the languages cannot be loaded, an error says so |  | [sign-up](tests/features/auth/sign-up.spec.ts) | should tell that the languages could not be loaded |
| ✅ | Auth | Sign up | The Back button after the sign-up leads to the code page, not to the form |  | [sign-up](tests/features/auth/sign-up.spec.ts) | should not return to the form with the Back button |
| ✅ | Auth | Sign up | The link leads to the login page |  | [sign-up](tests/features/auth/sign-up.spec.ts) | should lead to the login page |
| ⬜ | Auth | Verification code | A wrong code uses up one of the three attempts, and the right one still works after it |  |  |  |
| ⬜ | Auth | Verification code | Three wrong codes lock the keypad, and a new code unlocks it |  |  |  |
| ⬜ | Auth | Verification code | An expired code is refused, and a new one works |  |  |  |
| ⬜ | Auth | Verification code | After a resend, the old code no longer works |  |  |  |
| ⬜ | Auth | Verification code | C clears the digits typed so far |  |  |  |
| ⬜ | Auth | Verification code | Too many codes per hour lock the resend |  |  |  |
| ⬜ | Auth | Verification code | Change the email: the code goes to the new address, and that address logs in |  |  |  |
| ⬜ | Auth | Verification code | The same email and a taken email are refused, and Cancel returns to the code |  |  |  |
| ⬜ | Auth | Verification code | A reload keeps the used attempts |  |  |  |
| ⬜ | Auth | Verification code | An unverified user who opens the control panel is sent to the code page |  |  |  |
| ⬜ | Auth | Verification code | Log out from the code page, log in again, and finish the verification |  |  |  |
| ⬜ | Auth | Log in | Log in and land on the control panel |  |  |  |
| ⬜ | Auth | Log in | A wrong password and an unknown email show the same error |  |  |  |
| ⬜ | Auth | Log in | The email works in capital letters |  |  |  |
| ⬜ | Auth | Log in | The login survives a reload and a new tab |  |  |  |
| ⬜ | Auth | Log in | A logged-in user who opens the login or sign-up page is sent to the user page |  |  |  |
| ⬜ | Auth | Log out | Log out from the user page, see the farewell, and get to the login page after the countdown |  |  |  |
| ⬜ | Auth | Log out | After the logout, protected pages are closed, also with the Back button |  |  |  |
| ⬜ | Auth | Log out | The next user in the same browser sees nothing of the previous one |  |  |  |
| ⬜ | Auth | Password reset | Reset it with the emailed code: the new password logs in, the old one doesn't |  |  |  |
| ⬜ | Auth | Password reset | A wrong code is refused, and the right one still works after it |  |  |  |
| ⬜ | Auth | Password reset | An unknown email doesn't reveal that it has no account |  |  |  |
| ⬜ | Auth | Password reset | The new password follows the same rules as at the sign-up |  |  |  |
| ⬜ | Auth | Password reset | The reset page can't be used without a code |  |  |  |
| ⬜ | Auth | Password reset | An expired session offers to start over |  |  |  |
| ⬜ | Auth | Session | When the access token expires, the next action works without a new login |  |  |  |
| ⬜ | Auth | Session | When the refresh token is gone too, the user gets to the login page |  |  |  |
| ⬜ | Auth | Session | A visitor who opens a protected page gets to the sign-up page, and one who had an account before to the login page |  |  |  |
| ⬜ | User | Profile | It shows the name, email, language, registration day and timezone |  |  |  |
| ⬜ | User | Profile | Change the name and the language: the greeting changes, and it's kept after a reload |  |  |  |
| ⬜ | User | Profile | The email can't be edited |  |  |  |
| ⬜ | User | Profile | An empty, too long or wrong name is refused |  |  |  |
| ⬜ | User | Profile | Save is disabled until something changes |  |  |  |
| ⬜ | User | Profile | The timezone follows the browser's |  |  |  |
| ⬜ | Flashcards | Set: create | With the planet scene, when there are no sets yet, with the mouse |  |  |  |
| ✅ | Flashcards | Set: create | With the planet scene, when there are no sets yet, with the keyboard |  | [answers](tests/features/review/lightspeed/answers.spec.ts) | should lead a flashcard from its creation to the first review |
| ⬜ | Flashcards | Set: create | With the plus button of the sidebar |  |  |  |
| ⬜ | Flashcards | Set: create | With the "New flashcard set" card at the end of the list |  |  |  |
| ⬜ | Flashcards | Set: create | The new set is selected, empty, and still there after a reload |  |  |  |
| ⬜ | Flashcards | Set: create | An empty name, a name over 64 characters, a name with other symbols and a missing language are refused |  |  |  |
| ⬜ | Flashcards | Set: create | Cancel and Escape create nothing, and the form is empty the next time; Enter creates the set |  |  |  |
| ⬜ | Flashcards | Set: edit | Rename it: the title and the sidebar change |  |  |  |
| ⬜ | Flashcards | Set: edit | Change its language |  |  |  |
| ⬜ | Flashcards | Set: edit | Save is disabled until something changes, and Cancel brings the old values back |  |  |  |
| ⬜ | Flashcards | Set: edit | A wrong name is refused |  |  |  |
| ⬜ | Flashcards | Set: edit | The settings of a second set show its own values, not those of the first |  |  |  |
| ⬜ | Flashcards | Set: vacation mode | It can't be turned on before the first launch |  |  |  |
| ⬜ | Flashcards | Set: vacation mode | Turn it on: the calendar shows a palm, the review and Move to S1 are disabled, and a note says why |  |  |  |
| ⬜ | Flashcards | Set: vacation mode | Days pass on vacation: they are days off, and the streak isn't lost |  |  |  |
| ⬜ | Flashcards | Set: vacation mode | Turn it off: the review continues where it stopped |  |  |  |
| ⬜ | Flashcards | Set: remove | A short click on Remove does nothing, holding it for 4 seconds removes the set |  |  |  |
| ⬜ | Flashcards | Set: remove | Another set is opened after the removal |  |  |  |
| ⬜ | Flashcards | Set: remove | Removing the last set shows the planet scene again |  |  |  |
| ⬜ | Flashcards | Set: remove | A removed set doesn't come back after a reload |  |  |  |
| ⬜ | Flashcards | Card: add | Add one: it's in the Waiting Room, and the counts grow |  |  |  |
| ⬜ | Flashcards | Card: add | Add several in a row |  |  |  |
| ⬜ | Flashcards | Card: add | An empty side and a text over 512 characters are refused |  |  |  |
| ✅ | Flashcards | Card: add | A flashcard that already exists in the set shows a hint with its stage |  | [add](tests/features/flashcards/card/add.spec.ts) | should show where the same flashcard already is |
| ⬜ | Flashcards | Card: add | Line breaks, emoji, right-to-left text and `<b>html</b>` are shown exactly as typed |  |  |  |
| ⬜ | Flashcards | Card: add | Cancel adds nothing |  |  |  |
| ⬜ | Flashcards | Card: edit | Change both sides from the gallery, and see it after a reload |  |  |  |
| ⬜ | Flashcards | Card: edit | Editing keeps the stage and the viewed times |  |  |  |
| ⬜ | Flashcards | Card: edit | Save is disabled until something changes |  |  |  |
| ⬜ | Flashcards | Card: edit | Edit during a review: the deck shows the new text at once |  |  |  |
| ⬜ | Flashcards | Card: remove | Holding Remove in the editor removes it, a short click doesn't |  |  |  |
| ⬜ | Flashcards | Card: remove | Remove it during a review: the next one comes, and the total shrinks |  |  |  |
| ⬜ | Flashcards | Card: remove | Remove the last one during a review: the summary comes, and the clock stops |  |  |  |
| ⬜ | Flashcards | Card: pictures | Add a picture to each side, and see it in the gallery and in a review |  |  |  |
| ⬜ | Flashcards | Card: pictures | Replace it and remove it |  |  |  |
| ⬜ | Flashcards | Card: pictures | A file that is not a picture and one that is too large show an error, and the flashcard stays as it was |  |  |  |
| ⬜ | Flashcards | Card: pictures | Open the picture in full size and close it |  |  |  |
| ⬜ | Flashcards | Card: pictures | In a review, a flashcard without a picture never shows the previous one's picture |  |  |  |
| ⬜ | Flashcards | Card: voice | Record, pause, continue, stop and listen (with the browser's fake microphone) |  |  |  |
| ⬜ | Flashcards | Card: voice | The recording is saved, and plays in the gallery and in a review |  |  |  |
| ⬜ | Flashcards | Card: voice | Replace it and remove it |  |  |  |
| ⬜ | Flashcards | Card: voice | A forbidden microphone doesn't break the editor |  |  |  |
| ⬜ | Flashcards | Card: voice | Auto play plays the voice after a flip, and Repeat repeats it |  |  |  |
| ⬜ | Flashcards | File: export and import | Export to CSV and XLSX: the file has the set's name and all flashcards |  |  |  |
| ⬜ | Flashcards | File: export and import | Import each of the files into an empty set: the same flashcards appear |  |  |  |
| ⬜ | Flashcards | File: export and import | Commas, quotes, line breaks and emoji survive an export and import |  |  |  |
| ⬜ | Flashcards | File: export and import | Duplicates are counted and skipped, both within the file and with the set |  |  |  |
| ⬜ | Flashcards | File: export and import | A file with only duplicates, an empty file and a broken file show an error and can't be uploaded |  |  |  |
| ⬜ | Flashcards | File: export and import | Cancel imports nothing, and the same file can be chosen again |  |  |  |
| ⬜ | Flashcards | File: export and import | Import 500 flashcards |  |  |  |
| ⬜ | Flashcards | Failures | When creating, editing or removing fails, an error is shown, and nothing changes on the screen |  |  |  |
| ⬜ | Flashcards | Failures | A double click creates one flashcard, one set and one schedule |  |  |  |
| ⬜ | Control Panel | Sidebar | Every set shows its name, language and number of flashcards |  |  |  |
| ⬜ | Control Panel | Sidebar | Switching shows the flashcards, counts, day and streak of the chosen set |  |  |  |
| ⬜ | Control Panel | Sidebar | The chosen set stays chosen after a reload |  |  |  |
| ⬜ | Control Panel | Sidebar | Switching quickly between sets ends with the data of the last one |  |  |  |
| ⬜ | Control Panel | Sidebar | With 40 sets the list scrolls, and the last set and the "New flashcard set" card can be reached | 📱 |  |  |
| ⬜ | Control Panel | Sidebar | A name of 64 characters doesn't break the list |  |  |  |
| ⬜ | Control Panel | Sidebar | The number changes when a flashcard is added or removed |  |  |  |
| ⬜ | Control Panel | Sidebar | The sidebar opens and closes, and stays that way after a reload |  |  |  |
| ⬜ | Control Panel | Widgets: overview | An empty set: the review, Waiting Room, Attempted and Outer Space are disabled |  |  |  |
| ⬜ | Control Panel | Widgets: overview | Every widget shows its count: Waiting Room, Attempted, Outer Space, learning stages |  |  |  |
| ⬜ | Control Panel | Widgets: overview | The review list shows the stages and the total for today |  |  |  |
| ⬜ | Control Panel | Widgets: overview | When the day is completed, the list shows tomorrow |  |  |  |
| ⬜ | Control Panel | Widgets: overview | The learning stages widget opens and closes |  |  |  |
| ⬜ | Control Panel | Widgets: overview | The sidebar's language and number of flashcards match the set |  |  |  |
| ⬜ | Control Panel | Widgets: overview | The widgets of the control panel don't overlap | 📱 |  |  |
| ⬜ | Control Panel | Widgets: actions | Every widget opens its page or window |  |  |  |
| ⬜ | Control Panel | Widgets: actions | Before the first launch the day is "–", and the first review is on the next day |  |  |  |
| ⬜ | Control Panel | Widgets: actions | A warning appears less than 6 hours before midnight if a review is left, and is gone after the review (with a fake clock) |  |  |  |
| ⬜ | Control Panel | Widgets: reverse mode | Holding a review button turns the reverse mode on without starting the review, holding it again turns it off | 📱 |  |  |
| ⬜ | Control Panel | Widgets: reverse mode | It's remembered after a reload, separately for each kind of review and each set |  |  |  |
| ⬜ | Control Panel | Widgets: reverse mode | A reversed review shows the back side first |  |  |  |
| ⬜ | Control Panel | Failures | A set that fails to load shows an error, and a reload helps |  |  |  |
| ⬜ | Control Panel | Failures | A set that was removed in another tab shows an error in this one, and a reload helps |  |  |  |
| ✅ | Review | Lightspeed: answers | "Know" moves a flashcard one stage up, "Don't know" sends it back to S1 |  | [answers](tests/features/review/lightspeed/answers.spec.ts) | should move known flashcards up and the others back to S1 |
| ⬜ | Review | Lightspeed: answers | A flashcard flips with a click, Space and the arrows up and down |  |  |  |
| ⬜ | Review | Lightspeed: answers | The counters and the progress bar follow the answers |  |  |  |
| ⬜ | Review | Lightspeed: answers | The same flashcard doesn't come twice in one day |  |  |  |
| ✅ | Review | Lightspeed: answers | The day is completed after the last answer, and the review is disabled |  | [answers](tests/features/review/lightspeed/answers.spec.ts) | should lead a flashcard from its creation to the first review |
| ⬜ | Review | Lightspeed: answers | The viewed times grow by one |  |  |  |
| ✅ | Review | Lightspeed: summary | It shows how many were correct, incorrect and remaining |  | [summary](tests/features/review/lightspeed/summary.spec.ts) | should count the answers |
| ⬜ | Review | Lightspeed: summary | It shows the elapsed time |  |  |  |
| ✅ | Review | Lightspeed: summary | The cross opens it early, and Continue returns to the review |  | [summary](tests/features/review/lightspeed/summary.spec.ts) | should open the summary early and continue |
| ⬜ | Review | Lightspeed: summary | Escape opens it early too, and the same flashcard is shown again after Continue |  |  |  |
| ⬜ | Review | Lightspeed: summary | The clock doesn't run while the summary is open |  |  |  |
| ✅ | Review | Lightspeed: summary | Finish early: the answers are saved, the day is in progress, and the rest can be reviewed later the same day |  | [summary](tests/features/review/lightspeed/summary.spec.ts) | should finish early and review the rest later |
| ✅ | Review | Lightspeed: interruptions | A reload in the middle keeps the answers and offers the rest |  | [interruptions](tests/features/review/lightspeed/interruptions.spec.ts) | should keep the answers after a reload |
| ⬜ | Review | Lightspeed: interruptions | The Back button of the browser saves the answers |  |  |  |
| ✅ | Review | Lightspeed: interruptions | The server is unreachable for a moment: the review goes on, and no answer is lost |  | [interruptions](tests/features/review/lightspeed/interruptions.spec.ts) | should save the answers once the server is back |
| ⬜ | Review | Lightspeed: interruptions | The server stays unreachable: an error tells that the progress isn't saved, and the day isn't completed |  |  |  |
| ⬜ | Review | Lightspeed: interruptions | The review can't start without its session: "We couldn't take off", and the flashcards stay as they were |  |  |  |
| ⬜ | Review | Lightspeed: interruptions | Hiding the tab pauses the review |  |  |  |
| ⬜ | Review | Lightspeed: interruptions | The same review in two tabs counts every answer once |  |  |  |
| ⬜ | Review | Lightspeed: stages | A flashcard that is always known goes through S1 to S7 and reaches Outer Space, day by day |  |  |  |
| ⬜ | Review | Lightspeed: stages | One that is forgotten in a high stage starts again from S1 |  |  |  |
| ⬜ | Review | Lightspeed: stages | Only the flashcards of today's stages come, the others wait |  |  |  |
| ✅ | Review | Lightspeed: days | The streak grows with each completed day |  | [days](tests/features/review/lightspeed/days.spec.ts) | should grow the streak every day and start it again after a missed one |
| ✅ | Review | Lightspeed: days | A missed day starts it again |  | [days](tests/features/review/lightspeed/days.spec.ts) | should grow the streak every day and start it again after a missed one |
| ✅ | Review | Lightspeed: days | A day with nothing to review is completed by opening the set, and the streak grows |  | [days](tests/features/review/lightspeed/days.spec.ts) | should count a day with nothing to review as completed |
| ✅ | Review | Lightspeed: days | A flashcard from S3 on isn't due before it has rested long enough |  | [days](tests/features/review/lightspeed/days.spec.ts) | should let a flashcard rest in S3 before it is due again |
| ⬜ | Review | Special: attempted | A flashcard that is in S1 after today's review is counted as attempted |  |  |  |
| ⬜ | Review | Special: attempted | Review them with Next and Prev: their stage and the day stay the same |  |  |  |
| ⬜ | Review | Special: attempted | The next day they are due again and no longer attempted |  |  |  |
| ⬜ | Review | Special: Outer Space | The widget says "Void" while it's empty |  |  |  |
| ⬜ | Review | Special: Outer Space | Look through the flashcards with Next and Prev: nothing changes its stage |  |  |  |
| ⬜ | Review | Special: Outer Space | Holding "Move back" returns a flashcard to the Waiting Room, a short click doesn't |  |  |  |
| ⬜ | Review | Special: Outer Space | Moving the last one back shows the summary, and the widget is empty |  |  |  |
| ⬜ | Review | Special: Outer Space | The summary shows the viewed and remaining ones, and Continue returns to the deck |  |  |  |
| ⬜ | Review | Special: Outer Space | Move several back from the gallery |  |  |  |
| ⬜ | Review | Special: Outer Space | A flashcard that was moved back can be launched and reviewed again |  |  |  |
| ⬜ | Review | Quiz: start | From the control panel, with any combination of the Waiting Room, Attempted and Outer Space: Start shows the sum |  |  |  |
| ⬜ | Review | Quiz: start | Start is disabled while nothing is chosen or the chosen stages are empty |  |  |  |
| ⬜ | Review | Quiz: start | From the gallery and from the Waiting Room, with the selected flashcards |  |  |  |
| ⬜ | Review | Quiz: start | Cancel forgets the choice |  |  |  |
| ⬜ | Review | Quiz: rounds | The missed flashcards come back in the next round, the known ones don't |  |  |  |
| ⬜ | Review | Quiz: rounds | Several rounds in a row until nothing is missed: only "Exit Quiz" is left |  |  |  |
| ⬜ | Review | Quiz: rounds | A quiz without a mistake ends after the first round |  |  |  |
| ⬜ | Review | Quiz: rounds | No quiz answer changes a stage |  |  |  |
| ⬜ | Review | Quiz: summary | Round and overall numbers are right after each round |  |  |  |
| ⬜ | Review | Quiz: summary | The total time is the sum of the rounds |  |  |  |
| ⬜ | Review | Quiz: summary | The cross opens it early, and Continue returns to the quiz |  |  |  |
| ⬜ | Review | Quiz: unfinished | Leave in the middle of a round: the control panel offers to continue, with the same round, flashcards and numbers |  |  |  |
| ⬜ | Review | Quiz: unfinished | Leave between two rounds and continue with the missed ones |  |  |  |
| ⬜ | Review | Quiz: unfinished | A reload in the middle continues the same quiz |  |  |  |
| ⬜ | Review | Quiz: unfinished | The offer can be closed, and a new quiz can be started instead |  |  |  |
| ⬜ | Review | Quiz: unfinished | A finished quiz isn't offered |  |  |  |
| ⬜ | Review | Quiz: unfinished | A flashcard that was removed meanwhile is left out |  |  |  |
| ⬜ | Review | Keyboard and gestures | A whole review with the keyboard: flip, answer, open the summary, leave |  |  |  |
| ⬜ | Review | Keyboard and gestures | Arrows and Space in a text field don't move the review |  |  |  |
| ⬜ | Review | Keyboard and gestures | Swipe right and left to answer; a short or vertical swipe returns the flashcard | 📱 |  |  |
| ⬜ | Review | Keyboard and gestures | Swipe between flashcards in a review with Next and Prev | 📱 |  |  |
| ⬜ | Review | Keyboard and gestures | A tap flips the flashcard | 📱 |  |  |
| ⬜ | Gallery | Overview | Flashcards are grouped by stage, with a number for each |  |  |  |
| ⬜ | Gallery | Overview | An empty set says that it has no flashcards |  |  |  |
| ⬜ | Gallery | Overview | Pictures replace the text of a tile, and voices are marked |  |  |  |
| ⬜ | Gallery | Overview | 500 flashcards load and scroll to the end |  |  |  |
| ⬜ | Gallery | Overview | The zoom changes the size of the tiles and is kept after a reload |  |  |  |
| ⬜ | Gallery | Overview | Open a flashcard, flip it, copy its text and close it with Escape |  |  |  |
| ⬜ | Gallery | Overview | Removing the opened flashcard closes it |  |  |  |
| ⬜ | Gallery | Overview | Pinch to zoom the gallery | 📱 |  |  |
| ⬜ | Gallery | Filters | By text on both sides, in any letter case |  |  |  |
| ⬜ | Gallery | Filters | By stage, several at once, and by the Waiting Room, Attempted and Outer Space |  |  |  |
| ⬜ | Gallery | Filters | Due today and tomorrow match what the review offers |  |  |  |
| ⬜ | Gallery | Filters | With pictures and with audio |  |  |  |
| ⬜ | Gallery | Filters | Only the selected ones; the filter is gone when nothing is selected |  |  |  |
| ⬜ | Gallery | Filters | Several filters together, and the numbers next to them |  |  |  |
| ⬜ | Gallery | Filters | No match shows "No flashcards match the filters", and clearing them brings everything back |  |  |  |
| ⬜ | Gallery | Sorting | Every sort option in both directions |  |  |  |
| ⬜ | Gallery | Sorting | With and without groups, with and without badges |  |  |  |
| ⬜ | Gallery | Sorting | The choice is kept after a reload |  |  |  |
| ⬜ | Gallery | Sorting | The menu closes with Escape and a click outside |  |  |  |
| ⬜ | Gallery | Selected flashcards | Select one by one, select all visible ones, and clear |  |  |  |
| ⬜ | Gallery | Selected flashcards | Select, change the filter, and select more: both are selected |  |  |  |
| ⬜ | Gallery | Selected flashcards | Preview and quiz, normal and reversed, and return to the gallery |  |  |  |
| ⬜ | Gallery | Selected flashcards | Flashcards in S1 to S7 can't be reviewed from here, and a hint says why |  |  |  |
| ⬜ | Gallery | Selected flashcards | Remove several by holding the button; a short click does nothing |  |  |  |
| ⬜ | Gallery | Selected flashcards | Move back works only if all selected ones are in Outer Space, and a hint says why |  |  |  |
| ⬜ | Gallery | Selected flashcards | When an action fails, everything stays selected and nothing changes |  |  |  |
| ⬜ | Gallery | Waiting Room: overview | It shows only waiting flashcards and their number |  |  |  |
| ⬜ | Gallery | Waiting Room: overview | When it's empty, it says so, and the actions are disabled |  |  |  |
| ⬜ | Gallery | Waiting Room: overview | Open a flashcard, flip it, edit it and close it |  |  |  |
| ⬜ | Gallery | Waiting Room: practice | Practice all, only the filtered and only the selected ones: the button shows the right number |  |  |  |
| ⬜ | Gallery | Waiting Room: practice | It returns to the Waiting Room, and nothing was launched |  |  |  |
| ⬜ | Gallery | Waiting Room: practice | Practice starts from the sidebar and from the actions of the selected ones, as a preview and as a quiz |  |  |  |
| ⬜ | Gallery | Waiting Room: move to S1 | All, from the sidebar |  |  |  |
| ⬜ | Gallery | Waiting Room: move to S1 | Only the filtered ones, from the sidebar |  |  |  |
| ⬜ | Gallery | Waiting Room: move to S1 | Only the selected ones, from the sidebar and from their actions |  |  |  |
| ⬜ | Gallery | Waiting Room: move to S1 | The window shows the number, and only a full slide launches | 📱 |  |  |
| ⬜ | Gallery | Waiting Room: move to S1 | A slide that stops halfway goes back, and "Not now" launches nothing |  |  |  |
| ⬜ | Gallery | Waiting Room: move to S1 | The first launch starts the set's schedule, the second one doesn't start it again |  |  |  |
| ⬜ | Gallery | Waiting Room: move to S1 | A suspended set can't launch |  |  |  |
| ⬜ | Gallery | Waiting Room: launch schedule | Create one: the sidebar shows the next launch and how long to wait |  |  |  |
| ⬜ | Gallery | Waiting Room: launch schedule | Save needs at least one day and one time |  |  |  |
| ⬜ | Gallery | Waiting Room: launch schedule | Choose days one by one, by dragging and with the presets |  |  |  |
| ⬜ | Gallery | Waiting Room: launch schedule | Add and remove times; times too close to each other and too many times are refused |  |  |  |
| ⬜ | Gallery | Waiting Room: launch schedule | Set the number with the field, the buttons and the slider, also above the slider's end |  |  |  |
| ⬜ | Gallery | Waiting Room: launch schedule | It launches the right number in the chosen order: oldest, newest, A → Z, Z → A |  |  |  |
| ⬜ | Gallery | Waiting Room: launch schedule | It skips the launch when S1 has more flashcards than the limit |  |  |  |
| ⬜ | Gallery | Waiting Room: launch schedule | "Liftoff!" offers a reload in an open app, and the flashcards are in S1 after it |  |  |  |
| ⬜ | Gallery | Waiting Room: launch schedule | "Liftoff!" doesn't interrupt a review |  |  |  |
| ⬜ | Gallery | Waiting Room: launch schedule | A frozen schedule launches nothing, and works again once unfrozen |  |  |  |
| ⬜ | Gallery | Waiting Room: launch schedule | Edit it and remove it (Remove needs a hold) |  |  |  |
| ⬜ | Gallery | Waiting Room: launch schedule | Cancel keeps the saved schedule |  |  |  |
| ⬜ | Gallery | Waiting Room: launch schedule | Switching to another set shows that set's schedule at once |  |  |  |
| ⬜ | Gallery | Waiting Room: selecting, filters and sorting | Select, select all, clear and cancel |  |  |  |
| ⬜ | Gallery | Waiting Room: selecting, filters and sorting | Remove the selected ones |  |  |  |
| ⬜ | Gallery | Waiting Room: selecting, filters and sorting | Filter by text, pictures, audio and "Selected" |  |  |  |
| ⬜ | Gallery | Waiting Room: selecting, filters and sorting | Sort A → Z, Z → A, oldest and newest, and keep the choice after a reload |  |  |  |
| ⬜ | Calendar | Days | The days before the launch, the launch day, completed, unfinished, missed, coming and vacation days are marked differently |  |  |  |
| ✅ | Calendar | Days | Today is marked, and the streak covers the right days |  | [days](tests/features/calendar/days.spec.ts) | should mark the days of the streak |
| ✅ | Calendar | Days | Days show their number and their stages, starting after the launch day |  | [days](tests/features/calendar/days.spec.ts) | should mark today as completed after the review |
| ✅ | Calendar | Days | A set launched on the day it was created marks both on one day |  | [days](tests/features/calendar/days.spec.ts) | should mark today as completed after the review |
| ✅ | Calendar | Days | After a review, today is marked as completed without a reload |  | [days](tests/features/calendar/days.spec.ts) | should mark today as completed after the review |
| ⬜ | Calendar | Days | Another set shows its own days |  |  |  |
| ⬜ | Calendar | Browsing | The months change with the buttons, the arrow keys and a swipe | 📱 |  |  |
| ⬜ | Calendar | Browsing | The buttons that move the day are hidden from a regular user |  |  |  |
| ⬜ | Site | Home page | A visitor sees it, and a logged-in user is sent to the control panel |  |  |  |
| ⬜ | Site | Home page | Its buttons lead to the sign-up, the login and the help |  |  |  |
| ⬜ | Site | Home page | The sample of the Lightspeed Schedule works |  |  |  |
| ⬜ | Site | Help and Website Guide | The help page leads to the emotional support and the Website Guide |  |  |  |
| ⬜ | Site | Help and Website Guide | The Website Guide opens without a login |  |  |  |
| ⬜ | Site | Emotional support | The mascot answers a click |  |  |  |
| ⬜ | Site | Emotional support | Each of the three categories shows its own tips |  |  |  |
| ⬜ | Site | Emotional support | The tips change with the buttons and a swipe | 📱 |  |  |
| ⬜ | Site | Emotional support | Switching the category starts with its own tips |  |  |  |
| ⬜ | Shared | Navigation | The menu shows other entries to a visitor than to a user, and each leads to its page |  |  |  |
| ⬜ | Shared | Navigation | Back and Forward of the browser work between all pages |  |  |  |
| ⬜ | Shared | Navigation | Every page opens by its address and survives a reload |  |  |  |
| ⬜ | Shared | Navigation | Every public page has its own title |  |  |  |
| ⬜ | Shared | Navigation | An unknown address answers with 404 |  |  |  |
| ⬜ | Shared | Windows | In a window, Escape cancels, Enter confirms, and holding Delete removes |  |  |  |
| ⬜ | Shared | Windows | The keys control only the topmost window, not the page under it |  |  |  |
| ⬜ | Shared | Windows | Pull a window down to close it | 📱 |  |  |
| ⬜ | Shared | Gestures | Open and close the sidebar over the page | 📱 |  |  |
| ⬜ | Shared | Gestures | Hold and slide buttons work with a finger | 📱 |  |  |
| ⬜ | Shared | Layout | No page scrolls sideways | 📱 |  |  |
| ⬜ | Shared | Layout | The main buttons of every page and window are inside the screen | 📱 |  |  |
| ⬜ | Shared | Layout | The longest name, the longest flashcard and three-digit counts fit | 📱 |  |  |
| ⬜ | Shared | Layout | Rotating the phone keeps the page usable | 📱 |  |  |
| ⬜ | Shared | Layout | The pages work with reduced motion | 📱 |  |  |
