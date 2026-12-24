# Channeler

<p align="center">
  <img src="fastlane/metadata/android/en-US/images/icon.png" alt="Channeler logo" width="112" height="112">
</p>

<p align="center">
  <img src="fastlane/metadata/android/en-US/images/featureGraphic.png" alt="Channeler banner" width="720">
</p>

Channeler is an open-source Android 4chan client built with Kotlin, Jetpack Compose and Material 3 Expressive. It is an unofficial client and is not affiliated with 4chan.

- **Package:** `com.dmonlab.channeler`
- **License:** GPL-3.0-or-later
- **Repository:** [dmonlab/Channeler](https://github.com/dmonlab/Channeler)
- **Releases:** [GitHub Releases](https://github.com/dmonlab/Channeler/releases)

## Features

- **Reading:** Calm, tactile interface following the Material 3 Expressive design system, with dynamic Material You colours on Android 12+ (default), standard Material 3 Expressive fallback, light/dark/system themes, UI/font scaling and animation controls; four-tab shell (**Boards**, **Archives**, **Filters**, **Settings**); Boards and Pinned views, customizable board tags and a Home tag filter row, pinning, visibility and NSFW controls; Classic, Compact, Gallery and List card layouts with matching loading placeholders; Cards, Compact, Flat and Minimal reply layouts; per-board card/reply layout overrides from the top-bar menu (Default follows the app-wide layout); catalog/thread search, sorting, quote links, read state and filter placeholders; live-thread bottom chrome pairs Reply with a thread-actions overflow that opens a single grouped Material 3 Expressive menu above it with labelled Watch/Archive/Refresh actions and inline sort field/direction choices, or an optional **Top of thread** controls setting that places Watch/Archive/sort above the first post with a dedicated refresh button, plus optional configurable auto-refresh with an end-of-replies countdown timer.
- **Media:** Full-screen image, GIF, WebM and MP4 viewer with swipe navigation, pinch-to-zoom with a magnet snap back to fit at low zoom and pager locking while zoomed, and Media3 playback; optional NSFW preview blur; single/batch downloads via MediaStore or a SAF folder with progress, cancellation and retry.
- **Filters:** Room-backed keyword and regex rules to hide, collapse or highlight threads, posts and media; filter-aware downloads and archive display.
- **Archive:** Room-backed offline thread snapshots, post records and linked media; WorkManager background sync with configurable intervals, Wi-Fi-only mode, limits and paused/404 states.
- **Posting:** Reply and new-thread composer with attachments; multi-select picks create an ordered image queue with per-image comments, optional stable `n/N` comment numbering, one-at-a-time posting through the shared captcha FIFO, retry/skip/cancel controls and process-safe pause/resume; 4chan Pass (encrypted with Android Keystore) or in-app captcha; background captcha cooldown, posting statuses, pending activity sheet with grouped image-batch progress, retry and delayed confirmation polling.
- **Watcher & inbox:** Lightweight thread watching with per-thread modes, manual add, reply watching, background checks, notifications and grouped inbox.
- **Settings & tools:** Focused settings pages for appearance, display & motion, boards & content, board tags, media & posting, downloads & archives, thread watcher, developer and about; startup screen selector (**Boards**, **Pinned**, **Last page**), card and reply layout baselines with miniature previews, Cropped/Full-aspect thumbnails, high-quality image previews, scroll-thread-with-media-viewer sync (on by default for live and archived threads), thread auto-refresh interval and end-of-replies countdown timer, Thread action controls placement (bottom overflow menu or top of thread), download folder and animation controls; a local **Debug Board** (`/dbg/`) under Settings → Developer for posting tests without network or captcha, seeded with bundled offline aspect-ratio test threads (within-bound, boundary and outside-bound ratios for thumbnails and the media viewer).

## Design system

The UI follows Material 3 Expressive (`MaterialExpressiveTheme` with `MotionScheme.expressive()`, stock Material 3 Expressive typography/shapes, and scheme-derived component colours): dynamic Material You colours on Android 12+ by default with the `expressiveLightColorScheme`/`darkColorScheme` fallback, an explicit **Wallpaper colors** setting to switch to the standard palette, a calm surface canvas, a signature four-point sparkle motif retained as a decorative emblem, adaptive browse layouts, 48dp touch targets and 200% text reflow. Controls use stock Material 3 Expressive components: buttons and filled/tonal buttons with shape-morphing `ButtonShapes`, `FilterChip` and `AssistChip`, `SingleChoiceSegmentedButtonRow`, `ShortNavigationBar`, `AlertDialog`, `Snackbar`, `TextField`/`SecureTextField`, `LinearProgressIndicator`, `LoadingIndicator`, and `ExtendedFloatingActionButton`. The Home app-bar brand mark and launcher icon use the Channeler knot artwork recoloured with the `primary → secondary` gradient while preserving the original ribbon shading; the in-app mark follows OS wallpaper colours when dynamic mode is enabled. Route transitions follow the Material 3 fade-through pattern for every normal route change, including pushes, pops, and predictive back: the outgoing screen fades out over 90 ms while scaling to 105%, and the incoming screen fades in over 210 ms after a 90 ms delay while scaling from 80%. There is no horizontal slide or full-screen 90%/110% scale fallback. Attachment thumbnails that open the full-screen media viewer use an expressive shared-element container transform from the thumbnail into the image/video's fitted media rectangle and reverse on back/dismiss, with a predictive-back gesture preview that fades the backdrop and slides the viewer chrome away until the gesture commits or cancels; centered crop scaling keeps cropped thumbnails continuous and unrolls the hidden overflow into view even for extreme aspect ratios; only the viewer's fitted media is drawn during the transform (the thumbnail side is an empty bounds anchor), so no second cropped copy ghosts behind it (degenerate dimensions fall back to the viewer fade). Display & motion offers **Cropped** (default) or **Full aspect** attachment thumbnails, with full aspect limited to ratios from 2:5 through 5:2; Media & posting offers opt-in high-quality still-image previews that fade in over the low-resolution thumbnail and a default-on **Scroll thread with media viewer** switch that keeps live and archived threads positioned on the reply matching the viewer's current media, with opaque destination surfaces and `enableOnBackInvokedCallback`.

**Card layout:** Settings → Display & motion offers Classic, Compact, Gallery and List layouts for Catalog, Archive and Watcher cards, with miniature option previews. Classic/Compact use the adaptive content grid, Gallery is a large artwork-first single column on phones (two on wide windows), and List is a single-column row with a thumbnail or board monogram beside the text. Legacy Grid/List preferences migrate to Classic/List automatically.

**Board tags:** Home shows a single horizontal tag filter row with `All` plus categories; category names are not repeated in board subtitles. Tags and matching board monograms use one uniform scheme-derived neutral style with the selected filter highlighted by `primaryContainer` and a check. The **Board tags** settings page includes the show/hide switch, tag creation/reset, wrapping tag chips and a searchable board-assignment list.

**Button hierarchy:** the single primary create/save/commit action on a surface — Thread Reply, Catalog New thread, composer Post reply/Create thread and media viewer Save — uses the filled Material 3 Expressive `Button`; secondary actions use `FilledTonalButton`/`TextButton`/icon buttons. The sparkle/magic-pencil glyph remains an optional leading emblem on primary actions. Disabled states stay plain and static; loading states keep active colors while blocking repeat taps and show the Material 3 `LoadingIndicator`/progress indicator. Debug builds expose a **Component gallery** under Settings → Developer for checking components at normal/200% text in light/dark and dynamic/standard modes.

## Networking and privacy

- JSON API reads from `a.4cdn.org` go through a shared client-side rate limiter (1 request/second) and conditional (`If-Modified-Since` / 304) cache with offline fallback.
- Thumbnails and full-size media load from `i.4cdn.org` through Coil and a separate unthrottled media client with normal memory/disk caching; media downloads use the same descriptive User-Agent but are kept separate from API traffic. Coil includes an animated `ImageDecoder` for GIF/WebP support.
- Posting sends explicit user-triggered POST requests to `sys.4cdn.org`, optionally authenticated with a 4chan Pass session encrypted on-device with Android Keystore; captcha uses an in-app WebView challenge and `s.4cdn.org` assets.
- Archive and watcher background syncs run through the shared rate-limited API stack; watcher checks never download media.
- Settings, filters, archives, watcher data and inbox items stay on-device. There are no app accounts, ads, analytics or tracking libraries; 4chan Pass authentication is optional.

## Architecture

```text
app/src/main/java/com/dmonlab/channeler/
├── di/          Manual dependency container and app-scoped coordinators
├── data/        Network APIs, Room databases, media, auth, filters, archive, watcher, settings
├── domain/      Pure filter engine and resolvers
└── ui/          Compose screens, navigation, components, theme and media viewer
```

## Build

Requirements: JDK 21 (Java 17 bytecode target), compileSdk 37.1, targetSdk 37, minSdk 24, Gradle wrapper 9.6.0, AGP 9.5.3, Kotlin/Compose plugin 2.2.10 and Compose BOM 2026.12.00 (Material 3 1.5.0).

```bash
# Debug build
./gradlew :app:assembleDebug

# JVM unit tests
./gradlew :app:testDebugUnitTest

# Full verification (tests + lint)
./gradlew :app:testDebugUnitTest :app:lintDebug

# Signed release APK
./gradlew :app:assembleRelease
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk` and uses the `Channeler Debug` label with the `.debug` application ID suffix so it can be installed alongside signed release builds; install it with `adb install -r app/build/outputs/apk/debug/app-debug.apk`. Release, pre-release, beta and stable builds keep the official name and application ID. On this VM, `assembleDebug` and `assembleRelease` automatically copy the built APK(s) into `/home/rgb/shared/Channeler/` when the shared folder exists.

## Release process

Release signing reads Channeler's own `~/.android-keystores/channeler.properties` (or a project-root `keystore.properties` for local convenience) with `storeFile`, `storePassword`, `keyAlias` and `keyPassword`. Without it, release builds remain unsigned. Never commit `keystore.properties`, `*.jks` or `*.keystore`.

CI runs the Fastlane metadata validator, JVM unit tests and Android lint on pushes and pull requests to `main` via `.github/workflows/ci.yml`.

Stable releases are built from clean `vMAJOR.MINOR.PATCH` tags by `.github/workflows/release.yml`. Before tagging, bump `versionName`/`versionCode` in `app/build.gradle.kts` and add `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt`. The workflow runs the JVM tests, builds and signs the release, verifies package/version, embedded VCS revision and certificate fingerprint, and publishes `Channeler-<versionName>.apk` with a `.sha256` file on the GitHub release.

The workflow reads these protected GitHub `release` environment secrets: `RELEASE_KEYSTORE_BASE64`, `RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEY_ALIAS` and `RELEASE_KEY_PASSWORD`. Never move a release tag or overwrite published assets.

Validate Fastlane text limits, changelogs and listing graphics (listing screenshots are optional for now) with:

```bash
python3 scripts/check_fastlane_metadata.py
```

## Testing

`./gradlew :app:testDebugUnitTest` covers parsing and mappers, rate limiting, repositories, media downloads, filter rules, archive sync, watcher scheduling/input, settings and migrations, posting/retry/captcha coordination, sorting, theme and pending-status behavior. Manual smoke checks: board/catalog/thread navigation, Debug Board and real posting/captcha flows, archive/watcher sync, and startup restore.

## F-Droid readiness

Channeler is maintained to be F-Droid-friendly: GPL-3.0-or-later, no proprietary dependencies or tracking libraries, reproducible tag-driven releases with developer-signed reference APKs, and Fastlane text metadata, listing icon and feature graphic under `fastlane/metadata/android/en-US/` (listing screenshots are currently omitted). The future listing will carry the `NonFreeNet` anti-feature because 4chan is a third-party service. Submission is deferred until the project has a sufficient public development history; metadata and validation tooling are kept ready in the meantime.

## License

Channeler is free software licensed under the **GNU General Public License v3.0 or later (GPL-3.0-or-later)**. See [`LICENSE`](LICENSE) for the full text.
