package id.sakinah.taaruf.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.sakinah.taaruf.data.model.Gender
import id.sakinah.taaruf.data.model.MatchSummary
import id.sakinah.taaruf.data.model.Profile
import id.sakinah.taaruf.ui.components.LastActiveStatusRow
import id.sakinah.taaruf.ui.components.PhotoAccessControl
import id.sakinah.taaruf.ui.components.PhotoPreviewDialog
import id.sakinah.taaruf.ui.components.ProfileAvatarCircle
import id.sakinah.taaruf.ui.components.SakinahCard
import id.sakinah.taaruf.ui.components.VerifiedBadge
import id.sakinah.taaruf.ui.state.SakinahUiState
import id.sakinah.taaruf.ui.theme.DangerRed
import id.sakinah.taaruf.ui.theme.SakinahBackground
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
import id.sakinah.taaruf.ui.theme.SakinahTextSecondary

@Composable
fun MatchesScreen(
    state: SakinahUiState,
    onRefresh: () -> Unit,
    onOpenChat: (Profile, Boolean) -> Unit,
    onViewBiodata: (Profile, Boolean) -> Unit,
    onOpenPrivateNotes: (MatchSummary) -> Unit,
    onCancelMatch: (String) -> Unit
) {
    var cancelTarget by remember { mutableStateOf<MatchSummary?>(null) }
    val isCurrentUserIkhwan = state.currentUser?.genderEnum == Gender.IKHWAN

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SakinahBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Daftar Ta'aruf & Cocok",
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = "Kelola obrolan, foto calon, nadzor wali, dan catatan istikharah Anda",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            IconButton(onClick = onRefresh) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Segarkan daftar", tint = SakinahRose)
            }
        }

        if (state.isMatchesLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = SakinahRose)
            }
        } else {
            // Bagian 1: Saling Cocok
            SectionHeader(
                title = "Saling Cocok",
                count = state.mutualMatches.size,
                accentColor = SakinahRose,
                icon = Icons.Rounded.Favorite
            )

            if (state.mutualMatches.isEmpty()) {
                SakinahCard {
                    Text(
                        text = "Belum ada pasangan yang saling cocok saat ini. Mulai pilih calon di tab Jelajahi dan berdoa agar Allah mudahkan jodoh terbaik.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SakinahTextMuted
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    state.mutualMatches.forEach { match ->
                        MatchItemCard(
                            match = match,
                            showIkhwanNadzorHint = isCurrentUserIkhwan && match.isMutual,
                            onOpenChat = { onOpenChat(match.profile, true) },
                            onViewBiodata = { onViewBiodata(match.profile, true) },
                            onOpenNotes = { onOpenPrivateNotes(match) },
                            onCancelClick = { cancelTarget = match }
                        )
                    }
                }
            }

            // Bagian 2: Pilihan yang Disukai (Menunggu Balasan) — tetap bisa mulai obrolan!
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                SectionHeader(
                    title = "Pilihan Disukai (Menunggu Balasan)",
                    count = state.pendingMatches.size,
                    accentColor = SakinahTeal,
                    icon = Icons.Rounded.HourglassTop
                )
                Text(
                    text = "Anda dapat langsung memulai obrolan pada pilihan yang disukai sesuai kuota paket aktif.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SakinahTextSecondary
                )
            }

            if (state.pendingMatches.isEmpty()) {
                SakinahCard {
                    Text(
                        text = "Tidak ada pilihan yang sedang menunggu balasan.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SakinahTextMuted
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    state.pendingMatches.forEach { match ->
                        MatchItemCard(
                            match = match,
                            showIkhwanNadzorHint = false,
                            onOpenChat = { onOpenChat(match.profile, false) },
                            onViewBiodata = { onViewBiodata(match.profile, false) },
                            onOpenNotes = { onOpenPrivateNotes(match) },
                            onCancelClick = { cancelTarget = match }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }

    cancelTarget?.let { match ->
        AlertDialog(
            onDismissRequest = { cancelTarget = null },
            containerColor = SakinahSurface,
            shape = RoundedCornerShape(20.dp),
            title = {
                Text(
                    text = if (match.isMutual) "Batalkan Kecocokan?" else "Batalkan Pilihan?",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    text = "Anda akan membatalkan pilihan ta'aruf dengan ${match.profile.displayName(match.isMutual)}. Ruang obrolan tidak lagi tersedia setelah dibatalkan.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCancelMatch(match.profile.id)
                        cancelTarget = null
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed)
                ) {
                    Text("Ya, Batalkan")
                }
            },
            dismissButton = {
                TextButton(onClick = { cancelTarget = null }) {
                    Text("Kembali")
                }
            }
        )
    }
}

@Composable
private fun SectionHeader(
    title: String,
    count: Int,
    accentColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = accentColor.copy(alpha = 0.14f)
        ) {
            Text(
                text = "$count",
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp),
                style = MaterialTheme.typography.labelMedium,
                color = accentColor,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun MatchItemCard(
    match: MatchSummary,
    showIkhwanNadzorHint: Boolean,
    onOpenChat: (() -> Unit)?,
    onViewBiodata: () -> Unit,
    onOpenNotes: () -> Unit,
    onCancelClick: () -> Unit
) {
    val profile = match.profile
    val stage = match.note?.stage
    var showPhotoPreview by remember { mutableStateOf(false) }

    if (showPhotoPreview && profile.hasPhoto) {
        PhotoPreviewDialog(
            photoUrl = profile.photoUrl,
            name = profile.displayName(match.isMutual),
            onDismiss = { showPhotoPreview = false }
        )
    }

    SakinahCard(
        borderColor = if (match.isMutual) SakinahRose.copy(alpha = 0.45f) else SakinahRoseBorder
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProfileAvatarCircle(
                initials = profile.avatarInitials(match.isMutual),
                gender = profile.genderEnum,
                size = 56.dp,
                photoUrl = profile.photoUrl,
                hiddenPhoto = !profile.hasPhoto,
                onClick = if (profile.hasPhoto) {
                    { showPhotoPreview = true }
                } else null
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${profile.displayName(match.isMutual)}, ${profile.age}",
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (profile.isVerified) {
                        VerifiedBadge()
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                LastActiveStatusRow(lastActiveIso = profile.lastActiveAt)
                PhotoAccessControl(
                    profile = profile,
                    modifier = Modifier.padding(top = 4.dp)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = listOfNotNull(
                        profile.city.takeIf { it.isNotBlank() },
                        profile.job.takeIf { it.isNotBlank() }
                    ).joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = SakinahTextSecondary
                )
            }
        }

        if (showIkhwanNadzorHint) {
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = SakinahGoldSoft,
                border = BorderStroke(1.dp, SakinahGoldBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Buka Obrolan untuk melihat foto calon, Hubungi Wali & Tentukan Waktu Nadzor.",
                    style = MaterialTheme.typography.labelSmall,
                    color = SakinahGold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        // Lencana Tahap Ta'aruf & cuplikan catatan pribadi
        if (stage != null || !match.note?.note.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = SakinahTealSoft.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                    Text(
                        text = "Tahap Ta'aruf: ${stage ?: "Perkenalan"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = SakinahTealDark,
                        fontWeight = FontWeight.Bold
                    )
                    val noteSnippet = match.note?.note.orEmpty().trim()
                    if (noteSnippet.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = noteSnippet,
                            style = MaterialTheme.typography.bodySmall,
                            color = SakinahTealDark,
                            maxLines = 2
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Tombol Utama: Obrolan (hanya Saling Cocok) + Lihat Biodata Lengkap
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (onOpenChat != null) {
                Button(
                    onClick = onOpenChat,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SakinahRose),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Buka Obrolan", style = MaterialTheme.typography.labelMedium)
                }
            }

            OutlinedButton(
                onClick = onViewBiodata,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, SakinahTeal),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
            ) {
                Icon(
                    Icons.Rounded.Description,
                    contentDescription = null,
                    tint = SakinahTeal,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Lihat Biodata Lengkap",
                    color = SakinahTeal,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Baris Aksi Sekunder: Catatan Pribadi & Tahap Ta'aruf + Batal
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                onClick = onOpenNotes,
                shape = RoundedCornerShape(12.dp),
                color = SakinahRoseSoft,
                modifier = Modifier.weight(1.4f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EditNote,
                        contentDescription = null,
                        tint = SakinahRoseDark,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Catatan Pribadi & Tahap",
                        style = MaterialTheme.typography.labelMedium,
                        color = SakinahRoseDark,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            OutlinedButton(
                onClick = onCancelClick,
                modifier = Modifier.weight(0.75f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.4f)),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = DangerRed,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Batal", color = DangerRed, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}
