# Privacy policy

Last updated: December 20, 2026

**Responsible:** rilclesaraiva (maintainer of Rephus), Brazil. **Contact:** saraivarilcle@gmail.com

## What the app does with data
The current development build has no account, ads, analytics or trackers. It uses the network to check for updates (can be turned off), for the weather if you choose a city, to ask MAGI, to show the developer's photo in About, and, only if you pair this phone in Settings → Claude, to keep a copy of your tasks on the Rephus server (below). Without pairing, your tasks and history are never sent.

What you type (tasks, first steps, notes, obstacles and plans, areas, inbox items, free time windows, the things you count days without, water settings (including weight, if you enter it) and postponement reasons) and the task times are stored only on your device. Voice notes you record (the microphone is used only while you record) are kept in the app's private storage and deleted when no task uses them. Android cloud backup is disabled for the app. The app also keeps a history on your device: when it was opened, when alarms rang, what you started, finished (and how it went) or postponed (task title, area and reason), time changes the app made, the glasses of water you log, when you say your day changed, meals and delivery amounts you log, the moods you pick and when you say you woke up, left home or arrived at work. "Delete history" on the Results screen erases it (the "days without" counters are deleted on their own screen). Deleting a task removes it from your task list but not past history entries; uninstalling the app removes everything. A one-off task is removed when you mark it as finished.

**MAGI (decisions).** When you tap "Ask MAGI" on the Decide screen, the question, the options and "what matters most" you typed are sent to the provider, address and model you configured in Settings → MAGI, together with your own API key, in four separate requests. Only if you tick them for that question, the titles, times and first steps of today\'s tasks or of tasks in an area are added. Nothing else is sent: no notes, history, mood or voice notes. A profile file you import is stored on the device and only changes the instructions given to the model. The provider's own terms and privacy policy apply to what it receives. The key is stored only in the app's private storage on your device (not in the repository or the app file). The three answers are shown on screen and kept only if you create the task with them in its note. If the result is approval and you tap "Suggest tasks", one more request goes to the same provider with the question, options, the three votes with their reasons and, if you attached them, the same task titles, times and first steps. A suggested task is created only when you tap "Create" on it.

**Claude and the Rephus server (optional, Settings → Claude).** Nothing is sent until you tap "Pair with Google". Pairing opens the server's sign-in page in your browser; only the maintainer's own Google account is accepted, so this feature is for the maintainer's installation. After pairing, the app sends the server a copy of your task list (title, first step, time, weekdays, area, deadline, repeat, and state such as pending, started or postponed) when you open the app and a few seconds after a task changes, or when you tap "Sync now". It never sends notes, voice recordings, obstacles, plans, history or the MAGI key. The server (a Cloudflare Worker with a D1 database) keeps that copy, a pairing token (stored there only as a hash) and a diary that Claude may write; Cloudflare, which hosts it, receives your IP address. The Claude app can read this copy through the maintainer's connector. On the phone the token is stored encrypted with the Android keystore and is not in backups. Claude can leave proposed changes on the server; the app downloads them and, for each one, sends back only whether you approved or rejected it. Proposals not decided in 48 hours expire. "Unpair this phone" deletes the token and asks the server to forget the phone. Offline mode blocks all of this.

**Backup, offline mode and deleting data (Settings → System).** "Make a backup" writes one .zip file with your tasks, history, voice notes, habits, water, weather city and settings to a place you choose; the app does not upload it anywhere. The MAGI key, the server token and update bookkeeping are not in the file. "Restore" reads a file you choose and replaces what is on the phone. "Offline mode" stops every request the app would make (updates, weather, MAGI and the Rephus server). "Delete my data" erases everything the app stores on the phone, including the MAGI key.

**Updates.** When opened (at most every 10 minutes) the app asks GitHub whether there is a newer release; GitHub receives your IP address under its own policy. No task or history is sent. "Update notices" in Settings → System → Updates turns the automatic check off.

**Other apps (optional).** If you turn it on and grant "usage access", at the moment an alarm rings (and, if you also turn on the bedtime option, about every 15 minutes at bedtime and just after you say you woke up) the app reads which app is on screen (from the system's records of the last 2 hours) to name it in the alarm or reminder. That information is not stored or sent. The list of apps you choose to ignore stays on your device. To show that list, the app reads the names of the apps you can open. "Display over other apps" is used only to open Rephus on top in the extreme level.

**Weather (optional).** Nothing is sent until you type a city. Then the city name goes once, and its coordinates are sent automatically (about once an hour at most, only when a departure is coming up or water tracking is on) to [Open-Meteo](https://open-meteo.com/en/terms), which also receives your IP address and says it keeps server logs for 90 days. The app does not read your location. "Forget city" removes it from the device.

Alarm notifications show the task, first step, plan and note, and may appear on the lock screen.

The About screen downloads the developer's public GitHub profile photo (github.com/rilclesaraiva.png), once, then checks for a new one at most once a week. The request carries no data about you beyond what any request does (your network address); it is skipped in offline mode.

If you refuse one of Claude's proposals you may write a short reason; it is sent to the Rephus server so Claude can read it in its log. Leave it empty to send nothing.

Permissions: network (optional features), microphone (only for voice notes), notifications, exact alarms and full-screen alarms (to ring on time), and start on boot (to restore alarms after a restart).

Links on the About screen (GitHub and these pages) open in your browser. Those sites receive your request, including your IP address, under their own policies.

## Sharing and retention
The maintainer receives no data from the app. If you send an e-mail or open an issue, what you write is used to answer you and is kept until you ask for its deletion; issues are public and hosted by GitHub.

## Your rights
Under Brazil's LGPD and the EU's GDPR you may ask for access to, correction or deletion of personal data by writing to the contact above.

This policy will be updated before any new data handling is added.
