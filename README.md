# Channeler

Channeler is an open-source Android 4chan client built with Kotlin, Jetpack Compose and Material 3. It supports browsing, media viewing and downloads, content filters, offline thread archival, posting, and a lightweight thread watcher with an inbox.

<p align="center">
  <strong>Package:</strong> <code>com.dmonlab.channeler</code> ·
  <strong>Version:</strong> <code>1.4.1</code> (<code>versionCode 14</code>) ·
  <strong>License:</strong> GPL-3.0-or-later
</p>

## Features

### Browsing and reading
- Material 3 interface with Android 12+ dynamic colours, light/dark/system modes, custom palettes, UI scaling, font scaling and configurable animation speed.
- Board picker with **Boards** and **Pinned** tabs, search, customizable categories, pinned boards, board visibility controls and an optional NSFW filter.
- Pinning a board moves it from **Boards** into **Pinned** with directional slide/fade animations.
- Board categories can be added, removed and reassigned per board from Settings, with a reset-to-defaults action and a global category-tag visibility switch.
- Catalog grid/list layouts with quick search and unified sort menus for bump order, last reply, creation date, reply count or image count, plus sort direction.
- Thread viewer with OP-pinned reply sorting by post ID or timestamp through the same compact sort controls, greentext, quote links, jump-to-post highlighting, hidden/collapsed filter placeholders and read indicators.
- Optional blur for media previews on NSFW boards.
- Full-screen media viewer for images, GIFs, WebM and MP4 with swipe navigation, pinch-to-zoom and Media3/ExoPlayer playback.
- Single and batch downloads through MediaStore or a user-selected SAF folder, with progress, cancellation and retry.

### Content filters
- Room-backed filter rules that hide, collapse or highlight catalogs, threads, posts and media.
- Matching by keyword or regular expression across comments, subjects, authors, filenames, extensions, dimensions, file sizes and board scope.
- Filter-aware downloads and presentation-time filtering for archived threads.

### Thread archival
- Room-backed archive of threads, post snapshots and linked downloaded media, independent from lightweight watching.
- Separate Watch and Archive actions on threads, posts and catalog cards, with compact expressive controls and overflow menus.
- WorkManager background sync (15-minute minimum) with configurable interval, Wi-Fi-only mode, battery/storage constraints and archive limits.
- Offline archived-thread viewer, paused/404 states and media-vs-text-only archive mode.
- Archive management cards use compact overflow actions and a collapsible sync-settings header.

### Posting and captcha
- Reply and new-thread composer with optional media attachments.
- Posting through 4chan Pass or the in-app Cloudflare/captcha challenge; credentials stay on-device and Pass sessions are encrypted with Android Keystore.
- Background captcha cooldowns: minimizing keeps the challenge WebView alive, shows progress in a status pill, queues additional captcha requests and prompts when a challenge is ready.
- Smooth composer dismissal and app-wide posting status: posting, waiting for refresh confirmation, a non-auto-scrolling **View your post** countdown, and a Pending activity sheet for multiple concurrent statuses.
- Failed posts preserve their error reason and can be retried directly from the Pending activity sheet without losing the draft.
- Post-completion inbox receipts when a post finishes while you are viewing another screen.
- Delayed post/thread confirmation uses backoff polling over roughly a minute, handles transient 404s while 4chan propagates new posts, and records real post IDs instead of placeholder zero values.

### Lite thread watcher and inbox
- Independent from the full archive: watches threads without saving full post bodies or downloading media.
- Per-thread modes: all new posts, direct replies to your recorded posts, or all new posts except your own.
- Auto-watch settings for created threads and replied-to threads, plus manual thread adding by URL or `board/threadId`.
- Watch replies to a specific post from any post/reply menu.
- Per-thread settings in a compact sheet, with check/pause/remove in an overflow menu and background checking/notification master switches.
- Inbox grouped into **Your posts** and **Watched threads**, with unread state, deep links and Android notifications.

### Settings and developer tools
- Download folder, archive, watcher, notification and appearance controls.
- **Startup screen** selector: choose **Boards**, **Pinned** (falls back to Boards when no boards are pinned), or **Last page** restoration.
- Board category management, NSFW preview blur, and per-section controls with reset-to-defaults support.
- **Developer settings → Debug Board**: adds a local `/dbg/` board with placeholder threads where posting and replies work without network, captcha or Pass. The board disappears when disabled.

## Requirements

- JDK 17
- Android SDK 36 (`compileSdk 36`, `minSdk 28`)
- Gradle 8.14.3 with Android Gradle Plugin 8.11.0, Kotlin 1.9.22 and Compose compiler 1.5.10

## Build, test and release

The Gradle wrapper is pinned to Gradle 8.14.3.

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

Outputs:

- Debug APK: `app/build/outputs/apk/debug/app-debug.apk`
- Release APK: `app/build/outputs/apk/release/app-release.apk`

If a connected device or emulator is available:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

### Release signing

Release signing is configured from a properties file kept outside the repository at `~/.android-keystores/keystore.properties` (the project root is also checked for local convenience):

```properties
storeFile=/absolute/path/to/channeler-release.jks
storePassword=...
keyAlias=...
keyPassword=...
```

Without this file the release build remains unsigned and debug builds are unaffected. Never commit `keystore.properties`, `*.jks` or `*.keystore`.

### Automated releases

Stable releases are built from clean `vMAJOR.MINOR.PATCH` tags by
`.github/workflows/release.yml`. Pushing such a tag runs the JVM tests, builds
and signs the release APK, verifies the package/version, embedded VCS revision
and certificate fingerprint, and publishes versioned artifacts on the GitHub
release:

- `Channeler-<versionName>.apk`
- `Channeler-<versionName>.apk.sha256`

The workflow requires these secrets in the protected GitHub `release`
environment:

- `RELEASE_KEYSTORE_BASE64` — base64-encoded release JKS
- `RELEASE_KEYSTORE_PASSWORD`
- `RELEASE_KEY_ALIAS`
- `RELEASE_KEY_PASSWORD`

Create the tag only after `versionName`/`versionCode` in `app/build.gradle.kts`
and the matching `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt`
are committed. Never move a release tag or overwrite published release assets.
To reproduce the release locally, check out the tagged commit in a clean tree,
restore the same keystore, and run `./gradlew :app:testDebugUnitTest :app:assembleRelease`.

Fastlane text limits, changelog limits and listing graphics can be checked with:

```bash
python3 scripts/check_fastlane_metadata.py
```

## Architecture

```text
app/src/main/java/com/dmonlab/channeler/
├── ChannelerApplication.kt / MainActivity.kt
├── di/AppContainer.kt                  # Manual dependency graph and app-scoped coordinators
├── data/
│   ├── archive/                        # Archive Room DB, snapshot diffing, download linking
│   ├── auth/                           # 4chan Pass store, captcha coordinator/queue
│   ├── comment/                        # Safe HTML comment parser and quote references
│   ├── debug/                          # In-memory Debug Board repositories/store
│   ├── filter/                         # Filter Room DB and download-policy hooks
│   ├── media/                          # Media list, MediaStore/SAF storage, downloaders
│   ├── model/                          # Board, CatalogThread, ChanThread, Post, ...
│   ├── navigation/                     # Saved last-location store
│   ├── post/                           # App-scoped posting coordinator
│   ├── reading/                        # Viewed threads/media/posts and read positions
│   ├── remote/                         # 4chan read/post APIs, rate limiter, cache, parser
│   ├── repository/                     # Network repositories and interfaces
│   ├── settings/                       # Persisted app settings and board visibility
│   ├── status/                         # Unified pending-status center and countdowns
│   ├── watch/                          # Lite watcher Room DB, inbox, notifications
│   └── work/                           # Archive and watcher WorkManager workers
├── domain/filter/                      # Pure filter engine and resolvers
└── ui/
    ├── archives/                       # Archive list and offline archived-thread viewer
    ├── boards/                         # Board picker
    ├── catalog/                        # Catalog grid/list, search, sort
    ├── components/                     # Shared expressive controls and status pills
    ├── filters/                        # Filter management
    ├── media/                          # Viewer, downloads and media bars
    ├── navigation/                     # App shell, routes, restore handling
    ├── post/                           # Composer, captcha WebView host, captcha dialog
    ├── settings/                       # Settings screen and ViewModel
    ├── thread/                         # Thread detail and post cards
    ├── watch/                          # Watcher and Inbox tabs
    └── theme/                          # Material 3 theme, palettes, motion and shapes
```

### Networking model

- **Reads:** `a.4cdn.org` and `i.4cdn.org` use GET requests through a client-side rate limiter and conditional (`If-Modified-Since` / 304) cache with offline fallback.
- **Writes:** posting uses explicit user-triggered POST requests to `sys.4chan.org` through a separate client.
- **Background work:** archive and watcher syncs run sequentially through the shared rate-limited stack and never download media for lite-watched threads.
- **Storage:** settings, filters, archives, watcher data and inbox items stay on-device. There are no accounts, ads, analytics or tracking libraries beyond user-configured 4chan Pass authentication.

## Verification

The primary verification command is:

```bash
gradle :app:testDebugUnitTest :app:assembleDebug
```

Unit tests cover comment/response parsing, mappers, rate limiting, repositories, media downloads, filters, archive syncing, settings/category customization, startup screen migration, sorting, posting/retry coordination and delayed confirmation, captcha queues and timers, watcher input/scheduling, and pending-status behavior.

Manual checks worth repeating after changes:

1. Browse a catalog, change sorting/direction, open a thread and verify quote jumps/filter placeholders and read state.
2. Post a reply on the Debug Board and a real thread; verify composer minimization, posting/waiting states, countdown dismissal without scrolling, and tapping to jump to the post.
3. Trigger a captcha cooldown, minimize it, browse elsewhere, confirm the timer and ready prompt, and solve/finish the post.
4. Queue multiple pending items and verify the Pending activity sheet, retry of a failed post, and non-overlapping status pill placement.
5. Test archive sync, lite watcher modes/inbox items, manual thread add, and offline archived-thread viewing.
6. Change **Startup screen** between Boards, Pinned, and Last page, close and reopen the app, and confirm default-tab/fallback and back-stack behavior.

## License

Channeler is free software licensed under the **GNU General Public License v3.0 or later (GPL-3.0-or-later)**. See [`LICENSE`](LICENSE) for the full text.

The project is prepared for F-Droid: it builds from source with the system Gradle toolchain, omits Google's dependency metadata from release artifacts, and includes Fastlane metadata under `fastlane/metadata/android/en-US/`.
