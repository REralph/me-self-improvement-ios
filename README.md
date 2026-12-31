# ME (Self-Improvement) – iPhone

![Kotlin](https://img.shields.io/badge/Kotlin-Multiplatform-7F52FF?logo=kotlin&logoColor=white)
![Compose Multiplatform](https://img.shields.io/badge/UI-Compose%20Multiplatform-4285F4?logo=jetpackcompose&logoColor=white)
![iOS](https://img.shields.io/badge/iOS-16%2B-000000?logo=apple&logoColor=white)
[![Check](https://github.com/REralph/me-self-improvement-ios/actions/workflows/check.yml/badge.svg)](https://github.com/REralph/me-self-improvement-ios/actions/workflows/check.yml)
![License: MIT](https://img.shields.io/badge/License-MIT-green.svg)

**ME** is a self-improvement app I designed and built. It puts a habit tracker, a skin-care scheduler, a vitamin
scheduler, a to-do list and a dream recorder on one calendar, and turns each day into a score.

This is the **iPhone** app. There are also [ME for Android](https://github.com/REralph/me-self-improvement-android) and
[ME for Windows](https://github.com/REralph/me-self-improvement-desktop).

<table>
  <tr>
    <th width="25%">Calendar and to-do list</th>
    <th width="25%">Skin care and vitamins</th>
    <th width="25%">Vitality score</th>
    <th width="25%">Dream recorder</th>
  </tr>
  <tr>
    <td width="25%"><img src="docs/screenshots/calendar.png" width="180" alt="The month with each day's habits and points, the to-do list and tonight's skin care"></td>
    <td width="25%"><img src="docs/screenshots/schedulers.png" width="180" alt="Tonight's skin care between yesterday's and tomorrow's, and the day's vitamins by the time to take them"></td>
    <td width="25%"><img src="docs/screenshots/vitality.png" width="180" alt="How long since each habit, and today's points so far"></td>
    <td width="25%"><img src="docs/screenshots/dreams.png" width="180" alt="A list of recorded dreams"></td>
  </tr>
</table>

*Pictures from a simulated iPhone, with invented sample data.*

## What it does

- **Habit tracker.** Tick habits off on a month calendar, with streaks, how long since the last time, breaks and notes.
- **Skin-care scheduler.** Plans every evening: exfoliating nights, serum nights and rest nights, never two exfoliating
  nights in a row, and gentler when the sun is strong.
- **Vitamin and supplement scheduler.** What to take in the morning, at midday and in the evening, with each day's total
  checked against NHS and EFSA upper limits. You can add your own.
- **To-do list and repeating tasks.** Events and chores that come round every few days, weeks or months, with reminders.
- **Dream recorder.** Write a dream down before it fades, keep drafts and search old ones.
- **Vitality score.** Each day is worth 100 points from vitamins, skin care, chores and habits, with bonus points on top. The
  card shows where points were lost and what to change.
- **The long view.** [The whole year](docs/screenshots/life.png) as one coloured table of days, and a whole life as a grid of months.

Not here yet, but in the Android app: the gym log, work shifts, the voice assistant and the link with the Windows app.

Everything you record stays on the iPhone, in one file you can copy in the Files app (On My iPhone › ME).

## Install

There is no App Store version. `ME.ipa` in the [latest release](https://github.com/REralph/me-self-improvement-ios/releases/latest)
can be put on an iPhone (iOS 16 or newer) from a computer:

1. Install [Sideloadly](https://sideloadly.io) on a Windows PC or a Mac, and connect the iPhone with its cable. On Windows it
   also needs iTunes and iCloud from Apple's website, not the Microsoft Store ones ([its FAQ](https://sideloadly.io/faq) has the links).
2. Open `ME.ipa` in Sideloadly, sign in with your Apple ID and press **Start**.
3. On the iPhone, switch on **Settings › Privacy & Security › Developer Mode**, then trust your Apple ID under
   **Settings › General › VPN & Device Management**.

With a free Apple ID, Apple makes the app stop after **7 days**. Sideloadly can renew it by itself while the iPhone is connected
(its automatic refresh), or do the same again; your records stay. With a Mac you can also build it yourself, see below. So far it
has been tested on simulated iPhones only.

## Under the hood

- **One codebase for two phones.** The planners, the score, the calendar and the dream pages are the Android app's own Kotlin
  files (about 150 of them), compiled for the iPhone with **Kotlin Multiplatform** and **Compose Multiplatform**.
  [`tools/sync_from_android.py`](tools/sync_from_android.py) copies them over with a few checked edits, so the two apps can't
  drift apart.
- **Java's date library, written again.** Kotlin on the iPhone has no `java.time`, which those files use everywhere. The parts
  they need are rewritten in [`iosMain`](app/src/iosMain/kotlin/java/time) and compared with the real one on thousands of
  dates, including every change of the clocks.
- **Records in one file.** The same questions the Android app asks its Room database are answered from a JSON file, which is
  replaced in one step, so it is never left half written.
- **Tested on every push by GitHub Actions**: over 600 tests on Linux and again on a simulated iPhone, which then starts the
  app and takes the pictures above. Before a change goes out, one more test taps and types its way through the app, closes it
  and checks that everything is still there.

**Built with:** Kotlin Multiplatform, Compose Multiplatform, Material 3, coroutines and Flow, kotlinx.serialization, SwiftUI,
UserNotifications, XcodeGen, GitHub Actions.

## Build

On a Mac with Xcode, JDK 17 or newer and [XcodeGen](https://github.com/yonaskolb/XcodeGen):

```bash
cd iosApp && xcodegen          # makes ME.xcodeproj: open it and press Run
iosApp/make-ipa.sh             # an unsigned ME.ipa (iosApp/build)
./gradlew :app:desktopTest     # the tests; also works on Windows and Linux
```

ME was called Mimi until December 2026, so a few names in the code still say so.

## Licence

[MIT](LICENSE) © 2026 Ralph Estrocio
