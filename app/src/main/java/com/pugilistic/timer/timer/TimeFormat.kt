package com.pugilistic.timer.timer

/** Formats an exact number of seconds as `M:SS` (or `H:MM:SS` past an hour). */
fun formatDuration(totalSeconds: Long): String {
    val safeSeconds = totalSeconds.coerceAtLeast(0L)
    val hours = safeSeconds / 3600L
    val minutes = (safeSeconds % 3600L) / 60L
    val seconds = safeSeconds % 60L
    return if (hours > 0L) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%d:%02d".format(minutes, seconds)
    }
}

/** Formats a configured duration given in whole seconds. */
fun formatDuration(seconds: Int): String = formatDuration(seconds.toLong())

/**
 * Formats a countdown. Partial seconds round up, so a timer never displays
 * 0:00 while any time remains and starts at the full configured duration.
 */
fun formatRemaining(remainingMillis: Long): String {
    val safeMillis = remainingMillis.coerceAtLeast(0L)
    val totalSeconds = (safeMillis + 999L) / 1000L
    return formatDuration(totalSeconds)
}
