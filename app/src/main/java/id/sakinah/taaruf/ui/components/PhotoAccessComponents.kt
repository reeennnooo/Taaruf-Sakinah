package id.sakinah.taaruf.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.sakinah.taaruf.R
import id.sakinah.taaruf.data.model.ActivityEventType
import id.sakinah.taaruf.data.model.ActivityNotificationItem
import id.sakinah.taaruf.data.model.Gender
import id.sakinah.taaruf.data.model.PhotoAccess
import id.sakinah.taaruf.data.model.PhotoRequestItem
import id.sakinah.taaruf.data.model.PhotoRequestsData
import id.sakinah.taaruf.data.model.Profile
import id.sakinah.taaruf.domain.ActivityStatusFormatter
import id.sakinah.taaruf.ui.theme.LocalFloralTheme
import id.sakinah.taaruf.ui.theme.SakinahGold
import id.sakinah.taaruf.ui.theme.SakinahGoldBorder
import id.sakinah.taaruf.ui.theme.SakinahGoldSoft
import id.sakinah.taaruf.ui.theme.SakinahRose
import id.sakinah.taaruf.ui.theme.SakinahRoseBorder
import id.sakinah.taaruf.ui.theme.SakinahRoseDark
import id.sakinah.taaruf.ui.theme.SakinahRoseSoft
import id.sakinah.taaruf.ui.theme.SakinahSurface
import id.sakinah.taaruf.ui.theme.SakinahTeal
import id.sakinah.taaruf.ui.theme.SakinahTealDark
import id.sakinah.taaruf.ui.theme.SakinahTealSoft
import id.sakinah.taaruf.ui.theme.SakinahTextMuted
import id.sakinah.taaruf.ui.theme.SakinahTextPrimary
import id.sakinah.taaruf.ui.theme.SakinahTextSecondary

/**
 * Aksi izin melihat foto & nama asli yang dibagikan ke seluruh layar melalui CompositionLocal,
 * sehingga tombol "Minta Izin Lihat Foto & Nama" dapat diletakkan di dekat foto mana pun.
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
        listOf(Color(0xFFFDE7F0), Color(0xFFF7C6DA))
    } else {
        listOf(Color(0xFFE4E9EF), Color(0xFFC9D2DC))
    }

    Box(
        modifier = modifier.background(Brush.verticalGradient(backdrop)),
        contentAlignment = Alignment.BottomCenter
    ) {
        Image(
            painter = painterResource(
                id = if (isFemale) R.drawable.silhouette_woman else R.drawable.silhouette_man
            ),
            contentDescription = if (isFemale) "Bayangan wanita berjilbab" else "Bayangan laki-laki",
            contentScale = ContentScale.Fit,
            alignment = Alignment.BottomCenter,
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 8.dp, start = 6.dp, end = 6.dp),
            alpha = 0.92f
        )
    }
}

/**
 * Kontrol izin foto & nama asli yang diletakkan di dekat foto calon pasangan:
 * tombol meminta izin, status menunggu, atau keterangan bila sudah diizinkan namun belum unggah foto.
 */
@Composable
fun PhotoAccessControl(
    profile: Profile,
    modifier: Modifier = Modifier
) {
    if (profile.isIdentityRevealed && profile.hasPhoto) return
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
                        text = "Menunggu izin foto & nama asli",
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
                        text = if (profile.photoAccess == PhotoAccess.DECLINED) {
                            "Ajukan Izin Lagi"
                        } else {
                            "Minta Izin Lihat Foto & Nama"
                        },
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                Text(
                    text = if (profile.photoAccess == PhotoAccess.DECLINED) {
                        "Permohonan sebelumnya belum disetujui. Boleh diajukan kembali dengan sopan."
                    } else {
                        "Foto & nama asli baru terlihat setelah beliau mengizinkan."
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
                    text = "Nama asli diizinkan • belum mengunggah foto",
                    style = MaterialTheme.typography.labelSmall,
                    color = SakinahTextMuted
                )
            }
        }
    }
}

/**
 * Pusat Notifikasi Peserta:
 * 1) Aktivitas (biodata dilihat, disukai, cocok, pesan baru, nadzor, izin foto & nama)
 * 2) Permohonan Izin Lihat Foto & Nama Asli (masuk untuk disetujui/ditolak & keluar).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoRequestsBottomSheet(
    data: PhotoRequestsData,
    notifications: List<ActivityNotificationItem>,
    busyIds: Set<String>,
    onRespond: (PhotoRequestItem, Boolean) -> Unit,
    onMarkNotificationRead: (String) -> Unit,
    onMarkAllRead: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val unreadCount = notifications.count { !it.isRead }
    val pendingPhotoCount = data.pendingIncoming.size
    var selectedTab by remember {
        mutableIntStateOf(if (pendingPhotoCount > 0 && unreadCount == 0) 1 else 0)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = LocalFloralTheme.current.bgTop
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
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = SakinahRose,
                            modifier = Modifier.size(24.dp)
                        )
                        Column {
                            Text(
                                text = "Pusat Notifikasi",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = SakinahTextPrimary
                            )
                            Text(
                                text = "Aktivitas peserta & izin melihat foto & nama asli",
                                style = MaterialTheme.typography.bodySmall,
                                color = SakinahTextSecondary
                            )
                        }
                    }
                    if (selectedTab == 0 && unreadCount > 0) {
                        TextButton(onClick = onMarkAllRead) {
                            Icon(
                                imageVector = Icons.Rounded.DoneAll,
                                contentDescription = null,
                                tint = SakinahTeal,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Baca Semua", color = SakinahTeal, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        label = {
                            Text(
                                if (unreadCount > 0) "Aktivitas ($unreadCount baru)" else "Aktivitas (${notifications.size})",
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SakinahRoseSoft,
                            selectedLabelColor = SakinahRoseDark
                        )
                    )
                    FilterChip(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        label = {
                            Text(
                                if (pendingPhotoCount > 0) "Izin Foto & Nama ($pendingPhotoCount)" else "Izin Foto & Nama",
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SakinahTealSoft,
                            selectedLabelColor = SakinahTealDark
                        )
                    )
                }
            }

            if (selectedTab == 0) {
                if (notifications.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = SakinahRoseSoft.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, SakinahRoseBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Belum ada notifikasi aktivitas. Anda akan langsung diberi tahu setiap kali ada peserta lain melihat biodata, menyukai profil, mengirim pesan, atau meminta izin foto & nama asli.",
                                modifier = Modifier.padding(14.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = SakinahTextSecondary
                            )
                        }
                    }
                } else {
                    items(notifications, key = { "act-${it.id}" }) { item ->
                        ActivityNotificationCard(
                            item = item,
                            onClick = {
                                if (!item.isRead) onMarkNotificationRead(item.id)
                                if (item.eventType == ActivityEventType.PHOTO_REQUEST) {
                                    selectedTab = 1
                                }
                            }
                        )
                    }
                }
            } else {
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
                            text = "Belum ada yang memohon izin melihat foto & nama asli Anda.",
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
                            text = "Anda belum memohon izin melihat foto & nama asli siapa pun.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SakinahTextMuted
                        )
                    }
                } else {
                    items(data.outgoing, key = { "out-${it.id}" }) { item ->
                        OutgoingPhotoRequestRow(item)
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun ActivityNotificationCard(
    item: ActivityNotificationItem,
    onClick: () -> Unit
) {
    val (icon, iconTint, iconBg) = when (item.eventType) {
        ActivityEventType.BIODATA_VIEW -> Triple(Icons.Rounded.Visibility, SakinahTealDark, SakinahTealSoft)
        ActivityEventType.LIKE, ActivityEventType.MUTUAL_MATCH -> Triple(Icons.Rounded.Favorite, SakinahRose, SakinahRoseSoft)
        ActivityEventType.CHAT_MESSAGE -> Triple(Icons.AutoMirrored.Rounded.Chat, SakinahTeal, SakinahTealSoft)
        ActivityEventType.NADZOR_UPDATE -> Triple(Icons.Rounded.CalendarMonth, SakinahGold, SakinahGoldSoft)
        else -> Triple(Icons.Rounded.LockOpen, SakinahRoseDark, SakinahRoseSoft)
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (!item.isRead) SakinahRoseSoft.copy(alpha = 0.65f) else SakinahSurface,
        border = BorderStroke(1.dp, if (!item.isRead) SakinahRose.copy(alpha = 0.45f) else SakinahRoseBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.title.ifBlank { "Aktivitas Ta'aruf" },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (!item.isRead) FontWeight.Bold else FontWeight.SemiBold,
                        color = SakinahTextPrimary,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!item.isRead) {
                        Box(
                            modifier = Modifier
                                .padding(start = 6.dp)
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(SakinahRose)
                        )
                    }
                }
                Text(
                    text = item.body,
                    style = MaterialTheme.typography.bodySmall,
                    color = SakinahTextSecondary
                )
                if (item.createdAt.isNotBlank()) {
                    Text(
                        text = ActivityStatusFormatter.formatDateTime(item.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = SakinahTextMuted
                    )
                }
            }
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
                            "approved" -> "Telah Anda izinkan melihat foto & nama asli"
                            "declined" -> "Permohonan Anda tolak"
                            else -> "Memohon izin melihat foto & nama asli Anda"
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
                            Text("Izinkan Foto & Nama")
                        }
                    }
                    OutlinedButton(
                        onClick = { onRespond(item, false) },
                        enabled = !busy,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(0.65f)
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
                        "approved" -> "Diizinkan — foto & nama asli kini dapat dilihat"
                        "declined" -> "Belum disetujui"
                        else -> "Menunggu persetujuan foto & nama asli"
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
