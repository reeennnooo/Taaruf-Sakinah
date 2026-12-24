package id.sakinah.taaruf.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.sakinah.taaruf.data.model.Gender
import id.sakinah.taaruf.data.model.PhotoAccess
import id.sakinah.taaruf.data.model.PhotoRequestItem
import id.sakinah.taaruf.data.model.PhotoRequestsData
import id.sakinah.taaruf.data.model.Profile
import id.sakinah.taaruf.ui.theme.SakinahGold
import id.sakinah.taaruf.ui.theme.SakinahGoldBorder
import id.sakinah.taaruf.ui.theme.SakinahGoldSoft
import id.sakinah.taaruf.ui.theme.SakinahRose
import id.sakinah.taaruf.ui.theme.SakinahRoseBorder
import id.sakinah.taaruf.ui.theme.SakinahRoseSoft
import id.sakinah.taaruf.ui.theme.SakinahSurface
import id.sakinah.taaruf.ui.theme.SakinahTeal
import id.sakinah.taaruf.ui.theme.SakinahTealDark
import id.sakinah.taaruf.ui.theme.SakinahTealSoft
import id.sakinah.taaruf.ui.theme.SakinahTextMuted
import id.sakinah.taaruf.ui.theme.SakinahTextPrimary
import id.sakinah.taaruf.ui.theme.SakinahTextSecondary

/**
 * Aksi izin melihat foto yang dibagikan ke seluruh layar melalui CompositionLocal,
 * sehingga tombol "Minta Izin Lihat Foto" dapat diletakkan di dekat foto mana pun.
 */
data class PhotoAccessActions(
    val onRequest: (Profile) -> Unit = {},
    val busyIds: Set<String> = emptySet()
)

val LocalPhotoAccessActions = staticCompositionLocalOf { PhotoAccessActions() }

/**
 * Gambar bayangan (siluet) pengganti foto sebelum pemilik foto memberi izin:
 * wanita berjilbab untuk profil Akhwat dan laki-laki berpeci untuk profil Ikhwan.
 */
@Composable
fun PhotoSilhouette(
    gender: Gender,
    modifier: Modifier = Modifier
) {
    val isFemale = gender == Gender.AKHWAT
    val backdrop = if (isFemale) {
        listOf(Color(0xFFFDE7F0), Color(0xFFF9C5DB))
    } else {
        listOf(Color(0xFFDDF4F0), Color(0xFFA9DDD5))
    }
    val shade = if (isFemale) Color(0xFF9D174D).copy(alpha = 0.58f) else Color(0xFF115E59).copy(alpha = 0.58f)
    val faceTone = Color.White.copy(alpha = 0.50f)

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawRect(brush = Brush.verticalGradient(backdrop))

        // Bahu
        drawOval(
            color = shade,
            topLeft = Offset(w * 0.04f, h * 0.70f),
            size = Size(w * 0.92f, h * 0.70f)
        )

        if (isFemale) {
            // Jilbab: lingkar kepala + kain menjuntai hingga dada
            val drape = Path().apply {
                moveTo(w * 0.22f, h * 0.40f)
                lineTo(w * 0.78f, h * 0.40f)
                quadraticTo(w * 0.90f, h * 0.64f, w * 0.96f, h * 0.84f)
                lineTo(w * 0.04f, h * 0.84f)
                quadraticTo(w * 0.10f, h * 0.64f, w * 0.22f, h * 0.40f)
                close()
            }
            drawPath(path = drape, color = shade)
            drawOval(
                color = shade,
                topLeft = Offset(w * 0.19f, h * 0.12f),
                size = Size(w * 0.62f, h * 0.55f)
            )
            // Wajah (bukaan jilbab)
            drawOval(
                color = faceTone,
                topLeft = Offset(w * 0.33f, h * 0.24f),
                size = Size(w * 0.34f, h * 0.34f)
            )
        } else {
            // Leher
            drawRect(
                color = shade,
                topLeft = Offset(w * 0.43f, h * 0.50f),
                size = Size(w * 0.14f, h * 0.22f)
            )
            // Kepala
            drawOval(
                color = shade,
                topLeft = Offset(w * 0.30f, h * 0.20f),
                size = Size(w * 0.40f, h * 0.40f)
            )
            // Peci
            drawRoundRect(
                color = shade.copy(alpha = 0.85f),
                topLeft = Offset(w * 0.31f, h * 0.14f),
                size = Size(w * 0.38f, h * 0.12f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.08f, w * 0.08f)
            )
            drawOval(
                color = faceTone,
                topLeft = Offset(w * 0.37f, h * 0.30f),
                size = Size(w * 0.26f, h * 0.26f)
            )
        }
    }
}

/**
 * Kontrol izin foto yang diletakkan di dekat foto calon pasangan:
 * tombol meminta izin, status menunggu, atau keterangan belum ada foto.
 */
@Composable
fun PhotoAccessControl(
    profile: Profile,
    modifier: Modifier = Modifier
) {
    if (profile.hasPhoto) return
    val actions = LocalPhotoAccessActions.current
    val busy = profile.id in actions.busyIds

    when {
        profile.isPhotoPending -> {
            Surface(
                modifier = modifier,
                shape = RoundedCornerShape(12.dp),
                color = SakinahGoldSoft,
                border = BorderStroke(1.dp, SakinahGoldBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.HourglassTop,
                        contentDescription = null,
                        tint = SakinahGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Menunggu persetujuan foto",
                        style = MaterialTheme.typography.labelMedium,
                        color = SakinahTextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        profile.canRequestPhoto -> {
            Column(
                modifier = modifier,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Button(
                    onClick = { actions.onRequest(profile) },
                    enabled = !busy,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SakinahTeal),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    if (busy) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.LockOpen,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (profile.photoAccess == PhotoAccess.DECLINED) "Ajukan Izin Lagi" else "Minta Izin Lihat Foto",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                Text(
                    text = if (profile.photoAccess == PhotoAccess.DECLINED) {
                        "Permohonan sebelumnya belum disetujui. Boleh diajukan kembali dengan sopan."
                    } else {
                        "Foto baru terlihat setelah beliau mengizinkan."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = SakinahTextMuted
                )
            }
        }

        else -> {
            Row(
                modifier = modifier,
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PhotoCamera,
                    contentDescription = null,
                    tint = SakinahTextMuted,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "Belum mengunggah foto",
                    style = MaterialTheme.typography.labelSmall,
                    color = SakinahTextMuted
                )
            }
        }
    }
}

/** Laci notifikasi: permohonan izin foto masuk (untuk disetujui/ditolak) dan permohonan saya. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoRequestsBottomSheet(
    data: PhotoRequestsData,
    busyIds: Set<String>,
    onRespond: (PhotoRequestItem, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SakinahSurface
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = SakinahRose,
                        modifier = Modifier.size(24.dp)
                    )
                    Column {
                        Text(
                            text = "Notifikasi Izin Foto",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = SakinahTextPrimary
                        )
                        Text(
                            text = "Anda berhak menentukan siapa yang boleh melihat foto Anda.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SakinahTextSecondary
                        )
                    }
                }
            }

            item {
                Text(
                    text = "Permohonan Masuk (${data.incoming.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = SakinahRose
                )
            }
            if (data.incoming.isEmpty()) {
                item {
                    Text(
                        text = "Belum ada yang memohon izin melihat foto Anda.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SakinahTextMuted
                    )
                }
            } else {
                items(data.incoming, key = { "in-${it.id}" }) { item ->
                    IncomingPhotoRequestCard(
                        item = item,
                        busy = item.id in busyIds,
                        onRespond = onRespond
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Permohonan Saya (${data.outgoing.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = SakinahTealDark
                )
            }
            if (data.outgoing.isEmpty()) {
                item {
                    Text(
                        text = "Anda belum memohon izin melihat foto siapa pun.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SakinahTextMuted
                    )
                }
            } else {
                items(data.outgoing, key = { "out-${it.id}" }) { item ->
                    OutgoingPhotoRequestRow(item)
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun PeerSilhouetteBadge(peerGender: String) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
    ) {
        PhotoSilhouette(
            gender = Gender.fromDb(peerGender),
            modifier = Modifier.size(48.dp)
        )
    }
}

@Composable
private fun IncomingPhotoRequestCard(
    item: PhotoRequestItem,
    busy: Boolean,
    onRespond: (PhotoRequestItem, Boolean) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (item.status == "pending") SakinahRoseSoft else SakinahSurface,
        border = BorderStroke(1.dp, SakinahRoseBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PeerSilhouetteBadge(item.peerGender)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.peerName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = SakinahTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            if (item.peerAge > 0) append("${item.peerAge} th")
                            if (item.peerCity.isNotBlank()) {
                                if (isNotEmpty()) append(" • ")
                                append(item.peerCity)
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = SakinahTextSecondary
                    )
                    Text(
                        text = when (item.status) {
                            "approved" -> "Telah Anda izinkan melihat foto"
                            "declined" -> "Permohonan Anda tolak"
                            else -> "Memohon izin melihat foto Anda"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (item.status == "approved") SakinahTealDark else SakinahTextSecondary
                    )
                }
            }

            when (item.status) {
                "pending" -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onRespond(item, true) },
                        enabled = !busy,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SakinahTeal),
                        modifier = Modifier.weight(1f)
                    ) {
                        if (busy) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Text("Izinkan")
                        }
                    }
                    OutlinedButton(
                        onClick = { onRespond(item, false) },
                        enabled = !busy,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Tolak")
                    }
                }

                "approved" -> TextButton(
                    onClick = { onRespond(item, false) },
                    enabled = !busy
                ) {
                    Text("Cabut Izin", color = SakinahRose)
                }

                else -> TextButton(
                    onClick = { onRespond(item, true) },
                    enabled = !busy
                ) {
                    Text("Izinkan Sekarang", color = SakinahTealDark)
                }
            }
        }
    }
}

@Composable
private fun OutgoingPhotoRequestRow(item: PhotoRequestItem) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SakinahSurface,
        border = BorderStroke(1.dp, SakinahRoseBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PeerSilhouetteBadge(item.peerGender)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.peerName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = SakinahTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = when (item.status) {
                        "approved" -> "Diizinkan — foto kini dapat Anda lihat"
                        "declined" -> "Belum disetujui"
                        else -> "Menunggu persetujuan"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = SakinahTextSecondary
                )
            }
            Icon(
                imageVector = if (item.status == "approved") Icons.Rounded.CheckCircle else Icons.Rounded.HourglassTop,
                contentDescription = null,
                tint = when (item.status) {
                    "approved" -> SakinahTeal
                    "declined" -> SakinahTextMuted
                    else -> SakinahGold
                },
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

/** Keterangan singkat pada bingkai siluet. */
@Composable
fun SilhouetteCaption(
    text: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = Color.Black.copy(alpha = 0.45f)
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}
