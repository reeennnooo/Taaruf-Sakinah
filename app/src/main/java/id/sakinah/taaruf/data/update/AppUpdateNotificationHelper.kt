package id.sakinah.taaruf.data.update

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import id.sakinah.taaruf.MainActivity
import id.sakinah.taaruf.R

/**
 * Menampilkan notifikasi sistem Android di bilah status saat pembaruan Sakinah tersedia,
 * sehingga pengguna langsung tahu dan cukup mengetuk notifikasi untuk update tanpa uninstall.
 */
object AppUpdateNotificationHelper {

    const val CHANNEL_ID = "sakinah_app_updates"
    const val NOTIFICATION_ID = 20261
    const val EXTRA_OPEN_UPDATE_DIALOG = "extra_open_update_dialog"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Pembaruan Aplikasi Sakinah",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifikasi saat versi terbaru aplikasi Sakinah tersedia untuk diperbarui tanpa uninstall."
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            manager?.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showUpdateAvailableNotification(context: Context, info: AppUpdateInfo) {
        ensureChannel(context)
        if (!hasNotificationPermission(context)) return

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_UPDATE_DIALOG, true)
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val shortNotes = info.releaseNotes.lineSequence()
            .map { it.trim() }
            .firstOrNull { it.isNotEmpty() }
            ?: "Ketuk untuk memperbarui langsung tanpa menghapus aplikasi atau data Anda."

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Pembaruan Sakinah v${info.versionName} Tersedia")
            .setContentText("Ketuk untuk update langsung tanpa uninstall.")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("Versi terbaru v${info.versionName} siap dipasang langsung tanpa menghapus aplikasi atau data Anda.\n\n$shortNotes")
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        }
    }
}
