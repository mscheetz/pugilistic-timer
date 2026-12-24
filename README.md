# Pugilistic Timer

A focused round timer for boxing and combat-sport training, built as a native
Android app with Kotlin and Jetpack Compose (Material 3).

The app is a single-screen experience: a large circular countdown with
phase-coloured accents, and a workout-settings card that appears whenever the
timer is idle.

## Features

- **Round timer** — defaults to `3:00` with a `3:00` / `5:00` preset pair and
  `±15s` fine adjustment (`0:15`–`30:00`).
- **Warning backoff** — default `10s`; presets `5s`, `10s`, `15s`, `20s`, and
  `30s`. Options that would leave less than five seconds before the closing
  bell are disabled.
- **Start countdown** — default `10s`; adjustable in `5s` steps (`0:00`–`1:00`,
  including no countdown at all).
- **Rounds** — default `5`; adjustable from `1` to `30`.
- **Rest between rounds** — default `1:00`; adjustable in `15s` steps
  (`0:00`–`10:00`, including back-to-back rounds).
- **Sound cues** — synthesized bell and wooden clapper that play alongside
  whatever music or podcast is already running.
- **Pause / Resume** — available in the countdown, round, and rest phases, from
  the app or from the notification.
- **Background operation** — a `mediaPlayback` foreground service, a partial
  wake lock while the clock is running, and an ongoing notification with
  Pause/Resume and End actions. A silent completion notification is posted when
  the workout finishes.
- **Light / Dark / System theme** — defaults to System and is switchable from
  the theme button in the header.
- **Persistent settings** — round preferences and theme are stored with
  Preferences DataStore.
- **Boxing-glove branding** — the adaptive launcher icon, in-app header mark,
  and notification small icon all use a boxing glove.
- **No setup friction** — sane defaults, one tap to start, and a confirmation
  before ending an active workout.

## Sound cues

| Moment | Cue |
| --- | --- |
| Countdown reaches zero / round 1 starts | Single bell |
| Break ends / next round starts | Single bell |
| Warning backoff reached during a round | Wooden clapper, two strikes |
| A round ends and another round follows | Triple bell |
| The final round ends | Five bells |
| End workout / dismiss finished workout | Pending cue tails are cancelled |

## Behaviour decisions

These are the places where the specification left room for interpretation:

- **Five bells replace the triple bell on the final round.** The final round
  ends with a five-bell sequence rather than a triple bell followed by five
  more.
- **The clapper still fires on the final round** when the warning backoff is
  reached, before the five-bell finish.
- **Warning backoff is clamped.** A round always keeps at least five seconds
  between the clapper and the closing bell; shrinking the round length
  re-clamps the warning value.
- **Zero rest is supported.** With `0:00` rest, the triple bell and the next
  round's opening bell are layered rather than cutting each other off.
- **Delayed ticks never cause drift.** Remaining time is calculated from
  monotonic phase deadlines, and overshoot is carried into the next phase. If
  the process was frozen through an entire warning window and the next tick
  lands at or past the closing bell, the clapper is skipped rather than fired
  on top of the bell.
- **Settings are locked during an active or completed workout.** They return
  after ending the workout or choosing *Adjust settings* on the completion
  screen.
- **Audio mixes, it does not take focus.** Cues use `USAGE_MEDIA` without
  requesting audio focus, so music keeps playing. Cue volume follows the
  device's media volume. No sound plays during countdown ticks.
- **Background lifetime is tied to the app process.** The foreground service
  uses `START_NOT_STICKY`; a force-stop or process death ends the active
  session rather than silently resuming a stale one.
- **Notification permission.** On Android 13+ the app requests notification
  permission once per process when the first workout starts. If it is denied,
  the timer and audio cues still work, but Android hides the notification.
- **Minimum Android version is 8.0 (API 26).** Compile and target SDK are 35.

## Project structure

```
app/src/main/java/com/pugilistic/timer/
├── PugilisticApp.kt            Application + manual dependency container
├── MainActivity.kt             Edge-to-edge Compose host + splash screen
├── data/
│   ├── AppSettings.kt          Preferences model, defaults, normalisation
│   └── SettingsRepository.kt   Preferences DataStore persistence
├── timer/
│   ├── WorkoutTimer.kt         Pure, clock-agnostic workout state machine
│   ├── TimeFormat.kt           M:SS / H:MM:SS formatting helpers
│   ├── TimerController.kt      Process-wide controller + 50 ms ticker
│   ├── SoundPlayer.kt          SoundPool player for bell/clapper sequences
│   └── TimerService.kt         Foreground service, notification, wake lock
└── ui/
    ├── MainViewModel.kt        Optimistic settings state + timer actions
    ├── TimerCallbacks.kt       UI-to-ViewModel callback interface
    ├── TimerScreen.kt          Root screen, top bar, theme menu, dialogs
    ├── TimerHero.kt            Ring, phase badge, round pips, action buttons
    ├── SettingsPanel.kt        Grouped workout settings card
    └── PugilisticTheme.kt      Material 3 colour schemes + typography
app/src/main/res/
├── raw/                        Synthesised bell.wav and clapper.wav
├── font/                       Barlow Condensed (SIL OFL)
└── drawable/, mipmap-anydpi/   Boxing-glove launcher icon + notification icons
scripts/generate_sounds.py      Reproducible stdlib-only sound synthesis
licenses/BarlowCondensed-OFL.txt
licenses/PhosphorIcons-LICENSE.txt
```

## Building and running

Requirements:

- JDK 17 or newer (verified with OpenJDK 21)
- Android SDK Platform 35 and Build-Tools 35.0.0
- An Android Studio recent enough for AGP 8.7 / Kotlin 2.0, or just the CLI

Point Gradle at your SDK (Android Studio does this automatically, or create
`local.properties` with `sdk.dir=/path/to/android-sdk`), then:

```bash
./gradlew assembleDebug               # debug APK
./gradlew testDebugUnitTest           # JVM + Robolectric tests
./gradlew lintDebug                    # Android lint
./gradlew assembleRelease              # minified, signed release APK
```

Install either build on a connected device or emulator:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/release/app-release.apk
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk` and the
release APK to `app/build/outputs/apk/release/app-release.apk`.

### Release signing

Android refuses to install unsigned APKs. By default `assembleRelease` signs
the release build with the local debug key, which keeps it installable and lets
it upgrade an installed debug build in place. That is fine for personal
installs and testing.

For a Play Store or otherwise permanent release key, generate a keystore, keep
it outside version control, and create a git-ignored `keystore.properties` in
the project root:

```properties
storeFile=keystore/pugilistic-release.jks
storePassword=your-store-password
keyAlias=pugilistic
keyPassword=your-key-password
```

When that file exists, Gradle automatically signs the release build with it
instead of the debug key. Keep the keystore and passwords backed up: Android
requires future updates to be signed with the same key.

## Testing

51 JVM tests cover the app without needing an emulator:

- `WorkoutTimerTest` (19) — countdown/round/break sequencing, exact cue counts,
  clapper-once semantics, zero countdown/rest, overshoot across boundaries,
  pause/resume, reset/silence, settings sanitisation, and final-round behaviour.
- `TimeFormatTest` (4) — rounding, padding, hour rollover, negative guards.
- `AppSettingsTest` (6) — spec defaults, normalisation, theme storage keys.
- `SettingsRepositoryTest` (3) — DataStore defaults, field round-trip, clamping.
- `TimerScreenTest` (13) — Compose UI rendered under Robolectric: idle defaults,
  every settings control, disabled boundaries, theme menu, each timer phase,
  end-workout confirmation, and completion actions.
- `MainActivityTest` (6) — real `MainActivity` + `MainViewModel` + `TimerService`:
  start intent, foreground notification and actions, wake lock acquisition and
  release, notification Pause/Resume/End, finishing a workout on a simulated
  clock, completion notification, and settings flow-through.

Robolectric downloads its Android framework runtime jar on first use, so the
first test run needs network access (or a warm Gradle/Robolectric cache).

## Assets and licenses

`app/src/main/res/raw/bell.wav` and `clapper.wav` are original synthesized
recordings. Regenerate them with:

```bash
python3 scripts/generate_sounds.py
```

The UI uses Barlow Condensed, bundled under the SIL Open Font License; see
`licenses/BarlowCondensed-OFL.txt`.

The launcher icon, header mark, and notification small icon use the Phosphor
Icons "boxing-glove" glyph (MIT); see `licenses/PhosphorIcons-LICENSE.txt`.
