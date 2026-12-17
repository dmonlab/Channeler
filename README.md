# Channeler — v1.2.0-beta.1

An open-source Android 4chan reader, content filter, thread-archive and posting app
built with Kotlin, Jetpack Compose and Material 3. The application id / package is
`com.dmonlab.channeler`, display name **Channeler**, version `1.2.0-beta.1` (versionCode `10`).

Milestone 1 delivered the app shell: a Material 3 theme with Android 12+ dynamic
colors, a responsive navigation shell (bottom bar on compact screens, navigation rail on
medium/expanded screens), a board picker with search/category filters/pins, and clean
placeholder routes. **Milestone 2** added the read-only 4chan JSON client, live board
data with offline fallback, the Board Catalog, and the Thread Viewer. **Milestone 3**
added the full-screen media viewer (swipeable images with pinch-to-zoom plus WebM/MP4
playback via Jetpack Media3/ExoPlayer) and the single/batch media downloader backed by
MediaStore. **Milestone 4** added Room-persisted content filter rules, `FilterEngine`,
`FilterResolvers`, filter-backed download skipping and the Filter Management UI.
**Milestone 5** adds background thread archival with Room snapshots, WorkManager periodic
sync, downloaded-media linking and the Archives tab with an offline archived thread
viewer. **v1.2.0-beta.1** adds the posting beta: reply and new-thread composer, optional
media attachments, 4chan Pass sign-in in Settings, and the in-app Cloudflare/captcha
challenge flow.


## Channeler v1 highlights

Milestones 1–5 remain fully functional, and v1 adds release polish and personalisation:

1. **Identity & branding** — `Channeler` app name, `com.dmonlab.channeler` package,
   launcher icons/adaptive icon generated from `channeler_appicon_source.png`, `1.0`
   version metadata and an optional `keystore.properties` release signing setup.
2. **Media viewer safe areas + video mute** — top/bottom overlays, Save action, snackbar
   and video controls respect display cutouts and system bars in portrait and
   landscape. Video mute/unmute is a viewer-session setting: it persists while swiping
   between media, resets to the Settings default (Muted by default / Unmuted by default)
   whenever the viewer is closed and reopened.
3. **Full Settings screen** — gear icon in the top bar opens a persisted Settings screen
   with:
   - System / Light / Dark theme mode and palettes (Dynamic Material You on Android 12+,
     Forest, Blue, Purple, Orange, Monochrome).
   - UI element scaling, catalog layout type (Grid / List), font-size scaling, animation
     effects toggle and animation-speed multiplier.
   - Board visibility management (choose which boards appear), a Boards / Home NSFW
     toggle, and a Settings switch to show/hide that home toggle.
   - Default video audio (video mute default) for the media viewer.
4. **Download folder controls** — pick any folder with the Storage Access Framework
   (SAF tree URI) or customise the default subfolder used under `Pictures/`,
   `Movies/` and `Downloads/` (default `4Chan`). Single and batch downloads and
   downloaded-media archive linking work with both modes.
5. **Archival behaviour controls** — background-sync on/off, Wi-Fi-only, sync interval
   (15-minute WorkManager floor enforced), max archived threads with pruning (oldest /
   archived-404 first) and a media-vs-text-only archive mode that skips attachment
   downloads for watched threads while keeping thread/post records and filter rules
   intact.

### Build, test & release signing

```bash
# Build debug APK
gradle :app:assembleDebug

# Run JVM unit tests
gradle :app:testDebugUnitTest

# Full verification required for v1
gradle :app:testDebugUnitTest :app:assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

If your user-level `~/.gradle/gradle.properties` caps the Gradle heap below the
project's `-Xmx2g`, pass the project JVM args explicitly:

```bash
gradle -Dorg.gradle.jvmargs="-Xmx2g -XX:MaxMetaspaceSize=768m -Dfile.encoding=UTF-8" \
  :app:testDebugUnitTest :app:assembleDebug
```

Release signing is optional and non-breaking: place `keystore.properties` at
`~/.android-keystores/keystore.properties` (outside the repo; the build also falls back
to the project root) with `storeFile`, `storePassword`, `keyAlias` and `keyPassword` to
sign `assembleRelease`; without it release builds stay unsigned and debug builds are
unaffected. Never commit `keystore.properties` or `*.jks`/`*.keystore` files.

### Open-source & AI-assisted development

Channeler is an open-source project. AI-assisted development (code generation, test
authoring and review) was used alongside human direction and verification. Browsing and
media downloads use `GET` requests against `a.4cdn.org` and `i.4cdn.org`; posting uses
explicit user-triggered `POST` requests against `sys.4chan.org`.

> **Posting beta scope:** Replies and new threads—with optional media attachments—are
> supported through either a 4chan Pass session configured in Settings or the in-app
> Cloudflare/captcha dialog. Credentials and session cookies stay on-device (Pass
> session encrypted with Android Keystore) and are never logged. Media downloads are
> user-initiated writes to local device storage via MediaStore. Background archive syncs
> use the shared `ApiRateLimiter` and `ConditionalResponseCache` as interactive loads.

## Requirements

- JDK 17
- Android SDK 36 (compileSdk 36)
- Gradle 8.14.3 (use the installed `gradle` command)
- AGP 8.11.0, Kotlin 1.9.22, Compose compiler 1.5.10

## Build, test & install

From the project root:

```bash
# Build the debug APK
gradle :app:assembleDebug

# Run the JVM unit tests (parser, rate limiter, mappers, media metadata,
# media list indexing, downloader and batch state logic)
gradle :app:testDebugUnitTest

# Full verification (unit tests + debug APK)
gradle :app:testDebugUnitTest :app:assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

If a device or emulator is connected:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Architecture

### Networking (`data/remote`)

- **Retrofit + OkHttp + Moshi** (`retrofit 2.11.0`, `okhttp 4.12.0`,
  `moshi 1.15.1`) with a descriptive `User-Agent`.
- **`ApiRateLimiter` / `RateLimitInterceptor`** — centralized client-side limiter that
  enforces at least ~1 request/second across all API calls. CDN thumbnail requests via
  Coil use their own client and are not throttled.
- **`ConditionalResponseCache` + `conditionalFetch`** — stores the last successful
  payload and `Last-Modified` header per endpoint, sends `If-Modified-Since` on every
  refresh, reuses cached data on `304 Not Modified`, maps `404` to a not-found state,
  and falls back to cached data on transient network/HTTP failures.
- Endpoints implemented in `FourChanApi`: `/boards.json`, `/{board}/catalog.json`,
  `/{board}/thread/{threadId}.json`.

### Domain & repositories (`data/model`, `data/repository`, `data/mapper`)

- Models: `Board`, `CatalogThread`, `ChanThread`, `Post`, `AttachmentMetadata`
  (`tim`, `ext`, `w`, `h`, `tn_w`, `tn_h`, `fsize`, `filename`, timestamps, `sub`,
  raw/parsed `com`), plus `FetchResult` / `DataError`.
- `BoardRepository` — now backed by `NetworkBoardRepository`, which loads live boards
  and falls back to `SampleBoards` when offline/first launch. Local pin toggles are
  preserved on top of both live and fallback lists.
- `CatalogRepository` / `NetworkCatalogRepository` — loads catalog pages, extracts
  thread thumbnails/stats/status flags, handles 304 and 404.
- `ThreadRepository` / `NetworkThreadRepository` — loads thread posts in chronological
  order; empty payloads and HTTP 404 both surface as "thread not found".
- `CommentParser` — safe, dependency-free `com` HTML parser producing structured
  `ParsedComment` lines/spans: `>>123` and `>>>/g/123` quote links, dead links,
  greentext, `<br>` line breaks, `<strong>`/`<em>`/`<u>`/`<s>` spoilers, normal links
  and HTML entity decoding (raw HTML is never rendered).

### UI (`ui/catalog`, `ui/thread`, `ui/components`, `ui/media`)

- **Board Catalog** (`/{board}/`): responsive `LazyVerticalGrid`, Coil thumbnails,
  subject/comment excerpt, reply/image counts, sticky/closed/archived/media badges,
  pull-to-refresh + refresh FAB, quick search, and sort modes (Bump order, Last
  replies, Creation date, Image count). Loading, empty, search-empty, error and
  board-not-found states are all explicit.
- **Thread View** (`/{board}/thread/{threadId}`): OP and replies via `ThreadPostCard`,
  `CommentText` renders parsed markup; tapping a quote scrolls to and highlights the
  referenced post (or shows feedback for dead/cross-board quotes). Attachments show
  thumbnail, filename, dimensions and file size; tapping opens the full-screen viewer
  at that attachment with every media file in the thread available to swipe through.
  A "Download all" bar at the top of the thread lists the media count, runs the batch
  download with live progress, and offers Cancel and Retry failed. 404/archived/closed
  handling is shown with clear feedback, retry and back actions.
- Existing Milestone 1 theme switching, responsive navigation shell and board picker
  (search, category chips, pin toggles) are preserved.

### Media viewer & downloads (Milestone 3)

- **Media list** (`data/media/ThreadMediaList.kt`): extracts every attachment from a
  thread's OP + replies in display order (`ThreadMediaItem` with thread/post identity,
  media URL, thumbnail URL, MIME type, display name and `indexInThread`), plus
  `findIndex` for the tapped attachment.
- **Viewer request** (`ui/media/MediaViewerRequest.kt`): carries the full media list
  and starting index (with single-attachment fallback) from `ThreadDetailScreen` to the
  viewer.
- **Full-screen viewer** (`ui/media/MediaViewerScreen.kt`): overlays the whole app shell
  above the navigation graph (edge-to-edge), hides system bars via
  `WindowInsetsControllerCompat` and restores them on exit, keeps the screen on, and
  uses `HorizontalPager` to swipe across the thread's media with a top bar showing
  filename, `No.` post number, dimensions, file size, index (`2 / 14`) and a stateful
  Save action.
- **Zoomable images** (`ui/media/MediaViewerImage.kt`): Coil `SubcomposeAsyncImage` with
  pinch-to-zoom (1x–5x), panning, double-tap zoom/reset, pager-friendly gesture
  handling (unzoomed drags are not consumed), loading spinner and explicit error state.
- **WebM/MP4** (`ui/media/MediaViewerVideo.kt`): `ExoPlayer` 1.3.1 rendering into a
  `TextureView` with aspect-ratio fitting, single-item looping (`REPEAT_MODE_ONE`),
  play/pause, seek bar/scrubber, mute/unmute, buffering state, and a non-crashing
  playback error state (unsupported codec/corrupt file) with Retry. Only the settled
  active page owns a player; `DisposableEffect` releases it on swipe-away/exit and a
  `LifecycleEventObserver` pauses on `ON_STOP` and resumes on `ON_START` if it was
  playing.
- **Downloader** (`data/media`):
  - `MediaDownloader` / `NetworkMediaDownloader` stream the original `i.4cdn.org` file
    with the dedicated unthrottled media OkHttp client (no API rate-limiter coupling),
    observe coroutine cancellation, and report HTTP/network/storage failures as
    `DownloadResult.Failure` with a `DownloadErrorKind`.
  - `MediaStorage` / `AndroidMediaStoreStorage` writes on Android 10+ through
    `MediaStore` into `Pictures/4Chan`, `Movies/4Chan` or `Downloads/4Chan` with the
    right MIME type and `IS_PENDING` handling (no legacy storage permission); on API 28
    it writes to app-specific external storage. Storage full/unavailable errors are
    classified explicitly. Files are named `board_tim_sanitized-name.ext` by
    `MediaFileNames`.
  - `MediaMimeTypes` maps `.jpg/.jpeg/.png/.gif/.webm/.mp4` to MIME types, media kind
    and destination collection.
  - `BatchDownloadSession` / `BatchMediaDownloader` run a sequential queue with
    live `BatchDownloadState` (total/completed/failed/skipped, current file and bytes,
    cancellation, retry-only-failures) completely independent of Android.
  - `MediaDownloadViewModel` shares single and batch state between the thread screen
    and viewer; `DownloadedMediaItem` carries the metadata Milestone 5 needs.
  - Downloads are filter-checked via `FilterBackedDownloadFilter` and recorded by
    `ArchiveDownloadedMediaObserver` (both wired in `AppContainer`).

### Content filtering (Milestone 4)

- Room database (`FilterDatabase`, `filters.db`, schema version 1 with an explicit
  migration array) stores filter rules (`FilterRuleEntity` / `FilterRuleDao` /
  `RoomFilterRuleRepository`).
- `FilterEngine` evaluates pure-Kotlin keyword/regex rules across comment, subject,
  author, filename, extension, media type, dimensions and file size with board scope and
  Hide > Collapse > Highlight precedence. `CatalogFilterResolver` / `ThreadFilterResolver`
  apply rules at presentation time; `FilterBackedDownloadFilter` skips matching media
  before any network I/O.
- The Filters tab manages rule CRUD, enable toggles, validation, scope and actions.

### Thread archival & background sync (Milestone 5)

- **Room archive** (`data/archive`): `ArchiveDatabase` (`archives.db`, version 1 with
  `MIGRATIONS: Array<Migration>` for future schema changes) owns three tables:
  - `archived_threads` — watched threads keyed by `(boardCode, threadId)` with
    subject/excerpt, status (`ACTIVE`, `ARCHIVED_404`, `PAUSED`), timestamps,
    post/media/saved-media counts, new-post count and per-thread Wi-Fi/interval prefs.
  - `archived_posts` — raw/unfiltered post snapshots keyed by
    `(boardCode, threadId, postId)`. `CommentParser` rebuilds structured comments when
    posts are read; filter rules are applied only at presentation time so editing or
    deleting rules never destroys saved data.
  - `archived_media` — downloaded-media records with a unique deterministic `mediaKey`,
    filename, MIME/kind/size, content URI/path, source URL and thread/post association.
- **`ArchiveRepository` / `RoomArchiveRepository`**: `watchThread`, `unwatchThread`,
  `syncThread`, `syncAllActiveThreads`, `setPaused`, `updateThreadPreferences` and
  `recordDownloadedMedia`. Syncs diff fetched post IDs against saved IDs
  (`PostSnapshotDiffer`) and append only new posts without duplicates. HTTP 404 (or an
  empty payload) transitions a watched thread to `ARCHIVED_404` while retaining all saved
  posts and media; `PAUSED` threads are skipped by periodic syncs.
- **`DownloadedMediaObserver` wiring**: `AppContainer.downloadedMediaObserver` is
  `ArchiveDownloadedMediaObserver`, so every successful single or batch download is
  recorded in Room and linked to its archived thread without changing viewer/downloader
  behavior or `FilterBackedDownloadFilter`.
- **WorkManager** (`data/work`): `ArchiveSyncWorker` is a `CoroutineWorker` scheduled by
  `ArchiveSyncScheduler` at app start with Android's 15-minute periodic floor, network
  (CONNECTED, or UNMETERED when Wi-Fi-only is enabled), battery-not-low and
  storage-not-low constraints. It supports periodic all-active syncs and one-time
  targeted syncs through the shared rate-limited repository/cache stack. Global Wi-Fi
  and interval preferences live in `SharedPreferencesArchiveSyncPreferences` and are
  editable from the Archives header.
- **UI** (`ui/archives`): `ArchivesRoute` / `ArchivesScreen` / `ArchivesViewModel` /
  `ArchivesUiState` replace the placeholder with thread cards (board/thread, subject/
  excerpt, status badge, last sync, post/media counts, new-post badge), per-item pause/
  resume, Sync now, Sync all with progress, delete confirmation, Wi-Fi-only/interval
  settings and loading/empty/error/snackbar states. Thread Detail has a watch/unwatch +
  Sync now bar.
- **Offline archived thread viewer**: tapping an archived thread opens
  `ArchivedThreadRoute` showing saved posts through `ThreadPostCard` / `CommentText`,
  quote navigation (including hidden-post "Scroll to it" reveal), live `FilterResolvers`
  filtering, and media viewing/downloading with local saved content URIs preferred when
  available.

## Project structure

```
app/src/main/java/com/dmonlab/channeler/
├── MainActivity.kt / ChannelerApplication.kt
├── di/AppContainer.kt                 # API stack, cache, repos, media client/downloader
├── data/
│   ├── archive/                       # ArchiveDatabase, entities, DAOs, snapshot
│   │                                  # differ, RoomArchiveRepository, observer, prefs
│   ├── comment/                       # ParsedComment + safe 4chan HTML parser
│   ├── filter/                        # FilterDatabase, rules, FilterBackedDownloadFilter,
│   │                                  # ArchivePolicyDownloadFilter (text-only mode)
│   ├── media/                         # Media list, MIME/filename builders, MediaStore +
│   │                                  # SAF download folder storage, single/batch downloader
│   ├── settings/                      # AppSettings, persisted AppSettingsRepository,
│   │                                  # BoardVisibility rules
│   ├── model/                         # Board, CatalogThread, ChanThread, Post, ...
│   ├── remote/                        # FourChanApi, rate limiter, conditional cache,
│   │                                  # separate unthrottled media client
│   ├── remote/dto/                    # Moshi DTOs for boards/catalog/thread JSON
│   ├── mapper/                        # DTO -> domain, board categories
│   ├── fake/                          # SampleBoards fallback + FakeBoardRepository
│   ├── work/                          # ArchiveSyncWorker + ArchiveSyncScheduler
│   └── repository/                    # Board/Catalog/Thread/Filter/Archive boundaries
├── domain/filter/                     # FilterEngine + catalog/thread resolvers
└── ui/
    ├── theme/                         # Material 3 theme, palettes, scaling, animation locals
    ├── navigation/                    # Shell + routes; hosts full-screen media viewer
    ├── boards/                        # Board picker (live/fallback data)
    ├── catalog/                       # Catalog grid, search, sort, ViewModel
    ├── thread/                        # Thread view, post cards, archive bar, VM
    ├── components/                    # CommentText, EmptyState, badges, notices
    ├── media/                         # Viewer (pager/image/video), request, icons,
    │                                  # download ViewModel + thread download bar
    ├── archives/                      # Archives tab + offline archived thread viewer
    ├── settings/                      # Full Settings screen + ViewModel
    └── filters/                       # Filter management UI
```

## Verification checklist

1. **Build + tests** — `gradle :app:assembleDebug` and
   `gradle :app:testDebugUnitTest` both succeed.
2. **Live board picker** — Launch the app, wait for `/boards.json` to load (the picker
   briefly shows sample boards first). Search, category chips and pin stars still
   work. Disable network / use airplane mode and relaunch: the curated fallback boards
   still work.
3. **Catalog loading** — Tap `/g/` or `/pol/`. The catalog grid loads with thumbnails,
   excerpts, reply/image counts and badges. Verify the response log (`adb logcat` or a
   proxy) shows one request to `a.4cdn.org/g/catalog.json`, and a second refresh
   within the same second waits for the rate limiter; a refresh without changes sends
   `If-Modified-Since` and can return `304` with "Already up to date".
4. **Catalog controls** — Search within the catalog, change sort order (Bump, Last
   replies, Creation, Image count), pull to refresh and tap the refresh FAB. Cached
   fallback on network loss shows the cached catalog with a snackbar notice.
5. **Thread view + quotes** — Tap a catalog thread; OP and replies appear in order.
   Greentext is green, `>>post` links are underlined; tapping one scrolls to and
   highlights the target post (dead/cross-board quotes show snackbar feedback). The
   media header sits above the posts and quote jumps stay aligned with their target.
6. **Media viewer swipe + context** — Tap an image or video thumbnail. The viewer opens
   full-screen on that attachment with system bars hidden; the top bar shows filename,
   `No.<post>`, dimensions, file size and index (`k / N`). Swipe left/right to move
   through every attachment in the thread and confirm the header/index updates; the
   back button/gesture closes the viewer and system bars return.
7. **Image zoom/pan** — On an image page, pinch to zoom (up to 5x) and drag to pan;
   double-tap toggles 2.5x zoom and reset. At 1x a horizontal drag still swaps pages.
   Swipe away from a zoomed image and back to confirm zoom resets. Load an unavailable
   image to see the loading/error state.
8. **WebM playback + controls** — Open a `.webm` (or `.mp4`) attachment. It plays
   automatically, loops, and shows play/pause, seek/scrubber (with current/total time)
   and mute/unmute controls. Swipe to the next attachment to confirm playback stops and
   the player is released; background/foreground the app (`ON_STOP`/`ON_START`) to
   confirm playback pauses and resumes. Point at a corrupt/unsupported file to see the
   error state with Retry instead of a crash.
9. **Single download** — In the viewer, tap Save. The button shows progress, then a
   success check and snackbar; on Android 10+ the file appears in
   `Pictures/4Chan` (images/GIF) or `Movies/4Chan` (WebM/MP4) named
   `board_tim_name.ext` with the right MIME type. Deny/fill storage or go offline to
   see a clear failure message and retryable Save state.
10. **Batch download** — From a thread with several attachments, tap
    `Download all (N)` in the media bar. Confirm non-blocking progress
    (`Saving x / y`, progress bar), Cancel stops the queue and marks it cancelled, and
    any failures can be retried with `Retry failed (n)`.
11. **Error/404 handling** — Open a nonexistent board (for example via a deep link /
    invalid catalog) to see the board-not-found state with Retry/Back. Refresh a thread
    that has been deleted/pruned (or navigate to a bogus thread id) to see the thread
    not-found state with Retry/Back. Archived/closed threads show a notice footer.
12. **Watch/archive from Thread Detail** — Open a thread and tap `Watch & archive`.
    The bar switches to Watching (`Active`) and the thread appears in the Archives tab
    with board/thread ID, subject/excerpt, Active badge, post/media counts and last sync
    time. Tap `Unwatch` to remove it; `Sync now` fetches once through the rate limiter and
    reports new-post/up-to-date results.
13. **Archives controls + on-demand sync** — In Archives, tap `Sync now` on a card or
    `Sync all`: progress/results appear (snackbar + progress bar), new replies increment
    post counts/new-post badges without duplicating existing posts, and pause/resume
    toggles `Active <-> Paused`. Toggle Wi-Fi-only or change the auto-sync interval: the
    periodic WorkManager request is re-enqueued with matching constraints (15-minute
    floor). Delete asks for confirmation, removes the snapshot, and leaves downloaded
    files on device.
14. **404 archival transition** — Watch an active thread, then let it be pruned/deleted
    (or simulate a 404). Sync marks it `Archived (404)` while the card and offline viewer
    still show all saved posts and media; paused threads become `Archived (404)` when
    explicitly synced. Background WorkManager sync checks only `Active` threads and
    respects network/battery/storage constraints.
15. **Offline archived thread viewer + filters** — Tap an archived thread in Archives.
    Saved posts render with greentext/quotes; quote taps jump and highlight, and hidden/
    collapsed posts offer "Scroll to it" reveal. Add/edit a Filter rule and reopen the
    archived thread: filtering updates at presentation time while saved posts remain
    intact. Open downloaded images/videos from the archived viewer (local content URI is
    preferred over the CDN) and use `Download all`/Save for available media.
16. **Downloaded media linking** — Download a file (single or batch) in a watched thread.
    The Archives card's saved-media count increases and the archived viewer shows a
    `Saved` badge / opens the local file offline.
17. **Navigation/theme regression** — Top-level bottom bar/nav rail, back navigation,
    light/dark/system theme switching, board picker search/pins, catalog 304/404,
    media viewer/downloader and filter CRUD remain intact.

## License & F-Droid

Channeler is free software licensed under the **GNU General Public License v3.0 or later
(GPL-3.0-or-later)**. See the [`LICENSE`](LICENSE) file for the full license text.

The app is prepared for [F-Droid](https://f-droid.org/) submission: it builds from source
with the system Gradle toolchain, configures `dependenciesInfo` so Google's encrypted
dependency metadata is omitted from release APKs, and ships Fastlane listing metadata
under `fastlane/metadata/android/en-US/` (title, short/full description and changelog).
