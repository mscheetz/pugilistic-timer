# Apple App Store publishing artifacts

- `app-icon-1024.png` — 1024 × 1024 opaque RGB PNG, matching the icon embedded
  in the iOS asset catalog. App Store Connect uses the icon from the uploaded
  build; this copy is for reference/backup.
- `screenshots/` — seven 1320 × 2868 (iPhone 6.9-inch) screenshots:
  1. `01-idle-light.png` — idle screen with defaults, light theme
  2. `02-active-round-dark.png` — active round 2 of 5, dark theme
  3. `03-fullscreen-red.png` — full-screen timer, default red accent
  4. `04-fullscreen-custom-accent.png` — full-screen timer, custom blue accent
  5. `05-accent-color-picker.png` — accent colour picker
  6. `06-saved-configs.png` — saved configurations for Jump Roping, Heavy Bag, and Grappling
  7. `07-advanced-settings.png` — advanced settings with interval warnings and whole-number entry
- `metadata.md` — App Store Connect listing copy, keywords, privacy answers,
  age rating, export compliance, review notes, and checklist.

The shared privacy policy is `../privacy-policy.html`.

**Screenshot note:** the images were rendered from the app's shared Compose UI
layout at 1320 × 2868 because the SwiftUI target requires macOS/Xcode to build.
They match the iPhone screen design and content; replace them with Xcode
simulator captures (`File → Save Screenshot`) at the same size if you want
device-identical status/navigation chrome before submitting.

See `docs/PUBLISHING.md` for Xcode signing, archiving, and submission steps.
