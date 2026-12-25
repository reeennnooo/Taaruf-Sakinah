package id.sakinah.taaruf.data.repository

import id.sakinah.taaruf.data.model.ActivityNotificationItem
import id.sakinah.taaruf.data.model.AdminDashboardData
import id.sakinah.taaruf.data.model.AdminParticipantEmail
import id.sakinah.taaruf.data.model.AdminPaymentItem
import id.sakinah.taaruf.data.model.AdminReportItem
import id.sakinah.taaruf.data.model.AdminResolveReportParams
import id.sakinah.taaruf.data.model.AdminUpdateParticipantParams
import id.sakinah.taaruf.data.model.BlockInsertPayload
import id.sakinah.taaruf.data.model.BlockedUserSummary
import id.sakinah.taaruf.data.model.ChatInboxData
import id.sakinah.taaruf.data.model.ChatModerationException
import id.sakinah.taaruf.data.model.ChatThreadSummary
import id.sakinah.taaruf.data.model.ChatViolationResult
import id.sakinah.taaruf.data.model.Gender
import id.sakinah.taaruf.data.model.LikeActionResult
import id.sakinah.taaruf.data.model.LikeInsertPayload
import id.sakinah.taaruf.data.model.LikeRecord
import id.sakinah.taaruf.data.model.MatchSummary
import id.sakinah.taaruf.data.model.MessageInsertPayload
import id.sakinah.taaruf.data.model.MessageRecord
import id.sakinah.taaruf.data.model.MidtransPaymentResponse
import id.sakinah.taaruf.data.model.NadzorInfo
import id.sakinah.taaruf.data.model.NadzorScheduleInput
import id.sakinah.taaruf.data.model.PhotoAccess
import id.sakinah.taaruf.data.model.PhotoRequestItem
import id.sakinah.taaruf.data.model.PhotoRequestsData
import id.sakinah.taaruf.data.model.PaymentOrder
import id.sakinah.taaruf.data.model.PlanTier
import id.sakinah.taaruf.data.model.PrivateNote
import id.sakinah.taaruf.data.model.PrivateNoteUpsertPayload
import id.sakinah.taaruf.data.model.Profile
import id.sakinah.taaruf.data.model.ShareBonusResult
import id.sakinah.taaruf.data.model.ProfileInsertPayload
import id.sakinah.taaruf.data.model.ProfileUpdatePayload
import id.sakinah.taaruf.data.model.QuotaExceededException
import id.sakinah.taaruf.data.model.QuotaKind
import id.sakinah.taaruf.data.model.ReportInsertPayload
import id.sakinah.taaruf.data.model.ReportRecord
import id.sakinah.taaruf.data.model.SaveNadzorRpcParams
import id.sakinah.taaruf.data.model.SignUpInput
import id.sakinah.taaruf.data.model.SupabaseProfileUpdatePayload
import id.sakinah.taaruf.data.model.SupabasePhotoAccessRow
import id.sakinah.taaruf.data.model.SupabasePhotoRequestRow
import id.sakinah.taaruf.data.model.SupabasePhotoRow
import id.sakinah.taaruf.data.model.WaliContactRecord
import id.sakinah.taaruf.data.remote.SupabaseClientProvider
import id.sakinah.taaruf.domain.ContactInfoDetector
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
        val rawBase = client.postgrest.from("profiles")
            .select {
                filter { eq("id", userId) }
            }
            .decodeSingleOrNull<Profile>() ?: return null
        val base = withOwnPhoto(rawBase)

        if (base.genderEnum != Gender.AKHWAT) return base

        val wali = runCatching {
            client.postgrest.rpc("get_my_wali_contact")
                .decodeList<WaliContactRecord>()
                .firstOrNull()
        }.getOrNull() ?: return base

        return base.copy(
            waliName = wali.waliName,
            waliWhatsapp = wali.waliWhatsapp,
            hasWaliContact = wali.waliWhatsapp.isNotBlank() || base.hasWaliContact
        )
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
        if (input.photoUrl.isNotBlank()) {
            runCatching { saveMyPhoto(input.photoUrl) }
        }
        if (input.gender == Gender.AKHWAT &&
            (input.waliWhatsapp.isNotBlank() || input.waliName.isNotBlank())
        ) {
            runCatching {
                client.postgrest.rpc(
                    function = "upsert_my_wali_contact",
                    parameters = buildJsonObject {
                        put("p_wali_name", input.waliName.trim())
                        put("p_wali_whatsapp", input.waliWhatsapp.trim())
                    }
                )
            }
        }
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

    override suspend fun changePassword(currentPassword: String, newPassword: String) {
        val userEmail = client.auth.currentUserOrNull()?.email?.trim()
            ?: throw IllegalStateException("Sesi masuk tidak ditemukan. Silakan masuk kembali.")

        require(currentPassword.isNotEmpty()) { "Mohon isi kata sandi saat ini." }
        require(newPassword.length >= 6) { "Kata sandi baru minimal 6 karakter." }
        require(newPassword != currentPassword) { "Kata sandi baru harus berbeda dari kata sandi saat ini." }

        try {
            client.auth.signInWith(Email) {
                this.email = userEmail
                this.password = currentPassword
            }
        } catch (_: Exception) {
            throw IllegalArgumentException("Kata sandi saat ini belum sesuai.")
        }

        client.auth.updateUser {
            password = newPassword
        }
    }

    override suspend fun signOut() {
        client.auth.signOut()
    }

    override suspend fun deleteMyAccount(password: String) {
        if (password.isBlank()) {
            throw IllegalArgumentException("Mohon masukkan kata sandi untuk konfirmasi penghapusan akun.")
        }
        client.postgrest.rpc("delete_my_account")
        runCatching { client.auth.signOut() }
    }

    override suspend fun touchLastActive() {
        runCatching {
            client.postgrest.rpc("touch_last_active")
        }
    }

    override suspend fun updateMyProfile(payload: ProfileUpdatePayload): Profile {
        val userId = requireUserId()
        val supabasePayload = SupabaseProfileUpdatePayload(
            name = payload.name,
            age = payload.age,
            city = payload.city,
            job = payload.job,
            bio = payload.bio,
            interests = payload.interests,
            ciriKarakter = payload.ciriKarakter,
            quranDetail = payload.quranDetail,
            biodata = payload.biodata,
            qaAgama = payload.qaAgama,
            qaNikah = payload.qaNikah,
            isActive = payload.isActive,
            hideFullNameUntilMatch = payload.hideFullNameUntilMatch
        )
        client.postgrest.from("profiles").update(supabasePayload) {
            filter { eq("id", userId) }
        }
        // Foto disimpan di tabel khusus ber-RLS (bukan di kolom profiles yang publik).
        runCatching { saveMyPhoto(payload.photoUrl) }
        runCatching {
            client.postgrest.rpc(
                function = "upsert_my_wali_contact",
                parameters = buildJsonObject {
                    put("p_wali_name", payload.waliName.trim())
                    put("p_wali_whatsapp", payload.waliWhatsapp.trim())
                }
            )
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
        return enrichPhotoAccess(candidates.filter { it.id !in myLikes })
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
            .let { enrichPhotoAccess(it) }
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
        throw IllegalStateException("Pilihan calon yang sudah disukai tidak dapat dibatalkan.")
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

    override suspend fun fetchChatInbox(): ChatInboxData {
        val userId = requireUserId()
        val allMessages = client.postgrest.from("messages")
            .select {
                order("created_at", Order.DESCENDING)
            }
            .decodeList<MessageRecord>()

        val usedPartners = allMessages
            .filter { it.senderId == userId }
            .map { it.receiverId }
            .distinct()
            .size

        val grouped = allMessages.groupBy { msg ->
            if (msg.senderId == userId) msg.receiverId else msg.senderId
        }
        if (grouped.isEmpty()) {
            return ChatInboxData(usedChatPartnersCount = usedPartners, threads = emptyList())
        }

        val partnerIds = grouped.keys.toList()
        val profilesById = client.postgrest.from("profiles")
            .select {
                filter { isIn("id", partnerIds) }
            }
            .decodeList<Profile>()
            .let { enrichPhotoAccess(it) }
            .associateBy { it.id }

        val allLikes = runCatching {
            client.postgrest.from("likes").select().decodeList<LikeRecord>()
        }.getOrDefault(emptyList())
        val outgoingSet = allLikes.filter { it.fromUserId == userId }.map { it.toUserId }.toSet()
        val incomingSet = allLikes.filter { it.toUserId == userId }.map { it.fromUserId }.toSet()

        val threads = grouped.mapNotNull { (pid, msgs) ->
            val partner = profilesById[pid] ?: return@mapNotNull null
            val latest = msgs.first()
            val sentByMe = msgs.count { it.senderId == userId }
            ChatThreadSummary(
                profile = partner,
                isMutual = pid in outgoingSet && pid in incomingSet,
                lastMessage = latest.content,
                lastSenderId = latest.senderId,
                lastMessageAt = latest.createdAt,
                sentByMeCount = sentByMe
            )
        }.sortedByDescending { it.lastMessageAt }

        return ChatInboxData(
            usedChatPartnersCount = usedPartners,
            threads = threads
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

        if (me.isChatBlocked) {
            throw ChatModerationException(
                warningCount = me.chatWarningCount,
                isChatBlocked = true,
                message = "Fitur obrolan Anda diblokir karena mengulangi pengiriman nomor telepon/WA setelah 3 kali peringatan. Silakan hubungi Admin Sakinah untuk membuka blokiran."
            )
        }

        // Deteksi otomatis nomor telepon atau WhatsApp (angka maupun huruf) -> auto-delete & catat peringatan di server
        val detection = ContactInfoDetector.detect(trimmed)
        if (detection.detected) {
            val violation = runCatching {
                client.postgrest.rpc(
                    function = "record_chat_contact_violation",
                    parameters = buildJsonObject { put("p_reason", detection.reason) }
                ).decodeList<ChatViolationResult>().firstOrNull()
            }.getOrNull()

            val nextWarning = violation?.chatWarningCount ?: (me.chatWarningCount + 1)
            val nowBlocked = violation?.isChatBlocked ?: (nextWarning > 3)

            val warningMessage = when {
                nowBlocked ->
                    "Pesan otomatis dihapus dan fitur obrolan Anda kini DIBLOKIR karena mengulangi pengiriman nomor telepon/WhatsApp setelah 3 kali peringatan. Silakan hubungi Admin Sakinah untuk membuka blokiran."
                nextWarning >= 3 ->
                    "Peringatan 3/3 (Terakhir): Pesan Anda otomatis dihapus karena terdeteksi mengirimkan nomor telepon atau WhatsApp. Jika masih diulangi, fitur obrolan Anda akan diblokir dan harus menghubungi Admin untuk membukanya."
                else ->
                    "Peringatan $nextWarning/3: Pesan Anda otomatis dihapus karena terdeteksi mengirimkan nomor telepon atau WhatsApp (angka/huruf). Mohon tetap berkomunikasi di ruang obrolan Sakinah."
            }
            throw ChatModerationException(
                warningCount = nextWarning,
                isChatBlocked = nowBlocked,
                message = warningMessage
            )
        }

        val allSent = client.postgrest.from("messages")
            .select {
                filter { eq("sender_id", me.id) }
            }
            .decodeList<MessageRecord>()

        val sentToPartner = allSent.count { it.receiverId == partnerId }
        val maxPartners = me.planEnum.maxChatPartners
        if (sentToPartner == 0 && maxPartners != null) {
            val distinctPartners = allSent.map { it.receiverId }.distinct().size
            if (distinctPartners >= maxPartners) {
                throw QuotaExceededException(
                    kind = QuotaKind.CHAT_PARTNERS,
                    message = "Batas berkomunikasi obrolan ${me.planEnum.title} (maksimal $maxPartners orang pilihan) telah tercapai. Silakan upgrade paket."
                )
            }
        }

        val maxMessages = me.planEnum.maxMessagesPerMatch
        if (maxMessages != null && sentToPartner >= maxMessages) {
            throw QuotaExceededException(
                kind = QuotaKind.MESSAGES,
                message = "Kuota pembicaraan obrolan ${me.planEnum.title} (maksimal $maxMessages kali chat per pilihan) telah habis. Silakan upgrade paket."
            )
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
            when {
                msg.contains("CHAT_BLOCKED_BY_MODERATION", ignoreCase = true) -> {
                    throw ChatModerationException(
                        warningCount = me.chatWarningCount.coerceAtLeast(4),
                        isChatBlocked = true,
                        message = "Fitur obrolan Anda diblokir karena pelanggaran pengiriman nomor telepon/WA. Silakan hubungi Admin Sakinah untuk membuka blokiran."
                    )
                }
                msg.contains("QUOTA_CHAT_PARTNERS_EXCEEDED", ignoreCase = true) -> {
                    throw QuotaExceededException(
                        kind = QuotaKind.CHAT_PARTNERS,
                        message = "Batas orang pilihan untuk obrolan pada paket Anda telah tercapai. Silakan upgrade paket."
                    )
                }
                msg.contains("QUOTA_MESSAGES_EXCEEDED", ignoreCase = true) ||
                    msg.contains("Kuota pembicaraan", ignoreCase = true) ||
                    msg.contains("Kuota pesan", ignoreCase = true) -> {
                    throw QuotaExceededException(
                        kind = QuotaKind.MESSAGES,
                        message = "Kuota pembicaraan obrolan Anda untuk calon ini telah habis. Silakan upgrade paket."
                    )
                }
                else -> throw e
            }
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
        require(targetTier in PlanTier.paidTiers) {
            "Paket pembayaran hanya tersedia untuk paket Member 50 Rb, 100 Rb, 200 Rb, atau VIP 500 Rb."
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

        val rawParticipants = client.postgrest.from("profiles")
            .select {
                filter { eq("role", "user") }
                order("created_at", Order.DESCENDING)
            }
            .decodeList<Profile>()
            .let { enrichPhotoAccess(it) }

        val waliMap = runCatching {
            client.postgrest.from("profile_wali_contacts")
                .select()
                .decodeList<WaliContactRecord>()
                .associateBy { it.userId }
        }.getOrDefault(emptyMap())

        val participants = rawParticipants.map { p ->
            val wali = waliMap[p.id]
            if (wali != null) {
                p.copy(
                    waliName = wali.waliName,
                    waliWhatsapp = wali.waliWhatsapp,
                    hasWaliContact = wali.waliWhatsapp.isNotBlank() || p.hasWaliContact
                )
            } else {
                p
            }
        }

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
        isActive: Boolean,
        unblockChat: Boolean
    ): Profile {
        return client.postgrest.rpc(
            function = "admin_update_participant",
            parameters = AdminUpdateParticipantParams(
                userId = userId,
                isVerified = isVerified,
                planTier = planTier.dbValue,
                isActive = isActive,
                unblockChat = unblockChat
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

    override suspend fun fetchNadzorInfo(partnerId: String): NadzorInfo {
        return client.postgrest.rpc(
            function = "get_nadzor_info",
            parameters = buildJsonObject {
                put("p_partner_id", partnerId)
            }
        ).decodeList<NadzorInfo>().firstOrNull() ?: NadzorInfo(partnerId = partnerId)
    }

    override suspend fun saveNadzorAndRequestWali(
        partnerId: String,
        input: NadzorScheduleInput
    ): NadzorInfo {
        return client.postgrest.rpc(
            function = "save_nadzor_and_reveal_wali",
            parameters = SaveNadzorRpcParams(
                partnerId = partnerId,
                nadzorDay = input.day.trim(),
                nadzorDate = input.date,
                nadzorMonth = input.month.trim(),
                nadzorYear = input.year,
                nadzorTime = input.time.trim(),
                notes = input.notes.trim()
            )
        ).decodeList<NadzorInfo>().firstOrNull()
            ?: throw IllegalStateException("Gagal menyimpan jadwal nadzor dan memuat kontak wali.")
    }

    // -------------------------------------------------------------------------
    // Izin melihat foto
    // -------------------------------------------------------------------------

    private suspend fun saveMyPhoto(photoUrl: String) {
        client.postgrest.rpc(
            function = "set_my_photo",
            parameters = buildJsonObject { put("p_photo_url", photoUrl.trim()) }
        )
    }

    /** Memuat foto milik sendiri dari tabel ber-RLS; jika migrasi belum dijalankan, profil apa adanya. */
    private suspend fun withOwnPhoto(profile: Profile): Profile {
        val photo = runCatching {
            client.postgrest.from("profile_photos")
                .select { filter { eq("user_id", profile.id) } }
                .decodeList<SupabasePhotoRow>()
                .firstOrNull()
        }.getOrNull() ?: return profile.copy(photoAccess = PhotoAccess.GRANTED)
        return profile.copy(
            photoUrl = photo.photoUrl,
            hasPhotoUploaded = photo.photoUrl.isNotBlank(),
            photoAccess = PhotoAccess.GRANTED
        )
    }

    /**
     * Mengisi foto asli hanya untuk profil yang boleh dilihat (diizinkan pemilik / Super Admin) dan
     * menandai status izin lainnya. Penegakan sebenarnya dilakukan oleh RLS tabel profile_photos.
     */
    private suspend fun enrichPhotoAccess(profiles: List<Profile>): List<Profile> {
        val viewerId = client.auth.currentUserOrNull()?.id ?: return profiles
        val ids = profiles.filter { it.id != viewerId }.map { it.id }.distinct()
        if (ids.isEmpty()) return profiles

        val photos = runCatching {
            client.postgrest.from("profile_photos")
                .select { filter { isIn("user_id", ids) } }
                .decodeList<SupabasePhotoRow>()
                .associate { it.userId to it.photoUrl }
        }.getOrNull() ?: return profiles // migrasi belum dijalankan → perilaku lama

        val statuses = runCatching {
            client.postgrest.from("photo_access_requests")
                .select { filter { eq("requester_id", viewerId) } }
                .decodeList<SupabasePhotoAccessRow>()
                .associate { it.ownerId to it.status }
        }.getOrDefault(emptyMap())

        return profiles.map { p ->
            if (p.id == viewerId) return@map p
            val status = statuses[p.id]
            val photo = photos[p.id].orEmpty()
            when {
                status == "approved" || photo.isNotBlank() -> p.copy(
                    photoUrl = photo,
                    hasPhotoUploaded = p.hasPhotoUploaded || photo.isNotBlank(),
                    photoAccess = PhotoAccess.GRANTED
                )
                status == "pending" -> p.copy(
                    name = Profile.formatSakinahInitialName(p.name),
                    photoUrl = "",
                    photoAccess = PhotoAccess.PENDING
                )
                status == "declined" -> p.copy(
                    name = Profile.formatSakinahInitialName(p.name),
                    photoUrl = "",
                    photoAccess = PhotoAccess.DECLINED
                )
                else -> p.copy(
                    name = Profile.formatSakinahInitialName(p.name),
                    photoUrl = "",
                    photoAccess = PhotoAccess.NONE
                )
            }
        }
    }

    override suspend fun fetchPhotoRequests(): PhotoRequestsData {
        val rows = client.postgrest.rpc("get_photo_requests").decodeList<SupabasePhotoRequestRow>()
        fun toItem(r: SupabasePhotoRequestRow): PhotoRequestItem {
            val shownName = if (r.direction == "outgoing" && r.status == "approved") {
                r.peerName
            } else {
                Profile.formatSakinahInitialName(r.peerName)
            }
            return PhotoRequestItem(
                id = r.id,
                peerId = r.peerId,
                peerName = shownName,
                peerGender = r.peerGender,
                peerAge = r.peerAge,
                peerCity = r.peerCity,
                status = r.status,
                createdAt = r.createdAt,
                updatedAt = r.updatedAt
            )
        }
        return PhotoRequestsData(
            incoming = rows.filter { it.direction == "incoming" }.map(::toItem),
            outgoing = rows.filter { it.direction == "outgoing" }.map(::toItem)
        )
    }

    override suspend fun requestPhotoAccess(ownerId: String) {
        client.postgrest.rpc(
            function = "request_photo_access",
            parameters = buildJsonObject { put("p_owner_id", ownerId) }
        )
    }

    override suspend fun respondPhotoRequest(requestId: String, approve: Boolean) {
        client.postgrest.rpc(
            function = "respond_photo_request",
            parameters = buildJsonObject {
                put("p_request_id", requestId)
                put("p_approve", approve)
            }
        )
    }

    override suspend fun recordBiodataView(targetUserId: String) {
        runCatching {
            client.postgrest.rpc(
                function = "record_biodata_view",
                parameters = buildJsonObject { put("p_target_user_id", targetUserId) }
            )
        }
    }

    override suspend fun fetchActivityNotifications(): List<ActivityNotificationItem> {
        return runCatching {
            client.postgrest.rpc("get_my_notifications")
                .decodeList<ActivityNotificationItem>()
        }.getOrDefault(emptyList())
    }

    override suspend fun markNotificationsRead(notificationId: String?) {
        runCatching {
            client.postgrest.rpc(
                function = "mark_notifications_read",
                parameters = buildJsonObject {
                    if (!notificationId.isNullOrBlank()) {
                        put("p_notification_id", notificationId)
                    }
                }
            )
        }
    }

    override suspend fun recordWhatsAppShareStep(): ShareBonusResult {
        return client.postgrest.rpc(function = "record_whatsapp_share_bonus")
            .decodeAs<ShareBonusResult>()
    }
}
