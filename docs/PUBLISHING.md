# Publishing Pugilistic Timer

Pugilistic Timer is a single-module Android app (`com.pugilistic.timer`) with no
ads, no analytics, no tracking, and no `INTERNET` permission. That makes it a
good fit for both **Google Play** and **F-Droid**. You can publish to either or
both; this guide covers preparing the build once and then the channel-specific
steps.

> Replace every `<placeholder>` below with your real details before submitting.

## 1. Prepare the release

### Choose the license and owner

- The project is MIT licensed; see [`LICENSE`](../LICENSE). Confirm the
  copyright holder and year are correct for your release.
- Both stores and F-Droid expect a real support/contact email and a public
  source or privacy-policy URL. Set these up before you start.

### Set the permanent identity

- `applicationId` and `namespace` are `com.pugilistic.timer` in
  `app/build.gradle.kts`. **Do not change `applicationId` after the first
  publish** — it is the app's permanent identity on the device and in both
  stores.
- For every release, increase `versionCode` by at least one and update
  `versionName` (for example `1.0.0` → `1.0.1` or `1.1.0`). Both live in
  `app/build.gradle.kts`.

### Run the checks locally

```bash
./gradlew testDebugUnitTest lintDebug assembleRelease
```

Install and exercise the signed release APK on a physical device before
uploading:

```bash
adb install -r app/build/outputs/apk/release/app-release.apk
```

Check at least: starting/pausing/resuming/finishing a workout with the screen
off, notification actions, full-screen mode, the accent colour picker, light
and dark themes, and both a fresh install and an upgrade over the previous
version.

### Create a permanent signing key

Do this **once** and back up the keystore and passwords somewhere safe. Losing
an upload key means you can no longer update your Play listing without going
through key reset; losing an F-Droid-independent release key means users must
uninstall and reinstall.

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

Create a `keystore.properties` file in the project root (already git-ignored,
along with `*.jks`):

```properties
storeFile=keystore/pugilistic-release.jks
storePassword=<your-store-password>
keyAlias=pugilistic
keyPassword=<your-key-password>
```

When this file exists, `./gradlew assembleRelease` and
`./gradlew bundleRelease` sign with this key automatically. Without it, release
builds fall back to the debug key so they remain locally installable — that
fallback is fine for testing but **not** what you upload to Google Play. F-Droid
builds and re-signs the app with the F-Droid key itself (see below).

Never commit `keystore.properties`, `keystore/`, `*.jks`, or `*.keystore`. They
are already listed in `.gitignore`.

### Store listing content

Google Play and F-Droid both need a description and contact information; Google
Play additionally requires graphics. Suggested copy:

- **App name:** Pugilistic Timer
- **Short description (≤ 80 chars):** `Boxing round timer with bells, clapper, background audio and full screen.`
- **Full description (starter):**

  > Pugilistic Timer is a focused round timer for boxing and combat-sport
  > training. Set your round length, warning clapper, start countdown, number
  > of rounds, and rest between rounds. A single bell starts each round, two
  > wooden clapper strikes warn you before the bell, three bells end a round,
  > and five bells finish your last round.
  >
  > Pause or resume from the app or the notification, keep your music playing
  > while the timer runs in the background, switch to a distraction-free full
  > screen with large Pause, End, and Restore size controls, and choose an
  > accent colour that suits you — it also fills the full-screen background.
  > Light, dark, and system themes are included.
  > No ads, no accounts, no tracking, and no internet permission.

- **Category:** Health & Fitness (Google Play) / Sports & Health (F-Droid)
- **Contact email:** `<your-support-email>`
- **Privacy policy URL:** host a short page stating that the app collects no
  personal data, has no network permission, stores workout preferences only on
  the device, and uses notifications only for the optional timer notification.
  A GitHub Pages or repository page is sufficient.

### Graphics needed for Google Play

- 512 × 512 px, 32-bit PNG app icon (no alpha required by Play; render the
  adaptive icon from `ic_launcher_foreground` + `@color/ic_launcher_background`).
- 1024 × 500 px feature graphic (no transparency).
- At least 2 phone screenshots (4–8 recommended), 16:9 or 9:16, 320–3840 px per
  side. Capture the idle screen, an active round, full-screen mode, and the
  accent colour picker in both light and dark themes.
- Optional: 7-inch and 10-inch tablet screenshots; a 30-second preview video.

## 2. Publishing on Google Play

### One-time setup

1. Create a Google Play Console account and complete identity verification
   (there is a one-time registration fee; check the current amount in the
   Console).
2. In Play Console, choose **Create app**. Use **Pugilistic Timer** as the app
   name, English as the default language, **App** (not game), and **Free**.
   Accept the developer program policies and US export declarations.
3. Enroll in **Play App Signing** when prompted. Google manages the app signing
   key; your keystore is the **upload key** used to sign the Android App Bundle
   (AAB) you upload. Keep that upload key backed up.

### Build the upload artifact

```bash
./gradlew clean bundleRelease
```

With `keystore.properties` configured, this produces a signed bundle:

```text
app/build/outputs/bundle/release/app-release.aab
```

Verify the signature before uploading:

```bash
jarsigner -verify -verbose -certs app/build/outputs/bundle/release/app-release.aab | tail
```

Also build and smoke-test `app-release.apk` from `assembleRelease` on a device,
since that is the closest local approximation of what Google Play generates
from the bundle.

### Complete the Play Console setup

Work through the **Dashboard** tasks:

- **Store listing:** app name, short and full description, 512 px icon, feature
  graphic, screenshots, category, contact email, privacy-policy URL.
- **App content / declarations:**
  - **Privacy policy:** required; use the no-data-collection statement above.
  - **Ads:** No.
  - **App access:** all features are available without login or special access.
  - **Content rating:** complete the questionnaire honestly. The app is a
    sports/utility timer with no violence, gambling, or user-generated content.
  - **Target audience:** not directed at children; select an appropriate age
    group (for example 13+) and complete the children's-families declaration.
  - **Data safety:** declare **no data collected** and **no data shared** (the
    app has no internet permission and stores settings locally). Confirm that
    no data types apply; notification permission is used locally, not to
    collect data.
  - **Health apps:** if the form appears, declare it as a fitness/training timer
    that does not access health data or Health Connect.
  - **Government apps / financial features / news:** No.
- **Permissions:** the manifest uses `WAKE_LOCK`, `FOREGROUND_SERVICE`,
  `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, and `POST_NOTIFICATIONS`. The foreground
  service is declared as `mediaPlayback` and is used to keep the timer and
  audio cues running while the screen is off. No photo, media, location, or
  internet permissions are requested.
- **App bundle explorer / warnings:** review any pre-launch warnings. The
  project targets SDK 35; keep `compileSdk`/`targetSdk` current with Play's
  yearly requirements.

### Test and roll out

1. **Testing → Internal testing:** create a track, upload the `.aab`, add your
   email as a tester, and install through the opt-in link. Test the release
   artifact on a real phone, including background audio, notification actions,
   and a screen-off workout.
2. Optionally run **Closed testing** or **Open testing** before production.
3. **Production → Create release:** upload the AAB, add release notes (what is
   new), review and roll out. A staged rollout (for example 10% → 50% → 100%)
   lets you catch device-specific issues early.
4. First reviews can take hours to days. Subsequent updates follow the same
   flow: increment `versionCode`, build a new AAB, upload, and roll out.

### Updating the app

- Never reuse a `versionCode`; Play rejects it.
- Always keep `versionName`, `versionCode`, and the git tag consistent.
- Keep the upload keystore and passwords backed up. If you lose the upload key,
  use Play Console's upload-key reset process.

## 3. Publishing on F-Droid

F-Droid builds from source on its own infrastructure, signs the resulting APK
with the F-Droid key, and publishes it in the official repository. You do not
upload an APK. F-Droid users cannot switch to a Play-signed build (or vice
versa) without uninstalling, because the signing keys differ.

### Check F-Droid's requirements

- **Free/open-source license:** MIT is declared in `LICENSE`; keep it in the
  repository.
- **No proprietary dependencies or tracking:** the app uses AndroidX/Compose
  (Apache-2.0), Material icons (Apache-2.0), Phosphor icons (MIT), Barlow
  Condensed (SIL OFL), and DataStore (Apache-2.0). Robolectric and JUnit are
  test-only. There are no Google Play Services, ads, analytics, or network
  calls. The manifest requests no `INTERNET` permission.
- **Builds from source:** the Gradle wrapper (`gradlew`,
  `gradle/wrapper/`) is checked in and `./gradlew assembleRelease` works from a
  clean clone. Do **not** commit `local.properties`, `keystore.properties`, or
  any keystore.
- **Stable source and tags:** publish the code in a public Git repository (for
  example GitHub or Codeberg) and tag releases, e.g. `v1.0.0`, matching
  `versionName`.

F-Droid's build server signs the built APK with its own key, so your own
release keystore is not needed for the official repository. A product flavor
for F-Droid is not required because the app has no proprietary components.

### Example F-Droid metadata

F-Droid metadata lives in the [`fdroiddata`](https://gitlab.com/fdroid/fdroiddata)
repository at `metadata/com.pugilistic.timer.yml`. It is not read from this
repository. A minimal starting point:

```yaml
Categories:
  - Sports & Health
License: MIT
AuthorName: Scheetz
AuthorEmail: <your-support-email>
AuthorWebSite: <https://github.com/you/pugilistic-timer>
SourceCode: <https://github.com/you/pugilistic-timer>
IssueTracker: <https://github.com/you/pugilistic-timer/issues>

Summary: Boxing round timer with background audio and full-screen mode
Description: |
  Pugilistic Timer is a focused round timer for boxing and combat-sport
  training. Configure round length, warning backoff, start countdown, rounds,
  and rest between rounds. Bells and a wooden clapper signal each phase while
  your music keeps playing.

  Pause or resume from the app or notification, switch to a large full-screen
  timer with Pause, End, and Restore size controls, pick an accent colour, and
  choose light, dark, or system theme. No ads, tracking, accounts, or internet
  permission.

RepoType: git
Repo: <https://github.com/you/pugilistic-timer.git>

Builds:
  - versionName: 1.0.0
    versionCode: 1
    commit: v1.0.0
    gradle:
      - assembleRelease
    output: app/build/outputs/apk/release/app-release.apk

AutoUpdateMode: Version
UpdateCheckMode: Tags
CurrentVersion: 1.0.0
CurrentVersionCode: 1
```

Adjust `AuthorName`, URLs, `commit`, and version fields to match your repository
and tag. `UpdateCheckMode: Tags` tells F-Droid to look for new version tags;
`AutoUpdateMode: Version` lets its update bot propose metadata bumps for new
tags. If you later add any anti-feature (for example an online feature), declare
it under `AntiFeatures`; the current app has none.

### Submit to F-Droid

1. Fork [`fdroiddata`](https://gitlab.com/fdroid/fdroiddata) on GitLab.
2. Add `metadata/com.pugilistic.timer.yml` using the template above.
3. Commit, push to your fork, and open a merge request against
   `fdroid/fdroiddata`. (If you are unsure about metadata, you can instead open
   an "App inclusion request" issue with the repository URL and let
   contributors help.)
4. F-Droid's CI runs metadata linting and a test build. Respond to review
   comments; common requests are metadata wording, build flags, or a missing
   tag.
5. Once merged, the next F-Droid index update builds and signs the APK. The app
   appears on the F-Droid website and in the official client, usually within a
   day or two of the merge.

Optional local validation with [`fdroidserver`](https://f-droid.org/docs/Installing_the_Server_and_Repo_Tools/):

```bash
fdroid lint com.pugilistic.timer
fdroid build --verbose com.pugilistic.timer
```

### Self-hosted F-Droid repository (alternative)

If you do not want to wait for inclusion in the official repository, you can
run your own F-Droid repo:

1. Sign `app-release.apk` with your permanent release key (configure
   `keystore.properties` as above).
2. Install `fdroidserver` and run `fdroid init` to create a repo signing key.
3. Put the APK and a fastlane/metadata description in `metadata/`, then run
   `fdroid update`.
4. Publish the generated `repo/` directory over HTTPS (GitHub Pages, Codeberg
   Pages, or any static host) and add its URL in the F-Droid client under
   **Settings → Repositories**.

Users of a self-hosted repo get builds signed by your key; official F-Droid
builds are signed by F-Droid's key. Again, switching between the two requires
an uninstall/reinstall.

## 4. Publishing to both

- Keep one source of truth: the same git tag should produce the Play AAB, the
  F-Droid build, and any direct APK. Bump `versionCode` and `versionName` once
  per release and tag it (for example `v1.1.0`).
- Use your permanent release key for Play/direct downloads; let F-Droid sign its
  own official build. Both stores may list the same version, but their APKs
  have different signatures. Mention this in release notes if users might
  switch channels: "If you installed the Play build, uninstall it before
  installing the F-Droid build (and vice versa)."
- Keep `keystore.properties`, keystores, and passwords out of the public
  repository. If you add CI, store secrets in the CI provider's encrypted
  secret store and inject them when building signed release artifacts.
- Update the privacy policy and store data-safety forms whenever you add
  permissions, network access, analytics, or third-party SDKs (and re-check the
  F-Droid anti-feature list).
