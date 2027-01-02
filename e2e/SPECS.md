# End-to-end specs

✅ has a test, ⬜ doesn't have one yet, 📱 also runs on a phone screen with touch. **Feature** is a folder in `frontend/src/features`, or Shared for what spans the whole app. The calendar belongs to Control Panel, as one of its widgets. How to write the tests: [CLAUDE.md](CLAUDE.md).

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
| 62 | ✅ | Auth | Log out | The sidebar of the user page has a logout too, which can be reached only while it is open |  | `should log out with the button of the sidebar, which only an open sidebar has` |
| 63 | ✅ | Auth | Log out | The pages of the user are closed, also for the Back button and a new tab |  | `should close the pages of the user, also for the Back button and a new tab` |
| 64 | ✅ | Auth | Log out | The public pages stay open, the menu leads home, and the countdown doesn't take the visitor away from them |  | `should keep the public pages open` |
| 65 | ✅ | Auth | Log out | The next user in the same browser sees nothing of the previous one, who finds everything again later |  | `should show nothing of the previous user to the next one` |
| 66 | ✅ | Auth | Log out | Data of the previous user that arrives after the logout isn't shown to the next one |  | `should not show the late data of the previous user to the next one` |
| 67 | ✅ | Auth | Log out | The other tabs are logged out at once, and the next user sees nothing of the previous one there |  | `should log out the other tab at once and show nothing of the previous user there` |
| 68 | ✅ | Auth | Log out | Another device stays logged in |  | `should keep the login on another device` |
| 69 | ✅ | Auth | Log out | The link `/logout` logs out too, and a visitor who opens it or reloads the farewell sees it as well |  | `should log out by the link, and say goodbye to a visitor too` |
| 70 | ✅ | Auth | Log out | A slow logout doesn't say goodbye too early, and finishes on the page where the user went meanwhile |  | `should finish a slow logout on the page where the user went meanwhile` |
| 71 | ✅ | Auth | Log out | Without connection it says that the user is still logged in, and "Try again" logs out once it is back |  | `should say that the user is still logged in, and log out when it is back` |
| 72 | ✅ | Auth | Log out | After a failed logout the user can just go on |  | `should let the user go on after a failed logout` |
| 73 | ✅ | Auth | Password reset | Log in with the new password after a reset with the emailed code; the old one is refused |  | `should log in with the new password and not with the old one` |
| 74 | ✅ | Auth | Password reset | A wrong code is refused, and a new one works after it |  | `should refuse a wrong code and take a new one` |
| 75 | ✅ | Auth | Password reset | An unknown email is refused, and the right one works after it |  | `should refuse an unknown email and take the right one after it` |
| 76 | ⬜ | Auth | Password reset | An unknown email doesn't reveal that it has no account |  |  |
| 77 | ✅ | Auth | Password reset | An empty or wrong email is explained; capital letters and spaces around it don't matter |  | `should mark an empty email, explain a wrong one, and ignore capital letters and spaces` |
| 78 | ✅ | Auth | Password reset | The new password follows the same rules as at the sign-up |  | `should mark both empty passwords and explain every wrong one` |
| 79 | ✅ | Auth | Password reset | A password changed after its confirmation is noticed |  | `should notice a password that was changed after its confirmation` |
| 80 | ✅ | Auth | Password reset | Spaces around the new password don't count |  | `should not count the spaces around the new password` |
| 81 | ✅ | Auth | Password reset | A double click sends one code |  | `should send one code on a double click` |
| 82 | ✅ | Auth | Password reset | A double click saves the password once |  | `should save the password once on a double click` |
| 83 | ✅ | Auth | Password reset | Enter sends both forms, once when it is pressed twice |  | `should send both forms with Enter, and once when it is pressed twice` |
| 84 | ✅ | Auth | Password reset | A reload on the code or the password page doesn't lose the progress |  | `should continue after a reload` |
| 85 | ✅ | Auth | Password reset | An expired code offers to start over |  | `should start over when the code has expired` |
| 86 | ✅ | Auth | Password reset | A new code requested after the old one has expired offers to start over |  | `should start over when a new code is requested too late` |
| 87 | ✅ | Auth | Password reset | The password can't be set without a code or too late after it, and the user starts over |  | `should start over when the password is submitted without a code or too late` |
| 88 | ✅ | Auth | Password reset | The Back button after a reset doesn't change the password again |  | `should not change the password again with the Back button` |
| 89 | ✅ | Auth | Password reset | After a corrected email, only its account gets the new password |  | `should change only the account of the corrected email` |
| 90 | ✅ | Auth | Password reset | Someone else is logged in in the same browser: only the account of the email changes |  | `should change the account of the email, even if someone else is logged in` |
| 91 | ✅ | Auth | Password reset | A logged-in user gets from both pages to the user page |  | `should send a logged-in user to the user page` |
| 92 | ✅ | Auth | Password reset | An unverified user can reset the password, and finishes the sign-up after it |  | `should let an unverified user reset the password and finish the sign-up` |
| 93 | ✅ | Auth | Password reset | A sixth code within four hours is refused |  | `should refuse a sixth code` |
| 94 | ✅ | Auth | Password reset | Without connection both forms show an error, and work once it is back |  | `should send both forms once the connection is back` |
| 95 | ✅ | Auth | Password reset | The link on both pages leads back to the login page, and the old password still works |  | `should lead back to the login page and keep the old password` |
| 96 | ✅ | Auth | Password reset | Leaving the password page through the link ends the reset, and a new code is needed |  | `should need a new code after leaving for the login page` |
| 97 | ✅ | Auth | Password reset | A login with the old password ends the reset too, and a new code is needed even after a logout |  | `should need a new code after a login with the old password` |
| 98 | ✅ | Auth | Session | An expired access token goes unnoticed: the next action, a reload and a new tab work without a new login |  | `should go on without a new login when the access token expires` |
| 99 | ✅ | Auth | Session | No answer is lost when the access token expires during a review |  | `should save the answers when the access token expires during a review` |
| 100 | ✅ | Auth | Session | A login that is used for longer than a month still renews its token, and leads to the login page once it expires |  | `should keep a login that is in use for longer than a month` |
| 101 | ✅ | Auth | Session | When the token can't be renewed because of the connection, the user stays logged in and repeats the action later |  | `should keep the login when the token can not be renewed at the moment` |
| 102 | ✅ | Auth | Session | When the server can't be reached at the start, the app says so instead of staying empty, and a reload brings the user back |  | `should say that the server is not reachable when the app starts` |
| 103 | ✅ | Auth | Session | When the login has expired, the user gets to the login page, and sees everything again after it |  | `should lead to the login page when the login has expired, and show everything after it` |
| 104 | ✅ | Auth | Session | When the login expires during a review, a message says so, the saved answers are kept, and the rest is reviewed after the login |  | `should keep the saved answers when the login expires during a review` |
| 105 | ✅ | Auth | Session | When the login expires, an open window closes and doesn't come back after the login |  | `should close an open window when the login has expired` |
| 106 | ✅ | Auth | Session | The public pages stay open after the login has expired |  | `should keep the public pages open when the login has expired` |
| 107 | ✅ | Auth | Session | When the login expires during an action, a message says so on the login page, and the next user sees nothing of the previous one |  | `should show nothing of the previous user after the login has expired` |
| 108 | ✅ | Auth | Session | The same in the other tab: it switches to the next user |  | `should show the new user in the other tab too when the login has expired` |
| 109 | ✅ | Auth | Session | When the same user logs in again in another tab, the first one goes on and keeps what was typed |  | `should go on in the first tab when the same user logs in again in another one` |
| 110 | ✅ | Auth | Session | When two users log in in two tabs, both tabs show the last one |  | `should show the user who logged in last in both tabs` |
| 111 | ✅ | Auth | Session | A visitor who opens any protected page gets to the sign-up page, and one who had an account before to the login page |  | `should send a visitor from a protected page to the sign-up, and to the login after the first login` |
| 112 | ✅ | User | Profile | It shows the name, email, language, registration day and timezone |  | `should show who is logged in` |
| 113 | ✅ | User | Profile | The welcome text counts the days since the registration |  | `should count the days since the registration` |
| 114 | ✅ | User | Profile | Change the name and the language: the greeting changes, and it's kept after a reload |  | `should save a new name and language` |
| 115 | ✅ | User | Profile | A name can have up to 64 characters |  | `should save a name of 64 characters` |
| 116 | ✅ | User | Profile | Spaces around the name don't count: they are not saved, and alone they are no change |  | `should not count the spaces around the name` |
| 117 | ✅ | User | Profile | The email can't be edited |  | `should not let the user edit the email` |
| 118 | ✅ | User | Profile | An empty, too long or wrong name is refused until it is changed |  | `should refuse a wrong name until it is changed` |
| 119 | ✅ | User | Profile | Save is disabled until something changes, and again when the old values are back |  | `should offer to save only when something is changed` |
| 120 | ✅ | User | Profile | Enter in the name field saves like the button, but not Enter in the language list |  | `should save with Enter in the name field, but not in the language list` |
| 121 | ✅ | User | Profile | A double click saves once |  | `should save once on a double click` |
| 122 | ✅ | User | Profile | What is typed during a slow save stays and can be saved after it |  | `should keep what is typed during a slow save` |
| 123 | ✅ | User | Profile | If the languages arrive late, the form still appears |  | `should show the form when the languages arrive late` |
| 124 | ✅ | User | Profile | Changes that were not saved are gone after leaving the page |  | `should forget the changes that were not saved` |
| 125 | ✅ | User | Profile | Two open tabs: saving changes only what was edited, and the changes of the other tab show up |  | `should change only what was edited, and take over the changes of another tab` |
| 126 | ✅ | User | Profile | The timezone follows the browser's, and saving the profile keeps it |  | `should take over the timezone of the browser` |
| 127 | ✅ | User | Profile | Without connection an error says so, the changes stay in the form, and are saved once it is back |  | `should keep the changes and save them when it is back` |
| 128 | ✅ | User | Profile | If the languages cannot be loaded, an error says so, and a reload brings the form |  | `should tell that the languages could not be loaded, and show the form after a reload` |
| 129 | ✅ | Flashcards | Set: create | With a click on the planet, when there are no sets yet |  | `should create the first set with a click on the planet` |
| 130 | ✅ | Flashcards | Set: create | With the keyboard only, the language included |  | `should create the first set with the keyboard only` |
| 131 | ✅ | Flashcards | Set: create | With the plus button of the sidebar |  | `should create a set with the plus button of the sidebar` |
| 132 | ✅ | Flashcards | Set: create | With the "New flashcard set" card at the end of the list |  | `should create a set with the card at the end of the list` |
| 133 | ✅ | Flashcards | Set: create | With a tap on the planet and on the plus button | 📱 | `should create sets with a tap on the planet and on the plus button` |
| 134 | ✅ | Flashcards | Set: create | The new set is selected, empty, and still there after a reload |  | `should open the new set, which is empty, also after a reload` |
| 135 | ✅ | Flashcards | Set: create | A new set comes at the top of the sidebar's list, and a reload orders the sets by name |  | `should put a new set at the top, and order the sets by name after a reload` |
| 136 | ✅ | Flashcards | Set: create | Two sets can have the same name |  | `should allow two sets with the same name` |
| 137 | ✅ | Flashcards | Set: create | An empty name, a name over 64 characters, a name with other symbols and a missing language are refused until they are changed |  | `should refuse a wrong name and a missing language until they are changed` |
| 138 | ✅ | Flashcards | Set: create | A name of 64 characters fits, and the spaces around it don't count |  | `should take a name of 64 characters, without the spaces around it` |
| 139 | ✅ | Flashcards | Set: create | Cancel, the cross and Escape create nothing, also Enter on Cancel, and the form is empty the next time |  | `should create nothing when the window is closed, and forget what was typed` |
| 140 | ✅ | Flashcards | Set: create | Enter creates the set, but not while the language is chosen |  | `should create the set with Enter, but not while the language is chosen` |
| 141 | ✅ | Flashcards | Set: create | Escape in the language list closes only the list |  | `should close only the language list with Escape` |
| 142 | ✅ | Flashcards | Set: create | A double click on Create creates one set |  | `should create one set on a double click` |
| 143 | ✅ | Flashcards | Set: create | During a slow save the window can't be closed, and it closes by itself after it |  | `should keep the window until a slow save is done` |
| 144 | ✅ | Flashcards | Set: create | The data of the old set arrives after the new one is created: the new one stays open |  | `should not go back to the old set when its data arrives late` |
| 145 | ✅ | Flashcards | Set: create | A picture added right after creating the first set is shown |  | `should show a picture that is added right after creating the first set` |
| 146 | ✅ | Flashcards | Set: create | Without connection the form is kept, and one set is created when it is back |  | `should keep the window without connection, and create one set when it is back` |
| 147 | ✅ | Flashcards | Set: create | The set is saved, but its day fails to load: an error, and no second set |  | `should not offer to create the set again when only its day could not be loaded` |
| 148 | ✅ | Flashcards | Set: create | The sets could not be loaded: a new one is created, and all of them appear |  | `should create a set and show all of them when they could not be loaded before` |
| 149 | ✅ | Flashcards | Set: edit | Rename it: the title, the sidebar and the gallery change, and a reload orders the sets by name |  | `should show the new name in the title, the sidebar and the gallery` |
| 150 | ✅ | Flashcards | Set: edit | Change its language |  | `should change the language` |
| 151 | ✅ | Flashcards | Set: edit | Change both with taps | 📱 | `should change the name and the language with taps` |
| 152 | ✅ | Flashcards | Set: edit | Save is disabled until something really changes: not by spaces, nor by changing it back |  | `should offer to save only a real change` |
| 153 | ✅ | Flashcards | Set: edit | Cancel, the cross and Escape save nothing and bring the old values back, also Enter on Cancel |  | `should bring the old values back when the window is closed` |
| 154 | ✅ | Flashcards | Set: edit | An empty name, a name over 64 characters and a name with other symbols are refused until they are changed |  | `should refuse a wrong name until it is changed` |
| 155 | ✅ | Flashcards | Set: edit | A name of 64 characters fits, and the spaces around it don't count |  | `should take a new name of 64 characters, without the spaces around it` |
| 156 | ✅ | Flashcards | Set: edit | The settings of a second set show its own values, not those of the first |  | `should show the values of the other set after switching to it` |
| 157 | ✅ | Flashcards | Set: edit | Enter saves, but not while the language is chosen |  | `should save with Enter, but not while the language is chosen` |
| 158 | ✅ | Flashcards | Set: edit | During a slow save the window can't be closed nor the set removed, and it closes by itself after it |  | `should keep the window until a slow change is saved` |
| 159 | ✅ | Flashcards | Set: edit | A double click opens the window, and a double click on Save saves once |  | `should open the window and save once on a double click` |
| 160 | ✅ | Flashcards | Set: edit | Renaming in an old tab keeps the language and the vacation mode that were changed in another tab |  | `should change only what was edited, and keep the changes of another tab` |
| 161 | ✅ | Flashcards | Set: edit | Without a set the settings can't be opened |  | `should have no settings without a set` |
| 162 | ✅ | Flashcards | Set: edit | Without connection the changes stay in the form, and are saved when it is back |  | `should keep the change without connection, and save it when it is back` |
| 163 | ✅ | Flashcards | Set: edit | The set was removed on another device: an error, and a reload opens another set |  | `should not save a set that was removed on another device` |
| 164 | ✅ | Flashcards | Set: edit | The languages could not be loaded: the set can still be renamed |  | `should rename the set although the languages could not be loaded` |
| 165 | ✅ | Flashcards | Set: vacation mode | It can't be turned on before the first launch, and can right after it |  | `should offer the vacation mode only after the first launch` |
| 166 | ✅ | Flashcards | Set: vacation mode | Turn it on: the calendar shows a palm, also after a reload, the review and Move to S1 are disabled, and a note says why |  | `should pause the review and the launches` |
| 167 | ✅ | Flashcards | Set: vacation mode | Days pass on vacation: they are days off, and the streak isn't lost |  | `should keep the streak during the days off` |
| 168 | ✅ | Flashcards | Set: vacation mode | Turn it off: the next day the review continues where it stopped, the streak grows, and the calendar stars only the completed days |  | `should continue the next day where the vacation began` |
| 169 | ✅ | Flashcards | Set: vacation mode | The page stays open during the whole vacation: its days are still days off after turning it off |  | `should count the days off although the page stayed open during them` |
| 170 | ✅ | Flashcards | Set: vacation mode | A completed day and the launch day stay as they were |  | `should keep a completed day and the launch day as they were` |
| 171 | ✅ | Flashcards | Set: vacation mode | Turn it on during a review and off on the same day: the rest can be reviewed |  | `should continue a started review when coming back on the same day` |
| 172 | ✅ | Flashcards | Set: vacation mode | Change the name, the language and the vacation mode in one go |  | `should save a new name and language together with the vacation mode` |
| 173 | ✅ | Flashcards | Set: vacation mode | It starts only with Save: not when it is switched back, nor after Cancel |  | `should not go on vacation until it is saved` |
| 174 | ✅ | Flashcards | Set: vacation mode | Two sets: only one is on vacation |  | `should send only one set on vacation` |
| 175 | ✅ | Flashcards | Set: vacation mode | On vacation flashcards can be added, and a quiz played |  | `should let add flashcards and play a quiz` |
| 176 | ✅ | Flashcards | Set: vacation mode | On vacation a flashcard can be moved back from Outer Space |  | `should let move flashcards back from Outer Space` |
| 177 | ✅ | Flashcards | Set: vacation mode | On vacation selected flashcards can be moved back in the gallery |  | `should let move selected flashcards back in the gallery` |
| 178 | ✅ | Flashcards | Set: vacation mode | The reminder of an unfinished review doesn't appear on vacation (with a fake clock) |  | `should not remind of the review in the evening` |
| 179 | ✅ | Flashcards | Set: vacation mode | Turn it on with the keyboard |  | `should switch on with the keyboard` |
| 180 | ✅ | Flashcards | Set: vacation mode | Turn it on and off with taps | 📱 | `should go on vacation and come back with taps` |
| 181 | ✅ | Flashcards | Set: vacation mode | It was already turned on or off in another tab: the old tab accepts the same change |  | `should accept the same change from an old tab` |
| 182 | ✅ | Flashcards | Set: vacation mode | It was turned on in another tab: the old tab can't start the review, and the flashcards stay as they were |  | `should not start the review in an old tab` |
| 183 | ✅ | Flashcards | Set: vacation mode | The answer of the server gets lost: the set is on vacation, without an error |  | `should go on vacation although the answer of the server got lost` |
| 184 | ✅ | Flashcards | Set: vacation mode | Without connection the choice stays in the form, and is saved when it is back |  | `should keep the choice without connection, and save it when it is back` |
| 185 | ✅ | Flashcards | Set: remove | A short click on Remove does nothing, holding it for 4 seconds removes the set |  | `should remove the set only when the button is held for 4 seconds` |
| 186 | ✅ | Flashcards | Set: remove | The pointer leaves the button, or Escape closes the window during the hold: nothing is removed |  | `should not remove the set when the hold is interrupted` |
| 187 | ✅ | Flashcards | Set: remove | Holding Delete removes it too, but not while the name is typed |  | `should remove the set by holding Delete, but not while typing` |
| 188 | ✅ | Flashcards | Set: remove | The first set of the list is opened after the removal, and the removed one doesn't come back after a reload |  | `should open the first set of the list, and not bring the removed one back` |
| 189 | ✅ | Flashcards | Set: remove | Two sets in a row: after the last one the planet scene is back, and a new set with the same name is empty |  | `should show the planet again after the last set, and let create a new one` |
| 190 | ✅ | Flashcards | Set: remove | A set with 30 flashcards, which the server only archives, is gone too |  | `should remove a set with many flashcards` |
| 191 | ✅ | Flashcards | Set: remove | A set on vacation can be removed, and the next one isn't on vacation |  | `should remove a set on vacation, and open the next one without it` |
| 192 | ✅ | Flashcards | Set: remove | The name and the language typed before the removal don't show up in the next set |  | `should not carry what was typed over to the next set` |
| 193 | ✅ | Flashcards | Set: remove | During a slow removal the window can't be closed nor saved, and it closes by itself after it |  | `should keep the window until a slow removal is done` |
| 194 | ✅ | Flashcards | Set: remove | The next set loads slowly: its name is shown already, and no planet scene in between |  | `should close the window and show the next set while it is loading` |
| 195 | ✅ | Flashcards | Set: remove | Without connection the set stays, and can be removed when it is back |  | `should keep the set without connection, and remove it when it is back` |
| 196 | ✅ | Flashcards | Set: remove | The answer of the server gets lost: the set is removed, without an error |  | `should remove the set although the answer of the server got lost` |
| 197 | ✅ | Flashcards | Set: remove | It was already removed in another tab: the old tab removes it too, without an error |  | `should remove a set that is already removed in another tab` |
| 198 | ✅ | Flashcards | Set: remove | The next set fails to load: an error, the removed set is gone, and the next one can be opened again |  | `should remove the set although the next one fails to load` |
| 199 | ✅ | Flashcards | Set: remove | Hold Remove with a finger; sliding off the button cancels it | 📱 | `should remove the set with a finger, but not when it slides off` |
| 200 | ✅ | Flashcards | Card: add | A new one is in the Waiting Room of the open set, and the counts grow, also after a reload |  | `should put a new flashcard into the Waiting Room of the open set` |
| 201 | ✅ | Flashcards | Card: add | Several in a row with the infinite loop and the keyboard only, and the loop is off the next time |  | `should add several flashcards in a row with the keyboard` |
| 202 | ✅ | Flashcards | Card: add | An empty side and a text over 512 characters are refused until they are changed |  | `should refuse an empty and a too long side until they are changed` |
| 203 | ✅ | Flashcards | Card: add | A text of 512 characters fits, and the spaces around it don't count |  | `should take 512 characters, without the spaces around them` |
| 204 | ✅ | Flashcards | Card: add | A flashcard that already exists in the set shows a hint with its stage |  | `should show where the same flashcard already is` |
| 205 | ✅ | Flashcards | Card: add | The same flashcard can be added anyway, and one that was just added shows the hint too |  | `should allow the same flashcard again, and also show a hint for one that was just added` |
| 206 | ✅ | Flashcards | Card: add | Line breaks, spaces, emoji, right-to-left text and `<b>html</b>` are shown exactly as typed |  | `should show the text exactly as it was typed` |
| 207 | ✅ | Flashcards | Card: add | The punctuation of a right-to-left text is on its left, in the gallery and on both sides |  | `should end a right-to-left text on the left` |
| 208 | ✅ | Flashcards | Card: add | Cancel, the cross and Escape add nothing, also Enter on Cancel, and the form is empty the next time |  | `should add nothing when the window is closed, and forget what was typed` |
| 209 | ✅ | Flashcards | Card: add | Enter adds a line, Ctrl + Enter adds the flashcard |  | `should add a line with Enter, and the flashcard with Ctrl + Enter` |
| 210 | ✅ | Flashcards | Card: add | Full size: Escape leaves only it, and an error of the other side isn't hidden |  | `should type in full size, leave it with Escape, and show an error of the other side` |
| 211 | ✅ | Flashcards | Card: add | A double click on Create adds one flashcard |  | `should add one flashcard on a double click` |
| 212 | ✅ | Flashcards | Card: add | During a slow save the window can't be closed, and it closes by itself after it |  | `should keep the window until a slow save is done` |
| 213 | ✅ | Flashcards | Card: add | Several in a row with a slow save: what is typed next isn't lost |  | `should not lose what is typed during a slow save` |
| 214 | ✅ | Flashcards | Card: add | Without connection the text is kept, and one flashcard is added when it is back |  | `should keep the text without connection, and add one flashcard when it is back` |
| 215 | ✅ | Flashcards | Card: add | The last step fails: an error is shown, nothing is added, and Create again adds one |  | `should add the flashcard with the next try when its last step fails` |
| 216 | ✅ | Flashcards | Card: add | The server adds a flashcard, but its answer gets lost or comes too late: there is no second one after a retry |  | `should add one flashcard when an answer of the server gets lost or comes too late` |
| 217 | ✅ | Flashcards | Card: add | Several in a row with taps, and the full size covers the whole window | 📱 | `should add several flashcards with taps, one of them in full size` |
| 218 | ✅ | Flashcards | Card: add | Swiping the window down adds nothing, and during a slow save it comes back | 📱 | `should add nothing when the window is swiped down, and bring it back during a slow save` |
| 219 | ✅ | Flashcards | Card: edit | Change both sides from the gallery, and see them on the open flashcard, on its tile, and after a reload |  | `should change both sides in the gallery` |
| 220 | ✅ | Flashcards | Card: edit | Editing keeps the stage and the viewed times |  | `should keep the stage and the viewed times` |
| 221 | ✅ | Flashcards | Card: edit | Save is disabled until something changes, and again when the old text is back |  | `should save only when something has changed` |
| 222 | ✅ | Flashcards | Card: edit | An empty side and a text over 512 characters are refused until they are changed |  | `should refuse an empty and a too long side until they are changed` |
| 223 | ✅ | Flashcards | Card: edit | Cancel, the cross and Escape change nothing, also Enter on Cancel, and the old text is back the next time |  | `should change nothing when the window is closed, and forget what was typed` |
| 224 | ✅ | Flashcards | Card: edit | Edit during a review: the deck shows the new text at once, and the answer keeps it |  | `should show the new text at once in a review, and keep it after the answer` |
| 225 | ✅ | Flashcards | Card: edit | The keys that answer, flip and leave a review don't do it while the window is open |  | `should not answer or leave the review with the keys pressed in the window` |
| 226 | ✅ | Flashcards | Card: edit | Another browser tab during a review pauses it, but the typed text stays |  | `should keep the text when the user looks something up in another browser tab during a review` |
| 227 | ✅ | Flashcards | Card: edit | A flashcard that was just answered and is sliding away can't be edited |  | `should not open for a flashcard that is already leaving` |
| 228 | ✅ | Flashcards | Card: edit | In the reverse mode the sides aren't mixed up, and the new text is there on the way back |  | `should edit the right sides when the back side is shown first, and keep them on the way back` |
| 229 | ✅ | Flashcards | Card: edit | During a slow save the window can't be closed, and a double click on Save saves once |  | `should keep the window until a slow save is done, and save once` |
| 230 | ✅ | Flashcards | Card: edit | Two open tabs: saving changes only the edited side |  | `should change only the edited side, and keep the change of another tab` |
| 231 | ✅ | Flashcards | Card: edit | Without connection the text is kept, and saved when it is back |  | `should keep the text without connection, and save it when it is back` |
| 232 | ✅ | Flashcards | Card: edit | The server saves the text, but its answer gets lost: no error is shown |  | `should save the text when the answer of the server gets lost` |
| 233 | ✅ | Flashcards | Card: edit | The flashcard was removed in another tab: an error is shown, and the window can be closed |  | `should show an error when the flashcard was removed in another tab` |
| 234 | ✅ | Flashcards | Card: edit | With taps, and swiping the window down changes nothing | 📱 | `should change a flashcard with taps, but not when the window is swiped down` |
| 235 | ✅ | Flashcards | Card: remove | Holding Remove in the editor removes it; a short click, sliding off the button or Escape doesn't |  | `should remove the flashcard only when the button is held` |
| 236 | ✅ | Flashcards | Card: remove | Holding Delete removes it too, but not while typing |  | `should remove the flashcard by holding Delete, but not while typing` |
| 237 | ✅ | Flashcards | Card: remove | The numbers of the control panel and the Waiting Room shrink, and the same flashcard can be added again |  | `should be gone from the control panel too, and can be added again` |
| 238 | ✅ | Flashcards | Card: remove | What was typed before the removal doesn't show up in the next flashcard |  | `should forget what was typed, and not mark the next flashcard as wrong` |
| 239 | ✅ | Flashcards | Card: remove | Remove it on vacation |  | `should remove a flashcard on vacation` |
| 240 | ✅ | Flashcards | Card: remove | Remove it during a review: the next one comes, and the total shrinks |  | `should show the next flashcard in a review, and not count the removed one` |
| 241 | ✅ | Flashcards | Card: remove | Remove the last one during a review: the summary comes, and the clock stops |  | `should show the summary and stop the clock when the last one is removed in a review` |
| 242 | ✅ | Flashcards | Card: remove | Remove the only one during a review: the day is completed, and the streak grows |  | `should complete the day when the only flashcard is removed in a review` |
| 243 | ✅ | Flashcards | Card: remove | Remove a viewed one in Outer Space: it's no longer counted as viewed |  | `should not count a viewed flashcard that is removed in Outer Space` |
| 244 | ✅ | Flashcards | Card: remove | Remove the only one in Outer Space: there is nothing to continue |  | `should only offer to finish when nothing is left in Outer Space` |
| 245 | ✅ | Flashcards | Card: remove | Remove one in Outer Space before its view is saved: the views of the others are saved without an error |  | `should go on without an error when the removed flashcard is not saved as viewed yet` |
| 246 | ✅ | Flashcards | Card: remove | Remove the last one in a quiz: the round ends with its time, and the next one has only the missed ones |  | `should end the round when the last one is removed in a quiz, and repeat only the missed ones` |
| 247 | ✅ | Flashcards | Card: remove | A slow removal: the window stays until it's done, and no other flashcard is skipped |  | `should keep the window until a slow removal is done, and not skip the next flashcard` |
| 248 | ✅ | Flashcards | Card: remove | No connection: an error, the flashcard stays, and it can be removed later |  | `should keep the flashcard without connection, and remove it when it is back` |
| 249 | ✅ | Flashcards | Card: remove | The answer of the server gets lost: it's removed without an error |  | `should remove the flashcard although the answer of the server got lost` |
| 250 | ✅ | Flashcards | Card: remove | It's already removed in another tab: it goes here too, and the review goes on |  | `should remove a flashcard that is already removed in another tab, and go on with the review` |
| 251 | ✅ | Flashcards | Card: remove | Remove it with a finger, but not when the finger slides off | 📱 | `should remove the flashcard with a finger, but not when it slides off` |
| 252 | ✅ | Flashcards | Card: pictures | Add a picture to each side: it's on the tile and on both sides in the gallery, also after a reload, and in a review |  | `should show the pictures of both sides in the gallery and in a review` |
| 253 | ✅ | Flashcards | Card: pictures | Replace it during a review: the deck shows the new one at once. Remove it in the gallery: the text is back on the tile |  | `should replace a picture in a review, and remove it in the gallery` |
| 254 | ✅ | Flashcards | Card: pictures | Replace it with another one that takes equally many bytes |  | `should replace a picture with another one of the same size` |
| 255 | ✅ | Flashcards | Card: pictures | Create or Save right after choosing a picture waits until it is processed, so it isn't lost |  | `should not lose a picture when the flashcard is saved right after choosing it` |
| 256 | ✅ | Flashcards | Card: pictures | The window is closed while a picture is processed: it isn't in the next flashcard |  | `should not take over a picture that was still being processed when the window was closed` |
| 257 | ✅ | Flashcards | Card: pictures | Several in a row with the infinite loop: the picture isn't in the next flashcard |  | `should not add the picture again to the next one when adding several in a row` |
| 258 | ✅ | Flashcards | Card: pictures | A side with a picture needs no text, without both it's refused, and the same file can be chosen again |  | `should need a text only when there is no picture, and take the same picture again` |
| 259 | ✅ | Flashcards | Card: pictures | A photo taken with a turned phone is shown upright |  | `should show a photo upright when it was taken with a turned phone` |
| 260 | ✅ | Flashcards | Card: pictures | A file that is not a picture and one over 30 MB show an error, and the old picture stays |  | `should refuse a file that is not a picture or is too large, and keep the old one` |
| 261 | ✅ | Flashcards | Card: pictures | Open it in full size in the gallery and in a review: a click on it, next to it, or Escape closes only it, and the flashcard isn't flipped |  | `should open the picture of the flashcard in full size, and close only it` |
| 262 | ✅ | Flashcards | Card: pictures | In the editor, Enter and holding Delete over the full size don't save or remove the flashcard |  | `should not save or remove the flashcard with the keys pressed over the full size` |
| 263 | ✅ | Flashcards | Card: pictures | In a review, a flashcard without a picture never shows the previous one's picture |  | `should not show the picture of the previous flashcard in a review` |
| 264 | ✅ | Flashcards | Card: pictures | It loads slowly in the gallery or the Waiting Room: a skeleton in its place, and the front side shows the small one of the tile |  | `should show a loader until the picture is loaded` |
| 265 | ✅ | Flashcards | Card: pictures | It loads within 0.2 seconds: no skeleton. It takes a bit longer: the skeleton stays for at least 0.8 seconds, so it doesn't flicker, and has the place and size of the picture |  | `should show no loader for a fast picture, and not flash it for a slower one` |
| 266 | ✅ | Flashcards | Card: pictures | The skeleton goes away with an error when it can't be loaded, and a flashcard without a picture has none |  | `should show no loader when the picture could not be loaded, or when there is none` |
| 267 | ✅ | Flashcards | Card: pictures | The old picture can't be loaded: an error is shown, the other side can be saved, and the picture stays |  | `should save the other side when the picture could not be loaded, and keep the picture` |
| 268 | ✅ | Flashcards | Card: pictures | It was removed in another tab: it isn't shown, and the side needs a text again |  | `should not show a picture that was removed in another tab, and need a text again` |
| 269 | ✅ | Flashcards | Card: pictures | Add it with taps, and the full size fits into the screen | 📱 | `should add a picture with taps, and fit its full size into the screen` |
| 270 | ✅ | Flashcards | Card: pictures | A side has only a picture, and its upload fails: nothing is added until Create is pressed again |  | `should add the flashcard only when its picture is uploaded` |
| 271 | ✅ | Flashcards | Card: pictures | The upload fails and the window is closed: nothing is added, and the next flashcard is a new one |  | `should add nothing when the window is closed after a picture failed to upload` |
| 272 | ✅ | Flashcards | Card: pictures | One of two pictures fails: only it is uploaded again, and a picture removed meanwhile is gone |  | `should upload again only what is missing, and not keep a picture that was removed meanwhile` |
| 273 | ✅ | Flashcards | Card: pictures | A picture that loads slowly doesn't end up in the next flashcard |  | `should not take over a slow picture of another flashcard` |
| 274 | ✅ | Flashcards | Card: pictures | A new picture chosen while the old one is still loading isn't lost |  | `should keep a new picture that was chosen before the old one is loaded` |
| 275 | ✅ | Flashcards | Card: pictures | A picture replaces the text, but its upload fails: the old text stays |  | `should keep the old text when the picture that replaces it could not be uploaded` |
| 276 | ✅ | Flashcards | Card: pictures | A text replaces the picture, but it is not saved: the picture stays |  | `should keep the picture when the text that replaces it could not be saved` |
| 277 | ✅ | Flashcards | Card: pictures | One of two new pictures fails, and the other one is removed before the next try: it is gone |  | `should not keep a new picture that was removed before the next try` |
| 278 | ✅ | Flashcards | Card: pictures | Remove it, and the answer of the server gets lost: it's removed without an error |  | `should remove the picture although the answer of the server got lost` |
| 279 | ✅ | Flashcards | Card: voice | Record a voice for a new flashcard: it plays on its side in the gallery, also after a reload, and ends by itself |  | `should add a flashcard with a voice, and play it on the right side` |
| 280 | ✅ | Flashcards | Card: voice | Record, pause, continue, stop and listen before saving |  | `should pause and continue a recording, and play it before it is saved` |
| 281 | ✅ | Flashcards | Card: voice | A recording stops by itself after 20 seconds |  | `should stop a recording after 20 seconds` |
| 282 | ✅ | Flashcards | Card: voice | Replace it in a review, and remove it in the gallery |  | `should replace a voice in a review, and remove it in the gallery` |
| 283 | ✅ | Flashcards | Card: voice | A new voice that takes as many bytes as the old one is saved, also when it was recorded before the old one is loaded |  | `should save a new voice of the same size that was recorded before the old one is loaded` |
| 284 | ✅ | Flashcards | Card: voice | Press Create while recording, or with a paused recording that is hidden: no voice is lost |  | `should keep a voice that is still being recorded when the flashcard is added` |
| 285 | ✅ | Flashcards | Card: voice | Press Save while recording over an old voice: the new one is saved |  | `should keep a voice that is still being recorded when the flashcard is saved` |
| 286 | ✅ | Flashcards | Card: voice | The microphone is off after a recording and after the window is closed, and an unfinished recording is forgotten |  | `should switch the microphone off after a recording, and forget one that was not finished` |
| 287 | ✅ | Flashcards | Card: voice | The microphone is allowed only after the window or the options are closed, or Record is clicked twice: it doesn't stay on |  | `should not leave the microphone on when it is allowed too late, or asked for twice` |
| 288 | ✅ | Flashcards | Card: voice | The microphone is unplugged while recording: what was recorded stays |  | `should keep what was recorded until the microphone was unplugged` |
| 289 | ✅ | Flashcards | Card: voice | Only one voice plays at a time, and it stops with a flip, another flashcard, closing, or its removal |  | `should play one voice at a time, and stop it with a flip, another flashcard or its removal` |
| 290 | ✅ | Flashcards | Card: voice | Auto play plays the voice after a flip and on the next flashcard, in the gallery and in a review |  | `should play the voices by themselves after a flip and on the next flashcard` |
| 291 | ✅ | Flashcards | Card: voice | Repeat plays the voice again and again until it's turned off |  | `should repeat the voice until it is turned off` |
| 292 | ✅ | Flashcards | Card: voice | A side with only a voice still needs a text or a picture |  | `should need a text or a picture next to the voice, and not add it to the next flashcard` |
| 293 | ✅ | Flashcards | Card: voice | Adding several flashcards in a row doesn't add the voice again to the next one |  | `should need a text or a picture next to the voice, and not add it to the next flashcard` |
| 294 | ✅ | Flashcards | Card: voice | A voice that loads slowly doesn't end up in the next flashcard |  | `should not take over a slow voice of another flashcard` |
| 295 | ✅ | Flashcards | Card: voice | A voice that was removed in another tab can't be played, and a new one can be recorded |  | `should not play a voice that was removed in another tab` |
| 296 | ✅ | Flashcards | Card: voice | A browser that can't record says so |  | `should say that the browser cannot record` |
| 297 | ✅ | Flashcards | Card: voice | Record and play with taps, without Auto play, which phones would block | 📱 | `should record and play a voice with taps, and offer no auto play` |
| 298 | ✅ | Flashcards | Card: voice | A forbidden microphone shows an error and keeps the old voice, and recording works once it's allowed |  | `should keep the old voice when the microphone is forbidden, and record once it is allowed` |
| 299 | ✅ | Flashcards | Card: voice | The upload fails when adding: nothing is added until Create is pressed again, and only what is missing is sent again |  | `should add the flashcard only when its voice is uploaded` |
| 300 | ✅ | Flashcards | Card: voice | The upload of a new recording fails when editing: the text isn't saved, and the old recording still plays |  | `should save nothing and keep the old voice when the new one could not be uploaded` |
| 301 | ✅ | Flashcards | Card: voice | The voice can't be loaded: the text can still be saved, and the voice stays |  | `should save the text when the voice could not be loaded, and keep the voice` |
| 302 | ✅ | Flashcards | Card: voice | Remove it, and the answer of the server gets lost: it's removed without an error |  | `should remove the voice although the answer of the server got lost` |
| 303 | ✅ | Flashcards | File: export and import | Export to CSV and XLSX: the file has the set's name and the flashcards of all stages |  | `should export all flashcards to a file with the name of the set` |
| 304 | ✅ | Flashcards | File: export and import | Import each of the files into another set: the same flashcards appear, also after a reload |  | `should import the exported CSV file into another set`, `should import the exported XLSX file into another set` |
| 305 | ✅ | Flashcards | File: export and import | Commas, quotes, line breaks and emoji survive an export and import, and so do texts like 007, 1/2, 10%, a date or =1+1 |  | `should import the exported CSV file into another set`, `should import the exported XLSX file into another set` |
| 306 | ✅ | Flashcards | File: export and import | A CSV with semicolons or tabs, in capital letters (.CSV), or with a third column is understood |  | `should understand the files of other programs` |
| 307 | ✅ | Flashcards | File: export and import | Duplicates are counted and skipped, both within the file and with the set |  | `should skip duplicates, in the file and in the set` |
| 308 | ✅ | Flashcards | File: export and import | Rows without a front or back side are left out |  | `should skip duplicates, in the file and in the set` |
| 309 | ✅ | Flashcards | File: export and import | A side over 512 characters is counted and skipped, the rest is imported |  | `should skip and count texts that are too long` |
| 310 | ✅ | Flashcards | File: export and import | A file with only duplicates, an empty file, one column, another encoding and a broken file each show their error and can't be uploaded |  | `should refuse a CSV file with only duplicates`, `should refuse a CSV file with nothing in it`, `should refuse a CSV file with only one column`, `should refuse a CSV file with another encoding`, `should refuse a broken XLSX file` |
| 311 | ✅ | Flashcards | File: export and import | A file of another type is refused, and the settings stay open |  | `should refuse the file planets.pdf`, `should refuse the file planets-csv` |
| 312 | ✅ | Flashcards | File: export and import | Cancel and Escape import nothing, and the same file can be chosen again. Enter uploads |  | `should import nothing after Cancel, and take the same file again` |
| 313 | ✅ | Flashcards | File: export and import | Cancel while the file is read: no message about it later, and the next file isn't mixed up with it |  | `should forget a file that was cancelled while it was read` |
| 314 | ✅ | Flashcards | File: export and import | The server refuses the upload: an error, and the file can be uploaded again without choosing it |  | `should keep the file for another try` |
| 315 | ✅ | Flashcards | File: export and import | The connection is lost after the server saved the flashcards: they are imported once, also with another try |  | `should import only once if it is back at once`, `should import only once if it is back later` |
| 316 | ✅ | Flashcards | File: export and import | It can't be cancelled or sent twice while it uploads |  | `should not be cancelled or repeated while it uploads` |
| 317 | ✅ | Flashcards | File: export and import | Choosing a file drops the unsaved changes of the set settings |  | `should forget the unsaved settings when a file is chosen` |
| 318 | ✅ | Flashcards | File: export and import | Leaving the page closes the window, and it's still closed on the way back |  | `should close the window when the page is left` |
| 319 | ✅ | Flashcards | File: export and import | An empty set has nothing to download, until something is imported. Back leads through the buttons |  | `should have nothing to download in an empty set` |
| 320 | ✅ | Flashcards | File: export and import | Pictures are not exported, only the texts. A flashcard with a picture in place of a text isn't imported |  | `should export the texts of flashcards with pictures, and import those with both sides` |
| 321 | ✅ | Flashcards | File: export and import | Import 500 flashcards, also in vacation mode: the Waiting Room and the sidebar count them |  | `should import 500 flashcards, also in vacation mode` |
| 322 | ✅ | Flashcards | File: export and import | Export and import with taps | 📱 | `should export and import with taps` |
| 323 | ✅ | Flashcards | Failures | When editing or removing fails, an error is shown, and nothing changes on the screen |  | `should keep the text without connection, and save it when it is back`, `should keep the flashcard without connection, and remove it when it is back` |
| 324 | ⬜ | Flashcards | Failures | A double click creates one schedule |  |  |
| 325 | ⬜ | Control panel | Sidebar | Every set shows its name, language and number of flashcards |  |  |
| 326 | ⬜ | Control panel | Sidebar | Switching shows the flashcards, counts, day and streak of the chosen set |  |  |
| 327 | ⬜ | Control panel | Sidebar | The chosen set stays chosen after a reload |  |  |
| 328 | ⬜ | Control panel | Sidebar | Switching quickly between sets ends with the data of the last one |  |  |
| 329 | ⬜ | Control panel | Sidebar | The sets can be reached and opened with the keyboard |  |  |
| 330 | ⬜ | Control panel | Sidebar | With 40 sets the list scrolls, and the last set and the "New flashcard set" card can be reached | 📱 |  |
| 331 | ⬜ | Control panel | Sidebar | A name of 64 characters doesn't break the list |  |  |
| 332 | ⬜ | Control panel | Sidebar | The number changes when a flashcard is added or removed |  |  |
| 333 | ⬜ | Control panel | Sidebar | The sidebar opens and closes, and stays that way after a reload |  |  |
| 334 | ⬜ | Control panel | Widgets: overview | An empty set: the review, Waiting Room, Attempted and Outer Space are disabled |  |  |
| 335 | ⬜ | Control panel | Widgets: overview | After a review and after moving flashcards to S1, every widget shows its new numbers without a reload |  |  |
| 336 | ⬜ | Control panel | Widgets: overview | Every widget can be reached and pressed with the keyboard |  |  |
| 337 | ⬜ | Control panel | Widgets: overview | The page stays open after midnight: it shows the new day |  |  |
| 338 | ⬜ | Control panel | Widgets: overview | The widgets of the control panel don't overlap | 📱 |  |
| 339 | ⬜ | Control panel | Widgets: overview | With the sidebar closed, the language and the number of flashcards of the set are shown above the widgets |  |  |
| 340 | ⬜ | Control panel | Widgets: gallery | Opens the gallery, also when the set is empty |  |  |
| 341 | ⬜ | Control panel | Widgets: waiting room | Shows how many flashcards wait, and opens the Waiting Room |  |  |
| 342 | ✅ | Control panel | Widgets: add flashcard | Opens the window, and the new flashcard is counted in the Waiting Room |  | `should put a new flashcard into the Waiting Room of the open set` |
| 343 | ⬜ | Control panel | Widgets: calendar | Before the first launch the day is "–", and the first review is on the next day |  |  |
| 344 | ⬜ | Control panel | Widgets: calendar | The button shows the number of the day, and opens and closes the calendar |  |  |
| 345 | ⬜ | Control panel | Widgets: calendar | The days before the launch, the launch day, completed, unfinished, missed, coming and vacation days are marked differently |  |  |
| 346 | ✅ | Control panel | Widgets: calendar | Today is marked, and the streak covers the right days |  | `should mark the days of the streak` |
| 347 | ✅ | Control panel | Widgets: calendar | Days show their number and their stages, starting after the launch day |  | `should mark today as completed after the review` |
| 348 | ✅ | Control panel | Widgets: calendar | A set launched on the day it was created marks both on one day |  | `should mark today as completed after the review` |
| 349 | ✅ | Control panel | Widgets: calendar | After a review, today is marked as completed without a reload |  | `should mark today as completed after the review` |
| 350 | ⬜ | Control panel | Widgets: calendar | Another set shows its own days |  |  |
| 351 | ⬜ | Control panel | Widgets: calendar | The months change with the buttons, the arrow keys and a swipe | 📱 |  |
| 352 | ⬜ | Control panel | Widgets: calendar | After browsing, the calendar opens with the current month again |  |  |
| 353 | ⬜ | Control panel | Widgets: calendar | The buttons that move the day are hidden from a regular user |  |  |
| 354 | ⬜ | Control panel | Widgets: calendar | A commander moves the day forward and back |  |  |
| 355 | ⬜ | Control panel | Widgets: calendar | A reminder appears less than 6 hours before midnight if a review is left, says how much time there is, and is gone after the review (with a fake clock) |  |  |
| 356 | ⬜ | Control panel | Widgets: review list | The review list shows the stages and the total for today |  |  |
| 357 | ⬜ | Control panel | Widgets: review list | Flashcards from S3 on that still have to rest are not in the list |  |  |
| 358 | ⬜ | Control panel | Widgets: review list | When the day is completed and on vacation, the list shows tomorrow |  |  |
| 359 | ✅ | Control panel | Widgets: day streak | Shows how many days in a row are completed, and starts again after a missed one |  | `should grow the streak every day and start it again after a missed one` |
| 360 | ⬜ | Control panel | Widgets: day streak | A new set starts with 0, and each set has its own streak |  |  |
| 361 | ⬜ | Control panel | Widgets: start review | Starts the review, or is disabled and says "Nothing to Review" |  |  |
| 362 | ⬜ | Control panel | Widgets: start review | A tap lifts the cover and starts the review | 📱 |  |
| 363 | ⬜ | Control panel | Widgets: attempted | Shows how many flashcards are attempted, and opens their review |  |  |
| 364 | ⬜ | Control panel | Widgets: quiz | Opens the quiz settings, and with an empty set no quiz can be started |  |  |
| 365 | ⬜ | Control panel | Widgets: learning stages | Opens and closes, also with the keyboard |  |  |
| 366 | ⬜ | Control panel | Widgets: learning stages | Shows the number of flashcards in S1 to S7, without the attempted ones |  |  |
| 367 | ⬜ | Control panel | Widgets: learning stages | On a narrow screen the stages have short names | 📱 |  |
| 368 | ⬜ | Control panel | Widgets: outer space | Shows how many flashcards are there, and opens their review |  |  |
| 369 | ⬜ | Control panel | Widgets: outer space | Says "Void" while it's empty |  |  |
| 370 | ⬜ | Control panel | Widgets: reverse mode | Holding a review button turns the reverse mode on without starting the review, holding it again turns it off | 📱 |  |
| 371 | ⬜ | Control panel | Widgets: reverse mode | It's remembered after a reload, separately for each kind of review and each set |  |  |
| 372 | ⬜ | Control panel | Widgets: reverse mode | A reversed review shows the back side first, with its picture and voice |  |  |
| 373 | ⬜ | Control panel | Failures | A set that fails to load shows an error, and a reload helps |  |  |
| 374 | ⬜ | Control panel | Failures | When the sets can't be loaded, the page doesn't say that there are none |  |  |
| 375 | ⬜ | Control panel | Failures | A set that was removed in another tab shows an error in this one, and a reload helps |  |  |
| 376 | ✅ | Review | Lightspeed: answers | "Know" moves a flashcard one stage up, "Don't know" sends it back to S1 |  | `should move known flashcards up and the others back to S1` |
| 377 | ⬜ | Review | Lightspeed: answers | A flashcard flips with a click, Space and the arrows up and down |  |  |
| 378 | ⬜ | Review | Lightspeed: answers | The counters and the progress bar follow the answers |  |  |
| 379 | ⬜ | Review | Lightspeed: answers | The same flashcard doesn't come twice in one day |  |  |
| 380 | ✅ | Review | Lightspeed: answers | The day is completed after the last answer, and the review is disabled |  | `should lead a flashcard from its creation to the first review` |
| 381 | ⬜ | Review | Lightspeed: answers | The viewed times grow by one |  |  |
| 382 | ✅ | Review | Lightspeed: summary | It shows how many were correct, incorrect and remaining |  | `should count the answers` |
| 383 | ⬜ | Review | Lightspeed: summary | It shows the elapsed time |  |  |
| 384 | ✅ | Review | Lightspeed: summary | The cross opens it early, and Continue returns to the review |  | `should open the summary early and continue` |
| 385 | ⬜ | Review | Lightspeed: summary | Escape opens it early too, and the same flashcard is shown again after Continue |  |  |
| 386 | ⬜ | Review | Lightspeed: summary | The clock doesn't run while the summary is open |  |  |
| 387 | ⬜ | Review | Lightspeed: summary | After the last flashcard, it only offers to finish: there is nothing to continue |  |  |
| 388 | ✅ | Review | Lightspeed: summary | Finish early: the answers are saved, the day is in progress, and the rest can be reviewed later the same day |  | `should finish early and review the rest later` |
| 389 | ✅ | Review | Lightspeed: interruptions | A reload in the middle keeps the answers and offers the rest |  | `should keep the answers after a reload` |
| 390 | ⬜ | Review | Lightspeed: interruptions | The Back button of the browser saves the answers |  |  |
| 391 | ✅ | Review | Lightspeed: interruptions | The server is unreachable for a moment: the review goes on, and no answer is lost |  | `should save the answers once the server is back` |
| 392 | ✅ | Review | Lightspeed: interruptions | The answer of the server to the finish gets lost: the app repeats it, and no error shows up |  | `should finish the review without an error` |
| 393 | ⬜ | Review | Lightspeed: interruptions | The server stays unreachable: an error tells that the progress isn't saved, and the day isn't completed |  |  |
| 394 | ⬜ | Review | Lightspeed: interruptions | The review can't start without its session: "We couldn't take off", and the flashcards stay as they were |  |  |
| 395 | ⬜ | Review | Lightspeed: interruptions | Hiding the tab pauses the review |  |  |
| 396 | ⬜ | Review | Lightspeed: interruptions | The same review in two tabs counts every answer once |  |  |
| 397 | ⬜ | Review | Lightspeed: interruptions | A flashcard that waits to be saved was removed in another tab: the other answers are saved |  |  |
| 398 | ⬜ | Review | Lightspeed: stages | A flashcard that is always known goes through S1 to S7 and reaches Outer Space, day by day |  |  |
| 399 | ⬜ | Review | Lightspeed: stages | One that is forgotten in a high stage starts again from S1 |  |  |
| 400 | ⬜ | Review | Lightspeed: stages | Only the flashcards of today's stages come, the others wait |  |  |
| 401 | ✅ | Review | Lightspeed: days | The streak grows with each completed day |  | `should grow the streak every day and start it again after a missed one` |
| 402 | ✅ | Review | Lightspeed: days | A missed day starts it again |  | `should grow the streak every day and start it again after a missed one` |
| 403 | ✅ | Review | Lightspeed: days | A day with nothing to review is completed by opening the set, and the streak grows |  | `should count a day with nothing to review as completed` |
| 404 | ✅ | Review | Lightspeed: days | A flashcard from S3 on isn't due before it has rested long enough |  | `should let a flashcard rest in S3 before it is due again` |
| 405 | ⬜ | Review | Special: attempted | A flashcard that is in S1 after today's review is counted as attempted |  |  |
| 406 | ⬜ | Review | Special: attempted | Review them with Next and Prev: their stage and the day stay the same |  |  |
| 407 | ⬜ | Review | Special: attempted | The next day they are due again and no longer attempted |  |  |
| 408 | ⬜ | Review | Special: outer space | Look through the flashcards with Next and Prev: nothing changes its stage |  |  |
| 409 | ⬜ | Review | Special: outer space | Holding "Move back" returns a flashcard to the Waiting Room, a short click doesn't |  |  |
| 410 | ⬜ | Review | Special: outer space | Moving the last one back shows the summary, and the widget is empty |  |  |
| 411 | ⬜ | Review | Special: outer space | The summary shows the viewed and remaining ones, and Continue returns to the deck |  |  |
| 412 | ⬜ | Review | Special: outer space | Move several back from the gallery |  |  |
| 413 | ⬜ | Review | Special: outer space | A flashcard that was moved back can be launched and reviewed again |  |  |
| 414 | ⬜ | Review | Quiz: start | From the control panel, with any combination of the Waiting Room, Attempted and Outer Space: Start shows the sum |  |  |
| 415 | ⬜ | Review | Quiz: start | Start is disabled while nothing is chosen or the chosen stages are empty |  |  |
| 416 | ⬜ | Review | Quiz: start | From the gallery and from the Waiting Room, with the selected flashcards |  |  |
| 417 | ⬜ | Review | Quiz: start | Cancel forgets the choice |  |  |
| 418 | ⬜ | Review | Quiz: rounds | The missed flashcards come back in the next round, the known ones don't |  |  |
| 419 | ⬜ | Review | Quiz: rounds | Several rounds in a row until nothing is missed: only "Exit Quiz" is left |  |  |
| 420 | ⬜ | Review | Quiz: rounds | A quiz without a mistake ends after the first round |  |  |
| 421 | ⬜ | Review | Quiz: rounds | No quiz answer changes a stage |  |  |
| 422 | ⬜ | Review | Quiz: summary | Round and overall numbers are right after each round |  |  |
| 423 | ⬜ | Review | Quiz: summary | The total time is the sum of the rounds |  |  |
| 424 | ⬜ | Review | Quiz: summary | The cross opens it early, and Continue returns to the quiz |  |  |
| 425 | ⬜ | Review | Quiz: unfinished | Leave in the middle of a round: the control panel offers to continue, with the same round, flashcards and numbers |  |  |
| 426 | ⬜ | Review | Quiz: unfinished | Leave between two rounds and continue with the missed ones |  |  |
| 427 | ⬜ | Review | Quiz: unfinished | A reload in the middle continues the same quiz |  |  |
| 428 | ⬜ | Review | Quiz: unfinished | The offer can be closed, and a new quiz can be started instead |  |  |
| 429 | ⬜ | Review | Quiz: unfinished | A finished quiz isn't offered |  |  |
| 430 | ⬜ | Review | Quiz: unfinished | A flashcard that was removed meanwhile is left out |  |  |
| 431 | ⬜ | Review | Keyboard and gestures | A whole review with the keyboard: flip, answer, open the summary, leave |  |  |
| 432 | ⬜ | Review | Keyboard and gestures | Arrows and Space in a text field don't move the review |  |  |
| 433 | ⬜ | Review | Keyboard and gestures | Swipe right and left to answer; a short or vertical swipe returns the flashcard | 📱 |  |
| 434 | ⬜ | Review | Keyboard and gestures | Swipe between flashcards in a review with Next and Prev | 📱 |  |
| 435 | ⬜ | Review | Keyboard and gestures | A tap flips the flashcard | 📱 |  |
| 436 | ⬜ | Gallery | Overview | Flashcards are grouped by stage, with a number for each |  |  |
| 437 | ⬜ | Gallery | Overview | An empty set says that it has no flashcards |  |  |
| 438 | ⬜ | Gallery | Overview | Pictures replace the text of a tile, and voices are marked |  |  |
| 439 | ⬜ | Gallery | Overview | 500 flashcards load and scroll to the end |  |  |
| 440 | ⬜ | Gallery | Overview | The zoom changes the size of the tiles and is kept after a reload |  |  |
| 441 | ⬜ | Gallery | Overview | Open a flashcard, flip it, copy its text and close it with Escape |  |  |
| 442 | ⬜ | Gallery | Overview | Removing the opened flashcard closes it |  |  |
| 443 | ⬜ | Gallery | Overview | Pinch to zoom the gallery | 📱 |  |
| 444 | ⬜ | Gallery | Filters | By text on both sides, in any letter case |  |  |
| 445 | ⬜ | Gallery | Filters | By stage, several at once, and by the Waiting Room, Attempted and Outer Space |  |  |
| 446 | ⬜ | Gallery | Filters | Due today and tomorrow match what the review offers |  |  |
| 447 | ⬜ | Gallery | Filters | With pictures and with audio |  |  |
| 448 | ⬜ | Gallery | Filters | Only the selected ones; the filter is gone when nothing is selected |  |  |
| 449 | ⬜ | Gallery | Filters | Several filters together, and the numbers next to them |  |  |
| 450 | ⬜ | Gallery | Filters | No match shows "No flashcards match the filters", and clearing them brings everything back |  |  |
| 451 | ⬜ | Gallery | Sorting | Every sort option in both directions |  |  |
| 452 | ⬜ | Gallery | Sorting | With and without groups, with and without badges |  |  |
| 453 | ⬜ | Gallery | Sorting | The choice is kept after a reload |  |  |
| 454 | ⬜ | Gallery | Sorting | The menu closes with Escape and a click outside |  |  |
| 455 | ⬜ | Gallery | Selected flashcards | Select one by one, select all visible ones, and clear |  |  |
| 456 | ⬜ | Gallery | Selected flashcards | Select, change the filter, and select more: both are selected |  |  |
| 457 | ⬜ | Gallery | Selected flashcards | Preview and quiz, normal and reversed, and return to the gallery |  |  |
| 458 | ⬜ | Gallery | Selected flashcards | Flashcards in S1 to S7 can't be reviewed from here, and a hint says why |  |  |
| 459 | ⬜ | Gallery | Selected flashcards | Remove several by holding the button; a short click does nothing |  |  |
| 460 | ⬜ | Gallery | Selected flashcards | Move back works only if all selected ones are in Outer Space, and a hint says why |  |  |
| 461 | ✅ | Gallery | Selected flashcards | Move back: the window shows the number, and only a full slide lands them in the Waiting Room; a half slide and "Not now" move nothing |  | `should move flashcards back only with a full slide` |
| 462 | ✅ | Gallery | Selected flashcards | Move back: with the keyboard, one after another |  | `should move flashcards back one after another with the keyboard` |
| 463 | ✅ | Gallery | Selected flashcards | Move back: with a finger | 📱 | `should move flashcards back with a finger` |
| 464 | ✅ | Gallery | Selected flashcards | Move back: during a slow save the window can't be closed, and it closes by itself after the landing |  | `should keep the landing window until a slow save is done` |
| 465 | ✅ | Gallery | Selected flashcards | Move back fails: an error is shown, they stay selected, and the next slide moves them |  | `should keep the flashcards selected when they could not be moved back` |
| 466 | ⬜ | Gallery | Selected flashcards | When an action fails, everything stays selected and nothing changes |  |  |
| 467 | ⬜ | Gallery | Waiting room: overview | It shows only waiting flashcards and their number |  |  |
| 468 | ⬜ | Gallery | Waiting room: overview | When it's empty, it says so, and the actions are disabled |  |  |
| 469 | ⬜ | Gallery | Waiting room: overview | Open a flashcard, flip it, edit it and close it |  |  |
| 470 | ⬜ | Gallery | Waiting room: practice | Practice all, only the filtered and only the selected ones: the button shows the right number |  |  |
| 471 | ⬜ | Gallery | Waiting room: practice | It returns to the Waiting Room, and nothing was launched |  |  |
| 472 | ⬜ | Gallery | Waiting room: practice | Practice starts from the sidebar and from the actions of the selected ones, as a preview and as a quiz |  |  |
| 473 | ⬜ | Gallery | Waiting room: move to S1 | All, from the sidebar |  |  |
| 474 | ⬜ | Gallery | Waiting room: move to S1 | Only the filtered ones, from the sidebar |  |  |
| 475 | ⬜ | Gallery | Waiting room: move to S1 | Only the selected ones, from the sidebar and from their actions |  |  |
| 476 | ⬜ | Gallery | Waiting room: move to S1 | The window shows the number, and only a full slide launches | 📱 |  |
| 477 | ⬜ | Gallery | Waiting room: move to S1 | A slide that stops halfway goes back, and "Not now" launches nothing |  |  |
| 478 | ⬜ | Gallery | Waiting room: move to S1 | The first launch starts the set's schedule, the second one doesn't start it again |  |  |
| 479 | ⬜ | Gallery | Waiting room: move to S1 | A suspended set can't launch |  |  |
| 480 | ⬜ | Gallery | Waiting room: launch schedule | Create one: the sidebar shows the next launch and how long to wait |  |  |
| 481 | ⬜ | Gallery | Waiting room: launch schedule | Save needs at least one day and one time |  |  |
| 482 | ⬜ | Gallery | Waiting room: launch schedule | Choose days one by one, by dragging and with the presets |  |  |
| 483 | ⬜ | Gallery | Waiting room: launch schedule | Add and remove times; times too close to each other and too many times are refused |  |  |
| 484 | ⬜ | Gallery | Waiting room: launch schedule | Set the number with the field, the buttons and the slider, also above the slider's end |  |  |
| 485 | ⬜ | Gallery | Waiting room: launch schedule | It launches the right number in the chosen order: oldest, newest, A → Z, Z → A |  |  |
| 486 | ⬜ | Gallery | Waiting room: launch schedule | It skips the launch when S1 has more flashcards than the limit |  |  |
| 487 | ⬜ | Gallery | Waiting room: launch schedule | "Liftoff!" offers a reload in an open app, and the flashcards are in S1 after it |  |  |
| 488 | ⬜ | Gallery | Waiting room: launch schedule | "Liftoff!" doesn't interrupt a review |  |  |
| 489 | ⬜ | Gallery | Waiting room: launch schedule | A frozen schedule launches nothing, and works again once unfrozen |  |  |
| 490 | ⬜ | Gallery | Waiting room: launch schedule | Edit it and remove it (Remove needs a hold) |  |  |
| 491 | ⬜ | Gallery | Waiting room: launch schedule | Cancel keeps the saved schedule |  |  |
| 492 | ✅ | Gallery | Waiting room: launch schedule | Two open tabs: saving changes only what was edited, and the changes of the other tab show up |  | `should change only what was edited, and take over the changes of another tab` |
| 493 | ⬜ | Gallery | Waiting room: launch schedule | Switching to another set shows that set's schedule at once |  |  |
| 494 | ⬜ | Gallery | Waiting room: selecting, filters and sorting | Select, select all, clear and cancel |  |  |
| 495 | ⬜ | Gallery | Waiting room: selecting, filters and sorting | Remove the selected ones |  |  |
| 496 | ⬜ | Gallery | Waiting room: selecting, filters and sorting | Filter by text, pictures, audio and "Selected" |  |  |
| 497 | ⬜ | Gallery | Waiting room: selecting, filters and sorting | Sort A → Z, Z → A, oldest and newest, and keep the choice after a reload |  |  |
| 498 | ⬜ | Site | Home page | A visitor sees it, and a logged-in user is sent to the control panel |  |  |
| 499 | ⬜ | Site | Home page | Its buttons lead to the sign-up, the login and the help |  |  |
| 500 | ⬜ | Site | Home page | The sample of the Lightspeed Schedule works |  |  |
| 501 | ⬜ | Site | Help and website guide | The help page leads to the emotional support and the Website Guide |  |  |
| 502 | ⬜ | Site | Help and website guide | The Website Guide opens without a login |  |  |
| 503 | ⬜ | Site | Emotional support | The mascot answers a click |  |  |
| 504 | ⬜ | Site | Emotional support | Each of the three categories shows its own tips |  |  |
| 505 | ⬜ | Site | Emotional support | The tips change with the buttons and a swipe | 📱 |  |
| 506 | ⬜ | Site | Emotional support | Switching the category starts with its own tips |  |  |
| 507 | ✅ | Site | Bakery | A commander bakes a toast of every type |  | `should bake a toast of every type for a commander` |
| 508 | ✅ | Site | Bakery | Every tap bakes another toast with its own text |  | `should bake another toast on every tap` |
| 509 | ✅ | Site | Bakery | The toasts don't cover the buttons | 📱 | `should leave the buttons free of toasts` |
| 510 | ✅ | Site | Bakery | A visitor gets to the sign-up page and a user without the commander role to the control panel |  | `should keep everyone but a commander out of the bakery` |
| 511 | ⬜ | Shared | Navigation | The menu shows other entries to a visitor than to a user, and each leads to its page |  |  |
| 512 | ⬜ | Shared | Navigation | Back and Forward of the browser work between all pages |  |  |
| 513 | ⬜ | Shared | Navigation | Every page opens by its address and survives a reload |  |  |
| 514 | ⬜ | Shared | Navigation | Every public page has its own title |  |  |
| 515 | ⬜ | Shared | Navigation | An unknown address answers with 404 |  |  |
| 516 | ⬜ | Shared | Windows | In a window, Escape cancels, Enter confirms, and holding Delete removes |  |  |
| 517 | ⬜ | Shared | Windows | The keys control only the topmost window, not the page under it |  |  |
| 518 | ⬜ | Shared | Windows | Pull a window down to close it | 📱 |  |
| 519 | ✅ | Shared | Toasts | A new toast appears on top and moves the others down, and they stay when the page changes |  | `should put the newest toast on top and keep the others after a page change` |
| 520 | ✅ | Shared | Toasts | Every toast closes when its own time is over |  | `should close every toast when its own time is over` |
| 521 | ✅ | Shared | Toasts | Dismiss one toast, and the others move up |  | `should dismiss one toast and move the others up` |
| 522 | ✅ | Shared | Toasts | The same toast again moves to the top instead of being doubled |  | `should not double the same toast` |
| 523 | ✅ | Shared | Toasts | All toasts wait while the mouse is over one of them |  | `should keep all toasts while the mouse is over one of them` |
| 524 | ⬜ | Shared | Gestures | Open and close the sidebar over the page | 📱 |  |
| 525 | ⬜ | Shared | Gestures | Hold and slide buttons work with a finger | 📱 |  |
| 526 | ⬜ | Shared | Layout | No page scrolls sideways | 📱 |  |
| 527 | ⬜ | Shared | Layout | The main buttons of every page and window are inside the screen | 📱 |  |
| 528 | ⬜ | Shared | Layout | The longest name, the longest flashcard and three-digit counts fit | 📱 |  |
| 529 | ⬜ | Shared | Layout | Rotating the phone keeps the page usable | 📱 |  |
| 530 | ⬜ | Shared | Layout | The pages work with reduced motion | 📱 |  |
