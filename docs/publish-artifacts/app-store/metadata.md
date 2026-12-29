# Apple App Store metadata

Replace `<your-support-email>` and the privacy-policy URL with your real
details. The build embeds `AppIcon` directly from the asset catalog; the copy
here is for the App Store Connect record.

## App information

- **App name:** `Pugilistic Timer` (17 / 30 characters)
- **Bundle ID:** `com.pugilistic.timer`
- **Primary category:** Health & Fitness (secondary: Sports, optional)
- **Tags:** boxing, round timer, interval timer, HIIT, Tabata, circuit training,
  workout timer, gym, combat sports, fitness, offline
- **Price:** Free
- **Age rating:** 4+ (sports/utility timer, no objectionable content)
- **Copyright:** `2026 Scheetz`
- **SKU (suggestion):** `pugilistic-timer-ios`
- **Support URL:** `https://github.com/mscheetz/pugilistic-timer/issues`
- **Marketing URL (optional):** `https://github.com/mscheetz/pugilistic-timer`
- **Privacy Policy URL:** host `../privacy-policy.html` (for example via GitHub
  Pages from `/docs`:
  `https://mscheetz.github.io/pugilistic-timer/publish-artifacts/privacy-policy.html`)

## Subtitle (29 / 30 characters)

```text
Boxing round timer & bells
```

## Promotional text (optional, up to 170 characters)

```text
A focused boxing and interval round timer with interval warnings, saved setups, background audio, full-screen mode, and custom accent colors. No ads or tracking.
```

(161 characters.)

## Description (1757 / 4,000 characters)

```text
Pugilistic Timer is a focused round timer for boxing and combat-sport training, and works just as well for HIIT, Tabata, circuit, and other interval training. Set your round length, warning clapper, start countdown, number of rounds, and rest between rounds. A single bell starts each round, two wooden clapper strikes warn you before the bell, three bells end a round, and five bells finish your last round.

Advanced settings unlock granular time pickers, direct whole-number entry for the round timer and rounds count, and an interval warning mode that sounds the double clapper every N seconds during each round. Save named configurations for jump rope, heavy bag, or grappling sessions and load them with a tap.

Pause or resume from the app, keep your music playing while the timer runs in the background, switch to a distraction-free full screen with large Pause, End, and Restore size controls, and choose an accent color that suits you — it also fills the full-screen background. Light, dark, and system themes are included.

On iPhone, cues keep playing while the phone is locked and your music continues in the background.

Features:
• Configurable round length, warning backoff, start countdown, rounds, and rest
• Warning clapper before the bell or repeating interval warnings every N seconds
• Advanced granular time pickers and whole-number round/rounds entry
• Save, load, and delete named timer configurations
• Distinct bell and wooden clapper cues for every phase
• Background timing with lock-screen cues that mix with your music
• Full-screen timer with large Pause, End, and Restore size controls
• Accent color presets plus custom color picker
• Light, dark, and system themes
• No ads, no accounts, no tracking, and no network access
```

## Keywords (98 / 100 characters)

```text
boxing,timer,round,interval,hiit,tabata,circuit,training,workout,bell,clapper,gym,fitness,sparring
```

## App icon

- `app-icon-1024.png` — 1024 × 1024 opaque RGB PNG (same file embedded at
  `ios/PugilisticTimer/Resources/Assets.xcassets/AppIcon.appiconset/AppIcon-1024.png`).
- The asset catalog in the Xcode project already contains `AppIcon`; Xcode
  embeds it in the build.

## Screenshots (iPhone 6.9-inch, 1320 × 2868)

Upload 3–7 screenshots from `screenshots/`. They match the seven screens
recommended in `docs/PUBLISHING.md`:

1. `01-idle-light.png` — idle screen with defaults, light theme
2. `02-active-round-dark.png` — active round 2 of 5, dark theme
3. `03-fullscreen-red.png` — full-screen timer, default red accent
4. `04-fullscreen-custom-accent.png` — full-screen timer, custom blue accent
5. `05-accent-color-picker.png` — accent color picker
6. `06-saved-configs.png` — saved configurations for Jump Roping, Heavy Bag, and Grappling
7. `07-advanced-settings.png` — advanced settings with granular entry and interval warnings

These images are rendered from the app's shared Compose layout at the 6.9-inch
App Store size. The SwiftUI target cannot be built on Linux, so for
device-identical status-bar/navigation chrome you can replace them with Xcode
simulator captures at the same 1320 × 2868 size (iPhone 16 Pro Max). iPad
screenshots are not required (`TARGETED_DEVICE_FAMILY = 1`).

## App Privacy

- **Data Not Collected.** The app has no network code, no analytics SDKs, and
  stores settings only in `UserDefaults` on the device. Notifications are
  scheduled locally for the optional completion notice.
- **Tracking:** No.
- **Third-party SDKs:** None.

## Age rating, access, and export compliance

- **Sign-in required?** No; do not provide a demo account.
- **Age rating questionnaire:** Sports/utility timer with no objectionable
  content; expected 4+. Not made for kids.
- **Export compliance:** `Info.plist` sets `ITSAppUsesNonExemptEncryption =
  false`; only system audio APIs, no custom cryptography.
- **Routing app / Game Center / In-App Purchases:** None.

## App Review notes (copy into App Store Connect)

```text
No account or network access is required. Tapping Start Workout starts an interval timer and plays synthesized bell/clapper cues with AVAudioSession .playback + .mixWithOthers, so other music keeps playing. The app declares the Audio background mode so the countdown and cues keep working while the screen is locked; a silent looping player keeps the audio session alive between cues. On first start iOS asks for notification permission for the optional completion notice; denying it does not affect the timer. To test: tap Start Workout, allow notifications, start music, lock the phone, and wait for the cues. Full-screen mode hides system overlays and keeps the display awake.
```

## Release notes (1.1.0)

```text
What's new in 1.1.0:
• One more round: after finishing a workout, start the rest timer and run one extra round.
• New hard-wood warning clapper sound, with wider spacing between the double strikes.
• Smaller install size thanks to compressed audio assets.
```

## Release notes (1.0.0)

```text
Initial release: boxing round timer with bell and clapper cues, end-of-round and repeating interval warnings, Advanced settings with granular and whole-number entry, saved timer configurations, background lock-screen timing, full-screen mode, accent color picker, and light/dark themes.
```

## Submission checklist

- [ ] Replace `<your-support-email>` and host the privacy policy at a public URL.
- [ ] Set your Apple Developer team and confirm signing in Xcode.
- [ ] Increment `CURRENT_PROJECT_VERSION` for every upload; keep
      `MARKETING_VERSION` consistent with the git tag.
- [ ] Archive and upload the Release build to App Store Connect.
- [ ] Fill App Information, Pricing, App Privacy, Age Rating, and review notes.
- [ ] Upload the icon (already in the build), screenshots, and metadata above.
- [ ] Test through TestFlight on a physical iPhone, then submit for review.
