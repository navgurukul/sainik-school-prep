# Sainik School Prep

A free Android app for children preparing for the Class 6 entrance tests of Sainik Schools (AISSEE) and Navodaya
Vidyalayas (JNVST). Ten questions a day, practice by topic, and full mock tests with an OMR sheet, in Hindi and English,
with every answer explained. It works offline, with no ads and no sign-in.

Made by [NavGurukul](https://www.navgurukul.org), a non-profit.
[On Google Play](https://play.google.com/store/apps/details?id=org.navgurukul.sainik) · [Website](https://www.navgurukul.org/sainik-prep)

**This is not an official app.** It is not connected with or approved by the National Testing Agency, the Sainik Schools
Society, Navodaya Vidyalaya Samiti or the government. For official information see
[exams.nta.nic.in](https://exams.nta.nic.in/sainik-school-society/) and [navodaya.gov.in](https://navodaya.gov.in).

## Set it up on your computer

You need JDK 17 and the Android SDK, version 36 (`ANDROID_HOME`, or `sdk.dir` in `local.properties`).

```bash
bash tools/get_fonts.sh                                          # the app's own font, once (see below)
./gradlew :core:test testDebugUnitTest :app:assembleDebug        # tests, and app/build/outputs/apk/debug/
```

On Windows, run the first line in Git Bash.

### The font

The app's text is set in **Synonym**, by the Indian Type Foundry. It is free to use, but its licence doesn't let us
pass the files on, so they aren't here. `tools/get_fonts.sh` downloads your own copy
[from Fontshare](https://www.fontshare.com/fonts/synonym) into `fonts/brand/`, under the
[ITF Free Font License](https://www.fontshare.com/licenses/itf-ffl), and the next build uses it. If the script can't
download it, get Synonym from that page and save the three OTF files as `fonts/brand/synonym_medium.otf`,
`synonym_semibold.otf` and `synonym_bold.otf`.

Git ignores these files: please never commit them. Without them the app still builds, with
[Hind](https://github.com/google/fonts/tree/main/ofl/hind), an open font, and looks a little different.
Release builds pass `-PrequireBrandFonts=true`, which stops the build if Synonym is missing.

### Analytics

The app on Play sends anonymous counts, such as "full test finished", through a Firebase project whose
`app/google-services.json` isn't here. Without that file the app works and sends nothing.

## What is where

- `core/`: the papers, the maths and reasoning question generators, and progress. Plain Kotlin.
- `app/`: the Android app. The written questions are in `app/src/main/assets/content`.
- `docs/exam-pattern.md`: the exam patterns, with their official sources.
- `fonts/open/`: the open font used when Synonym isn't there.
- Rules for changes: [AGENTS.md](AGENTS.md).

## Licence

Copyright © 2026 NavGurukul Foundation for Social Welfare.

Sainik School Prep is free software: you can redistribute it and/or modify it under the terms of the GNU General Public
License, version 3, as published by the Free Software Foundation. It comes with no warranty. See [LICENSE](LICENSE).

These parts have their own licences:

| Part | Licence |
|---|---|
| Synonym (not in this repository) | ITF Free Font License. The GPL does not cover it |
| Baloo 2, Hind | SIL Open Font License 1.1 |
| Google's Firebase libraries (downloaded by the build) | Google's own terms; they are not free software |

The names "Sainik School Prep" and "NavGurukul", their logos, and the icons of our other apps
(`app/src/main/res/drawable-nodpi/more_*.webp`) are not covered by the licence.
