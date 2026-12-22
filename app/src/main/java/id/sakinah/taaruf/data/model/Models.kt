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
    val maxLikes: Int?,       // null = tanpa batas
    val maxMessagesPerMatch: Int?, // null = tanpa batas
    val tagline: String
) {
    FREE(
        dbValue = "free",
        title = "Paket Gratis",
        priceRupiah = 0,
        priceLabel = "Rp 0",
        maxLikes = 2,
        maxMessagesPerMatch = 2,
        tagline = "Cocok untuk mulai mengenal layanan Sakinah"
    ),
    MEMBER(
        dbValue = "member",
        title = "Daftar Member",
        priceRupiah = 200_000,
        priceLabel = "Rp 200.000",
        maxLikes = 5,
        maxMessagesPerMatch = 10,
        tagline = "Pilihan ideal untuk ikhtiar ta'aruf lebih leluasa"
    ),
    VIP(
        dbValue = "vip",
        title = "Daftar VIP",
        priceRupiah = 500_000,
        priceLabel = "Rp 500.000",
        maxLikes = null,
        maxMessagesPerMatch = null,
        tagline = "Kebebasan penuh memilih calon & berdiskusi tanpa batas"
    );

    val rank: Int
        get() = when (this) {
            FREE -> 0
            MEMBER -> 1
            VIP -> 2
        }

    companion object {
        fun fromDb(value: String): PlanTier = when (value.lowercase()) {
            "vip" -> VIP
            "member" -> MEMBER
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
    @SerialName("created_at") val createdAt: String = ""
) {
    val genderEnum: Gender get() = Gender.fromDb(gender)
    val planEnum: PlanTier get() = PlanTier.fromDb(planTier)
    val roleEnum: UserRole get() = UserRole.fromDb(role)
    val isSuperAdmin: Boolean get() = roleEnum == UserRole.SUPER_ADMIN

    /**
     * Jika peserta mengaktifkan privasi sembunyikan nama lengkap sebelum saling cocok,
     * hanya inisial yang ditampilkan hingga kedua pihak saling cocok.
     */
    fun displayName(isMutualMatch: Boolean): String {
        if (!hideFullNameUntilMatch || isMutualMatch) return name
        val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (parts.isEmpty()) return "Peserta"
        return parts.joinToString(" ") { part -> "${part.first().uppercaseChar()}." }
    }

    fun avatarInitials(isMutualMatch: Boolean): String {
        val visible = displayName(isMutualMatch)
        val letters = visible.split(Regex("\\s+"))
            .mapNotNull { it.firstOrNull { ch -> ch.isLetter() }?.uppercaseChar() }
        return when {
            letters.size >= 2 -> "${letters[0]}${letters[1]}"
            letters.size == 1 -> "${letters[0]}"
            else -> "S"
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
 * karena kedua kolom tersebut dilindungi oleh trigger PostgreSQL di sisi server.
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
    @SerialName("hide_full_name_until_match") val hideFullNameUntilMatch: Boolean
)

@Serializable
data class ProfileInsertPayload(
    @SerialName("id") val id: String,
    @SerialName("name") val name: String,
    @SerialName("gender") val gender: String,
    @SerialName("age") val age: Int,
    @SerialName("city") val city: String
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
    val city: String
)

data class MatchSummary(
    val profile: Profile,
    val isMutual: Boolean,
    val likedAt: String,
    val note: PrivateNote?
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
    @SerialName("p_is_active") val isActive: Boolean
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

enum class QuotaKind {
    LIKES,
    MESSAGES
}
