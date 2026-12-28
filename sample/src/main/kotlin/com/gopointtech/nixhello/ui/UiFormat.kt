package com.gopointtech.nixhello.ui

import java.time.Duration
import java.time.Instant

/** iOS-style duration: hours > 0 → "Xh Ym", else "Ym" (no seconds). */
fun formatDurationMinutes(seconds: Double): String {
    val total = seconds.toInt().coerceAtLeast(0)
    val hours = total / 3600
    val minutes = (total % 3600) / 60
    return if (hours > 0) "${hours}h ${minutes}m" else "${minutes}m"
}

/** iOS-style relative time for Last Event. */
fun formatRelativeTime(at: Instant, now: Instant = Instant.now()): String {
    val secs = Duration.between(at, now).seconds.coerceAtLeast(0)
    return when {
        secs < 5 -> "now"
        secs < 60 -> "$secs sec ago"
        secs < 3600 -> "${secs / 60} min ago"
        secs < 86_400 -> "${secs / 3600} hr ago"
        else -> "${secs / 86_400} days ago"
    }
}
