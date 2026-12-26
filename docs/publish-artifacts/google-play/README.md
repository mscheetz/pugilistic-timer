# Google Play publishing artifacts

Files in this folder are ready to upload to Google Play Console.

- `app-icon-512.png` — 512 × 512, 32-bit RGBA PNG (fully opaque). Matches the
  new glove + stopwatch launcher icon on a `#A10000` brand-red background.
- `feature-graphic-1024x500.png` — 1024 × 500 opaque PNG feature graphic.
- `screenshots/phone/` — seven 1648 × 2928 (9:16) phone screenshots rendered from
  the real Compose UI:
  1. `01-idle-light.png` — idle screen with defaults, light theme
  2. `02-active-round-dark.png` — active round 2 of 5, dark theme
  3. `03-fullscreen-red.png` — full-screen timer, default red accent
  4. `04-fullscreen-custom-accent.png` — full-screen timer, custom blue accent
  5. `05-accent-color-picker.png` — accent colour picker dialog
  6. `06-saved-configs.png` — saved configurations for Jump Roping, Heavy Bag, and Grappling
  7. `07-advanced-settings.png` — advanced settings with interval warnings and whole-number entry
- `store-listing.md` — copy/paste listing text, graphics table, declarations,
  release notes, and upload checklist.

The shared privacy policy is `../privacy-policy.html`.

See `docs/PUBLISHING.md` for signing, building the AAB, and the Play Console
steps. Remember to replace `<your-support-email>` and host the privacy policy at
a public URL before submitting.
