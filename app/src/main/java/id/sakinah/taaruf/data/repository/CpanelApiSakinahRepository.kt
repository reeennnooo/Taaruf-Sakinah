package id.sakinah.taaruf.data.repository

import id.sakinah.taaruf.data.model.BlockedUserSummary
import id.sakinah.taaruf.data.model.LikeActionResult
import id.sakinah.taaruf.data.model.MatchSummary
import id.sakinah.taaruf.data.model.MessageRecord
import id.sakinah.taaruf.data.model.MidtransPaymentResponse
import id.sakinah.taaruf.data.model.PaymentOrder
import id.sakinah.taaruf.data.model.PlanTier
import id.sakinah.taaruf.data.model.PrivateNote
import id.sakinah.taaruf.data.model.Profile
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
internal data class CpanelProfileEnvelope(
    @SerialName("profile") val profile: Profile? = null
)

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
        }.toString()

        val raw = apiClient.postJson("auth/signup", body, requireAuth = false)
        val decoded = json.decodeFromString<CpanelAuthResponse>(raw)
        apiClient.saveToken(decoded.token)
        return decoded.profile
    }

    override suspend fun signInDemoAccount(gender: String): Profile {
        throw UnsupportedOperationException("Akun demo cepat hanya tersedia dalam Mode Demo Lokal.")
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
        require(targetTier == PlanTier.MEMBER || targetTier == PlanTier.VIP) {
            "Paket pembayaran hanya tersedia untuk Member atau VIP."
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

    companion object {
        private const val CHAT_POLL_INTERVAL_MS = 2_500L
    }
}
