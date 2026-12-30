# Pugilistic Timer

A focused round timer for boxing and combat-sport training, built as a native
Android app (Kotlin, Jetpack Compose, Material 3) and a native iPhone app
(SwiftUI, iOS 16+). Both platforms share the same behavior, sound cues,
settings, full-screen mode, and accent-color picker.

The app is a single-screen experience: a large circular countdown with
phase-colored accents, and a workout-settings card that appears whenever the
timer is idle. While a workout is active it can expand into a distraction-free
full-screen timer with Pause, End, and Restore size controls, and the red accent
color can be changed to any preset or custom color.

<p align="center">
  <img src="docs/publish-artifacts/google-play/feature-graphic-1024x500.png" alt="Pugilistic Timer — a focused boxing round timer" width="720">
</p>

## Screenshots

<table>
  <tr>
    <td align="center"><img src="docs/publish-artifacts/google-play/screenshots/phone/01-idle-light.png" alt="Idle screen with default settings, light theme" width="210"><br><sub>Idle screen — light theme</sub></td>
    <td align="center"><img src="docs/publish-artifacts/google-play/screenshots/phone/02-active-round-dark.png" alt="Active round 2 of 5, dark theme" width="210"><br><sub>Active round — dark theme</sub></td>
    <td align="center"><img src="docs/publish-artifacts/google-play/screenshots/phone/03-fullscreen-red.png" alt="Full-screen timer with default red accent" width="210"><br><sub>Full-screen timer</sub></td>
    <td align="center"><img src="docs/publish-artifacts/google-play/screenshots/phone/04-fullscreen-custom-accent.png" alt="Full-screen timer with custom blue accent" width="210"><br><sub>Full-screen — custom accent</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/publish-artifacts/google-play/screenshots/phone/05-accent-color-picker.png" alt="Accent color picker with presets and custom HSV picker" width="210"><br><sub>Accent color picker</sub></td>
    <td align="center"><img src="docs/publish-artifacts/google-play/screenshots/phone/06-saved-configs.png" alt="Saved timer configurations for Jump Roping, Heavy Bag, and Grappling" width="210"><br><sub>Saved configurations</sub></td>
    <td align="center"><img src="docs/publish-artifacts/google-play/screenshots/phone/07-advanced-settings.png" alt="Advanced settings with interval warnings and whole-number entry" width="210"><br><sub>Advanced settings</sub></td>
  </tr>
</table>

## Features

- **Round timer** — defaults to `3:00` with a `3:00` / `5:00` preset pair and
  `±15s` fine adjustment (`0:15`–`99:59:59`).
- **Advanced settings** — off by default, keeping time changes on the `±`
  stepper buttons. Turning it on unlocks granular minutes/seconds time pickers
  for every duration, direct whole-number entry for the round timer (total
  seconds) and rounds count, and the warning-backoff mode selector.
- **Warning backoff** — default `10s`; adjusted in `5s` steps with `0s`
  meaning no warning clapper. In the default end-of-round mode it always leaves
  at least five seconds before the closing bell. Advanced mode can switch to
  an interval mode that sounds the double clapper (and matching vibration)
  every `N` seconds from the start of each round.
- **Start countdown** — default `10s`; adjustable in `5s` steps (`0:00`–
  `99:59:59`, including no countdown at all).
- **Rounds** — default `5`; adjustable with no maximum.
- **Rest between rounds** — default `1:00`; adjustable in `15s` steps
  (`0:00`–`99:59:59`, including back-to-back rounds when set to `0:00`), plus a
  live **SKIP REST** action during a rest.
- **Sound and vibration** — sound cues are on by default and can be turned off;
  optional vibration feedback is off by default and can be turned on. Both
  choices are persisted and included in saved configurations.
- **Saved timer configurations** — save the current round length, rounds, rest,
  backoff value and mode, start countdown, accent color, sound, and vibration
  settings under a name. Saved configurations are listed below the settings card and can be
  loaded with a tap or deleted individually. Saving over an existing name and
  deleting a configuration both ask for confirmation. The most recently used
  configuration is restored automatically on launch.
- **Sound cues** — synthesized bell and recorded hard-wood clapper that play alongside
  whatever music or podcast is already running. With Advanced settings on, any
  time value can be tapped to open a scrolling minutes/seconds picker.
- **Pause / Resume** — available in the countdown, round, and rest phases, from
  the app or from the notification.
- **One more round** — after a workout finishes, a **ONE MORE ROUND** button
  starts the configured rest timer and then runs one extra round before
  completing again (or starts the extra round immediately when rest is skipped
  or set to `0:00`).
- **Full-screen timer** — while a workout is active, the expand button in the
  hero card switches to an immersive full-screen timer (portrait or landscape)
  filled with the chosen accent color, with system bars hidden, the screen
  kept awake, and large Pause/Resume, End, and Restore size controls always
  available.
- **Accent color picker** — the red accent is the default; the palette button
  in the header opens eight presets plus a custom HSV picker (saturation /
  brightness panel and hue slider). The chosen color is saved and automatically
  tuned for readable contrast in light and dark themes.
- **Background operation** — a `mediaPlayback` foreground service, a partial
  wake lock while the clock is running, and an ongoing notification with
  Pause/Resume and End actions. A silent completion notification is posted when
  the workout finishes.
- **Light / Dark / System theme** — defaults to System and is switchable from
  the theme button in the header.
- **Persistent settings** — round preferences, warning mode, advanced-settings
  toggle, theme, accent color, sound, vibration, and saved timer configurations
  are stored with Preferences DataStore. The app version is shown at the bottom of the screen.
- **Boxing-glove branding** — the adaptive launcher icon and in-app header mark
  pair a boxing glove with a stopwatch; the notification small icon uses the
  same mark.
- **No setup friction** — sane defaults, one tap to start, and a confirmation
  before ending an active workout.

## Sound cues

| Moment | Cue |
| --- | --- |
| Countdown reaches zero / round 1 starts | Single bell |
| Break ends / next round starts | Single bell |
| Warning backoff reached, or interval warning tick | Wooden clapper, two strikes |
| A round ends and another round follows | Triple bell |
| The final round ends | Five bells |
| End workout / dismiss finished workout | Pending cue tails are canceled |

## Behavior decisions

These are the places where the specification left room for interpretation:

- **Five bells replace the triple bell on the final round.** The final round
  ends with a five-bell sequence rather than a triple bell followed by five
  more.
- **The clapper still fires on the final round** when the warning backoff is
  reached, before the five-bell finish.
- **Warning backoff is clamped.** A round always keeps at least five seconds
  between the clapper and the closing bell; shrinking the round length
  re-clamps the warning value.
- **Interval warnings repeat from round start.** In the advanced `Every N
  seconds` mode, the double clapper fires at `N`, `2N`, `3N`… seconds elapsed
  inside each round and resets on the next round. A warning that would land
  exactly on the closing bell is skipped in favour of the bell cue.
- **Zero rest is supported.** With `0:00` rest, the triple bell and the next
  round's opening bell are layered rather than cutting each other off.
- **Delayed ticks never cause drift.** Remaining time is calculated from
  monotonic phase deadlines, and overshoot is carried into the next phase. If
  the process was frozen through an entire warning window and the next tick
  lands at or past the closing bell, the clapper is skipped rather than fired
  on top of the bell.
- **Settings are locked during an active or completed workout.** They return
  after ending the workout or choosing *Adjust settings* on the completion
  screen. The theme and accent-color pickers stay in the header, so appearance
  can still be changed while a workout is active.
- **Saved configurations are snapshots, not live links.** Loading a saved
  configuration copies its workout values, accent color, sound, and vibration
  settings into the current settings while keeping the current light/dark theme
  choice. Saving under an existing name (case-insensitive) updates that saved
  entry. The current settings always persist automatically, so the most
  recently used configuration (saved, loaded, or hand-edited) is restored on
  the next launch.
- **Sound and vibration are independent.** Turning sounds off mutes the bell
  and clapper cues without stopping the workout; turning vibration on adds a
  matching vibration sequence for those same cues on both platforms, with one
  pulse per bell or clapper strike at the same cadence as the sound (the
  warning-backoff clapper therefore vibrates twice).
- **Full screen is a view mode, not a new timer.** Entering or restoring size
  never affects the clock, audio cues, notification, or wake lock. Pausing keeps
  full screen active (showing Resume). Back, Restore size, ending the workout,
  or the workout finishing returns to the normal screen. System bars are hidden
  and the screen is kept awake only while full screen is active.
- **Accent color changes the in-app accent, not the launcher icon.** Red
  (`#D7263D` picker default) keeps the original hand-tuned light/dark red
  palette. Other picks derive a darker light-theme variant and a brighter
  dark-theme variant so they stay readable on each background; countdown gold,
  rest teal, finished green, and paused gray remain phase-specific colors in
  the regular view. In full-screen mode the chosen accent fills the entire
  background, and the timer, badge, ring, and controls automatically switch to
  the contrasting `onPrimary` color (with the Pause/Resume button inverted).
  The launcher and notification icons keep their red brand color.
- **Audio mixes, it does not take focus.** Cues use `USAGE_MEDIA` without
  requesting audio focus, so music keeps playing. Cue volume follows the
  device's media volume. No sound plays during countdown ticks.
- **Background lifetime is tied to the app process.** The foreground service
  uses `START_NOT_STICKY`; a force-stop or process death ends the active
  session rather than silently resuming a stale one.
- **Notification permission.** On Android 13+ the app requests notification
  permission once per process when the first workout starts. If it is denied,
  the timer and audio cues still work, but Android hides the notification.
- **Minimum Android version is 8.0 (API 26).** Compile and target SDK are 36.

## Project structure

```
app/src/main/java/com/pugilistic/timer/
├── PugilisticApp.kt            Application + manual dependency container
├── MainActivity.kt             Edge-to-edge Compose host + splash screen
├── data/
│   ├── AccentColors.kt         Accent presets, HSV + WCAG contrast helpers
│   ├── AppSettings.kt          Preferences model, defaults, normalization
│   ├── SavedTimerConfig.kt     Named reusable timer configuration model
│   ├── SavedConfigCodec.kt     JSON codec for saved configurations
│   └── SettingsRepository.kt   Preferences DataStore persistence
├── timer/
│   ├── WorkoutTimer.kt         Pure, clock-agnostic workout state machine
│   ├── TimeFormat.kt           M:SS / H:MM:SS formatting helpers
│   ├── TimerController.kt      Process-wide controller + 50 ms ticker
│   ├── SoundPlayer.kt          SoundPool player for bell/clapper sequences
│   ├── Haptics.kt              Android vibration feedback for sound cues
│   └── TimerService.kt         Foreground service, notification, wake lock
└── ui/
    ├── MainViewModel.kt        Optimistic settings state + timer actions
    ├── TimerCallbacks.kt       UI-to-ViewModel callback interface
    ├── TimerScreen.kt          Root screen, top bar, theme/accent menus, dialogs
    ├── TimerHero.kt            Ring, phase badge, round pips, action buttons
    ├── FullscreenTimer.kt      Immersive timer view + Pause/End/Restore controls
    ├── AccentColorDialog.kt    Preset swatches + custom HSV color picker
    ├── SettingsPanel.kt        Grouped workout settings card
    ├── SavedConfigsCard.kt     Saved timer list + save dialog
    └── PugilisticTheme.kt      Material 3 color schemes + typography
app/src/main/res/
├── raw/                        bell.ogg and clapper.ogg sound cues
├── font/                       Barlow Condensed (SIL OFL)
└── drawable*/, mipmap-anydpi/  Glove + stopwatch launcher/header/notification icons
docs/
├── PUBLISHING.md               Google Play, F-Droid, and Apple App Store guide
└── requirements/               Original product specification
scripts/generate_sounds.py      Reproducible bell synthesis + compressed encoding
ios/
├── PugilisticTimer.xcodeproj/  Xcode project (checked in; open on macOS)
├── project.yml                 XcodeGen spec for regenerating the project
├── Package.swift               SwiftPM tests for the shared Core logic
├── PugilisticTimer/
│   ├── App/                    App entry point + shared UI copy helpers
│   ├── Core/                   Timer engine, settings, saved configs, accent math, formatting
│   ├── Services/               AVAudioSession cues/keep-alive + notifications
│   ├── Store/                  TimerStore observable + ticker + lifecycle
│   ├── Theme/                  Light/dark palettes, fonts, accent derivation
│   ├── Views/                  Root, hero, full-screen, settings, color picker
│   └── Resources/              Info.plist, fonts, sounds, Assets.xcassets
└── Tests/PugilisticTimerCoreTests/  49 Swift core-logic tests
LICENSE                         MIT (project code)
licenses/BarlowCondensed-OFL.txt
licenses/PhosphorIcons-LICENSE.txt
```

## Building and running

Requirements:

- JDK 17 or newer (verified with OpenJDK 21)
- Android SDK Platform 36 and Build-Tools 36.0.0
- An Android Studio recent enough for AGP 8.7 / Kotlin 2.0, or just the CLI

Point Gradle at your SDK (Android Studio does this automatically, or create
`local.properties` with `sdk.dir=/path/to/android-sdk`), then:

```bash
./gradlew assembleDebug               # debug APK
./gradlew testDebugUnitTest           # JVM + Robolectric tests
./gradlew lintDebug                    # Android lint
./gradlew assembleRelease              # minified, signed release APK
```

Test + build Debug & Release artifacts:
```bash
./gradlew testDebugUnitTest assembleDebug assembleRelease --console=plain && ls -lh app/build/outputs/apk/debug/app-debug.apk app/build/outputs/apk/release/app-release.apk && cp app/build/outputs/apk/debug/app-debug.apk artifacts/pugilistic-timer-debug.apk && cp app/build/outputs/apk/release/app-release.apk artifacts/pugilistic-timer-release.apk && ls -lh artifacts/pugilistic-timer-*.apk
```

Install either build on a connected device or emulator:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/release/app-release.apk
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk` and the
release APK to `app/build/outputs/apk/release/app-release.apk`.

### Rebuilding the Android release APK (full instructions)

Follow these steps from the repository root whenever you change the Android
app and need a fresh release APK.

#### 1. Check the prerequisites

- Install **JDK 17 or newer**. Verify with `java -version`.
- Install **Android SDK Platform 36** and **Build-Tools 36.0.0**. You can
  install them through Android Studio's SDK Manager or `sdkmanager`.
- Point Gradle at the SDK. Android Studio creates `local.properties`
  automatically; otherwise create it in the repository root with:

  ```properties
  sdk.dir=/absolute/path/to/Android/Sdk
  ```

  On Windows use forward slashes (for example
  `sdk.dir=C:/Users/you/AppData/Local/Android/Sdk`).

#### 2. Choose the signing key

Android refuses to install unsigned APKs. There are two options:

- **Quick/local release build (default):** If no `keystore.properties` exists,
  `assembleRelease` automatically signs the APK with the local debug key. This
  is installable for personal testing, but do **not** upload it to Google Play.
- **Permanent release key:** For a Play Store or long-lived release key, create
  a keystore once and keep it backed up outside version control:

  ```bash
  mkdir -p keystore
  keytool -genkeypair -v \
    -keystore keystore/pugilistic-release.jks \
    -storetype PKCS12 \
    -alias pugilistic \
    -keyalg RSA \
    -keysize 4096 \
    -validity 10000
  ```

  Then create a git-ignored `keystore.properties` in the repository root:

  ```properties
  storeFile=keystore/pugilistic-release.jks
  storePassword=your-store-password
  keyAlias=pugilistic
  keyPassword=your-key-password
  ```

  When `keystore.properties` is present, Gradle automatically signs the release
  APK (and AAB) with that key instead of the debug key. Never commit the
  keystore, `keystore.properties`, or the passwords.

#### 3. Build the release APK

Run the tests and lint first, then a clean release build:

```bash
./gradlew clean testDebugUnitTest lintDebug
./gradlew assembleRelease
```

On Windows use `gradlew.bat` instead of `./gradlew`. The release build runs
R8 minification and resource shrinking and writes the signed APK to:

```text
app/build/outputs/apk/release/app-release.apk
```

If you only want to rebuild the APK without cleaning, run:

```bash
./gradlew assembleRelease
```

#### 4. Verify and install the APK

Verify the signature with the `apksigner` tool from Android Build-Tools:

```bash
$ANDROID_HOME/build-tools/36.0.0/apksigner verify --verbose \
  app/build/outputs/apk/release/app-release.apk
```

On Windows, use `%ANDROID_HOME%\build-tools\36.0.0\apksigner.bat`.

Install it on a connected device or emulator:

```bash
adb install -r app/build/outputs/apk/release/app-release.apk
```

Before publishing an update, increment `versionCode` and update `versionName`
in `app/build.gradle.kts`. If you need the Google Play upload artifact (AAB)
instead of an APK, run:

```bash
./gradlew clean bundleRelease
```

That writes the signed bundle to
`app/build/outputs/bundle/release/app-release.aab`.

For step-by-step Google Play (AAB, signing, store listing, data safety),
F-Droid (metadata, submission, signing), and Apple App Store (Xcode signing,
archiving, TestFlight, review notes) instructions, see
[`docs/PUBLISHING.md`](docs/PUBLISHING.md).

## iPhone app (iOS)

The `ios/` directory contains the native SwiftUI port for iPhone (iOS 16+). It
mirrors the Android app:

- Round timer, warning backoff, start countdown, rounds, rest, and all cue rules
  (single bell at round start, two clapper strikes at warning, triple bell for a
  non-final round, five bells at the finish)
- Pause/Resume, End confirmation, completed screen with Go Again / Adjust
  Settings, and local silent completion notification
- Full-screen timer with the chosen accent color as the background, large ring,
  and Pause/Resume, End, and Restore size controls; hides the status bar and home
  indicator and keeps the display awake
- Accent color picker (red default, eight presets, custom HSV panel + hue
  slider, Reset to red), light/dark/system theme, and persisted settings

### iOS background audio

iOS has no Android-style foreground timer service. To keep the timer and its
bells/clappers running while the phone is locked and other music continues, the
app declares the `audio` background mode, uses `AVAudioSession` category
`.playback` with `.mixWithOthers`, and keeps the session alive between cues
with a looping silent WAV. The same audio session mixes the cues over Spotify,
Apple Music, podcasts, etc. No microphone, network, or background location
access is requested.

Differences from Android:

- There is no ongoing lock-screen notification with Pause/End actions; controls
  are on screen (and full screen). A silent local completion notification is
  posted when a workout finishes while backgrounded. Notification permission is
  requested once on first Start and is optional.
- Pausing stops the silent keep-alive loop, so iOS may suspend the app while
  paused; reopening it preserves the paused remaining time.
- Force-quitting the app stops the timer (like Android force-stop).
- App Review may ask about the Audio background mode; see the review-notes
  guidance in [`docs/PUBLISHING.md`](docs/PUBLISHING.md).

### Build and run on a Mac

Requirements: macOS with Xcode 15 or newer, an iPhone or simulator, and a Team
for device signing.

```bash
open ios/PugilisticTimer.xcodeproj
```

1. Select the **PugilisticTimer** target → **Signing & Capabilities** and choose
   your Team (automatic signing). The bundle ID is `com.pugilistic.timer`; the
   Audio background mode is already in `Info.plist` (`UIBackgroundModes`).
2. Pick a physical iPhone or simulator and press **Run** (⌘R).
3. For App Store distribution use **Product → Archive** and follow
   [`docs/PUBLISHING.md`](docs/PUBLISHING.md).

The checked-in Xcode project is generated from `ios/project.yml` with
[XcodeGen](https://github.com/yonaskolb/XcodeGen). If you edit `project.yml`,
install XcodeGen (`brew install xcodegen`) and run `xcodegen generate` from
`ios/`; opening and building the checked-in project does not require XcodeGen.

Pure timer, formatting, accent-color, settings, and defaults logic is tested
without Xcode:

```bash
cd ios
swift test        # 49 tests on macOS or Linux with Swift 5.9+
```

The iOS icon assets live at
`ios/PugilisticTimer/Resources/Assets.xcassets/AppIcon.appiconset/AppIcon-1024.png`
(launcher) and `.../BoxingGlove.imageset/boxing_glove.pdf` (in-app header mark).
Store-ready icons, feature graphics, screenshots, listing copy, and metadata are
under `docs/publish-artifacts/`.

## Testing

74 JVM tests cover the app without needing an emulator:

- `WorkoutTimerTest` (19) — countdown/round/break sequencing, exact cue counts,
  clapper-once semantics, zero countdown/rest, overshoot across boundaries,
  pause/resume, reset/silence, settings sanitization, and final-round behavior.
- `TimeFormatTest` (4) — rounding, padding, hour rollover, negative guards.
- `AppSettingsTest` (7) — spec defaults, normalization, theme storage keys,
  accent-color normalization.
- `AccentColorsTest` (8) — default red and presets, HSV conversion round-trips,
  WCAG contrast math, best text-on-color choice, and readable light/dark
  accent derivation for every preset plus custom colors.
- `SettingsRepositoryTest` (5) — DataStore defaults, full field round-trip
  (including accent color, sound, and vibration), clamping, and saved-config
  round-trips/normalization.
- `TimerScreenTest` (19) — Compose UI rendered under Robolectric: idle defaults,
  every settings control, sound/vibration toggles, disabled boundaries, theme
  menu, accent picker presets/reset/cancel/custom hue, saved-config save/load/
  delete flows, full-screen controls and restore size, each timer phase,
  end-workout confirmation, and completion actions.
- `MainActivityTest` (9) — real `MainActivity` + `MainViewModel` + `TimerService`:
  start intent, foreground notification and actions, wake lock acquisition and
  release, notification Pause/Resume/End, full-screen with live pause/resume/
  restore/auto-exit, finishing a workout on a simulated clock, completion
  notification, settings/sound/vibration flow-through, and saved-config
  persistence through the ViewModel and repository.
- `TimerControllerTest` (3) — default cue playback, independent sound-off/
  vibration-on gating, and vibration strike counts matching every cue sequence.

Robolectric downloads its Android framework runtime jar on first use, so the
first test run needs network access (or a warm Gradle/Robolectric cache).

On iPhone, 49 Swift tests cover the pure logic shared with the Xcode target
(`ios/PugilisticTimer/Core`):

- `TimerEngineTests` (19) — full cue sequence, pause/resume, zero countdown/rest,
  overshoot, reset/silence, sanitization, and final-round behavior
- `TimeFormatTests` (4) — rounding, padding, hour rollover, negative guards
- `AccentColorsTests` (9) — presets, HSV round-trips, WCAG contrast, readable
  light/dark accents, blending
- `AppSettingsTests` (7) — spec defaults, normalization, accent opacity, themes
- `SettingsStoreTests` (6) — UserDefaults defaults, round-trip, clamping,
  invalid-theme fallback, and saved-config persistence/recovery
- `SavedTimerConfigTests` (4) — capturing all saved fields, applying configs,
  normalization, and Codable round-trips

Run them with `cd ios && swift test`.

## Assets and licenses

The bell cue is an original synthesized recording, and the clapper cue is the
selected cleaned hard-wood clapper recording from `Wood2.m4a`. Android ships
the cues as OGG Vorbis (`bell.ogg`, `clapper.ogg`); iOS ships them as AAC/M4A
(`bell.m4a`, `clapper.m4a`, plus `silence.m4a` for the background audio
keeper). Regenerate the synthesized bell (and iOS silence keeper) with:

```bash
python3 scripts/generate_sounds.py
```

The script requires `ffmpeg` and leaves the selected clapper assets in place.

The UI uses Barlow Condensed, bundled under the SIL Open Font License; see
`licenses/BarlowCondensed-OFL.txt`.

The launcher icon, in-app header mark, and notification small icon use original
glove-and-stopwatch artwork. `licenses/PhosphorIcons-LICENSE.txt` is retained
for historical attribution.

Pugilistic Timer's own source is MIT licensed; see [`LICENSE`](LICENSE).
Publishing instructions for Google Play and F-Droid are in
[`docs/PUBLISHING.md`](docs/PUBLISHING.md).
