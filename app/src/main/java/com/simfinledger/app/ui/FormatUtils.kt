package com.simfinledger.app.ui

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object FormatUtils {

    fun formatSectionDate(date: LocalDate, today: LocalDate = LocalDate.now()): String {
        return when (date) {
            today -> "Today"
            today.minusDays(1) -> "Yesterday"
            else -> date.format(DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.getDefault()))
        }
    }

    fun formatShortDate(epochSeconds: Long): String {
        if (epochSeconds <= 0L) return "Pending"
        return Instant.ofEpochSecond(epochSeconds)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
            .format(DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()))
    }

    fun formatDetailTimestamp(epochSeconds: Long?): String {
        if (epochSeconds == null || epochSeconds <= 0L) return "Not yet posted"
        return Instant.ofEpochSecond(epochSeconds)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("MMM d, yyyy 'at' h:mm a", Locale.getDefault()))
    }

    fun formatRelativeTime(epochMillis: Long?, nowMillis: Long = System.currentTimeMillis()): String {
        if (epochMillis == null || epochMillis <= 0L) return "Never synced"
        val diffSeconds = ((nowMillis - epochMillis) / 1000L).coerceAtLeast(0L)
        return when {
            diffSeconds < 60L -> "Updated just now"
            diffSeconds < 3600L -> {
                val mins = diffSeconds / 60L
                "Updated ${mins}m ago"
            }
            diffSeconds < 86_400L -> {
                val hours = diffSeconds / 3600L
                "Updated ${hours}h ago"
            }
            else -> {
                val days = diffSeconds / 86_400L
                "Updated ${days}d ago"
            }
        }
    }
}
