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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import id.sakinah.taaruf.data.model.ExploreSortOption
import id.sakinah.taaruf.data.model.Profile
import id.sakinah.taaruf.data.model.SakinahConstants
import id.sakinah.taaruf.domain.CompatibilityCalculator
import id.sakinah.taaruf.ui.components.CompatibilityBadge
import id.sakinah.taaruf.ui.components.LastActiveStatusRow
import id.sakinah.taaruf.ui.components.PhotoAccessControl
import id.sakinah.taaruf.ui.components.PhotoPreviewDialog
import id.sakinah.taaruf.ui.components.PlanTierBadge
import id.sakinah.taaruf.ui.components.ProfileAvatarCircle
import id.sakinah.taaruf.ui.components.ProfileBiodataAccordion
import id.sakinah.taaruf.ui.components.SakinahCard
import id.sakinah.taaruf.ui.components.SakinahDropdownField
import id.sakinah.taaruf.ui.components.VerifiedBadge
import id.sakinah.taaruf.ui.state.SakinahUiState
import id.sakinah.taaruf.ui.theme.DangerRed
import id.sakinah.taaruf.ui.theme.SakinahBackground
import id.sakinah.taaruf.ui.theme.SakinahRose
import id.sakinah.taaruf.ui.theme.SakinahRoseBorder
import id.sakinah.taaruf.ui.theme.SakinahRoseDark
import id.sakinah.taaruf.ui.theme.SakinahRoseSoft
import id.sakinah.taaruf.ui.theme.SakinahSurface
import id.sakinah.taaruf.ui.theme.SakinahTeal
import id.sakinah.taaruf.ui.theme.SakinahTealSoft
import id.sakinah.taaruf.ui.theme.SakinahTextMuted
import id.sakinah.taaruf.ui.theme.SakinahTextPrimary
import id.sakinah.taaruf.ui.theme.SakinahTextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExploreScreen(
    state: SakinahUiState,
    onSearchQueryChange: (String) -> Unit,
    onCitySelected: (String) -> Unit,
    onMinAgeChange: (Int) -> Unit,
    onMaxAgeChange: (Int) -> Unit,
    onSortOptionChange: (ExploreSortOption) -> Unit,
    onResetFilters: () -> Unit,
    onRefresh: () -> Unit,
    onSkip: (Profile) -> Unit,
    onUndo: () -> Unit,
    onLike: (Profile) -> Unit,
    onReport: (Profile) -> Unit,
    onBlock: (Profile) -> Unit,
    onOpenUpgrade: () -> Unit,
    onBiodataViewed: (Profile) -> Unit = {}
) {
    val me = state.currentUser ?: return
    val candidates = state.filteredExploreCandidates
    val currentCandidate = candidates.firstOrNull()

    LaunchedEffect(currentCandidate?.id) {
        val target = currentCandidate ?: return@LaunchedEffect
        delay(2_000L)
        onBiodataViewed(target)
    }
    var showFilters by rememberSaveable { mutableStateOf(false) }

    val ageOptions = remember { (SakinahConstants.MIN_AGE..SakinahConstants.MAX_AGE).map { "$it th" } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SakinahBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Strip Kuota Paket Aktif + Tombol Upgrade Paket
        QuotaTopStrip(
            me = me,
            usedLikes = state.outgoingLikeCount,
            usedChatPartners = state.chatInbox.usedChatPartnersCount,
            onUpgradeClick = onOpenUpgrade
        )

        // 2. Pencarian Kata Kunci + Toggle Filter
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text("Cari nama, kota, profesi, hafalan, manhaj...") },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = SakinahRose)
                },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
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
                        contentDescription = "Buka Filter",
                        tint = if (showFilters) Color.White else SakinahRose
                    )
                }
            }
        }

        // Ringkasan filter aktif yang selalu terlihat singkat
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Menampilkan ${me.genderEnum.opposite().label} • ${state.selectedCity} • ${state.minAge}–${state.maxAge} th",
                style = MaterialTheme.typography.bodySmall,
                color = SakinahTextSecondary
            )
            Text(
                text = "${candidates.size} calon",
                style = MaterialTheme.typography.labelMedium,
                color = SakinahRose,
                fontWeight = FontWeight.Bold
            )
        }

        // 3. Panel Filter Kota (47 kota), Rentang Usia (15-60 auto-sinkron), & Urutan
        AnimatedVisibility(visible = showFilters) {
            SakinahCard(contentPadding = PaddingValues(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Filter & Urutkan Calon",
                        style = MaterialTheme.typography.titleSmall
                    )
                    TextButton(onClick = onResetFilters) {
                        Text("Reset Filter", color = SakinahRose)
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Dropdown 47 kota besar di Indonesia + Semua Kota
                SakinahDropdownField(
                    label = "Kota Domisili (47 Kota Besar)",
                    selectedValue = state.selectedCity,
                    options = SakinahConstants.FILTER_CITIES,
                    onSelected = onCitySelected
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Rentang Usia 15-60 tahun dengan auto-sinkron Min <= Maks
                Text(
                    text = "Rentang Usia (15–60 tahun)",
                    style = MaterialTheme.typography.labelMedium,
                    color = SakinahTextSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SakinahDropdownField(
                        label = "Usia Minimal",
                        selectedValue = "${state.minAge} th",
                        options = ageOptions,
                        onSelected = { label ->
                            label.substringBefore(" ").toIntOrNull()?.let(onMinAgeChange)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    SakinahDropdownField(
                        label = "Usia Maksimal",
                        selectedValue = "${state.maxAge} th",
                        options = ageOptions,
                        onSelected = { label ->
                            label.substringBefore(" ").toIntOrNull()?.let(onMaxAgeChange)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Urutkan berdasarkan
                Text(
                    text = "Urutkan Berdasarkan",
                    style = MaterialTheme.typography.labelMedium,
                    color = SakinahTextSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ExploreSortOption.entries.forEach { option ->
                        val selected = state.sortOption == option
                        FilterChip(
                            selected = selected,
                            onClick = { onSortOptionChange(option) },
                            label = { Text(option.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SakinahTeal,
                                selectedLabelColor = Color.White,
                                containerColor = SakinahBackground
                            )
                        )
                    }
                }
            }
        }

        // 4. Kartu Profil Utama atau Status Kosong
        if (state.isExploreLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 48.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = SakinahRose)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Memuat daftar calon peserta...", style = MaterialTheme.typography.bodyMedium)
                }
            }
        } else if (currentCandidate == null) {
            SakinahCard(contentPadding = PaddingValues(24.dp)) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Belum Ada Calon yang Sesuai Filter",
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Coba perluas rentang usia, pilih \"Semua Kota\", kembalikan profil yang dilewati, atau segarkan daftar peserta.",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (state.canUndoSkip) {
                            OutlinedButton(
                                onClick = onUndo,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, SakinahTeal)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = null, tint = SakinahTeal, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Kembali", color = SakinahTeal)
                            }
                        }
                        Button(
                            onClick = {
                                onResetFilters()
                                onRefresh()
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SakinahRose)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Muat Ulang")
                        }
                    }
                }
            }
        } else {
            val compatibility = remember(me, currentCandidate) {
                CompatibilityCalculator.calculateScore(me, currentCandidate)
            }

            ExploreCandidateCard(
                candidate = currentCandidate,
                compatibilityPercent = compatibility,
                canUndo = state.canUndoSkip,
                onSkip = { onSkip(currentCandidate) },
                onUndo = onUndo,
                onLike = { onLike(currentCandidate) },
                onReport = { onReport(currentCandidate) },
                onBlock = { onBlock(currentCandidate) }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun QuotaTopStrip(
    me: Profile,
    usedLikes: Int,
    usedChatPartners: Int,
    onUpgradeClick: () -> Unit
) {
    val plan = me.planEnum
    val maxLikes = me.effectiveMaxLikes
    val likeQuotaText = if (maxLikes == null) {
        "Suka: Tanpa batas"
    } else if (me.bonusLikeQuota > 0) {
        "Suka: $usedLikes/$maxLikes (+${me.bonusLikeQuota} bonus WA)"
    } else {
        "Suka: $usedLikes/$maxLikes calon"
    }
    val chatQuotaText = if (plan.maxChatPartners == null || plan.maxMessagesPerMatch == null) {
        "Chat: Bebas tanpa batas orang & percakapan"
    } else {
        "Chat: $usedChatPartners/${plan.maxChatPartners} orang • maks. ${plan.maxMessagesPerMatch}x chat/pilihan"
    }

    SakinahCard(
        containerColor = SakinahSurface,
        borderColor = SakinahRoseBorder,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PlanTierBadge(plan = plan)
                    Text(
                        text = likeQuotaText,
                        style = MaterialTheme.typography.labelMedium,
                        color = SakinahTextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = chatQuotaText,
                    style = MaterialTheme.typography.bodySmall,
                    color = SakinahTextMuted
                )
            }

            Button(
                onClick = onUpgradeClick,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SakinahRose)
            ) {
                Icon(
                    imageVector = Icons.Rounded.WorkspacePremium,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "Upgrade Paket",
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExploreCandidateCard(
    candidate: Profile,
    compatibilityPercent: Int,
    canUndo: Boolean,
    onSkip: () -> Unit,
    onUndo: () -> Unit,
    onLike: () -> Unit,
    onReport: () -> Unit,
    onBlock: () -> Unit
) {
    var showPhotoPreview by remember(candidate.id) { mutableStateOf(false) }

    if (showPhotoPreview && candidate.hasPhoto) {
        PhotoPreviewDialog(
            photoUrl = candidate.photoUrl,
            name = candidate.displayName(isMutualMatch = false),
            onDismiss = { showPhotoPreview = false }
        )
    }

    SakinahCard(contentPadding = PaddingValues(16.dp)) {
        // Header Profil Calon
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            ProfileAvatarCircle(
                initials = candidate.avatarInitials(isMutualMatch = false),
                gender = candidate.genderEnum,
                size = 64.dp,
                photoUrl = candidate.photoUrl,
                hiddenPhoto = !candidate.hasPhoto,
                onClick = if (candidate.hasPhoto) {
                    { showPhotoPreview = true }
                } else null
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "${candidate.displayName(isMutualMatch = false)}, ${candidate.age}",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (candidate.isVerified) {
                        VerifiedBadge()
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                // Status terakhir dilihat tepat di bawah nama peserta
                LastActiveStatusRow(lastActiveIso = candidate.lastActiveAt)
                PhotoAccessControl(
                    profile = candidate,
                    modifier = Modifier.padding(top = 6.dp)
                )

                if (!candidate.isIdentityRevealed) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Nama asli tampil setelah diizinkan melihat foto & nama",
                        style = MaterialTheme.typography.labelSmall,
                        color = SakinahRoseDark
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Baris Kota, Profesi & Persentase Kecocokan
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = SakinahRose,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = candidate.city,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = SakinahTextPrimary
                    )
                }
                if (candidate.job.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.WorkOutline,
                            contentDescription = null,
                            tint = SakinahTeal,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = candidate.job,
                            style = MaterialTheme.typography.bodySmall,
                            color = SakinahTextSecondary
                        )
                    }
                }
            }
            CompatibilityBadge(scorePercent = compatibilityPercent)
        }

        if (candidate.bio.isNotBlank()) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = candidate.bio,
                style = MaterialTheme.typography.bodyLarge
            )
        }

        if (candidate.interests.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                candidate.interests.forEach { interest ->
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

        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider(color = SakinahRoseBorder.copy(alpha = 0.7f))
        Spacer(modifier = Modifier.height(14.dp))

        // 4 Bagian Biodata Terstruktur (dapat dilipat/dibuka, dimulai dari Ciri Fisik & Karakter Diri)
        ProfileBiodataAccordion(
            profile = candidate,
            defaultExpandFirst = true
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Tombol Aksi Utama: Lewati, Kembali (Undo), Suka
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onSkip,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, SakinahRoseBorder),
                contentPadding = PaddingValues(horizontal = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = null,
                    tint = SakinahTextSecondary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Lewati", color = SakinahTextSecondary)
            }

            OutlinedButton(
                onClick = onUndo,
                enabled = canUndo,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    1.dp,
                    if (canUndo) SakinahTeal else SakinahRoseBorder.copy(alpha = 0.6f)
                ),
                contentPadding = PaddingValues(horizontal = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Undo,
                    contentDescription = null,
                    tint = if (canUndo) SakinahTeal else SakinahTextMuted,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    "Kembali",
                    color = if (canUndo) SakinahTeal else SakinahTextMuted
                )
            }

            Button(
                onClick = onLike,
                modifier = Modifier
                    .weight(1.2f)
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SakinahRose),
                contentPadding = PaddingValues(horizontal = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Favorite,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Suka")
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Tombol Moderasi: Laporkan & Blokir
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onReport) {
                Icon(
                    imageVector = Icons.Rounded.Flag,
                    contentDescription = null,
                    tint = SakinahTextMuted,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Laporkan", color = SakinahTextSecondary, style = MaterialTheme.typography.labelMedium)
            }
            Spacer(modifier = Modifier.width(16.dp))
            TextButton(onClick = onBlock) {
                Icon(
                    imageVector = Icons.Rounded.Block,
                    contentDescription = null,
                    tint = DangerRed,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Blokir", color = DangerRed, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}
