# Adaptive behaviour (design notes)

Status: the event log, finishing, the mood diary, the results screen, restart mode, the three routines, free time windows, the first moving rule and care tasks by interval exist. Everything else is an idea under study, not a promise.

## Loop
Log what happens, notice patterns, change one thing, tell the person (with undo), check whether it helped, revert if not. Rules first, on the device.

## Decided
- The app moves flexible tasks by itself and says so. Fixed commitments are not moved.
- Restart mode: when everything is being ignored, hide the past and the future and show only the first thing.
- "My day changed" puts today off by 1 hour, 3 hours or to tomorrow (not bedtime); that day does not count against any task.
- Wake and sleep times come from the person's own logs, not from a fixed profile.

## Current rules (first values, to be tuned with use)
- Restart mode: 6 unanswered alarms, or an unanswered alarm 2 days old.
- Moving: only repeating tasks marked as movable, and only into a free window covering all their days. After 3 alarm days in a row without a start within 30 minutes, the time changes (preferring the hour with most starts). The app says so; going back also stops further moves. It runs when the app is opened, and a task with an alarm waiting is not moved.
- Sleep hours: from 1 hour after bedtime (23:00 if none) to the usual logged wake-up (07:00 if none), repeats wait.
- Water (off by default): a gentle check every 2 hours while awake, only when behind the share of the day that has passed.
- A task stopped halfway 3 times in a row: suggest a smaller first step.
- 3 or more tasks above the usual starts per day: offer to leave only the important ones for today.
- Leaving: rings the chosen minutes before departure; at once if that moment has passed.

## Under study
- Optional weather check to suggest preparing earlier (off by default; chosen city, no GPS).
- Optional intervention over other apps, with levels, an ignore list, category-based tolerance and a short "I need it now" exit.
- Days free of a habit, counted as a total and not only as a streak.
- Meal and delivery-spending awareness.

## Cautions
Mood next to behaviour shows coincidence, not cause. Weather forecasts can be wrong. Rephus is not a medical treatment.
