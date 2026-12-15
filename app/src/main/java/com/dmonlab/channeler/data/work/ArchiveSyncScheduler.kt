package com.dmonlab.channeler.data.work

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.dmonlab.channeler.data.archive.ArchiveSyncPreferences
import com.dmonlab.channeler.data.archive.ArchiveThreadKey
import java.util.concurrent.TimeUnit

/**
 * Schedules [ArchiveSyncWorker] through WorkManager.
 *
 * Periodic work respects Android's 15-minute minimum interval floor and requires a
 * connected network (unmetered when Wi-Fi-only is enabled), battery not low and storage
 * not low. On-demand one-time work goes through the same constrained worker.
 */
object ArchiveSyncScheduler {

    const val UNIQUE_PERIODIC_WORK = "archive_periodic_sync"
    const val UNIQUE_IMMEDIATE_WORK = "archive_immediate_sync"
    const val TAG = "archive_sync"

    fun schedulePeriodic(
        context: Context,
        preferences: ArchiveSyncPreferences,
    ) {
        // Respect the global background-sync switch: turning it off cancels periodic work.
        if (!preferences.backgroundSyncEnabled.value) {
            cancelPeriodic(context)
            return
        }
        val intervalMinutes = preferences.syncIntervalMinutes.value
            .coerceAtLeast(ArchiveThreadKey.MIN_SYNC_INTERVAL_MINUTES)
            .toLong()
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(
                if (preferences.wifiOnly.value) NetworkType.UNMETERED else NetworkType.CONNECTED,
            )
            .setRequiresBatteryNotLow(true)
            .setRequiresStorageNotLow(true)
            .build()
        val request = PeriodicWorkRequestBuilder<ArchiveSyncWorker>(
            intervalMinutes,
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

    fun enqueueImmediateSync(
        context: Context,
        boardCode: String? = null,
        threadId: Long? = null,
        wifiOnly: Boolean = false,
        allowMetered: Boolean = !wifiOnly,
    ) {
        val data = if (!boardCode.isNullOrBlank() && threadId != null && threadId > 0L) {
            workDataOf(
                ArchiveSyncWorker.KEY_BOARD_CODE to boardCode,
                ArchiveSyncWorker.KEY_THREAD_ID to threadId,
                ArchiveSyncWorker.KEY_ALLOW_METERED to allowMetered,
            )
        } else {
            workDataOf(ArchiveSyncWorker.KEY_ALLOW_METERED to allowMetered)
        }
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
            .setRequiresStorageNotLow(true)
            .build()
        val request = OneTimeWorkRequestBuilder<ArchiveSyncWorker>()
            .setConstraints(constraints)
            .setInputData(data)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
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
