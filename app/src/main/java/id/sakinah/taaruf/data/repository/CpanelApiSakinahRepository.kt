package id.sakinah.taaruf.data.repository

import id.sakinah.taaruf.data.model.ActivityNotificationItem
import id.sakinah.taaruf.data.model.AdminDashboardData
import id.sakinah.taaruf.data.model.AdminPaymentItem
import id.sakinah.taaruf.data.model.AdminReportItem
import id.sakinah.taaruf.data.model.BlockedUserSummary
import id.sakinah.taaruf.data.model.ChatInboxData
import id.sakinah.taaruf.data.model.ChatThreadSummary
import id.sakinah.taaruf.data.model.LikeActionResult
import id.sakinah.taaruf.data.model.MatchSummary
import id.sakinah.taaruf.data.model.MessageRecord
import id.sakinah.taaruf.data.model.MidtransPaymentResponse
import id.sakinah.taaruf.data.model.NadzorInfo
import id.sakinah.taaruf.data.model.NadzorScheduleInput
import id.sakinah.taaruf.data.model.PhotoRequestsData
import id.sakinah.taaruf.data.model.PaymentOrder
import id.sakinah.taaruf.data.model.PlanTier
import id.sakinah.taaruf.data.model.PrivateNote
import id.sakinah.taaruf.data.model.Profile
import id.sakinah.taaruf.data.model.ShareBonusResult
import id.sakinah.taaruf.data.model.ProfileUpdatePayload
import id.sakinah.taaruf.data.model.SignUpInput
import id.sakinah.taaruf.data.remote.CpanelApiClient
import id.sakinah.taaruf.data.remote.CpanelApiException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.isActive
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

@Serializable
internal data class CpanelAuthResponse(
    @SerialName("token") val token: String,
    @SerialName("profile") val profile: Profile
)

@Serializable
internal data class CpanelCountResponse(
    @SerialName("count") val count: Int = 0
)

@Serializable
internal data class CpanelLikeResponse(
    @SerialName("is_mutual_match") val isMutualMatch: Boolean = false
)

@Serializable
internal data class CpanelMatchSummaryDto(
    @SerialName("profile") val profile: Profile,
    @SerialName("is_mutual") val isMutual: Boolean = false,
    @SerialName("liked_at") val likedAt: String = "",
    @SerialName("note") val note: PrivateNote? = null
) {
    fun toDomain(): MatchSummary = MatchSummary(
        profile = profile,
        isMutual = isMutual,
        likedAt = likedAt,
        note = note
    )
}

@Serializable
internal data class CpanelChatThreadDto(
    @SerialName("profile") val profile: Profile,
    @SerialName("is_mutual") val isMutual: Boolean = false,
    @SerialName("last_message") val lastMessage: String = "",
    @SerialName("last_sender_id") val lastSenderId: String = "",
    @SerialName("last_message_at") val lastMessageAt: String = "",
    @SerialName("sent_by_me_count") val sentByMeCount: Int = 0
) {
    fun toDomain(): ChatThreadSummary = ChatThreadSummary(
        profile = profile,
        isMutual = isMutual,
        lastMessage = lastMessage,
        lastSenderId = lastSenderId,
        lastMessageAt = lastMessageAt,
        sentByMeCount = sentByMeCount
    )
}

@Serializable
internal data class CpanelChatInboxDto(
    @SerialName("used_chat_partners_count") val usedChatPartnersCount: Int = 0,
    @SerialName("threads") val threads: List<CpanelChatThreadDto> = emptyList()
) {
    fun toDomain(): ChatInboxData = ChatInboxData(
        usedChatPartnersCount = usedChatPartnersCount,
        threads = threads.map { it.toDomain() }
    )
}

@Serializable
internal data class CpanelProfileEnvelope(
    @SerialName("profile") val profile: Profile? = null
)

@Serializable
internal data class CpanelAdminReportDto(
    @SerialName("id") val id: String = "",
    @SerialName("reporter_id") val reporterId: String = "",
    @SerialName("reporter_name") val reporterName: String = "Peserta",
    @SerialName("reported_id") val reportedId: String = "",
    @SerialName("reported_name") val reportedName: String = "Peserta",
    @SerialName("reason") val reason: String = "",
    @SerialName("details") val details: String = "",
    @SerialName("status") val status: String = "pending",
    @SerialName("created_at") val createdAt: String = ""
) {
    fun toDomain(): AdminReportItem = AdminReportItem(
        id = id,
        reporterId = reporterId,
        reporterName = reporterName,
        reportedId = reportedId,
        reportedName = reportedName,
        reason = reason,
        details = details,
        status = status,
        createdAt = createdAt
    )
}

@Serializable
internal data class CpanelAdminPaymentDto(
    @SerialName("order") val order: PaymentOrder,
    @SerialName("user_name") val userName: String = "Peserta",
    @SerialName("user_email") val userEmail: String = ""
) {
    fun toDomain(): AdminPaymentItem = AdminPaymentItem(
        order = order,
        userName = userName,
        userEmail = userEmail
    )
}

@Serializable
internal data class CpanelAdminDashboardDto(
    @SerialName("participants") val participants: List<Profile> = emptyList(),
    @SerialName("participant_emails") val participantEmails: Map<String, String> = emptyMap(),
    @SerialName("reports") val reports: List<CpanelAdminReportDto> = emptyList(),
    @SerialName("payments") val payments: List<CpanelAdminPaymentDto> = emptyList(),
    @SerialName("total_mutual_matches") val totalMutualMatches: Int = 0
) {
    fun toDomain(): AdminDashboardData = AdminDashboardData(
        participants = participants,
        participantEmails = participantEmails,
        reports = reports.map { it.toDomain() },
        payments = payments.map { it.toDomain() },
        totalMutualMatches = totalMutualMatches
    )
}

class CpanelApiSakinahRepository(
    private val apiClient: CpanelApiClient
) : SakinahRepository {

    override val isDemoMode: Boolean = false
    private val json = apiClient.json

    override suspend fun getCurrentProfile(): Profile? {
        if (!apiClient.hasToken()) return null
        return try {
            val raw = apiClient.getJson("me", requireAuth = true)
            json.decodeFromString<Profile>(raw)
        } catch (e: CpanelApiException) {
            if (e.statusCode == 401) null else throw e
        }
    }

    override suspend fun signIn(email: String, password: String): Profile {
        val body = buildJsonObject {
            put("email", email.trim())
            put("password", password)
        }.toString()

        val raw = apiClient.postJson("auth/signin", body, requireAuth = false)
        val decoded = json.decodeFromString<CpanelAuthResponse>(raw)
        apiClient.saveToken(decoded.token)
        return decoded.profile
    }

    override suspend fun signUp(input: SignUpInput): Profile {
        val body = buildJsonObject {
            put("email", input.email.trim())
            put("password", input.password)
            put("name", input.name.trim())
            put("gender", input.gender.dbValue)
            put("age", input.age)
            put("city", input.city.trim())
            if (input.photoUrl.isNotBlank()) {
                put("photo_url", input.photoUrl)
            }
            if (input.waliName.isNotBlank()) {
                put("wali_name", input.waliName.trim())
            }
            if (input.waliWhatsapp.isNotBlank()) {
                put("wali_whatsapp", input.waliWhatsapp.trim())
            }
        }.toString()

        val raw = apiClient.postJson("auth/signup", body, requireAuth = false)
        val decoded = json.decodeFromString<CpanelAuthResponse>(raw)
        apiClient.saveToken(decoded.token)
        return decoded.profile
    }

    override suspend fun signInDemoAccount(gender: String): Profile {
        throw UnsupportedOperationException("Akun demo cepat hanya tersedia dalam Mode Demo Lokal.")
    }

    override suspend fun signInDemoSuperAdmin(): Profile {
        throw UnsupportedOperationException("Akun Super Admin demo hanya tersedia dalam Mode Demo Lokal.")
    }

    override suspend fun changePassword(currentPassword: String, newPassword: String) {
        val body = buildJsonObject {
            put("current_password", currentPassword)
            put("new_password", newPassword)
        }.toString()
        apiClient.postJson("auth/change-password", body, requireAuth = true)
    }

    override suspend fun deleteMyAccount(password: String) {
        val body = buildJsonObject {
            put("password", password)
        }.toString()
        apiClient.postJson("auth/delete-account", body, requireAuth = true)
        apiClient.clearToken()
    }

    override suspend fun signOut() {
        try {
            if (apiClient.hasToken()) {
                runCatching { apiClient.postJson("auth/signout", "{}", requireAuth = true) }
            }
        } finally {
            apiClient.clearToken()
        }
    }

    override suspend fun touchLastActive() {
        if (!apiClient.hasToken()) return
        runCatching {
            apiClient.postJson("me/heartbeat", "{}", requireAuth = true)
        }
    }

    override suspend fun updateMyProfile(payload: ProfileUpdatePayload): Profile {
        val body = json.encodeToString(payload)
        val raw = apiClient.postJson("me/profile", body, requireAuth = true)
        return json.decodeFromString<Profile>(raw)
    }

    override suspend fun fetchExploreCandidates(): List<Profile> {
        val raw = apiClient.getJson("explore", requireAuth = true)
        return json.decodeFromString<List<Profile>>(raw)
    }

    override suspend fun getOutgoingLikeCount(): Int {
        val raw = apiClient.getJson("likes/count", requireAuth = true)
        return json.decodeFromString<CpanelCountResponse>(raw).count
    }

    override suspend fun likeProfile(targetProfile: Profile): LikeActionResult {
        val body = buildJsonObject {
            put("to_user_id", targetProfile.id)
        }.toString()
        val raw = apiClient.postJson("likes/create", body, requireAuth = true)
        val decoded = json.decodeFromString<CpanelLikeResponse>(raw)
        return LikeActionResult(
            isMutualMatch = decoded.isMutualMatch,
            targetProfile = targetProfile
        )
    }

    override suspend fun fetchMatches(): List<MatchSummary> {
        val raw = apiClient.getJson("matches", requireAuth = true)
        return json.decodeFromString<List<CpanelMatchSummaryDto>>(raw).map { it.toDomain() }
    }

    override suspend fun cancelLike(targetUserId: String) {
        val body = buildJsonObject {
            put("to_user_id", targetUserId)
        }.toString()
        apiClient.postJson("likes/cancel", body, requireAuth = true)
    }

    override suspend fun savePrivateNote(
        targetUserId: String,
        stage: String,
        note: String
    ): PrivateNote {
        val body = buildJsonObject {
            put("target_user_id", targetUserId)
            put("stage", stage)
            put("note", note.trim())
        }.toString()
        val raw = apiClient.postJson("notes/save", body, requireAuth = true)
        return json.decodeFromString<PrivateNote>(raw)
    }

    override suspend fun fetchChatInbox(): ChatInboxData {
        val raw = apiClient.getJson("chat/threads", requireAuth = true)
        return json.decodeFromString<CpanelChatInboxDto>(raw).toDomain()
    }

    override suspend fun fetchMessages(partnerId: String): List<MessageRecord> {
        val raw = apiClient.getJson(
            route = "messages",
            queryParams = mapOf("partner_id" to partnerId),
            requireAuth = true
        )
        return json.decodeFromString<List<MessageRecord>>(raw)
    }

    override fun observeMessages(partnerId: String): Flow<MessageRecord> = flow {
        val seenIds = mutableSetOf<String>()
        runCatching { fetchMessages(partnerId) }.onSuccess { initial ->
            initial.forEach { if (it.id.isNotBlank()) seenIds.add(it.id) }
        }

        while (currentCoroutineContext().isActive) {
            delay(CHAT_POLL_INTERVAL_MS)
            if (!apiClient.hasToken()) break
            runCatching { fetchMessages(partnerId) }.onSuccess { latest ->
                for (msg in latest) {
                    if (msg.id.isNotBlank() && seenIds.add(msg.id)) {
                        emit(msg)
                    }
                }
            }
        }
    }

    override suspend fun sendMessage(partnerId: String, content: String): MessageRecord {
        val trimmed = content.trim()
        require(trimmed.isNotEmpty()) { "Pesan tidak boleh kosong." }

        val body = buildJsonObject {
            put("partner_id", partnerId)
            put("content", trimmed)
        }.toString()
        val raw = apiClient.postJson("messages/send", body, requireAuth = true)
        return json.decodeFromString<MessageRecord>(raw)
    }

    override suspend fun blockUser(targetUserId: String) {
        val body = buildJsonObject {
            put("blocked_id", targetUserId)
        }.toString()
        apiClient.postJson("blocks/add", body, requireAuth = true)
    }

    override suspend fun unblockUser(targetUserId: String) {
        val body = buildJsonObject {
            put("blocked_id", targetUserId)
        }.toString()
        apiClient.postJson("blocks/remove", body, requireAuth = true)
    }

    override suspend fun fetchBlockedUsers(): List<BlockedUserSummary> {
        val raw = apiClient.getJson("blocks", requireAuth = true)
        return json.decodeFromString<List<BlockedUserSummary>>(raw)
    }

    override suspend fun reportUser(targetUserId: String, reason: String, details: String) {
        val body = buildJsonObject {
            put("reported_id", targetUserId)
            put("reason", reason)
            put("details", details.trim())
        }.toString()
        apiClient.postJson("reports/create", body, requireAuth = true)
    }

    override suspend fun createMidtransPayment(targetTier: PlanTier): MidtransPaymentResponse {
        require(targetTier in PlanTier.paidTiers) {
            "Paket pembayaran hanya tersedia untuk paket Member 50 Rb, 100 Rb, 200 Rb, atau VIP 500 Rb."
        }
        val body = buildJsonObject {
            put("target_tier", targetTier.dbValue)
        }.toString()
        val raw = apiClient.postJson("payments/create", body, requireAuth = true)
        val decoded = json.decodeFromString<MidtransPaymentResponse>(raw)
        if (!decoded.error.isNullOrBlank()) {
            throw IllegalStateException(decoded.error)
        }
        return decoded
    }

    override suspend fun fetchPaymentOrders(): List<PaymentOrder> {
        val raw = apiClient.getJson("payments/orders", requireAuth = true)
        return json.decodeFromString<List<PaymentOrder>>(raw)
    }

    override suspend fun checkPaymentStatus(orderId: String?): Profile {
        val body = buildJsonObject {
            if (!orderId.isNullOrBlank()) {
                put("order_id", orderId)
            }
        }.toString()
        val raw = apiClient.postJson("payments/check-status", body, requireAuth = true)
        val envelope = runCatching { json.decodeFromString<CpanelProfileEnvelope>(raw) }.getOrNull()
        return envelope?.profile
            ?: getCurrentProfile()
            ?: throw IllegalStateException("Gagal memuat ulang status keanggotaan Anda.")
    }

    override suspend fun fetchAdminDashboard(): AdminDashboardData {
        val raw = apiClient.getJson("admin/dashboard", requireAuth = true)
        return json.decodeFromString<CpanelAdminDashboardDto>(raw).toDomain()
    }

    override suspend fun adminUpdateParticipant(
        userId: String,
        isVerified: Boolean,
        planTier: PlanTier,
        isActive: Boolean,
        unblockChat: Boolean
    ): Profile {
        val body = buildJsonObject {
            put("user_id", userId)
            put("is_verified", isVerified)
            put("plan_tier", planTier.dbValue)
            put("is_active", isActive)
            put("unblock_chat", unblockChat)
        }.toString()
        val raw = apiClient.postJson("admin/participants/update", body, requireAuth = true)
        return json.decodeFromString<Profile>(raw)
    }

    override suspend fun adminUpdateReportStatus(reportId: String, status: String) {
        val body = buildJsonObject {
            put("report_id", reportId)
            put("status", status)
        }.toString()
        apiClient.postJson("admin/reports/update", body, requireAuth = true)
    }

    override suspend fun fetchNadzorInfo(partnerId: String): NadzorInfo {
        val raw = apiClient.getJson(
            route = "nadzor",
            queryParams = mapOf("partner_id" to partnerId),
            requireAuth = true
        )
        return json.decodeFromString<NadzorInfo>(raw)
    }

    override suspend fun saveNadzorAndRequestWali(
        partnerId: String,
        input: NadzorScheduleInput
    ): NadzorInfo {
        val body = buildJsonObject {
            put("partner_id", partnerId)
            put("nadzor_day", input.day.trim())
            put("nadzor_date", input.date)
            put("nadzor_month", input.month.trim())
            put("nadzor_year", input.year)
            put("nadzor_time", input.time.trim())
            put("notes", input.notes.trim())
        }.toString()
        val raw = apiClient.postJson("nadzor/save", body, requireAuth = true)
        return json.decodeFromString<NadzorInfo>(raw)
    }

    override suspend fun fetchPhotoRequests(): PhotoRequestsData {
        val raw = apiClient.getJson(route = "photo-requests", requireAuth = true)
        return json.decodeFromString<PhotoRequestsData>(raw)
    }

    override suspend fun requestPhotoAccess(ownerId: String) {
        val body = buildJsonObject { put("owner_id", ownerId) }.toString()
        apiClient.postJson("photo-requests/create", body, requireAuth = true)
    }

    override suspend fun respondPhotoRequest(requestId: String, approve: Boolean) {
        val body = buildJsonObject {
            put("request_id", requestId)
            put("approve", approve)
        }.toString()
        apiClient.postJson("photo-requests/respond", body, requireAuth = true)
    }

    override suspend fun recordBiodataView(targetUserId: String) {
        val body = buildJsonObject { put("target_user_id", targetUserId) }.toString()
        runCatching { apiClient.postJson("profile/view", body, requireAuth = true) }
    }

    override suspend fun fetchActivityNotifications(): List<ActivityNotificationItem> {
        val raw = apiClient.getJson("notifications", requireAuth = true)
        return json.decodeFromString<List<ActivityNotificationItem>>(raw)
    }

    override suspend fun markNotificationsRead(notificationId: String?) {
        val body = buildJsonObject {
            if (!notificationId.isNullOrBlank()) {
                put("id", notificationId)
            }
        }.toString()
        apiClient.postJson("notifications/read", body, requireAuth = true)
    }

    override suspend fun recordWhatsAppShareStep(): ShareBonusResult {
        val raw = apiClient.postJson("share-bonus/whatsapp", "{}", requireAuth = true)
        return json.decodeFromString<ShareBonusResult>(raw)
    }

    companion object {
        private const val CHAT_POLL_INTERVAL_MS = 2_500L
    }
}
