package com.dmonlab.channeler.data.watch

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.dmonlab.channeler.MainActivity
import com.dmonlab.channeler.R

/** Posts inbox notifications; does nothing until the user grants notification permission. */
class AndroidWatchNotifier(
    private val context: Context,
) : WatchNotifier {

    init {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.watch_notification_channel),
                    NotificationManager.IMPORTANCE_DEFAULT,
                ),
            )
        }
    }

    override fun notifyItems(items: List<InboxItem>) {
        if (items.isEmpty()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        for (item in items) {
            val intent = Intent(context, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                putExtra(EXTRA_BOARD_CODE, item.boardCode)
                putExtra(EXTRA_THREAD_ID, item.threadId)
                putExtra(EXTRA_POST_ID, item.postId)
            }
            val pending = PendingIntent.getActivity(
                context,
                item.id.toInt(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.stat_notify_chat)
                .setContentTitle(item.title)
                .setContentText(item.excerpt)
                .setStyle(NotificationCompat.BigTextStyle().bigText(item.excerpt))
                .setContentIntent(pending)
                .setAutoCancel(true)
                .build()
            manager.notify(item.id.toInt(), notification)
        }
    }

    companion object {
        const val CHANNEL_ID = "watch_inbox"
        const val EXTRA_BOARD_CODE = "watch_board_code"
        const val EXTRA_THREAD_ID = "watch_thread_id"
        const val EXTRA_POST_ID = "watch_post_id"
    }
}

data class WatchNavigationRequest(
    val boardCode: String,
    val threadId: Long,
    val postId: Long,
)
