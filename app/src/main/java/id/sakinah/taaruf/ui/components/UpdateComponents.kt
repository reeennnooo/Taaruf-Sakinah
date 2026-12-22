package id.sakinah.taaruf.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.sakinah.taaruf.BuildConfig
import id.sakinah.taaruf.data.update.AppUpdateInfo
import id.sakinah.taaruf.ui.theme.DangerRed
import id.sakinah.taaruf.ui.theme.DangerRedSoft
import id.sakinah.taaruf.ui.theme.SakinahBackground
import id.sakinah.taaruf.ui.theme.SakinahRose
import id.sakinah.taaruf.ui.theme.SakinahRoseDark
import id.sakinah.taaruf.ui.theme.SakinahRoseSoft
import id.sakinah.taaruf.ui.theme.SakinahSurface
import id.sakinah.taaruf.ui.theme.SakinahTeal
import id.sakinah.taaruf.ui.theme.SakinahTealDark
import id.sakinah.taaruf.ui.theme.SakinahTealSoft
import id.sakinah.taaruf.ui.theme.SakinahTextPrimary
import id.sakinah.taaruf.ui.theme.SakinahTextSecondary
import id.sakinah.taaruf.ui.theme.WarningAmber
import id.sakinah.taaruf.ui.theme.WarningAmberSoft

/**
 * Banner notifikasi pembaruan di dalam aplikasi agar pengguna langsung mengetahui
 * saat versi terbaru Sakinah siap dipasang tanpa uninstall.
 */
@Composable
fun UpdateAvailableBanner(
    info: AppUpdateInfo,
    isDownloading: Boolean,
    downloadProgress: Int,
    onUpdateClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp),
        shape = RoundedCornerShape(14.dp),
        color = SakinahRoseSoft,
        border = BorderStroke(1.dp, SakinahRose.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.SystemUpdate,
                contentDescription = null,
                tint = SakinahRose,
                modifier = Modifier.size(24.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Pembaruan Sakinah v${info.versionName} Tersedia",
                    style = MaterialTheme.typography.titleSmall,
                    color = SakinahRoseDark,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (isDownloading) {
                        "Mengunduh pembaruan... $downloadProgress%"
                    } else {
                        "Update langsung tanpa uninstall & data tetap aman"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = SakinahTextSecondary
                )
            }
            Button(
                onClick = onUpdateClick,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SakinahRose),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = if (isDownloading) "$downloadProgress%" else "Perbarui",
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}

@Composable
fun AppUpdateDialog(
    info: AppUpdateInfo,
    isDownloading: Boolean,
    downloadProgress: Int,
    hasDownloadedApk: Boolean,
    needsInstallPermission: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onStartDownloadAndInstall: () -> Unit,
    onInstallDownloadedApk: () -> Unit,
    onOpenInstallPermissionSettings: () -> Unit,
    onOpenInBrowser: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!info.mandatory && !isDownloading) onDismiss() },
        containerColor = SakinahSurface,
        shape = RoundedCornerShape(20.dp),
        icon = {
            Icon(
                imageVector = Icons.Rounded.SystemUpdate,
                contentDescription = null,
                tint = SakinahRose,
                modifier = Modifier.size(34.dp)
            )
        },
        title = {
            Text(
                text = "Pembaruan Aplikasi Tersedia",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = SakinahTealSoft
                ) {
                    Text(
                        text = "v${BuildConfig.VERSION_NAME} → v${info.versionName}",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = SakinahTealDark,
                        fontWeight = FontWeight.Bold
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SakinahBackground
                ) {
                    Text(
                        text = "Pembaruan akan dipasang langsung di atas aplikasi Sakinah tanpa perlu uninstall dan tanpa menghapus sesi masuk maupun data Anda.",
                        modifier = Modifier.padding(10.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = SakinahTextPrimary
                    )
                }

                if (info.releaseNotes.isNotBlank()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Catatan Pembaruan:",
                            style = MaterialTheme.typography.labelLarge,
                            color = SakinahTextPrimary
                        )
                        Text(
                            text = info.releaseNotes,
                            style = MaterialTheme.typography.bodySmall,
                            color = SakinahTextSecondary
                        )
                    }
                }

                if (isDownloading) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        LinearProgressIndicator(
                            progress = { (downloadProgress.coerceIn(0, 100)) / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp),
                            color = SakinahRose,
                            trackColor = SakinahRoseSoft
                        )
                        Text(
                            text = "Mengunduh APK pembaruan... $downloadProgress%",
                            style = MaterialTheme.typography.labelMedium,
                            color = SakinahRoseDark
                        )
                    }
                }

                if (needsInstallPermission) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = WarningAmberSoft,
                        border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.4f))
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Security,
                                    contentDescription = null,
                                    tint = WarningAmber,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Izin Pemasangan Diperlukan (1 Kali)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFF92400E),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "Aktifkan \"Izinkan dari sumber ini\" untuk Sakinah agar pembaruan otomatis dapat langsung dipasang.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF92400E)
                            )
                            OutlinedButton(
                                onClick = onOpenInstallPermissionSettings,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, WarningAmber),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Buka Pengaturan Izin", color = Color(0xFF92400E))
                            }
                        }
                    }
                }

                if (!errorMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = DangerRedSoft
                    ) {
                        Text(
                            text = errorMessage,
                            modifier = Modifier.padding(10.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = DangerRed
                        )
                    }
                }

                if (!isDownloading) {
                    TextButton(
                        onClick = onOpenInBrowser,
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text(
                            text = "Atau unduh APK langsung lewat browser",
                            style = MaterialTheme.typography.labelMedium,
                            color = SakinahTeal
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (hasDownloadedApk) onInstallDownloadedApk() else onStartDownloadAndInstall()
                },
                enabled = !isDownloading,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SakinahRose)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = when {
                        isDownloading -> "Mengunduh..."
                        hasDownloadedApk -> "Pasang Sekarang"
                        else -> "Unduh & Pasang"
                    }
                )
            }
        },
        dismissButton = {
            if (!info.mandatory && !isDownloading) {
                TextButton(onClick = onDismiss) {
                    Text("Nanti Saja")
                }
            }
        }
    )
}
