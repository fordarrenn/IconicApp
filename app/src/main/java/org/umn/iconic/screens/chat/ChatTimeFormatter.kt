package org.umn.iconic.screens.chat

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

fun parseToDeviceInstant(raw: String?): Instant? {
    if (raw.isNullOrBlank()) return null
    val normalized = raw.trim().replace(" ", "T")
    return try {
        Instant.parse(normalized)
    } catch (_: Exception) {
        try {
            OffsetDateTime.parse(normalized).toInstant()
        } catch (_: Exception) {
            try {
                LocalDateTime.parse(normalized)
                    .atZone(ZoneId.systemDefault())
                    .toInstant()
            } catch (_: Exception) {
                null
            }
        }
    }
}

fun formatChatTime(dateString: String): String {
    val instant = parseToDeviceInstant(dateString) ?: return ""
    val formatter = DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())
        .withZone(ZoneId.systemDefault())
    return formatter.format(instant)
}

fun formatChatDate(dateString: String): String {
    val instant = parseToDeviceInstant(dateString) ?: return "Moments ago"
    val zoneId = ZoneId.systemDefault()
    val messageDate = instant.atZone(zoneId).toLocalDate()
    val today = LocalDate.now(zoneId)

    return if (messageDate == today) {
        "Today"
    } else {
        DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.getDefault())
            .withZone(zoneId)
            .format(instant)
    }
}