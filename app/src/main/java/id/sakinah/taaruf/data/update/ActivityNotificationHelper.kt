package id.sakinah.taaruf.data.update

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import id.sakinah.taaruf.MainActivity
import id.sakinah.taaruf.R
import id.sakinah.taaruf.data.model.ActivityNotificationItem

/**
 * Notifikasi sistem HP Android untuk seluruh aktivitas peserta:
 * biodata dilihat, disukai, saling cocok, pesan obrolan baru, permohonan izin foto & nama, dan Nadzor.
 * Menyimpan ID yang sudah pernah ditampilkan agar tidak ganda antara foreground & background JobService.
 */
object ActivityNotificationHelper {

    const val CHANNEL_ID = "sakinah_activity"
    const val EXTRA_OPEN_NOTIFICATIONS = "extra_open_notifications"

    private const val PREFS_NAME = "sakinah_activity_notif_prefs"
    private const val KEY_NOTIFIED_IDS = "notified_ids_csv"
    private const val MAX_STORED_IDS = 200
    private const val NOTIF_ID_BASE = 41_000

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Aktivitas & Ta'aruf Sakinah",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Pemberitahuan saat biodata dilihat, disukai, cocok, pesan baru, atau permintaan izin foto & nama."
                enableVibration(true)
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            manager?.createNotificationChannel(channel)
        }
    }

    /**
     * Menampilkan notifikasi HP untuk item yang belum dibaca dan belum pernah diberitahukan sebelumnya.
     */
    fun notifyIfNew(context: Context, items: List<ActivityNotificationItem>) {
        if (items.isEmpty()) return
        ensureChannel(context)

        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val existingList = prefs.getString(KEY_NOTIFIED_IDS, "")
            .orEmpty()
            .split(",")
            .filter { it.isNotBlank() }
        val notifiedSet = existingList.toMutableSet()

        val fresh = items.filter { !it.isRead && it.id.isNotBlank() && it.id !in notifiedSet }
        if (fresh.isEmpty()) return

        if (AppUpdateNotificationHelper.hasNotificationPermission(context)) {
            if (fresh.size <= 3) {
                fresh.forEach { item ->
                    val notifId = NOTIF_ID_BASE + (item.id.hashCode() and 0x0FFF)
                    showSingle(
                        context = context,
                        notificationId = notifId,
                        title = item.title.ifBlank { "Aktivitas Baru di Sakinah" },
                        body = item.body.ifBlank { "Buka aplikasi Sakinah untuk melihat detailnya." }
                    )
                }
            } else {
                val first = fresh.first()
                showSingle(
                    context = context,
                    notificationId = NOTIF_ID_BASE + 999,
                    title = "${fresh.size} Aktivitas Baru di Sakinah",
                    body = "${first.title}: ${first.body}"
                )
            }
        }

        // Catat seluruh ID baru agar tidak muncul ulang pada siklus polling berikutnya
        val updated = (fresh.map { it.id } + existingList).distinct().take(MAX_STORED_IDS)
        prefs.edit().putString(KEY_NOTIFIED_IDS, updated.joinToString(",")).apply()
    }

    fun clearHistory(context: Context) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_NOTIFIED_IDS)
            .apply()
    }

    private fun showSingle(context: Context, notificationId: Int, title: String, body: String) {
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_NOTIFICATIONS, true)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }
}
