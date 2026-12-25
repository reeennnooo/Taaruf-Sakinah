package id.sakinah.taaruf.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.sakinah.taaruf.data.model.Gender
import id.sakinah.taaruf.data.model.NadzorInfo
import id.sakinah.taaruf.data.model.NadzorScheduleInput
import id.sakinah.taaruf.data.model.Profile
import id.sakinah.taaruf.data.model.SakinahConstants
import id.sakinah.taaruf.domain.PhotoImageHelper
import id.sakinah.taaruf.ui.theme.LocalFloralTheme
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
import id.sakinah.taaruf.ui.theme.SakinahTextPrimary
import id.sakinah.taaruf.ui.theme.SakinahTextSecondary
import id.sakinah.taaruf.ui.theme.WarningAmber
import id.sakinah.taaruf.ui.theme.WarningAmberSoft
import id.sakinah.taaruf.ui.theme.WhatsAppGreen
import id.sakinah.taaruf.ui.theme.WhatsAppGreenBorder
import id.sakinah.taaruf.ui.theme.WhatsAppGreenSoft

/**
 * Panel khusus di dekat ruang obrolan untuk pasangan Saling Cocok:
 * - Khusus Ikhwan (laki-laki): menampilkan Foto Calon Pasangan di sisi kiri,
 *   tombol "Hubungi Wali" & "Tentukan Waktu Nadzor" (Jam, Hari, Tanggal, Bulan) di samping foto,
 *   serta menampilkan Nomor WA Wali perempuan setelah diminta atau setelah jadwal nadzor ditentukan.
 * - Untuk Akhwat (perempuan): menampilkan Foto Calon Ikhwan & info jadwal nadzor yang diajukan.
 */
private const val LOCKED_NADZOR_MESSAGE =
    "Fitur Hubungi Wali & Nadzor terbuka setelah Anda dan calon saling cocok."

@Composable
fun ChatMutualNadzorPanel(
    me: Profile,
    partner: Profile,
    nadzorInfo: NadzorInfo?,
    isLoading: Boolean,
    isSaving: Boolean,
    onRequestWaliContact: () -> Unit,
    onSaveNadzorSchedule: (NadzorScheduleInput) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
    isMutual: Boolean = true
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var expanded by rememberSaveable(partner.id) { mutableStateOf(true) }
    var showPhotoPreview by remember { mutableStateOf(false) }
    var showWaliConfirmDialog by remember { mutableStateOf(false) }
    var showNadzorSheet by remember { mutableStateOf(false) }

    val isIkhwanViewingAkhwat = me.genderEnum == Gender.IKHWAN && partner.genderEnum == Gender.AKHWAT
    val info = nadzorInfo ?: NadzorInfo(
        partnerId = partner.id,
        hasWaliContact = partner.hasWaliContact
    )

    if (showPhotoPreview && partner.hasPhoto) {
        PhotoPreviewDialog(
            photoUrl = partner.photoUrl,
            name = partner.displayName(isMutualMatch = true),
            onDismiss = { showPhotoPreview = false }
        )
    }

    if (showWaliConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showWaliConfirmDialog = false },
            containerColor = SakinahSurface,
            shape = RoundedCornerShape(22.dp),
            icon = {
                Icon(
                    imageVector = Icons.Rounded.VerifiedUser,
                    contentDescription = null,
                    tint = SakinahTeal,
                    modifier = Modifier.size(34.dp)
                )
            },
            title = {
                Text(
                    text = "Minta Nomor WA Wali?",
                    style = MaterialTheme.typography.titleLarge,
                    color = SakinahTextPrimary
                )
            },
            text = {
                Text(
                    text = "Setelah melihat foto calon pasangan (${partner.displayName(isMutual)}), apakah Anda siap meminta nomor WhatsApp Wali untuk melanjutkan silaturahim ta'aruf / nadzor dengan penuh adab?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SakinahTextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showWaliConfirmDialog = false
                        onRequestWaliContact()
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SakinahTeal)
                ) {
                    Text("Ya, Tampilkan WA Wali")
                }
            },
            dismissButton = {
                TextButton(onClick = { showWaliConfirmDialog = false }) {
                    Text("Nanti Saja")
                }
            }
        )
    }

    if (showNadzorSheet) {
        NadzorScheduleBottomSheet(
            partnerName = partner.displayName(isMutual),
            initialInfo = info,
            isSaving = isSaving,
            onDismiss = { showNadzorSheet = false },
            onSubmit = { scheduleInput ->
                showNadzorSheet = false
                onSaveNadzorSchedule(scheduleInput)
            }
        )
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        shape = RoundedCornerShape(20.dp),
        color = SakinahSurface,
        border = BorderStroke(1.dp, if (isIkhwanViewingAkhwat) SakinahGoldBorder else SakinahRoseBorder),
        shadowElevation = 3.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Header panel (dapat dilipat agar obrolan tetap lega)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            if (isIkhwanViewingAkhwat) {
                                listOf(SakinahRoseSoft, SakinahGoldSoft)
                            } else {
                                listOf(SakinahTealSoft, SakinahRoseSoft)
                            }
                        )
                    )
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EventAvailable,
                        contentDescription = null,
                        tint = if (isIkhwanViewingAkhwat) SakinahRoseDark else SakinahTealDark,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = if (isIkhwanViewingAkhwat) {
                                "Foto Calon & Akses Nadzor Wali"
                            } else {
                                "Foto Calon & Status Nadzor"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = SakinahTextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        if (!expanded) {
                            Text(
                                text = when {
                                    info.hasSchedule -> "Nadzor: ${info.formattedSchedule()}"
                                    info.waliRequested -> "Nomor WA Wali sudah terbuka — ketuk untuk melihat"
                                    else -> "Ketuk untuk melihat foto, hubungi wali & atur nadzor"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = SakinahTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Lipat panel" else "Buka panel",
                    tint = SakinahTextSecondary
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Baris utama: Foto Calon di kiri + tombol Hubungi Wali & Tentukan Waktu Nadzor di kanan
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        ProfilePhotoFrame(
                            photoUrl = partner.photoUrl,
                            initials = partner.avatarInitials(isMutualMatch = isMutual),
                            gender = partner.genderEnum,
                            width = 96.dp,
                            height = 118.dp,
                            onClick = if (partner.hasPhoto) {
                                { showPhotoPreview = true }
                            } else {
                                {
                                    onShowMessage(
                                        if (partner.canRequestPhoto) {
                                            "Foto disembunyikan. Ketuk tombol \"Minta Izin Lihat Foto\" agar beliau dapat memberi izin."
                                        } else if (partner.isPhotoPending) {
                                            "Permohonan Anda sedang menunggu persetujuan."
                                        } else {
                                            "Calon pasangan belum mengunggah foto profil."
                                        }
                                    )
                                }
                            }
                        )

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "${partner.displayName(isMutual)}, ${partner.age} th",
                                style = MaterialTheme.typography.titleSmall,
                                color = SakinahTextPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = partner.city.ifBlank { "Indonesia" } +
                                    if (partner.job.isNotBlank()) " • ${partner.job}" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = SakinahTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            PhotoAccessControl(profile = partner)
                            if (isIkhwanViewingAkhwat && !isMutual) {
                                Text(
                                    text = "Tombol Hubungi Wali & Nadzor aktif setelah Akhwat juga memilih Anda (saling cocok).",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SakinahTextSecondary
                                )
                            }
                            if (isIkhwanViewingAkhwat) {
                                // Tombol 1: Hubungi Wali
                                Button(
                                    onClick = {
                                        if (!isMutual) {
                                            onShowMessage(LOCKED_NADZOR_MESSAGE)
                                        } else if (info.waliRequested && info.waliWhatsapp.isNotBlank()) {
                                            val waUrl = PhotoImageHelper.buildWaliWhatsappUrl(
                                                waliWhatsapp = info.waliWhatsapp,
                                                ikhwanName = me.name,
                                                akhwatName = partner.displayName(isMutual),
                                                nadzorInfo = info
                                            )
                                            if (!launchWhatsAppUrl(context, waUrl)) {
                                                clipboard.setText(AnnotatedString(info.waliWhatsapp))
                                                onShowMessage("Nomor WA Wali (${info.waliWhatsapp}) disalin ke papan klip.")
                                            }
                                        } else {
                                            showWaliConfirmDialog = true
                                        }
                                    },
                                    enabled = !isSaving && !isLoading,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (info.waliRequested && info.waliWhatsapp.isNotBlank()) {
                                            WhatsAppGreen
                                        } else {
                                            SakinahTeal
                                        }
                                    ),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    if (isSaving) {
                                        CircularProgressIndicator(
                                            color = Color.White,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.PhoneInTalk,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (info.waliRequested && info.waliWhatsapp.isNotBlank()) {
                                            "Chat WA Wali"
                                        } else {
                                            "Hubungi Wali"
                                        },
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }

                                // Tombol 2: Tentukan Waktu Nadzor
                                OutlinedButton(
                                    onClick = {
                                        if (isMutual) showNadzorSheet = true else onShowMessage(LOCKED_NADZOR_MESSAGE)
                                    },
                                    enabled = !isSaving && !isLoading,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, SakinahRose),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CalendarMonth,
                                        contentDescription = null,
                                        tint = SakinahRose,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (info.hasSchedule) "Ubah Waktu Nadzor" else "Tentukan Waktu Nadzor",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = SakinahRose,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            } else {
                                // Tampilan informasi untuk pihak Akhwat
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = SakinahTealSoft.copy(alpha = 0.65f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = if (info.hasSchedule) {
                                                "Jadwal Nadzor Diajukan:"
                                            } else if (info.waliRequested) {
                                                "Kontak Wali Diminta"
                                            } else {
                                                "Menunggu Pengajuan Nadzor"
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = SakinahTealDark,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = when {
                                                info.hasSchedule -> info.formattedSchedule()
                                                info.waliRequested -> "Calon Ikhwan telah meminta nomor WA Wali Anda untuk silaturahim ta'aruf."
                                                else -> "Nomor WA Wali Anda akan diberikan apabila calon Ikhwan meminta kontak wali atau menentukan waktu nadzor."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SakinahTealDark
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Jadwal Nadzor yang telah ditentukan
                    if (info.hasSchedule) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = SakinahGoldSoft,
                            border = BorderStroke(1.dp, SakinahGoldBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = SakinahGold,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Jadwal Nadzor Tercatat",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = SakinahGold,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = info.formattedSchedule(),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = SakinahTextPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (info.notes.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "Catatan: ${info.notes}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SakinahTextSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Kotak Nomor WA Wali Perempuan (muncul otomatis setelah Ikhwan meminta kontak wali / menentukan jadwal nadzor)
                    if (isIkhwanViewingAkhwat && isMutual && info.waliRequested) {
                        if (info.waliWhatsapp.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = WhatsAppGreenSoft,
                                border = BorderStroke(1.dp, WhatsAppGreenBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Nomor WhatsApp Wali Perempuan",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = WhatsAppGreen,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (info.waliName.isNotBlank()) {
                                        Text(
                                            text = info.waliName,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SakinahTextPrimary,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                    Text(
                                        text = PhotoImageHelper.formatDisplayWhatsapp(info.waliWhatsapp),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = WhatsAppGreen,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = {
                                                val waUrl = PhotoImageHelper.buildWaliWhatsappUrl(
                                                    waliWhatsapp = info.waliWhatsapp,
                                                    ikhwanName = me.name,
                                                    akhwatName = partner.displayName(isMutual),
                                                    nadzorInfo = info
                                                )
                                                if (!launchWhatsAppUrl(context, waUrl)) {
                                                    clipboard.setText(AnnotatedString(info.waliWhatsapp))
                                                    onShowMessage("Nomor WA Wali disalin ke papan klip.")
                                                }
                                            },
                                            modifier = Modifier.weight(1.2f),
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                                        ) {
                                            Icon(Icons.Rounded.PhoneInTalk, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text("Buka WA Wali", style = MaterialTheme.typography.labelMedium)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                clipboard.setText(AnnotatedString(info.waliWhatsapp))
                                                onShowMessage("Nomor WA Wali berhasil disalin.")
                                            },
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, WhatsAppGreen),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.ContentCopy,
                                                contentDescription = null,
                                                tint = WhatsAppGreen,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text("Salin Nomor", color = WhatsAppGreen, style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = WarningAmberSoft,
                                border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Permintaan kontak wali & jadwal nadzor Anda sudah tercatat. Namun calon pasangan belum mengisi nomor WA Wali di profilnya — silakan sampaikan dengan sopan agar ia melengkapi nomor WA Wali pada menu Profil Saya.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF92400E),
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    } else if (!isIkhwanViewingAkhwat && me.waliWhatsapp.isBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = WarningAmberSoft,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Pengingat: Anda belum mengisi Nomor WA Wali di tab Profil Saya. Lengkapi nomor WA Wali agar calon Ikhwan dapat menghubungi wali saat siap nadzor.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF92400E),
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NadzorScheduleBottomSheet(
    partnerName: String,
    initialInfo: NadzorInfo,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (NadzorScheduleInput) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedDay by rememberSaveable {
        mutableStateOf(initialInfo.nadzorDay.ifBlank { "Ahad" })
    }
    var selectedDate by rememberSaveable {
        mutableIntStateOf(if (initialInfo.nadzorDate in 1..31) initialInfo.nadzorDate else 15)
    }
    var selectedMonth by rememberSaveable {
        mutableStateOf(initialInfo.nadzorMonth.ifBlank { "Januari" })
    }
    var selectedYear by rememberSaveable {
        mutableIntStateOf(if (initialInfo.nadzorYear in 2026..2030) initialInfo.nadzorYear else 2026)
    }
    var selectedTime by rememberSaveable {
        mutableStateOf(initialInfo.nadzorTime.ifBlank { "10:00 WIB" })
    }
    var notes by rememberSaveable {
        mutableStateOf(initialInfo.notes)
    }

    val dateOptions = remember { SakinahConstants.NADZOR_DATES.map { "$it" } }
    val yearOptions = remember { SakinahConstants.NADZOR_YEARS.map { "$it" } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = LocalFloralTheme.current.bgTop,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Tentukan Waktu Nadzor",
                        style = MaterialTheme.typography.titleLarge,
                        color = SakinahRoseDark
                    )
                    Text(
                        text = "Atur jadwal rencana nadzor bersama wali dari $partnerName",
                        style = MaterialTheme.typography.bodySmall,
                        color = SakinahTextSecondary
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Tutup")
                }
            }

            HorizontalDivider(color = SakinahRoseBorder)

            // Baris 1: Hari & Jam
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SakinahDropdownField(
                    label = "Hari",
                    selectedValue = selectedDay,
                    options = SakinahConstants.NADZOR_DAYS,
                    onSelected = { selectedDay = it },
                    modifier = Modifier.weight(1f)
                )
                SakinahDropdownField(
                    label = "Jam",
                    selectedValue = selectedTime,
                    options = SakinahConstants.NADZOR_TIMES,
                    onSelected = { selectedTime = it },
                    modifier = Modifier.weight(1f)
                )
            }

            // Baris 2: Tanggal & Bulan
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SakinahDropdownField(
                    label = "Tanggal",
                    selectedValue = "$selectedDate",
                    options = dateOptions,
                    onSelected = { selectedDate = it.toIntOrNull() ?: selectedDate },
                    modifier = Modifier.weight(0.75f)
                )
                SakinahDropdownField(
                    label = "Bulan",
                    selectedValue = selectedMonth,
                    options = SakinahConstants.NADZOR_MONTHS,
                    onSelected = { selectedMonth = it },
                    modifier = Modifier.weight(1.25f)
                )
            }

            // Baris 3: Tahun
            SakinahDropdownField(
                label = "Tahun",
                selectedValue = "$selectedYear",
                options = yearOptions,
                onSelected = { selectedYear = it.toIntOrNull() ?: selectedYear }
            )

            // Catatan Opsional
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(300) },
                label = { Text("Catatan / Rencana Tempat Nadzor (Opsional)") },
                placeholder = { Text("Contoh: Silaturahim ke rumah orang tua didampingi wali") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = SakinahRose,
                    unfocusedBorderColor = SakinahRoseBorder,
                    focusedContainerColor = SakinahSurface,
                    unfocusedContainerColor = SakinahSurface
                ),
                modifier = Modifier.fillMaxWidth()
            )

            // Ringkasan Waktu Terpilih
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SakinahGoldSoft,
                border = BorderStroke(1.dp, SakinahGoldBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "Ringkasan Rencana Nadzor",
                        style = MaterialTheme.typography.labelMedium,
                        color = SakinahGold,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$selectedDay, $selectedDate $selectedMonth $selectedYear • Pukul $selectedTime",
                        style = MaterialTheme.typography.titleSmall,
                        color = SakinahTextPrimary
                    )
                    Text(
                        text = "Setelah disimpan, Nomor WA Wali perempuan akan langsung ditampilkan agar Anda dapat berkoordinasi dengan sopan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SakinahTextSecondary
                    )
                }
            }

            Button(
                onClick = {
                    onSubmit(
                        NadzorScheduleInput(
                            day = selectedDay,
                            date = selectedDate,
                            month = selectedMonth,
                            year = selectedYear,
                            time = selectedTime,
                            notes = notes.trim()
                        )
                    )
                },
                enabled = !isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SakinahRose)
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                } else {
                    Icon(Icons.Rounded.EventAvailable, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text("Simpan Jadwal & Tampilkan WA Wali", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
