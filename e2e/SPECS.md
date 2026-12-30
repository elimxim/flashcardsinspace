# End-to-end specs

✅ has a test, ⬜ doesn't have one yet, 📱 also runs on a phone screen with touch. **Feature** is a folder in `frontend/src/features`, or Shared for what spans the whole app. How to write the tests: [CLAUDE.md](CLAUDE.md).

| # | Done | Feature | Spec | Scenario | Phone | Test |
|---:|:---:|---|---|---|:---:|---|
| 1 | ✅ | Auth | Sign up | Sign up, enter the emailed code, and land on the user page as a verified user |  | `should sign up with the emailed code` |
| 2 | ✅ | Auth | Sign up | Spaces around the name and the email and capital letters in the email are not saved |  | `should save the name and the email without spaces and capital letters` |
| 3 | ✅ | Auth | Sign up | An empty form marks every field and sends nothing; a mark disappears once its field is filled |  | `should mark every empty field and send nothing` |
| 4 | ✅ | Auth | Sign up | A name with other symbols or too long, a wrong email format, a short (spaces around it do not count), long or non-English password and a wrong confirmation each show their message, until the field is changed |  | `should explain every wrong value until it is changed` |
| 5 | ✅ | Auth | Sign up | A password changed after its confirmation is noticed |  | `should notice that the password was changed after its confirmation` |
| 6 | ✅ | Auth | Sign up | Both passwords can be shown and hidden separately |  | `should show and hide the password` |
| 7 | ✅ | Auth | Sign up | The language is found by typing a part of its name, and an unknown one says so |  | `should find the language by a part of its name` |
| 8 | ✅ | Auth | Sign up | The language is picked with the keyboard, and Enter there does not send the form |  | `should pick the language with the keyboard` |
| 9 | ✅ | Auth | Sign up | Closing the language list with Escape or a click elsewhere keeps the chosen language |  | `should keep the chosen language when the list is closed` |
| 10 | ✅ | Auth | Sign up | A double click signs up once |  | `should sign up once on a double click` |
| 11 | ✅ | Auth | Sign up | Enter sends the form, and only once when it is pressed twice |  | `should sign up with Enter, and once when it is pressed twice` |
| 12 | ✅ | Auth | Sign up | An email that is already taken shows an error, the form keeps its values, and another email works |  | `should refuse a taken email and keep the form` |
| 13 | ✅ | Auth | Sign up | Without connection it shows an error, the form keeps its values, and it works once the connection is back |  | `should keep the form without connection and sign up when it is back` |
| 14 | ✅ | Auth | Sign up | If the languages cannot be loaded, an error says so |  | `should tell that the languages could not be loaded` |
| 15 | ✅ | Auth | Sign up | The Back button after the sign-up leads to the code page, not to the form |  | `should not return to the form with the Back button` |
| 16 | ✅ | Auth | Sign up | The link leads to the login page |  | `should lead to the login page` |
| 17 | ✅ | Auth | Verification code | A wrong code uses up one of the three attempts, also after a reload, and the right one still works |  | `should count a wrong code, also after a reload, and still take the right one` |
| 18 | ✅ | Auth | Verification code | Three wrong codes lock the keypad, also after a reload, and a new code unlocks it |  | `should lock the keypad after three wrong codes and unlock it with a new one` |
| 19 | ✅ | Auth | Verification code | An expired code is refused, and a new one works |  | `should refuse an expired code and take a new one` |
| 20 | ✅ | Auth | Verification code | After a resend, the old code no longer works |  | `should refuse the old code after a resend` |
| 21 | ✅ | Auth | Verification code | A double click on resend sends one code |  | `should send one new code on a double click` |
| 22 | ✅ | Auth | Verification code | A new code can be requested whenever no digits are typed: after clearing them and after a wrong code |  | `should offer a new code whenever no digits are typed` |
| 23 | ✅ | Auth | Verification code | C clears the digits typed so far |  | `should clear the typed digits` |
| 24 | ✅ | Auth | Verification code | Log in on another device before the verification, and finish it there with a new code |  | `should verify on another device with a new code` |
| 25 | ✅ | Auth | Verification code | Log out from the code page, log in again, and finish the verification |  | `should log out, log in again and finish the verification` |
| 26 | ✅ | Auth | Verification code | Two users sign up in one browser: each gets their own code |  | `should not mix up two unverified users of one browser` |
| 27 | ✅ | Auth | Verification code | An unverified user is sent to the code page from every page that needs a login, and from the login and sign-up pages |  | `should send an unverified user from every page to the code` |
| 28 | ✅ | Auth | Verification code | A verified user is sent from the code page and the email page to the user page |  | `should send a verified user from the code and the email page to the user page` |
| 29 | ✅ | Auth | Verification code | A visitor who opens the code page learns that there is no code to enter |  | `should tell a visitor that there is no code to enter` |
| 30 | ✅ | Auth | Verification code | Verified in another tab: the code page leads to the user page |  | `should lead from the code page to the user page, verified in another tab` |
| 31 | ✅ | Auth | Verification code | Verified in another tab: the email page leads to the user page |  | `should lead from the email page to the user page, verified in another tab` |
| 32 | ✅ | Auth | Verification code | Five codes can be sent; the sixth is refused, and the fifth still works |  | `should refuse a sixth code, but still take the fifth` |
| 33 | ✅ | Auth | Verification code | With no codes and no attempts left, the keypad stays locked, also after a reload |  | `should lock the keypad when no code and no attempts are left` |
| 34 | ✅ | Auth | Verification code | Without connection, checking a code shows an error, and the code works later |  | `should take the code once the connection is back` |
| 35 | ✅ | Auth | Verification code | Without connection, a resend shows an error and works later |  | `should send a new code once the connection is back` |
| 36 | ✅ | Auth | Verification code | If the state of the code cannot be loaded, an error says so, and the code still works |  | `should take the code even if its state could not be loaded` |
| 37 | ✅ | Auth | Verification code | Change the email: the new address gets the code and logs in, the old address and its code no longer work |  | `should send the code to a changed email and log in with it` |
| 38 | ✅ | Auth | Verification code | Change the email: an empty, wrong or unchanged email shows its message, and Cancel returns to the code |  | `should explain a wrong new email, and return to the code with Cancel` |
| 39 | ✅ | Auth | Verification code | Change the email: a double click sends it once |  | `should send the new email once on a double click` |
| 40 | ✅ | Auth | Verification code | Change the email: a taken one is refused |  | `should refuse to change the email to a taken one` |
| 41 | ✅ | Auth | Verification code | Change the email: after too many codes it is refused, and the old one stays |  | `should keep the email when too many codes were sent` |
| 42 | ✅ | Auth | Verification code | Change the email: without connection it shows an error and works later |  | `should change the email once the connection is back` |
| 43 | ✅ | Auth | Log in | Log in, land on the control panel, and see your flashcard sets |  | `should log in and show the flashcard sets of the user` |
| 44 | ✅ | Auth | Log in | A wrong password and an unknown email show the same error and keep the form, and the right password works after it |  | `should give the same answer to a wrong password and an unknown email` |
| 45 | ✅ | Auth | Log in | Capital letters in the email and spaces around the email and the password don't matter |  | `should ignore capital letters in the email and spaces around both fields` |
| 46 | ✅ | Auth | Log in | An empty form marks both fields and sends nothing; a mark disappears once its field is filled |  | `should mark every empty field and send nothing` |
| 47 | ✅ | Auth | Log in | A wrong email format and a password that is too long (spaces around it do not count) each show their message, until the field is changed |  | `should explain every wrong value until it is changed` |
| 48 | ✅ | Auth | Log in | Show the password and hide it again |  | `should show and hide the password` |
| 49 | ✅ | Auth | Log in | A double click logs in once |  | `should log in once on a double click` |
| 50 | ✅ | Auth | Log in | Enter logs in, and once when it is pressed twice |  | `should log in with Enter, and once when it is pressed twice` |
| 51 | ✅ | Auth | Log in | The links lead to the sign-up and the password reset |  | `should lead to the sign-up and the password reset` |
| 52 | ✅ | Auth | Log in | The Back button after the login leads to the user page and not to the form |  | `should not return to the form with the Back button` |
| 53 | ✅ | Auth | Log in | The login survives a reload and a new tab |  | `should stay logged in after a reload and in a new tab` |
| 54 | ✅ | Auth | Log in | The login survives closing the browser |  | `should stay logged in after the browser is closed` |
| 55 | ✅ | Auth | Log in | A logged-in user who opens the login or sign-up page is sent to the user page |  | `should send a logged-in user from the login and the sign-up page to the user page` |
| 56 | ✅ | Auth | Log in | A login from another time zone changes the time zone of the user |  | `should take over the time zone of the browser` |
| 57 | ✅ | Auth | Log in | Without connection the form is kept, and the login works once it is back |  | `should keep the form without connection and log in when it is back` |
| 58 | ✅ | Auth | Log in | A click on the rocket launches it, and the next one comes |  | `should launch the rocket on a click and bring the next one` |
| 59 | ⬜ | Auth | Log out | Log out from the user page, see the farewell, and get to the login page after the countdown |  |  |
| 60 | ⬜ | Auth | Log out | After the logout, protected pages are closed, also with the Back button |  |  |
| 61 | ⬜ | Auth | Log out | The next user in the same browser sees nothing of the previous one |  |  |
| 62 | ⬜ | Auth | Password reset | Reset it with the emailed code: the new password logs in, the old one doesn't |  |  |
| 63 | ⬜ | Auth | Password reset | A wrong code is refused, and the right one still works after it |  |  |
| 64 | ⬜ | Auth | Password reset | An unknown email doesn't reveal that it has no account |  |  |
| 65 | ⬜ | Auth | Password reset | The new password follows the same rules as at the sign-up |  |  |
| 66 | ⬜ | Auth | Password reset | The reset page can't be used without a code |  |  |
| 67 | ⬜ | Auth | Password reset | An expired session offers to start over |  |  |
| 68 | ⬜ | Auth | Session | When the access token expires, the next action works without a new login |  |  |
| 69 | ⬜ | Auth | Session | When the refresh token is gone too, the user gets to the login page |  |  |
| 70 | ⬜ | Auth | Session | A visitor who opens a protected page gets to the sign-up page, and one who had an account before to the login page |  |  |
| 71 | ⬜ | User | Profile | It shows the name, email, language, registration day and timezone |  |  |
| 72 | ⬜ | User | Profile | Change the name and the language: the greeting changes, and it's kept after a reload |  |  |
| 73 | ⬜ | User | Profile | The email can't be edited |  |  |
| 74 | ⬜ | User | Profile | An empty, too long or wrong name is refused |  |  |
| 75 | ⬜ | User | Profile | Save is disabled until something changes |  |  |
| 76 | ⬜ | User | Profile | The timezone follows the browser's |  |  |
| 77 | ⬜ | Flashcards | Set: create | With the planet scene, when there are no sets yet, with the mouse |  |  |
| 78 | ⬜ | Flashcards | Set: create | With the planet scene, when there are no sets yet, with the keyboard |  |  |
| 79 | ⬜ | Flashcards | Set: create | With the plus button of the sidebar |  |  |
| 80 | ⬜ | Flashcards | Set: create | With the "New flashcard set" card at the end of the list |  |  |
| 81 | ⬜ | Flashcards | Set: create | The new set is selected, empty, and still there after a reload |  |  |
| 82 | ⬜ | Flashcards | Set: create | An empty name, a name over 64 characters, a name with other symbols and a missing language are refused |  |  |
| 83 | ⬜ | Flashcards | Set: create | Cancel and Escape create nothing, and the form is empty the next time; Enter creates the set |  |  |
| 84 | ⬜ | Flashcards | Set: edit | Rename it: the title and the sidebar change |  |  |
| 85 | ⬜ | Flashcards | Set: edit | Change its language |  |  |
| 86 | ⬜ | Flashcards | Set: edit | Save is disabled until something changes, and Cancel brings the old values back |  |  |
| 87 | ⬜ | Flashcards | Set: edit | A wrong name is refused |  |  |
| 88 | ⬜ | Flashcards | Set: edit | The settings of a second set show its own values, not those of the first |  |  |
| 89 | ⬜ | Flashcards | Set: vacation mode | It can't be turned on before the first launch |  |  |
| 90 | ⬜ | Flashcards | Set: vacation mode | Turn it on: the calendar shows a palm, the review and Move to S1 are disabled, and a note says why |  |  |
| 91 | ⬜ | Flashcards | Set: vacation mode | Days pass on vacation: they are days off, and the streak isn't lost |  |  |
| 92 | ⬜ | Flashcards | Set: vacation mode | Turn it off: the review continues where it stopped |  |  |
| 93 | ⬜ | Flashcards | Set: remove | A short click on Remove does nothing, holding it for 4 seconds removes the set |  |  |
| 94 | ⬜ | Flashcards | Set: remove | Another set is opened after the removal |  |  |
| 95 | ⬜ | Flashcards | Set: remove | Removing the last set shows the planet scene again |  |  |
| 96 | ⬜ | Flashcards | Set: remove | A removed set doesn't come back after a reload |  |  |
| 97 | ⬜ | Flashcards | Card: add | Add one: it's in the Waiting Room, and the counts grow |  |  |
| 98 | ⬜ | Flashcards | Card: add | Add several in a row |  |  |
| 99 | ⬜ | Flashcards | Card: add | An empty side and a text over 512 characters are refused |  |  |
| 100 | ✅ | Flashcards | Card: add | A flashcard that already exists in the set shows a hint with its stage |  | `should show where the same flashcard already is` |
| 101 | ⬜ | Flashcards | Card: add | Line breaks, emoji, right-to-left text and `<b>html</b>` are shown exactly as typed |  |  |
| 102 | ⬜ | Flashcards | Card: add | Cancel adds nothing |  |  |
| 103 | ⬜ | Flashcards | Card: edit | Change both sides from the gallery, and see it after a reload |  |  |
| 104 | ⬜ | Flashcards | Card: edit | Editing keeps the stage and the viewed times |  |  |
| 105 | ⬜ | Flashcards | Card: edit | Save is disabled until something changes |  |  |
| 106 | ⬜ | Flashcards | Card: edit | Edit during a review: the deck shows the new text at once |  |  |
| 107 | ⬜ | Flashcards | Card: remove | Holding Remove in the editor removes it, a short click doesn't |  |  |
| 108 | ⬜ | Flashcards | Card: remove | Remove it during a review: the next one comes, and the total shrinks |  |  |
| 109 | ⬜ | Flashcards | Card: remove | Remove the last one during a review: the summary comes, and the clock stops |  |  |
| 110 | ⬜ | Flashcards | Card: pictures | Add a picture to each side, and see it in the gallery and in a review |  |  |
| 111 | ⬜ | Flashcards | Card: pictures | Replace it and remove it |  |  |
| 112 | ⬜ | Flashcards | Card: pictures | A file that is not a picture and one that is too large show an error, and the flashcard stays as it was |  |  |
| 113 | ⬜ | Flashcards | Card: pictures | Open the picture in full size and close it |  |  |
| 114 | ⬜ | Flashcards | Card: pictures | In a review, a flashcard without a picture never shows the previous one's picture |  |  |
| 115 | ⬜ | Flashcards | Card: voice | Record, pause, continue, stop and listen (with the browser's fake microphone) |  |  |
| 116 | ⬜ | Flashcards | Card: voice | The recording is saved, and plays in the gallery and in a review |  |  |
| 117 | ⬜ | Flashcards | Card: voice | Replace it and remove it |  |  |
| 118 | ⬜ | Flashcards | Card: voice | A forbidden microphone doesn't break the editor |  |  |
| 119 | ⬜ | Flashcards | Card: voice | Auto play plays the voice after a flip, and Repeat repeats it |  |  |
| 120 | ⬜ | Flashcards | File: export and import | Export to CSV and XLSX: the file has the set's name and all flashcards |  |  |
| 121 | ⬜ | Flashcards | File: export and import | Import each of the files into an empty set: the same flashcards appear |  |  |
| 122 | ⬜ | Flashcards | File: export and import | Commas, quotes, line breaks and emoji survive an export and import |  |  |
| 123 | ⬜ | Flashcards | File: export and import | Duplicates are counted and skipped, both within the file and with the set |  |  |
| 124 | ⬜ | Flashcards | File: export and import | A file with only duplicates, an empty file and a broken file show an error and can't be uploaded |  |  |
| 125 | ⬜ | Flashcards | File: export and import | Cancel imports nothing, and the same file can be chosen again |  |  |
| 126 | ⬜ | Flashcards | File: export and import | Import 500 flashcards |  |  |
| 127 | ⬜ | Flashcards | Failures | When creating, editing or removing fails, an error is shown, and nothing changes on the screen |  |  |
| 128 | ⬜ | Flashcards | Failures | A double click creates one flashcard, one set and one schedule |  |  |
| 129 | ⬜ | Control Panel | Sidebar | Every set shows its name, language and number of flashcards |  |  |
| 130 | ⬜ | Control Panel | Sidebar | Switching shows the flashcards, counts, day and streak of the chosen set |  |  |
| 131 | ⬜ | Control Panel | Sidebar | The chosen set stays chosen after a reload |  |  |
| 132 | ⬜ | Control Panel | Sidebar | Switching quickly between sets ends with the data of the last one |  |  |
| 133 | ⬜ | Control Panel | Sidebar | With 40 sets the list scrolls, and the last set and the "New flashcard set" card can be reached | 📱 |  |
| 134 | ⬜ | Control Panel | Sidebar | A name of 64 characters doesn't break the list |  |  |
| 135 | ⬜ | Control Panel | Sidebar | The number changes when a flashcard is added or removed |  |  |
| 136 | ⬜ | Control Panel | Sidebar | The sidebar opens and closes, and stays that way after a reload |  |  |
| 137 | ⬜ | Control Panel | Widgets: overview | An empty set: the review, Waiting Room, Attempted and Outer Space are disabled |  |  |
| 138 | ⬜ | Control Panel | Widgets: overview | Every widget shows its count: Waiting Room, Attempted, Outer Space, learning stages |  |  |
| 139 | ⬜ | Control Panel | Widgets: overview | The review list shows the stages and the total for today |  |  |
| 140 | ⬜ | Control Panel | Widgets: overview | When the day is completed, the list shows tomorrow |  |  |
| 141 | ⬜ | Control Panel | Widgets: overview | The learning stages widget opens and closes |  |  |
| 142 | ⬜ | Control Panel | Widgets: overview | The sidebar's language and number of flashcards match the set |  |  |
| 143 | ⬜ | Control Panel | Widgets: overview | The widgets of the control panel don't overlap | 📱 |  |
| 144 | ⬜ | Control Panel | Widgets: actions | Every widget opens its page or window |  |  |
| 145 | ⬜ | Control Panel | Widgets: actions | Before the first launch the day is "–", and the first review is on the next day |  |  |
| 146 | ⬜ | Control Panel | Widgets: actions | A warning appears less than 6 hours before midnight if a review is left, and is gone after the review (with a fake clock) |  |  |
| 147 | ⬜ | Control Panel | Widgets: reverse mode | Holding a review button turns the reverse mode on without starting the review, holding it again turns it off | 📱 |  |
| 148 | ⬜ | Control Panel | Widgets: reverse mode | It's remembered after a reload, separately for each kind of review and each set |  |  |
| 149 | ⬜ | Control Panel | Widgets: reverse mode | A reversed review shows the back side first |  |  |
| 150 | ⬜ | Control Panel | Failures | A set that fails to load shows an error, and a reload helps |  |  |
| 151 | ⬜ | Control Panel | Failures | A set that was removed in another tab shows an error in this one, and a reload helps |  |  |
| 152 | ✅ | Review | Lightspeed: answers | "Know" moves a flashcard one stage up, "Don't know" sends it back to S1 |  | `should move known flashcards up and the others back to S1` |
| 153 | ⬜ | Review | Lightspeed: answers | A flashcard flips with a click, Space and the arrows up and down |  |  |
| 154 | ⬜ | Review | Lightspeed: answers | The counters and the progress bar follow the answers |  |  |
| 155 | ⬜ | Review | Lightspeed: answers | The same flashcard doesn't come twice in one day |  |  |
| 156 | ✅ | Review | Lightspeed: answers | The day is completed after the last answer, and the review is disabled |  | `should lead a flashcard from its creation to the first review` |
| 157 | ⬜ | Review | Lightspeed: answers | The viewed times grow by one |  |  |
| 158 | ✅ | Review | Lightspeed: summary | It shows how many were correct, incorrect and remaining |  | `should count the answers` |
| 159 | ⬜ | Review | Lightspeed: summary | It shows the elapsed time |  |  |
| 160 | ✅ | Review | Lightspeed: summary | The cross opens it early, and Continue returns to the review |  | `should open the summary early and continue` |
| 161 | ⬜ | Review | Lightspeed: summary | Escape opens it early too, and the same flashcard is shown again after Continue |  |  |
| 162 | ⬜ | Review | Lightspeed: summary | The clock doesn't run while the summary is open |  |  |
| 163 | ✅ | Review | Lightspeed: summary | Finish early: the answers are saved, the day is in progress, and the rest can be reviewed later the same day |  | `should finish early and review the rest later` |
| 164 | ✅ | Review | Lightspeed: interruptions | A reload in the middle keeps the answers and offers the rest |  | `should keep the answers after a reload` |
| 165 | ⬜ | Review | Lightspeed: interruptions | The Back button of the browser saves the answers |  |  |
| 166 | ✅ | Review | Lightspeed: interruptions | The server is unreachable for a moment: the review goes on, and no answer is lost |  | `should save the answers once the server is back` |
| 167 | ⬜ | Review | Lightspeed: interruptions | The server stays unreachable: an error tells that the progress isn't saved, and the day isn't completed |  |  |
| 168 | ⬜ | Review | Lightspeed: interruptions | The review can't start without its session: "We couldn't take off", and the flashcards stay as they were |  |  |
| 169 | ⬜ | Review | Lightspeed: interruptions | Hiding the tab pauses the review |  |  |
| 170 | ⬜ | Review | Lightspeed: interruptions | The same review in two tabs counts every answer once |  |  |
| 171 | ⬜ | Review | Lightspeed: stages | A flashcard that is always known goes through S1 to S7 and reaches Outer Space, day by day |  |  |
| 172 | ⬜ | Review | Lightspeed: stages | One that is forgotten in a high stage starts again from S1 |  |  |
| 173 | ⬜ | Review | Lightspeed: stages | Only the flashcards of today's stages come, the others wait |  |  |
| 174 | ✅ | Review | Lightspeed: days | The streak grows with each completed day |  | `should grow the streak every day and start it again after a missed one` |
| 175 | ✅ | Review | Lightspeed: days | A missed day starts it again |  | `should grow the streak every day and start it again after a missed one` |
| 176 | ✅ | Review | Lightspeed: days | A day with nothing to review is completed by opening the set, and the streak grows |  | `should count a day with nothing to review as completed` |
| 177 | ✅ | Review | Lightspeed: days | A flashcard from S3 on isn't due before it has rested long enough |  | `should let a flashcard rest in S3 before it is due again` |
| 178 | ⬜ | Review | Special: attempted | A flashcard that is in S1 after today's review is counted as attempted |  |  |
| 179 | ⬜ | Review | Special: attempted | Review them with Next and Prev: their stage and the day stay the same |  |  |
| 180 | ⬜ | Review | Special: attempted | The next day they are due again and no longer attempted |  |  |
| 181 | ⬜ | Review | Special: Outer Space | The widget says "Void" while it's empty |  |  |
| 182 | ⬜ | Review | Special: Outer Space | Look through the flashcards with Next and Prev: nothing changes its stage |  |  |
| 183 | ⬜ | Review | Special: Outer Space | Holding "Move back" returns a flashcard to the Waiting Room, a short click doesn't |  |  |
| 184 | ⬜ | Review | Special: Outer Space | Moving the last one back shows the summary, and the widget is empty |  |  |
| 185 | ⬜ | Review | Special: Outer Space | The summary shows the viewed and remaining ones, and Continue returns to the deck |  |  |
| 186 | ⬜ | Review | Special: Outer Space | Move several back from the gallery |  |  |
| 187 | ⬜ | Review | Special: Outer Space | A flashcard that was moved back can be launched and reviewed again |  |  |
| 188 | ⬜ | Review | Quiz: start | From the control panel, with any combination of the Waiting Room, Attempted and Outer Space: Start shows the sum |  |  |
| 189 | ⬜ | Review | Quiz: start | Start is disabled while nothing is chosen or the chosen stages are empty |  |  |
| 190 | ⬜ | Review | Quiz: start | From the gallery and from the Waiting Room, with the selected flashcards |  |  |
| 191 | ⬜ | Review | Quiz: start | Cancel forgets the choice |  |  |
| 192 | ⬜ | Review | Quiz: rounds | The missed flashcards come back in the next round, the known ones don't |  |  |
| 193 | ⬜ | Review | Quiz: rounds | Several rounds in a row until nothing is missed: only "Exit Quiz" is left |  |  |
| 194 | ⬜ | Review | Quiz: rounds | A quiz without a mistake ends after the first round |  |  |
| 195 | ⬜ | Review | Quiz: rounds | No quiz answer changes a stage |  |  |
| 196 | ⬜ | Review | Quiz: summary | Round and overall numbers are right after each round |  |  |
| 197 | ⬜ | Review | Quiz: summary | The total time is the sum of the rounds |  |  |
| 198 | ⬜ | Review | Quiz: summary | The cross opens it early, and Continue returns to the quiz |  |  |
| 199 | ⬜ | Review | Quiz: unfinished | Leave in the middle of a round: the control panel offers to continue, with the same round, flashcards and numbers |  |  |
| 200 | ⬜ | Review | Quiz: unfinished | Leave between two rounds and continue with the missed ones |  |  |
| 201 | ⬜ | Review | Quiz: unfinished | A reload in the middle continues the same quiz |  |  |
| 202 | ⬜ | Review | Quiz: unfinished | The offer can be closed, and a new quiz can be started instead |  |  |
| 203 | ⬜ | Review | Quiz: unfinished | A finished quiz isn't offered |  |  |
| 204 | ⬜ | Review | Quiz: unfinished | A flashcard that was removed meanwhile is left out |  |  |
| 205 | ⬜ | Review | Keyboard and gestures | A whole review with the keyboard: flip, answer, open the summary, leave |  |  |
| 206 | ⬜ | Review | Keyboard and gestures | Arrows and Space in a text field don't move the review |  |  |
| 207 | ⬜ | Review | Keyboard and gestures | Swipe right and left to answer; a short or vertical swipe returns the flashcard | 📱 |  |
| 208 | ⬜ | Review | Keyboard and gestures | Swipe between flashcards in a review with Next and Prev | 📱 |  |
| 209 | ⬜ | Review | Keyboard and gestures | A tap flips the flashcard | 📱 |  |
| 210 | ⬜ | Gallery | Overview | Flashcards are grouped by stage, with a number for each |  |  |
| 211 | ⬜ | Gallery | Overview | An empty set says that it has no flashcards |  |  |
| 212 | ⬜ | Gallery | Overview | Pictures replace the text of a tile, and voices are marked |  |  |
| 213 | ⬜ | Gallery | Overview | 500 flashcards load and scroll to the end |  |  |
| 214 | ⬜ | Gallery | Overview | The zoom changes the size of the tiles and is kept after a reload |  |  |
| 215 | ⬜ | Gallery | Overview | Open a flashcard, flip it, copy its text and close it with Escape |  |  |
| 216 | ⬜ | Gallery | Overview | Removing the opened flashcard closes it |  |  |
| 217 | ⬜ | Gallery | Overview | Pinch to zoom the gallery | 📱 |  |
| 218 | ⬜ | Gallery | Filters | By text on both sides, in any letter case |  |  |
| 219 | ⬜ | Gallery | Filters | By stage, several at once, and by the Waiting Room, Attempted and Outer Space |  |  |
| 220 | ⬜ | Gallery | Filters | Due today and tomorrow match what the review offers |  |  |
| 221 | ⬜ | Gallery | Filters | With pictures and with audio |  |  |
| 222 | ⬜ | Gallery | Filters | Only the selected ones; the filter is gone when nothing is selected |  |  |
| 223 | ⬜ | Gallery | Filters | Several filters together, and the numbers next to them |  |  |
| 224 | ⬜ | Gallery | Filters | No match shows "No flashcards match the filters", and clearing them brings everything back |  |  |
| 225 | ⬜ | Gallery | Sorting | Every sort option in both directions |  |  |
| 226 | ⬜ | Gallery | Sorting | With and without groups, with and without badges |  |  |
| 227 | ⬜ | Gallery | Sorting | The choice is kept after a reload |  |  |
| 228 | ⬜ | Gallery | Sorting | The menu closes with Escape and a click outside |  |  |
| 229 | ⬜ | Gallery | Selected flashcards | Select one by one, select all visible ones, and clear |  |  |
| 230 | ⬜ | Gallery | Selected flashcards | Select, change the filter, and select more: both are selected |  |  |
| 231 | ⬜ | Gallery | Selected flashcards | Preview and quiz, normal and reversed, and return to the gallery |  |  |
| 232 | ⬜ | Gallery | Selected flashcards | Flashcards in S1 to S7 can't be reviewed from here, and a hint says why |  |  |
| 233 | ⬜ | Gallery | Selected flashcards | Remove several by holding the button; a short click does nothing |  |  |
| 234 | ⬜ | Gallery | Selected flashcards | Move back works only if all selected ones are in Outer Space, and a hint says why |  |  |
| 235 | ⬜ | Gallery | Selected flashcards | When an action fails, everything stays selected and nothing changes |  |  |
| 236 | ⬜ | Gallery | Waiting Room: overview | It shows only waiting flashcards and their number |  |  |
| 237 | ⬜ | Gallery | Waiting Room: overview | When it's empty, it says so, and the actions are disabled |  |  |
| 238 | ⬜ | Gallery | Waiting Room: overview | Open a flashcard, flip it, edit it and close it |  |  |
| 239 | ⬜ | Gallery | Waiting Room: practice | Practice all, only the filtered and only the selected ones: the button shows the right number |  |  |
| 240 | ⬜ | Gallery | Waiting Room: practice | It returns to the Waiting Room, and nothing was launched |  |  |
| 241 | ⬜ | Gallery | Waiting Room: practice | Practice starts from the sidebar and from the actions of the selected ones, as a preview and as a quiz |  |  |
| 242 | ⬜ | Gallery | Waiting Room: move to S1 | All, from the sidebar |  |  |
| 243 | ⬜ | Gallery | Waiting Room: move to S1 | Only the filtered ones, from the sidebar |  |  |
| 244 | ⬜ | Gallery | Waiting Room: move to S1 | Only the selected ones, from the sidebar and from their actions |  |  |
| 245 | ⬜ | Gallery | Waiting Room: move to S1 | The window shows the number, and only a full slide launches | 📱 |  |
| 246 | ⬜ | Gallery | Waiting Room: move to S1 | A slide that stops halfway goes back, and "Not now" launches nothing |  |  |
| 247 | ⬜ | Gallery | Waiting Room: move to S1 | The first launch starts the set's schedule, the second one doesn't start it again |  |  |
| 248 | ⬜ | Gallery | Waiting Room: move to S1 | A suspended set can't launch |  |  |
| 249 | ⬜ | Gallery | Waiting Room: launch schedule | Create one: the sidebar shows the next launch and how long to wait |  |  |
| 250 | ⬜ | Gallery | Waiting Room: launch schedule | Save needs at least one day and one time |  |  |
| 251 | ⬜ | Gallery | Waiting Room: launch schedule | Choose days one by one, by dragging and with the presets |  |  |
| 252 | ⬜ | Gallery | Waiting Room: launch schedule | Add and remove times; times too close to each other and too many times are refused |  |  |
| 253 | ⬜ | Gallery | Waiting Room: launch schedule | Set the number with the field, the buttons and the slider, also above the slider's end |  |  |
| 254 | ⬜ | Gallery | Waiting Room: launch schedule | It launches the right number in the chosen order: oldest, newest, A → Z, Z → A |  |  |
| 255 | ⬜ | Gallery | Waiting Room: launch schedule | It skips the launch when S1 has more flashcards than the limit |  |  |
| 256 | ⬜ | Gallery | Waiting Room: launch schedule | "Liftoff!" offers a reload in an open app, and the flashcards are in S1 after it |  |  |
| 257 | ⬜ | Gallery | Waiting Room: launch schedule | "Liftoff!" doesn't interrupt a review |  |  |
| 258 | ⬜ | Gallery | Waiting Room: launch schedule | A frozen schedule launches nothing, and works again once unfrozen |  |  |
| 259 | ⬜ | Gallery | Waiting Room: launch schedule | Edit it and remove it (Remove needs a hold) |  |  |
| 260 | ⬜ | Gallery | Waiting Room: launch schedule | Cancel keeps the saved schedule |  |  |
| 261 | ⬜ | Gallery | Waiting Room: launch schedule | Switching to another set shows that set's schedule at once |  |  |
| 262 | ⬜ | Gallery | Waiting Room: selecting, filters and sorting | Select, select all, clear and cancel |  |  |
| 263 | ⬜ | Gallery | Waiting Room: selecting, filters and sorting | Remove the selected ones |  |  |
| 264 | ⬜ | Gallery | Waiting Room: selecting, filters and sorting | Filter by text, pictures, audio and "Selected" |  |  |
| 265 | ⬜ | Gallery | Waiting Room: selecting, filters and sorting | Sort A → Z, Z → A, oldest and newest, and keep the choice after a reload |  |  |
| 266 | ⬜ | Calendar | Days | The days before the launch, the launch day, completed, unfinished, missed, coming and vacation days are marked differently |  |  |
| 267 | ✅ | Calendar | Days | Today is marked, and the streak covers the right days |  | `should mark the days of the streak` |
| 268 | ✅ | Calendar | Days | Days show their number and their stages, starting after the launch day |  | `should mark today as completed after the review` |
| 269 | ✅ | Calendar | Days | A set launched on the day it was created marks both on one day |  | `should mark today as completed after the review` |
| 270 | ✅ | Calendar | Days | After a review, today is marked as completed without a reload |  | `should mark today as completed after the review` |
| 271 | ⬜ | Calendar | Days | Another set shows its own days |  |  |
| 272 | ⬜ | Calendar | Browsing | The months change with the buttons, the arrow keys and a swipe | 📱 |  |
| 273 | ⬜ | Calendar | Browsing | The buttons that move the day are hidden from a regular user |  |  |
| 274 | ⬜ | Site | Home page | A visitor sees it, and a logged-in user is sent to the control panel |  |  |
| 275 | ⬜ | Site | Home page | Its buttons lead to the sign-up, the login and the help |  |  |
| 276 | ⬜ | Site | Home page | The sample of the Lightspeed Schedule works |  |  |
| 277 | ⬜ | Site | Help and Website Guide | The help page leads to the emotional support and the Website Guide |  |  |
| 278 | ⬜ | Site | Help and Website Guide | The Website Guide opens without a login |  |  |
| 279 | ⬜ | Site | Emotional support | The mascot answers a click |  |  |
| 280 | ⬜ | Site | Emotional support | Each of the three categories shows its own tips |  |  |
| 281 | ⬜ | Site | Emotional support | The tips change with the buttons and a swipe | 📱 |  |
| 282 | ⬜ | Site | Emotional support | Switching the category starts with its own tips |  |  |
| 283 | ⬜ | Shared | Navigation | The menu shows other entries to a visitor than to a user, and each leads to its page |  |  |
| 284 | ⬜ | Shared | Navigation | Back and Forward of the browser work between all pages |  |  |
| 285 | ⬜ | Shared | Navigation | Every page opens by its address and survives a reload |  |  |
| 286 | ⬜ | Shared | Navigation | Every public page has its own title |  |  |
| 287 | ⬜ | Shared | Navigation | An unknown address answers with 404 |  |  |
| 288 | ⬜ | Shared | Windows | In a window, Escape cancels, Enter confirms, and holding Delete removes |  |  |
| 289 | ⬜ | Shared | Windows | The keys control only the topmost window, not the page under it |  |  |
| 290 | ⬜ | Shared | Windows | Pull a window down to close it | 📱 |  |
| 291 | ⬜ | Shared | Gestures | Open and close the sidebar over the page | 📱 |  |
| 292 | ⬜ | Shared | Gestures | Hold and slide buttons work with a finger | 📱 |  |
| 293 | ⬜ | Shared | Layout | No page scrolls sideways | 📱 |  |
| 294 | ⬜ | Shared | Layout | The main buttons of every page and window are inside the screen | 📱 |  |
| 295 | ⬜ | Shared | Layout | The longest name, the longest flashcard and three-digit counts fit | 📱 |  |
| 296 | ⬜ | Shared | Layout | Rotating the phone keeps the page usable | 📱 |  |
| 297 | ⬜ | Shared | Layout | The pages work with reduced motion | 📱 |  |
