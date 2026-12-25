package id.sakinah.taaruf.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

enum class Gender(val dbValue: String, val label: String) {
    IKHWAN("ikhwan", "Ikhwan"),
    AKHWAT("akhwat", "Akhwat");

    fun opposite(): Gender = if (this == IKHWAN) AKHWAT else IKHWAN

    companion object {
        fun fromDb(value: String): Gender =
            if (value.equals("akhwat", ignoreCase = true)) AKHWAT else IKHWAN
    }
}

enum class UserRole(val dbValue: String, val label: String) {
    USER("user", "Peserta"),
    SUPER_ADMIN("super_admin", "Super Admin");

    companion object {
        fun fromDb(value: String): UserRole =
            if (value.equals("super_admin", ignoreCase = true)) SUPER_ADMIN else USER
    }
}

enum class PlanTier(
    val dbValue: String,
    val title: String,
    val priceRupiah: Int,
    val priceLabel: String,
    val maxLikes: Int?,            // null = menyukai tanpa batas
    val maxChatPartners: Int?,     // null = bebas chat ke berapa pun orang pilihan
    val maxMessagesPerMatch: Int?, // null = bebas pembicaraan chat per pilihan
    val tagline: String
) {
    FREE(
        dbValue = "free",
        title = "Paket Gratis",
        priceRupiah = 0,
        priceLabel = "Rp 0",
        maxLikes = 2,
        maxChatPartners = 3,
        maxMessagesPerMatch = 3,
        tagline = "Suka 2 calon (+bonus WA) • Chat 3 orang (3x chat/pilihan)"
    ),
    MEMBER_50(
        dbValue = "member_50",
        title = "Member 50 Rb",
        priceRupiah = 50_000,
        priceLabel = "Rp 50.000",
        maxLikes = 5,
        maxChatPartners = 10,
        maxMessagesPerMatch = 10,
        tagline = "Suka 5 calon • Chat 10 orang pilihan (10x chat/pilihan)"
    ),
    MEMBER_100(
        dbValue = "member_100",
        title = "Member 100 Rb",
        priceRupiah = 100_000,
        priceLabel = "Rp 100.000",
        maxLikes = 10,
        maxChatPartners = 20,
        maxMessagesPerMatch = 20,
        tagline = "Suka 10 calon • Chat 20 orang pilihan (20x chat/pilihan)"
    ),
    MEMBER_200(
        dbValue = "member",
        title = "Member 200 Rb",
        priceRupiah = 200_000,
        priceLabel = "Rp 200.000",
        maxLikes = 20,
        maxChatPartners = 30,
        maxMessagesPerMatch = 30,
        tagline = "Suka 20 calon • Chat 30 orang pilihan (30x chat/pilihan)"
    ),
    VIP(
        dbValue = "vip",
        title = "Member VIP 500 Rb",
        priceRupiah = 500_000,
        priceLabel = "Rp 500.000",
        maxLikes = null,
        maxChatPartners = null,
        maxMessagesPerMatch = null,
        tagline = "Suka tanpa batas • Bebas chat tanpa batas orang & percakapan"
    );

    val rank: Int
        get() = when (this) {
            FREE -> 0
            MEMBER_50 -> 1
            MEMBER_100 -> 2
            MEMBER_200 -> 3
            VIP -> 4
        }

    companion object {
        val paidTiers: List<PlanTier> = listOf(MEMBER_50, MEMBER_100, MEMBER_200, VIP)

        fun fromDb(value: String): PlanTier = when (value.lowercase()) {
            "vip", "member_500" -> VIP
            "member", "member_200" -> MEMBER_200
            "member_100" -> MEMBER_100
            "member_50" -> MEMBER_50
            else -> FREE
        }
    }
}

enum class ExploreSortOption(val label: String) {
    LAST_ACTIVE("Aktivitas Terbaru"),
    MOST_COMPATIBLE("Paling Cocok"),
    NEWEST("Terbaru Daftar")
}

@Serializable
data class CiriKarakter(
    @SerialName("tinggi_cm") val tinggiCm: String = "",
    @SerialName("berat_kg") val beratKg: String = "",
    @SerialName("bentuk_badan") val bentukBadan: String = "",
    @SerialName("panjang_rambut") val panjangRambut: String = "",
    @SerialName("jenis_rambut") val jenisRambut: String = "",
    @SerialName("warna_kulit") val warnaKulit: String = "",
    @SerialName("kondisi_emosional") val kondisiEmosional: String = "",
    @SerialName("keadaan_semangat") val keadaanSemangat: String = "",
    @SerialName("keadaan_komunikasi") val keadaanKomunikasi: String = ""
) {
    fun searchableValues(): List<String> = listOf(
        tinggiCm, beratKg, bentukBadan, panjangRambut, jenisRambut,
        warnaKulit, kondisiEmosional, keadaanSemangat, keadaanKomunikasi
    )
}

@Serializable
data class QuranDetail(
    @SerialName("kemampuan_baca") val kemampuanBaca: String = "",
    @SerialName("hafalan_disetorkan") val hafalanDisetorkan: String = "",
    @SerialName("hafalan_murojaah") val hafalanMurojaah: String = "",
    @SerialName("tilawah_harian") val tilawahHarian: String = "",
    @SerialName("catatan") val catatan: String = ""
) {
    fun searchableValues(): List<String> = listOf(
        kemampuanBaca, hafalanDisetorkan, hafalanMurojaah, tilawahHarian, catatan
    )
}

@Serializable
data class BiodataMendalam(
    @SerialName("agama_ibadah") val agamaIbadah: String = "",
    @SerialName("pendidikan") val pendidikan: String = "",
    @SerialName("amal_sosial") val amalSosial: String = "",
    @SerialName("rencana_masa_depan") val rencanaMasaDepan: String = ""
) {
    fun searchableValues(): List<String> = listOf(
        agamaIbadah, pendidikan, amalSosial, rencanaMasaDepan
    )
}

@Serializable
data class QaAgama(
    @SerialName("prinsip_aqidah") val prinsipAqidah: String = "",
    @SerialName("amalan_ibadah") val amalanIbadah: String = "",
    @SerialName("manhaj_pendekatan") val manhajPendekatan: String = "",
    @SerialName("ustadz_favorit") val ustadzFavorit: String = "",
    @SerialName("kajian_rutin") val kajianRutin: String = "",
    @SerialName("ulama_rujukan") val ulamaRujukan: String = ""
) {
    fun searchableValues(): List<String> = listOf(
        prinsipAqidah, amalanIbadah, manhajPendekatan, ustadzFavorit, kajianRutin, ulamaRujukan
    )
}

@Serializable
data class QaNikah(
    @SerialName("target_waktu_menikah") val targetWaktuMenikah: String = "",
    @SerialName("gambaran_pasangan") val gambaranPasangan: String = "",
    @SerialName("kriteria_utama") val kriteriaUtama: String = "",
    @SerialName("pandangan_monogami_poligami") val pandanganMonogamiPoligami: String = "",
    @SerialName("rencana_nafkah_keuangan") val rencanaNafkahKeuangan: String = "",
    @SerialName("rencana_tempat_tinggal") val rencanaTempatTinggal: String = "",
    @SerialName("rencana_peran_pendidikan_anak") val rencanaPeranPendidikanAnak: String = ""
) {
    fun searchableValues(): List<String> = listOf(
        targetWaktuMenikah, gambaranPasangan, kriteriaUtama,
        pandanganMonogamiPoligami, rencanaNafkahKeuangan,
        rencanaTempatTinggal, rencanaPeranPendidikanAnak
    )
}

/** Status izin melihat foto dari sudut pandang pengguna yang sedang melihat profil. */
object PhotoAccess {
    const val GRANTED = "granted"
    const val PENDING = "pending"
    const val DECLINED = "declined"
    const val NONE = "none"
    const val UNAVAILABLE = "unavailable"
}

@Serializable
data class PhotoRequestItem(
    @SerialName("id") val id: String,
    @SerialName("peer_id") val peerId: String,
    @SerialName("peer_name") val peerName: String = "",
    @SerialName("peer_gender") val peerGender: String = "",
    @SerialName("peer_age") val peerAge: Int = 0,
    @SerialName("peer_city") val peerCity: String = "",
    @SerialName("status") val status: String = "pending",
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("updated_at") val updatedAt: String = ""
)

@Serializable
data class PhotoRequestsData(
    @SerialName("incoming") val incoming: List<PhotoRequestItem> = emptyList(),
    @SerialName("outgoing") val outgoing: List<PhotoRequestItem> = emptyList()
) {
    val pendingIncoming: List<PhotoRequestItem> get() = incoming.filter { it.status == "pending" }
}

@Serializable
data class Profile(
    @SerialName("id") val id: String,
    @SerialName("name") val name: String,
    @SerialName("role") val role: String = "user",
    @SerialName("gender") val gender: String,
    @SerialName("age") val age: Int,
    @SerialName("city") val city: String,
    @SerialName("job") val job: String = "",
    @SerialName("bio") val bio: String = "",
    @SerialName("interests") val interests: List<String> = emptyList(),
    @SerialName("ciri_karakter") val ciriKarakter: CiriKarakter = CiriKarakter(),
    @SerialName("quran_detail") val quranDetail: QuranDetail = QuranDetail(),
    @SerialName("biodata") val biodata: BiodataMendalam = BiodataMendalam(),
    @SerialName("qa_agama") val qaAgama: QaAgama = QaAgama(),
    @SerialName("qa_nikah") val qaNikah: QaNikah = QaNikah(),
    @SerialName("last_active_at") val lastActiveAt: String = "",
    @SerialName("is_verified") val isVerified: Boolean = false,
    @SerialName("is_active") val isActive: Boolean = true,
    @SerialName("hide_full_name_until_match") val hideFullNameUntilMatch: Boolean = false,
    @SerialName("plan_tier") val planTier: String = "free",
    @SerialName("bonus_like_quota") val bonusLikeQuota: Int = 0,
    @SerialName("wa_share_progress") val waShareProgress: Int = 0,
    @SerialName("chat_warning_count") val chatWarningCount: Int = 0,
    @SerialName("is_chat_blocked") val isChatBlocked: Boolean = false,
    @SerialName("chat_blocked_reason") val chatBlockedReason: String = "",
    @SerialName("photo_url") val photoUrl: String = "",
    @SerialName("has_photo") val hasPhotoUploaded: Boolean = false,
    @SerialName("photo_access") val photoAccess: String = PhotoAccess.GRANTED,
    @SerialName("has_wali_contact") val hasWaliContact: Boolean = false,
    @SerialName("wali_name") val waliName: String = "",
    @SerialName("wali_whatsapp") val waliWhatsapp: String = "",
    @SerialName("created_at") val createdAt: String = ""
) {
    /** Foto asli dapat ditampilkan (milik sendiri, disetujui pemilik, atau Super Admin). */
    val genderEnum: Gender get() = Gender.fromDb(gender)
    val planEnum: PlanTier get() = PlanTier.fromDb(planTier)

    /** Total kuota menyukai calon pasangan (kuota paket + bonus share 5 grup WhatsApp; null = tanpa batas). */
    val effectiveMaxLikes: Int?
        get() = planEnum.maxLikes?.let { it + bonusLikeQuota.coerceAtLeast(0) }
    val roleEnum: UserRole get() = UserRole.fromDb(role)
    val isSuperAdmin: Boolean get() = roleEnum == UserRole.SUPER_ADMIN
    val hasPhoto: Boolean get() = photoUrl.isNotBlank()

    /** Identitas asli (foto & nama asli) boleh dilihat (profil sendiri, Super Admin, atau sudah diizinkan pemilik). */
    val isIdentityRevealed: Boolean get() = photoAccess == PhotoAccess.GRANTED

    /** Pemilik profil sudah mengunggah foto (walau mungkin belum diizinkan untuk dilihat). */
    val photoAvailable: Boolean get() = hasPhotoUploaded || photoUrl.isNotBlank()

    /** Pengguna dapat mengajukan permintaan izin melihat foto & nama asli. */
    val canRequestPhoto: Boolean
        get() = !isIdentityRevealed &&
            (photoAccess == PhotoAccess.NONE || photoAccess == PhotoAccess.DECLINED)

    val isPhotoPending: Boolean get() = photoAccess == PhotoAccess.PENDING

    /**
     * Nama peserta selalu tampil sebagai "Sakinah <Inisial>" (mis. "Sakinah A.F.")
     * hingga pemilik profil menyetujui permintaan izin melihat foto & nama asli.
     */
    fun displayName(@Suppress("UNUSED_PARAMETER") isMutualMatch: Boolean = false): String {
        if (isIdentityRevealed) return name
        return formatSakinahInitialName(name)
    }

    fun avatarInitials(isMutualMatch: Boolean = false): String {
        val visible = displayName(isMutualMatch)
        val stripped = visible.removePrefix("Sakinah ").trim()
        val letters = stripped.split(Regex("[\\s.]+"))
            .mapNotNull { it.firstOrNull { ch -> ch.isLetter() }?.uppercaseChar() }
        return when {
            letters.size >= 2 -> "${letters[0]}${letters[1]}"
            letters.size == 1 -> "${letters[0]}"
            else -> "S"
        }
    }

    companion object {
        private val ALREADY_MASKED_REGEX = Regex("^Sakinah\\s+([A-Z]\\.)+$")

        fun formatSakinahInitialName(rawName: String): String {
            val trimmed = rawName.trim()
            if (trimmed.isEmpty()) return "Sakinah"
            if (ALREADY_MASKED_REGEX.matches(trimmed)) return trimmed
            val parts = trimmed.split(Regex("\\s+")).filter { it.isNotBlank() }
            val initials = parts.mapNotNull { part ->
                part.firstOrNull { it.isLetter() }?.uppercaseChar()?.let { "$it." }
            }.take(4)
            return if (initials.isEmpty()) "Sakinah" else "Sakinah ${initials.joinToString("")}"
        }
    }

    fun searchableCorpus(isMutualMatch: Boolean): String {
        return buildList {
            add(displayName(isMutualMatch))
            add(city)
            add(job)
            add(bio)
            addAll(interests)
            addAll(ciriKarakter.searchableValues())
            addAll(quranDetail.searchableValues())
            addAll(biodata.searchableValues())
            addAll(qaAgama.searchableValues())
            addAll(qaNikah.searchableValues())
        }.joinToString(" ").lowercase()
    }
}

/**
 * Payload pembaruan profil yang sengaja tidak menyertakan plan_tier dan is_verified
 * karena kedua kolom tersebut dilindungi oleh trigger di sisi server.
 */
@Serializable
data class ProfileUpdatePayload(
    @SerialName("name") val name: String,
    @SerialName("age") val age: Int,
    @SerialName("city") val city: String,
    @SerialName("job") val job: String,
    @SerialName("bio") val bio: String,
    @SerialName("interests") val interests: List<String>,
    @SerialName("ciri_karakter") val ciriKarakter: CiriKarakter,
    @SerialName("quran_detail") val quranDetail: QuranDetail,
    @SerialName("biodata") val biodata: BiodataMendalam,
    @SerialName("qa_agama") val qaAgama: QaAgama,
    @SerialName("qa_nikah") val qaNikah: QaNikah,
    @SerialName("is_active") val isActive: Boolean,
    @SerialName("hide_full_name_until_match") val hideFullNameUntilMatch: Boolean,
    @SerialName("photo_url") val photoUrl: String = "",
    @SerialName("wali_name") val waliName: String = "",
    @SerialName("wali_whatsapp") val waliWhatsapp: String = ""
)

@Serializable
data class SupabaseProfileUpdatePayload(
    @SerialName("name") val name: String,
    @SerialName("age") val age: Int,
    @SerialName("city") val city: String,
    @SerialName("job") val job: String,
    @SerialName("bio") val bio: String,
    @SerialName("interests") val interests: List<String>,
    @SerialName("ciri_karakter") val ciriKarakter: CiriKarakter,
    @SerialName("quran_detail") val quranDetail: QuranDetail,
    @SerialName("biodata") val biodata: BiodataMendalam,
    @SerialName("qa_agama") val qaAgama: QaAgama,
    @SerialName("qa_nikah") val qaNikah: QaNikah,
    @SerialName("is_active") val isActive: Boolean,
    @SerialName("hide_full_name_until_match") val hideFullNameUntilMatch: Boolean,
    @SerialName("photo_url") val photoUrl: String = ""
)

@Serializable
data class ProfileInsertPayload(
    @SerialName("id") val id: String,
    @SerialName("name") val name: String,
    @SerialName("gender") val gender: String,
    @SerialName("age") val age: Int,
    @SerialName("city") val city: String,
    @SerialName("photo_url") val photoUrl: String = ""
)

@Serializable
data class LikeRecord(
    @SerialName("id") val id: String = "",
    @SerialName("from_user_id") val fromUserId: String,
    @SerialName("to_user_id") val toUserId: String,
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
data class LikeInsertPayload(
    @SerialName("from_user_id") val fromUserId: String,
    @SerialName("to_user_id") val toUserId: String
)

@Serializable
data class MessageRecord(
    @SerialName("id") val id: String = "",
    @SerialName("sender_id") val senderId: String,
    @SerialName("receiver_id") val receiverId: String,
    @SerialName("content") val content: String,
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
data class MessageInsertPayload(
    @SerialName("sender_id") val senderId: String,
    @SerialName("receiver_id") val receiverId: String,
    @SerialName("content") val content: String
)

@Serializable
data class PrivateNote(
    @SerialName("id") val id: String = "",
    @SerialName("owner_id") val ownerId: String,
    @SerialName("target_user_id") val targetUserId: String,
    @SerialName("stage") val stage: String = SakinahConstants.TAARUF_STAGES.first(),
    @SerialName("note") val note: String = "",
    @SerialName("updated_at") val updatedAt: String = ""
)

@Serializable
data class PrivateNoteUpsertPayload(
    @SerialName("owner_id") val ownerId: String,
    @SerialName("target_user_id") val targetUserId: String,
    @SerialName("stage") val stage: String,
    @SerialName("note") val note: String
)

@Serializable
data class BlockInsertPayload(
    @SerialName("blocker_id") val blockerId: String,
    @SerialName("blocked_id") val blockedId: String
)

@Serializable
data class BlockedUserSummary(
    @SerialName("blocked_id") val blockedId: String,
    @SerialName("name") val name: String,
    @SerialName("city") val city: String = "",
    @SerialName("gender") val gender: String = "",
    @SerialName("blocked_at") val blockedAt: String = ""
)

@Serializable
data class ReportInsertPayload(
    @SerialName("reporter_id") val reporterId: String,
    @SerialName("reported_id") val reportedId: String,
    @SerialName("reason") val reason: String,
    @SerialName("details") val details: String
)

@Serializable
data class PaymentOrder(
    @SerialName("id") val id: String = "",
    @SerialName("order_id") val orderId: String,
    @SerialName("user_id") val userId: String = "",
    @SerialName("target_tier") val targetTier: String,
    @SerialName("amount") val amount: Int,
    @SerialName("status") val status: String,
    @SerialName("payment_type") val paymentType: String? = null,
    @SerialName("snap_token") val snapToken: String? = null,
    @SerialName("snap_redirect_url") val snapRedirectUrl: String? = null,
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
data class MidtransPaymentResponse(
    @SerialName("order_id") val orderId: String = "",
    @SerialName("target_tier") val targetTier: String = "",
    @SerialName("amount") val amount: Int = 0,
    @SerialName("status") val status: String = "pending",
    @SerialName("snap_token") val snapToken: String? = null,
    @SerialName("redirect_url") val redirectUrl: String? = null,
    @SerialName("error") val error: String? = null
)

data class SignUpInput(
    val email: String,
    val password: String,
    val name: String,
    val gender: Gender,
    val age: Int,
    val city: String,
    val photoUrl: String = "",
    val waliName: String = "",
    val waliWhatsapp: String = ""
)

@Serializable
data class NadzorInfo(
    @SerialName("partner_id") val partnerId: String = "",
    @SerialName("wali_requested") val waliRequested: Boolean = false,
    @SerialName("has_wali_contact") val hasWaliContact: Boolean = false,
    @SerialName("wali_name") val waliName: String = "",
    @SerialName("wali_whatsapp") val waliWhatsapp: String = "",
    @SerialName("nadzor_day") val nadzorDay: String = "",
    @SerialName("nadzor_date") val nadzorDate: Int = 0,
    @SerialName("nadzor_month") val nadzorMonth: String = "",
    @SerialName("nadzor_year") val nadzorYear: Int = 2026,
    @SerialName("nadzor_time") val nadzorTime: String = "",
    @SerialName("notes") val notes: String = "",
    @SerialName("updated_at") val updatedAt: String? = null
) {
    val hasSchedule: Boolean
        get() = nadzorDay.isNotBlank() &&
            nadzorDate in 1..31 &&
            nadzorMonth.isNotBlank() &&
            nadzorTime.isNotBlank()

    fun formattedSchedule(): String {
        if (!hasSchedule) return ""
        return "$nadzorDay, $nadzorDate $nadzorMonth $nadzorYear • Pukul $nadzorTime"
    }
}

data class NadzorScheduleInput(
    val day: String = "",
    val date: Int = 0,
    val month: String = "",
    val year: Int = 2026,
    val time: String = "",
    val notes: String = ""
)

@Serializable
data class WaliContactRecord(
    @SerialName("user_id") val userId: String = "",
    @SerialName("wali_name") val waliName: String = "",
    @SerialName("wali_whatsapp") val waliWhatsapp: String = ""
)

@Serializable
data class SaveNadzorRpcParams(
    @SerialName("p_partner_id") val partnerId: String,
    @SerialName("p_nadzor_day") val nadzorDay: String = "",
    @SerialName("p_nadzor_date") val nadzorDate: Int = 0,
    @SerialName("p_nadzor_month") val nadzorMonth: String = "",
    @SerialName("p_nadzor_year") val nadzorYear: Int = 2026,
    @SerialName("p_nadzor_time") val nadzorTime: String = "",
    @SerialName("p_notes") val notes: String = ""
)

data class MatchSummary(
    val profile: Profile,
    val isMutual: Boolean,
    val likedAt: String,
    val note: PrivateNote?
)

data class ChatThreadSummary(
    val profile: Profile,
    val isMutual: Boolean,
    val lastMessage: String,
    val lastSenderId: String,
    val lastMessageAt: String,
    val sentByMeCount: Int
)

data class ChatInboxData(
    val usedChatPartnersCount: Int = 0,
    val threads: List<ChatThreadSummary> = emptyList()
)

@Serializable
data class ChatViolationResult(
    @SerialName("chat_warning_count") val chatWarningCount: Int = 0,
    @SerialName("is_chat_blocked") val isChatBlocked: Boolean = false
)

data class LikeActionResult(
    val isMutualMatch: Boolean,
    val targetProfile: Profile
)

@Serializable
data class ReportRecord(
    @SerialName("id") val id: String = "",
    @SerialName("reporter_id") val reporterId: String,
    @SerialName("reported_id") val reportedId: String,
    @SerialName("reason") val reason: String,
    @SerialName("details") val details: String = "",
    @SerialName("status") val status: String = "pending",
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
data class AdminParticipantEmail(
    @SerialName("user_id") val userId: String,
    @SerialName("email") val email: String
)

@Serializable
data class AdminUpdateParticipantParams(
    @SerialName("p_user_id") val userId: String,
    @SerialName("p_is_verified") val isVerified: Boolean,
    @SerialName("p_plan_tier") val planTier: String,
    @SerialName("p_is_active") val isActive: Boolean,
    @SerialName("p_unblock_chat") val unblockChat: Boolean = false
)

@Serializable
data class AdminResolveReportParams(
    @SerialName("p_report_id") val reportId: String,
    @SerialName("p_status") val status: String
)

data class AdminReportItem(
    val id: String,
    val reporterId: String,
    val reporterName: String,
    val reportedId: String,
    val reportedName: String,
    val reason: String,
    val details: String,
    val status: String,
    val createdAt: String
)

data class AdminPaymentItem(
    val order: PaymentOrder,
    val userName: String,
    val userEmail: String
)

data class AdminDashboardData(
    val participants: List<Profile>,
    val participantEmails: Map<String, String>,
    val reports: List<AdminReportItem>,
    val payments: List<AdminPaymentItem>,
    val totalMutualMatches: Int
)

class QuotaExceededException(val kind: QuotaKind, message: String) : Exception(message)

class ChatModerationException(
    val warningCount: Int,
    val isChatBlocked: Boolean,
    override val message: String
) : Exception(message)

enum class QuotaKind {
    LIKES,
    CHAT_PARTNERS,
    MESSAGES
}


// ---- Baris RPC / tabel Supabase untuk fitur izin melihat foto ----

@Serializable
data class SupabasePhotoRow(
    @SerialName("user_id") val userId: String,
    @SerialName("photo_url") val photoUrl: String = ""
)

@Serializable
data class SupabasePhotoAccessRow(
    @SerialName("owner_id") val ownerId: String,
    @SerialName("status") val status: String = "pending"
)

@Serializable
data class SupabasePhotoRequestRow(
    @SerialName("id") val id: String,
    @SerialName("direction") val direction: String,
    @SerialName("peer_id") val peerId: String,
    @SerialName("peer_name") val peerName: String = "",
    @SerialName("peer_gender") val peerGender: String = "",
    @SerialName("peer_age") val peerAge: Int = 0,
    @SerialName("peer_city") val peerCity: String = "",
    @SerialName("hide_full_name") val hideFullName: Boolean = false,
    @SerialName("is_mutual") val isMutual: Boolean = false,
    @SerialName("status") val status: String = "pending",
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("updated_at") val updatedAt: String = ""
)


@Serializable
data class ShareBonusResult(
    @SerialName("wa_share_progress") val waShareProgress: Int = 0,
    @SerialName("bonus_like_quota") val bonusLikeQuota: Int = 0,
    @SerialName("reward_granted") val rewardGranted: Boolean = false,
    @SerialName("reward_amount") val rewardAmount: Int = 0,
    @SerialName("message") val message: String = ""
)


object ActivityEventType {
    const val BIODATA_VIEW = "biodata_view"
    const val LIKE = "like"
    const val MUTUAL_MATCH = "mutual_match"
    const val CHAT_MESSAGE = "chat_message"
    const val PHOTO_REQUEST = "photo_request"
    const val PHOTO_APPROVED = "photo_approved"
    const val PHOTO_DECLINED = "photo_declined"
    const val NADZOR_UPDATE = "nadzor_update"
}

@Serializable
data class ActivityNotificationItem(
    @SerialName("id") val id: String,
    @SerialName("event_type") val eventType: String = "",
    @SerialName("actor_id") val actorId: String? = null,
    @SerialName("actor_name") val actorName: String = "",
    @SerialName("actor_gender") val actorGender: String = "",
    @SerialName("title") val title: String = "",
    @SerialName("body") val body: String = "",
    @SerialName("is_read") val isRead: Boolean = false,
    @SerialName("created_at") val createdAt: String = ""
)
