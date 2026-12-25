package id.sakinah.taaruf.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.sakinah.taaruf.data.model.SakinahConstants
import id.sakinah.taaruf.data.update.AppUpdateManager
import id.sakinah.taaruf.data.update.AppUpdateNotificationHelper
import id.sakinah.taaruf.domain.CompatibilityCalculator
import id.sakinah.taaruf.ui.components.AppUpdateDialog
import id.sakinah.taaruf.ui.components.BlockConfirmDialog
import id.sakinah.taaruf.ui.components.FullBiodataBottomSheet
import id.sakinah.taaruf.ui.components.FloralEmblemBadge
import id.sakinah.taaruf.ui.components.FloralThemePickerBottomSheet
import id.sakinah.taaruf.ui.components.PhotoRequestsBottomSheet
import id.sakinah.taaruf.ui.components.SakinahFloralBackdrop
import id.sakinah.taaruf.ui.components.PrivateNotesBottomSheet
import id.sakinah.taaruf.ui.components.ReportUserDialog
import id.sakinah.taaruf.ui.components.UpdateAvailableBanner
import id.sakinah.taaruf.ui.components.UpgradeMembershipBottomSheet
import id.sakinah.taaruf.ui.components.launchContactAdminEmail
import id.sakinah.taaruf.ui.components.launchCustomTabUrl
import id.sakinah.taaruf.ui.state.SakinahUiState
import id.sakinah.taaruf.ui.state.SakinahViewModel
import id.sakinah.taaruf.ui.theme.DangerRed
import id.sakinah.taaruf.ui.theme.LocalFloralTheme
import id.sakinah.taaruf.ui.theme.LocalOnSelectFloralTheme
import id.sakinah.taaruf.ui.theme.SakinahBackground
import id.sakinah.taaruf.ui.theme.SakinahRose
import id.sakinah.taaruf.ui.theme.SakinahRoseSoft
import id.sakinah.taaruf.ui.theme.SakinahSurface
import id.sakinah.taaruf.ui.theme.SakinahTeal
import id.sakinah.taaruf.ui.theme.SakinahTealDark
import id.sakinah.taaruf.ui.theme.SakinahTealSoft
import id.sakinah.taaruf.ui.theme.WarningAmber
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SakinahRootScreen(
    viewModel: SakinahViewModel,
    updateManager: AppUpdateManager
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val floralTheme = LocalFloralTheme.current
    val onSelectFloralTheme = LocalOnSelectFloralTheme.current
    var showFloralThemeSheet by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var lastNotifiedVersionCode by rememberSaveable { mutableIntStateOf(-1) }
    var canInstallPackages by remember { mutableStateOf(updateManager.canRequestPackageInstalls()) }

    fun triggerApkInstall(apkFile: File) {
        if (!updateManager.canRequestPackageInstalls()) {
            canInstallPackages = false
            viewModel.showMessage("Aktifkan izin \"Izinkan dari sumber ini\" untuk Sakinah, lalu ketuk Pasang Sekarang.")
            updateManager.openInstallPermissionSettings(context)
        } else {
            canInstallPackages = true
            runCatching {
                updateManager.launchApkInstaller(context, apkFile)
            }.onFailure {
                viewModel.showMessage("Gagal membuka installer Android. Silakan unduh melalui browser.")
            }
        }
    }

    // Panggil touch_last_active & segarkan status izin pemasangan APK setiap kali aplikasi kembali aktif
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.triggerImmediateHeartbeat()
                canInstallPackages = updateManager.canRequestPackageInstalls()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Tampilkan notifikasi sistem Android satu kali setiap kali versi baru terdeteksi
    LaunchedEffect(state.availableUpdate?.versionCode, state.availableUpdate?.versionName) {
        val info = state.availableUpdate
        if (info != null && info.versionCode != lastNotifiedVersionCode) {
            lastNotifiedVersionCode = info.versionCode
            AppUpdateNotificationHelper.showUpdateAvailableNotification(context, info)
        }
    }

    // Tampilkan pesan snackbar secara halus
    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    // Buka halaman pembayaran Midtrans Snap via Chrome Custom Tabs
    LaunchedEffect(state.pendingSnapUrl) {
        val url = state.pendingSnapUrl
        if (!url.isNullOrBlank()) {
            launchCustomTabUrl(context, url)
            viewModel.consumePendingSnapUrl()
        }
    }

    if (state.isInitializing) {
        SakinahFloralBackdrop {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                FloralEmblemBadge(size = 64.dp, theme = floralTheme)
                Spacer(modifier = Modifier.height(14.dp))
                CircularProgressIndicator(color = floralTheme.primary)
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    "Menyiapkan Taman Sakinah...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = floralTheme.primaryDark,
                    fontWeight = FontWeight.Medium
                )
            }
        }
        return
    }

    val currentUser = state.currentUser
    if (currentUser == null) {
        SakinahFloralBackdrop {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = Color.Transparent
        ) { padding ->
            Column(modifier = Modifier.padding(padding)) {
                state.availableUpdate?.let { info ->
                    UpdateAvailableBanner(
                        info = info,
                        isDownloading = state.isDownloadingUpdate,
                        downloadProgress = state.downloadProgress,
                        onUpdateClick = viewModel::openUpdateDialog
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    AuthScreen(
                        isDemoMode = state.isDemoMode,
                        isLoading = state.authLoading,
                        errorMessage = state.authError,
                        onClearError = viewModel::clearAuthError,
                        onSignIn = viewModel::signIn,
                        onSignUp = viewModel::signUp,
                        onSignInDemo = viewModel::signInDemo,
                        onSignInDemoSuperAdmin = viewModel::signInDemoSuperAdmin
                    )
                }
            }
        }
        }
        GlobalUpdateDialogHost(
            state = state,
            canInstallPackages = canInstallPackages,
            onDismiss = viewModel::dismissUpdateDialog,
            onDownloadAndInstall = { viewModel.downloadUpdateApk(::triggerApkInstall) },
            onInstallDownloaded = { file -> triggerApkInstall(file) },
            onOpenPermissionSettings = { updateManager.openInstallPermissionSettings(context) },
            onOpenInBrowser = { url -> launchCustomTabUrl(context, url) }
        )
        return
    }

    // Jika akun yang masuk adalah Super Admin, tampilkan langsung Panel Super Admin
    if (currentUser.isSuperAdmin) {
        SakinahFloralBackdrop {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = floralTheme.topBarContainer.copy(alpha = 0.94f)),
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Panel Super Admin",
                                style = MaterialTheme.typography.titleLarge,
                                color = SakinahTeal,
                                fontWeight = FontWeight.Bold
                            )
                            if (state.isDemoMode) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = SakinahRoseSoft
                                ) {
                                    Text(
                                        text = "Demo",
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SakinahRose,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    },
                    actions = {
                        IconButton(onClick = viewModel::openChangePasswordDialog) {
                            Icon(
                                imageVector = Icons.Rounded.Key,
                                contentDescription = "Ganti kata sandi Super Admin",
                                tint = SakinahTeal
                            )
                        }
                        IconButton(onClick = { viewModel.openUpdateDialog() }) {
                            Icon(
                                imageVector = Icons.Rounded.SystemUpdate,
                                contentDescription = "Cek pembaruan aplikasi",
                                tint = if (state.availableUpdate != null) SakinahRose else SakinahTeal
                            )
                        }
                        IconButton(onClick = viewModel::refreshAdminDashboard) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Muat ulang data admin",
                                tint = SakinahTeal
                            )
                        }
                        IconButton(onClick = viewModel::signOut) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = "Keluar",
                                tint = SakinahRose
                            )
                        }
                    }
                )
            }
        ) { innerPadding ->
            Column(modifier = Modifier.padding(innerPadding)) {
                state.availableUpdate?.let { info ->
                    UpdateAvailableBanner(
                        info = info,
                        isDownloading = state.isDownloadingUpdate,
                        downloadProgress = state.downloadProgress,
                        onUpdateClick = viewModel::openUpdateDialog
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    SuperAdminScreen(
                        state = state,
                        onSearchQueryChange = viewModel::updateAdminSearchQuery,
                        onGenderFilterChange = viewModel::updateAdminGenderFilter,
                        onCityFilterChange = viewModel::updateAdminCityFilter,
                        onPlanFilterChange = viewModel::updateAdminPlanFilter,
                        onVerifiedFilterChange = viewModel::updateAdminVerifiedFilter,
                        onResetFilters = viewModel::resetAdminFilters,
                        onViewFullBiodata = { profile ->
                            viewModel.openBiodataSheet(profile, isMutualMatch = true)
                        },
                        onUpdateParticipant = viewModel::adminUpdateParticipant,
                        onUpdateReportStatus = viewModel::adminUpdateReportStatus,
                        onOpenChangePassword = viewModel::openChangePasswordDialog,
                        onShowMessage = viewModel::showMessage
                    )
                }
            }
        }

        // Modal Biodata Lengkap Peserta untuk Super Admin (menampilkan nama lengkap & seluruh 4 bagian biodata)
        state.biodataSheetTarget?.let { (profile, _) ->
            FullBiodataBottomSheet(
                profile = profile,
                isMutualMatch = true,
                compatibilityScore = null,
                onDismiss = viewModel::closeBiodataSheet
            )
        }
        if (state.showChangePasswordDialog) {
            ChangePasswordDialog(
                isLoading = state.isChangingPassword,
                errorMessage = state.changePasswordError,
                onClearError = viewModel::clearChangePasswordError,
                onDismiss = viewModel::dismissChangePasswordDialog,
                onConfirm = viewModel::changePassword
            )
        }
        }
        GlobalUpdateDialogHost(
            state = state,
            canInstallPackages = canInstallPackages,
            onDismiss = viewModel::dismissUpdateDialog,
            onDownloadAndInstall = { viewModel.downloadUpdateApk(::triggerApkInstall) },
            onInstallDownloaded = { file -> triggerApkInstall(file) },
            onOpenPermissionSettings = { updateManager.openInstallPermissionSettings(context) },
            onOpenInBrowser = { url -> launchCustomTabUrl(context, url) }
        )
        return
    }

    fun contactAdminForUnblock() {
        val launched = launchContactAdminEmail(
            context = context,
            userName = currentUser.name,
            userId = currentUser.id,
            reason = currentUser.chatBlockedReason
        )
        if (!launched) {
            clipboard.setText(AnnotatedString(SakinahConstants.ADMIN_CONTACT_EMAIL))
            viewModel.showMessage(
                "Email Admin (${SakinahConstants.ADMIN_CONTACT_EMAIL}) disalin. Hubungi Admin dengan menyertakan nama akun Anda untuk membuka blokiran obrolan."
            )
        }
    }

    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Jelajahi, 1 = Cocok, 2 = Chat, 3 = Profil Saya

    val activeChatPartner = state.activeChatPartner
    if (activeChatPartner != null) {
        Box(modifier = Modifier.fillMaxSize()) {
            ChatScreen(
                me = currentUser,
                partner = activeChatPartner,
                isMutualMatch = state.activeChatIsMutual,
                usedChatPartnersCount = state.chatInbox.usedChatPartnersCount,
                messages = state.chatMessages,
                nadzorInfo = state.activeNadzorInfo,
                isNadzorLoading = state.isNadzorLoading,
                isSavingNadzor = state.isSavingNadzor,
                isLoading = state.isChatLoading,
                isSending = state.isSendingMessage,
                onBack = viewModel::closeChat,
                onSendMessage = viewModel::sendChatMessage,
                onRequestWaliContact = viewModel::requestWaliContactOnly,
                onSaveNadzorSchedule = viewModel::saveNadzorSchedule,
                onViewBiodata = {
                    viewModel.openBiodataSheet(activeChatPartner, isMutualMatch = state.activeChatIsMutual)
                },
                onReport = { viewModel.requestReportUser(activeChatPartner) },
                onBlock = { viewModel.requestBlockUser(activeChatPartner) },
                onOpenUpgrade = { viewModel.openUpgradeSheet() },
                onContactAdmin = ::contactAdminForUnblock,
                onShowMessage = viewModel::showMessage
            )
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 76.dp)
            )
        }
    } else {
        SakinahFloralBackdrop {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = floralTheme.topBarContainer.copy(alpha = 0.94f)
                    ),
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FloralEmblemBadge(size = 32.dp, theme = floralTheme)
                            Text(
                                text = "Sakinah",
                                style = MaterialTheme.typography.titleLarge,
                                color = floralTheme.primary,
                                fontWeight = FontWeight.ExtraBold
                            )
                            if (state.isDemoMode) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = SakinahTealSoft
                                ) {
                                    Text(
                                        text = "Mode Demo",
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SakinahTealDark,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    },
                    actions = {
                        IconButton(onClick = { showFloralThemeSheet = true }) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFlorist,
                                contentDescription = "Pilih Tema Bunga",
                                tint = floralTheme.primary
                            )
                        }
                        IconButton(onClick = viewModel::openPhotoRequestsSheet) {
                            BadgedBox(
                                badge = {
                                    if (state.totalNotificationBadgeCount > 0) {
                                        Badge { Text("${state.totalNotificationBadgeCount}") }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Notifications,
                                    contentDescription = "Notifikasi izin foto",
                                    tint = SakinahRose
                                )
                            }
                        }
                        if (state.availableUpdate != null) {
                            IconButton(onClick = viewModel::openUpdateDialog) {
                                Icon(
                                    imageVector = Icons.Rounded.SystemUpdate,
                                    contentDescription = "Pembaruan aplikasi tersedia",
                                    tint = SakinahRose
                                )
                            }
                        }
                    }
                )
            },
            bottomBar = {
                NavigationBar(containerColor = SakinahSurface) {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Icon(Icons.Rounded.Explore, contentDescription = "Jelajahi") },
                        label = { Text("Jelajahi") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = floralTheme.primary,
                            selectedTextColor = floralTheme.primary,
                            indicatorColor = floralTheme.primarySoft
                        )
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = {
                            selectedTab = 1
                            viewModel.refreshMatches()
                        },
                        icon = {
                            BadgedBox(
                                badge = {
                                    if (state.mutualMatches.isNotEmpty()) {
                                        Badge(containerColor = SakinahRose, contentColor = Color.White) {
                                            Text("${state.mutualMatches.size}")
                                        }
                                    }
                                }
                            ) {
                                Icon(Icons.Rounded.Favorite, contentDescription = "Cocok")
                            }
                        },
                        label = { Text("Cocok") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = floralTheme.primary,
                            selectedTextColor = floralTheme.primary,
                            indicatorColor = floralTheme.primarySoft
                        )
                    )
                    NavigationBarItem(
                        selected = selectedTab == 2,
                        onClick = {
                            selectedTab = 2
                            viewModel.refreshChatInbox()
                            viewModel.refreshMatches()
                        },
                        icon = {
                            BadgedBox(
                                badge = {
                                    if (currentUser.isChatBlocked) {
                                        Badge(containerColor = DangerRed, contentColor = Color.White) {
                                            Text("!")
                                        }
                                    } else if (state.chatInbox.threads.isNotEmpty()) {
                                        Badge(containerColor = SakinahTeal, contentColor = Color.White) {
                                            Text("${state.chatInbox.threads.size}")
                                        }
                                    }
                                }
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = "Chat")
                            }
                        },
                        label = { Text("Chat") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = floralTheme.primary,
                            selectedTextColor = floralTheme.primary,
                            indicatorColor = floralTheme.primarySoft
                        )
                    )
                    NavigationBarItem(
                        selected = selectedTab == 3,
                        onClick = {
                            selectedTab = 3
                            viewModel.refreshBlockedUsers()
                        },
                        icon = { Icon(Icons.Rounded.Person, contentDescription = "Profil Saya") },
                        label = { Text("Profil") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = floralTheme.primary,
                            selectedTextColor = floralTheme.primary,
                            indicatorColor = floralTheme.primarySoft
                        )
                    )
                }
            }
        ) { innerPadding ->
            Column(modifier = Modifier.padding(innerPadding)) {
                state.availableUpdate?.let { info ->
                    UpdateAvailableBanner(
                        info = info,
                        isDownloading = state.isDownloadingUpdate,
                        downloadProgress = state.downloadProgress,
                        onUpdateClick = viewModel::openUpdateDialog
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    when (selectedTab) {
                        0 -> ExploreScreen(
                            state = state,
                            onSearchQueryChange = viewModel::updateSearchQuery,
                            onCitySelected = viewModel::updateSelectedCity,
                            onMinAgeChange = viewModel::updateMinAge,
                            onMaxAgeChange = viewModel::updateMaxAge,
                            onSortOptionChange = viewModel::updateSortOption,
                            onResetFilters = viewModel::resetExploreFilters,
                            onRefresh = viewModel::refreshExplore,
                            onSkip = viewModel::skipProfile,
                            onUndo = viewModel::undoLastSkip,
                            onLike = viewModel::likeProfile,
                            onReport = viewModel::requestReportUser,
                            onBlock = viewModel::requestBlockUser,
                            onOpenUpgrade = { viewModel.openUpgradeSheet() },
                            onBiodataViewed = viewModel::recordBiodataView
                        )
                        1 -> MatchesScreen(
                            state = state,
                            onRefresh = viewModel::refreshMatches,
                            onOpenChat = viewModel::openChat,
                            onViewBiodata = viewModel::openBiodataSheet,
                            onOpenPrivateNotes = viewModel::openPrivateNoteSheet
                        )
                        2 -> ChatListScreen(
                            state = state,
                            onRefresh = {
                                viewModel.refreshChatInbox()
                                viewModel.refreshMatches()
                            },
                            onOpenChat = viewModel::openChat,
                            onOpenUpgrade = { viewModel.openUpgradeSheet() },
                            onContactAdmin = ::contactAdminForUnblock
                        )
                        3 -> ProfileScreen(
                            profile = currentUser,
                            blockedUsers = state.blockedUsers,
                            isSaving = state.isSavingProfile,
                            availableUpdate = state.availableUpdate,
                            isCheckingUpdate = state.isCheckingUpdate,
                            onSaveProfile = viewModel::updateMyProfile,
                            onUnblockUser = viewModel::unblockUser,
                            onOpenUpgrade = { viewModel.openUpgradeSheet() },
                            onCheckForUpdate = viewModel::openUpdateDialog,
                            onShowMessage = viewModel::showMessage,
                            onSignOut = viewModel::signOut,
                            isDeletingAccount = state.isDeletingAccount,
                            deleteAccountError = state.deleteAccountError,
                            onClearDeleteAccountError = viewModel::clearDeleteAccountError,
                            onDeleteAccount = viewModel::deleteMyAccount
                        )
                    }
                }
            }
        }
        }
    }

    if (showFloralThemeSheet) {
        FloralThemePickerBottomSheet(
            currentTheme = floralTheme,
            onSelectTheme = onSelectFloralTheme,
            onDismiss = { showFloralThemeSheet = false }
        )
    }

    // -------------------------------------------------------------------------
    // DIALOG & BOTTOM SHEET GLOBAL
    // -------------------------------------------------------------------------

    // Pop-up Peringatan Auto-Delete / Blokir Moderasi Obrolan (Nomor HP/WA)
    state.chatModerationAlert?.let { alert ->
        AlertDialog(
            onDismissRequest = viewModel::dismissChatModerationAlert,
            containerColor = SakinahSurface,
            shape = RoundedCornerShape(20.dp),
            icon = {
                Icon(
                    imageVector = if (alert.isChatBlocked) Icons.Rounded.Block else Icons.Rounded.Warning,
                    contentDescription = null,
                    tint = if (alert.isChatBlocked) DangerRed else WarningAmber,
                    modifier = Modifier.size(36.dp)
                )
            },
            title = {
                Text(
                    text = if (alert.isChatBlocked) {
                        "Fitur Obrolan Diblokir"
                    } else {
                        "Pesan Dihapus Otomatis (${alert.warningCount}/${SakinahConstants.MAX_CHAT_WARNINGS})"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = if (alert.isChatBlocked) DangerRed else SakinahRose
                )
            },
            text = {
                Text(
                    text = alert.message,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                if (alert.isChatBlocked) {
                    Button(
                        onClick = {
                            viewModel.dismissChatModerationAlert()
                            contactAdminForUnblock()
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DangerRed)
                    ) {
                        Icon(Icons.Rounded.SupportAgent, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Hubungi Admin")
                    }
                } else {
                    Button(
                        onClick = viewModel::dismissChatModerationAlert,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SakinahRose)
                    ) {
                        Text("Saya Mengerti")
                    }
                }
            },
            dismissButton = if (alert.isChatBlocked) {
                {
                    TextButton(onClick = viewModel::dismissChatModerationAlert) {
                        Text("Tutup")
                    }
                }
            } else {
                null
            }
        )
    }

    // Penawaran Langsung Setelah Menekan Tombol Suka
    state.postLikeOfferPopup?.let { (likedProfile, isMutual) ->
        val displayLabel = likedProfile.displayName(isMutualMatch = isMutual)
        AlertDialog(
            onDismissRequest = { viewModel.dismissPostLikeOfferPopup(showSavedHint = false) },
            containerColor = floralTheme.bgMid,
            shape = RoundedCornerShape(24.dp),
            icon = {
                FloralEmblemBadge(size = 46.dp, theme = floralTheme)
            },
            title = {
                Text(
                    text = if (isMutual) "Alhamdulillah, Saling Cocok!" else "Anda Menyukai $displayLabel",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = if (isMutual) {
                            "Anda dan $displayLabel sama-sama memilih untuk saling mengenal. Silakan pilih langkah selanjutnya:"
                        } else {
                            "$displayLabel telah masuk ke daftar pilihan Suka Anda. Silakan pilih langkah selanjutnya:"
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )

                    Button(
                        onClick = {
                            viewModel.dismissPostLikeOfferPopup(showSavedHint = false)
                            selectedTab = 2
                            viewModel.openChat(likedProfile, isMutual = isMutual)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = floralTheme.primary)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Chat,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Chatting Calon Pasangan",
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            viewModel.dismissPostLikeOfferPopup(showSavedHint = true)
                            selectedTab = 0
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, floralTheme.primary.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = "Simpan $displayLabel ini di Halaman Suka & Lanjutkan Penjelajahan",
                            color = floralTheme.primaryDark,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            },
            confirmButton = {}
        )
    }

    // Sheet Biodata Lengkap
    state.biodataSheetTarget?.let { (profile, isMutual) ->
        val score = remember(currentUser, profile) {
            CompatibilityCalculator.calculateScore(currentUser, profile)
        }
        FullBiodataBottomSheet(
            profile = profile,
            isMutualMatch = isMutual,
            compatibilityScore = score,
            onDismiss = viewModel::closeBiodataSheet,
            onReport = {
                viewModel.closeBiodataSheet()
                viewModel.requestReportUser(profile)
            },
            onBlock = {
                viewModel.closeBiodataSheet()
                viewModel.requestBlockUser(profile)
            }
        )
    }

    // Laci Notifikasi Izin Melihat Foto
    if (state.showPhotoRequestsSheet) {
        PhotoRequestsBottomSheet(
            data = state.photoRequests,
            notifications = state.activityNotifications,
            busyIds = state.photoActionIds,
            onRespond = viewModel::respondPhotoRequest,
            onMarkNotificationRead = viewModel::markNotificationRead,
            onMarkAllRead = viewModel::markAllNotificationsRead,
            onDismiss = viewModel::closePhotoRequestsSheet
        )
    }

    // Laci Catatan Pribadi & 6 Tahap Ta'aruf
    state.privateNoteTarget?.let { match ->
        PrivateNotesBottomSheet(
            match = match,
            onDismiss = viewModel::closePrivateNoteSheet,
            onSave = { stage, note ->
                viewModel.savePrivateNote(match.profile.id, stage, note)
            }
        )
    }

    // Dialog Laporkan Peserta
    state.reportTarget?.let { target ->
        ReportUserDialog(
            targetProfile = target,
            onDismiss = viewModel::dismissReportDialog,
            onSubmit = { reason, details ->
                viewModel.submitReport(target, reason, details)
            }
        )
    }

    // Dialog Konfirmasi Blokir
    state.blockTarget?.let { target ->
        val isMutual = state.mutualMatches.any { it.profile.id == target.id }
        BlockConfirmDialog(
            targetProfile = target,
            isMutualMatch = isMutual,
            onDismiss = viewModel::dismissBlockDialog,
            onConfirm = { viewModel.confirmBlockUser(target) }
        )
    }

    // Bottom Sheet Upgrade Paket & Pembayaran Midtrans
    if (state.showUpgradeSheet) {
        UpgradeMembershipBottomSheet(
            currentPlan = currentUser.planEnum,
            usedLikes = state.outgoingLikeCount,
            effectiveMaxLikes = currentUser.effectiveMaxLikes,
            waShareProgress = currentUser.waShareProgress,
            bonusLikeQuota = currentUser.bonusLikeQuota,
            isRecordingWaShare = state.isRecordingWaShare,
            upgradeReason = state.upgradeReason,
            paymentOrders = state.paymentOrders,
            isProcessing = state.isProcessingPayment,
            isDemoMode = state.isDemoMode,
            onDismiss = viewModel::closeUpgradeSheet,
            onSelectPlanToPay = viewModel::startMidtransPayment,
            onCheckPaymentStatus = viewModel::checkPaymentStatus,
            onReopenSnapUrl = { url -> launchCustomTabUrl(context, url) },
            onRecordWhatsAppShareStep = viewModel::recordWhatsAppShareStep,
            onWhatsAppShareIncomplete = viewModel::notifyWhatsAppShareIncomplete
        )
    }

    GlobalUpdateDialogHost(
        state = state,
        canInstallPackages = canInstallPackages,
        onDismiss = viewModel::dismissUpdateDialog,
        onDownloadAndInstall = { viewModel.downloadUpdateApk(::triggerApkInstall) },
        onInstallDownloaded = { file -> triggerApkInstall(file) },
        onOpenPermissionSettings = { updateManager.openInstallPermissionSettings(context) },
        onOpenInBrowser = { url -> launchCustomTabUrl(context, url) }
    )
}

@Composable
private fun GlobalUpdateDialogHost(
    state: SakinahUiState,
    canInstallPackages: Boolean,
    onDismiss: () -> Unit,
    onDownloadAndInstall: () -> Unit,
    onInstallDownloaded: (File) -> Unit,
    onOpenPermissionSettings: () -> Unit,
    onOpenInBrowser: (String) -> Unit
) {
    val updateInfo = state.availableUpdate ?: return
    if (!state.showUpdateDialog) return

    val downloadedFile = state.downloadedApkPath?.let { File(it) }?.takeIf { it.exists() }
    AppUpdateDialog(
        info = updateInfo,
        isDownloading = state.isDownloadingUpdate,
        downloadProgress = state.downloadProgress,
        hasDownloadedApk = downloadedFile != null,
        needsInstallPermission = downloadedFile != null && !canInstallPackages,
        errorMessage = state.updateError,
        onDismiss = onDismiss,
        onStartDownloadAndInstall = onDownloadAndInstall,
        onInstallDownloadedApk = {
            if (downloadedFile != null) onInstallDownloaded(downloadedFile) else onDownloadAndInstall()
        },
        onOpenInstallPermissionSettings = onOpenPermissionSettings,
        onOpenInBrowser = { onOpenInBrowser(updateInfo.apkUrl) }
    )
}
