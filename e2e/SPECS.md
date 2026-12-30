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
| 13 | ⬜ | Auth | Sign up | A taken email doesn't reveal that it has an account, neither at the sign-up nor when the email is changed before the verification |  |  |
| 14 | ✅ | Auth | Sign up | Without connection it shows an error, the form keeps its values, and it works once the connection is back |  | `should keep the form without connection and sign up when it is back` |
| 15 | ✅ | Auth | Sign up | If the languages cannot be loaded, an error says so |  | `should tell that the languages could not be loaded` |
| 16 | ✅ | Auth | Sign up | The Back button after the sign-up leads to the code page, not to the form |  | `should not return to the form with the Back button` |
| 17 | ✅ | Auth | Sign up | The link leads to the login page |  | `should lead to the login page` |
| 18 | ✅ | Auth | Verification code | A wrong code uses up one of the three attempts, also after a reload, and the right one still works |  | `should count a wrong code, also after a reload, and still take the right one` |
| 19 | ✅ | Auth | Verification code | Three wrong codes lock the keypad, also after a reload, and a new code unlocks it |  | `should lock the keypad after three wrong codes and unlock it with a new one` |
| 20 | ✅ | Auth | Verification code | An expired code is refused, and a new one works |  | `should refuse an expired code and take a new one` |
| 21 | ✅ | Auth | Verification code | After a resend, the old code no longer works |  | `should refuse the old code after a resend` |
| 22 | ✅ | Auth | Verification code | A double click on resend sends one code |  | `should send one new code on a double click` |
| 23 | ✅ | Auth | Verification code | A new code can be requested whenever no digits are typed: after clearing them and after a wrong code |  | `should offer a new code whenever no digits are typed` |
| 24 | ✅ | Auth | Verification code | C clears the digits typed so far |  | `should clear the typed digits` |
| 25 | ✅ | Auth | Verification code | Log in on another device before the verification, and finish it there with a new code |  | `should verify on another device with a new code` |
| 26 | ✅ | Auth | Verification code | Log out from the code page, log in again, and finish the verification |  | `should log out, log in again and finish the verification` |
| 27 | ✅ | Auth | Verification code | Two users sign up in one browser: each gets their own code |  | `should not mix up two unverified users of one browser` |
| 28 | ✅ | Auth | Verification code | An unverified user is sent to the code page from every page that needs a login, and from the login and sign-up pages |  | `should send an unverified user from every page to the code` |
| 29 | ✅ | Auth | Verification code | A verified user is sent from the code page and the email page to the user page |  | `should send a verified user from the code and the email page to the user page` |
| 30 | ✅ | Auth | Verification code | A visitor who opens the code page learns that there is no code to enter |  | `should tell a visitor that there is no code to enter` |
| 31 | ✅ | Auth | Verification code | Verified in another tab: the code page leads to the user page |  | `should lead from the code page to the user page, verified in another tab` |
| 32 | ✅ | Auth | Verification code | Verified in another tab: the email page leads to the user page |  | `should lead from the email page to the user page, verified in another tab` |
| 33 | ✅ | Auth | Verification code | Five codes can be sent; the sixth is refused, and the fifth still works |  | `should refuse a sixth code, but still take the fifth` |
| 34 | ✅ | Auth | Verification code | With no codes and no attempts left, the keypad stays locked, also after a reload |  | `should lock the keypad when no code and no attempts are left` |
| 35 | ✅ | Auth | Verification code | Without connection, checking a code shows an error, and the code works later |  | `should take the code once the connection is back` |
| 36 | ✅ | Auth | Verification code | Without connection, a resend shows an error and works later |  | `should send a new code once the connection is back` |
| 37 | ✅ | Auth | Verification code | If the state of the code cannot be loaded, an error says so, and the code still works |  | `should take the code even if its state could not be loaded` |
| 38 | ✅ | Auth | Verification code | Change the email: the new address gets the code and logs in, the old address and its code no longer work |  | `should send the code to a changed email and log in with it` |
| 39 | ✅ | Auth | Verification code | Change the email: an empty, wrong or unchanged email shows its message, and Cancel returns to the code |  | `should explain a wrong new email, and return to the code with Cancel` |
| 40 | ✅ | Auth | Verification code | Change the email: a double click sends it once |  | `should send the new email once on a double click` |
| 41 | ✅ | Auth | Verification code | Change the email: a taken one is refused |  | `should refuse to change the email to a taken one` |
| 42 | ✅ | Auth | Verification code | Change the email: after too many codes it is refused, and the old one stays |  | `should keep the email when too many codes were sent` |
| 43 | ✅ | Auth | Verification code | Change the email: without connection it shows an error and works later |  | `should change the email once the connection is back` |
| 44 | ✅ | Auth | Log in | Log in, land on the control panel, and see your flashcard sets |  | `should log in and show the flashcard sets of the user` |
| 45 | ✅ | Auth | Log in | A wrong password and an unknown email show the same error and keep the form, and the right password works after it |  | `should give the same answer to a wrong password and an unknown email` |
| 46 | ✅ | Auth | Log in | Capital letters in the email and spaces around the email and the password don't matter |  | `should ignore capital letters in the email and spaces around both fields` |
| 47 | ✅ | Auth | Log in | An empty form marks both fields and sends nothing; a mark disappears once its field is filled |  | `should mark every empty field and send nothing` |
| 48 | ✅ | Auth | Log in | A wrong email format and a password that is too long (spaces around it do not count) each show their message, until the field is changed |  | `should explain every wrong value until it is changed` |
| 49 | ✅ | Auth | Log in | Show the password and hide it again |  | `should show and hide the password` |
| 50 | ✅ | Auth | Log in | A double click logs in once |  | `should log in once on a double click` |
| 51 | ✅ | Auth | Log in | Enter logs in, and once when it is pressed twice |  | `should log in with Enter, and once when it is pressed twice` |
| 52 | ✅ | Auth | Log in | The links lead to the sign-up and the password reset |  | `should lead to the sign-up and the password reset` |
| 53 | ✅ | Auth | Log in | The Back button after the login leads to the user page and not to the form |  | `should not return to the form with the Back button` |
| 54 | ✅ | Auth | Log in | The login survives a reload and a new tab |  | `should stay logged in after a reload and in a new tab` |
| 55 | ✅ | Auth | Log in | The login survives closing the browser |  | `should stay logged in after the browser is closed` |
| 56 | ✅ | Auth | Log in | A logged-in user who opens the login or sign-up page is sent to the user page |  | `should send a logged-in user from the login and the sign-up page to the user page` |
| 57 | ✅ | Auth | Log in | A login from another time zone changes the time zone of the user |  | `should take over the time zone of the browser` |
| 58 | ✅ | Auth | Log in | Without connection the form is kept, and the login works once it is back |  | `should keep the form without connection and log in when it is back` |
| 59 | ✅ | Auth | Log in | A click on the rocket launches it, and the next one comes |  | `should launch the rocket on a click and bring the next one` |
| 60 | ✅ | Auth | Log out | Say goodbye, count down from 10 to 1, and lead to the login page |  | `should say goodbye and lead to the login page after the countdown` |
| 61 | ✅ | Auth | Log out | "Log in now" leads to the login page without waiting for the countdown |  | `should lead to the login page at once with the button` |
| 62 | ✅ | Auth | Log out | The pages of the user are closed, also for the Back button and a new tab |  | `should close the pages of the user, also for the Back button and a new tab` |
| 63 | ✅ | Auth | Log out | The public pages stay open, the menu leads home, and the countdown doesn't take the visitor away from them |  | `should keep the public pages open` |
| 64 | ✅ | Auth | Log out | The next user in the same browser sees nothing of the previous one, who finds everything again later |  | `should show nothing of the previous user to the next one` |
| 65 | ✅ | Auth | Log out | Data of the previous user that arrives after the logout isn't shown to the next one |  | `should not show the late data of the previous user to the next one` |
| 66 | ✅ | Auth | Log out | The other tabs are logged out at once, and the next user sees nothing of the previous one there |  | `should log out the other tab at once and show nothing of the previous user there` |
| 67 | ✅ | Auth | Log out | Another device stays logged in |  | `should keep the login on another device` |
| 68 | ✅ | Auth | Log out | The link `/logout` logs out too, and a visitor who opens it or reloads the farewell sees it as well |  | `should log out by the link, and say goodbye to a visitor too` |
| 69 | ✅ | Auth | Log out | A slow logout doesn't say goodbye too early, and finishes on the page where the user went meanwhile |  | `should finish a slow logout on the page where the user went meanwhile` |
| 70 | ✅ | Auth | Log out | Without connection it says that the user is still logged in, and "Try again" logs out once it is back |  | `should say that the user is still logged in, and log out when it is back` |
| 71 | ✅ | Auth | Log out | After a failed logout the user can just go on |  | `should let the user go on after a failed logout` |
| 72 | ✅ | Auth | Password reset | Log in with the new password after a reset with the emailed code; the old one is refused |  | `should log in with the new password and not with the old one` |
| 73 | ✅ | Auth | Password reset | A wrong code is refused, and a new one works after it |  | `should refuse a wrong code and take a new one` |
| 74 | ✅ | Auth | Password reset | An unknown email is refused, and the right one works after it |  | `should refuse an unknown email and take the right one after it` |
| 75 | ⬜ | Auth | Password reset | An unknown email doesn't reveal that it has no account |  |  |
| 76 | ✅ | Auth | Password reset | An empty or wrong email is explained; capital letters and spaces around it don't matter |  | `should mark an empty email, explain a wrong one, and ignore capital letters and spaces` |
| 77 | ✅ | Auth | Password reset | The new password follows the same rules as at the sign-up |  | `should mark both empty passwords and explain every wrong one` |
| 78 | ✅ | Auth | Password reset | A password changed after its confirmation is noticed |  | `should notice a password that was changed after its confirmation` |
| 79 | ✅ | Auth | Password reset | Spaces around the new password don't count |  | `should not count the spaces around the new password` |
| 80 | ✅ | Auth | Password reset | A double click sends one code |  | `should send one code on a double click` |
| 81 | ✅ | Auth | Password reset | A double click saves the password once |  | `should save the password once on a double click` |
| 82 | ✅ | Auth | Password reset | Enter sends both forms, once when it is pressed twice |  | `should send both forms with Enter, and once when it is pressed twice` |
| 83 | ✅ | Auth | Password reset | A reload on the code or the password page doesn't lose the progress |  | `should continue after a reload` |
| 84 | ✅ | Auth | Password reset | An expired code offers to start over |  | `should start over when the code has expired` |
| 85 | ✅ | Auth | Password reset | A new code requested after the old one has expired offers to start over |  | `should start over when a new code is requested too late` |
| 86 | ✅ | Auth | Password reset | The password can't be set without a code or too late after it, and the user starts over |  | `should start over when the password is submitted without a code or too late` |
| 87 | ✅ | Auth | Password reset | The Back button after a reset doesn't change the password again |  | `should not change the password again with the Back button` |
| 88 | ✅ | Auth | Password reset | After a corrected email, only its account gets the new password |  | `should change only the account of the corrected email` |
| 89 | ✅ | Auth | Password reset | Someone else is logged in in the same browser: only the account of the email changes |  | `should change the account of the email, even if someone else is logged in` |
| 90 | ✅ | Auth | Password reset | A logged-in user gets from both pages to the user page |  | `should send a logged-in user to the user page` |
| 91 | ✅ | Auth | Password reset | An unverified user can reset the password, and finishes the sign-up after it |  | `should let an unverified user reset the password and finish the sign-up` |
| 92 | ✅ | Auth | Password reset | A sixth code within four hours is refused |  | `should refuse a sixth code` |
| 93 | ✅ | Auth | Password reset | Without connection both forms show an error, and work once it is back |  | `should send both forms once the connection is back` |
| 94 | ⬜ | Auth | Session | When the access token expires, the next action works without a new login |  |  |
| 95 | ⬜ | Auth | Session | When the refresh token is gone too, the user gets to the login page |  |  |
| 96 | ✅ | Auth | Session | After the login has expired, the next user sees nothing of the previous one |  | `should show nothing of the previous user after the login has expired` |
| 97 | ⬜ | Auth | Session | A visitor who opens a protected page gets to the sign-up page, and one who had an account before to the login page |  |  |
| 98 | ⬜ | User | Profile | It shows the name, email, language, registration day and timezone |  |  |
| 99 | ⬜ | User | Profile | Change the name and the language: the greeting changes, and it's kept after a reload |  |  |
| 100 | ⬜ | User | Profile | The email can't be edited |  |  |
| 101 | ⬜ | User | Profile | An empty, too long or wrong name is refused |  |  |
| 102 | ⬜ | User | Profile | Save is disabled until something changes |  |  |
| 103 | ⬜ | User | Profile | The timezone follows the browser's |  |  |
| 104 | ⬜ | Flashcards | Set: create | With the planet scene, when there are no sets yet, with the mouse |  |  |
| 105 | ⬜ | Flashcards | Set: create | With the planet scene, when there are no sets yet, with the keyboard |  |  |
| 106 | ⬜ | Flashcards | Set: create | With the plus button of the sidebar |  |  |
| 107 | ⬜ | Flashcards | Set: create | With the "New flashcard set" card at the end of the list |  |  |
| 108 | ⬜ | Flashcards | Set: create | The new set is selected, empty, and still there after a reload |  |  |
| 109 | ⬜ | Flashcards | Set: create | An empty name, a name over 64 characters, a name with other symbols and a missing language are refused |  |  |
| 110 | ⬜ | Flashcards | Set: create | Cancel and Escape create nothing, and the form is empty the next time; Enter creates the set |  |  |
| 111 | ⬜ | Flashcards | Set: edit | Rename it: the title and the sidebar change |  |  |
| 112 | ⬜ | Flashcards | Set: edit | Change its language |  |  |
| 113 | ⬜ | Flashcards | Set: edit | Save is disabled until something changes, and Cancel brings the old values back |  |  |
| 114 | ⬜ | Flashcards | Set: edit | A wrong name is refused |  |  |
| 115 | ⬜ | Flashcards | Set: edit | The settings of a second set show its own values, not those of the first |  |  |
| 116 | ⬜ | Flashcards | Set: vacation mode | It can't be turned on before the first launch |  |  |
| 117 | ⬜ | Flashcards | Set: vacation mode | Turn it on: the calendar shows a palm, the review and Move to S1 are disabled, and a note says why |  |  |
| 118 | ⬜ | Flashcards | Set: vacation mode | Days pass on vacation: they are days off, and the streak isn't lost |  |  |
| 119 | ⬜ | Flashcards | Set: vacation mode | Turn it off: the review continues where it stopped |  |  |
| 120 | ⬜ | Flashcards | Set: remove | A short click on Remove does nothing, holding it for 4 seconds removes the set |  |  |
| 121 | ⬜ | Flashcards | Set: remove | Another set is opened after the removal |  |  |
| 122 | ⬜ | Flashcards | Set: remove | Removing the last set shows the planet scene again |  |  |
| 123 | ⬜ | Flashcards | Set: remove | A removed set doesn't come back after a reload |  |  |
| 124 | ⬜ | Flashcards | Card: add | Add one: it's in the Waiting Room, and the counts grow |  |  |
| 125 | ⬜ | Flashcards | Card: add | Add several in a row |  |  |
| 126 | ⬜ | Flashcards | Card: add | An empty side and a text over 512 characters are refused |  |  |
| 127 | ✅ | Flashcards | Card: add | A flashcard that already exists in the set shows a hint with its stage |  | `should show where the same flashcard already is` |
| 128 | ⬜ | Flashcards | Card: add | Line breaks, emoji, right-to-left text and `<b>html</b>` are shown exactly as typed |  |  |
| 129 | ⬜ | Flashcards | Card: add | Cancel adds nothing |  |  |
| 130 | ⬜ | Flashcards | Card: edit | Change both sides from the gallery, and see it after a reload |  |  |
| 131 | ⬜ | Flashcards | Card: edit | Editing keeps the stage and the viewed times |  |  |
| 132 | ⬜ | Flashcards | Card: edit | Save is disabled until something changes |  |  |
| 133 | ⬜ | Flashcards | Card: edit | Edit during a review: the deck shows the new text at once |  |  |
| 134 | ⬜ | Flashcards | Card: remove | Holding Remove in the editor removes it, a short click doesn't |  |  |
| 135 | ⬜ | Flashcards | Card: remove | Remove it during a review: the next one comes, and the total shrinks |  |  |
| 136 | ⬜ | Flashcards | Card: remove | Remove the last one during a review: the summary comes, and the clock stops |  |  |
| 137 | ⬜ | Flashcards | Card: pictures | Add a picture to each side, and see it in the gallery and in a review |  |  |
| 138 | ⬜ | Flashcards | Card: pictures | Replace it and remove it |  |  |
| 139 | ⬜ | Flashcards | Card: pictures | A file that is not a picture and one that is too large show an error, and the flashcard stays as it was |  |  |
| 140 | ⬜ | Flashcards | Card: pictures | Open the picture in full size and close it |  |  |
| 141 | ⬜ | Flashcards | Card: pictures | In a review, a flashcard without a picture never shows the previous one's picture |  |  |
| 142 | ⬜ | Flashcards | Card: voice | Record, pause, continue, stop and listen (with the browser's fake microphone) |  |  |
| 143 | ⬜ | Flashcards | Card: voice | The recording is saved, and plays in the gallery and in a review |  |  |
| 144 | ⬜ | Flashcards | Card: voice | Replace it and remove it |  |  |
| 145 | ⬜ | Flashcards | Card: voice | A forbidden microphone doesn't break the editor |  |  |
| 146 | ⬜ | Flashcards | Card: voice | Auto play plays the voice after a flip, and Repeat repeats it |  |  |
| 147 | ⬜ | Flashcards | File: export and import | Export to CSV and XLSX: the file has the set's name and all flashcards |  |  |
| 148 | ⬜ | Flashcards | File: export and import | Import each of the files into an empty set: the same flashcards appear |  |  |
| 149 | ⬜ | Flashcards | File: export and import | Commas, quotes, line breaks and emoji survive an export and import |  |  |
| 150 | ⬜ | Flashcards | File: export and import | Duplicates are counted and skipped, both within the file and with the set |  |  |
| 151 | ⬜ | Flashcards | File: export and import | A file with only duplicates, an empty file and a broken file show an error and can't be uploaded |  |  |
| 152 | ⬜ | Flashcards | File: export and import | Cancel imports nothing, and the same file can be chosen again |  |  |
| 153 | ⬜ | Flashcards | File: export and import | Import 500 flashcards |  |  |
| 154 | ⬜ | Flashcards | Failures | When creating, editing or removing fails, an error is shown, and nothing changes on the screen |  |  |
| 155 | ⬜ | Flashcards | Failures | A double click creates one flashcard, one set and one schedule |  |  |
| 156 | ⬜ | Control Panel | Sidebar | Every set shows its name, language and number of flashcards |  |  |
| 157 | ⬜ | Control Panel | Sidebar | Switching shows the flashcards, counts, day and streak of the chosen set |  |  |
| 158 | ⬜ | Control Panel | Sidebar | The chosen set stays chosen after a reload |  |  |
| 159 | ⬜ | Control Panel | Sidebar | Switching quickly between sets ends with the data of the last one |  |  |
| 160 | ⬜ | Control Panel | Sidebar | With 40 sets the list scrolls, and the last set and the "New flashcard set" card can be reached | 📱 |  |
| 161 | ⬜ | Control Panel | Sidebar | A name of 64 characters doesn't break the list |  |  |
| 162 | ⬜ | Control Panel | Sidebar | The number changes when a flashcard is added or removed |  |  |
| 163 | ⬜ | Control Panel | Sidebar | The sidebar opens and closes, and stays that way after a reload |  |  |
| 164 | ⬜ | Control Panel | Widgets: overview | An empty set: the review, Waiting Room, Attempted and Outer Space are disabled |  |  |
| 165 | ⬜ | Control Panel | Widgets: overview | Every widget shows its count: Waiting Room, Attempted, Outer Space, learning stages |  |  |
| 166 | ⬜ | Control Panel | Widgets: overview | The review list shows the stages and the total for today |  |  |
| 167 | ⬜ | Control Panel | Widgets: overview | When the day is completed, the list shows tomorrow |  |  |
| 168 | ⬜ | Control Panel | Widgets: overview | The learning stages widget opens and closes |  |  |
| 169 | ⬜ | Control Panel | Widgets: overview | The sidebar's language and number of flashcards match the set |  |  |
| 170 | ⬜ | Control Panel | Widgets: overview | The widgets of the control panel don't overlap | 📱 |  |
| 171 | ⬜ | Control Panel | Widgets: actions | Every widget opens its page or window |  |  |
| 172 | ⬜ | Control Panel | Widgets: actions | Before the first launch the day is "–", and the first review is on the next day |  |  |
| 173 | ⬜ | Control Panel | Widgets: actions | A warning appears less than 6 hours before midnight if a review is left, and is gone after the review (with a fake clock) |  |  |
| 174 | ⬜ | Control Panel | Widgets: reverse mode | Holding a review button turns the reverse mode on without starting the review, holding it again turns it off | 📱 |  |
| 175 | ⬜ | Control Panel | Widgets: reverse mode | It's remembered after a reload, separately for each kind of review and each set |  |  |
| 176 | ⬜ | Control Panel | Widgets: reverse mode | A reversed review shows the back side first |  |  |
| 177 | ⬜ | Control Panel | Failures | A set that fails to load shows an error, and a reload helps |  |  |
| 178 | ⬜ | Control Panel | Failures | A set that was removed in another tab shows an error in this one, and a reload helps |  |  |
| 179 | ✅ | Review | Lightspeed: answers | "Know" moves a flashcard one stage up, "Don't know" sends it back to S1 |  | `should move known flashcards up and the others back to S1` |
| 180 | ⬜ | Review | Lightspeed: answers | A flashcard flips with a click, Space and the arrows up and down |  |  |
| 181 | ⬜ | Review | Lightspeed: answers | The counters and the progress bar follow the answers |  |  |
| 182 | ⬜ | Review | Lightspeed: answers | The same flashcard doesn't come twice in one day |  |  |
| 183 | ✅ | Review | Lightspeed: answers | The day is completed after the last answer, and the review is disabled |  | `should lead a flashcard from its creation to the first review` |
| 184 | ⬜ | Review | Lightspeed: answers | The viewed times grow by one |  |  |
| 185 | ✅ | Review | Lightspeed: summary | It shows how many were correct, incorrect and remaining |  | `should count the answers` |
| 186 | ⬜ | Review | Lightspeed: summary | It shows the elapsed time |  |  |
| 187 | ✅ | Review | Lightspeed: summary | The cross opens it early, and Continue returns to the review |  | `should open the summary early and continue` |
| 188 | ⬜ | Review | Lightspeed: summary | Escape opens it early too, and the same flashcard is shown again after Continue |  |  |
| 189 | ⬜ | Review | Lightspeed: summary | The clock doesn't run while the summary is open |  |  |
| 190 | ✅ | Review | Lightspeed: summary | Finish early: the answers are saved, the day is in progress, and the rest can be reviewed later the same day |  | `should finish early and review the rest later` |
| 191 | ✅ | Review | Lightspeed: interruptions | A reload in the middle keeps the answers and offers the rest |  | `should keep the answers after a reload` |
| 192 | ⬜ | Review | Lightspeed: interruptions | The Back button of the browser saves the answers |  |  |
| 193 | ✅ | Review | Lightspeed: interruptions | The server is unreachable for a moment: the review goes on, and no answer is lost |  | `should save the answers once the server is back` |
| 194 | ⬜ | Review | Lightspeed: interruptions | The server stays unreachable: an error tells that the progress isn't saved, and the day isn't completed |  |  |
| 195 | ⬜ | Review | Lightspeed: interruptions | The review can't start without its session: "We couldn't take off", and the flashcards stay as they were |  |  |
| 196 | ⬜ | Review | Lightspeed: interruptions | Hiding the tab pauses the review |  |  |
| 197 | ⬜ | Review | Lightspeed: interruptions | The same review in two tabs counts every answer once |  |  |
| 198 | ⬜ | Review | Lightspeed: stages | A flashcard that is always known goes through S1 to S7 and reaches Outer Space, day by day |  |  |
| 199 | ⬜ | Review | Lightspeed: stages | One that is forgotten in a high stage starts again from S1 |  |  |
| 200 | ⬜ | Review | Lightspeed: stages | Only the flashcards of today's stages come, the others wait |  |  |
| 201 | ✅ | Review | Lightspeed: days | The streak grows with each completed day |  | `should grow the streak every day and start it again after a missed one` |
| 202 | ✅ | Review | Lightspeed: days | A missed day starts it again |  | `should grow the streak every day and start it again after a missed one` |
| 203 | ✅ | Review | Lightspeed: days | A day with nothing to review is completed by opening the set, and the streak grows |  | `should count a day with nothing to review as completed` |
| 204 | ✅ | Review | Lightspeed: days | A flashcard from S3 on isn't due before it has rested long enough |  | `should let a flashcard rest in S3 before it is due again` |
| 205 | ⬜ | Review | Special: attempted | A flashcard that is in S1 after today's review is counted as attempted |  |  |
| 206 | ⬜ | Review | Special: attempted | Review them with Next and Prev: their stage and the day stay the same |  |  |
| 207 | ⬜ | Review | Special: attempted | The next day they are due again and no longer attempted |  |  |
| 208 | ⬜ | Review | Special: Outer Space | The widget says "Void" while it's empty |  |  |
| 209 | ⬜ | Review | Special: Outer Space | Look through the flashcards with Next and Prev: nothing changes its stage |  |  |
| 210 | ⬜ | Review | Special: Outer Space | Holding "Move back" returns a flashcard to the Waiting Room, a short click doesn't |  |  |
| 211 | ⬜ | Review | Special: Outer Space | Moving the last one back shows the summary, and the widget is empty |  |  |
| 212 | ⬜ | Review | Special: Outer Space | The summary shows the viewed and remaining ones, and Continue returns to the deck |  |  |
| 213 | ⬜ | Review | Special: Outer Space | Move several back from the gallery |  |  |
| 214 | ⬜ | Review | Special: Outer Space | A flashcard that was moved back can be launched and reviewed again |  |  |
| 215 | ⬜ | Review | Quiz: start | From the control panel, with any combination of the Waiting Room, Attempted and Outer Space: Start shows the sum |  |  |
| 216 | ⬜ | Review | Quiz: start | Start is disabled while nothing is chosen or the chosen stages are empty |  |  |
| 217 | ⬜ | Review | Quiz: start | From the gallery and from the Waiting Room, with the selected flashcards |  |  |
| 218 | ⬜ | Review | Quiz: start | Cancel forgets the choice |  |  |
| 219 | ⬜ | Review | Quiz: rounds | The missed flashcards come back in the next round, the known ones don't |  |  |
| 220 | ⬜ | Review | Quiz: rounds | Several rounds in a row until nothing is missed: only "Exit Quiz" is left |  |  |
| 221 | ⬜ | Review | Quiz: rounds | A quiz without a mistake ends after the first round |  |  |
| 222 | ⬜ | Review | Quiz: rounds | No quiz answer changes a stage |  |  |
| 223 | ⬜ | Review | Quiz: summary | Round and overall numbers are right after each round |  |  |
| 224 | ⬜ | Review | Quiz: summary | The total time is the sum of the rounds |  |  |
| 225 | ⬜ | Review | Quiz: summary | The cross opens it early, and Continue returns to the quiz |  |  |
| 226 | ⬜ | Review | Quiz: unfinished | Leave in the middle of a round: the control panel offers to continue, with the same round, flashcards and numbers |  |  |
| 227 | ⬜ | Review | Quiz: unfinished | Leave between two rounds and continue with the missed ones |  |  |
| 228 | ⬜ | Review | Quiz: unfinished | A reload in the middle continues the same quiz |  |  |
| 229 | ⬜ | Review | Quiz: unfinished | The offer can be closed, and a new quiz can be started instead |  |  |
| 230 | ⬜ | Review | Quiz: unfinished | A finished quiz isn't offered |  |  |
| 231 | ⬜ | Review | Quiz: unfinished | A flashcard that was removed meanwhile is left out |  |  |
| 232 | ⬜ | Review | Keyboard and gestures | A whole review with the keyboard: flip, answer, open the summary, leave |  |  |
| 233 | ⬜ | Review | Keyboard and gestures | Arrows and Space in a text field don't move the review |  |  |
| 234 | ⬜ | Review | Keyboard and gestures | Swipe right and left to answer; a short or vertical swipe returns the flashcard | 📱 |  |
| 235 | ⬜ | Review | Keyboard and gestures | Swipe between flashcards in a review with Next and Prev | 📱 |  |
| 236 | ⬜ | Review | Keyboard and gestures | A tap flips the flashcard | 📱 |  |
| 237 | ⬜ | Gallery | Overview | Flashcards are grouped by stage, with a number for each |  |  |
| 238 | ⬜ | Gallery | Overview | An empty set says that it has no flashcards |  |  |
| 239 | ⬜ | Gallery | Overview | Pictures replace the text of a tile, and voices are marked |  |  |
| 240 | ⬜ | Gallery | Overview | 500 flashcards load and scroll to the end |  |  |
| 241 | ⬜ | Gallery | Overview | The zoom changes the size of the tiles and is kept after a reload |  |  |
| 242 | ⬜ | Gallery | Overview | Open a flashcard, flip it, copy its text and close it with Escape |  |  |
| 243 | ⬜ | Gallery | Overview | Removing the opened flashcard closes it |  |  |
| 244 | ⬜ | Gallery | Overview | Pinch to zoom the gallery | 📱 |  |
| 245 | ⬜ | Gallery | Filters | By text on both sides, in any letter case |  |  |
| 246 | ⬜ | Gallery | Filters | By stage, several at once, and by the Waiting Room, Attempted and Outer Space |  |  |
| 247 | ⬜ | Gallery | Filters | Due today and tomorrow match what the review offers |  |  |
| 248 | ⬜ | Gallery | Filters | With pictures and with audio |  |  |
| 249 | ⬜ | Gallery | Filters | Only the selected ones; the filter is gone when nothing is selected |  |  |
| 250 | ⬜ | Gallery | Filters | Several filters together, and the numbers next to them |  |  |
| 251 | ⬜ | Gallery | Filters | No match shows "No flashcards match the filters", and clearing them brings everything back |  |  |
| 252 | ⬜ | Gallery | Sorting | Every sort option in both directions |  |  |
| 253 | ⬜ | Gallery | Sorting | With and without groups, with and without badges |  |  |
| 254 | ⬜ | Gallery | Sorting | The choice is kept after a reload |  |  |
| 255 | ⬜ | Gallery | Sorting | The menu closes with Escape and a click outside |  |  |
| 256 | ⬜ | Gallery | Selected flashcards | Select one by one, select all visible ones, and clear |  |  |
| 257 | ⬜ | Gallery | Selected flashcards | Select, change the filter, and select more: both are selected |  |  |
| 258 | ⬜ | Gallery | Selected flashcards | Preview and quiz, normal and reversed, and return to the gallery |  |  |
| 259 | ⬜ | Gallery | Selected flashcards | Flashcards in S1 to S7 can't be reviewed from here, and a hint says why |  |  |
| 260 | ⬜ | Gallery | Selected flashcards | Remove several by holding the button; a short click does nothing |  |  |
| 261 | ⬜ | Gallery | Selected flashcards | Move back works only if all selected ones are in Outer Space, and a hint says why |  |  |
| 262 | ⬜ | Gallery | Selected flashcards | When an action fails, everything stays selected and nothing changes |  |  |
| 263 | ⬜ | Gallery | Waiting Room: overview | It shows only waiting flashcards and their number |  |  |
| 264 | ⬜ | Gallery | Waiting Room: overview | When it's empty, it says so, and the actions are disabled |  |  |
| 265 | ⬜ | Gallery | Waiting Room: overview | Open a flashcard, flip it, edit it and close it |  |  |
| 266 | ⬜ | Gallery | Waiting Room: practice | Practice all, only the filtered and only the selected ones: the button shows the right number |  |  |
| 267 | ⬜ | Gallery | Waiting Room: practice | It returns to the Waiting Room, and nothing was launched |  |  |
| 268 | ⬜ | Gallery | Waiting Room: practice | Practice starts from the sidebar and from the actions of the selected ones, as a preview and as a quiz |  |  |
| 269 | ⬜ | Gallery | Waiting Room: move to S1 | All, from the sidebar |  |  |
| 270 | ⬜ | Gallery | Waiting Room: move to S1 | Only the filtered ones, from the sidebar |  |  |
| 271 | ⬜ | Gallery | Waiting Room: move to S1 | Only the selected ones, from the sidebar and from their actions |  |  |
| 272 | ⬜ | Gallery | Waiting Room: move to S1 | The window shows the number, and only a full slide launches | 📱 |  |
| 273 | ⬜ | Gallery | Waiting Room: move to S1 | A slide that stops halfway goes back, and "Not now" launches nothing |  |  |
| 274 | ⬜ | Gallery | Waiting Room: move to S1 | The first launch starts the set's schedule, the second one doesn't start it again |  |  |
| 275 | ⬜ | Gallery | Waiting Room: move to S1 | A suspended set can't launch |  |  |
| 276 | ⬜ | Gallery | Waiting Room: launch schedule | Create one: the sidebar shows the next launch and how long to wait |  |  |
| 277 | ⬜ | Gallery | Waiting Room: launch schedule | Save needs at least one day and one time |  |  |
| 278 | ⬜ | Gallery | Waiting Room: launch schedule | Choose days one by one, by dragging and with the presets |  |  |
| 279 | ⬜ | Gallery | Waiting Room: launch schedule | Add and remove times; times too close to each other and too many times are refused |  |  |
| 280 | ⬜ | Gallery | Waiting Room: launch schedule | Set the number with the field, the buttons and the slider, also above the slider's end |  |  |
| 281 | ⬜ | Gallery | Waiting Room: launch schedule | It launches the right number in the chosen order: oldest, newest, A → Z, Z → A |  |  |
| 282 | ⬜ | Gallery | Waiting Room: launch schedule | It skips the launch when S1 has more flashcards than the limit |  |  |
| 283 | ⬜ | Gallery | Waiting Room: launch schedule | "Liftoff!" offers a reload in an open app, and the flashcards are in S1 after it |  |  |
| 284 | ⬜ | Gallery | Waiting Room: launch schedule | "Liftoff!" doesn't interrupt a review |  |  |
| 285 | ⬜ | Gallery | Waiting Room: launch schedule | A frozen schedule launches nothing, and works again once unfrozen |  |  |
| 286 | ⬜ | Gallery | Waiting Room: launch schedule | Edit it and remove it (Remove needs a hold) |  |  |
| 287 | ⬜ | Gallery | Waiting Room: launch schedule | Cancel keeps the saved schedule |  |  |
| 288 | ⬜ | Gallery | Waiting Room: launch schedule | Switching to another set shows that set's schedule at once |  |  |
| 289 | ⬜ | Gallery | Waiting Room: selecting, filters and sorting | Select, select all, clear and cancel |  |  |
| 290 | ⬜ | Gallery | Waiting Room: selecting, filters and sorting | Remove the selected ones |  |  |
| 291 | ⬜ | Gallery | Waiting Room: selecting, filters and sorting | Filter by text, pictures, audio and "Selected" |  |  |
| 292 | ⬜ | Gallery | Waiting Room: selecting, filters and sorting | Sort A → Z, Z → A, oldest and newest, and keep the choice after a reload |  |  |
| 293 | ⬜ | Calendar | Days | The days before the launch, the launch day, completed, unfinished, missed, coming and vacation days are marked differently |  |  |
| 294 | ✅ | Calendar | Days | Today is marked, and the streak covers the right days |  | `should mark the days of the streak` |
| 295 | ✅ | Calendar | Days | Days show their number and their stages, starting after the launch day |  | `should mark today as completed after the review` |
| 296 | ✅ | Calendar | Days | A set launched on the day it was created marks both on one day |  | `should mark today as completed after the review` |
| 297 | ✅ | Calendar | Days | After a review, today is marked as completed without a reload |  | `should mark today as completed after the review` |
| 298 | ⬜ | Calendar | Days | Another set shows its own days |  |  |
| 299 | ⬜ | Calendar | Browsing | The months change with the buttons, the arrow keys and a swipe | 📱 |  |
| 300 | ⬜ | Calendar | Browsing | The buttons that move the day are hidden from a regular user |  |  |
| 301 | ⬜ | Site | Home page | A visitor sees it, and a logged-in user is sent to the control panel |  |  |
| 302 | ⬜ | Site | Home page | Its buttons lead to the sign-up, the login and the help |  |  |
| 303 | ⬜ | Site | Home page | The sample of the Lightspeed Schedule works |  |  |
| 304 | ⬜ | Site | Help and Website Guide | The help page leads to the emotional support and the Website Guide |  |  |
| 305 | ⬜ | Site | Help and Website Guide | The Website Guide opens without a login |  |  |
| 306 | ⬜ | Site | Emotional support | The mascot answers a click |  |  |
| 307 | ⬜ | Site | Emotional support | Each of the three categories shows its own tips |  |  |
| 308 | ⬜ | Site | Emotional support | The tips change with the buttons and a swipe | 📱 |  |
| 309 | ⬜ | Site | Emotional support | Switching the category starts with its own tips |  |  |
| 310 | ⬜ | Shared | Navigation | The menu shows other entries to a visitor than to a user, and each leads to its page |  |  |
| 311 | ⬜ | Shared | Navigation | Back and Forward of the browser work between all pages |  |  |
| 312 | ⬜ | Shared | Navigation | Every page opens by its address and survives a reload |  |  |
| 313 | ⬜ | Shared | Navigation | Every public page has its own title |  |  |
| 314 | ⬜ | Shared | Navigation | An unknown address answers with 404 |  |  |
| 315 | ⬜ | Shared | Windows | In a window, Escape cancels, Enter confirms, and holding Delete removes |  |  |
| 316 | ⬜ | Shared | Windows | The keys control only the topmost window, not the page under it |  |  |
| 317 | ⬜ | Shared | Windows | Pull a window down to close it | 📱 |  |
| 318 | ⬜ | Shared | Gestures | Open and close the sidebar over the page | 📱 |  |
| 319 | ⬜ | Shared | Gestures | Hold and slide buttons work with a finger | 📱 |  |
| 320 | ⬜ | Shared | Layout | No page scrolls sideways | 📱 |  |
| 321 | ⬜ | Shared | Layout | The main buttons of every page and window are inside the screen | 📱 |  |
| 322 | ⬜ | Shared | Layout | The longest name, the longest flashcard and three-digit counts fit | 📱 |  |
| 323 | ⬜ | Shared | Layout | Rotating the phone keeps the page usable | 📱 |  |
| 324 | ⬜ | Shared | Layout | The pages work with reduced motion | 📱 |  |
