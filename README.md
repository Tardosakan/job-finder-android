# Job Finder for Android

A native Android app (Kotlin, Jetpack Compose, Material 3) for
[job-finder](https://github.com/Tardosakan/job-finder), a personal job finder that collects
job ads daily, ranks them by per-profile preferences and serves them from a home server over
Tailscale. The app shows the ranked jobs as swipe cards.

Work in progress: built step by step after `docs/plan-android-app.md` in the job-finder repo.

## Build and run

Needs Android Studio (it brings the Android SDK and a JDK).

- **Android Studio:** open this folder, pick a device (an emulator or a phone with USB
  debugging on), click Run.
- **Command line (Windows):** `gradlew.bat assembleDebug` builds
  `app/build/outputs/apk/debug/app-debug.apk`.

## Checks

```bash
gradlew.bat spotlessCheck lintDebug testDebugUnitTest assembleDebug
```

Formatting and style: ktlint through Spotless (`gradlew.bat spotlessApply` fixes it).
