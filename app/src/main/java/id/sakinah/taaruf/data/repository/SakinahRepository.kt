package id.sakinah.taaruf.data.repository

import id.sakinah.taaruf.data.model.ActivityNotificationItem
import id.sakinah.taaruf.data.model.AdminDashboardData
import id.sakinah.taaruf.data.model.BlockedUserSummary
import id.sakinah.taaruf.data.model.ChatInboxData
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
import kotlinx.coroutines.flow.Flow

interface SakinahRepository {
    val isDemoMode: Boolean

    // Autentikasi
    suspend fun getCurrentProfile(): Profile?
    suspend fun signIn(email: String, password: String): Profile
    suspend fun signUp(input: SignUpInput): Profile
    suspend fun signInDemoAccount(gender: String): Profile
    suspend fun signInDemoSuperAdmin(): Profile
    suspend fun changePassword(currentPassword: String, newPassword: String)
    /** Menghapus akun dan seluruh data pengguna secara permanen (syarat Google Play Store). */
    suspend fun deleteMyAccount(password: String)
    suspend fun signOut()

    // Status Aktivitas
    suspend fun touchLastActive()

    // Profil Saya
    suspend fun updateMyProfile(payload: ProfileUpdatePayload): Profile

    // Jelajahi (Explore)
    suspend fun fetchExploreCandidates(): List<Profile>
    suspend fun getOutgoingLikeCount(): Int
    suspend fun likeProfile(targetProfile: Profile): LikeActionResult

    // Cocok & Menunggu Balasan
    suspend fun fetchMatches(): List<MatchSummary>
    suspend fun cancelLike(targetUserId: String)

    // Catatan Pribadi & Tahap Ta'aruf
    suspend fun savePrivateNote(targetUserId: String, stage: String, note: String): PrivateNote

    // Obrolan Real-Time & Daftar Chat
    suspend fun fetchChatInbox(): ChatInboxData
    suspend fun fetchMessages(partnerId: String): List<MessageRecord>
    fun observeMessages(partnerId: String): Flow<MessageRecord>
    suspend fun sendMessage(partnerId: String, content: String): MessageRecord

    // Permintaan Nomor WA Wali & Penjadwalan Nadzor (khusus Saling Cocok)
    suspend fun fetchNadzorInfo(partnerId: String): NadzorInfo
    suspend fun saveNadzorAndRequestWali(partnerId: String, input: NadzorScheduleInput): NadzorInfo

    /** Daftar permintaan izin melihat foto (masuk untuk saya & keluar dari saya). */
    suspend fun fetchPhotoRequests(): PhotoRequestsData

    /** Meminta izin kepada [ownerId] agar foto yang sudah diunggah boleh dilihat. */
    suspend fun requestPhotoAccess(ownerId: String)

    /** Pemilik foto menyetujui atau menolak permintaan melihat foto. */
    suspend fun respondPhotoRequest(requestId: String, approve: Boolean)

    /** Mencatat bahwa pengguna sedang melihat biodata [targetUserId] agar pemiliknya mendapat notifikasi. */
    suspend fun recordBiodataView(targetUserId: String)

    /** Daftar notifikasi aktivitas terbaru untuk pengguna aktif (biodata dilihat, disukai, chat, izin foto/nama, nadzor). */
    suspend fun fetchActivityNotifications(): List<ActivityNotificationItem>

    /** Menandai satu notifikasi atau seluruh notifikasi sebagai sudah dibaca. */
    suspend fun markNotificationsRead(notificationId: String? = null)

    // Moderasi (Blokir & Lapor)
    suspend fun blockUser(targetUserId: String)
    suspend fun unblockUser(targetUserId: String)
    suspend fun fetchBlockedUsers(): List<BlockedUserSummary>
    suspend fun reportUser(targetUserId: String, reason: String, details: String)

    // Keanggotaan & Pembayaran Midtrans
    suspend fun createMidtransPayment(targetTier: PlanTier): MidtransPaymentResponse
    suspend fun fetchPaymentOrders(): List<PaymentOrder>
    suspend fun checkPaymentStatus(orderId: String? = null): Profile

    /** Mencatat 1 pengiriman iklan ke grup WhatsApp (setiap 5 grup memberi +2 kuota suka). */
    suspend fun recordWhatsAppShareStep(): ShareBonusResult

    // Panel Super Admin
    suspend fun fetchAdminDashboard(): AdminDashboardData
    suspend fun adminUpdateParticipant(
        userId: String,
        isVerified: Boolean,
        planTier: PlanTier,
        isActive: Boolean,
        unblockChat: Boolean = false
    ): Profile
    suspend fun adminUpdateReportStatus(reportId: String, status: String)
}
