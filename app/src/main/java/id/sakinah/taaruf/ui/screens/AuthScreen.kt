package id.sakinah.taaruf.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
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
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import id.sakinah.taaruf.ui.components.SakinahCard
import id.sakinah.taaruf.ui.components.SakinahDropdownField
import id.sakinah.taaruf.ui.theme.DangerRed
import id.sakinah.taaruf.ui.theme.DangerRedSoft
import id.sakinah.taaruf.ui.theme.SakinahBackground
import id.sakinah.taaruf.ui.theme.SakinahRose
import id.sakinah.taaruf.ui.theme.SakinahRoseBorder
import id.sakinah.taaruf.ui.theme.SakinahSurface
import id.sakinah.taaruf.ui.theme.SakinahTeal
import id.sakinah.taaruf.ui.theme.SakinahTealDark
import id.sakinah.taaruf.ui.theme.SakinahTealSoft
import id.sakinah.taaruf.ui.theme.SakinahTextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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
        city: String
    ) -> Unit,
    onSignInDemo: (Gender) -> Unit,
    onSignInDemoSuperAdmin: () -> Unit
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Masuk, 1 = Daftar
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }

    // Field khusus pendaftaran
    var name by rememberSaveable { mutableStateOf("") }
    var gender by rememberSaveable { mutableStateOf(Gender.IKHWAN) }
    var selectedAge by rememberSaveable { mutableIntStateOf(25) }
    var selectedCity by rememberSaveable { mutableStateOf("Bandung") }

    val ageOptions = remember { (SakinahConstants.MIN_AGE..SakinahConstants.MAX_AGE).map { "$it tahun" } }
    val scrollState = rememberScrollState()
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()

    val nameBringIntoView = remember { BringIntoViewRequester() }
    val emailBringIntoView = remember { BringIntoViewRequester() }
    val passwordBringIntoView = remember { BringIntoViewRequester() }

    fun submitForm() {
        focusManager.clearFocus()
        if (selectedTab == 0) {
            onSignIn(email, password)
        } else {
            onSignUp(email, password, name, gender, selectedAge, selectedCity)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SakinahBackground)
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(modifier = Modifier.height(4.dp))

        // Header Brand Sakinah
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(SakinahRose, Color(0xFFF43F5E)))),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Favorite,
                contentDescription = "Logo Sakinah",
                tint = Color.White,
                modifier = Modifier.size(36.dp)
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "Sakinah",
                style = MaterialTheme.typography.headlineLarge,
                color = SakinahRose
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Ikhtiar Ta'aruf Islami yang Sopan, Amanah & Terarah",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
        }

        // Banner Mode Demo Lokal jika CPANEL_API_URL & SUPABASE_URL belum diisi
        if (isDemoMode) {
            Surface(
                shape = RoundedCornerShape(16.dp),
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
                        text = "CPANEL_API_URL dan SUPABASE_URL belum diisi pada local.properties. Coba cepat sebagai peserta atau Super Admin (admin@sakinah.id / admin123) untuk melihat seluruh data peserta.",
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

        SakinahCard {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = SakinahSurface,
                contentColor = SakinahRose,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = SakinahRose
                    )
                }
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = {
                        selectedTab = 0
                        onClearError()
                    },
                    text = {
                        Text(
                            "Masuk",
                            fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = {
                        selectedTab = 1
                        onClearError()
                    },
                    text = {
                        Text(
                            "Daftar Baru",
                            fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                )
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
                focusedLabelColor = SakinahRose,
                unfocusedLabelColor = SakinahTextSecondary
            )

            if (selectedTab == 1) {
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
                    shape = RoundedCornerShape(12.dp),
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
                                    text = item.label,
                                    modifier = Modifier.fillMaxWidth(),
                                    textAlign = TextAlign.Center
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = if (item == Gender.AKHWAT) SakinahRose else SakinahTeal,
                                selectedLabelColor = Color.White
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
                        label = "Usia (15–60)",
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
                shape = RoundedCornerShape(12.dp),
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
                shape = RoundedCornerShape(12.dp),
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
                enabled = !isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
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
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 12.dp)
        )

        // Ruang ekstra di bawah agar kolom terakhir & tombol daftar selalu lega di atas keyboard
        Spacer(modifier = Modifier.height(48.dp))
    }
}
