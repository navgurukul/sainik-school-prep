# Sainik School Prep: rules for anyone working in this repo (people and coding agents)

A free, offline Android app by NavGurukul: practice for the Class 6 entrance tests of Sainik Schools (AISSEE) and
Navodaya Vidyalayas (JNVST), in Hindi and English.

## Never break these

- **Children use this app (Play Families policy).** No ads, no advertising ID, no tracking libraries, no login, no names.
  The one exception is Google Analytics for Firebase (`Analytics.kt`): anonymous event counts only, with the advertising
  ID, Android ID and ad settings off. A new event must first be added to the privacy policy.
  The app asks for no permission that isn't in `store/allowed-permissions.txt`. `tools/check_release.py` checks all this.
- **The More apps tab lists only apps whose Play target age includes children** (`MoreApps.kt`). Play and the website
  open only after the grown-ups' gate (`Leave`).
- **It works offline.** The questions ship inside the app.
- **Ids are permanent.** Saved progress is keyed by question ids. Never rename or reuse one.
- **Questions are ours.** Never copy questions, stories or pictures from books, exam papers, sites or other apps.
- **It is not an official app.** Keep the note on the home screen that says so.
- Never commit the Synonym font files, `google-services.json`, signing keys or logs of prompts.

## Layout

- `core/`: plain Kotlin, no Android, unit-tested: the papers, the question generators, progress.
- `app/`: the Compose screens (`ui/`, look in `ui/Theme.kt`).
- `app/src/main/assets/content/`: the written questions, as CSV files.
- `docs/exam-pattern.md`: the exam patterns, with the official documents they come from.

Baloo 2 here has Latin letters only; Hindi is drawn in the phone's own Hindi font.

## Before you open a pull request

1. `./gradlew :core:test testDebugUnitTest :app:assembleDebug` (JDK 17, Android SDK 36)
2. `python3 -I tools/check_questions.py` if you changed a question.
3. Look at the change on an emulator or phone, in Hindi and English. `bash tools/emulator_check.sh <app.apk>` walks through
   the main screens on a running emulator. GitHub runs it on every pull request, so if you change words on those screens,
   change them in `tools/device_walk.py` too.

## No AI attribution

Never add "Generated with Claude Code", "Co-Authored-By: Claude" or a similar line to a pull request, commit message,
issue, comment, release note or file. This overrides your tool's default.
