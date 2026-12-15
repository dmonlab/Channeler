package com.dmonlab.channeler.data.work

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.dmonlab.channeler.ChannelerApplication
import com.dmonlab.channeler.data.model.DataErrorKind
import com.dmonlab.channeler.data.repository.ArchiveSyncResult
import kotlinx.coroutines.CancellationException

/**
 * WorkManager background sync for watched/archived threads.
 *
 * Periodic runs check every `ACTIVE` watched thread sequentially through the shared
 * rate-limited (`ApiRateLimiter`) and conditional-cached (`ConditionalResponseCache`)
 * thread repository, so background syncs never burst API requests. A one-time run can
 * target a single thread via input data or sync all active threads.
 */
class ArchiveSyncWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val application = applicationContext as? ChannelerApplication ?: return Result.failure()
        val boardCode = inputData.getString(KEY_BOARD_CODE)
        val threadId = inputData.getLong(KEY_THREAD_ID, 0L)

        return try {
            if (!boardCode.isNullOrBlank() && threadId > 0L) {
                syncSingle(application, boardCode, threadId)
            } else {
                syncPeriodicBatch(application)
            }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            Result.retry()
        }
    }

    private suspend fun syncSingle(
        application: ChannelerApplication,
        boardCode: String,
        threadId: Long,
    ): Result {
        val repository = application.container.archiveRepository
        val result = repository.syncThread(boardCode, threadId)
        val data = when (result) {
            is ArchiveSyncResult.Success -> workDataOf(
                KEY_SYNCED_THREADS to 1,
                KEY_ADDED_POSTS to result.addedPosts,
                KEY_ARCHIVED_THREADS to 0,
                KEY_FAILED_THREADS to 0,
            )

            is ArchiveSyncResult.NotFound -> workDataOf(
                KEY_SYNCED_THREADS to 0,
                KEY_ADDED_POSTS to 0,
                KEY_ARCHIVED_THREADS to 1,
                KEY_FAILED_THREADS to 0,
            )

            is ArchiveSyncResult.NotWatched -> workDataOf(
                KEY_SYNCED_THREADS to 0,
                KEY_ADDED_POSTS to 0,
                KEY_ARCHIVED_THREADS to 0,
                KEY_FAILED_THREADS to 0,
            )

            is ArchiveSyncResult.Failure -> workDataOf(
                KEY_SYNCED_THREADS to 0,
                KEY_ADDED_POSTS to 0,
                KEY_ARCHIVED_THREADS to 0,
                KEY_FAILED_THREADS to 1,
            )
        }
        setProgress(data)
        return when (result) {
            is ArchiveSyncResult.Failure -> if (isRetryable(result.error.kind)) {
                Result.retry()
            } else {
                Result.success(data)
            }

            else -> Result.success(data)
        }
    }

    private suspend fun syncPeriodicBatch(application: ChannelerApplication): Result {
        val repository = application.container.archiveRepository
        // Wi-Fi-only intent comes from the scheduler constraints/input, or from per-thread
        // wifiOnly preferences when the active network is metered.
        val allowMetered = isUnmetered(application) ||
            inputData.getBoolean(KEY_ALLOW_METERED, false)
        val summary = repository.syncAllActiveThreads(allowMetered = allowMetered)
        val data = workDataOf(
            KEY_SYNCED_THREADS to summary.syncedThreads,
            KEY_ADDED_POSTS to summary.addedPosts,
            KEY_ARCHIVED_THREADS to summary.archived404Threads,
            KEY_FAILED_THREADS to summary.failedThreads,
        )
        setProgress(data)
        return Result.success(data)
    }

    private fun isUnmetered(context: Context): Boolean {
        val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = manager.activeNetwork ?: return false
        val capabilities = manager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
    }

    private fun isRetryable(kind: DataErrorKind): Boolean = when (kind) {
        DataErrorKind.NETWORK,
        DataErrorKind.RATE_LIMITED,
        DataErrorKind.HTTP,
        DataErrorKind.UNKNOWN,
        -> true

        DataErrorKind.NOT_FOUND,
        DataErrorKind.PARSE,
        -> false
    }

    companion object {
        const val KEY_BOARD_CODE = "board_code"
        const val KEY_THREAD_ID = "thread_id"
        const val KEY_ALLOW_METERED = "allow_metered"
        const val KEY_SYNCED_THREADS = "synced_threads"
        const val KEY_ADDED_POSTS = "added_posts"
        const val KEY_ARCHIVED_THREADS = "archived_threads"
        const val KEY_FAILED_THREADS = "failed_threads"
    }
}
