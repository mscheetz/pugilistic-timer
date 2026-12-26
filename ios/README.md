# Pugilistic Timer — iPhone (SwiftUI)

Native iPhone port of Pugilistic Timer. Targets iOS 16+ (iPhone only) and
mirrors the Android features and cue rules.

## Open and run

1. On a Mac with Xcode 15 or newer, open `PugilisticTimer.xcodeproj`.
2. Select the **PugilisticTimer** target → **Signing & Capabilities**, enable
   automatic signing, and choose your Team.
3. Pick a physical iPhone or a simulator and press **Run** (⌘R).

The bundle ID is `com.pugilistic.timer`. The `audio` background mode is
declared in `PugilisticTimer/Resources/Info.plist`; no entitlements file or
extra capability is required. Notification permission is requested once on the
first Start tap and is optional.

For App Store archive, TestFlight, review notes, and background-audio
compliance guidance, see [`../docs/PUBLISHING.md`](../docs/PUBLISHING.md).

## Tests without Xcode

The pure timer engine, formatting, accent-colour math, settings, saved
configurations, and defaults live in `PugilisticTimer/Core` and are shared with
the app target. Run their 58 tests with Swift 5.9+ (macOS or Linux):

```bash
cd ios
swift test
```

## Project generation

`PugilisticTimer.xcodeproj` is checked in and generated from `project.yml` with
[XcodeGen](https://github.com/yonaskolb/XcodeGen). Opening the checked-in
project does not require XcodeGen. After changing `project.yml` (for example
bumping `CURRENT_PROJECT_VERSION` or `MARKETING_VERSION`), regenerate:

```bash
brew install xcodegen
cd ios
xcodegen generate
```

## Layout

```
PugilisticTimer.xcodeproj/        Open this in Xcode
project.yml                       XcodeGen source of truth
Package.swift                     SwiftPM package for Core tests
PugilisticTimer/
├── App/PugilisticTimerApp.swift  @main entry point
├── App/TimerCopy.swift           Shared phase/helper/accessibility strings
├── Core/                         TimerEngine, TimeFormat, AccentColors,
│                                 AppSettings, SavedTimerConfig, SettingsStore
│                                 (Foundation only)
├── Services/AudioController.swift
│                                 AVAudioSession cues, haptics + keep-alive
├── Services/NotificationController.swift
│                                 Local notification permission/completion
├── Store/TimerStore.swift        ObservableObject + 50 ms ticker
├── Theme/AppTheme.swift          Palettes, fonts, accent derivation
├── Views/                        Root, top bar, hero, full screen, settings,
│                                 saved configs, accent colour picker, components
└── Resources/
    ├── Info.plist                Background audio, fonts, launch screen
    ├── Assets.xcassets/          AppIcon, BoxingGlove (header), colors
    ├── Fonts/                    Barlow Condensed (SIL OFL)
    └── Sounds/                   bell.wav, clapper.wav, silence.wav
Tests/PugilisticTimerCoreTests/   58 XCTest cases for Core
```

## Icon files

- Launcher icon (1024×1024 PNG):
  `PugilisticTimer/Resources/Assets.xcassets/AppIcon.appiconset/AppIcon-1024.png`
- In-app white glove-and-stopwatch mark (vector PDF, template-rendered):
  `PugilisticTimer/Resources/Assets.xcassets/BoxingGlove.imageset/boxing_glove.pdf`

## Background audio on iOS

There is no foreground timer service on iOS. While a workout is running, the
app activates `AVAudioSession` with category `.playback` + `.mixWithOthers` and
plays a looping silent WAV between bell/clapper cues. That keeps the timer and
cues working while the screen is locked and lets other music keep playing.
Pausing stops the keep-alive loop (iOS may suspend the paused app); force
quitting stops the timer. The full-screen view hides system overlays and
disables the idle timer.
