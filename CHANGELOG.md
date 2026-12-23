# Changelog

## [Unreleased]
### Added
- Settings → Claude → Claude's proposals: Claude can leave a batch of changes (create a task, move its time or deadline, set a first step) with a one-line reason; you approve or reject each card, or approve all. Nothing changes without your tap, a task that changed on the phone meanwhile is dropped, and proposals expire after 48 hours. "Let Claude propose" turns it off.
- Settings → Claude: pair this phone with the maintainer's Rephus server through a Google sign-in and send it a copy of your tasks (title, first step, time, days, area, deadline, state), so the Claude app can read them. Sync happens when you open the app and after a task changes, can be turned off, and "Unpair" forgets the pairing. Not sent: notes, voice notes, obstacles and plans. The token is kept encrypted with the Android keystore and is not in backups.
- Tasks can have an icon and a color. New task form with a rounded header, when (once, weekdays or every N days), time of day chips and "More options"; icon and color are chosen in bottom sheets.
- The "+" button opens a Create screen: one-off or repeating task, or start from routines (waking, leaving, bed) or Decide with MAGI.
- Results: month calendar (started all / some), current and best streak, and four number cards (perfect days, started, start rate, average per day).
- Reminders screen: water switch on top.
- MAGI can suggest up to three small tasks after an approval; each one is created only when you tap "Create" on it.
- New look: red accent on a dark palette, a bottom bar (Now, Today, Results, Menu) and a "+" button for new tasks.
- Today screen: a week strip, overdue tasks, the day's tasks and what is done today.
- Menu in rounded blocks with task search and today's routines. MAGI answers and the decision form are shown as cards, with a vote pill per core.
- Initial structure: app icon, placeholder "Now" screen, Settings and About, in English and Portuguese.
- Tasks with a time, first step, note to yourself and weekly repetition.
- "Now" screen showing one task at a time.
- Alarm that rings again until you tap "Started" or postpone with a reason; firmer after two postponements.
- Inbox to capture thoughts and sort them by importance and urgency.
- Areas (personal, home, work, studies), important tasks and an if-then plan for obstacles.
- Provisional icon with a muscular Sisyphus.
- "Finished" with how it went, a mood diary, "I woke up" and "I left home".
- Results screen: 17-week map, 7-day average chart, usual wake-up and departure times, and delete history.
- Restart mode: after unanswered alarms, the Now screen shows only the first thing.
- Routines for waking up, leaving today and going to bed.
- Free time windows, and tasks the app may move: after three alarm days in a row without starting, it changes the time, says so and lets you go back.
- Tasks that repeat every so many days, counted from when you last did them.
- Repeated alarms pause during sleep hours, unless the task itself is set for those hours.
- Optional water tracking with a daily goal and gentle reminders (off by default).
- "My day changed" puts off the rest of today without counting against you.
- Suggestions for a smaller first step and for days heavier than usual.
- "Days without" counters, a meal and delivery-spending log, and a weekly comparison on Results.
- Deadlines: a dated task comes back every day until it is all done. A screen to turn decisions into dated tasks.
- Voice note to yourself on a task.
- Optional weather for a city you choose (weather data by Open-Meteo); hot days raise the water goal.
- Optional: when an alarm rings while you are on another app, say so or open over it, with a list of apps to ignore.
- Update notice from GitHub Releases, with Settings → System → Updates.
- Usual departure, with an automatic rain check that brings the get-ready alarm forward, and an earlier time after 3 late departures.
- Log arrival at work, fill in the mood of a past day, and optionally watch phone use at bedtime and after waking.
- Cleaner Now screen: secondary screens moved into a menu.
- MAGI on the Decide screen: three cores give a vote and a reason, the result goes in the task note. Provider, model and key in Settings → MAGI.
- Settings rebuilt as categories with icons (Appearance, Reminders, Self-care, MAGI, System, About), as designed with the maintainer. Collapsible rows hold the lists of choices.
- Appearance: light, dark or black (AMOLED) theme, and a shortcut to the per-app language (Android 13+).
- Reminders: shortcuts to routines, the watch on other apps and the phone's alarm and notice settings.
- Self-care: water reminder switch and the weather city now live in Settings.
- System: offline mode (blocks updates, weather and MAGI), check for updates, backup to a .zip file and restore (the MAGI key is never included) and "Delete my data".
- MAGI: optional context to attach, ready-made finance/health/well-being profile, import and export of profiles (.json or .md), and an optional second round between cores.

### Changed
- Every task now carries a change counter and the time of its last change, and task ids are never reused. Tasks saved before keep loading.
- Backup and restore are paused: the rows are hidden in Settings → System until the maintainer asks for them back (the code stays).
- MAGI (contract v1.1): a result needs two valid votes, Casper only breaks a tie when all three voted, the second round shows each core its own vote and the others' confidence, and markdown profiles obey the same size limits as JSON.
- The Updates screen is now part of Settings → System, and the weather city moved from Routines to Settings → Self-care.
- Every pop-up is now a bottom sheet that closes by pulling down (confirmations, mood record, "my day changed", postpone reason, update notice, date picker); no more dialog windows. The update notice keeps the reminder options in a collapsible row.
- Text fields and the collapsible settings panel now have rounded corners everywhere; fields lose focus (and stop blinking the cursor) when the keyboard closes or you tap outside; new task no longer opens the keyboard by itself.
- Deadline tasks: "All done" now comes first on the Now screen, because the other answers keep the task for tomorrow.
- - Tap a task in Today, the task list or the Menu search to see all its details first; "Edit" opens the form.
- Drag sideways on Now, Today, Results or Menu to move to the neighbouring tab; the next page follows your finger.
- New task: the time is a rounded row that opens the clock in a bottom sheet.
- - Now: tapping the task card opens its details. New task form: fields and options sit in filled rounded blocks.
- - Tasks can have a duration and can be saved with no time yet: they wait in a "No time yet" box in Today, never ring, and get a time when you pick one. Tasks saved before keep working.
- - Today: a Timeline view next to the list. The day is a grid of hours; hold a task and drag to move it, drag its bottom edge to change how long it takes. A change that would overlap another task is not saved.
- - While you do a task, a quiet notification counts down to its end (its duration, or 30 minutes). Two optional heads-ups in Settings → Reminders: 10 minutes before a task rings and 5 minutes before a started one ends.
- - Results: goals with a deadline that follow themselves from the log (time spent or tasks finished, for all areas or one; a minimum to reach or a limit not to pass; an expired minimum keeps counting through today), time by area for the last 30 days, and the hours at which you start things.
- - A task with no time yet can be marked as done from its details, or given a time.
- - Settings → Claude: "Claude can act directly" now works. Only moving a time or deadline and setting a first step can be applied by Claude without your tap; creating tasks is still only proposed, and deleting or finishing never happen. Every change is listed in Claude's log with before and after and can be undone item by item or as a batch; a field you changed yourself afterwards is kept.
- - Settings → About now follows the BoomListener layout: icon, name and version chips, then grouped rows with the developer's GitHub photo (saved on the phone, checked at most once a week, skipped in offline mode).
- - Refusing one of Claude's proposals now lets you write a short reason, which Claude can read in its log.
- - Two optional notices in Reminders: a morning "Plan of the day" (from 8:00) and a "Night summary" (from 21:00), each at most once a day and skipped when there is nothing to say.
- - "Release Claude" (Settings → Claude): after 10 of your own decisions in 60 days with at least 90% approved, the app offers to let Claude apply that type of change (move time or deadline, first step) by itself. Creating tasks can never be released. Two undos in 14 days suspend a released type and counting starts over. Claude's direct changes now apply only to released types. Idea inspired by Flow (GPL-3.0); no code copied.

### Fixed
- A double tap can no longer mark the next task.
- The task list follows the phone 12h/24h setting.
- Damaged stored data is set aside instead of closing the app.
- Leaving the task editor with changes now asks first.
