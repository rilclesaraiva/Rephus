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
- Rain (optional, automatic): checked in the 4 hours before getting ready; 50% or more around the departure brings that alarm 20 minutes forward and says so. 30 °C or more raises the water goal that day.
- Late departures: 3 in a row over 5 minutes late move the get-ready time earlier by the average delay (at most 30).
- Other apps (off by default): checked when an alarm rings and, optionally, about every 15 minutes at bedtime and after waking; two levels, an ignore list, wording by app category. Postponing is the way out for 15 minutes.
- Leaving: rings the chosen minutes before departure; at once if that moment has passed.

## Under study

## Cautions
Mood next to behaviour shows coincidence, not cause. Weather forecasts can be wrong. Rephus is not a medical treatment.
