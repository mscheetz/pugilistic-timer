# Google Play store listing

Replace `<your-support-email>` and the privacy-policy URL with your real
details before submitting. Everything else below matches the app as shipped.

## App details

- **App name:** `Pugilistic Timer`
- **Package name:** `com.pugilistic.timer`
- **Category:** Health & Fitness (app, free, not a game)
- **Tags:** boxing, round timer, interval timer, HIIT, Tabata, circuit training,
  workout timer, gym, combat sports, fitness, offline
- **Default language:** English (United States)
- **Contact email:** `<your-support-email>`
- **Privacy policy URL:** host `docs/publish-artifacts/privacy-policy.html`
  (for example via GitHub Pages from `/docs`, which gives
  `https://mscheetz.github.io/pugilistic-timer/publish-artifacts/privacy-policy.html`)
- **Support URL (optional):**
  `https://github.com/mscheetz/pugilistic-timer/issues`
- **Marketing URL (optional):**
  `https://github.com/mscheetz/pugilistic-timer`

## Short description (79 / 80 characters)

```text
Boxing round timer with bells, interval warnings, saved setups and full screen.
```

## Full description (1710 / 4,000 characters)

```text
Pugilistic Timer is a focused round timer for boxing and combat-sport training, and works just as well for HIIT, Tabata, circuit, and other interval training. Set your round length, warning clapper, start countdown, number of rounds, and rest between rounds. A single bell starts each round, two wooden clapper strikes warn you before the bell, three bells end a round, and five bells finish your last round.

Advanced settings unlock granular time pickers, direct whole-number entry for the round timer and rounds count, and an interval warning mode that sounds the double clapper every N seconds during each round. Save named configurations for jump rope, heavy bag, or grappling sessions and load them with a tap.

Pause or resume from the app or the notification, keep your music playing while the timer runs in the background, switch to a distraction-free full screen with large Pause, End, and Restore size controls, and choose an accent color that suits you — it also fills the full-screen background. Light, dark, and system themes are included.

Features:
• Configurable round length, warning backoff, start countdown, rounds, and rest
• Warning clapper before the bell or repeating interval warnings every N seconds
• Advanced granular time pickers and whole-number round/rounds entry
• Save, load, and delete named timer configurations
• Distinct bell and wooden clapper cues for every phase
• Background timing with pause and end controls in the notification
• Audio cues mix with your music instead of stopping it
• Full-screen timer with large controls
• Accent color presets plus custom color picker
• Light, dark, and system themes
• No ads, no accounts, no tracking, and no internet permission
```

## Graphics

| Asset | File | Dimensions | Notes |
| --- | --- | --- | --- |
| App icon | `app-icon-512.png` | 512 × 512 PNG, 32-bit RGBA (opaque) | Red `#A10000` background with white glove + stopwatch mark |
| Feature graphic | `feature-graphic-1024x500.png` | 1024 × 500 PNG, opaque RGB | Brand red background, mark, title, tagline |
| Phone screenshots | `screenshots/phone/01-…` through `07-…` | 1648 × 2928 PNG (9:16) | 7 screens: idle light, active round dark, full-screen red, full-screen custom accent, accent picker, saved configurations, advanced settings |

Recommended screenshot captions (optional in Play Console):

1. `01-idle-light.png` — Set round length, rounds, rest, countdown, and Advanced settings
2. `02-active-round-dark.png` — Clear countdown with round progress and pause control
3. `03-fullscreen-red.png` — Distraction-free full-screen timer
4. `04-fullscreen-custom-accent.png` — Pick any accent color, even full screen
5. `05-accent-color-picker.png` — Preset colors or a custom hue
6. `06-saved-configs.png` — Save named setups for Jump Roping, Heavy Bag, and Grappling
7. `07-advanced-settings.png` — Granular entry and repeating interval warnings

A 30-second preview video and 7-inch / 10-inch tablet screenshots are optional.
The phone screenshots above meet Play's 16:9 / 9:16 320–3840 px requirement.

## App content declarations

- **Ads:** No
- **App access:** All features available without login or special access
- **Content rating:** Sports/utility timer; no violence, gambling, or
  user-generated content. Complete the questionnaire honestly; expected rating
  is suitable for everyone / 13+ depending on the questionnaire.
- **Target audience:** Not directed at children (suggested 13+); complete the
  families declaration.
- **Data safety:** No data collected, no data shared. Confirm no data types
  apply. Settings stay on-device; notifications are local, not data collection.
- **Health apps:** If shown, declare a fitness/training timer that does not
  access health data or Health Connect.
- **Government apps / financial features / news:** No.
- **Permissions:** `WAKE_LOCK`, `FOREGROUND_SERVICE`,
  `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, `POST_NOTIFICATIONS`. Foreground service
  type is `mediaPlayback` to keep the timer and cues alive with the screen off.
  No internet, location, camera, mic, photo, or media permissions.
- **Privacy policy:** Required; use `../privacy-policy.html`.

## Release notes (1.1.0)

```text
What's new in 1.1.0:
• One more round: after finishing a workout, start the rest timer and run one extra round.
• New hard-wood warning clapper sound, with wider spacing between the double strikes.
• Smaller install size thanks to compressed audio assets.
```

## Release notes (1.0.0)

```text
Initial release: boxing round timer with bell and clapper cues, end-of-round and repeating interval warnings, Advanced settings with granular and whole-number entry, saved timer configurations, background timing, full-screen mode, accent color picker, and light/dark themes.
```

## Upload checklist

- [ ] Replace `<your-support-email>` in the listing and privacy policy; host the
      privacy policy at a public HTTPS URL.
- [ ] Build and sign `app-release.aab` with your upload keystore
      (`./gradlew clean bundleRelease`).
- [ ] Upload `app-icon-512.png`, `feature-graphic-1024x500.png`, and all seven
      screenshots in `screenshots/phone/`.
- [ ] Fill Store listing, App content, Data safety, and Content rating.
- [ ] Upload the AAB to Internal testing first, smoke-test on a device, then
      promote to Production.
