package com.dmonlab.channeler.di

import android.content.Context
import android.webkit.WebSettings
import com.dmonlab.channeler.data.archive.ArchiveDatabase
import com.dmonlab.channeler.data.archive.ArchiveDownloadedMediaObserver
import com.dmonlab.channeler.data.archive.ArchiveSyncPreferences
import com.dmonlab.channeler.data.archive.ArchiveTransactionRunner
import com.dmonlab.channeler.data.archive.RoomArchiveRepository
import com.dmonlab.channeler.data.archive.SharedPreferencesArchiveSyncPreferences
import com.dmonlab.channeler.data.auth.CaptchaCoordinator
import com.dmonlab.channeler.data.auth.HybridPostAuthProvider
import com.dmonlab.channeler.data.debug.DebugAwareBoardRepository
import com.dmonlab.channeler.data.debug.DebugAwareCatalogRepository
import com.dmonlab.channeler.data.debug.DebugAwarePostRepository
import com.dmonlab.channeler.data.debug.DebugAwareThreadRepository
import com.dmonlab.channeler.data.debug.DebugBoardStore
import com.dmonlab.channeler.data.auth.KeystorePassSessionStore
import com.dmonlab.channeler.data.auth.PassAuthRepository
import com.dmonlab.channeler.data.auth.PassSessionStore
import com.dmonlab.channeler.data.filter.ArchivePolicyDownloadFilter
import com.dmonlab.channeler.data.filter.FilterBackedDownloadFilter
import com.dmonlab.channeler.data.filter.FilterDatabase
import com.dmonlab.channeler.data.filter.RoomFilterRuleRepository
import com.dmonlab.channeler.data.media.AndroidMediaStoreStorage
import com.dmonlab.channeler.data.media.AndroidUploadMediaPreparer
import com.dmonlab.channeler.data.navigation.LastLocationStore
import com.dmonlab.channeler.data.navigation.SharedPreferencesLastLocationStore
import com.dmonlab.channeler.data.post.PostingCoordinator
import com.dmonlab.channeler.data.queue.AndroidPostQueueMediaStore
import com.dmonlab.channeler.data.queue.PostQueueCoordinator
import com.dmonlab.channeler.data.queue.PostQueueMediaStore
import com.dmonlab.channeler.data.queue.SharedPreferencesPostQueueStore
import com.dmonlab.channeler.data.media.BatchMediaDownloader
import com.dmonlab.channeler.data.media.DownloadFilterHook
import com.dmonlab.channeler.data.media.DownloadFolderConfig
import com.dmonlab.channeler.data.media.DownloadFolderProvider
import com.dmonlab.channeler.data.media.DownloadedMediaObserver
import com.dmonlab.channeler.data.media.MediaDownloader
import com.dmonlab.channeler.data.media.NetworkMediaDownloader
import com.dmonlab.channeler.data.media.UploadMediaPreparer
import com.dmonlab.channeler.data.remote.ApiRateLimiter
import com.dmonlab.channeler.data.remote.ConditionalResponseCache
import com.dmonlab.channeler.data.remote.FourChanClientFactory
import com.dmonlab.channeler.data.repository.ArchiveRepository
import com.dmonlab.channeler.data.repository.BoardRepository
import com.dmonlab.channeler.data.repository.CatalogRepository
import com.dmonlab.channeler.data.repository.FilterRuleRepository
import com.dmonlab.channeler.data.repository.NetworkBoardRepository
import com.dmonlab.channeler.data.repository.NetworkCatalogRepository
import com.dmonlab.channeler.data.repository.NetworkPostRepository
import com.dmonlab.channeler.data.repository.NetworkThreadRepository
import com.dmonlab.channeler.data.repository.PostAuthProvider
import com.dmonlab.channeler.data.repository.PostRepository
import com.dmonlab.channeler.data.repository.ThreadRepository
import com.dmonlab.channeler.data.status.PendingStatusCenter
import com.dmonlab.channeler.data.watch.AndroidWatchNotifier
import com.dmonlab.channeler.data.watch.RoomWatchRepository
import com.dmonlab.channeler.data.watch.SharedPreferencesWatchPreferences
import com.dmonlab.channeler.data.watch.WatchDatabase
import com.dmonlab.channeler.data.watch.WatchNavigationRequest
import com.dmonlab.channeler.data.watch.WatchPreferences
import com.dmonlab.channeler.data.watch.WatchRepository
import com.dmonlab.channeler.data.reading.ReadingHistoryRepository
import com.dmonlab.channeler.data.reading.SharedPreferencesReadingHistoryRepository
import com.dmonlab.channeler.data.settings.AppSettingsRepository
import com.dmonlab.channeler.data.settings.SharedPreferencesAppSettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * Simple manual dependency container.
 *
 * Milestone 2 wires a single read-only 4chan API stack shared by all repositories:
 * one OkHttp client with the centralized rate limiter, one conditional-response
 * cache, and the Retrofit service.
 *
 * Milestone 3 adds a separate, unthrottled media client for `i.4cdn.org`, MediaStore
 * storage, and the single/batch downloaders.
 *
 * Milestone 4 adds Room persistence for content filter rules and replaces the
 * [downloadFilterHook] seam with [FilterBackedDownloadFilter].
 *
 * Milestone 5 adds Room thread archival ([ArchiveDatabase] / [ArchiveRepository]),
 * global sync preferences for WorkManager, and replaces the
 * [downloadedMediaObserver] seam with [ArchiveDownloadedMediaObserver] so successfully
 * downloaded media is recorded and linked to archived threads.
 *
 * V1 adds persisted app settings ([AppSettingsRepository]), a configurable download
 * folder provider (SAF tree or MediaStore subfolder), archive limits and text-only
 * archive media policy wrapped around the filter-backed download hook.
 */
class AppContainer(context: Context) {

    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val appContext = context.applicationContext
    private val responseCache = ConditionalResponseCache()
    private val rateLimiter = ApiRateLimiter()
    private val fourChanApi = FourChanClientFactory.createApi(rateLimiter)
    // Dedicated posting stack: separate client, no conditional-response cache, and
    // separate from the unthrottled media download client. Use the same default browser
    // user agent as the captcha WebView so cf_clearance/captcha cookies stay valid.
    private val postingUserAgent = runCatching {
        WebSettings.getDefaultUserAgent(appContext)
    }.getOrNull() ?: FourChanClientFactory.USER_AGENT
    private val postClient = FourChanClientFactory.createPostClient(postingUserAgent)
    private val fourChanPostApi = FourChanClientFactory.createPostApi(postClient)
    private val mediaClient = FourChanClientFactory.createMediaClient()
    private val filterDatabase = FilterDatabase.getInstance(appContext)
    private val archiveDatabase = ArchiveDatabase.getInstance(appContext)
    private val watchDatabase = WatchDatabase.getInstance(appContext)

    // V1: persisted general settings (theme, scaling, animations, mute default, boards,
    // download folder).
    val settingsRepository: AppSettingsRepository =
        SharedPreferencesAppSettingsRepository.create(appContext)

    val lastLocationStore: LastLocationStore = SharedPreferencesLastLocationStore(appContext)

    // Reading/view history: per-thread read position plus viewed threads/media/posts,
    // kept outside the Room archive so recording views never touches archived snapshots.
    val readingHistoryRepository: ReadingHistoryRepository =
        SharedPreferencesReadingHistoryRepository.create(appContext)

    private val downloadFolderProvider = DownloadFolderProvider {
        DownloadFolderConfig.from(settingsRepository.settings.value)
    }

    private val mediaStorage = AndroidMediaStoreStorage(appContext, downloadFolderProvider)

    private val debugBoardStore = DebugBoardStore()

    val boardRepository: BoardRepository = DebugAwareBoardRepository(
        delegate = NetworkBoardRepository(
            api = fourChanApi,
            cache = responseCache,
            scope = applicationScope,
            settingsRepository = settingsRepository,
        ),
        settingsRepository = settingsRepository,
    )

    val catalogRepository: CatalogRepository = DebugAwareCatalogRepository(
        delegate = NetworkCatalogRepository(
            api = fourChanApi,
            cache = responseCache,
        ),
        store = debugBoardStore,
        settingsRepository = settingsRepository,
    )

    val threadRepository: ThreadRepository = DebugAwareThreadRepository(
        delegate = NetworkThreadRepository(
            api = fourChanApi,
            cache = responseCache,
        ),
        store = debugBoardStore,
        settingsRepository = settingsRepository,
    )

    // Milestone 4: persisted content filter rules shared by catalog, thread and downloads.
    val filterRuleRepository: FilterRuleRepository = RoomFilterRuleRepository(
        dao = filterDatabase.filterRuleDao(),
    )

    // Global WorkManager sync preferences (Wi-Fi-only, interval, limits, media policy).
    val archiveSyncPreferences: ArchiveSyncPreferences =
        SharedPreferencesArchiveSyncPreferences(appContext)

    // Milestone 5: Room-backed thread archive repository using the same rate-limited
    // threadRepository/cache stack as interactive loads. Applies the configured thread
    // limit after each snapshot write.
    val archiveRepository: ArchiveRepository = RoomArchiveRepository(
        threadDao = archiveDatabase.archiveThreadDao(),
        postDao = archiveDatabase.archivePostDao(),
        mediaDao = archiveDatabase.archiveMediaDao(),
        threadRepository = threadRepository,
        maxArchivedThreads = { archiveSyncPreferences.maxArchivedThreads.value },
        transactionRunner = ArchiveTransactionRunner.forDatabase(archiveDatabase),
    )

    // Filter rules run first; text-only archive mode then skips attachment downloads for
    // watched/archived threads while keeping their thread/post records intact.
    private val ruleBackedDownloadFilter: DownloadFilterHook = FilterBackedDownloadFilter(
        ruleRepository = filterRuleRepository,
    )

    val downloadFilterHook: DownloadFilterHook = ArchivePolicyDownloadFilter(
        delegate = ruleBackedDownloadFilter,
        isTextOnlyArchiveMode = { !archiveSyncPreferences.saveAttachmentMedia.value },
        isThreadArchived = { boardCode, threadId ->
            archiveRepository.getThread(boardCode, threadId) != null
        },
    )

    // Milestone 5: downloaded media is recorded/linked to archived threads.
    val downloadedMediaObserver: DownloadedMediaObserver = ArchiveDownloadedMediaObserver(
        archiveRepository = archiveRepository,
    )

    val mediaDownloader: MediaDownloader = NetworkMediaDownloader(
        client = mediaClient,
        storage = mediaStorage,
        filterHook = downloadFilterHook,
        downloadedMediaObserver = downloadedMediaObserver,
    )

    val batchMediaDownloader: BatchMediaDownloader = BatchMediaDownloader(mediaDownloader)

    // Posting foundation: media staging helper plus the sys.4chan.org repository.
    // Dual-mode auth uses an active 4chan Pass cookie when present and otherwise relies
    // on a captcha token supplied by the posting UI.
    val uploadMediaPreparer: UploadMediaPreparer = AndroidUploadMediaPreparer(appContext)

    val captchaCoordinator: CaptchaCoordinator = CaptchaCoordinator(applicationScope)

    val passSessionStore: PassSessionStore =
        KeystorePassSessionStore.create(appContext)

    val passAuthRepository: PassAuthRepository = PassAuthRepository(
        client = postClient,
        sessionStore = passSessionStore,
    )

    private val postAuthProvider: PostAuthProvider = HybridPostAuthProvider(passSessionStore)

    val postRepository: PostRepository = DebugAwarePostRepository(
        delegate = NetworkPostRepository(
            api = fourChanPostApi,
            authProvider = postAuthProvider,
            cleanupAttachment = uploadMediaPreparer::cleanup,
        ),
        store = debugBoardStore,
        settingsRepository = settingsRepository,
    )

    val watchPreferences: WatchPreferences = SharedPreferencesWatchPreferences(appContext)

    val watchRepository: WatchRepository = RoomWatchRepository(
        dao = watchDatabase.watchDao(),
        threadRepository = threadRepository,
        preferences = watchPreferences,
        notifier = AndroidWatchNotifier(appContext),
    )

    val postingCoordinator: PostingCoordinator = PostingCoordinator(
        threadRepository = threadRepository,
        watchRepository = watchRepository,
        scope = applicationScope,
    )

    val postQueueMediaStore: PostQueueMediaStore = AndroidPostQueueMediaStore(appContext)

    val postQueueCoordinator: PostQueueCoordinator = PostQueueCoordinator(
        postRepository = postRepository,
        postingCoordinator = postingCoordinator,
        captchaCoordinator = captchaCoordinator,
        mediaStore = postQueueMediaStore,
        store = SharedPreferencesPostQueueStore(appContext),
        scope = applicationScope,
    )

    val statusCenter: PendingStatusCenter = PendingStatusCenter(
        postingCoordinator = postingCoordinator,
        captchaCoordinator = captchaCoordinator,
        scope = applicationScope,
        postQueueCoordinator = postQueueCoordinator,
    )

    /** Notification taps and other deep links consumed by AppShell. */
    val navigationRequests = Channel<WatchNavigationRequest>(Channel.BUFFERED)
}
