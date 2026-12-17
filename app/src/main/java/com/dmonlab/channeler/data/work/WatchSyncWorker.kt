package com.dmonlab.channeler.data.work

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.dmonlab.channeler.ChannelerApplication
import com.dmonlab.channeler.data.watch.MIN_WATCH_INTERVAL_MINUTES
import com.dmonlab.channeler.data.watch.sanitizeWatchInterval
import kotlinx.coroutines.CancellationException
import java.util.concurrent.TimeUnit

/** Periodic lightweight check of lite-watched threads. Never downloads media or archives. */
class WatchSyncWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val application = applicationContext as? ChannelerApplication ?: return Result.failure()
        return try {
            application.container.watchRepository.checkDue()
            Result.success()
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            Result.retry()
        }
    }
}

object WatchSyncScheduler {
    const val UNIQUE_PERIODIC_WORK = "watch_periodic_sync"
    const val UNIQUE_IMMEDIATE_WORK = "watch_immediate_sync"
    const val TAG = "watch_sync"

    fun schedulePeriodic(context: Context) {
        val container = (context.applicationContext as? ChannelerApplication)?.container
            ?: return
        val prefs = container.watchPreferences
        if (!prefs.backgroundChecksEnabled.value) {
            cancelPeriodic(context)
            return
        }
        val interval = sanitizeWatchInterval(prefs.checkIntervalMinutes.value).toLong()
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .setRequiresBatteryNotLow(true)
            .build()
        val request = PeriodicWorkRequestBuilder<WatchSyncWorker>(
            interval.coerceAtLeast(MIN_WATCH_INTERVAL_MINUTES.toLong()),
            TimeUnit.MINUTES,
        )
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .addTag(TAG)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            UNIQUE_PERIODIC_WORK,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }

    fun enqueueImmediate(context: Context) {
        val request = OneTimeWorkRequestBuilder<WatchSyncWorker>()
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build(),
            )
            .addTag(TAG)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            UNIQUE_IMMEDIATE_WORK,
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }

    fun cancelPeriodic(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_PERIODIC_WORK)
    }
}
