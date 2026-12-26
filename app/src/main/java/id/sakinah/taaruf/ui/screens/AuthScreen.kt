package id.sakinah.taaruf.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SupervisorAccount
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import id.sakinah.taaruf.data.model.Gender
import id.sakinah.taaruf.data.model.SakinahConstants
import id.sakinah.taaruf.domain.PhotoImageHelper
import id.sakinah.taaruf.ui.components.PhotoPreviewDialog
import id.sakinah.taaruf.ui.components.ProfileAvatarCircle
import id.sakinah.taaruf.ui.components.SakinahCard
import id.sakinah.taaruf.ui.components.SakinahDropdownField
import id.sakinah.taaruf.ui.components.FloralThemePickerBottomSheet
import id.sakinah.taaruf.ui.components.SakinahHeroBanner
import id.sakinah.taaruf.ui.theme.DangerRed
import id.sakinah.taaruf.ui.theme.DangerRedSoft
import id.sakinah.taaruf.ui.theme.LocalFloralTheme
import id.sakinah.taaruf.ui.theme.LocalOnSelectFloralTheme
import id.sakinah.taaruf.ui.theme.SakinahBackground
import id.sakinah.taaruf.ui.theme.SakinahRose
import id.sakinah.taaruf.ui.theme.SakinahRoseBorder
import id.sakinah.taaruf.ui.theme.SakinahRoseDark
import id.sakinah.taaruf.ui.theme.SakinahRoseGlow
import id.sakinah.taaruf.ui.theme.SakinahRoseSoft
import id.sakinah.taaruf.ui.theme.SakinahSurface
import id.sakinah.taaruf.ui.theme.SakinahSurfaceVariant
import id.sakinah.taaruf.ui.theme.SakinahTeal
import id.sakinah.taaruf.ui.theme.SakinahTealDark
import id.sakinah.taaruf.ui.theme.SakinahTealSoft
import id.sakinah.taaruf.ui.theme.SakinahTextMuted
import id.sakinah.taaruf.ui.theme.SakinahTextPrimary
import id.sakinah.taaruf.ui.theme.SakinahTextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AuthScreen(
    isDemoMode: Boolean,
    isLoading: Boolean,
    errorMessage: String?,
    onClearError: () -> Unit,
    onSignIn: (email: String, password: String) -> Unit,
    onSignUp: (
        email: String,
        password: String,
        name: String,
        gender: Gender,
        age: Int,
        city: String,
        photoUrl: String,
        waliName: String,
        waliWhatsapp: String
    ) -> Unit,
    onSignInDemo: (Gender) -> Unit,
    onSignInDemoSuperAdmin: () -> Unit
) {
    val context = LocalContext.current
    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Masuk, 1 = Daftar
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }

    // Field khusus pendaftaran
    var name by rememberSaveable { mutableStateOf("") }
    var gender by rememberSaveable { mutableStateOf(Gender.IKHWAN) }
    var selectedAge by rememberSaveable { mutableIntStateOf(25) }
    var selectedCity by rememberSaveable { mutableStateOf("Bandung") }
    var photoUrl by remember { mutableStateOf("") }
    var isProcessingPhoto by remember { mutableStateOf(false) }
    var photoError by remember { mutableStateOf<String?>(null) }
    var showPhotoPreview by remember { mutableStateOf(false) }

    // Field khusus Akhwat (Nomor WA Wali untuk Nadzor)
    var waliWhatsapp by rememberSaveable { mutableStateOf("") }
    var waliName by rememberSaveable { mutableStateOf("") }

    val ageOptions = remember { (SakinahConstants.MIN_AGE..SakinahConstants.MAX_AGE).map { "$it tahun" } }
    val scrollState = rememberScrollState()
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()

    val nameBringIntoView = remember { BringIntoViewRequester() }
    val waliWaBringIntoView = remember { BringIntoViewRequester() }
    val waliNameBringIntoView = remember { BringIntoViewRequester() }
    val emailBringIntoView = remember { BringIntoViewRequester() }
    val passwordBringIntoView = remember { BringIntoViewRequester() }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            isProcessingPhoto = true
            photoError = null
            scope.launch {
                val encoded = withContext(Dispatchers.IO) {
                    runCatching { PhotoImageHelper.encodeImageUriToDataUrl(context, uri) }.getOrNull()
                }
                isProcessingPhoto = false
                if (encoded != null) {
                    photoUrl = encoded
                } else {
                    photoError = "Gagal memproses foto. Silakan pilih foto JPG atau PNG lainnya."
                }
            }
        }
    }

    fun submitForm() {
        focusManager.clearFocus()
        if (selectedTab == 0) {
            onSignIn(email, password)
        } else {
            onSignUp(
                email,
                password,
                name,
                gender,
                selectedAge,
                selectedCity,
                photoUrl,
                if (gender == Gender.AKHWAT) waliName else "",
                if (gender == Gender.AKHWAT) waliWhatsapp else ""
            )
        }
    }

    if (showPhotoPreview && photoUrl.isNotBlank()) {
        PhotoPreviewDialog(
            photoUrl = photoUrl,
            name = name.ifBlank { "Foto Profil Anda" },
            onDismiss = { showPhotoPreview = false }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(scrollState)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        val floralTheme = LocalFloralTheme.current
        val onSelectFloralTheme = LocalOnSelectFloralTheme.current
        var showThemePicker by remember { mutableStateOf(false) }

        if (showThemePicker) {
            FloralThemePickerBottomSheet(
                currentTheme = floralTheme,
                onSelectTheme = onSelectFloralTheme,
                onDismiss = { showThemePicker = false }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Surface(
                onClick = { showThemePicker = true },
                shape = RoundedCornerShape(999.dp),
                color = SakinahSurface.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, floralTheme.border)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalFlorist,
                        contentDescription = null,
                        tint = floralTheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Tema: ${floralTheme.title}",
                        style = MaterialTheme.typography.labelMedium,
                        color = floralTheme.primaryDark,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Hero Header Modern Sakinah
        SakinahHeroBanner(
            gradientColors = LocalFloralTheme.current.heroGradient,
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 22.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    modifier = Modifier.size(64.dp),
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.22f),
                    border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.45f))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = "Logo Sakinah",
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Sakinah",
                    style = MaterialTheme.typography.headlineLarge,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Ikhtiar Ta'aruf Islami yang Sopan, Amanah & Terarah Menuju Nadzor Bersama Wali",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.92f),
                    textAlign = TextAlign.Center
                )
            }
        }

        // Banner Mode Demo Lokal jika CPANEL_API_URL & SUPABASE_URL belum diisi
        if (isDemoMode) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = SakinahTealSoft,
                border = BorderStroke(1.dp, SakinahTeal.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Mode Demo Lokal Aktif",
                        style = MaterialTheme.typography.titleSmall,
                        color = SakinahTealDark
                    )
                    Text(
                        text = "CPANEL_API_URL dan SUPABASE_URL belum diisi pada local.properties. Coba cepat sebagai peserta atau Super Admin (admin@sakinah.id / admin123).",
                        style = MaterialTheme.typography.bodySmall,
                        color = SakinahTealDark
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onSignInDemo(Gender.IKHWAN) },
                            enabled = !isLoading,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, SakinahTeal)
                        ) {
                            Text("Coba Ikhwan", color = SakinahTealDark)
                        }
                        OutlinedButton(
                            onClick = { onSignInDemo(Gender.AKHWAT) },
                            enabled = !isLoading,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, SakinahRose)
                        ) {
                            Text("Coba Akhwat", color = SakinahRose)
                        }
                    }
                    Button(
                        onClick = onSignInDemoSuperAdmin,
                        enabled = !isLoading,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SakinahTeal)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AdminPanelSettings,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Masuk sebagai Super Admin")
                    }
                }
            }
        }

        SakinahCard(contentPadding = PaddingValues(18.dp)) {
            // Segmented Pill Switcher Masuk / Daftar Baru
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SakinahSurfaceVariant,
                border = BorderStroke(1.dp, SakinahRoseBorder.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("Masuk", "Daftar Baru").forEachIndexed { idx, label ->
                        val active = selectedTab == idx
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(11.dp))
                                .clickable {
                                    selectedTab = idx
                                    onClearError()
                                },
                            shape = RoundedCornerShape(11.dp),
                            color = if (active) SakinahSurface else Color.Transparent,
                            shadowElevation = if (active) 2.dp else 0.dp
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) SakinahRose else SakinahTextSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 10.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (!errorMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = DangerRedSoft,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMessage,
                        color = DangerRed,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            val textFieldColors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = SakinahRose,
                unfocusedBorderColor = SakinahRoseBorder,
                focusedContainerColor = SakinahSurface,
                unfocusedContainerColor = SakinahSurface,
                focusedLabelColor = SakinahRose,
                unfocusedLabelColor = SakinahTextSecondary
            )

            if (selectedTab == 1) {
                // Bagian Unggah Foto Profil (untuk Ikhwan & Akhwat)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SakinahSurfaceVariant,
                    border = BorderStroke(1.dp, SakinahRoseBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val previewInitials = remember(name) {
                            val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
                            when {
                                parts.size >= 2 -> "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
                                parts.size == 1 -> "${parts[0].first().uppercaseChar()}"
                                else -> if (gender == Gender.AKHWAT) "AK" else "IK"
                            }
                        }
                        Box(contentAlignment = Alignment.Center) {
                            ProfileAvatarCircle(
                                initials = previewInitials,
                                gender = gender,
                                size = 72.dp,
                                photoUrl = photoUrl,
                                onClick = if (photoUrl.isNotBlank()) {
                                    { showPhotoPreview = true }
                                } else {
                                    { photoPickerLauncher.launch("image/*") }
                                }
                            )
                            if (isProcessingPhoto) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Foto Profil (${gender.label})",
                                style = MaterialTheme.typography.titleSmall,
                                color = SakinahTextPrimary
                            )
                            Text(
                                text = if (photoUrl.isBlank()) {
                                    "Unggah foto sopan & jelas untuk memudahkan proses ta'aruf dan nadzor."
                                } else {
                                    "Foto siap diunggah. Ketuk foto untuk memperbesar."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = SakinahTextSecondary
                            )
                            if (!photoError.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = photoError.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DangerRed
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        focusManager.clearFocus()
                                        photoPickerLauncher.launch("image/*")
                                    },
                                    enabled = !isProcessingPhoto && !isLoading,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, if (gender == Gender.AKHWAT) SakinahRose else SakinahTeal),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AddAPhoto,
                                        contentDescription = null,
                                        tint = if (gender == Gender.AKHWAT) SakinahRose else SakinahTeal,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (photoUrl.isBlank()) "Unggah Foto" else "Ganti Foto",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (gender == Gender.AKHWAT) SakinahRose else SakinahTeal
                                    )
                                }
                                if (photoUrl.isNotBlank()) {
                                    TextButton(
                                        onClick = { photoUrl = "" },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Hapus foto",
                                            tint = DangerRed,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text("Hapus", color = DangerRed, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        onClearError()
                    },
                    label = { Text("Nama Panggilan") },
                    placeholder = { Text("Contoh: Ahmad Fauzan atau Aisyah") },
                    leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                    ),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = textFieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .bringIntoViewRequester(nameBringIntoView)
                        .onFocusEvent { state ->
                            if (state.isFocused) {
                                scope.launch {
                                    delay(220)
                                    nameBringIntoView.bringIntoView()
                                }
                            }
                        }
                )
                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Jenis Kelamin",
                    style = MaterialTheme.typography.labelLarge,
                    color = SakinahTextSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Gender.entries.forEach { item ->
                        val selected = gender == item
                        FilterChip(
                            selected = selected,
                            onClick = {
                                focusManager.clearFocus()
                                gender = item
                            },
                            label = {
                                Text(
                                    text = if (item == Gender.IKHWAN) "Ikhwan (Laki-laki)" else "Akhwat (Perempuan)",
                                    modifier = Modifier.fillMaxWidth(),
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = if (item == Gender.AKHWAT) SakinahRose else SakinahTeal,
                                selectedLabelColor = Color.White,
                                containerColor = SakinahSurfaceVariant
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SakinahDropdownField(
                        label = "Usia (${SakinahConstants.MIN_AGE}–${SakinahConstants.MAX_AGE})",
                        selectedValue = "$selectedAge tahun",
                        options = ageOptions,
                        onSelected = { label ->
                            selectedAge = label.substringBefore(" ").toIntOrNull() ?: 25
                        },
                        modifier = Modifier.weight(0.9f)
                    )
                    SakinahDropdownField(
                        label = "Kota Domisili",
                        selectedValue = selectedCity,
                        options = SakinahConstants.INDONESIA_CITIES,
                        onSelected = { selectedCity = it },
                        modifier = Modifier.weight(1.2f)
                    )
                }

                // Kolom khusus Perempuan (Akhwat): Nomor WA Wali
                AnimatedVisibility(visible = gender == Gender.AKHWAT) {
                    Column {
                        Spacer(modifier = Modifier.height(14.dp))
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = SakinahTealSoft.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, SakinahTeal.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                        text = "Kontak WA Wali (Khusus Akhwat)",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = SakinahTealDark,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = "Nomor WA Wali dijaga rahasia & hanya ditampilkan kepada calon Ikhwan yang saling cocok setelah ia melihat foto Anda lalu meminta kontak wali atau menentukan waktu nadzor.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SakinahTealDark
                                )
                                OutlinedTextField(
                                    value = waliWhatsapp,
                                    onValueChange = { raw ->
                                        waliWhatsapp = raw.filter { it.isDigit() || it == '+' || it == ' ' || it == '-' }.take(20)
                                        onClearError()
                                    },
                                    label = { Text("Nomor WhatsApp Wali") },
                                    placeholder = { Text("Contoh: 081234567890") },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Phone, contentDescription = null, tint = SakinahTeal)
                                    },
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Phone,
                                        imeAction = ImeAction.Next
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                                    ),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = textFieldColors,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .bringIntoViewRequester(waliWaBringIntoView)
                                        .onFocusEvent { state ->
                                            if (state.isFocused) {
                                                scope.launch {
                                                    delay(220)
                                                    waliWaBringIntoView.bringIntoView()
                                                }
                                            }
                                        }
                                )
                                OutlinedTextField(
                                    value = waliName,
                                    onValueChange = {
                                        waliName = it.take(80)
                                        onClearError()
                                    },
                                    label = { Text("Nama / Hubungan Wali (Opsional)") },
                                    placeholder = { Text("Contoh: Bapak H. Ahmad (Ayah)") },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.SupervisorAccount, contentDescription = null, tint = SakinahTeal)
                                    },
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Words,
                                        imeAction = ImeAction.Next
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                                    ),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = textFieldColors,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .bringIntoViewRequester(waliNameBringIntoView)
                                        .onFocusEvent { state ->
                                            if (state.isFocused) {
                                                scope.launch {
                                                    delay(220)
                                                    waliNameBringIntoView.bringIntoView()
                                                }
                                            }
                                        }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }

            OutlinedTextField(
                value = email,
                onValueChange = {
                    email = it
                    onClearError()
                },
                label = { Text("Alamat Email") },
                placeholder = { Text("nama@email.com") },
                leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions(
                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                ),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = textFieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewRequester(emailBringIntoView)
                    .onFocusEvent { state ->
                        if (state.isFocused) {
                            scope.launch {
                                delay(220)
                                emailBringIntoView.bringIntoView()
                            }
                        }
                    }
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = password,
                onValueChange = {
                    password = it
                    onClearError()
                },
                label = { Text("Kata Sandi") },
                placeholder = { Text("Minimal 6 karakter") },
                leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                trailingIcon = {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = "Tampilkan atau sembunyikan kata sandi"
                        )
                    }
                },
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = { submitForm() }
                ),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = textFieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewRequester(passwordBringIntoView)
                    .onFocusEvent { state ->
                        if (state.isFocused) {
                            scope.launch {
                                delay(220)
                                passwordBringIntoView.bringIntoView()
                            }
                        }
                    }
            )

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = ::submitForm,
                enabled = !isLoading && !isProcessingPhoto,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SakinahRose)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                }
                Text(
                    text = if (selectedTab == 0) "Masuk ke Sakinah" else "Daftar & Mulai Ta'aruf",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        Text(
            text = "Dengan masuk atau mendaftar, Anda berkomitmen menjaga kejujuran biodata serta adab komunikasi Islami selama proses ta'aruf.",
            style = MaterialTheme.typography.bodySmall,
            color = SakinahTextMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 12.dp)
        )

        // Ruang ekstra di bawah agar kolom terakhir & tombol daftar selalu lega di atas keyboard
        Spacer(modifier = Modifier.height(56.dp))
    }
}
