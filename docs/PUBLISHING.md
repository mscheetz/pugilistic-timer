# Publishing Pugilistic Timer

Pugilistic Timer ships as a native Android app (`com.pugilistic.timer`) and a
native iPhone app (SwiftUI, same bundle ID) with no ads, no analytics, and no
tracking. The Android app has no `INTERNET` permission, and the iPhone app makes
no network calls. That makes it a good fit for **Google Play**, **F-Droid**, and
the **Apple App Store**. You can publish to any combination of the three; this
guide covers preparing each build and the channel-specific steps.

- Android build outputs live under `app/build/outputs/`.
- iPhone sources, tests, and the Xcode project live under `ios/`.
- Ready-to-upload icons, feature graphic, screenshots, listing copy, metadata,
  and the privacy policy live under `docs/publish-artifacts/`.
- Shared product copy and graphics notes appear once below and are reused by
  each store section.

> Replace every `<placeholder>` below with your real details before submitting.

## 1. Prepare the release

### Choose the license and owner

- The project is MIT licensed; see [`LICENSE`](../LICENSE). Confirm the
  copyright holder and year are correct for your release.
- Both stores and F-Droid expect a real support/contact email and a public
  source or privacy-policy URL. Set these up before you start.

### Set the permanent identity

- Android `applicationId` and `namespace` are `com.pugilistic.timer` in
  `app/build.gradle.kts`. iPhone uses the same bundle identifier
  (`PRODUCT_BUNDLE_IDENTIFIER = com.pugilistic.timer` in `ios/project.yml` and
  the Xcode target). **Do not change the application ID / bundle ID after the
  first publish** — it is the app's permanent identity on the device and in
  every store.
- For every Android release, increase `versionCode` by at least one and update
  `versionName` (for example `1.0.0` → `1.0.1` or `1.1.0`). Both live in
  `app/build.gradle.kts`.
- For every iPhone upload, increase `CURRENT_PROJECT_VERSION` (the build
  number, starting at `1`) and update `MARKETING_VERSION` (the user-visible
  version) in `ios/project.yml`, then regenerate the project (or edit both under
  the target's General tab in Xcode).

### Run the checks locally

Android:

```bash
./gradlew testDebugUnitTest lintDebug assembleRelease
```

Install and exercise the signed release APK on a physical Android device before
uploading:

```bash
adb install -r app/build/outputs/apk/release/app-release.apk
```

iPhone (the pure timer, settings, and color logic shares a Swift package with
the Xcode app; 43 tests run on macOS or Linux with Swift 5.9+):

```bash
cd ios
swift test
# or, if XcodeGen is installed: regenerate PugilisticTimer.xcodeproj
xcodegen generate
open PugilisticTimer.xcodeproj
```

In Xcode, run the `PugilisticTimer` scheme on an iPhone simulator or a physical
iPhone before archiving (see the Apple App Store section for signing).

Check at least on both platforms: starting/pausing/resuming/finishing a workout
with the screen off, background audio while other music plays, full-screen mode,
the accent color picker (including red default and reset), light and dark
themes, and both a fresh install and an upgrade over the previous version. On
Android also exercise notification actions; on iPhone exercise TestFlight
installs and the silent completion notification while backgrounded.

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

Google Play, F-Droid, and the App Store all need a description and contact
information; Google Play and the App Store additionally require graphics.
Suggested copy:

- **App name:** Pugilistic Timer
- **Short description (≤ 80 chars):** `Boxing round timer with bells, interval warnings, saved setups and full screen.`
- **Full description (starter):**

  > Pugilistic Timer is a focused round timer for boxing and combat-sport
  > training, and works just as well for HIIT, Tabata, circuit, and other
  > interval training. Set your round length, warning clapper, start countdown,
  > number of rounds, and rest between rounds. A single bell starts each round, two
  > wooden clapper strikes warn you before the bell, three bells end a round,
  > and five bells finish your last round.
  >
  > Advanced settings unlock granular time pickers, direct whole-number entry
  > for the round timer and rounds count, and an interval warning mode that
  > sounds the double clapper every N seconds during each round. Save named
  > configurations and load them with a tap.
  >
  > Pause or resume from the app or the notification, keep your music playing
  > while the timer runs in the background, switch to a distraction-free full
  > screen with large Pause, End, and Restore size controls, and choose an
  > accent color that suits you — it also fills the full-screen background.
  > Light, dark, and system themes are included.
  > No ads, no accounts, no tracking, and no internet permission.

- **Category:** Health & Fitness (Google Play) / Sports & Health (F-Droid)
- **Tags:** boxing, round timer, interval timer, HIIT, Tabata, circuit training,
  workout timer, gym, combat sports, fitness, offline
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
  accent color picker in both light and dark themes.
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
  project targets SDK 36; keep `compileSdk`/`targetSdk` current with Play's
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

## 3. Publishing on the Apple App Store (iPhone)

The iPhone app is a native SwiftUI project in `ios/`. It targets iPhone on iOS
16+, mirrors the Android features and sound cues, and declares the `audio`
background mode in `Info.plist` so the timer keeps running while the phone is
locked and music plays.

### Requirements

- A Mac with **Xcode 15 or newer** (Xcode 16 is fine) and command-line tools
  (`xcode-select --install`).
- An **Apple Developer Program** membership for App Store distribution
  (TestFlight and App Store uploads; a free personal team is enough only for
  running on your own device for seven days).
- An **App Store Connect** app record.
- A physical iPhone for final testing; the simulator is useful for screenshots
  but does not represent background audio/lock-screen behavior.

The Xcode project is checked in at `ios/PugilisticTimer.xcodeproj` and is
generated from `ios/project.yml`. You do not need XcodeGen unless you edit
`project.yml`; if you do, install it (`brew install xcodegen`) and run
`xcodegen generate` from `ios/`.

### One-time Xcode and signing setup

1. Open `ios/PugilisticTimer.xcodeproj` in Xcode.
2. Select the **PugilisticTimer** target → **Signing & Capabilities**.
3. Tick **Automatically manage signing** and choose your **Team** (your Apple
   Developer account). Xcode creates/registers the App ID
   `com.pugilistic.timer` and provisioning profiles. If the bundle ID is
   already taken by someone else, choose your own permanent reverse-DNS ID
   before the first upload and update it in `project.yml` and App Store Connect.
4. The **Background Modes → Audio** capability is already declared in
   `PugilisticTimer/Resources/Info.plist` under `UIBackgroundModes`. No
   entitlements file is needed. If you toggle capabilities in Xcode later, keep
   `audio` in `UIBackgroundModes`.
5. **General** tab: confirm Display Name `Pugilistic Timer`, bundle identifier,
   `MARKETING_VERSION` (for example `1.0.0`), and `CURRENT_PROJECT_VERSION`
   (build number, `1`). For every upload, the build number must be new.
6. Connect a physical iPhone, trust the computer, select it as the run
   destination, and press **Run** to verify signing before archiving.

Apple manages distribution certificates and profiles through Xcode/App Store
Connect. Do not commit signing certificates, `.p12` files, or App Store Connect
API keys.

### Create the App Store Connect record

1. Sign in at <https://appstoreconnect.apple.com> → **Apps** → **+** → **New
   App**.
2. Platform **iOS**, name **Pugilistic Timer**, primary language, bundle ID
   `com.pugilistic.timer`, SKU (for example `pugilistic-timer-ios`), and user
   access. Create the record.
3. In the app's **App Information**, set the primary category to **Health &
   Fitness** (secondary category Sports is optional), content rights (the app
   contains no third-party content), and age rating.
4. Complete **Pricing and Availability** (free) and **App Privacy** (see
   below).

### Build, archive, and upload

1. In Xcode choose **Any iOS Device (arm64)** as the destination (not a
   simulator). Confirm the scheme is `PugilisticTimer` and the configuration is
   `Release`.
2. **Product → Archive**. When the Organizer opens, select the archive and
   choose **Distribute App → App Store Connect → Upload**. Keep automatic
   signing and let Xcode upload directly (or export the `.ipa` first).
3. Wait for App Store Connect to finish processing the build (usually minutes;
   email notification if there is an issue).
4. For a repeatable command-line archive (replace the team ID and signing
   setup with yours):

   ```bash
   cd ios
   xcodebuild -project PugilisticTimer.xcodeproj \
     -scheme PugilisticTimer -configuration Release \
     -destination 'generic/platform=iOS' \
     -archivePath build/PugilisticTimer.xcarchive archive
   ```

   Upload either from Xcode Organizer or with `xcodebuild
   -exportArchive` using an `ExportOptions.plist` (`method = app-store-connect`,
   your `teamID`, and `destination = upload`). For CI, create an App Store
   Connect API key in Users and Access → Integrations and pass
   `-allowProvisioningUpdates -authenticationKeyPath ...`; keep the key out of
   the repository.

Before archiving, run through this on a physical iPhone: Start Workout with
music playing, lock the phone and confirm bells/clappers still fire at the right
times, pause/resume in the app, full-screen Pause/End/Restore size, the silent
completion notification while backgrounded, every accent preset and a custom
color in light and dark themes, and both a fresh install and an update through
TestFlight.

### App Store Connect listing

- **App name:** `Pugilistic Timer` (up to 30 characters).
- **Subtitle (up to 30 characters):** e.g. `Boxing round timer & bells`.
- **Promotional text (up to 170 characters):** optional short pitch; can be
  updated without a new build.
- **Description (up to 4000 characters):** reuse the starter copy from Section
  1, adding: “On iPhone, cues keep playing while the phone is locked and your
  music continues in the background.”
- **Keywords (up to 100 characters):** e.g.
  `boxing,timer,round,interval,hiit,tabata,circuit,training,workout,bell,clapper,gym,fitness,sparring`.
- **Support URL / Marketing URL:** your site or the public repository; a
  support URL is required.
- **Privacy Policy URL:** required; use the no-data-collection policy described
  in Section 1.
- **Copyright:** e.g. `2026 Scheetz`.
- **Screenshots:** App Store Connect requires iPhone screenshots for the
  largest display sizes you support. Capture 6.9-inch (for example iPhone 16 Pro
  Max) and/or 6.7-inch screenshots in the simulator with **File → Save
  Screenshot** or **Cmd+S** in the simulator: idle screen, active round, paused,
  full-screen timer (red), full-screen with a custom accent, the accent picker,
  and saved configurations for Jump Roping, Heavy Bag, and Grappling in light
  and dark themes. 3–7 per size is plenty. iPad screenshots are
  not required because the target is iPhone only (`TARGETED_DEVICE_FAMILY = 1`).
- **App icon:** the asset catalog already contains `AppIcon` (1024 × 1024 PNG);
  Xcode embeds it in the build.
- **App preview video:** optional.
- **Routing app / Game Center / In-App Purchases:** none.

### App Privacy, age rating, and review details

- **App Privacy:** select **Data Not Collected**. The app has no network code,
  no analytics SDKs, and stores settings only in `UserDefaults` on the device.
  Notifications are scheduled locally (optional completion notice).
- **Age rating:** complete the questionnaire; a sports/utility timer with no
  objectionable content should receive the lowest rating (4+). The app is not
  made for kids.
- **Sign-in required?** No — choose “No” and do not provide a demo account.
- **Export compliance / encryption:** `Info.plist` sets
  `ITSAppUsesNonExemptEncryption = false`; the app uses only system-provided
  audio APIs and no custom cryptography.
- **App Review notes (recommended):** explain the audio/background behavior so
  the reviewer can test it quickly:

  > No account or network access is required. Tapping Start Workout starts an
  > interval timer and plays synthesized bell/clapper cues with AVAudioSession
  > `.playback` + `.mixWithOthers`, so other music keeps playing. The app
  > declares the Audio background mode so the countdown and cues keep working
  > while the screen is locked; a silent looping player keeps the audio session
  > alive between cues. On first start iOS asks for notification permission for
  > the optional completion notice; denying it does not affect the timer. To
  > test: tap Start Workout, allow notifications, start music, lock the phone,
  > and wait for the cues. Full-screen mode hides system overlays and keeps the
  > display awake.

### Important: background audio and App Review

iOS has no general-purpose foreground timer service. To keep the round timer and
its bell/clapper cues accurate while the phone is locked and other audio is
playing, the app uses the Audio background mode, activates an audio session
with `.mixWithOthers`, plays a looping silent WAV between cues, and plays short
cue samples on top. Playback is only started by the user tapping Start Workout.

App Review guideline 2.5.4 allows background audio only for audible content;
because the keep-alive loop is silent between cues, a reviewer may ask for
clarification or reject the background mode. Explain the testing steps above in
the review notes. If the review objects, options include:

- Make the background audio clearly audible (for example a quiet ambient tone
  or continuous audio bed; changes the product feel), or
- Treat local notifications as the background cue mechanism (iOS limits custom
  notification sounds to 30 seconds and cannot guarantee exact timing once the
  app is suspended, so this is a product change), or
- Restrict continuous background timing to when audio is playing.

Force-quitting the app stops the timer and no further cues fire (equivalent to
Android force-stop). Pausing stops the silent loop, so iOS may suspend the app
while paused; returning to the app and tapping Resume continues from the exact
remaining time.

### TestFlight and App Review

1. After the build processes, open **TestFlight** in App Store Connect. Complete
   **Test Information** (what to test, contact email, demo account not needed)
   and answer export compliance if prompted.
2. **Internal Testing** lets App Store Connect team members (up to 100) install
   through the TestFlight app immediately. **External Testing** supports up to
   10,000 testers via email or a public link and requires a short Beta App
   Review.
3. Install via TestFlight on a physical iPhone and run the device checklist
   above, especially lock-screen/background cues with music playing and
   notification behavior.
4. When ready, go to the app's **App Store** tab, select the build, add
   “What's New” release notes, and click **Add for Review** / **Submit**.
   Answer any reviewer questions in the Resolution Center; reviews commonly
   take a day or two.
5. Choose **Manually release**, **Automatically release**, or a **Phased
   Release** (7 days) after approval. Monitor crashes/feedback in App Store
   Connect and Xcode Organizer.

### Updating the iPhone app

- Increase `CURRENT_PROJECT_VERSION` (build) for every upload; increment
  `MARKETING_VERSION` for each public release. Update them in `ios/project.yml`
  (and run `xcodegen generate`) or in the Xcode target's General tab.
- Keep the same bundle ID, distribution certificate/team, and App Store Connect
  record.
- Archive, upload, test with TestFlight, then submit the new build with release
  notes.
- If you add permissions, networking, analytics, or third-party SDKs, update
  `Info.plist`, App Privacy answers, the privacy policy, and these notes.

## 4. Publishing on F-Droid

F-Droid builds from source on its own infrastructure, signs the resulting APK
with the F-Droid key, and publishes it in the official repository. You do not
upload an APK. F-Droid users cannot switch to a Play-signed build (or vice
versa) without uninstalling, because the signing keys differ.

### Check F-Droid's requirements

- **Free/open-source license:** MIT is declared in `LICENSE`; keep it in the
  repository.
- **No proprietary dependencies or tracking:** the app uses AndroidX/Compose
  (Apache-2.0), Material icons (Apache-2.0), original glove-and-stopwatch
  artwork, Barlow Condensed (SIL OFL), and DataStore (Apache-2.0). Robolectric
  and JUnit are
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

Summary: Boxing and interval training round timer with background audio
Description: |
  Pugilistic Timer is a focused round timer for boxing and combat-sport
  training, and works just as well for HIIT, Tabata, circuit, and other interval
  training. Configure round length, warning backoff, start countdown, rounds,
  and rest between rounds. Bells and a wooden clapper signal each phase while
  your music keeps playing.

  Pause or resume from the app or notification, switch to a large full-screen
  timer with Pause, End, and Restore size controls, pick an accent color, and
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

## 5. Publishing across Google Play, F-Droid, and the App Store

- Keep one source of truth: the same git tag should produce the Android AAB
  (Google Play), the F-Droid build, any direct APK, and the iPhone archive.
  Bump `versionCode`/`versionName` for Android and
  `CURRENT_PROJECT_VERSION`/`MARKETING_VERSION` for iPhone once per release and
  tag it (for example `v1.1.0`).
- Signing differs by channel:
  - **Google Play:** upload key (your permanent keystore) signs the AAB; Play
    App Signing manages the distribution key.
  - **F-Droid:** F-Droid signs official builds with its own key. Do not ship
    `keystore.properties` or keystores in the repository.
  - **Direct APK:** sign with your permanent Android release key. Users cannot
    switch between Play, F-Droid, or direct builds without uninstalling because
    the signatures differ; mention this in release notes if relevant.
  - **Apple App Store:** Xcode automatic signing / App Store Connect manages
    Apple distribution certificates and profiles; TestFlight testers install
    builds tied to your App Store Connect record. There is no equivalent of an
    F-Droid build for iOS — the SwiftUI source in `ios/` is the single iOS app.
- Keep `keystore.properties`, keystores, passwords, Apple certificates, `.p12`
  files, and App Store Connect API keys out of the public repository. If you add
  CI, store secrets in the CI provider's encrypted secret store and inject them
  when building signed artifacts.
- Feature parity lives in the shared spec, not shared UI code: the pure timer,
  formatting, accent-color, and settings logic exist in Kotlin (Android) and
  Swift (iPhone) with matching tests. When changing timer/cue behavior, update
  both `WorkoutTimer.kt` and `TimerEngine.swift` and run both test suites
  (`./gradlew testDebugUnitTest` and `cd ios && swift test`).
- Keep background-audio expectations platform-specific: Android uses a
  foreground service with notification controls, while iOS uses the Audio
  background mode (silent keep-alive loop + `.mixWithOthers`) and on-screen
  controls. Explain this in store listings and review notes.
- Update the privacy policy, Play Data safety form, and App Privacy answers
  whenever you add permissions, network access, analytics, or third-party SDKs
  (and re-check the F-Droid anti-feature list).
