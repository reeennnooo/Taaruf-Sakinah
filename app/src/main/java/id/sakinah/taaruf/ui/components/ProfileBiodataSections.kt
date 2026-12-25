package id.sakinah.taaruf.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.sakinah.taaruf.data.model.Profile
import id.sakinah.taaruf.ui.theme.DangerRed
import id.sakinah.taaruf.ui.theme.LocalFloralTheme
import id.sakinah.taaruf.ui.theme.SakinahBackground
import id.sakinah.taaruf.ui.theme.SakinahRose
import id.sakinah.taaruf.ui.theme.SakinahRoseBorder
import id.sakinah.taaruf.ui.theme.SakinahRoseDark
import id.sakinah.taaruf.ui.theme.SakinahRoseSoft
import id.sakinah.taaruf.ui.theme.SakinahSurface
import id.sakinah.taaruf.ui.theme.SakinahSurfaceVariant
import id.sakinah.taaruf.ui.theme.SakinahTeal
import id.sakinah.taaruf.ui.theme.SakinahTealSoft
import id.sakinah.taaruf.ui.theme.SakinahTextMuted
import id.sakinah.taaruf.ui.theme.SakinahTextPrimary
import id.sakinah.taaruf.ui.theme.SakinahTextSecondary

/**
 * Menampilkan 4 bagian biodata terstruktur yang dapat dilipat/dibuka
 * sesuai urutan yang ditentukan:
 * 1) Ciri Fisik & Karakter Diri
 * 2) Biodata Mendalam & Detail Al-Qur'an
 * 3) Tanya-Jawab Pemahaman Agama
 * 4) Target & Rencana Menikah
 */
@Composable
fun ProfileBiodataAccordion(
    profile: Profile,
    defaultExpandFirst: Boolean = true,
    defaultExpandAll: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Bagian 1: Ciri Fisik & Karakter Diri (selalu di posisi paling awal)
        CollapsibleBiodataSection(
            title = "1. Ciri Fisik & Karakter Diri",
            icon = Icons.Rounded.Person,
            accentColor = SakinahRose,
            initiallyExpanded = defaultExpandAll || defaultExpandFirst
        ) {
            val ciri = profile.ciriKarakter
            val tinggiText = if (ciri.tinggiCm.isBlank()) "-" else "${ciri.tinggiCm} cm"
            val beratText = if (ciri.beratKg.isBlank()) "-" else "${ciri.beratKg} kg"
            CompactTraitGrid(
                items = listOf(
                    "Tinggi Badan" to tinggiText,
                    "Berat Badan" to beratText,
                    "Bentuk Badan" to ciri.bentukBadan.ifBlank { "-" },
                    "Panjang Rambut" to ciri.panjangRambut.ifBlank { "-" },
                    "Jenis Rambut" to ciri.jenisRambut.ifBlank { "-" },
                    "Warna Kulit" to ciri.warnaKulit.ifBlank { "-" },
                    "Kondisi Emosional" to ciri.kondisiEmosional.ifBlank { "-" },
                    "Keadaan Semangat" to ciri.keadaanSemangat.ifBlank { "-" },
                    "Keadaan Komunikasi" to ciri.keadaanKomunikasi.ifBlank { "-" }
                )
            )
        }

        // Bagian 2: Biodata Mendalam & Detail Al-Qur'an
        CollapsibleBiodataSection(
            title = "2. Biodata Mendalam & Detail Al-Qur'an",
            icon = Icons.AutoMirrored.Rounded.MenuBook,
            accentColor = SakinahTeal,
            initiallyExpanded = defaultExpandAll
        ) {
            val bio = profile.biodata
            val quran = profile.quranDetail

            BiodataFieldBlock("Agama & Ibadah", bio.agamaIbadah)

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SakinahTealSoft.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, SakinahTeal.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Detail Interaksi Al-Qur'an",
                        style = MaterialTheme.typography.labelLarge,
                        color = SakinahTeal,
                        fontWeight = FontWeight.Bold
                    )
                    KeyValueRow("Kemampuan Baca", quran.kemampuanBaca)
                    KeyValueRow("Hafalan Pernah Disetorkan", quran.hafalanDisetorkan)
                    KeyValueRow("Hafalan Dimurojaah Rutin", quran.hafalanMurojaah)
                    KeyValueRow("Tilawah Rutin Harian", quran.tilawahHarian)
                    if (quran.catatan.isNotBlank()) {
                        HorizontalDivider(
                            color = SakinahTeal.copy(alpha = 0.15f),
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                        Text(
                            text = "Catatan Al-Qur'an: ${quran.catatan}",
                            style = MaterialTheme.typography.bodySmall,
                            color = SakinahTextPrimary
                        )
                    }
                }
            }

            BiodataFieldBlock("Ilmu Pengetahuan & Pendidikan", bio.pendidikan)
            BiodataFieldBlock("Amal Saleh & Kegiatan Sosial", bio.amalSosial)
            BiodataFieldBlock("Rencana Masa Depan, Target & Tujuan", bio.rencanaMasaDepan)
        }

        // Bagian 3: Tanya-Jawab Pemahaman Agama
        CollapsibleBiodataSection(
            title = "3. Tanya-Jawab Pemahaman Agama",
            icon = Icons.Rounded.Mosque,
            accentColor = SakinahTeal,
            initiallyExpanded = defaultExpandAll
        ) {
            val qa = profile.qaAgama
            BiodataFieldBlock("Prinsip Aqidah", qa.prinsipAqidah)
            BiodataFieldBlock("Amalan Ibadah Wajib & Sunnah", qa.amalanIbadah)
            BiodataFieldBlock("Manhaj & Pendekatan Agama", qa.manhajPendekatan)
            BiodataFieldBlock("Ustadz yang Difavoritkan", qa.ustadzFavorit)
            BiodataFieldBlock("Kajian Rutin yang Diikuti", qa.kajianRutin)
            BiodataFieldBlock("Ulama Besar Zaman Ini yang Dijadikan Rujukan", qa.ulamaRujukan)
        }

        // Bagian 4: Target & Rencana Menikah
        CollapsibleBiodataSection(
            title = "4. Target & Rencana Menikah",
            icon = Icons.Rounded.FavoriteBorder,
            accentColor = SakinahRose,
            initiallyExpanded = defaultExpandAll
        ) {
            val nikah = profile.qaNikah
            BiodataFieldBlock("Target Waktu Menikah", nikah.targetWaktuMenikah)
            BiodataFieldBlock("Gambaran Pasangan yang Diinginkan", nikah.gambaranPasangan)
            BiodataFieldBlock("Kriteria Utama Calon", nikah.kriteriaUtama)
            BiodataFieldBlock("Pandangan Monogami / Poligami", nikah.pandanganMonogamiPoligami)
            BiodataFieldBlock("Rencana Nafkah & Keuangan", nikah.rencanaNafkahKeuangan)
            BiodataFieldBlock("Rencana Tempat Tinggal", nikah.rencanaTempatTinggal)
            BiodataFieldBlock("Rencana Peran & Pendidikan Anak", nikah.rencanaPeranPendidikanAnak)
        }
    }
}

@Composable
private fun CollapsibleBiodataSection(
    title: String,
    icon: ImageVector,
    accentColor: Color,
    initiallyExpanded: Boolean,
    content: @Composable () -> Unit
) {
    var expanded by rememberSaveable(title) { mutableStateOf(initiallyExpanded) }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SakinahSurfaceVariant,
        border = BorderStroke(1.dp, SakinahRoseBorder.copy(alpha = 0.8f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .background(accentColor.copy(alpha = 0.12f), RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = SakinahTextPrimary,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Tutup bagian" else "Buka bagian",
                    tint = SakinahTextSecondary
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SakinahSurface)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    content()
                }
            }
        }
    }
}

@Composable
private fun CompactTraitGrid(items: List<Pair<String, String>>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.chunked(2).forEach { pairRow ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pairRow.forEach { (label, value) ->
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        color = SakinahBackground
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = SakinahTextMuted
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = value,
                                style = MaterialTheme.typography.bodyMedium,
                                color = SakinahTextPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                if (pairRow.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun KeyValueRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = SakinahTextSecondary,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value.ifBlank { "-" },
            style = MaterialTheme.typography.bodySmall,
            color = SakinahTextPrimary,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun BiodataFieldBlock(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = SakinahTextSecondary,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = value.trim().ifEmpty { "Belum diisi oleh peserta." },
            style = MaterialTheme.typography.bodyMedium,
            color = if (value.isBlank()) SakinahTextMuted else SakinahTextPrimary
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FullBiodataBottomSheet(
    profile: Profile,
    isMutualMatch: Boolean,
    compatibilityScore: Int?,
    onDismiss: () -> Unit,
    onReport: (() -> Unit)? = null,
    onBlock: (() -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showPhotoPreview by rememberSaveable { mutableStateOf(false) }

    if (showPhotoPreview && profile.hasPhoto) {
        PhotoPreviewDialog(
            photoUrl = profile.photoUrl,
            name = profile.displayName(isMutualMatch),
            onDismiss = { showPhotoPreview = false }
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = LocalFloralTheme.current.bgTop,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ProfileAvatarCircle(
                    initials = profile.avatarInitials(isMutualMatch),
                    gender = profile.genderEnum,
                    size = 60.dp,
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
                            text = "${profile.displayName(isMutualMatch)}, ${profile.age}",
                            style = MaterialTheme.typography.titleLarge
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
                    if (!profile.isIdentityRevealed) {
                        Text(
                            text = "Nama asli tampil setelah diizinkan melihat foto & nama",
                            style = MaterialTheme.typography.labelSmall,
                            color = SakinahRoseDark
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Tutup")
                }
            }

            SakinahCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = SakinahRose,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(profile.city, style = MaterialTheme.typography.bodyMedium)
                    }
                    if (compatibilityScore != null) {
                        CompatibilityBadge(scorePercent = compatibilityScore)
                    }
                }

                if (profile.job.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.WorkOutline,
                            contentDescription = null,
                            tint = SakinahTeal,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(profile.job, style = MaterialTheme.typography.bodyMedium)
                    }
                }

                if (profile.bio.isNotBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = profile.bio,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }

                if (profile.interests.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        profile.interests.forEach { interest ->
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = SakinahRoseSoft
                            ) {
                                Text(
                                    text = interest,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SakinahRoseDark
                                )
                            }
                        }
                    }
                }
            }

            ProfileBiodataAccordion(
                profile = profile,
                defaultExpandAll = true
            )

            if (onReport != null || onBlock != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (onReport != null) {
                        OutlinedButton(
                            onClick = onReport,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, SakinahRoseBorder)
                        ) {
                            Icon(Icons.Rounded.Flag, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Laporkan")
                        }
                    }
                    if (onBlock != null) {
                        OutlinedButton(
                            onClick = onBlock,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.45f))
                        ) {
                            Icon(
                                Icons.Rounded.Block,
                                contentDescription = null,
                                tint = DangerRed,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Blokir", color = DangerRed)
                        }
                    }
                }
            }
        }
    }
}
