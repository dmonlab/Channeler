package com.dmonlab.channeler.ui.components

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Human-readable file size (for example `1.4 MB`). */
fun formatFileSize(bytes: Long?): String? {
    if (bytes == null || bytes < 0L) return null
    return when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
        else -> String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0))
    }
}

private val timestampFormat = ThreadLocal.withInitial {
    SimpleDateFormat("MM/dd/yy(E)HH:mm:ss", Locale.US)
}

private val dateTimeFormat = ThreadLocal.withInitial {
    SimpleDateFormat("MM/dd/yy HH:mm", Locale.US)
}

/** Fallback timestamp formatting when the API's `now` string is absent. */
fun formatTimestamp(epochSeconds: Long): String {
    if (epochSeconds <= 0L) return ""
    return timestampFormat.get()!!.format(Date(epochSeconds * 1000L))
}

/** Local date/time formatting for archive sync timestamps in milliseconds. */
fun formatDateTime(epochMillis: Long): String {
    if (epochMillis <= 0L) return ""
    return dateTimeFormat.get()!!.format(Date(epochMillis))
}

/** Media playback clock formatting (`0:00`, `1:05`, `1:02:03`). */
fun formatDuration(millis: Long): String {
    if (millis <= 0L) return "0:00"
    val totalSeconds = millis / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%d:%02d", minutes, seconds)
    }
}
