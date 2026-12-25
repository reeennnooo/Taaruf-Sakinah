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
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.sakinah.taaruf.data.model.ChatThreadSummary
import id.sakinah.taaruf.data.model.MatchSummary
import id.sakinah.taaruf.data.model.Profile
import id.sakinah.taaruf.data.model.SakinahConstants
import id.sakinah.taaruf.domain.ActivityStatusFormatter
import id.sakinah.taaruf.ui.components.LastActiveStatusRow
import id.sakinah.taaruf.ui.components.PlanTierBadge
import id.sakinah.taaruf.ui.components.ProfileAvatarCircle
import id.sakinah.taaruf.ui.components.SakinahCard
import id.sakinah.taaruf.ui.components.VerifiedBadge
import id.sakinah.taaruf.ui.state.SakinahUiState
import id.sakinah.taaruf.ui.theme.DangerRed
import id.sakinah.taaruf.ui.theme.DangerRedSoft
import id.sakinah.taaruf.ui.theme.SakinahBackground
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
import id.sakinah.taaruf.ui.theme.WarningAmber
import id.sakinah.taaruf.ui.theme.WarningAmberSoft

@Composable
fun ChatListScreen(
    state: SakinahUiState,
    onRefresh: () -> Unit,
    onOpenChat: (Profile, Boolean) -> Unit,
    onOpenUpgrade: () -> Unit,
    onContactAdmin: () -> Unit
) {
    val me = state.currentUser ?: return
    val plan = me.planEnum
    val threads = state.chatInbox.threads
    val usedPartners = state.chatInbox.usedChatPartnersCount

    val activePartnerIds = remember(threads) { threads.map { it.profile.id }.toSet() }
    val likedNotYetChatted = remember(state.matches, activePartnerIds) {
        state.matches.filter { it.profile.id !in activePartnerIds }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SakinahBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Obrolan Ta'aruf",
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = "Mulai percakapan sopan pada setiap pilihan yang Anda sukai",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            IconButton(onClick = onRefresh) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Segarkan obrolan", tint = SakinahRose)
            }
        }

        // Kartu Ringkasan Kuota Obrolan Paket Aktif
        SakinahCard(
            containerColor = SakinahSurface,
            borderColor = SakinahRoseBorder,
            contentPadding = PaddingValues(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PlanTierBadge(plan = plan)
                        val maxLikes = me.effectiveMaxLikes
                        Text(
                            text = if (maxLikes == null) {
                                "Suka: Tanpa Batas"
                            } else {
                                "Suka: ${state.outgoingLikeCount}/$maxLikes calon"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = SakinahTealDark,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (plan.maxChatPartners == null || plan.maxMessagesPerMatch == null) {
                            "Komunikasi obrolan bebas tanpa batas orang & percakapan."
                        } else {
                            "Orang diajak chat: $usedPartners/${plan.maxChatPartners} pilihan • Maks. ${plan.maxMessagesPerMatch}x chat/pilihan"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = SakinahTextSecondary
                    )
                }
                if (plan.maxChatPartners != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onOpenUpgrade,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SakinahRose)
                    ) {
                        Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Upgrade", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        // Banner Blokir Obrolan (jika sudah melanggar setelah 3x peringatan)
        if (me.isChatBlocked) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = DangerRedSoft,
                border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Block,
                            contentDescription = null,
                            tint = DangerRed,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Fitur Obrolan Anda Sedang Diblokir",
                            style = MaterialTheme.typography.titleSmall,
                            color = DangerRed,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = me.chatBlockedReason.ifBlank {
                            "Obrolan diblokir otomatis karena mengulangi pengiriman nomor telepon/WhatsApp setelah 3 kali peringatan. Silakan hubungi Admin Sakinah untuk membuka blokiran."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = DangerRed
                    )
                    Button(
                        onClick = onContactAdmin,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DangerRed),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.SupportAgent, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Hubungi Admin (${SakinahConstants.ADMIN_CONTACT_EMAIL})")
                    }
                }
            }
        } else if (me.chatWarningCount > 0) {
            // Banner Peringatan Pelanggaran Nomor HP/WA (1..3)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = WarningAmberSoft,
                border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Warning,
                        contentDescription = null,
                        tint = WarningAmber,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Peringatan moderasi obrolan: ${me.chatWarningCount}/${SakinahConstants.MAX_CHAT_WARNINGS}. Dilarang mengirim nomor telepon/WA (angka maupun huruf). Jika diulangi melebihi 3x peringatan, fitur obrolan akan diblokir otomatis.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF92400E)
                    )
                }
            }
        }

        if (state.isChatInboxLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 28.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = SakinahRose)
            }
        } else {
            // Bagian 1: Percakapan Aktif
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Forum, contentDescription = null, tint = SakinahRose, modifier = Modifier.size(20.dp))
                Text(
                    text = "Percakapan Aktif (${threads.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            if (threads.isEmpty()) {
                SakinahCard {
                    Text(
                        text = "Belum ada percakapan aktif. Sukai profil calon di tab Jelajahi lalu mulai obrolan sopan dari daftar di bawah ini atau dari tab Cocok.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SakinahTextMuted
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    threads.forEach { thread ->
                        ChatThreadCard(
                            meId = me.id,
                            maxMessages = plan.maxMessagesPerMatch,
                            thread = thread,
                            onClick = { onOpenChat(thread.profile, thread.isMutual) }
                        )
                    }
                }
            }

            // Bagian 2: Pilihan yang Disukai Belum Dikirimi Pesan
            if (likedNotYetChatted.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = null, tint = SakinahTeal, modifier = Modifier.size(20.dp))
                    Text(
                        text = "Mulai Chat dari Pilihan Disukai (${likedNotYetChatted.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    likedNotYetChatted.forEach { match ->
                        QuickStartChatCard(
                            match = match,
                            onStartChat = { onOpenChat(match.profile, match.isMutual) }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun ChatThreadCard(
    meId: String,
    maxMessages: Int?,
    thread: ChatThreadSummary,
    onClick: () -> Unit
) {
    val partner = thread.profile
    val prefix = if (thread.lastSenderId == meId) "Anda: " else ""

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = SakinahSurface,
        border = BorderStroke(1.dp, if (thread.isMutual) SakinahRose.copy(alpha = 0.4f) else SakinahRoseBorder),
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProfileAvatarCircle(
                initials = partner.avatarInitials(thread.isMutual),
                gender = partner.genderEnum,
                size = 54.dp,
                photoUrl = partner.photoUrl,
                hiddenPhoto = !partner.hasPhoto
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = partner.displayName(thread.isMutual),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (partner.isVerified) {
                            VerifiedBadge()
                        }
                    }
                    Text(
                        text = ActivityStatusFormatter.formatShortTime(thread.lastMessageAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = SakinahTextMuted
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))
                LastActiveStatusRow(lastActiveIso = partner.lastActiveAt)

                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "$prefix${thread.lastMessage}",
                    style = MaterialTheme.typography.bodySmall,
                    color = SakinahTextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (thread.isMutual) SakinahRoseSoft else SakinahTealSoft
                    ) {
                        Text(
                            text = if (thread.isMutual) "Saling Cocok" else "Pilihan Disukai",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (thread.isMutual) SakinahRoseDark else SakinahTealDark,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = if (maxMessages == null) {
                            "Chat bebas"
                        } else {
                            "Terkirim ${thread.sentByMeCount}/$maxMessages"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = SakinahTextMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickStartChatCard(
    match: MatchSummary,
    onStartChat: () -> Unit
) {
    val profile = match.profile
    SakinahCard(contentPadding = PaddingValues(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProfileAvatarCircle(
                initials = profile.avatarInitials(match.isMutual),
                gender = profile.genderEnum,
                size = 48.dp,
                photoUrl = profile.photoUrl,
                hiddenPhoto = !profile.hasPhoto
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${profile.displayName(match.isMutual)}, ${profile.age}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${profile.city} • ${if (match.isMutual) "Saling Cocok" else "Pilihan Disukai"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = SakinahTextSecondary
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            OutlinedButton(
                onClick = onStartChat,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, SakinahRose),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Chat,
                    contentDescription = null,
                    tint = SakinahRose,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Chat", color = SakinahRose, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}
