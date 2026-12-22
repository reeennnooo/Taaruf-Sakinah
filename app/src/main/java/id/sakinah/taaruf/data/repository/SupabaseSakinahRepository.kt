package id.sakinah.taaruf.data.repository

import id.sakinah.taaruf.data.model.AdminDashboardData
import id.sakinah.taaruf.data.model.AdminParticipantEmail
import id.sakinah.taaruf.data.model.AdminPaymentItem
import id.sakinah.taaruf.data.model.AdminReportItem
import id.sakinah.taaruf.data.model.AdminResolveReportParams
import id.sakinah.taaruf.data.model.AdminUpdateParticipantParams
import id.sakinah.taaruf.data.model.BlockInsertPayload
import id.sakinah.taaruf.data.model.BlockedUserSummary
import id.sakinah.taaruf.data.model.LikeActionResult
import id.sakinah.taaruf.data.model.LikeInsertPayload
import id.sakinah.taaruf.data.model.LikeRecord
import id.sakinah.taaruf.data.model.MatchSummary
import id.sakinah.taaruf.data.model.MessageInsertPayload
import id.sakinah.taaruf.data.model.MessageRecord
import id.sakinah.taaruf.data.model.MidtransPaymentResponse
import id.sakinah.taaruf.data.model.PaymentOrder
import id.sakinah.taaruf.data.model.PlanTier
import id.sakinah.taaruf.data.model.PrivateNote
import id.sakinah.taaruf.data.model.PrivateNoteUpsertPayload
import id.sakinah.taaruf.data.model.Profile
import id.sakinah.taaruf.data.model.ProfileInsertPayload
import id.sakinah.taaruf.data.model.ProfileUpdatePayload
import id.sakinah.taaruf.data.model.QuotaExceededException
import id.sakinah.taaruf.data.model.QuotaKind
import id.sakinah.taaruf.data.model.ReportInsertPayload
import id.sakinah.taaruf.data.model.ReportRecord
import id.sakinah.taaruf.data.model.SignUpInput
import id.sakinah.taaruf.data.remote.SupabaseClientProvider
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.functions.functions
import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.gotrue.providers.builtin.Email
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.postgrest.rpc
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.decodeRecord
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import io.ktor.client.statement.bodyAsText
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class SupabaseSakinahRepository(
    private val client: SupabaseClient
) : SakinahRepository {

    override val isDemoMode: Boolean = false
    private val json = SupabaseClientProvider.json

    private fun requireUserId(): String =
        client.auth.currentUserOrNull()?.id
            ?: throw IllegalStateException("Sesi masuk tidak ditemukan. Silakan masuk kembali.")

    override suspend fun getCurrentProfile(): Profile? {
        val userId = client.auth.currentUserOrNull()?.id ?: return null
        return client.postgrest.from("profiles")
            .select {
                filter { eq("id", userId) }
            }
            .decodeSingleOrNull<Profile>()
    }

    override suspend fun signIn(email: String, password: String): Profile {
        client.auth.signInWith(Email) {
            this.email = email.trim()
            this.password = password
        }
        touchLastActive()
        return getCurrentProfile()
            ?: throw IllegalStateException("Profil peserta belum ditemukan di database.")
    }

    override suspend fun signUp(input: SignUpInput): Profile {
        client.auth.signUpWith(Email) {
            this.email = input.email.trim()
            this.password = input.password
        }

        val userId = client.auth.currentUserOrNull()?.id
            ?: throw IllegalStateException(
                "Pendaftaran berhasil! Silakan verifikasi tautan pada email Anda lalu masuk kembali."
            )

        val insertPayload = ProfileInsertPayload(
            id = userId,
            name = input.name.trim(),
            gender = input.gender.dbValue,
            age = input.age,
            city = input.city
        )

        client.postgrest.from("profiles").insert(insertPayload)
        touchLastActive()
        return getCurrentProfile()
            ?: throw IllegalStateException("Gagal memuat profil setelah pendaftaran.")
    }

    override suspend fun signInDemoAccount(gender: String): Profile {
        throw UnsupportedOperationException("Akun demo cepat hanya tersedia dalam Mode Demo Lokal.")
    }

    override suspend fun signInDemoSuperAdmin(): Profile {
        throw UnsupportedOperationException("Akun Super Admin demo hanya tersedia dalam Mode Demo Lokal.")
    }

    override suspend fun signOut() {
        client.auth.signOut()
    }

    override suspend fun touchLastActive() {
        runCatching {
            client.postgrest.rpc("touch_last_active")
        }
    }

    override suspend fun updateMyProfile(payload: ProfileUpdatePayload): Profile {
        val userId = requireUserId()
        client.postgrest.from("profiles").update(payload) {
            filter { eq("id", userId) }
        }
        return getCurrentProfile()
            ?: throw IllegalStateException("Gagal memuat ulang profil setelah disimpan.")
    }

    override suspend fun fetchExploreCandidates(): List<Profile> {
        val me = getCurrentProfile() ?: return emptyList()
        if (me.isSuperAdmin) return emptyList()
        val oppositeGender = me.genderEnum.opposite().dbValue

        val myLikes = client.postgrest.from("likes")
            .select {
                filter { eq("from_user_id", me.id) }
            }
            .decodeList<LikeRecord>()
            .map { it.toUserId }
            .toSet()

        val candidates = client.postgrest.from("profiles")
            .select {
                filter {
                    eq("role", "user")
                    eq("gender", oppositeGender)
                    eq("is_active", true)
                    neq("id", me.id)
                }
                order("last_active_at", Order.DESCENDING)
            }
            .decodeList<Profile>()

        // RLS sudah menyembunyikan akun yang saling memblokir; di sini saring calon yang sudah disukai.
        return candidates.filter { it.id !in myLikes }
    }

    override suspend fun getOutgoingLikeCount(): Int {
        val userId = requireUserId()
        return client.postgrest.from("likes")
            .select {
                filter { eq("from_user_id", userId) }
            }
            .decodeList<LikeRecord>()
            .size
    }

    override suspend fun likeProfile(targetProfile: Profile): LikeActionResult {
        val me = getCurrentProfile()
            ?: throw IllegalStateException("Profil pengguna tidak ditemukan.")

        val maxLikes = me.planEnum.maxLikes
        if (maxLikes != null) {
            val currentCount = getOutgoingLikeCount()
            if (currentCount >= maxLikes) {
                throw QuotaExceededException(
                    kind = QuotaKind.LIKES,
                    message = "Kuota pilihan calon untuk ${me.planEnum.title} (maks. $maxLikes calon) telah terpakai."
                )
            }
        }

        try {
            client.postgrest.from("likes").insert(
                LikeInsertPayload(
                    fromUserId = me.id,
                    toUserId = targetProfile.id
                )
            )
        } catch (e: Exception) {
            val msg = e.message.orEmpty()
            if (msg.contains("QUOTA_LIKES_EXCEEDED", ignoreCase = true) ||
                msg.contains("Kuota pilihan calon", ignoreCase = true)
            ) {
                throw QuotaExceededException(
                    kind = QuotaKind.LIKES,
                    message = "Kuota pilihan calon Anda telah habis. Silakan upgrade paket."
                )
            }
            throw e
        }

        val reverseLike = client.postgrest.from("likes")
            .select {
                filter {
                    eq("from_user_id", targetProfile.id)
                    eq("to_user_id", me.id)
                }
            }
            .decodeList<LikeRecord>()

        return LikeActionResult(
            isMutualMatch = reverseLike.isNotEmpty(),
            targetProfile = targetProfile
        )
    }

    override suspend fun fetchMatches(): List<MatchSummary> {
        val userId = requireUserId()

        val allMyLikes = client.postgrest.from("likes")
            .select {
                order("created_at", Order.DESCENDING)
            }
            .decodeList<LikeRecord>()

        val outgoing = allMyLikes.filter { it.fromUserId == userId }
        val incomingIds = allMyLikes
            .filter { it.toUserId == userId }
            .map { it.fromUserId }
            .toSet()

        if (outgoing.isEmpty()) return emptyList()

        val targetIds = outgoing.map { it.toUserId }.distinct()
        val profiles = client.postgrest.from("profiles")
            .select {
                filter { isIn("id", targetIds) }
            }
            .decodeList<Profile>()
            .associateBy { it.id }

        val notes = client.postgrest.from("private_notes")
            .select {
                filter { eq("owner_id", userId) }
            }
            .decodeList<PrivateNote>()
            .associateBy { it.targetUserId }

        return outgoing.mapNotNull { like ->
            val profile = profiles[like.toUserId] ?: return@mapNotNull null
            MatchSummary(
                profile = profile,
                isMutual = like.toUserId in incomingIds,
                likedAt = like.createdAt,
                note = notes[like.toUserId]
            )
        }
    }

    override suspend fun cancelLike(targetUserId: String) {
        val userId = requireUserId()
        client.postgrest.from("likes").delete {
            filter {
                eq("from_user_id", userId)
                eq("to_user_id", targetUserId)
            }
        }
    }

    override suspend fun savePrivateNote(
        targetUserId: String,
        stage: String,
        note: String
    ): PrivateNote {
        val userId = requireUserId()
        val payload = PrivateNoteUpsertPayload(
            ownerId = userId,
            targetUserId = targetUserId,
            stage = stage,
            note = note.trim()
        )
        client.postgrest.from("private_notes").upsert(
            value = payload,
            onConflict = "owner_id,target_user_id"
        )

        return client.postgrest.from("private_notes")
            .select {
                filter {
                    eq("owner_id", userId)
                    eq("target_user_id", targetUserId)
                }
            }
            .decodeSingleOrNull<PrivateNote>()
            ?: PrivateNote(
                ownerId = userId,
                targetUserId = targetUserId,
                stage = stage,
                note = note.trim()
            )
    }

    override suspend fun fetchMessages(partnerId: String): List<MessageRecord> {
        val userId = requireUserId()
        val all = client.postgrest.from("messages")
            .select {
                order("created_at", Order.ASCENDING)
            }
            .decodeList<MessageRecord>()

        return all.filter { msg ->
            (msg.senderId == userId && msg.receiverId == partnerId) ||
                (msg.senderId == partnerId && msg.receiverId == userId)
        }
    }

    override fun observeMessages(partnerId: String): Flow<MessageRecord> = callbackFlow {
        val userId = client.auth.currentUserOrNull()?.id
        if (userId == null) {
            close()
            return@callbackFlow
        }

        val sortedPair = listOf(userId, partnerId).sorted().joinToString("_")
        val realtimeChannel = client.realtime.channel("chat_$sortedPair")

        val insertFlow = realtimeChannel.postgresChangeFlow<PostgresAction.Insert>(schema = "public") {
            table = "messages"
        }

        val collectorJob = launch {
            insertFlow.collect { action ->
                runCatching { action.decodeRecord<MessageRecord>() }
                    .onSuccess { message ->
                        val belongsToRoom =
                            (message.senderId == userId && message.receiverId == partnerId) ||
                                (message.senderId == partnerId && message.receiverId == userId)
                        if (belongsToRoom) {
                            trySend(message)
                        }
                    }
            }
        }

        launch {
            runCatching { realtimeChannel.subscribe() }
        }

        awaitClose {
            collectorJob.cancel()
            launch {
                runCatching {
                    realtimeChannel.unsubscribe()
                    client.realtime.removeChannel(realtimeChannel)
                }
            }
        }
    }

    override suspend fun sendMessage(partnerId: String, content: String): MessageRecord {
        val me = getCurrentProfile()
            ?: throw IllegalStateException("Profil pengguna tidak ditemukan.")
        val trimmed = content.trim()
        require(trimmed.isNotEmpty()) { "Pesan tidak boleh kosong." }

        val maxMessages = me.planEnum.maxMessagesPerMatch
        if (maxMessages != null) {
            val sentCount = fetchMessages(partnerId).count { it.senderId == me.id }
            if (sentCount >= maxMessages) {
                throw QuotaExceededException(
                    kind = QuotaKind.MESSAGES,
                    message = "Kuota pesan untuk ${me.planEnum.title} (maks. $maxMessages pesan per calon) telah habis."
                )
            }
        }

        return try {
            client.postgrest.from("messages")
                .insert(
                    MessageInsertPayload(
                        senderId = me.id,
                        receiverId = partnerId,
                        content = trimmed
                    )
                ) {
                    select()
                }
                .decodeSingle<MessageRecord>()
        } catch (e: Exception) {
            val msg = e.message.orEmpty()
            if (msg.contains("QUOTA_MESSAGES_EXCEEDED", ignoreCase = true) ||
                msg.contains("Kuota pesan", ignoreCase = true)
            ) {
                throw QuotaExceededException(
                    kind = QuotaKind.MESSAGES,
                    message = "Kuota pesan Anda untuk calon ini telah habis. Silakan upgrade paket."
                )
            }
            throw e
        }
    }

    override suspend fun blockUser(targetUserId: String) {
        val userId = requireUserId()
        client.postgrest.from("blocks").insert(
            BlockInsertPayload(
                blockerId = userId,
                blockedId = targetUserId
            )
        )
    }

    override suspend fun unblockUser(targetUserId: String) {
        val userId = requireUserId()
        client.postgrest.from("blocks").delete {
            filter {
                eq("blocker_id", userId)
                eq("blocked_id", targetUserId)
            }
        }
    }

    override suspend fun fetchBlockedUsers(): List<BlockedUserSummary> {
        return client.postgrest.rpc("get_my_blocked_users").decodeList<BlockedUserSummary>()
    }

    override suspend fun reportUser(targetUserId: String, reason: String, details: String) {
        val userId = requireUserId()
        client.postgrest.from("reports").insert(
            ReportInsertPayload(
                reporterId = userId,
                reportedId = targetUserId,
                reason = reason,
                details = details.trim()
            )
        )
    }

    override suspend fun createMidtransPayment(targetTier: PlanTier): MidtransPaymentResponse {
        require(targetTier == PlanTier.MEMBER || targetTier == PlanTier.VIP) {
            "Paket pembayaran hanya tersedia untuk Member atau VIP."
        }

        val response = client.functions.invoke(
            function = "create-midtrans-payment",
            body = buildJsonObject {
                put("target_tier", targetTier.dbValue)
            },
            headers = Headers.build {
                append(HttpHeaders.ContentType, "application/json")
            }
        )

        val text = response.bodyAsText()
        val decoded = json.decodeFromString<MidtransPaymentResponse>(text)
        if (!decoded.error.isNullOrBlank()) {
            throw IllegalStateException(decoded.error)
        }
        return decoded
    }

    override suspend fun fetchPaymentOrders(): List<PaymentOrder> {
        val userId = requireUserId()
        return client.postgrest.from("payment_orders")
            .select {
                filter { eq("user_id", userId) }
                order("created_at", Order.DESCENDING)
            }
            .decodeList<PaymentOrder>()
    }

    override suspend fun checkPaymentStatus(orderId: String?): Profile {
        // Sinkronisasi langsung ke Midtrans melalui Edge Function bila masih ada transaksi pending
        runCatching {
            client.functions.invoke(
                function = "create-midtrans-payment",
                body = buildJsonObject {
                    put("action", "check_status")
                    if (!orderId.isNullOrBlank()) {
                        put("order_id", orderId)
                    }
                },
                headers = Headers.build {
                    append(HttpHeaders.ContentType, "application/json")
                }
            )
        }
        return getCurrentProfile()
            ?: throw IllegalStateException("Gagal memuat ulang status keanggotaan Anda.")
    }

    override suspend fun fetchAdminDashboard(): AdminDashboardData {
        val me = getCurrentProfile()
            ?: throw IllegalStateException("Sesi login tidak ditemukan.")
        if (!me.isSuperAdmin) {
            throw IllegalAccessException("Akses ditolak: akun Anda bukan Super Admin.")
        }

        val participants = client.postgrest.from("profiles")
            .select {
                filter { eq("role", "user") }
                order("created_at", Order.DESCENDING)
            }
            .decodeList<Profile>()

        val emailMap = runCatching {
            client.postgrest.rpc("admin_get_participant_emails")
                .decodeList<AdminParticipantEmail>()
                .associate { it.userId to it.email }
        }.getOrDefault(emptyMap())

        val profileById = participants.associateBy { it.id }

        val rawReports = runCatching {
            client.postgrest.from("reports")
                .select { order("created_at", Order.DESCENDING) }
                .decodeList<ReportRecord>()
        }.getOrDefault(emptyList())

        val reportItems = rawReports.map { r ->
            AdminReportItem(
                id = r.id,
                reporterId = r.reporterId,
                reporterName = profileById[r.reporterId]?.name ?: "Peserta",
                reportedId = r.reportedId,
                reportedName = profileById[r.reportedId]?.name ?: "Peserta",
                reason = r.reason,
                details = r.details,
                status = r.status,
                createdAt = r.createdAt
            )
        }

        val rawPayments = runCatching {
            client.postgrest.from("payment_orders")
                .select { order("created_at", Order.DESCENDING) }
                .decodeList<PaymentOrder>()
        }.getOrDefault(emptyList())

        val paymentItems = rawPayments.map { order ->
            AdminPaymentItem(
                order = order,
                userName = profileById[order.userId]?.name ?: "Peserta",
                userEmail = emailMap[order.userId].orEmpty()
            )
        }

        val allLikes = runCatching {
            client.postgrest.from("likes").select().decodeList<LikeRecord>()
        }.getOrDefault(emptyList())
        val likePairs = allLikes.map { it.fromUserId to it.toUserId }.toSet()
        val mutualMatchesCount = likePairs.count { (a, b) -> a < b && (b to a) in likePairs }

        return AdminDashboardData(
            participants = participants,
            participantEmails = emailMap,
            reports = reportItems,
            payments = paymentItems,
            totalMutualMatches = mutualMatchesCount
        )
    }

    override suspend fun adminUpdateParticipant(
        userId: String,
        isVerified: Boolean,
        planTier: PlanTier,
        isActive: Boolean
    ): Profile {
        return client.postgrest.rpc(
            function = "admin_update_participant",
            parameters = AdminUpdateParticipantParams(
                userId = userId,
                isVerified = isVerified,
                planTier = planTier.dbValue,
                isActive = isActive
            )
        ).decodeSingle<Profile>()
    }

    override suspend fun adminUpdateReportStatus(reportId: String, status: String) {
        client.postgrest.rpc(
            function = "admin_resolve_report",
            parameters = AdminResolveReportParams(
                reportId = reportId,
                status = status
            )
        )
    }
}
