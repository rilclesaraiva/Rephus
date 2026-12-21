# Rephus

A life manager that keeps nudging you until you start. **Early development: no public release yet.**

## Features
- Tasks with a time, a first step and weekly repetition
- A "Now" screen showing one thing at a time
- An alarm that comes back until you choose "Started" or "Postpone" (with a reason)
- Your own note to yourself shown with the alarm
- An inbox sorted by importance and urgency, areas, and if-then plans for obstacles
- A log of what you start and finish, a mood diary and a results screen
- Routines for waking, leaving and bedtime, and a restart mode that shows one thing only
- Care tasks every so many days, counted from when you last did them
- MAGI: three perspectives on a decision before it becomes a dated task (needs your own API key)
- Deadlines that come back daily until done, and dated decisions
- Optional automatic rain check: the get-ready alarm rings earlier when rain is likely
- Optional: notices when an alarm finds you on another app
- Free time windows: a task you allow to move changes time when it keeps not happening

Why these: [methods and their limits](docs/features/methods.md). Rephus is not a medical treatment.

## Privacy
Rephus has no account, ads or analytics. Tasks stay on your device. The network is used to check GitHub for updates (can be turned off), for the optional weather check, to send a decision to the AI provider you configure when you ask MAGI (with your own key, kept only on your device), and, only if you pair the phone in Settings → Claude, to keep a copy of your task titles, times and first steps on the maintainer's server so the Claude app can read them ([Open-Meteo](https://open-meteo.com/)). It asks for notification, exact alarm, full-screen alarm and start-on-boot permissions, and for the microphone only if you record a voice note. See the [privacy policy](docs/privacy.md).

## 🤖 Built with AI ("vibe coding")

In the spirit of transparency: **Rephus is developed with heavy use of AI.**
Most of the code is written by [Claude](https://claude.ai) (Anthropic) under the
direction of the human maintainer, a workflow often called *vibe coding*.
We take care that it doesn't turn into AI slop:

- **The maintainer decides, the AI executes.** Every feature starts from a real
  need, and every build is tested on real devices before the next round.
- **Written rules the AI has to follow.** [`CLAUDE.md`](CLAUDE.md) sets the
  architecture, privacy limits and process, and is updated with every decision.
- **Tests and automated builds.** Every change goes through GitHub Actions,
  and a failing test means no build.
- **No release without approval.** Nothing is published without the
  maintainer's explicit approval.
- **Honest changelogs.** [`CHANGELOG.md`](CHANGELOG.md) says what changed,
  including what is still broken.

If AI-assisted code is a concern for you, now you know, and you are welcome to
read every line. Found something careless? Please [open an issue](../../issues).

## Installation
There is no public release yet.

## License
[GPL-3.0](LICENSE)

## Legal
[Privacy](https://rilclesaraiva.github.io/Rephus/privacy) · [Terms](https://rilclesaraiva.github.io/Rephus/terms) · [Licenses](https://rilclesaraiva.github.io/Rephus/licenses)

## ☕ Support the project

Rephus is free and maintained independently. If it's useful to you, you can
support its development with a coffee:

[![Buy Me a Coffee](https://img.shields.io/badge/Buy%20Me%20a%20Coffee-support-FFDD00?logo=buymeacoffee&logoColor=black)](https://buymeacoffee.com/saraivarilcle)

**Contact:** [saraivarilcle@gmail.com](mailto:saraivarilcle@gmail.com)
