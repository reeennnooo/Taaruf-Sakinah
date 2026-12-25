package id.sakinah.taaruf.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.sakinah.taaruf.data.model.MessageRecord
import id.sakinah.taaruf.data.model.NadzorInfo
import id.sakinah.taaruf.data.model.NadzorScheduleInput
import id.sakinah.taaruf.data.model.Profile
import id.sakinah.taaruf.data.model.SakinahConstants
import id.sakinah.taaruf.domain.ActivityStatusFormatter
import id.sakinah.taaruf.ui.components.ChatMutualNadzorPanel
import id.sakinah.taaruf.ui.components.LastActiveStatusRow
import id.sakinah.taaruf.ui.components.PhotoPreviewDialog
import id.sakinah.taaruf.ui.components.ProfileAvatarCircle
import id.sakinah.taaruf.ui.components.SakinahFloralBackdrop
import id.sakinah.taaruf.ui.theme.DangerRed
import id.sakinah.taaruf.ui.theme.DangerRedSoft
import id.sakinah.taaruf.ui.theme.LocalFloralTheme
import id.sakinah.taaruf.ui.theme.SakinahBackground
import id.sakinah.taaruf.ui.theme.SakinahRose
import id.sakinah.taaruf.ui.theme.SakinahRoseBorder
import id.sakinah.taaruf.ui.theme.SakinahSurface
import id.sakinah.taaruf.ui.theme.SakinahTeal
import id.sakinah.taaruf.ui.theme.SakinahTealDark
import id.sakinah.taaruf.ui.theme.SakinahTealSoft
import id.sakinah.taaruf.ui.theme.SakinahTextMuted
import id.sakinah.taaruf.ui.theme.SakinahTextPrimary
import id.sakinah.taaruf.ui.theme.WarningAmber
import id.sakinah.taaruf.ui.theme.WarningAmberSoft

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    me: Profile,
    partner: Profile,
    isMutualMatch: Boolean,
    usedChatPartnersCount: Int,
    messages: List<MessageRecord>,
    nadzorInfo: NadzorInfo?,
    isNadzorLoading: Boolean,
    isSavingNadzor: Boolean,
    isLoading: Boolean,
    isSending: Boolean,
    onBack: () -> Unit,
    onSendMessage: (String) -> Unit,
    onRequestWaliContact: () -> Unit,
    onSaveNadzorSchedule: (NadzorScheduleInput) -> Unit,
    onViewBiodata: () -> Unit,
    onReport: () -> Unit,
    onBlock: () -> Unit,
    onOpenUpgrade: () -> Unit,
    onContactAdmin: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    var draft by rememberSaveable(partner.id) { mutableStateOf("") }
    var menuExpanded by remember { mutableStateOf(false) }
    var showHeaderPhotoPreview by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val sentByMeCount = remember(messages, me.id) {
        messages.count { it.senderId == me.id }
    }
    val maxMessages = me.planEnum.maxMessagesPerMatch
    val maxPartners = me.planEnum.maxChatPartners
    val remainingMessages = maxMessages?.let { (it - sentByMeCount).coerceAtLeast(0) }
    val isQuotaExhausted = remainingMessages != null && remainingMessages <= 0
    val isPartnerQuotaReached = sentByMeCount == 0 && maxPartners != null && usedChatPartnersCount >= maxPartners
    val isBlockedByModeration = me.isChatBlocked

    val imeBottomPx = WindowInsets.ime.getBottom(LocalDensity.current)
    val isKeyboardOpen = imeBottomPx > 0

    LaunchedEffect(messages.size, isKeyboardOpen) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    if (showHeaderPhotoPreview && partner.hasPhoto) {
        PhotoPreviewDialog(
            photoUrl = partner.photoUrl,
            name = partner.displayName(isMutualMatch = isMutualMatch),
            onDismiss = { showHeaderPhotoPreview = false }
        )
    }

    val floralTheme = LocalFloralTheme.current
    SakinahFloralBackdrop(theme = floralTheme) {
    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = floralTheme.topBarContainer.copy(alpha = 0.94f)),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Kembali"
                        )
                    }
                },
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ProfileAvatarCircle(
                            initials = partner.avatarInitials(isMutualMatch = isMutualMatch),
                            gender = partner.genderEnum,
                            size = 38.dp,
                            photoUrl = partner.photoUrl,
                            hiddenPhoto = !partner.hasPhoto,
                            onClick = if (partner.hasPhoto) {
                                { showHeaderPhotoPreview = true }
                            } else null
                        )
                        Column(modifier = Modifier.weight(1f, fill = false)) {
                            Text(
                                text = partner.displayName(isMutualMatch = isMutualMatch),
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            LastActiveStatusRow(lastActiveIso = partner.lastActiveAt)
                        }
                    }
                },
                actions = {
                    IconButton(onClick = onViewBiodata) {
                        Icon(
                            imageVector = Icons.Rounded.Description,
                            contentDescription = "Lihat Biodata",
                            tint = SakinahTeal
                        )
                    }
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = "Menu moderasi")
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            modifier = Modifier.background(SakinahSurface)
                        ) {
                            DropdownMenuItem(
                                text = { Text("Lihat Biodata Lengkap") },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Description, contentDescription = null, tint = SakinahTeal)
                                },
                                onClick = {
                                    menuExpanded = false
                                    onViewBiodata()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Laporkan Peserta") },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Flag, contentDescription = null)
                                },
                                onClick = {
                                    menuExpanded = false
                                    onReport()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Blokir Akun", color = DangerRed) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Block, contentDescription = null, tint = DangerRed)
                                },
                                onClick = {
                                    menuExpanded = false
                                    onBlock()
                                }
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
        ) {
            // Strip Sisa Kuota Pesan & Kuota Orang Pilihan
            Surface(
                color = if (isQuotaExhausted || isPartnerQuotaReached) WarningAmberSoft else SakinahTealSoft,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (maxMessages == null || maxPartners == null) {
                                "${me.planEnum.title} • Bebas chat tanpa batas"
                            } else {
                                "Sisa chat di sini: $remainingMessages/$maxMessages • Teman chat: $usedChatPartnersCount/$maxPartners orang"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isQuotaExhausted || isPartnerQuotaReached) Color(0xFF92400E) else SakinahTealDark,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (maxMessages != null) {
                        TextButton(
                            onClick = onOpenUpgrade,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                        ) {
                            Text(
                                text = "Upgrade",
                                color = if (isQuotaExhausted || isPartnerQuotaReached) WarningAmber else SakinahRose,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Saat keyboard terbuka, lipat sementara panel atas agar percakapan tetap luas & jelas terlihat
            AnimatedVisibility(visible = !isKeyboardOpen) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Pengingat Adab & Aturan Anti Nomor HP/WA
                    Surface(
                        color = if (me.chatWarningCount in 1..SakinahConstants.MAX_CHAT_WARNINGS && !isBlockedByModeration) {
                            WarningAmberSoft.copy(alpha = 0.75f)
                        } else {
                            floralTheme.primarySoft.copy(alpha = 0.72f)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (me.chatWarningCount > 0 && !isBlockedByModeration) {
                                Icon(
                                    imageVector = Icons.Rounded.Warning,
                                    contentDescription = null,
                                    tint = WarningAmber,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = if (me.chatWarningCount in 1..SakinahConstants.MAX_CHAT_WARNINGS && !isBlockedByModeration) {
                                    "Peringatan ${me.chatWarningCount}/${SakinahConstants.MAX_CHAT_WARNINGS}: Dilarang mengirim nomor HP/WA (angka maupun huruf). Pesan otomatis terhapus & pelanggaran berikutnya memblokir obrolan."
                                } else {
                                    "Jaga adab ta'aruf. Dilarang mengirim nomor HP/WA di chat (3x peringatan -> blokir). Gunakan panel Hubungi Wali / Nadzor resmi untuk kontak wali."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (me.chatWarningCount in 1..SakinahConstants.MAX_CHAT_WARNINGS && !isBlockedByModeration) {
                                    Color(0xFF92400E)
                                } else {
                                    SakinahTextMuted
                                }
                            )
                        }
                    }

                    // Panel Khusus Pasangan Saling Cocok: Foto Calon + Hubungi Wali + Tentukan Waktu Nadzor + Nomor WA Wali
                    if (me.genderEnum != partner.genderEnum) {
                        ChatMutualNadzorPanel(
                            isMutual = isMutualMatch,
                            me = me,
                            partner = partner,
                            nadzorInfo = nadzorInfo,
                            isLoading = isNadzorLoading,
                            isSaving = isSavingNadzor,
                            onRequestWaliContact = onRequestWaliContact,
                            onSaveNadzorSchedule = onSaveNadzorSchedule,
                            onShowMessage = onShowMessage
                        )
                    }
                }
            }

            // Daftar Pesan Real-Time
            Box(modifier = Modifier.weight(1f)) {
                if (isLoading) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = SakinahRose)
                    }
                } else if (messages.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Mulai percakapan ta'aruf dengan salam dan perkenalan yang sopan.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SakinahTextMuted
                        )
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(messages, key = { it.id.ifBlank { "${it.senderId}-${it.createdAt}-${it.content.hashCode()}" } }) { msg ->
                            val isMine = msg.senderId == me.id
                            MessageBubble(message = msg, isMine = isMine)
                        }
                    }
                }
            }

            // Input Pesan, Status Diblokir Moderasi, atau CTA Upgrade bila kuota habis
            Surface(
                color = if (isBlockedByModeration) DangerRedSoft else SakinahSurface,
                border = BorderStroke(1.dp, if (isBlockedByModeration) DangerRed.copy(alpha = 0.45f) else SakinahRoseBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                when {
                    isBlockedByModeration -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Obrolan Diblokir Sementara",
                                style = MaterialTheme.typography.titleSmall,
                                color = DangerRed,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = me.chatBlockedReason.ifBlank {
                                    "Fitur obrolan diblokir karena mengulangi pengiriman nomor telepon/WA setelah 3 kali peringatan. Silakan hubungi Admin untuk membuka blokiran."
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
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Hubungi Admin untuk Buka Blokir")
                            }
                        }
                    }
                    isPartnerQuotaReached -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Batas chat ${me.planEnum.title} (maks. $maxPartners orang pilihan) telah tercapai.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SakinahTextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = onOpenUpgrade,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = SakinahRose)
                            ) {
                                Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Upgrade Paket")
                            }
                        }
                    }
                    isQuotaExhausted -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Kuota pembicaraan pada pilihan ini ($maxMessages kali chat) telah habis.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SakinahTextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = onOpenUpgrade,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = SakinahRose)
                            ) {
                                Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Upgrade Paket")
                            }
                        }
                    }
                    else -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = draft,
                                onValueChange = { draft = it },
                                placeholder = { Text("Tulis pesan ta'aruf yang sopan...") },
                                maxLines = 4,
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = SakinahRose,
                                    unfocusedBorderColor = SakinahRoseBorder,
                                    focusedContainerColor = SakinahBackground,
                                    unfocusedContainerColor = SakinahBackground
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    val text = draft.trim()
                                    if (text.isNotEmpty()) {
                                        onSendMessage(text)
                                        draft = ""
                                    }
                                },
                                enabled = !isSending && draft.isNotBlank(),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = floralTheme.primary)
                            ) {
                                if (isSending) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = "Kirim pesan",
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun MessageBubble(
    message: MessageRecord,
    isMine: Boolean
) {
    val floralTheme = LocalFloralTheme.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isMine) 18.dp else 4.dp,
                bottomEnd = if (isMine) 4.dp else 18.dp
            ),
            color = if (isMine) floralTheme.primary else SakinahSurface.copy(alpha = 0.96f),
            border = if (isMine) null else BorderStroke(1.dp, floralTheme.border),
            shadowElevation = if (isMine) 2.dp else 1.dp,
            modifier = Modifier.widthIn(max = 290.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp)) {
                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isMine) Color.White else SakinahTextPrimary
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = ActivityStatusFormatter.formatShortTime(message.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isMine) Color.White.copy(alpha = 0.82f) else SakinahTextMuted,
                    modifier = Modifier.align(Alignment.End)
                )
            }
        }
    }
}
