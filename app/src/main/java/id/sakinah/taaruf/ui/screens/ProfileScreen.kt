package id.sakinah.taaruf.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SupervisorAccount
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import id.sakinah.taaruf.BuildConfig
import id.sakinah.taaruf.data.model.BiodataMendalam
import id.sakinah.taaruf.data.model.BlockedUserSummary
import id.sakinah.taaruf.data.model.CiriKarakter
import id.sakinah.taaruf.data.model.Gender
import id.sakinah.taaruf.data.model.Profile
import id.sakinah.taaruf.data.model.ProfileUpdatePayload
import id.sakinah.taaruf.data.model.QaAgama
import id.sakinah.taaruf.data.model.QaNikah
import id.sakinah.taaruf.data.model.QuranDetail
import id.sakinah.taaruf.data.model.SakinahConstants
import id.sakinah.taaruf.data.update.AppUpdateInfo
import id.sakinah.taaruf.domain.CvFormatter
import id.sakinah.taaruf.domain.PhotoImageHelper
import id.sakinah.taaruf.ui.components.LastActiveStatusRow
import id.sakinah.taaruf.ui.components.PhotoPreviewDialog
import id.sakinah.taaruf.ui.components.PlanTierBadge
import id.sakinah.taaruf.ui.components.ProfileAvatarCircle
import id.sakinah.taaruf.ui.components.SakinahCard
import id.sakinah.taaruf.ui.components.launchCustomTabUrl
import id.sakinah.taaruf.ui.components.SakinahDropdownField
import id.sakinah.taaruf.ui.components.SakinahHeroBanner
import id.sakinah.taaruf.ui.components.VerifiedBadge
import id.sakinah.taaruf.ui.theme.DangerRed
import id.sakinah.taaruf.ui.theme.SakinahBackground
import id.sakinah.taaruf.ui.theme.SakinahRose
import id.sakinah.taaruf.ui.theme.SakinahRoseBorder
import id.sakinah.taaruf.ui.theme.SakinahRoseDark
import id.sakinah.taaruf.ui.theme.SakinahRoseGlow
import id.sakinah.taaruf.ui.theme.SakinahSurface
import id.sakinah.taaruf.ui.theme.SakinahTeal
import id.sakinah.taaruf.ui.theme.SakinahTealDark
import id.sakinah.taaruf.ui.theme.SakinahTealGlow
import id.sakinah.taaruf.ui.theme.SakinahTealSoft
import id.sakinah.taaruf.ui.theme.SakinahTextMuted
import id.sakinah.taaruf.ui.theme.SakinahTextPrimary
import id.sakinah.taaruf.ui.theme.SakinahTextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    profile: Profile,
    blockedUsers: List<BlockedUserSummary>,
    isSaving: Boolean,
    availableUpdate: AppUpdateInfo?,
    isCheckingUpdate: Boolean,
    onSaveProfile: (ProfileUpdatePayload) -> Unit,
    onUnblockUser: (String) -> Unit,
    onOpenUpgrade: () -> Unit,
    onCheckForUpdate: () -> Unit,
    onShowMessage: (String) -> Unit,
    onSignOut: () -> Unit,
    isDeletingAccount: Boolean = false,
    deleteAccountError: String? = null,
    onClearDeleteAccountError: () -> Unit = {},
    onDeleteAccount: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    // State form lengkap (diinisialisasi berdasarkan profile.id agar tidak reset saat mengetik)
    var name by remember(profile.id) { mutableStateOf(profile.name) }
    var age by remember(profile.id) { mutableIntStateOf(profile.age) }
    var city by remember(profile.id) { mutableStateOf(profile.city) }
    var job by remember(profile.id) { mutableStateOf(profile.job) }
    var bio by remember(profile.id) { mutableStateOf(profile.bio) }
    var selectedInterests by remember(profile.id) { mutableStateOf(profile.interests) }
    var customInterest by remember { mutableStateOf("") }

    // Foto profil & Kontak Wali (khusus Akhwat)
    var photoUrl by remember(profile.id, profile.photoUrl) { mutableStateOf(profile.photoUrl) }
    var isProcessingPhoto by remember { mutableStateOf(false) }
    var showPhotoPreview by remember { mutableStateOf(false) }
    var waliName by remember(profile.id, profile.waliName) { mutableStateOf(profile.waliName) }
    var waliWhatsapp by remember(profile.id, profile.waliWhatsapp) { mutableStateOf(profile.waliWhatsapp) }

    // Pengaturan privasi
    var hideFullNameUntilMatch by remember(profile.id) { mutableStateOf(profile.hideFullNameUntilMatch) }
    var isActiveInExplore by remember(profile.id) { mutableStateOf(profile.isActive) }

    // Bagian 1: Ciri Fisik & Karakter Diri
    var tinggiCm by remember(profile.id) { mutableStateOf(profile.ciriKarakter.tinggiCm) }
    var beratKg by remember(profile.id) { mutableStateOf(profile.ciriKarakter.beratKg) }
    var bentukBadan by remember(profile.id) { mutableStateOf(profile.ciriKarakter.bentukBadan) }
    var panjangRambut by remember(profile.id) { mutableStateOf(profile.ciriKarakter.panjangRambut) }
    var jenisRambut by remember(profile.id) { mutableStateOf(profile.ciriKarakter.jenisRambut) }
    var warnaKulit by remember(profile.id) { mutableStateOf(profile.ciriKarakter.warnaKulit) }
    var kondisiEmosional by remember(profile.id) { mutableStateOf(profile.ciriKarakter.kondisiEmosional) }
    var keadaanSemangat by remember(profile.id) { mutableStateOf(profile.ciriKarakter.keadaanSemangat) }
    var keadaanKomunikasi by remember(profile.id) { mutableStateOf(profile.ciriKarakter.keadaanKomunikasi) }

    // Bagian 2: Biodata Mendalam & Detail Al-Qur'an
    var agamaIbadah by remember(profile.id) { mutableStateOf(profile.biodata.agamaIbadah) }
    var kemampuanBaca by remember(profile.id) { mutableStateOf(profile.quranDetail.kemampuanBaca) }
    var hafalanDisetorkan by remember(profile.id) { mutableStateOf(profile.quranDetail.hafalanDisetorkan) }
    var hafalanMurojaah by remember(profile.id) { mutableStateOf(profile.quranDetail.hafalanMurojaah) }
    var tilawahHarian by remember(profile.id) { mutableStateOf(profile.quranDetail.tilawahHarian) }
    var catatanQuran by remember(profile.id) { mutableStateOf(profile.quranDetail.catatan) }
    var pendidikan by remember(profile.id) { mutableStateOf(profile.biodata.pendidikan) }
    var amalSosial by remember(profile.id) { mutableStateOf(profile.biodata.amalSosial) }
    var rencanaMasaDepan by remember(profile.id) { mutableStateOf(profile.biodata.rencanaMasaDepan) }

    // Bagian 3: Tanya-Jawab Pemahaman Agama
    var prinsipAqidah by remember(profile.id) { mutableStateOf(profile.qaAgama.prinsipAqidah) }
    var amalanIbadah by remember(profile.id) { mutableStateOf(profile.qaAgama.amalanIbadah) }
    var manhajPendekatan by remember(profile.id) { mutableStateOf(profile.qaAgama.manhajPendekatan) }
    var ustadzFavorit by remember(profile.id) { mutableStateOf(profile.qaAgama.ustadzFavorit) }
    var kajianRutin by remember(profile.id) { mutableStateOf(profile.qaAgama.kajianRutin) }
    var ulamaRujukan by remember(profile.id) { mutableStateOf(profile.qaAgama.ulamaRujukan) }

    // Bagian 4: Target & Rencana Menikah
    var targetWaktuMenikah by remember(profile.id) { mutableStateOf(profile.qaNikah.targetWaktuMenikah) }
    var gambaranPasangan by remember(profile.id) { mutableStateOf(profile.qaNikah.gambaranPasangan) }
    var kriteriaUtama by remember(profile.id) { mutableStateOf(profile.qaNikah.kriteriaUtama) }
    var pandanganMonogamiPoligami by remember(profile.id) { mutableStateOf(profile.qaNikah.pandanganMonogamiPoligami) }
    var rencanaNafkahKeuangan by remember(profile.id) { mutableStateOf(profile.qaNikah.rencanaNafkahKeuangan) }
    var rencanaTempatTinggal by remember(profile.id) { mutableStateOf(profile.qaNikah.rencanaTempatTinggal) }
    var rencanaPeranPendidikanAnak by remember(profile.id) { mutableStateOf(profile.qaNikah.rencanaPeranPendidikanAnak) }

    fun currentDraftProfile(): Profile = profile.copy(
        name = name.trim(),
        age = age,
        city = city,
        job = job.trim(),
        bio = bio.trim(),
        interests = selectedInterests,
        photoUrl = photoUrl,
        waliName = if (profile.genderEnum == Gender.AKHWAT) waliName.trim() else "",
        waliWhatsapp = if (profile.genderEnum == Gender.AKHWAT) waliWhatsapp.trim() else "",
        hasWaliContact = profile.genderEnum == Gender.AKHWAT && waliWhatsapp.isNotBlank(),
        hideFullNameUntilMatch = hideFullNameUntilMatch,
        isActive = isActiveInExplore,
        ciriKarakter = CiriKarakter(
            tinggiCm = tinggiCm.trim(),
            beratKg = beratKg.trim(),
            bentukBadan = bentukBadan,
            panjangRambut = panjangRambut,
            jenisRambut = jenisRambut,
            warnaKulit = warnaKulit,
            kondisiEmosional = kondisiEmosional,
            keadaanSemangat = keadaanSemangat,
            keadaanKomunikasi = keadaanKomunikasi
        ),
        quranDetail = QuranDetail(
            kemampuanBaca = kemampuanBaca,
            hafalanDisetorkan = hafalanDisetorkan,
            hafalanMurojaah = hafalanMurojaah,
            tilawahHarian = tilawahHarian,
            catatan = catatanQuran.trim()
        ),
        biodata = BiodataMendalam(
            agamaIbadah = agamaIbadah.trim(),
            pendidikan = pendidikan.trim(),
            amalSosial = amalSosial.trim(),
            rencanaMasaDepan = rencanaMasaDepan.trim()
        ),
        qaAgama = QaAgama(
            prinsipAqidah = prinsipAqidah.trim(),
            amalanIbadah = amalanIbadah.trim(),
            manhajPendekatan = manhajPendekatan.trim(),
            ustadzFavorit = ustadzFavorit.trim(),
            kajianRutin = kajianRutin.trim(),
            ulamaRujukan = ulamaRujukan.trim()
        ),
        qaNikah = QaNikah(
            targetWaktuMenikah = targetWaktuMenikah.trim(),
            gambaranPasangan = gambaranPasangan.trim(),
            kriteriaUtama = kriteriaUtama.trim(),
            pandanganMonogamiPoligami = pandanganMonogamiPoligami.trim(),
            rencanaNafkahKeuangan = rencanaNafkahKeuangan.trim(),
            rencanaTempatTinggal = rencanaTempatTinggal.trim(),
            rencanaPeranPendidikanAnak = rencanaPeranPendidikanAnak.trim()
        )
    )

    fun saveChanges() {
        val draft = currentDraftProfile()
        onSaveProfile(
            ProfileUpdatePayload(
                name = draft.name,
                age = draft.age,
                city = draft.city,
                job = draft.job,
                bio = draft.bio,
                interests = draft.interests,
                ciriKarakter = draft.ciriKarakter,
                quranDetail = draft.quranDetail,
                biodata = draft.biodata,
                qaAgama = draft.qaAgama,
                qaNikah = draft.qaNikah,
                isActive = draft.isActive,
                hideFullNameUntilMatch = draft.hideFullNameUntilMatch,
                photoUrl = draft.photoUrl,
                waliName = draft.waliName,
                waliWhatsapp = draft.waliWhatsapp
            )
        )
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            isProcessingPhoto = true
            scope.launch {
                val encoded = withContext(Dispatchers.IO) {
                    runCatching { PhotoImageHelper.encodeImageUriToDataUrl(context, uri) }.getOrNull()
                }
                isProcessingPhoto = false
                if (encoded != null) {
                    photoUrl = encoded
                    onShowMessage("Foto profil dipilih. Ketuk 'Simpan Perubahan' di bawah untuk menyimpan.")
                } else {
                    onShowMessage("Gagal memproses foto. Silakan pilih berkas JPG atau PNG lainnya.")
                }
            }
        }
    }

    // Storage Access Framework untuk menyimpan CV Ta'aruf sebagai berkas .txt
    val saveTxtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            runCatching {
                val cvText = CvFormatter.formatTaarufCv(currentDraftProfile())
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(cvText.toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                onShowMessage("CV Ta'aruf berhasil disimpan sebagai berkas .txt.")
            }.onFailure {
                onShowMessage("Gagal menyimpan berkas CV Ta'aruf.")
            }
        }
    }

    if (showPhotoPreview && photoUrl.isNotBlank()) {
        PhotoPreviewDialog(
            photoUrl = photoUrl,
            name = name.ifBlank { profile.name },
            onDismiss = { showPhotoPreview = false }
        )
    }

    val ageOptions = remember { (SakinahConstants.MIN_AGE..SakinahConstants.MAX_AGE).map { "$it tahun" } }
    val heroGradient = if (profile.genderEnum == Gender.AKHWAT) {
        listOf(SakinahRoseDark, SakinahRose, SakinahRoseGlow)
    } else {
        listOf(SakinahTealDark, SakinahTeal, SakinahTealGlow)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Header Modern Akun, Foto Profil & Paket
        SakinahHeroBanner(gradientColors = heroGradient) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ProfileAvatarCircle(
                    initials = profile.avatarInitials(isMutualMatch = true),
                    gender = profile.genderEnum,
                    size = 68.dp,
                    photoUrl = photoUrl,
                    onClick = if (photoUrl.isNotBlank()) {
                        { showPhotoPreview = true }
                    } else {
                        { photoPickerLauncher.launch("image/*") }
                    }
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = name.ifBlank { profile.name },
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                        if (profile.isVerified) {
                            VerifiedBadge()
                        }
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "${profile.genderEnum.label} • $city • $age thn",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PlanTierBadge(plan = profile.planEnum)
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.White.copy(alpha = 0.18f)
                        ) {
                            LastActiveStatusRow(
                                lastActiveIso = profile.lastActiveAt,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { photoPickerLauncher.launch("image/*") },
                    enabled = !isProcessingPhoto && !isSaving,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = if (profile.genderEnum == Gender.AKHWAT) SakinahRose else SakinahTealDark
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                ) {
                    if (isProcessingPhoto) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.Rounded.AddAPhoto, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (photoUrl.isBlank()) "Unggah Foto" else "Ganti Foto",
                        style = MaterialTheme.typography.labelMedium
                    )
                }

                if (photoUrl.isNotBlank()) {
                    OutlinedButton(
                        onClick = {
                            photoUrl = ""
                            onShowMessage("Foto dihapus dari draf. Ketuk 'Simpan Perubahan' untuk menerapkan.")
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.7f)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "Hapus foto",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Hapus", color = Color.White, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Button(
                onClick = onOpenUpgrade,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White.copy(alpha = 0.22f),
                    contentColor = Color.White
                )
            ) {
                Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Kelola Paket Keanggotaan & Pembayaran")
            }
        }

        // Kontak Wali (Khusus Akhwat)
        if (profile.genderEnum == Gender.AKHWAT) {
            SakinahCard(
                containerColor = SakinahTealSoft.copy(alpha = 0.5f),
                borderColor = SakinahTeal.copy(alpha = 0.35f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = SakinahTeal,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Kontak WA Wali untuk Nadzor (Khusus Akhwat)",
                        style = MaterialTheme.typography.titleMedium,
                        color = SakinahTealDark
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Nomor WA Wali tidak ditampilkan di publik. Nomor hanya diberikan kepada calon Ikhwan yang saling cocok setelah melihat foto Anda dan mengajukan Hubungi Wali / Jadwal Nadzor.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SakinahTealDark
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = waliWhatsapp,
                    onValueChange = { raw ->
                        waliWhatsapp = raw.filter { it.isDigit() || it == '+' || it == ' ' || it == '-' }.take(20)
                    },
                    label = { Text("Nomor WhatsApp Wali") },
                    placeholder = { Text("Contoh: 081234567890") },
                    leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null, tint = SakinahTeal) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SakinahTeal,
                        unfocusedBorderColor = SakinahTeal.copy(alpha = 0.4f),
                        focusedContainerColor = SakinahSurface,
                        unfocusedContainerColor = SakinahSurface,
                        focusedLabelColor = SakinahTeal
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = waliName,
                    onValueChange = { waliName = it.take(80) },
                    label = { Text("Nama / Hubungan Wali (Opsional)") },
                    placeholder = { Text("Contoh: Bapak H. Ahmad (Ayah)") },
                    leadingIcon = { Icon(Icons.Rounded.SupervisorAccount, contentDescription = null, tint = SakinahTeal) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SakinahTeal,
                        unfocusedBorderColor = SakinahTeal.copy(alpha = 0.4f),
                        focusedContainerColor = SakinahSurface,
                        unfocusedContainerColor = SakinahSurface,
                        focusedLabelColor = SakinahTeal
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Fitur Salin & Bagikan CV Ta'aruf
        SakinahCard {
            Text(
                text = "Salin & Bagikan CV Ta'aruf",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Merangkum seluruh 4 bagian biodata Anda menjadi teks rapi yang siap dikirim ke orang tua, wali, atau ustadz pembimbing.",
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val cv = CvFormatter.formatTaarufCv(currentDraftProfile())
                        clipboard.setText(AnnotatedString(cv))
                        onShowMessage("CV Ta'aruf berhasil disalin ke papan klip.")
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, SakinahTeal),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = SakinahTeal, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Salin", color = SakinahTeal, style = MaterialTheme.typography.labelMedium)
                }

                Button(
                    onClick = {
                        val cv = CvFormatter.formatTaarufCv(currentDraftProfile())
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "CV Ta'aruf Sakinah — ${name.trim()}")
                            putExtra(Intent.EXTRA_TEXT, cv)
                        }
                        context.startActivity(
                            Intent.createChooser(shareIntent, "Bagikan CV Ta'aruf ke Keluarga / Wali")
                        )
                    },
                    modifier = Modifier.weight(1.1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SakinahTeal),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Bagikan", style = MaterialTheme.typography.labelMedium)
                }

                OutlinedButton(
                    onClick = {
                        val fileName = CvFormatter.suggestedFileName(currentDraftProfile())
                        saveTxtLauncher.launch(fileName)
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, SakinahRose),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, tint = SakinahRose, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(".txt", color = SakinahRose, style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        // Pengaturan Privasi
        SakinahCard {
            Text(
                text = "Pengaturan Privasi",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(10.dp))

            PrivacyToggleRow(
                title = "Privasi Nama Inisial Sakinah (Aktif Otomatis)",
                subtitle = "Peserta lain melihat nama Anda sebagai ${Profile.formatSakinahInitialName(name)} sampai Anda mengizinkan permintaan lihat foto & nama asli.",
                checked = true,
                onCheckedChange = { hideFullNameUntilMatch = true }
            )

            HorizontalDivider(
                color = SakinahRoseBorder.copy(alpha = 0.6f),
                modifier = Modifier.padding(vertical = 10.dp)
            )

            PrivacyToggleRow(
                title = "Tampilkan profil saya di daftar Jelajahi",
                subtitle = "Nonaktifkan sementara jika Anda sedang beristirahat atau sudah fokus ta'aruf dengan satu calon.",
                checked = isActiveInExplore,
                onCheckedChange = { isActiveInExplore = it }
            )
        }

        // Informasi Dasar & Minat
        SakinahCard {
            Text(
                text = "Informasi Dasar & Minat",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(10.dp))

            ProfileTextField("Nama Panggilan / Lengkap", name, { name = it })
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SakinahDropdownField(
                    label = "Usia (${SakinahConstants.MIN_AGE}–${SakinahConstants.MAX_AGE})",
                    selectedValue = "$age tahun",
                    options = ageOptions,
                    onSelected = { label -> age = label.substringBefore(" ").toIntOrNull() ?: age },
                    modifier = Modifier.weight(0.9f)
                )
                SakinahDropdownField(
                    label = "Kota Domisili",
                    selectedValue = city,
                    options = SakinahConstants.INDONESIA_CITIES,
                    onSelected = { city = it },
                    modifier = Modifier.weight(1.2f)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            ProfileTextField("Profesi / Pekerjaan", job, { job = it })
            Spacer(modifier = Modifier.height(10.dp))
            ProfileTextField("Tentang Diri Singkat", bio, { bio = it }, minLines = 2, maxLines = 4)

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Minat & Aktivitas",
                style = MaterialTheme.typography.labelLarge,
                color = SakinahTextSecondary
            )
            Spacer(modifier = Modifier.height(6.dp))
            val allInterestOptions = remember(selectedInterests) {
                (SakinahConstants.SUGGESTED_INTERESTS + selectedInterests).distinct()
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                allInterestOptions.forEach { interest ->
                    val chosen = interest in selectedInterests
                    FilterChip(
                        selected = chosen,
                        onClick = {
                            selectedInterests = if (chosen) {
                                selectedInterests - interest
                            } else {
                                selectedInterests + interest
                            }
                        },
                        label = { Text(interest) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SakinahRose,
                            selectedLabelColor = Color.White,
                            containerColor = SakinahBackground
                        )
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = customInterest,
                    onValueChange = { customInterest = it },
                    placeholder = { Text("Tambah minat lainnya...") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = {
                        val trimmed = customInterest.trim()
                        if (trimmed.isNotEmpty() && trimmed !in selectedInterests) {
                            selectedInterests = selectedInterests + trimmed
                            customInterest = ""
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, SakinahRose)
                ) {
                    Text("Tambah", color = SakinahRose)
                }
            }
        }

        // BAGIAN 1: Ciri Fisik & Karakter Diri
        SakinahCard {
            Text(
                text = "1. Ciri Fisik & Karakter Diri",
                style = MaterialTheme.typography.titleMedium,
                color = SakinahRose
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ProfileTextField(
                    label = "Tinggi (cm)",
                    value = tinggiCm,
                    onValueChange = { tinggiCm = it.filter { ch -> ch.isDigit() }.take(3) },
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.weight(1f)
                )
                ProfileTextField(
                    label = "Berat (kg)",
                    value = beratKg,
                    onValueChange = { beratKg = it.filter { ch -> ch.isDigit() }.take(3) },
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))

            SakinahDropdownField(
                label = "Bentuk Badan",
                selectedValue = bentukBadan,
                options = SakinahConstants.BENTUK_BADAN_OPTIONS,
                onSelected = { bentukBadan = it }
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SakinahDropdownField(
                    label = "Panjang Rambut",
                    selectedValue = panjangRambut,
                    options = SakinahConstants.PANJANG_RAMBUT_OPTIONS,
                    onSelected = { panjangRambut = it },
                    modifier = Modifier.weight(1f)
                )
                SakinahDropdownField(
                    label = "Jenis Rambut",
                    selectedValue = jenisRambut,
                    options = SakinahConstants.JENIS_RAMBUT_OPTIONS,
                    onSelected = { jenisRambut = it },
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            SakinahDropdownField(
                label = "Warna Kulit",
                selectedValue = warnaKulit,
                options = SakinahConstants.WARNA_KULIT_OPTIONS,
                onSelected = { warnaKulit = it }
            )
            Spacer(modifier = Modifier.height(10.dp))
            SakinahDropdownField(
                label = "Kondisi Emosional",
                selectedValue = kondisiEmosional,
                options = SakinahConstants.KONDISI_EMOSIONAL_OPTIONS,
                onSelected = { kondisiEmosional = it }
            )
            Spacer(modifier = Modifier.height(10.dp))
            SakinahDropdownField(
                label = "Keadaan Semangat",
                selectedValue = keadaanSemangat,
                options = SakinahConstants.KEADAAN_SEMANGAT_OPTIONS,
                onSelected = { keadaanSemangat = it }
            )
            Spacer(modifier = Modifier.height(10.dp))
            SakinahDropdownField(
                label = "Keadaan Komunikasi",
                selectedValue = keadaanKomunikasi,
                options = SakinahConstants.KEADAAN_KOMUNIKASI_OPTIONS,
                onSelected = { keadaanKomunikasi = it }
            )
        }

        // BAGIAN 2: Biodata Mendalam & Detail Al-Qur'an
        SakinahCard {
            Text(
                text = "2. Biodata Mendalam & Detail Al-Qur'an",
                style = MaterialTheme.typography.titleMedium,
                color = SakinahTeal
            )
            Spacer(modifier = Modifier.height(10.dp))

            ProfileTextField("Agama & Ibadah", agamaIbadah, { agamaIbadah = it }, minLines = 2, maxLines = 4)
            Spacer(modifier = Modifier.height(10.dp))

            SakinahDropdownField(
                label = "Kemampuan Baca Al-Qur'an",
                selectedValue = kemampuanBaca,
                options = SakinahConstants.QURAN_KEMAMPUAN_BACA_OPTIONS,
                onSelected = { kemampuanBaca = it }
            )
            Spacer(modifier = Modifier.height(10.dp))
            SakinahDropdownField(
                label = "Hafalan Pernah Disetorkan",
                selectedValue = hafalanDisetorkan,
                options = SakinahConstants.QURAN_HAFALAN_OPTIONS,
                onSelected = { hafalanDisetorkan = it }
            )
            Spacer(modifier = Modifier.height(10.dp))
            SakinahDropdownField(
                label = "Hafalan Dimurojaah Rutin",
                selectedValue = hafalanMurojaah,
                options = SakinahConstants.QURAN_HAFALAN_OPTIONS,
                onSelected = { hafalanMurojaah = it }
            )
            Spacer(modifier = Modifier.height(10.dp))
            SakinahDropdownField(
                label = "Tilawah Rutin Harian",
                selectedValue = tilawahHarian,
                options = SakinahConstants.QURAN_TILAWAH_OPTIONS,
                onSelected = { tilawahHarian = it }
            )
            Spacer(modifier = Modifier.height(10.dp))
            ProfileTextField("Catatan Al-Qur'an", catatanQuran, { catatanQuran = it }, minLines = 2, maxLines = 3)
            Spacer(modifier = Modifier.height(10.dp))
            ProfileTextField("Ilmu Pengetahuan & Pendidikan", pendidikan, { pendidikan = it }, minLines = 2, maxLines = 4)
            Spacer(modifier = Modifier.height(10.dp))
            ProfileTextField("Amal Saleh & Kegiatan Sosial", amalSosial, { amalSosial = it }, minLines = 2, maxLines = 4)
            Spacer(modifier = Modifier.height(10.dp))
            ProfileTextField("Rencana Masa Depan, Target & Tujuan", rencanaMasaDepan, { rencanaMasaDepan = it }, minLines = 2, maxLines = 4)
        }

        // BAGIAN 3: Tanya-Jawab Pemahaman Agama
        SakinahCard {
            Text(
                text = "3. Tanya-Jawab Pemahaman Agama",
                style = MaterialTheme.typography.titleMedium,
                color = SakinahTeal
            )
            Spacer(modifier = Modifier.height(10.dp))

            ProfileTextField("Prinsip Aqidah", prinsipAqidah, { prinsipAqidah = it }, minLines = 2, maxLines = 4)
            Spacer(modifier = Modifier.height(10.dp))
            ProfileTextField("Amalan Ibadah Wajib & Sunnah", amalanIbadah, { amalanIbadah = it }, minLines = 2, maxLines = 4)
            Spacer(modifier = Modifier.height(10.dp))
            ProfileTextField("Manhaj & Pendekatan Agama", manhajPendekatan, { manhajPendekatan = it }, minLines = 2, maxLines = 4)
            Spacer(modifier = Modifier.height(10.dp))
            ProfileTextField("Ustadz yang Difavoritkan", ustadzFavorit, { ustadzFavorit = it }, minLines = 2, maxLines = 3)
            Spacer(modifier = Modifier.height(10.dp))
            ProfileTextField("Kajian Rutin yang Diikuti", kajianRutin, { kajianRutin = it }, minLines = 2, maxLines = 3)
            Spacer(modifier = Modifier.height(10.dp))
            ProfileTextField("Ulama Besar Zaman Ini yang Dijadikan Rujukan", ulamaRujukan, { ulamaRujukan = it }, minLines = 2, maxLines = 3)
        }

        // BAGIAN 4: Target & Rencana Menikah
        SakinahCard {
            Text(
                text = "4. Target & Rencana Menikah",
                style = MaterialTheme.typography.titleMedium,
                color = SakinahRose
            )
            Spacer(modifier = Modifier.height(10.dp))

            ProfileTextField("Target Waktu Menikah", targetWaktuMenikah, { targetWaktuMenikah = it })
            Spacer(modifier = Modifier.height(10.dp))
            ProfileTextField("Gambaran Pasangan yang Diinginkan", gambaranPasangan, { gambaranPasangan = it }, minLines = 2, maxLines = 4)
            Spacer(modifier = Modifier.height(10.dp))
            ProfileTextField("Kriteria Utama Calon", kriteriaUtama, { kriteriaUtama = it }, minLines = 2, maxLines = 4)
            Spacer(modifier = Modifier.height(10.dp))
            SakinahDropdownField(
                label = "Pandangan Monogami / Poligami",
                selectedValue = pandanganMonogamiPoligami,
                options = SakinahConstants.MONOGAMI_POLIGAMI_OPTIONS,
                onSelected = { pandanganMonogamiPoligami = it }
            )
            Spacer(modifier = Modifier.height(10.dp))
            ProfileTextField("Rencana Nafkah & Keuangan", rencanaNafkahKeuangan, { rencanaNafkahKeuangan = it }, minLines = 2, maxLines = 4)
            Spacer(modifier = Modifier.height(10.dp))
            ProfileTextField("Rencana Tempat Tinggal", rencanaTempatTinggal, { rencanaTempatTinggal = it }, minLines = 2, maxLines = 3)
            Spacer(modifier = Modifier.height(10.dp))
            ProfileTextField("Rencana Peran & Pendidikan Anak", rencanaPeranPendidikanAnak, { rencanaPeranPendidikanAnak = it }, minLines = 2, maxLines = 4)
        }

        // Tombol Simpan Perubahan Profil
        Button(
            onClick = { saveChanges() },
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
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            } else {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text("Simpan Perubahan Profil & Privasi", style = MaterialTheme.typography.labelLarge)
        }

        // Daftar Akun yang Diblokir dengan tombol Buka Blokir
        SakinahCard {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Block, contentDescription = null, tint = DangerRed, modifier = Modifier.size(20.dp))
                Text(
                    text = "Daftar Akun yang Diblokir (${blockedUsers.size})",
                    style = MaterialTheme.typography.titleMedium
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            if (blockedUsers.isEmpty()) {
                Text(
                    text = "Tidak ada akun yang sedang Anda blokir.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SakinahTextMuted
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    blockedUsers.forEach { blocked ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(SakinahBackground, RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = blocked.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = SakinahTextPrimary
                                )
                                if (blocked.city.isNotBlank()) {
                                    Text(
                                        text = blocked.city,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SakinahTextMuted
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = { onUnblockUser(blocked.blockedId) },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, SakinahTeal),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text("Buka Blokir", color = SakinahTeal, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }

        // Versi & Pembaruan Aplikasi (khusus distribusi APK langsung; di Play Store ditangani Google Play)
        if (!BuildConfig.IS_PLAY_STORE_BUILD) SakinahCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            tint = SakinahTeal,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Pembaruan Aplikasi",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (availableUpdate != null) {
                            "Versi terbaru v${availableUpdate.versionName} tersedia! (Terpasang: v${BuildConfig.VERSION_NAME})"
                        } else {
                            "Terpasang: Sakinah v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (availableUpdate != null) SakinahRose else SakinahTextMuted
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedButton(
                    onClick = onCheckForUpdate,
                    enabled = !isCheckingUpdate,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (availableUpdate != null) SakinahRose else SakinahTeal),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    if (isCheckingUpdate) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(15.dp),
                            strokeWidth = 2.dp,
                            color = SakinahTeal
                        )
                    } else {
                        Text(
                            text = if (availableUpdate != null) "Perbarui" else "Cek Update",
                            color = if (availableUpdate != null) SakinahRose else SakinahTeal,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }

        // Kebijakan Privasi & Penghapusan Akun (Kepatuhan Google Play Store)
        var showDeleteAccountDialog by remember { mutableStateOf(false) }
        var deletePassword by remember { mutableStateOf("") }

        SakinahCard {
            Text(
                text = "Kebijakan Privasi & Akun",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Sakinah menjaga privasi biodata, foto, dan kontak wali Anda. Anda dapat membaca Kebijakan Privasi atau menghapus akun beserta seluruh data secara permanen kapan saja.",
                style = MaterialTheme.typography.bodySmall,
                color = SakinahTextMuted
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { launchCustomTabUrl(context, BuildConfig.PRIVACY_POLICY_URL) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, SakinahTeal.copy(alpha = 0.5f))
                ) {
                    Icon(Icons.Rounded.Policy, contentDescription = null, tint = SakinahTeal, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Kebijakan Privasi", color = SakinahTeal, style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = {
                        onClearDeleteAccountError()
                        deletePassword = ""
                        showDeleteAccountDialog = true
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.5f))
                ) {
                    Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = DangerRed, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Hapus Akun", color = DangerRed, style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        if (showDeleteAccountDialog) {
            AlertDialog(
                onDismissRequest = {
                    if (!isDeletingAccount) {
                        showDeleteAccountDialog = false
                        onClearDeleteAccountError()
                    }
                },
                containerColor = SakinahSurface,
                shape = RoundedCornerShape(22.dp),
                title = {
                    Text(
                        text = "Hapus Akun Permanen?",
                        style = MaterialTheme.typography.titleLarge,
                        color = DangerRed,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Seluruh biodata, foto profil, daftar suka/cocok, riwayat obrolan, jadwal Nadzor, dan catatan pribadi Anda akan dihapus permanen dan tidak dapat dipulihkan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SakinahTextPrimary
                        )
                        OutlinedTextField(
                            value = deletePassword,
                            onValueChange = {
                                deletePassword = it
                                if (deleteAccountError != null) onClearDeleteAccountError()
                            },
                            label = { Text("Masukkan kata sandi Anda") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            enabled = !isDeletingAccount,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (!deleteAccountError.isNullOrBlank()) {
                            Text(
                                text = deleteAccountError,
                                style = MaterialTheme.typography.bodySmall,
                                color = DangerRed
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = { onDeleteAccount(deletePassword) },
                        enabled = !isDeletingAccount && deletePassword.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DangerRed)
                    ) {
                        if (isDeletingAccount) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                        } else {
                            Text("Ya, Hapus Permanen")
                        }
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            showDeleteAccountDialog = false
                            onClearDeleteAccountError()
                        },
                        enabled = !isDeletingAccount
                    ) {
                        Text("Batal")
                    }
                }
            )
        }

        // Keluar Akun
        OutlinedButton(
            onClick = onSignOut,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.45f))
        ) {
            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = DangerRed, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Keluar dari Akun", color = DangerRed)
        }

        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Composable
private fun PrivacyToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = SakinahTextPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = SakinahTextMuted
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = SakinahRose
            )
        )
    }
}

@Composable
private fun ProfileTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    minLines: Int = 1,
    maxLines: Int = 1,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        minLines = minLines,
        maxLines = maxLines,
        singleLine = minLines == 1 && maxLines == 1,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = SakinahRose,
            unfocusedBorderColor = SakinahRoseBorder,
            focusedContainerColor = SakinahSurface,
            unfocusedContainerColor = SakinahSurface,
            focusedLabelColor = SakinahRose,
            unfocusedLabelColor = SakinahTextSecondary
        ),
        modifier = modifier.fillMaxWidth()
    )
}
