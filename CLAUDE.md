# CLAUDE.md

Guidance for Claude Code in this repository. Keep it short.

## The app

The native Android app (Kotlin + Jetpack Compose) for the personal job finder: it shows the
ranked jobs from the Asus home server's `/api/...` as swipe cards, and replaces the phone PWA
step by step. Built together so the author learns Kotlin and Android (all new to them).

Design and plans live in the server repo, not here (WSL: `~/projects/job-finder`,
GitHub: `Tardosakan/job-finder`):

- the design and its 11 steps: `docs/plan-android-app.md`
- the current step: `docs/plan-android-step-N.md` (ticked boxes = done)

Beyond the screens (step 12): `work/CvWatcher` (WorkManager, every 15 min) posts the "CV
ready" notifications; `files/CvDocumentsProvider` puts approved CVs in Android's file
picker (a picked PDF lives in `cacheDir/picker/` only while it is open).

How the author likes to work is in that repo's `CLAUDE.md` ("How I like to work"); it holds
here too (plain words, one step at a time, say which window, compare to C#, "your function").

## The checks

Run from WSL in this folder; all must pass before every commit (`BUILD SUCCESSFUL`):

```bash
cmd.exe /c gradlew.bat spotlessCheck lintDebug testDebugUnitTest assembleDebug
```

`cmd.exe /c gradlew.bat spotlessApply` fixes the formatting (ktlint through Spotless).

The Compose UI tests (`ui/**/*ScreenTest.kt`, `CardStackTest.kt`) run on the PC with
Robolectric inside `testDebugUnitTest`. One class: `--tests
"io.github.tardosakan.jobfinder.ui.me.MeScreenTest"` (the full name: `cmd.exe` expands `*`).

## Rules

- **Git only from WSL** for this repo, never Windows git or Android Studio's Git buttons
  (they disagree on line endings and the executable bit). `core.fileMode` is `false`.
- Never write the real tailnet name into the repo: write `<tailnet>`. The server address
  lives in `local.properties`, which stays git-ignored.
- Real ads never go into the repo: tests use made-up jobs.
- Current ways only: Kotlin DSL (`*.gradle.kts`), the version catalog
  (`gradle/libs.versions.toml`, every version there), Compose (no XML layouts), no `kapt`.
- `.idea/` is git-ignored (Android Studio rebuilds it from Gradle).
