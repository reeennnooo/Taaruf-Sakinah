package id.sakinah.taaruf.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.Payment
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.sakinah.taaruf.data.model.AdminPaymentItem
import id.sakinah.taaruf.data.model.AdminReportItem
import id.sakinah.taaruf.data.model.Gender
import id.sakinah.taaruf.data.model.PlanTier
import id.sakinah.taaruf.data.model.Profile
import id.sakinah.taaruf.data.model.SakinahConstants
import id.sakinah.taaruf.domain.ActivityStatusFormatter
import id.sakinah.taaruf.domain.CvFormatter
import id.sakinah.taaruf.domain.PhotoImageHelper
import id.sakinah.taaruf.ui.components.LastActiveStatusRow
import id.sakinah.taaruf.ui.components.PhotoPreviewDialog
import id.sakinah.taaruf.ui.components.PlanTierBadge
import id.sakinah.taaruf.ui.components.ProfileAvatarCircle
import id.sakinah.taaruf.ui.components.SakinahCard
import id.sakinah.taaruf.ui.components.SakinahDropdownField
import id.sakinah.taaruf.ui.components.SakinahHeroBanner
import id.sakinah.taaruf.ui.components.VerifiedBadge
import id.sakinah.taaruf.ui.state.SakinahUiState
import id.sakinah.taaruf.ui.theme.ActiveGreen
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
import id.sakinah.taaruf.ui.theme.SakinahTealGlow
import id.sakinah.taaruf.ui.theme.SakinahTealSoft
import id.sakinah.taaruf.ui.theme.SakinahTextMuted
import id.sakinah.taaruf.ui.theme.SakinahTextPrimary
import id.sakinah.taaruf.ui.theme.SakinahTextSecondary
import id.sakinah.taaruf.ui.theme.WarningAmber
import id.sakinah.taaruf.ui.theme.WarningAmberSoft
import id.sakinah.taaruf.ui.theme.WhatsAppGreen
import id.sakinah.taaruf.ui.theme.WhatsAppGreenSoft

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SuperAdminScreen(
    state: SakinahUiState,
    onSearchQueryChange: (String) -> Unit,
    onGenderFilterChange: (String) -> Unit,
    onCityFilterChange: (String) -> Unit,
    onPlanFilterChange: (String) -> Unit,
    onVerifiedFilterChange: (String) -> Unit,
    onResetFilters: () -> Unit,
    onViewFullBiodata: (Profile) -> Unit,
    onUpdateParticipant: (userId: String, isVerified: Boolean, planTier: PlanTier, isActive: Boolean, unblockChat: Boolean) -> Unit,
    onUpdateReportStatus: (reportId: String, status: String) -> Unit,
    onOpenChangePassword: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Peserta, 1 = Laporan, 2 = Pembayaran
    var showFilters by rememberSaveable { mutableStateOf(false) }
    var manageTarget by remember { mutableStateOf<Profile?>(null) }

    val allParticipants = state.adminParticipants
    val filteredParticipants = state.filteredAdminParticipants
    val ikhwanCount = remember(allParticipants) { allParticipants.count { it.genderEnum == Gender.IKHWAN } }
    val akhwatCount = remember(allParticipants) { allParticipants.count { it.genderEnum == Gender.AKHWAT } }
    val verifiedCount = remember(allParticipants) { allParticipants.count { it.isVerified } }
    val activeCount = remember(allParticipants) { allParticipants.count { it.isActive } }
    val memberCount = remember(allParticipants) {
        allParticipants.count {
            it.planEnum == PlanTier.MEMBER_50 ||
                it.planEnum == PlanTier.MEMBER_100 ||
                it.planEnum == PlanTier.MEMBER_200
        }
    }
    val vipCount = remember(allParticipants) { allParticipants.count { it.planEnum == PlanTier.VIP } }
    val chatBlockedCount = remember(allParticipants) { allParticipants.count { it.isChatBlocked } }
    val pendingReportsCount = remember(state.adminReports) {
        state.adminReports.count { it.status == "pending" }
    }
    val settledRevenue = remember(state.adminPayments) {
        state.adminPayments
            .filter { it.order.status == "settlement" || it.order.status == "capture" }
            .sumOf { it.order.amount }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Banner Pengantar Super Admin
        SakinahHeroBanner(
            gradientColors = listOf(SakinahTealDark, SakinahTeal, SakinahTealGlow),
            contentPadding = PaddingValues(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AdminPanelSettings,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Dasbor Super Admin Sakinah",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Pantau seluruh peserta Ikhwan & Akhwat, foto, kontak wali, verifikasi, buka blokir obrolan, laporan, serta transaksi Midtrans.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                }
                OutlinedButton(
                    onClick = onOpenChangePassword,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.8f)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Key,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Ganti Kata Sandi Super Admin",
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Ringkasan Statistik 2x2
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AdminStatCard(
                title = "Total Peserta",
                value = "${allParticipants.size}",
                subtitle = "$ikhwanCount Ikhwan • $akhwatCount Akhwat",
                accentColor = SakinahRose,
                modifier = Modifier.weight(1f)
            )
            AdminStatCard(
                title = "Verifikasi & Aktif",
                value = "$verifiedCount",
                subtitle = "Terverifikasi • $activeCount aktif",
                accentColor = SakinahTeal,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AdminStatCard(
                title = "Member & VIP",
                value = "${memberCount + vipCount}",
                subtitle = "$memberCount Member • $vipCount VIP",
                accentColor = WarningAmber,
                modifier = Modifier.weight(1f)
            )
            AdminStatCard(
                title = "Moderasi & Cocok",
                value = "${state.adminTotalMutualMatches}",
                subtitle = "$pendingReportsCount laporan • $chatBlockedCount chat diblokir",
                accentColor = if (pendingReportsCount > 0 || chatBlockedCount > 0) DangerRed else SakinahTeal,
                modifier = Modifier.weight(1f)
            )
        }

        // Tab Utama Super Admin
        SakinahCard(contentPadding = PaddingValues(0.dp)) {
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
                    onClick = { selectedTab = 0 },
                    text = {
                        Text(
                            text = "Peserta (${allParticipants.size})",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    icon = { Icon(Icons.Rounded.People, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = {
                        Text(
                            text = "Laporan (${state.adminReports.size})",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    icon = { Icon(Icons.Rounded.Flag, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = {
                        Text(
                            text = "Bayar (${state.adminPayments.size})",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = if (selectedTab == 2) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    icon = { Icon(Icons.Rounded.Payment, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
            }
        }

        if (state.isAdminLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 40.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = SakinahRose)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Memuat seluruh data peserta...", style = MaterialTheme.typography.bodyMedium)
                }
            }
        } else {
            when (selectedTab) {
                0 -> {
                    // Pencarian & Toggle Filter Semua Peserta
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = state.adminSearchQuery,
                            onValueChange = onSearchQueryChange,
                            placeholder = { Text("Cari nama, email, kota, profesi, biodata...") },
                            leadingIcon = {
                                Icon(Icons.Rounded.Search, contentDescription = null, tint = SakinahRose)
                            },
                            trailingIcon = {
                                if (state.adminSearchQuery.isNotEmpty()) {
                                    IconButton(onClick = { onSearchQueryChange("") }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Hapus pencarian")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = SakinahRose,
                                unfocusedBorderColor = SakinahRoseBorder,
                                focusedContainerColor = SakinahSurface,
                                unfocusedContainerColor = SakinahSurface
                            ),
                            modifier = Modifier.weight(1f)
                        )

                        Surface(
                            onClick = { showFilters = !showFilters },
                            shape = RoundedCornerShape(14.dp),
                            color = if (showFilters) SakinahRose else SakinahSurface,
                            border = BorderStroke(1.dp, if (showFilters) SakinahRose else SakinahRoseBorder)
                        ) {
                            Box(
                                modifier = Modifier.size(52.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FilterList,
                                    contentDescription = "Filter peserta",
                                    tint = if (showFilters) Color.White else SakinahRose
                                )
                            }
                        }
                    }

                    AnimatedVisibility(visible = showFilters) {
                        SakinahCard(contentPadding = PaddingValues(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Filter Data Peserta", style = MaterialTheme.typography.titleSmall)
                                TextButton(onClick = onResetFilters) {
                                    Text("Reset", color = SakinahRose)
                                }
                            }

                            Text("Jenis Kelamin", style = MaterialTheme.typography.labelMedium, color = SakinahTextSecondary)
                            Spacer(modifier = Modifier.height(4.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("Semua", "Ikhwan", "Akhwat").forEach { item ->
                                    FilterChip(
                                        selected = state.adminGenderFilter == item,
                                        onClick = { onGenderFilterChange(item) },
                                        label = { Text(item) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = SakinahTeal,
                                            selectedLabelColor = Color.White,
                                            containerColor = SakinahBackground
                                        )
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            SakinahDropdownField(
                                label = "Kota Domisili",
                                selectedValue = state.adminCityFilter,
                                options = SakinahConstants.FILTER_CITIES,
                                onSelected = onCityFilterChange
                            )

                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Paket Keanggotaan", style = MaterialTheme.typography.labelMedium, color = SakinahTextSecondary)
                            Spacer(modifier = Modifier.height(4.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("Semua", "Gratis", "Member 50 Rb", "Member 100 Rb", "Member 200 Rb", "VIP 500 Rb").forEach { item ->
                                    FilterChip(
                                        selected = state.adminPlanFilter == item,
                                        onClick = { onPlanFilterChange(item) },
                                        label = { Text(item) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = SakinahRose,
                                            selectedLabelColor = Color.White,
                                            containerColor = SakinahBackground
                                        )
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Status Verifikasi & Moderasi Chat", style = MaterialTheme.typography.labelMedium, color = SakinahTextSecondary)
                            Spacer(modifier = Modifier.height(4.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("Semua", "Terverifikasi", "Belum Verifikasi", "Chat Diblokir").forEach { item ->
                                    FilterChip(
                                        selected = state.adminVerifiedFilter == item,
                                        onClick = { onVerifiedFilterChange(item) },
                                        label = { Text(item) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = if (item == "Chat Diblokir") DangerRed else SakinahTeal,
                                            selectedLabelColor = Color.White,
                                            containerColor = SakinahBackground
                                        )
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Menampilkan ${filteredParticipants.size} dari ${allParticipants.size} peserta",
                            style = MaterialTheme.typography.bodySmall,
                            color = SakinahTextSecondary
                        )
                    }

                    if (filteredParticipants.isEmpty()) {
                        SakinahCard {
                            Text(
                                text = "Tidak ada data peserta yang sesuai dengan filter pencarian.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SakinahTextMuted
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            filteredParticipants.forEach { participant ->
                                AdminParticipantCard(
                                    profile = participant,
                                    email = state.adminParticipantEmails[participant.id].orEmpty(),
                                    onViewBiodata = { onViewFullBiodata(participant) },
                                    onManage = { manageTarget = participant },
                                    onCopyCv = {
                                        val cv = CvFormatter.formatTaarufCv(participant)
                                        clipboard.setText(AnnotatedString(cv))
                                        onShowMessage("CV Ta'aruf ${participant.name} berhasil disalin.")
                                    }
                                )
                            }
                        }
                    }
                }

                1 -> {
                    if (state.adminReports.isEmpty()) {
                        SakinahCard {
                            Text(
                                text = "Belum ada laporan moderasi dari peserta.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SakinahTextMuted
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            state.adminReports.forEach { report ->
                                AdminReportCard(
                                    report = report,
                                    onMarkReviewed = { onUpdateReportStatus(report.id, "reviewed") },
                                    onMarkResolved = { onUpdateReportStatus(report.id, "resolved") }
                                )
                            }
                        }
                    }
                }

                2 -> {
                    SakinahCard(
                        containerColor = SakinahSurface,
                        borderColor = SakinahTeal.copy(alpha = 0.4f)
                    ) {
                        Text(
                            text = "Total Pembayaran Terkonfirmasi",
                            style = MaterialTheme.typography.labelMedium,
                            color = SakinahTextSecondary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = ActivityStatusFormatter.formatRupiah(settledRevenue),
                            style = MaterialTheme.typography.headlineMedium,
                            color = SakinahTeal,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (state.adminPayments.isEmpty()) {
                        SakinahCard {
                            Text(
                                text = "Belum ada riwayat transaksi pembayaran peserta.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SakinahTextMuted
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            state.adminPayments.forEach { item ->
                                AdminPaymentCard(item = item)
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }

    // Bottom Sheet Kelola Status Peserta (Verifikasi, Paket, Status Aktif, & Buka Blokir Chat)
    manageTarget?.let { target ->
        AdminManageParticipantSheet(
            profile = target,
            email = state.adminParticipantEmails[target.id].orEmpty(),
            isSaving = state.isAdminSaving,
            onDismiss = { manageTarget = null },
            onSave = { verified, plan, active, unblockChat ->
                onUpdateParticipant(target.id, verified, plan, active, unblockChat)
                manageTarget = null
            }
        )
    }
}

@Composable
private fun AdminStatCard(
    title: String,
    value: String,
    subtitle: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    SakinahCard(
        modifier = modifier,
        contentPadding = PaddingValues(12.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = SakinahTextMuted
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            color = accentColor,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = SakinahTextSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminParticipantCard(
    profile: Profile,
    email: String,
    onViewBiodata: () -> Unit,
    onManage: () -> Unit,
    onCopyCv: () -> Unit
) {
    var showPhotoPreview by remember { mutableStateOf(false) }

    if (showPhotoPreview && profile.hasPhoto) {
        PhotoPreviewDialog(
            photoUrl = profile.photoUrl,
            name = profile.name,
            onDismiss = { showPhotoPreview = false }
        )
    }

    SakinahCard(
        borderColor = if (profile.isActive) SakinahRoseBorder else DangerRed.copy(alpha = 0.45f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            ProfileAvatarCircle(
                initials = profile.avatarInitials(isMutualMatch = true),
                gender = profile.genderEnum,
                size = 54.dp,
                photoUrl = profile.photoUrl,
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
                        text = "${profile.name}, ${profile.age}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (profile.isVerified) {
                        VerifiedBadge()
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                LastActiveStatusRow(lastActiveIso = profile.lastActiveAt)

                if (email.isNotBlank()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Email,
                            contentDescription = null,
                            tint = SakinahTextMuted,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = email,
                            style = MaterialTheme.typography.bodySmall,
                            color = SakinahTextSecondary
                        )
                    }
                }

                if (profile.genderEnum == Gender.AKHWAT && profile.waliWhatsapp.isNotBlank()) {
                    Spacer(modifier = Modifier.height(5.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = WhatsAppGreenSoft
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Phone,
                                contentDescription = null,
                                tint = WhatsAppGreen,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = buildString {
                                    append("WA Wali: ")
                                    append(PhotoImageHelper.formatDisplayWhatsapp(profile.waliWhatsapp))
                                    if (profile.waliName.isNotBlank()) {
                                        append(" (${profile.waliName})")
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = WhatsAppGreen,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Lencana Status Lengkap (Gender, Paket, Status Aktif, Privasi)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (profile.genderEnum == Gender.AKHWAT) SakinahRoseSoft else SakinahTealSoft
            ) {
                Text(
                    text = profile.genderEnum.label,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (profile.genderEnum == Gender.AKHWAT) SakinahRoseDark else SakinahTealDark,
                    fontWeight = FontWeight.SemiBold
                )
            }

            PlanTierBadge(plan = profile.planEnum)

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (profile.isActive) SakinahTealSoft else DangerRedSoft
            ) {
                Text(
                    text = if (profile.isActive) "Aktif di Jelajahi" else "Nonaktif",
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (profile.isActive) ActiveGreen else DangerRed,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (profile.isChatBlocked) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = DangerRedSoft
                ) {
                    Text(
                        text = "Chat Diblokir",
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = DangerRed,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else if (profile.chatWarningCount > 0) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = WarningAmberSoft
                ) {
                    Text(
                        text = "Peringatan Chat ${profile.chatWarningCount}/${SakinahConstants.MAX_CHAT_WARNINGS}",
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = WarningAmber,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (profile.hideFullNameUntilMatch) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = WarningAmberSoft
                ) {
                    Text(
                        text = "Privasi Inisial",
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = WarningAmber,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Info Ringkas Lokasi, Profesi, Qur'an & Target Nikah
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = SakinahRose, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(3.dp))
                Text(profile.city, style = MaterialTheme.typography.bodySmall, color = SakinahTextPrimary)
            }
            if (profile.job.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.WorkOutline, contentDescription = null, tint = SakinahTeal, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = profile.job,
                        style = MaterialTheme.typography.bodySmall,
                        color = SakinahTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        val quranSummary = listOfNotNull(
            profile.quranDetail.kemampuanBaca.takeIf { it.isNotBlank() }?.let { "Baca: $it" },
            profile.quranDetail.hafalanDisetorkan.takeIf { it.isNotBlank() }?.let { "Hafalan: $it" },
            profile.qaNikah.targetWaktuMenikah.takeIf { it.isNotBlank() }?.let { "Target: $it" }
        ).joinToString(" • ")

        if (quranSummary.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = quranSummary,
                style = MaterialTheme.typography.bodySmall,
                color = SakinahTextMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = SakinahRoseBorder.copy(alpha = 0.6f))
        Spacer(modifier = Modifier.height(10.dp))

        // Tombol Aksi Admin
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onViewBiodata,
                modifier = Modifier.weight(1.25f),
                shape = RoundedCornerShape(11.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SakinahRose),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 9.dp)
            ) {
                Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text("Biodata Lengkap", style = MaterialTheme.typography.labelMedium, maxLines = 1)
            }

            OutlinedButton(
                onClick = onManage,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(11.dp),
                border = BorderStroke(1.dp, SakinahTeal),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 9.dp)
            ) {
                Icon(Icons.Rounded.ManageAccounts, contentDescription = null, tint = SakinahTeal, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Kelola", color = SakinahTeal, style = MaterialTheme.typography.labelMedium)
            }

            OutlinedButton(
                onClick = onCopyCv,
                shape = RoundedCornerShape(11.dp),
                border = BorderStroke(1.dp, SakinahRoseBorder),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 9.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = "Salin CV",
                    tint = SakinahTextSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun AdminReportCard(
    report: AdminReportItem,
    onMarkReviewed: () -> Unit,
    onMarkResolved: () -> Unit
) {
    val (statusLabel, bg, fg) = when (report.status.lowercase()) {
        "resolved" -> Triple("Selesai", SakinahTealSoft, ActiveGreen)
        "reviewed" -> Triple("Ditinjau", SakinahRoseSoft, SakinahRoseDark)
        else -> Triple("Menunggu", WarningAmberSoft, WarningAmber)
    }

    SakinahCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Terlapor: ${report.reportedName}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Surface(shape = RoundedCornerShape(999.dp), color = bg) {
                Text(
                    text = statusLabel,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = fg,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Pelapor: ${report.reporterName} • ${ActivityStatusFormatter.formatDateTime(report.createdAt)}",
            style = MaterialTheme.typography.labelSmall,
            color = SakinahTextMuted
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Alasan: ${report.reason}",
            style = MaterialTheme.typography.bodyMedium,
            color = SakinahTextPrimary,
            fontWeight = FontWeight.Medium
        )
        if (report.details.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = report.details,
                style = MaterialTheme.typography.bodySmall,
                color = SakinahTextSecondary
            )
        }

        if (report.status != "resolved") {
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (report.status == "pending") {
                    OutlinedButton(
                        onClick = onMarkReviewed,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, SakinahRose)
                    ) {
                        Text("Tandai Ditinjau", color = SakinahRose, style = MaterialTheme.typography.labelMedium)
                    }
                }
                Button(
                    onClick = onMarkResolved,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SakinahTeal)
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Selesaikan", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun AdminPaymentCard(item: AdminPaymentItem) {
    val order = item.order
    val (statusLabel, bg, fg) = when (order.status.lowercase()) {
        "settlement", "capture" -> Triple("Lunas", SakinahTealSoft, ActiveGreen)
        "pending" -> Triple("Menunggu", WarningAmberSoft, WarningAmber)
        "expire" -> Triple("Kedaluwarsa", DangerRedSoft, DangerRed)
        else -> Triple("Dibatalkan", DangerRedSoft, DangerRed)
    }

    SakinahCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.userName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                if (item.userEmail.isNotBlank()) {
                    Text(
                        text = item.userEmail,
                        style = MaterialTheme.typography.labelSmall,
                        color = SakinahTextMuted
                    )
                }
            }
            Surface(shape = RoundedCornerShape(999.dp), color = bg) {
                Text(
                    text = statusLabel,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = fg,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "${PlanTier.fromDb(order.targetTier).title} • ${ActivityStatusFormatter.formatRupiah(order.amount)}",
            style = MaterialTheme.typography.bodyMedium,
            color = SakinahTextPrimary,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = buildString {
                append(order.orderId)
                if (!order.paymentType.isNullOrBlank()) {
                    append(" • ")
                    append(order.paymentType.uppercase())
                }
                append(" • ")
                append(ActivityStatusFormatter.formatDateTime(order.createdAt))
            },
            style = MaterialTheme.typography.labelSmall,
            color = SakinahTextMuted
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AdminManageParticipantSheet(
    profile: Profile,
    email: String,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (isVerified: Boolean, planTier: PlanTier, isActive: Boolean, unblockChat: Boolean) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var isVerified by remember(profile.id) { mutableStateOf(profile.isVerified) }
    var selectedPlan by remember(profile.id) { mutableStateOf(profile.planEnum) }
    var isActive by remember(profile.id) { mutableStateOf(profile.isActive) }
    var unblockChat by remember(profile.id) { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SakinahBackground,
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
            Text(
                text = "Kelola Akun Peserta",
                style = MaterialTheme.typography.titleLarge
            )
            Column {
                Text(
                    text = "${profile.name} (${profile.genderEnum.label}, ${profile.age} th • ${profile.city})",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                if (email.isNotBlank()) {
                    Text(email, style = MaterialTheme.typography.bodySmall, color = SakinahTextMuted)
                }
            }

            if (profile.isChatBlocked || profile.chatWarningCount > 0) {
                SakinahCard(
                    containerColor = if (profile.isChatBlocked) DangerRedSoft else WarningAmberSoft,
                    borderColor = if (profile.isChatBlocked) DangerRed.copy(alpha = 0.45f) else WarningAmber.copy(alpha = 0.45f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (profile.isChatBlocked) {
                                    "Buka Blokir Obrolan & Reset Peringatan"
                                } else {
                                    "Reset Peringatan Chat (${profile.chatWarningCount}/${SakinahConstants.MAX_CHAT_WARNINGS})"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = if (profile.isChatBlocked) DangerRed else Color(0xFF92400E),
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (profile.isChatBlocked) {
                                    profile.chatBlockedReason.ifBlank {
                                        "Obrolan diblokir otomatis karena mengulangi pengiriman nomor telepon/WA. Aktifkan tombol ini untuk membuka kembali blokiran chat peserta."
                                    }
                                } else {
                                    "Peserta memiliki ${profile.chatWarningCount} catatan peringatan nomor telepon/WA. Aktifkan untuk mengatur ulang ke 0."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (profile.isChatBlocked) DangerRed else Color(0xFF92400E)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = unblockChat,
                            onCheckedChange = { unblockChat = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = SakinahTeal
                            )
                        )
                    }
                }
            }

            SakinahCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Lencana Terverifikasi", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Menandai bahwa identitas & biodata peserta telah diverifikasi admin.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Switch(
                        checked = isVerified,
                        onCheckedChange = { isVerified = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = SakinahTeal)
                    )
                }

                HorizontalDivider(
                    color = SakinahRoseBorder.copy(alpha = 0.6f),
                    modifier = Modifier.padding(vertical = 10.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Akun Aktif di Daftar Jelajahi", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Nonaktifkan sementara bila akun sedang ditangguhkan oleh moderasi.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Switch(
                        checked = isActive,
                        onCheckedChange = { isActive = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = SakinahRose)
                    )
                }
            }

            SakinahCard {
                Text("Paket Keanggotaan (5 Pilihan)", style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PlanTier.entries.forEach { tier ->
                        FilterChip(
                            selected = selectedPlan == tier,
                            onClick = { selectedPlan = tier },
                            label = { Text("${tier.title} (${tier.priceLabel})") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SakinahRose,
                                selectedLabelColor = Color.White,
                                containerColor = SakinahBackground
                            )
                        )
                    }
                }
            }

            Button(
                onClick = { onSave(isVerified, selectedPlan, isActive, unblockChat) },
                enabled = !isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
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
                }
                Text(
                    if (unblockChat && profile.isChatBlocked) {
                        "Buka Blokir Chat & Simpan"
                    } else {
                        "Simpan Perubahan Peserta"
                    }
                )
            }
        }
    }
}

@Composable
fun ChangePasswordDialog(
    isLoading: Boolean,
    errorMessage: String?,
    onClearError: () -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (currentPassword: String, newPassword: String, confirmPassword: String) -> Unit
) {
    var currentPassword by rememberSaveable { mutableStateOf("") }
    var newPassword by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }
    var showCurrent by rememberSaveable { mutableStateOf(false) }
    var showNew by rememberSaveable { mutableStateOf(false) }
    var showConfirm by rememberSaveable { mutableStateOf(false) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = SakinahTeal,
        unfocusedBorderColor = SakinahRoseBorder,
        focusedLabelColor = SakinahTeal,
        unfocusedLabelColor = SakinahTextSecondary
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SakinahSurface,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Key,
                contentDescription = null,
                tint = SakinahTeal
            )
        },
        title = {
            Text(
                text = "Ganti Kata Sandi Super Admin",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Masukkan kata sandi saat ini dan kata sandi baru (minimal 6 karakter). Sesi perangkat lain akan otomatis dikeluarkan demi keamanan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SakinahTextSecondary
                )

                if (!errorMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = DangerRedSoft,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMessage,
                            color = DangerRed,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = currentPassword,
                    onValueChange = {
                        currentPassword = it
                        onClearError()
                    },
                    label = { Text("Kata Sandi Saat Ini") },
                    leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = { showCurrent = !showCurrent }) {
                            Icon(
                                imageVector = if (showCurrent) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = "Tampilkan kata sandi saat ini"
                            )
                        }
                    },
                    visualTransformation = if (showCurrent) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = newPassword,
                    onValueChange = {
                        newPassword = it
                        onClearError()
                    },
                    label = { Text("Kata Sandi Baru") },
                    placeholder = { Text("Minimal 6 karakter") },
                    leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = { showNew = !showNew }) {
                            Icon(
                                imageVector = if (showNew) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = "Tampilkan kata sandi baru"
                            )
                        }
                    },
                    visualTransformation = if (showNew) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = {
                        confirmPassword = it
                        onClearError()
                    },
                    label = { Text("Konfirmasi Kata Sandi Baru") },
                    leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = { showConfirm = !showConfirm }) {
                            Icon(
                                imageVector = if (showConfirm) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = "Tampilkan konfirmasi kata sandi"
                            )
                        }
                    },
                    visualTransformation = if (showConfirm) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(currentPassword, newPassword, confirmPassword) },
                enabled = !isLoading,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SakinahTeal)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text("Simpan Kata Sandi")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isLoading) {
                Text("Batal", color = SakinahTextSecondary)
            }
        }
    )
}
