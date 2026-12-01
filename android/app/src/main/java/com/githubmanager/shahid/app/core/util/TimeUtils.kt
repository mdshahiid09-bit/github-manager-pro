package com.githubmanager.shahid.app.core.util

import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object TimeUtils {
    private val istZone: ZoneId = ZoneId.of("Asia/Kolkata")
    private val istFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a 'IST'", Locale.ENGLISH).withZone(istZone)

    fun parseInstant(isoString: String?): Instant? {
        if (isoString.isNullOrBlank()) return null
        return runCatching { Instant.parse(isoString) }.getOrNull()
    }

    fun formatRelative(isoString: String?, now: Instant = Instant.now()): String {
        val instant = parseInstant(isoString) ?: return "Unknown"
        return formatRelative(instant, now)
    }

    fun formatRelative(instant: Instant, now: Instant = Instant.now()): String {
        val diff = Duration.between(instant, now)
        val seconds = diff.seconds.coerceAtLeast(0L)
        return when {
            seconds < 45 -> "Just now"
            seconds < 90 -> "1 min ago"
            seconds < 3600 -> "${seconds / 60} min ago"
            seconds < 5400 -> "1 hr ago"
            seconds < 86400 -> "${seconds / 3600} hr ago"
            seconds < 172800 -> "1 day ago"
            seconds < 2592000 -> "${seconds / 86400} days ago"
            seconds < 31536000 -> "${seconds / 2592000} mo ago"
            else -> "${seconds / 31536000} yr ago"
        }
    }

    fun formatIstDateTime(isoString: String?): String {
        val instant = parseInstant(isoString) ?: return "Unknown time"
        return istFormatter.format(instant)
    }

    fun formatIstDateTime(epochMillis: Long): String =
        istFormatter.format(Instant.ofEpochMilli(epochMillis))
}
