package com.kenalan.app.util

import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object TimeUtils {
    private const val MINUTE_MS = 60_000L
    private const val HOUR_MS = 60L * MINUTE_MS
    private const val DAY_MS = 24L * HOUR_MS

    const val STAMP_LIFETIME_MS = DAY_MS
    const val STAMP_HISTORY_MS = 30L * DAY_MS

    private val shortDateFormatter = DateTimeFormatter.ofPattern(
        "d MMM",
        Locale.forLanguageTag("id-ID")
    )

    fun parseIsoToMillis(iso: String?): Long? {
        if (iso.isNullOrBlank()) return null
        return runCatching { Instant.parse(iso).toEpochMilli() }
            .recoverCatching { OffsetDateTime.parse(iso).toInstant().toEpochMilli() }
            .getOrNull()
    }

    fun isoSince(windowMs: Long = STAMP_LIFETIME_MS): String {
        return Instant.ofEpochMilli(System.currentTimeMillis() - windowMs).toString()
    }

    fun timeAgo(iso: String?): String {
        val ts = parseIsoToMillis(iso) ?: return ""
        val diff = (System.currentTimeMillis() - ts).coerceAtLeast(0L)
        return when {
            diff < MINUTE_MS -> "baru aja"
            diff < HOUR_MS -> "${diff / MINUTE_MS} menit lalu"
            diff < DAY_MS -> "${diff / HOUR_MS} jam lalu"
            else -> "${diff / DAY_MS} hari lalu"
        }
    }

    fun expiresIn(iso: String?, lifetimeMs: Long = STAMP_LIFETIME_MS): String {
        val ts = parseIsoToMillis(iso) ?: return ""
        val remaining = (ts + lifetimeMs) - System.currentTimeMillis()
        if (remaining <= 0L) return "sudah hangus"
        val hours = remaining / HOUR_MS
        val minutes = (remaining % HOUR_MS) / MINUTE_MS
        return if (hours > 0L) "${hours}j ${minutes}m" else "${minutes}m"
    }

    fun isFresh(iso: String?, lifetimeMs: Long = STAMP_LIFETIME_MS): Boolean {
        val ts = parseIsoToMillis(iso) ?: return false
        return (System.currentTimeMillis() - ts) < lifetimeMs
    }

    fun isWithin(iso: String?, windowMs: Long = STAMP_HISTORY_MS): Boolean {
        val ts = parseIsoToMillis(iso) ?: return false
        return (System.currentTimeMillis() - ts) < windowMs
    }

    fun shortDate(iso: String?): String {
        val ts = parseIsoToMillis(iso) ?: return ""
        val zoned = Instant.ofEpochMilli(ts).atZone(ZoneId.systemDefault())
        return zoned.format(shortDateFormatter)
    }
}
