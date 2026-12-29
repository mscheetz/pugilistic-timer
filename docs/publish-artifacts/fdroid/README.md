# F-Droid publishing artifacts

- `com.pugilistic.timer.yml` — metadata for the official
  [`fdroiddata`](https://gitlab.com/fdroid/fdroiddata) repository at
  `metadata/com.pugilistic.timer.yml`. Replace `<your-support-email>` before
  submitting. F-Droid builds and signs the APK from the source tag; no APK is
  uploaded for official inclusion.
- `fastlane/metadata/android/en-US/` — fastlane/Triple-T metadata and graphics
  for a self-hosted F-Droid repo or for storefront metadata:
  - `title.txt`
  - `short_description.txt` (62 characters)
  - `full_description.txt`
  - `changelogs/1.txt` (1.0.0) and `changelogs/3.txt` (1.1.0, Android versionCode 3)
  - `images/icon.png` — 512 × 512 app icon (opaque RGBA)
  - `images/featureGraphic.png` — 1024 × 500 feature graphic
  - `images/phoneScreenshots/` — seven 1648 × 2928 (9:16) screenshots from the
    real Compose UI, including saved configurations for Jump Roping, Heavy Bag,
    and Grappling plus the Advanced settings interval-backoff screen

The shared privacy policy is `../privacy-policy.html`.

## Official repository submission

1. Tag the release so `commit: v1.0.0` matches a real git tag and
   `versionName` / `versionCode` match `app/build.gradle.kts`.
2. Fork `fdroiddata`, copy `com.pugilistic.timer.yml` to
   `metadata/com.pugilistic.timer.yml`, and fill in your support email.
3. Commit, push, and open a merge request against `fdroid/fdroiddata`.
4. Optionally validate locally with `fdroid lint com.pugilistic.timer` and
   `fdroid build --verbose com.pugilistic.timer`.

## Self-hosted repository / fastlane metadata

Copy `fastlane/` to the repository root (or include it in your app repo) and
point `fdroid update` at the built APK. See `docs/PUBLISHING.md` section 4 for
the full self-hosted repository steps.
