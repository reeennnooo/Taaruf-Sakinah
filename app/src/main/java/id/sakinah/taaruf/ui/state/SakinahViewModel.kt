package id.sakinah.taaruf.ui.state

import id.sakinah.taaruf.data.model.PhotoAccess
import id.sakinah.taaruf.data.model.PhotoRequestItem
import id.sakinah.taaruf.data.model.PhotoRequestsData
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import id.sakinah.taaruf.BuildConfig
import id.sakinah.taaruf.data.model.ActivityNotificationItem
import id.sakinah.taaruf.data.model.AdminPaymentItem
import id.sakinah.taaruf.data.model.AdminReportItem
import id.sakinah.taaruf.data.model.BlockedUserSummary
import id.sakinah.taaruf.data.model.ChatInboxData
import id.sakinah.taaruf.data.model.ChatModerationException
import id.sakinah.taaruf.data.model.ExploreSortOption
import id.sakinah.taaruf.data.model.Gender
import id.sakinah.taaruf.data.model.MatchSummary
import id.sakinah.taaruf.data.model.MessageRecord
import id.sakinah.taaruf.data.model.NadzorInfo
import id.sakinah.taaruf.data.model.NadzorScheduleInput
import id.sakinah.taaruf.data.model.PaymentOrder
import id.sakinah.taaruf.data.model.PlanTier
import id.sakinah.taaruf.data.model.Profile
import id.sakinah.taaruf.data.model.ProfileUpdatePayload
import id.sakinah.taaruf.data.model.QuotaExceededException
import id.sakinah.taaruf.data.model.SakinahConstants
import id.sakinah.taaruf.data.model.SignUpInput
import id.sakinah.taaruf.data.repository.SakinahRepository
import id.sakinah.taaruf.data.update.AppUpdateInfo
import id.sakinah.taaruf.data.update.AppUpdateManager
import id.sakinah.taaruf.data.update.UpdateCheckResult
import id.sakinah.taaruf.domain.ActivityStatusFormatter
import id.sakinah.taaruf.domain.CompatibilityCalculator
import java.io.File
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class ChatModerationAlert(
    val warningCount: Int,
    val isChatBlocked: Boolean,
    val message: String
)

data class SakinahUiState(
    val isInitializing: Boolean = true,
    val isDemoMode: Boolean = false,
    val currentUser: Profile? = null,
    val authLoading: Boolean = false,
    val authError: String? = null,

    // Jelajahi (Explore)
    val isExploreLoading: Boolean = false,
    val rawCandidates: List<Profile> = emptyList(),
    val skippedProfileIds: List<String> = emptyList(),
    val searchQuery: String = "",
    val selectedCity: String = SakinahConstants.ALL_CITIES_OPTION,
    val minAge: Int = SakinahConstants.MIN_AGE,
    val maxAge: Int = SakinahConstants.MAX_AGE,
    val sortOption: ExploreSortOption = ExploreSortOption.LAST_ACTIVE,
    val outgoingLikeCount: Int = 0,
    val postLikeOfferPopup: Pair<Profile, Boolean>? = null,

    // Cocok & Menunggu Balasan
    val isMatchesLoading: Boolean = false,
    val matches: List<MatchSummary> = emptyList(),

    // Daftar Obrolan & Ruang Obrolan Real-Time
    val isChatInboxLoading: Boolean = false,
    val chatInbox: ChatInboxData = ChatInboxData(),
    val activeChatPartner: Profile? = null,
    val activeChatIsMutual: Boolean = false,
    val activeNadzorInfo: NadzorInfo? = null,
    val isNadzorLoading: Boolean = false,
    val isSavingNadzor: Boolean = false,
    val chatMessages: List<MessageRecord> = emptyList(),
    val isChatLoading: Boolean = false,
    val isSendingMessage: Boolean = false,
    val chatModerationAlert: ChatModerationAlert? = null,

    // Profil Saya & Moderasi
    val isSavingProfile: Boolean = false,
    val blockedUsers: List<BlockedUserSummary> = emptyList(),

    // Paket Keanggotaan & Pembayaran Midtrans
    val showUpgradeSheet: Boolean = false,
    val upgradeReason: String? = null,
    val paymentOrders: List<PaymentOrder> = emptyList(),
    val isProcessingPayment: Boolean = false,
    val isRecordingWaShare: Boolean = false,
    val pendingSnapUrl: String? = null,

    // Panel Super Admin
    val isAdminLoading: Boolean = false,
    val isAdminSaving: Boolean = false,
    val showChangePasswordDialog: Boolean = false,
    val isChangingPassword: Boolean = false,
    val isDeletingAccount: Boolean = false,
    val deleteAccountError: String? = null,
    val changePasswordError: String? = null,
    val adminParticipants: List<Profile> = emptyList(),
    val adminParticipantEmails: Map<String, String> = emptyMap(),
    val adminReports: List<AdminReportItem> = emptyList(),
    val adminPayments: List<AdminPaymentItem> = emptyList(),
    val adminTotalMutualMatches: Int = 0,
    val adminSearchQuery: String = "",
    val adminGenderFilter: String = "Semua",
    val adminCityFilter: String = SakinahConstants.ALL_CITIES_OPTION,
    val adminPlanFilter: String = "Semua",
    val adminVerifiedFilter: String = "Semua",

    // Pembaruan Aplikasi (In-App Update tanpa Uninstall)
    val availableUpdate: AppUpdateInfo? = null,
    val showUpdateDialog: Boolean = false,
    val isCheckingUpdate: Boolean = false,
    val isDownloadingUpdate: Boolean = false,
    val downloadProgress: Int = 0,
    val downloadedApkPath: String? = null,
    val updateError: String? = null,

    // Izin Melihat Foto & Nama Asli + Notifikasi Aktivitas Peserta
    val photoRequests: PhotoRequestsData = PhotoRequestsData(),
    val activityNotifications: List<ActivityNotificationItem> = emptyList(),
    val showPhotoRequestsSheet: Boolean = false,
    val photoActionIds: Set<String> = emptySet(),

    // Dialog / Bottom Sheet Bersama
    val biodataSheetTarget: Pair<Profile, Boolean>? = null, // Pair(profile, isMutualMatch)
    val privateNoteTarget: MatchSummary? = null,
    val reportTarget: Profile? = null,
    val blockTarget: Profile? = null,
    val snackbarMessage: String? = null
) {
    val mutualMatches: List<MatchSummary>
        get() = matches.filter { it.isMutual }

    val pendingMatches: List<MatchSummary>
        get() = matches.filter { !it.isMutual }

    val pendingPhotoRequestCount: Int
        get() = photoRequests.pendingIncoming.size

    val unreadActivityCount: Int
        get() = activityNotifications.count { !it.isRead }

    val totalNotificationBadgeCount: Int
        get() = maxOf(unreadActivityCount, pendingPhotoRequestCount)

    val filteredExploreCandidates: List<Profile>
        get() {
            val me = currentUser ?: return emptyList()
            val skippedSet = skippedProfileIds.toSet()
            val query = searchQuery.trim().lowercase()

            val filtered = rawCandidates.filter { candidate ->
                !candidate.isSuperAdmin &&
                    candidate.id !in skippedSet &&
                    candidate.genderEnum != me.genderEnum &&
                    candidate.age in minAge..maxAge &&
                    (selectedCity == SakinahConstants.ALL_CITIES_OPTION ||
                        candidate.city.equals(selectedCity, ignoreCase = true)) &&
                    (query.isEmpty() || candidate.searchableCorpus(isMutualMatch = false).contains(query))
            }

            return when (sortOption) {
                ExploreSortOption.LAST_ACTIVE -> filtered.sortedByDescending {
                    ActivityStatusFormatter.parseEpochMillis(it.lastActiveAt)
                }
                ExploreSortOption.MOST_COMPATIBLE -> filtered.sortedByDescending {
                    CompatibilityCalculator.calculateScore(me, it)
                }
                ExploreSortOption.NEWEST -> filtered.sortedByDescending {
                    ActivityStatusFormatter.parseEpochMillis(it.createdAt)
                }
            }
        }

    val filteredAdminParticipants: List<Profile>
        get() {
            val query = adminSearchQuery.trim().lowercase()
            return adminParticipants.filter { participant ->
                val matchesGender = when (adminGenderFilter) {
                    "Ikhwan" -> participant.genderEnum == Gender.IKHWAN
                    "Akhwat" -> participant.genderEnum == Gender.AKHWAT
                    else -> true
                }
                val matchesCity = adminCityFilter == SakinahConstants.ALL_CITIES_OPTION ||
                    participant.city.equals(adminCityFilter, ignoreCase = true)
                val matchesPlan = when (adminPlanFilter) {
                    "Gratis" -> participant.planEnum == PlanTier.FREE
                    "Member 50 Rb" -> participant.planEnum == PlanTier.MEMBER_50
                    "Member 100 Rb" -> participant.planEnum == PlanTier.MEMBER_100
                    "Member 200 Rb" -> participant.planEnum == PlanTier.MEMBER_200
                    "VIP 500 Rb" -> participant.planEnum == PlanTier.VIP
                    else -> true
                }
                val matchesVerified = when (adminVerifiedFilter) {
                    "Terverifikasi" -> participant.isVerified
                    "Belum Verifikasi" -> !participant.isVerified
                    "Chat Diblokir" -> participant.isChatBlocked
                    else -> true
                }
                val email = adminParticipantEmails[participant.id].orEmpty().lowercase()
                val matchesQuery = query.isEmpty() ||
                    email.contains(query) ||
                    participant.searchableCorpus(isMutualMatch = true).contains(query)

                matchesGender && matchesCity && matchesPlan && matchesVerified && matchesQuery
            }
        }

    val canUndoSkip: Boolean
        get() = skippedProfileIds.isNotEmpty()
}

/** Peristiwa notifikasi sistem terkait izin melihat foto. */
data class PhotoNotificationEvent(
    val id: Int,
    val title: String,
    val text: String,
    val openPhotoSheet: Boolean = true
)

private const val PHOTO_POLL_INTERVAL_MS = 20_000L
private const val PHOTO_NOTIFICATION_ID_REQUEST = 20262
private const val PHOTO_NOTIFICATION_ID_RESULT = 20300

class SakinahViewModel(
    private val repository: SakinahRepository,
    private val updateManager: AppUpdateManager? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        SakinahUiState(isDemoMode = repository.isDemoMode)
    )
    val uiState: StateFlow<SakinahUiState> = _uiState.asStateFlow()

    private var heartbeatJob: Job? = null
    private var chatObserverJob: Job? = null
    private var photoPollJob: Job? = null
    private var knownPendingIncoming: Set<String>? = null
    private var knownOutgoingStatus: Map<String, String>? = null
    private var activityNotificationsActive: Boolean = false

    private val _photoEvents = MutableSharedFlow<PhotoNotificationEvent>(extraBufferCapacity = 8)

    /** Peristiwa untuk ditampilkan sebagai notifikasi sistem (permintaan / jawaban izin foto & nama). */
    val photoEvents: SharedFlow<PhotoNotificationEvent> = _photoEvents.asSharedFlow()

    private val _activityNotificationEvents =
        MutableSharedFlow<List<ActivityNotificationItem>>(extraBufferCapacity = 8)

    /** Notifikasi aktivitas terbaru (biodata dilihat, disukai, cocok, pesan baru, nadzor, izin foto/nama). */
    val activityNotificationEvents: SharedFlow<List<ActivityNotificationItem>> =
        _activityNotificationEvents.asSharedFlow()

    init {
        checkExistingSession()
        checkForAppUpdate(isManual = false)
    }

    private fun checkExistingSession() {
        viewModelScope.launch {
            _uiState.update { it.copy(isInitializing = true) }
            runCatching { repository.getCurrentProfile() }
                .onSuccess { profile ->
                    _uiState.update { it.copy(currentUser = profile, isInitializing = false) }
                    if (profile != null) {
                        onAuthenticatedSessionStarted()
                    }
                }
                .onFailure {
                    _uiState.update { it.copy(currentUser = null, isInitializing = false) }
                }
        }
    }

    private fun onAuthenticatedSessionStarted() {
        startActivityHeartbeat()
        startPhotoRequestPolling()
        refreshAllData()
    }

    /**
     * Memanggil RPC `touch_last_active()` segera setelah masuk dan berkala setiap 2 menit.
     */
    private fun startActivityHeartbeat() {
        heartbeatJob?.cancel()
        heartbeatJob = viewModelScope.launch {
            while (isActive && _uiState.value.currentUser != null) {
                runCatching { repository.touchLastActive() }
                delay(120_000L)
            }
        }
    }

    fun triggerImmediateHeartbeat() {
        if (_uiState.value.currentUser == null) return
        viewModelScope.launch {
            runCatching { repository.touchLastActive() }
        }
    }

    // -------------------------------------------------------------------------
    // AUTENTIKASI
    // -------------------------------------------------------------------------

    fun signIn(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            _uiState.update { it.copy(authError = "Mohon isi email dan kata sandi Anda.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(authLoading = true, authError = null) }
            runCatching { repository.signIn(email, password) }
                .onSuccess { profile ->
                    _uiState.update {
                        it.copy(
                            currentUser = profile,
                            authLoading = false,
                            authError = null,
                            skippedProfileIds = emptyList(),
                            snackbarMessage = "Assalamu'alaikum, ${profile.name}!"
                        )
                    }
                    onAuthenticatedSessionStarted()
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            authLoading = false,
                            authError = friendlyError(err, "Gagal masuk. Periksa kembali email dan kata sandi Anda.")
                        )
                    }
                }
        }
    }

    fun signUp(
        email: String,
        password: String,
        name: String,
        gender: Gender,
        age: Int,
        city: String,
        photoUrl: String = "",
        waliName: String = "",
        waliWhatsapp: String = ""
    ) {
        val cleanWaliDigits = waliWhatsapp.filter { it.isDigit() }
        when {
            email.isBlank() || !email.contains("@") -> {
                _uiState.update { it.copy(authError = "Mohon masukkan alamat email yang valid.") }
                return
            }
            password.length < 6 -> {
                _uiState.update { it.copy(authError = "Kata sandi minimal 6 karakter.") }
                return
            }
            name.trim().length < 2 -> {
                _uiState.update { it.copy(authError = "Nama panggilan minimal 2 karakter.") }
                return
            }
            age !in SakinahConstants.MIN_AGE..SakinahConstants.MAX_AGE -> {
                _uiState.update {
                    it.copy(authError = "Usia peserta harus antara ${SakinahConstants.MIN_AGE} hingga ${SakinahConstants.MAX_AGE} tahun.")
                }
                return
            }
            gender == Gender.AKHWAT && waliWhatsapp.isNotBlank() && cleanWaliDigits.length < 9 -> {
                _uiState.update {
                    it.copy(authError = "Nomor WhatsApp Wali tidak valid (minimal 9 digit angka, mis. 081234567890).")
                }
                return
            }
        }

        viewModelScope.launch {
            _uiState.update { it.copy(authLoading = true, authError = null) }
            runCatching {
                repository.signUp(
                    SignUpInput(
                        email = email,
                        password = password,
                        name = name,
                        gender = gender,
                        age = age,
                        city = city,
                        photoUrl = photoUrl,
                        waliName = if (gender == Gender.AKHWAT) waliName.trim() else "",
                        waliWhatsapp = if (gender == Gender.AKHWAT) waliWhatsapp.trim() else ""
                    )
                )
            }.onSuccess { profile ->
                _uiState.update {
                    it.copy(
                        currentUser = profile,
                        authLoading = false,
                        authError = null,
                        skippedProfileIds = emptyList(),
                        snackbarMessage = "Ahlan wa sahlan, ${profile.name}! Lengkapi biodata Anda di tab Profil Saya."
                    )
                }
                onAuthenticatedSessionStarted()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        authLoading = false,
                        authError = friendlyError(err, "Pendaftaran belum berhasil. Silakan coba kembali.")
                    )
                }
            }
        }
    }

    fun signInDemo(gender: Gender) {
        viewModelScope.launch {
            _uiState.update { it.copy(authLoading = true, authError = null) }
            runCatching { repository.signInDemoAccount(gender.dbValue) }
                .onSuccess { profile ->
                    _uiState.update {
                        it.copy(
                            currentUser = profile,
                            authLoading = false,
                            authError = null,
                            skippedProfileIds = emptyList(),
                            snackbarMessage = "Masuk Mode Demo sebagai ${profile.name} (${profile.genderEnum.label})."
                        )
                    }
                    onAuthenticatedSessionStarted()
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(authLoading = false, authError = friendlyError(err, "Gagal masuk Mode Demo."))
                    }
                }
        }
    }

    fun signInDemoSuperAdmin() {
        viewModelScope.launch {
            _uiState.update { it.copy(authLoading = true, authError = null) }
            runCatching { repository.signInDemoSuperAdmin() }
                .onSuccess { profile ->
                    _uiState.update {
                        it.copy(
                            currentUser = profile,
                            authLoading = false,
                            authError = null,
                            snackbarMessage = "Masuk Mode Demo sebagai ${profile.name}."
                        )
                    }
                    onAuthenticatedSessionStarted()
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            authLoading = false,
                            authError = friendlyError(err, "Gagal masuk sebagai Super Admin demo.")
                        )
                    }
                }
        }
    }

    fun clearAuthError() {
        _uiState.update { it.copy(authError = null) }
    }

    fun clearDeleteAccountError() {
        _uiState.update { it.copy(deleteAccountError = null) }
    }

    fun deleteMyAccount(password: String) {
        if (_uiState.value.isDeletingAccount) return
        if (password.isBlank()) {
            _uiState.update { it.copy(deleteAccountError = "Mohon masukkan kata sandi Anda untuk konfirmasi.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isDeletingAccount = true, deleteAccountError = null) }
            runCatching { repository.deleteMyAccount(password) }
                .onSuccess {
                    heartbeatJob?.cancel()
                    chatObserverJob?.cancel()
                    photoPollJob?.cancel()
                    knownPendingIncoming = null
                    knownOutgoingStatus = null
                    _uiState.value = SakinahUiState(
                        isInitializing = false,
                        isDemoMode = repository.isDemoMode,
                        snackbarMessage = "Akun dan seluruh data Anda telah dihapus secara permanen."
                    )
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isDeletingAccount = false,
                            deleteAccountError = friendlyError(err, "Gagal menghapus akun. Periksa kata sandi Anda.")
                        )
                    }
                }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            heartbeatJob?.cancel()
            chatObserverJob?.cancel()
            photoPollJob?.cancel()
            knownPendingIncoming = null
            knownOutgoingStatus = null
            runCatching { repository.signOut() }
            val currentUpdate = _uiState.value.availableUpdate
            val currentApkPath = _uiState.value.downloadedApkPath
            _uiState.value = SakinahUiState(
                isInitializing = false,
                isDemoMode = repository.isDemoMode,
                availableUpdate = currentUpdate,
                downloadedApkPath = currentApkPath,
                snackbarMessage = "Anda telah keluar dari akun Sakinah."
            )
        }
    }

    // -------------------------------------------------------------------------
    // MUAT ULANG DATA UTAMA
    // -------------------------------------------------------------------------

    fun refreshAllData() {
        if (_uiState.value.currentUser?.isSuperAdmin == true) {
            refreshAdminDashboard()
        } else {
            refreshExplore()
            refreshMatches()
            refreshChatInbox()
            refreshBlockedUsers()
            refreshPaymentOrders()
        }
    }

    fun refreshChatInbox() {
        if (_uiState.value.currentUser?.isSuperAdmin == true) return
        viewModelScope.launch {
            _uiState.update { it.copy(isChatInboxLoading = true) }
            runCatching {
                val me = repository.getCurrentProfile()
                val inbox = repository.fetchChatInbox()
                me to inbox
            }.onSuccess { (me, inbox) ->
                _uiState.update {
                    it.copy(
                        currentUser = me ?: it.currentUser,
                        chatInbox = inbox,
                        isChatInboxLoading = false
                    ).withFreshActiveProfiles()
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isChatInboxLoading = false,
                        snackbarMessage = friendlyError(err, "Gagal memuat daftar obrolan.")
                    )
                }
            }
        }
    }

    fun refreshExplore() {
        viewModelScope.launch {
            _uiState.update { it.copy(isExploreLoading = true) }
            runCatching {
                val me = repository.getCurrentProfile()
                val candidates = repository.fetchExploreCandidates()
                val likeCount = repository.getOutgoingLikeCount()
                Triple(me, candidates, likeCount)
            }.onSuccess { (me, candidates, likeCount) ->
                _uiState.update {
                    it.copy(
                        currentUser = me ?: it.currentUser,
                        rawCandidates = candidates,
                        outgoingLikeCount = likeCount,
                        isExploreLoading = false
                    ).withFreshActiveProfiles()
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isExploreLoading = false,
                        snackbarMessage = friendlyError(err, "Gagal memuat daftar calon peserta.")
                    )
                }
            }
        }
    }

    fun refreshMatches() {
        viewModelScope.launch {
            _uiState.update { it.copy(isMatchesLoading = true) }
            runCatching {
                val matches = repository.fetchMatches()
                val likeCount = repository.getOutgoingLikeCount()
                matches to likeCount
            }.onSuccess { (matches, likeCount) ->
                _uiState.update {
                    it.copy(
                        matches = matches,
                        outgoingLikeCount = likeCount,
                        isMatchesLoading = false
                    ).withFreshActiveProfiles()
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isMatchesLoading = false,
                        snackbarMessage = friendlyError(err, "Gagal memuat daftar cocok.")
                    )
                }
            }
        }
    }

    fun refreshBlockedUsers() {
        viewModelScope.launch {
            runCatching { repository.fetchBlockedUsers() }
                .onSuccess { list -> _uiState.update { it.copy(blockedUsers = list) } }
        }
    }

    fun refreshPaymentOrders() {
        viewModelScope.launch {
            runCatching { repository.fetchPaymentOrders() }
                .onSuccess { list -> _uiState.update { it.copy(paymentOrders = list) } }
        }
    }

    // -------------------------------------------------------------------------
    // FILTER & AKSI JELAJAHI (EXPLORE)
    // -------------------------------------------------------------------------

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun updateSelectedCity(city: String) {
        _uiState.update { it.copy(selectedCity = city) }
    }

    fun updateMinAge(newMin: Int) {
        val clamped = newMin.coerceIn(SakinahConstants.MIN_AGE, SakinahConstants.MAX_AGE)
        _uiState.update { state ->
            val syncedMax = if (state.maxAge < clamped) clamped else state.maxAge
            state.copy(minAge = clamped, maxAge = syncedMax)
        }
    }

    fun updateMaxAge(newMax: Int) {
        val clamped = newMax.coerceIn(SakinahConstants.MIN_AGE, SakinahConstants.MAX_AGE)
        _uiState.update { state ->
            val syncedMin = if (state.minAge > clamped) clamped else state.minAge
            state.copy(minAge = syncedMin, maxAge = clamped)
        }
    }

    fun updateSortOption(option: ExploreSortOption) {
        _uiState.update { it.copy(sortOption = option) }
    }

    fun resetExploreFilters() {
        _uiState.update {
            it.copy(
                searchQuery = "",
                selectedCity = SakinahConstants.ALL_CITIES_OPTION,
                minAge = SakinahConstants.MIN_AGE,
                maxAge = SakinahConstants.MAX_AGE,
                sortOption = ExploreSortOption.LAST_ACTIVE,
                skippedProfileIds = emptyList()
            )
        }
    }

    fun skipProfile(profile: Profile) {
        _uiState.update { state ->
            if (profile.id in state.skippedProfileIds) state
            else state.copy(skippedProfileIds = state.skippedProfileIds + profile.id)
        }
    }

    fun undoLastSkip() {
        _uiState.update { state ->
            if (state.skippedProfileIds.isEmpty()) {
                state.copy(snackbarMessage = "Belum ada profil yang dilewati.")
            } else {
                state.copy(
                    skippedProfileIds = state.skippedProfileIds.dropLast(1),
                    snackbarMessage = "Menampilkan kembali profil sebelumnya."
                )
            }
        }
    }

    fun likeProfile(profile: Profile) {
        viewModelScope.launch {
            runCatching { repository.likeProfile(profile) }
                .onSuccess { result ->
                    _uiState.update { state ->
                        state.copy(
                            rawCandidates = state.rawCandidates.filterNot { it.id == profile.id },
                            outgoingLikeCount = state.outgoingLikeCount + 1,
                            postLikeOfferPopup = profile to result.isMutualMatch,
                            snackbarMessage = null
                        )
                    }
                    refreshMatches()
                    refreshChatInbox()
                }
                .onFailure { err ->
                    if (err is QuotaExceededException) {
                        _uiState.update {
                            it.copy(
                                showUpgradeSheet = true,
                                upgradeReason = err.message
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(snackbarMessage = friendlyError(err, "Belum dapat menyimpan pilihan calon."))
                        }
                    }
                }
        }
    }

    fun dismissPostLikeOfferPopup(showSavedHint: Boolean = false) {
        _uiState.update { state ->
            val target = state.postLikeOfferPopup
            state.copy(
                postLikeOfferPopup = null,
                snackbarMessage = if (showSavedHint && target != null) {
                    "${target.first.displayName(target.second)} disimpan di halaman Suka. Silakan lanjutkan penjelajahan."
                } else {
                    state.snackbarMessage
                }
            )
        }
    }

    // -------------------------------------------------------------------------
    // COCOK, CATATAN PRIBADI & OBROLAN REAL-TIME
    // -------------------------------------------------------------------------

    fun cancelMatchOrLike(targetUserId: String) {
        viewModelScope.launch {
            runCatching { repository.cancelLike(targetUserId) }
                .onSuccess {
                    if (_uiState.value.activeChatPartner?.id == targetUserId) {
                        closeChat()
                    }
                    _uiState.update {
                        it.copy(snackbarMessage = "Pilihan ta'aruf telah dibatalkan.")
                    }
                    refreshExplore()
                    refreshMatches()
                    refreshChatInbox()
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(snackbarMessage = friendlyError(err, "Gagal membatalkan pilihan."))
                    }
                }
        }
    }

    fun openPrivateNoteSheet(match: MatchSummary) {
        _uiState.update { it.copy(privateNoteTarget = match) }
    }

    fun closePrivateNoteSheet() {
        _uiState.update { it.copy(privateNoteTarget = null) }
    }

    fun savePrivateNote(targetUserId: String, stage: String, note: String) {
        viewModelScope.launch {
            runCatching { repository.savePrivateNote(targetUserId, stage, note) }
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            privateNoteTarget = null,
                            snackbarMessage = "Catatan pribadi & tahap ta'aruf tersimpan."
                        )
                    }
                    refreshMatches()
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(snackbarMessage = friendlyError(err, "Gagal menyimpan catatan pribadi."))
                    }
                }
        }
    }

    fun openChat(partner: Profile, isMutual: Boolean? = null) {
        val resolvedMutual = isMutual ?: _uiState.value.mutualMatches.any { it.profile.id == partner.id }

        chatObserverJob?.cancel()
        _uiState.update {
            it.copy(
                activeChatPartner = partner,
                activeChatIsMutual = resolvedMutual,
                activeNadzorInfo = null,
                isNadzorLoading = resolvedMutual,
                isSavingNadzor = false,
                chatMessages = emptyList(),
                isChatLoading = true
            )
        }

        viewModelScope.launch {
            runCatching {
                val me = repository.getCurrentProfile()
                val initial = repository.fetchMessages(partner.id)
                val inbox = runCatching { repository.fetchChatInbox() }.getOrNull()
                Triple(me, initial, inbox)
            }.onSuccess { (me, initial, inbox) ->
                _uiState.update { state ->
                    state.copy(
                        currentUser = me ?: state.currentUser,
                        chatMessages = initial,
                        chatInbox = inbox ?: state.chatInbox,
                        isChatLoading = false
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isChatLoading = false,
                        snackbarMessage = friendlyError(err, "Gagal memuat riwayat obrolan.")
                    )
                }
            }
        }

        if (resolvedMutual) {
            viewModelScope.launch {
                runCatching { repository.fetchNadzorInfo(partner.id) }
                    .onSuccess { info ->
                        _uiState.update { state ->
                            if (state.activeChatPartner?.id == partner.id) {
                                state.copy(activeNadzorInfo = info, isNadzorLoading = false)
                            } else {
                                state
                            }
                        }
                    }
                    .onFailure {
                        _uiState.update { it.copy(isNadzorLoading = false) }
                    }
            }
        }

        chatObserverJob = viewModelScope.launch {
            repository.observeMessages(partner.id)
                .catch { /* Abaikan gangguan koneksi sesaat */ }
                .collect { incoming ->
                    _uiState.update { state ->
                        val exists = state.chatMessages.any { it.id == incoming.id }
                        if (exists) state
                        else state.copy(chatMessages = state.chatMessages + incoming)
                    }
                }
        }
    }

    fun closeChat() {
        chatObserverJob?.cancel()
        chatObserverJob = null
        _uiState.update {
            it.copy(
                activeChatPartner = null,
                activeChatIsMutual = false,
                activeNadzorInfo = null,
                isNadzorLoading = false,
                isSavingNadzor = false,
                chatMessages = emptyList(),
                isChatLoading = false
            )
        }
        refreshChatInbox()
    }

    fun requestWaliContactOnly() {
        val partner = _uiState.value.activeChatPartner ?: return
        if (!_uiState.value.activeChatIsMutual) {
            _uiState.update {
                it.copy(snackbarMessage = "Kontak wali hanya tersedia untuk pasangan saling cocok.")
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingNadzor = true) }
            runCatching {
                repository.saveNadzorAndRequestWali(partner.id, NadzorScheduleInput())
            }.onSuccess { info ->
                _uiState.update { state ->
                    val msg = if (info.waliWhatsapp.isNotBlank()) {
                        "Alhamdulillah, nomor WhatsApp Wali telah ditampilkan. Silakan hubungi dengan penuh adab."
                    } else {
                        "Permintaan kontak wali tercatat. Calon pasangan belum melengkapi nomor WA Wali di profilnya."
                    }
                    state.copy(
                        activeNadzorInfo = info,
                        isSavingNadzor = false,
                        snackbarMessage = msg
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSavingNadzor = false,
                        snackbarMessage = friendlyError(err, "Belum dapat memproses permintaan nomor WA Wali.")
                    )
                }
            }
        }
    }

    fun saveNadzorSchedule(input: NadzorScheduleInput) {
        val partner = _uiState.value.activeChatPartner ?: return
        if (!_uiState.value.activeChatIsMutual) {
            _uiState.update {
                it.copy(snackbarMessage = "Jadwal nadzor hanya tersedia untuk pasangan saling cocok.")
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingNadzor = true) }
            runCatching {
                repository.saveNadzorAndRequestWali(partner.id, input)
            }.onSuccess { info ->
                _uiState.update { state ->
                    val msg = if (info.waliWhatsapp.isNotBlank()) {
                        "Jadwal nadzor (${info.formattedSchedule()}) tersimpan & Nomor WA Wali kini ditampilkan."
                    } else {
                        "Jadwal nadzor (${info.formattedSchedule()}) tersimpan. Calon pasangan belum mencantumkan nomor WA Wali."
                    }
                    state.copy(
                        activeNadzorInfo = info,
                        isSavingNadzor = false,
                        snackbarMessage = msg
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSavingNadzor = false,
                        snackbarMessage = friendlyError(err, "Gagal menyimpan jadwal nadzor.")
                    )
                }
            }
        }
    }

    fun sendChatMessage(text: String) {
        val partner = _uiState.value.activeChatPartner ?: return
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSendingMessage = true) }
            runCatching { repository.sendMessage(partner.id, trimmed) }
                .onSuccess { sent ->
                    _uiState.update { state ->
                        val exists = state.chatMessages.any { it.id == sent.id }
                        state.copy(
                            chatMessages = if (exists) state.chatMessages else state.chatMessages + sent,
                            isSendingMessage = false
                        )
                    }
                    refreshChatInbox()
                }
                .onFailure { err ->
                    when (err) {
                        is ChatModerationException -> {
                            _uiState.update { state ->
                                val updatedMe = state.currentUser?.copy(
                                    chatWarningCount = err.warningCount,
                                    isChatBlocked = err.isChatBlocked,
                                    chatBlockedReason = if (err.isChatBlocked) err.message else state.currentUser.chatBlockedReason
                                )
                                state.copy(
                                    currentUser = updatedMe,
                                    isSendingMessage = false,
                                    chatModerationAlert = ChatModerationAlert(
                                        warningCount = err.warningCount,
                                        isChatBlocked = err.isChatBlocked,
                                        message = err.message
                                    )
                                )
                            }
                        }
                        is QuotaExceededException -> {
                            _uiState.update {
                                it.copy(
                                    isSendingMessage = false,
                                    showUpgradeSheet = true,
                                    upgradeReason = err.message
                                )
                            }
                        }
                        else -> {
                            _uiState.update {
                                it.copy(
                                    isSendingMessage = false,
                                    snackbarMessage = friendlyError(err, "Pesan belum berhasil dikirim.")
                                )
                            }
                        }
                    }
                }
        }
    }

    fun dismissChatModerationAlert() {
        _uiState.update { it.copy(chatModerationAlert = null) }
    }

    // -------------------------------------------------------------------------
    // PROFIL SAYA
    // -------------------------------------------------------------------------

    fun updateMyProfile(payload: ProfileUpdatePayload) {
        if (payload.name.trim().length < 2) {
            _uiState.update { it.copy(snackbarMessage = "Nama panggilan minimal 2 karakter.") }
            return
        }
        if (payload.age !in SakinahConstants.MIN_AGE..SakinahConstants.MAX_AGE) {
            _uiState.update {
                it.copy(snackbarMessage = "Usia harus antara ${SakinahConstants.MIN_AGE}–${SakinahConstants.MAX_AGE} tahun.")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSavingProfile = true) }
            runCatching { repository.updateMyProfile(payload) }
                .onSuccess { updated ->
                    _uiState.update {
                        it.copy(
                            currentUser = updated,
                            isSavingProfile = false,
                            snackbarMessage = "Biodata & pengaturan profil berhasil disimpan."
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isSavingProfile = false,
                            snackbarMessage = friendlyError(err, "Gagal menyimpan perubahan profil.")
                        )
                    }
                }
        }
    }

    // -------------------------------------------------------------------------
    // MODERASI (LAPOR & BLOKIR)
    // -------------------------------------------------------------------------

    fun recordBiodataView(profile: Profile) {
        val me = _uiState.value.currentUser
        if (me != null && !me.isSuperAdmin && profile.id != me.id) {
            viewModelScope.launch {
                runCatching { repository.recordBiodataView(profile.id) }
            }
        }
    }

    fun openBiodataSheet(profile: Profile, isMutualMatch: Boolean) {
        _uiState.update { it.copy(biodataSheetTarget = profile to isMutualMatch) }
        recordBiodataView(profile)
    }

    fun closeBiodataSheet() {
        _uiState.update { it.copy(biodataSheetTarget = null) }
    }

    fun requestReportUser(profile: Profile) {
        _uiState.update { it.copy(reportTarget = profile) }
    }

    fun dismissReportDialog() {
        _uiState.update { it.copy(reportTarget = null) }
    }

    fun submitReport(profile: Profile, reason: String, details: String) {
        viewModelScope.launch {
            runCatching { repository.reportUser(profile.id, reason, details) }
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            reportTarget = null,
                            snackbarMessage = "Laporan telah dikirim ke tim moderasi Sakinah. Jazakumullahu khairan."
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            reportTarget = null,
                            snackbarMessage = friendlyError(err, "Gagal mengirim laporan.")
                        )
                    }
                }
        }
    }

    fun requestBlockUser(profile: Profile) {
        _uiState.update { it.copy(blockTarget = profile) }
    }

    fun dismissBlockDialog() {
        _uiState.update { it.copy(blockTarget = null) }
    }

    fun confirmBlockUser(profile: Profile) {
        viewModelScope.launch {
            runCatching { repository.blockUser(profile.id) }
                .onSuccess {
                    if (_uiState.value.activeChatPartner?.id == profile.id) {
                        closeChat()
                    }
                    _uiState.update { state ->
                        state.copy(
                            blockTarget = null,
                            biodataSheetTarget = null,
                            rawCandidates = state.rawCandidates.filterNot { it.id == profile.id },
                            matches = state.matches.filterNot { it.profile.id == profile.id },
                            snackbarMessage = "Akun telah diblokir dan disembunyikan dari daftar Anda."
                        )
                    }
                    refreshBlockedUsers()
                    refreshExplore()
                    refreshMatches()
                    refreshChatInbox()
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            blockTarget = null,
                            snackbarMessage = friendlyError(err, "Gagal memblokir akun.")
                        )
                    }
                }
        }
    }

    fun unblockUser(blockedId: String) {
        viewModelScope.launch {
            runCatching { repository.unblockUser(blockedId) }
                .onSuccess {
                    _uiState.update {
                        it.copy(snackbarMessage = "Blokir akun berhasil dibuka.")
                    }
                    refreshBlockedUsers()
                    refreshExplore()
                    refreshMatches()
                    refreshChatInbox()
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(snackbarMessage = friendlyError(err, "Gagal membuka blokir."))
                    }
                }
        }
    }

    // -------------------------------------------------------------------------
    // PAKET KEANGGOTAAN & MIDTRANS
    // -------------------------------------------------------------------------

    fun openUpgradeSheet(reason: String? = null) {
        _uiState.update { it.copy(showUpgradeSheet = true, upgradeReason = reason) }
        refreshPaymentOrders()
    }

    fun closeUpgradeSheet() {
        _uiState.update { it.copy(showUpgradeSheet = false, upgradeReason = null) }
    }

    fun recordWhatsAppShareStep() {
        if (_uiState.value.isRecordingWaShare) return
        viewModelScope.launch {
            _uiState.update { it.copy(isRecordingWaShare = true) }
            runCatching { repository.recordWhatsAppShareStep() }
                .onSuccess { res ->
                    _uiState.update { state ->
                        val updatedMe = state.currentUser?.copy(
                            waShareProgress = res.waShareProgress,
                            bonusLikeQuota = res.bonusLikeQuota
                        )
                        state.copy(
                            currentUser = updatedMe,
                            isRecordingWaShare = false,
                            upgradeReason = if (res.rewardGranted) null else state.upgradeReason,
                            snackbarMessage = res.message.ifBlank {
                                if (res.rewardGranted) {
                                    "Alhamdulillah! Anda mendapatkan +${res.rewardAmount} kesempatan menyukai calon pasangan."
                                } else {
                                    "Progres berbagi WhatsApp: ${res.waShareProgress}/5 grup."
                                }
                            }
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isRecordingWaShare = false,
                            snackbarMessage = friendlyError(err, "Belum dapat mencatat progres berbagi WhatsApp.")
                        )
                    }
                }
        }
    }

    fun notifyWhatsAppShareIncomplete() {
        _uiState.update {
            it.copy(
                snackbarMessage = "Pastikan pesan iklan sudah dikirim ke 1 grup WhatsApp sebelum kembali ke Sakinah."
            )
        }
    }

    fun startMidtransPayment(targetTier: PlanTier) {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessingPayment = true) }
            runCatching { repository.createMidtransPayment(targetTier) }
                .onSuccess { response ->
                    refreshPaymentOrders()
                    _uiState.update {
                        it.copy(
                            isProcessingPayment = false,
                            pendingSnapUrl = response.redirectUrl,
                            snackbarMessage = if (repository.isDemoMode) {
                                "Pesanan demo ${response.orderId} dibuat. Klik \"Cek Status Bayar\" untuk simulasi pelunasan."
                            } else {
                                "Tautan pembayaran Midtrans siap. Selesaikan lewat QRIS / Virtual Account."
                            }
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isProcessingPayment = false,
                            snackbarMessage = friendlyError(err, "Gagal membuat pembayaran Midtrans.")
                        )
                    }
                }
        }
    }

    fun consumePendingSnapUrl() {
        _uiState.update { it.copy(pendingSnapUrl = null) }
    }

    fun checkPaymentStatus(orderId: String? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessingPayment = true) }
            val previousTier = _uiState.value.currentUser?.planEnum
            runCatching {
                val updatedProfile = repository.checkPaymentStatus(orderId)
                val orders = repository.fetchPaymentOrders()
                updatedProfile to orders
            }.onSuccess { (updatedProfile, orders) ->
                val upgraded = previousTier != null && updatedProfile.planEnum.rank > previousTier.rank
                _uiState.update {
                    it.copy(
                        currentUser = updatedProfile,
                        paymentOrders = orders,
                        isProcessingPayment = false,
                        snackbarMessage = if (upgraded) {
                            "Alhamdulillah! Paket Anda kini aktif sebagai ${updatedProfile.planEnum.title}."
                        } else {
                            "Status pembayaran telah diperbarui. Paket aktif: ${updatedProfile.planEnum.title}."
                        }
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isProcessingPayment = false,
                        snackbarMessage = friendlyError(err, "Gagal memeriksa status pembayaran.")
                    )
                }
            }
        }
    }

    // -------------------------------------------------------------------------
    // PANEL SUPER ADMIN
    // -------------------------------------------------------------------------

    fun refreshAdminDashboard() {
        if (_uiState.value.currentUser?.isSuperAdmin != true) return
        viewModelScope.launch {
            _uiState.update { it.copy(isAdminLoading = true) }
            runCatching { repository.fetchAdminDashboard() }
                .onSuccess { dashboard ->
                    _uiState.update {
                        it.copy(
                            isAdminLoading = false,
                            adminParticipants = dashboard.participants,
                            adminParticipantEmails = dashboard.participantEmails,
                            adminReports = dashboard.reports,
                            adminPayments = dashboard.payments,
                            adminTotalMutualMatches = dashboard.totalMutualMatches
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isAdminLoading = false,
                            snackbarMessage = friendlyError(err, "Gagal memuat data Panel Super Admin.")
                        )
                    }
                }
        }
    }

    fun updateAdminSearchQuery(query: String) {
        _uiState.update { it.copy(adminSearchQuery = query) }
    }

    fun updateAdminGenderFilter(gender: String) {
        _uiState.update { it.copy(adminGenderFilter = gender) }
    }

    fun updateAdminCityFilter(city: String) {
        _uiState.update { it.copy(adminCityFilter = city) }
    }

    fun updateAdminPlanFilter(plan: String) {
        _uiState.update { it.copy(adminPlanFilter = plan) }
    }

    fun updateAdminVerifiedFilter(verified: String) {
        _uiState.update { it.copy(adminVerifiedFilter = verified) }
    }

    fun resetAdminFilters() {
        _uiState.update {
            it.copy(
                adminSearchQuery = "",
                adminGenderFilter = "Semua",
                adminCityFilter = SakinahConstants.ALL_CITIES_OPTION,
                adminPlanFilter = "Semua",
                adminVerifiedFilter = "Semua"
            )
        }
    }

    fun adminUpdateParticipant(
        userId: String,
        isVerified: Boolean,
        planTier: PlanTier,
        isActive: Boolean,
        unblockChat: Boolean = false
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isAdminSaving = true) }
            runCatching {
                repository.adminUpdateParticipant(
                    userId = userId,
                    isVerified = isVerified,
                    planTier = planTier,
                    isActive = isActive,
                    unblockChat = unblockChat
                )
            }.onSuccess { updated ->
                _uiState.update { state ->
                    state.copy(
                        isAdminSaving = false,
                        adminParticipants = state.adminParticipants.map {
                            if (it.id == updated.id) updated else it
                        },
                        snackbarMessage = if (unblockChat) {
                            "Blokir obrolan ${updated.name} dibuka & status peserta diperbarui."
                        } else {
                            "Status peserta ${updated.name} berhasil diperbarui."
                        }
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isAdminSaving = false,
                        snackbarMessage = friendlyError(err, "Gagal memperbarui status peserta.")
                    )
                }
            }
        }
    }

    fun adminUpdateReportStatus(reportId: String, status: String) {
        viewModelScope.launch {
            runCatching { repository.adminUpdateReportStatus(reportId, status) }
                .onSuccess {
                    _uiState.update { state ->
                        state.copy(
                            adminReports = state.adminReports.map {
                                if (it.id == reportId) it.copy(status = status) else it
                            },
                            snackbarMessage = "Status laporan berhasil diperbarui."
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(snackbarMessage = friendlyError(err, "Gagal memperbarui status laporan."))
                    }
                }
        }
    }

    fun openChangePasswordDialog() {
        _uiState.update {
            it.copy(
                showChangePasswordDialog = true,
                changePasswordError = null
            )
        }
    }

    fun dismissChangePasswordDialog() {
        if (_uiState.value.isChangingPassword) return
        _uiState.update {
            it.copy(
                showChangePasswordDialog = false,
                changePasswordError = null
            )
        }
    }

    fun clearChangePasswordError() {
        _uiState.update { it.copy(changePasswordError = null) }
    }

    fun changePassword(
        currentPassword: String,
        newPassword: String,
        confirmPassword: String
    ) {
        when {
            currentPassword.isBlank() -> {
                _uiState.update { it.copy(changePasswordError = "Mohon isi kata sandi saat ini.") }
                return
            }
            newPassword.length < 6 -> {
                _uiState.update { it.copy(changePasswordError = "Kata sandi baru minimal 6 karakter.") }
                return
            }
            newPassword != confirmPassword -> {
                _uiState.update { it.copy(changePasswordError = "Konfirmasi kata sandi baru tidak cocok.") }
                return
            }
            newPassword == currentPassword -> {
                _uiState.update {
                    it.copy(changePasswordError = "Kata sandi baru harus berbeda dari kata sandi saat ini.")
                }
                return
            }
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isChangingPassword = true, changePasswordError = null) }
            runCatching {
                repository.changePassword(
                    currentPassword = currentPassword,
                    newPassword = newPassword
                )
            }.onSuccess {
                _uiState.update {
                    it.copy(
                        isChangingPassword = false,
                        showChangePasswordDialog = false,
                        changePasswordError = null,
                        snackbarMessage = "Kata sandi Super Admin berhasil diperbarui."
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isChangingPassword = false,
                        changePasswordError = friendlyError(err, "Gagal memperbarui kata sandi.")
                    )
                }
            }
        }
    }

    // -------------------------------------------------------------------------
    // PEMBARUAN APLIKASI (IN-APP UPDATE)
    // -------------------------------------------------------------------------

    fun checkForAppUpdate(isManual: Boolean = false) {
        if (BuildConfig.IS_PLAY_STORE_BUILD) return
        val manager = updateManager ?: return
        if (_uiState.value.isCheckingUpdate) return

        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingUpdate = true, updateError = null) }
            when (val result = manager.checkForUpdate()) {
                is UpdateCheckResult.UpdateAvailable -> {
                    _uiState.update {
                        it.copy(
                            isCheckingUpdate = false,
                            availableUpdate = result.info,
                            showUpdateDialog = true,
                            updateError = null
                        )
                    }
                }
                is UpdateCheckResult.UpToDate -> {
                    _uiState.update {
                        it.copy(
                            isCheckingUpdate = false,
                            availableUpdate = null,
                            showUpdateDialog = false,
                            snackbarMessage = if (isManual) {
                                "Aplikasi Sakinah Anda sudah versi terbaru (v${BuildConfig.VERSION_NAME})."
                            } else {
                                it.snackbarMessage
                            }
                        )
                    }
                }
                is UpdateCheckResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isCheckingUpdate = false,
                            snackbarMessage = if (isManual) result.message else it.snackbarMessage
                        )
                    }
                }
            }
        }
    }

    fun openUpdateDialog() {
        if (_uiState.value.availableUpdate != null) {
            _uiState.update { it.copy(showUpdateDialog = true, updateError = null) }
        } else {
            checkForAppUpdate(isManual = true)
        }
    }

    fun dismissUpdateDialog() {
        _uiState.update { it.copy(showUpdateDialog = false) }
    }

    fun downloadUpdateApk(onApkReady: (File) -> Unit) {
        val manager = updateManager ?: return
        val info = _uiState.value.availableUpdate ?: return
        if (_uiState.value.isDownloadingUpdate) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isDownloadingUpdate = true,
                    downloadProgress = 0,
                    updateError = null
                )
            }
            runCatching {
                manager.downloadApk(info) { percent ->
                    _uiState.update { it.copy(downloadProgress = percent) }
                }
            }.onSuccess { apkFile ->
                _uiState.update {
                    it.copy(
                        isDownloadingUpdate = false,
                        downloadProgress = 100,
                        downloadedApkPath = apkFile.absolutePath,
                        updateError = null
                    )
                }
                onApkReady(apkFile)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isDownloadingUpdate = false,
                        updateError = friendlyError(
                            err,
                            "Gagal mengunduh berkas pembaruan. Coba lagi atau unduh via browser."
                        )
                    )
                }
            }
        }
    }

    fun showMessage(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    fun consumeSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    // -------------------------------------------------------------------------
    // IZIN MELIHAT FOTO
    // -------------------------------------------------------------------------

    private fun startPhotoRequestPolling() {
        photoPollJob?.cancel()
        photoPollJob = viewModelScope.launch {
            while (isActive && _uiState.value.currentUser != null) {
                if (_uiState.value.currentUser?.isSuperAdmin != true) {
                    runCatching { syncActivityNotifications() }
                    runCatching { syncPhotoRequests() }
                }
                delay(PHOTO_POLL_INTERVAL_MS)
            }
        }
    }

    /** Memuat daftar permintaan foto dan memicu notifikasi bila ada permintaan / jawaban baru. */
    private suspend fun syncPhotoRequests() {
        val data = repository.fetchPhotoRequests()
        val previousPending = knownPendingIncoming
        val previousOutgoing = knownOutgoingStatus

        val newPending = data.pendingIncoming.filter { previousPending == null || it.id !in previousPending }
        if (newPending.isNotEmpty() && !activityNotificationsActive) {
            val text = if (newPending.size == 1) {
                "${newPending.first().peerName} memohon izin untuk melihat foto & nama asli Anda. Ketuk untuk menyetujui atau menolak."
            } else {
                "Ada ${newPending.size} permohonan izin melihat foto & nama asli Anda. Ketuk untuk menanggapi."
            }
            _photoEvents.tryEmit(
                PhotoNotificationEvent(
                    id = PHOTO_NOTIFICATION_ID_REQUEST,
                    title = "Permohonan Izin Foto & Nama",
                    text = text
                )
            )
        }

        var outcomeChanged = false
        if (previousOutgoing != null) {
            data.outgoing
                .filter { it.status != "pending" && previousOutgoing[it.id] != it.status }
                .forEach { item ->
                    outcomeChanged = true
                    val approved = item.status == "approved"
                    if (!activityNotificationsActive) _photoEvents.tryEmit(
                        PhotoNotificationEvent(
                            id = PHOTO_NOTIFICATION_ID_RESULT + item.id.hashCode().and(0xFFF),
                            title = if (approved) "Foto & Nama Asli Diizinkan" else "Permohonan Foto Belum Disetujui",
                            text = if (approved) {
                                "${item.peerName} mengizinkan Anda melihat foto & nama aslinya. Ketuk untuk membuka."
                            } else {
                                "${item.peerName} belum berkenan membuka foto & nama aslinya saat ini. Mohon dimaklumi."
                            },
                            openPhotoSheet = false
                        )
                    )
                }
        }

        knownPendingIncoming = data.pendingIncoming.map { it.id }.toSet()
        knownOutgoingStatus = data.outgoing.associate { it.id to it.status }
        _uiState.update { it.copy(photoRequests = data) }

        if (outcomeChanged) {
            refreshExplore()
            refreshMatches()
            refreshChatInbox()
        }
    }

    fun refreshPhotoRequests() {
        if (_uiState.value.currentUser == null) return
        viewModelScope.launch {
            runCatching { syncPhotoRequests() }
        }
    }

    private suspend fun syncActivityNotifications() {
        val items = repository.fetchActivityNotifications()
        activityNotificationsActive = true
        _uiState.update { it.copy(activityNotifications = items) }
        val unread = items.filter { !it.isRead }
        if (unread.isNotEmpty()) {
            _activityNotificationEvents.tryEmit(unread)
        }
    }

    fun refreshActivityNotifications() {
        if (_uiState.value.currentUser == null) return
        viewModelScope.launch {
            runCatching { syncActivityNotifications() }
        }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch {
            runCatching { repository.markNotificationsRead(null) }
                .onSuccess {
                    _uiState.update { state ->
                        state.copy(
                            activityNotifications = state.activityNotifications.map { it.copy(isRead = true) }
                        )
                    }
                }
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            runCatching { repository.markNotificationsRead(notificationId) }
                .onSuccess {
                    _uiState.update { state ->
                        state.copy(
                            activityNotifications = state.activityNotifications.map {
                                if (it.id == notificationId) it.copy(isRead = true) else it
                            }
                        )
                    }
                }
        }
    }

    fun openPhotoRequestsSheet() {
        _uiState.update { it.copy(showPhotoRequestsSheet = true) }
        refreshPhotoRequests()
        refreshActivityNotifications()
    }

    fun closePhotoRequestsSheet() {
        _uiState.update { it.copy(showPhotoRequestsSheet = false) }
    }

    /** Meminta izin kepada [owner] agar fotonya boleh dilihat. */
    fun requestPhotoAccess(owner: Profile) {
        if (owner.id in _uiState.value.photoActionIds) return
        _uiState.update { it.copy(photoActionIds = it.photoActionIds + owner.id) }
        viewModelScope.launch {
            runCatching { repository.requestPhotoAccess(owner.id) }
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            photoActionIds = it.photoActionIds - owner.id,
                            snackbarMessage = "Permohonan izin melihat foto & nama asli telah dikirim. Mohon menunggu persetujuan beliau."
                        ).withPhotoAccess(owner.id, PhotoAccess.PENDING)
                    }
                    refreshPhotoRequests()
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            photoActionIds = it.photoActionIds - owner.id,
                            snackbarMessage = friendlyError(err, "Gagal mengirim permohonan izin foto.")
                        )
                    }
                }
        }
    }

    /** Pemilik foto menyetujui atau menolak permohonan melihat foto. */
    fun respondPhotoRequest(item: PhotoRequestItem, approve: Boolean) {
        if (item.id in _uiState.value.photoActionIds) return
        _uiState.update { it.copy(photoActionIds = it.photoActionIds + item.id) }
        viewModelScope.launch {
            runCatching { repository.respondPhotoRequest(item.id, approve) }
                .onSuccess {
                    _uiState.update { state ->
                        val updatedIncoming = state.photoRequests.incoming.map {
                            if (it.id == item.id) it.copy(status = if (approve) "approved" else "declined") else it
                        }
                        state.copy(
                            photoActionIds = state.photoActionIds - item.id,
                            photoRequests = state.photoRequests.copy(incoming = updatedIncoming),
                            snackbarMessage = if (approve) {
                                "Alhamdulillah, ${item.peerName} kini dapat melihat foto & nama asli Anda."
                            } else {
                                "Permohonan dari ${item.peerName} telah Anda tolak dengan baik."
                            }
                        )
                    }
                    knownPendingIncoming = knownPendingIncoming.orEmpty() - item.id
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            photoActionIds = it.photoActionIds - item.id,
                            snackbarMessage = friendlyError(err, "Gagal menanggapi permohonan foto.")
                        )
                    }
                }
        }
    }

    /** Menyetel status izin foto seorang profil pada semua daftar yang sedang ditampilkan. */
    private fun SakinahUiState.withPhotoAccess(ownerId: String, access: String): SakinahUiState {
        fun Profile.patch(): Profile = if (id == ownerId) copy(photoAccess = access) else this
        return copy(
            rawCandidates = rawCandidates.map { it.patch() },
            matches = matches.map { it.copy(profile = it.profile.patch()) },
            chatInbox = chatInbox.copy(threads = chatInbox.threads.map { it.copy(profile = it.profile.patch()) }),
            activeChatPartner = activeChatPartner?.patch(),
            biodataSheetTarget = biodataSheetTarget?.let { (p, mutual) -> p.patch() to mutual }
        )
    }

    /** Menyelaraskan profil yang sedang dibuka (obrolan / biodata) dengan data terbaru (mis. foto baru diizinkan). */
    private fun SakinahUiState.withFreshActiveProfiles(): SakinahUiState {
        val fresh = HashMap<String, Profile>()
        rawCandidates.forEach { fresh[it.id] = it }
        matches.forEach { fresh[it.profile.id] = it.profile }
        chatInbox.threads.forEach { fresh[it.profile.id] = it.profile }
        return copy(
            activeChatPartner = activeChatPartner?.let { fresh[it.id] ?: it },
            biodataSheetTarget = biodataSheetTarget?.let { (p, mutual) -> (fresh[p.id] ?: p) to mutual }
        )
    }

    private fun friendlyError(throwable: Throwable, fallback: String): String {
        val raw = throwable.message?.trim().orEmpty()
        return when {
            raw.isEmpty() -> fallback
            raw.contains("Invalid login credentials", ignoreCase = true) ->
                "Email atau kata sandi belum sesuai."
            raw.contains("User already registered", ignoreCase = true) ->
                "Email tersebut sudah terdaftar. Silakan masuk."
            raw.contains("Unable to resolve host", ignoreCase = true) ->
                "Koneksi internet tidak tersedia. Periksa jaringan Anda."
            raw.length > 180 -> fallback
            else -> raw
        }
    }

    override fun onCleared() {
        super.onCleared()
        heartbeatJob?.cancel()
        chatObserverJob?.cancel()
        photoPollJob?.cancel()
    }

    class Factory(
        private val repository: SakinahRepository,
        private val updateManager: AppUpdateManager? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SakinahViewModel(repository, updateManager) as T
        }
    }
}
