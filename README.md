# Channeler

<p align="center">
  <img src="fastlane/metadata/android/en-US/images/featureGraphic.png" alt="Channeler feature graphic" width="720">
</p>

<p align="center">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" alt="Boards" width="140">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" alt="Pinned boards" width="140">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" alt="Thread view" width="140">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" alt="Archives" width="140">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/5.png" alt="Watcher" width="140">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/6.png" alt="Settings" width="140">
</p>

Channeler is an open-source Android 4chan client built with Kotlin, Jetpack Compose and Material 3.

- **Package:** `com.dmonlab.channeler`
- **License:** GPL-3.0-or-later
- **Releases:** [GitHub Releases](https://github.com/dmonlab/Channeler/releases)

## Features

- **Reading:** Calm, tactile interface with the signature Multicolor palette (default) and optional Wallpaper colors on Android 12+, light/dark/system theme modes, UI/font scaling and animation controls; four-tab shell (**Boards**, **Archives**, **Filters**, **Settings**); Boards and Pinned views, custom board categories, visibility and NSFW controls; catalog/thread search, sorting, quote links, read state and filter placeholders.
- **Media:** Full-screen image, GIF, WebM and MP4 viewer with swipe navigation, pinch-to-zoom and Media3 playback; optional NSFW preview blur; single/batch downloads via MediaStore or a SAF folder with progress, cancellation and retry.
- **Filters:** Room-backed keyword and regex rules to hide, collapse or highlight threads, posts and media; filter-aware downloads and archive display.
- **Archive:** Room-backed offline thread snapshots, post records and linked media; WorkManager background sync with configurable intervals, Wi-Fi-only mode, limits and paused/404 states.
- **Posting:** Reply and new-thread composer with attachments; 4chan Pass (encrypted with Android Keystore) or in-app captcha; background captcha cooldown, posting statuses, pending activity sheet, retry and delayed confirmation polling.
- **Watcher & inbox:** Lightweight thread watching with per-thread modes, manual add, reply watching, background checks, notifications and grouped inbox.
- **Settings & tools:** Startup screen selector (**Boards**, **Pinned**, **Last page**), download folder and appearance controls, plus a local **Debug Board** (`/dbg/`) for posting tests without network or captcha.

## Build

Requirements: JDK 17, Android SDK 36 (`minSdk 28`), Gradle wrapper 8.14.3, AGP 8.11.0, Kotlin 1.9.22 and Compose compiler 1.5.10.

```bash
# Debug build
./gradlew :app:assembleDebug

# JVM unit tests
./gradlew :app:testDebugUnitTest

# Full verification
./gradlew :app:testDebugUnitTest :app:assembleDebug

# Signed release APK
./gradlew :app:assembleRelease
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`; install it with `adb install -r app/build/outputs/apk/debug/app-debug.apk`.

## Release process

Release signing reads `~/.android-keystores/keystore.properties` (or a project-root file for local convenience) with `storeFile`, `storePassword`, `keyAlias` and `keyPassword`. Without it, release builds remain unsigned. Never commit `keystore.properties`, `*.jks` or `*.keystore`.

Stable releases are built from clean `vMAJOR.MINOR.PATCH` tags by `.github/workflows/release.yml`. Before tagging, bump `versionName`/`versionCode` in `app/build.gradle.kts` and add `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt`. The workflow runs the JVM tests, builds and signs the release, verifies package/version, embedded VCS revision and certificate fingerprint, and publishes `Channeler-<versionName>.apk` with a `.sha256` file on the GitHub release.

The workflow reads these protected GitHub `release` environment secrets: `RELEASE_KEYSTORE_BASE64`, `RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEY_ALIAS` and `RELEASE_KEY_PASSWORD`. Never move a release tag or overwrite published assets.

Validate Fastlane text limits, changelogs and listing graphics with:

```bash
python3 scripts/check_fastlane_metadata.py
```

## Design system

The UI follows the design specification in [`docs/design/`](docs/design/README.md): a calm surface canvas, a signature four-point sparkle motif and action pill, locked static Multicolor palette, explicit **Wallpaper colors** setting (off by default), adaptive category/content layouts, 48dp touch targets and 200% text reflow. Signature pills use bright periwinkle Solid/Hero fills with monochrome leading sparkle/magic-pencil glyphs, fine ambient halftone dots and a clean label zone; Tonal and disabled pills stay plain and static. The Home app-bar brand mark uses the Channeler knot artwork recoloured from the active scheme's `primary → secondary` roles, so it follows the static Multicolor palette or OS wallpaper colours in dynamic mode while preserving the original ribbon shading.

**Card layout:** Settings → Display & motion offers Classic, Compact, Gallery and List layouts for Catalog, Archive and Watcher cards, with a live specimen preview and miniature option previews. Classic/Compact use the adaptive content grid, Gallery is a large artwork-first single column on phones (two on wide windows), and List is a single-column row with a thumbnail or board monogram beside the text. Legacy Grid/List preferences migrate to Classic/List automatically.

**Button hierarchy:** shimmer is reserved for the single primary create/save/commit action on a surface — Thread Reply, Catalog New thread, composer Post reply/Create thread and media viewer Save. The sparkle/magic-pencil signature glyph appears only on these shimmer actions; navigation shortcuts (such as Boards hero actions), management actions (Watcher Add thread/Check all), filters, settings, refresh/sync, retry and destructive actions use plain tonal, text or icon controls. Disabled/loading states stay plain and static. Enabled pills use an AGSL `RuntimeShader` renderer on Android 13+ with an animated Compose Canvas fallback on older APIs or shader failure. Debug builds expose a **Component gallery** launcher under Settings → Developer for checking components at normal/200% text in light/dark and static/dynamic modes, including a **Force fallback** renderer toggle.

## Project layout

```text
app/src/main/java/com/dmonlab/channeler/
├── di/          Manual dependency container and app-scoped coordinators
├── data/        Network APIs, Room databases, media, auth, filters, archive, watcher, settings
├── domain/      Pure filter engine and resolvers
└── ui/          Compose screens, navigation, components, theme and media viewer
```

## Networking and privacy

- Reads use `a.4cdn.org` and `i.4cdn.org` through a shared client-side rate limiter and conditional (`If-Modified-Since` / 304) cache with offline fallback.
- Posting sends explicit user-triggered POST requests to `sys.4chan.org`; captcha uses an in-app WebView challenge.
- Archive and watcher background syncs run through the shared rate-limited stack; lite watches never download media.
- Settings, filters, archives, watcher data and inbox items stay on-device. There are no accounts, ads, analytics or tracking libraries beyond user-configured 4chan Pass authentication.

## Testing

`./gradlew :app:testDebugUnitTest` covers parsing and mappers, rate limiting, repositories, media downloads, filter rules, archive sync, watcher scheduling/input, settings and migrations, posting/retry/captcha coordination, sorting, theme and pending-status behavior. Manual smoke checks: board/catalog/thread navigation, Debug Board and real posting/captcha flows, archive/watcher sync, and startup restore.

## F-Droid readiness

Channeler is maintained to be F-Droid-friendly: GPL-3.0-or-later, no proprietary dependencies or tracking libraries, reproducible tag-driven releases with developer-signed reference APKs, and complete Fastlane metadata/graphics under `fastlane/metadata/android/en-US/`. The future listing will carry the `NonFreeNet` anti-feature because 4chan is a third-party service. Submission is deferred until the project has a sufficient public development history; metadata and validation tooling are kept ready in the meantime.

## License

Channeler is free software licensed under the **GNU General Public License v3.0 or later (GPL-3.0-or-later)**. See [`LICENSE`](LICENSE) for the full text.
