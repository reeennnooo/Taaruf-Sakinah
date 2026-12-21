package id.sakinah.taaruf.domain

import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import java.text.NumberFormat
import java.util.Locale

data class ActivityStatus(
    val label: String,
    val isRecentlyActive: Boolean
)

/**
 * Memformat stempel waktu ISO-8601 `last_active_at` menjadi label ramah:
 * - <= 2 menit: "Baru saja aktif" (titik hijau)
 * - 3–15 menit: "Aktif X menit lalu" (titik hijau)
 * - 16–59 menit: "Terakhir dilihat X menit lalu"
 * - 1–23 jam: "Terakhir dilihat X jam lalu"
 * - >= 1 hari: "Terakhir dilihat X hari lalu"
 */
object ActivityStatusFormatter {

    fun format(isoTimestamp: String, now: Instant = Clock.System.now()): ActivityStatus {
        val instant = parseInstantOrNull(isoTimestamp)
            ?: return ActivityStatus("Terakhir dilihat beberapa waktu lalu", isRecentlyActive = false)

        val diffSeconds = (now - instant).inWholeSeconds.coerceAtLeast(0)
        val diffMinutes = diffSeconds / 60
        val diffHours = diffMinutes / 60
        val diffDays = diffHours / 24

        return when {
            diffMinutes <= 2 -> ActivityStatus(
                label = "Baru saja aktif",
                isRecentlyActive = true
            )
            diffMinutes <= 15 -> ActivityStatus(
                label = "Aktif $diffMinutes menit lalu",
                isRecentlyActive = true
            )
            diffMinutes < 60 -> ActivityStatus(
                label = "Terakhir dilihat $diffMinutes menit lalu",
                isRecentlyActive = false
            )
            diffHours < 24 -> ActivityStatus(
                label = "Terakhir dilihat $diffHours jam lalu",
                isRecentlyActive = false
            )
            else -> ActivityStatus(
                label = "Terakhir dilihat $diffDays hari lalu",
                isRecentlyActive = false
            )
        }
    }

    fun parseEpochMillis(isoTimestamp: String): Long {
        return parseInstantOrNull(isoTimestamp)?.toEpochMilliseconds() ?: 0L
    }

    fun formatShortTime(isoTimestamp: String): String {
        val instant = parseInstantOrNull(isoTimestamp) ?: return ""
        val millis = instant.toEpochMilliseconds()
        val sdf = java.text.SimpleDateFormat("HH:mm", Locale("id", "ID"))
        return sdf.format(java.util.Date(millis))
    }

    fun formatDateTime(isoTimestamp: String): String {
        val instant = parseInstantOrNull(isoTimestamp) ?: return "-"
        val millis = instant.toEpochMilliseconds()
        val sdf = java.text.SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID"))
        return sdf.format(java.util.Date(millis))
    }

    fun formatRupiah(amount: Int): String {
        val formatter = NumberFormat.getNumberInstance(Locale("id", "ID"))
        return "Rp ${formatter.format(amount)}"
    }

    private fun parseInstantOrNull(raw: String): Instant? {
        if (raw.isBlank()) return null
        return runCatching { Instant.parse(raw) }.getOrNull()
            ?: runCatching {
                // Handle PostgreSQL offset format seperti "+00:00" atau spasi pemisah
                Instant.parse(raw.trim().replace(" ", "T"))
            }.getOrNull()
    }
}
