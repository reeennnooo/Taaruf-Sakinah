package id.sakinah.taaruf

import id.sakinah.taaruf.data.model.ActivityEventType
import id.sakinah.taaruf.data.model.BiodataMendalam
import id.sakinah.taaruf.data.model.ChatModerationException
import id.sakinah.taaruf.data.model.CiriKarakter
import id.sakinah.taaruf.data.model.Gender
import id.sakinah.taaruf.data.model.NadzorInfo
import id.sakinah.taaruf.data.model.NadzorScheduleInput
import id.sakinah.taaruf.data.model.PhotoAccess
import id.sakinah.taaruf.data.model.PlanTier
import id.sakinah.taaruf.data.model.Profile
import id.sakinah.taaruf.data.model.QaAgama
import id.sakinah.taaruf.data.model.QaNikah
import id.sakinah.taaruf.data.model.QuotaExceededException
import id.sakinah.taaruf.data.model.QuotaKind
import id.sakinah.taaruf.data.model.QuranDetail
import id.sakinah.taaruf.data.model.SakinahConstants
import id.sakinah.taaruf.data.model.SignUpInput
import id.sakinah.taaruf.data.remote.CpanelErrorEnvelope
import id.sakinah.taaruf.data.remote.SupabaseClientProvider
import id.sakinah.taaruf.data.repository.CpanelAdminDashboardDto
import id.sakinah.taaruf.data.repository.CpanelAuthResponse
import id.sakinah.taaruf.data.repository.CpanelChatInboxDto
import id.sakinah.taaruf.data.repository.CpanelMatchSummaryDto
import id.sakinah.taaruf.data.repository.DemoSakinahRepository
import id.sakinah.taaruf.data.update.AppUpdateEvaluator
import id.sakinah.taaruf.domain.ActivityStatusFormatter
import id.sakinah.taaruf.domain.CompatibilityCalculator
import id.sakinah.taaruf.domain.ContactInfoDetector
import id.sakinah.taaruf.domain.CvFormatter
import id.sakinah.taaruf.domain.PhotoImageHelper
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

class SakinahDomainTest {

    @Test
    fun indonesiaCities_has47CitiesFromAmbonToYogyakarta() {
        val cities = SakinahConstants.INDONESIA_CITIES
        assertEquals(47, cities.size)
        assertEquals("Ambon", cities.first())
        assertEquals("Yogyakarta", cities.last())
        assertEquals(SakinahConstants.ALL_CITIES_OPTION, SakinahConstants.FILTER_CITIES.first())
        assertEquals(48, SakinahConstants.FILTER_CITIES.size)
    }

    @Test
    fun activityStatusFormatter_marksRecentlyActiveWithin15Minutes() {
        val now = Instant.parse("2026-12-21T03:00:00Z")

        val justNow = ActivityStatusFormatter.format((now - 1.minutes).toString(), now)
        assertEquals("Baru saja aktif", justNow.label)
        assertTrue(justNow.isRecentlyActive)

        val tenMins = ActivityStatusFormatter.format((now - 10.minutes).toString(), now)
        assertEquals("Aktif 10 menit lalu", tenMins.label)
        assertTrue(tenMins.isRecentlyActive)

        val twentyMins = ActivityStatusFormatter.format((now - 20.minutes).toString(), now)
        assertEquals("Terakhir dilihat 20 menit lalu", twentyMins.label)
        assertFalse(twentyMins.isRecentlyActive)

        val threeHours = ActivityStatusFormatter.format((now - 3.hours).toString(), now)
        assertEquals("Terakhir dilihat 3 jam lalu", threeHours.label)
        assertFalse(threeHours.isRecentlyActive)

        val twoDays = ActivityStatusFormatter.format((now - 2.days).toString(), now)
        assertEquals("Terakhir dilihat 2 hari lalu", twoDays.label)
        assertFalse(twoDays.isRecentlyActive)
    }

    @Test
    fun profilePrivacy_showsSakinahInitialsUntilPhotoAndNameApproved() {
        val hidden = Profile(
            id = "u1",
            name = "Hafshah Maulida",
            gender = "akhwat",
            age = 26,
            city = "Yogyakarta",
            photoAccess = PhotoAccess.NONE
        )
        assertEquals("Sakinah H.M.", hidden.displayName(isMutualMatch = false))
        assertEquals("Sakinah H.M.", hidden.displayName(isMutualMatch = true))
        assertEquals("HM", hidden.avatarInitials())
        // Tidak menggandakan awalan bila server sudah menyamarkan
        assertEquals("Sakinah H.M.", Profile.formatSakinahInitialName("Sakinah H.M."))

        val granted = hidden.copy(photoAccess = PhotoAccess.GRANTED)
        assertEquals("Hafshah Maulida", granted.displayName(isMutualMatch = false))
        assertEquals("HM", granted.avatarInitials())
    }

    @Test
    fun compatibilityCalculator_ranksCloseMatchHigher() {
        val me = Profile(
            id = "m1",
            name = "Ahmad",
            gender = "ikhwan",
            age = 27,
            city = "Bandung",
            interests = listOf("Kajian Islam", "Membaca Buku", "Teknologi")
        )
        val close = Profile(
            id = "c1",
            name = "Nadia",
            gender = "akhwat",
            age = 25,
            city = "Bandung",
            interests = listOf("Kajian Islam", "Membaca Buku")
        )
        val far = Profile(
            id = "c2",
            name = "Rina",
            gender = "akhwat",
            age = 42,
            city = "Jayapura",
            interests = listOf("Memasak")
        )
        val closeScore = CompatibilityCalculator.calculateScore(me, close)
        val farScore = CompatibilityCalculator.calculateScore(me, far)
        assertTrue("Skor calon cocok ($closeScore) harus lebih tinggi dari ($farScore)", closeScore > farScore)
    }

    @Test
    fun planTierQuotas_matchSpecification() {
        // Kuota menyukai: Gratis 2, 50rb 5, 100rb 10, 200rb 20, 500rb tanpa batas
        assertEquals(0, PlanTier.FREE.priceRupiah)
        assertEquals(2, PlanTier.FREE.maxLikes)
        assertEquals(3, PlanTier.FREE.maxChatPartners)
        assertEquals(3, PlanTier.FREE.maxMessagesPerMatch)

        assertEquals(50_000, PlanTier.MEMBER_50.priceRupiah)
        assertEquals(5, PlanTier.MEMBER_50.maxLikes)
        assertEquals(10, PlanTier.MEMBER_50.maxChatPartners)
        assertEquals(10, PlanTier.MEMBER_50.maxMessagesPerMatch)

        assertEquals(100_000, PlanTier.MEMBER_100.priceRupiah)
        assertEquals(10, PlanTier.MEMBER_100.maxLikes)
        assertEquals(20, PlanTier.MEMBER_100.maxChatPartners)
        assertEquals(20, PlanTier.MEMBER_100.maxMessagesPerMatch)

        assertEquals(200_000, PlanTier.MEMBER_200.priceRupiah)
        assertEquals(20, PlanTier.MEMBER_200.maxLikes)
        assertEquals(30, PlanTier.MEMBER_200.maxChatPartners)
        assertEquals(30, PlanTier.MEMBER_200.maxMessagesPerMatch)

        assertEquals(500_000, PlanTier.VIP.priceRupiah)
        assertNull(PlanTier.VIP.maxLikes)
        assertNull(PlanTier.VIP.maxChatPartners)
        assertNull(PlanTier.VIP.maxMessagesPerMatch)

        assertEquals(PlanTier.MEMBER_50, PlanTier.fromDb("member_50"))
        assertEquals(PlanTier.MEMBER_100, PlanTier.fromDb("member_100"))
        assertEquals(PlanTier.MEMBER_200, PlanTier.fromDb("member"))
        assertEquals(PlanTier.MEMBER_200, PlanTier.fromDb("member_200"))
        assertEquals(PlanTier.VIP, PlanTier.fromDb("vip"))
    }

    @Test
    fun contactInfoDetector_detectsPhoneAndWaInDigitsAndWordsWithoutFalsePositives() {
        // Harus terdeteksi (angka, simbol, huruf, campuran, tautan WA, leet)
        val shouldDetect = listOf(
            "Hubungi saya di 081234567890",
            "Ini nomor saya +62 812-3456-789",
            "kosong delapan satu dua tiga empat lima enam tujuh delapan",
            "nol delapan dua belas tiga empat lima enam tujuh",
            "WA ku kosongdelapansatuduatigaempatlima",
            "nol delapan 12 tiga empat 56 tujuh delapan",
            "chat wa saya ke nol delapan 12345",
            "o8l2 3456 7890",
            "Klik wa.me/628123456789 ya",
            "https://api.whatsapp.com/send?phone=628129998887"
        )
        shouldDetect.forEach { sample ->
            assertTrue("Seharusnya terdeteksi sebagai nomor HP/WA: $sample", ContactInfoDetector.detect(sample).detected)
        }

        // Tidak boleh salah deteksi pada percakapan ta'aruf Islami yang wajar
        val shouldAllow = listOf(
            "Assalamu'alaikum warahmatullahi wabarakatuh, semoga sehat selalu.",
            "Wa'alaikumsalam warahmatullahi wabarakatuh, saya lulusan 2021 dan usia 25 tahun.",
            "Alhamdulillah hafalan saya dua juz, rutin tilawah jam 05.30 pagi.",
            "Saya anak kedua dari lima bersaudara, berdomisili di Bandung sejak 2019.",
            "InsyaAllah target menikah 6 sampai 12 bulan ke depan setelah musyawarah keluarga."
        )
        shouldAllow.forEach { sample ->
            assertFalse("Tidak seharusnya ditandai sebagai nomor HP/WA: $sample", ContactInfoDetector.detect(sample).detected)
        }
    }

    @Test
    fun demoChatFlow_enforcesUnlimitedLikes_freeChatQuotas_andThreeStrikeModerationWithAdminUnblock() = runBlocking {
        val repo = DemoSakinahRepository()
        repo.signInDemoAccount("ikhwan")

        // 1. Paket Gratis: kuota dasar 2 orang (1 sudah cocok + 1 baru), ke-3 harus ditolak sebelum bonus share WA
        val candidates = repo.fetchExploreCandidates()
        assertTrue(candidates.size >= 4)
        repo.likeProfile(candidates[0])
        assertEquals(2, repo.getOutgoingLikeCount())

        try {
            repo.likeProfile(candidates[1])
            fail("Calon ke-3 pada paket Gratis seharusnya terkena kuota suka")
        } catch (e: QuotaExceededException) {
            assertEquals(QuotaKind.LIKES, e.kind)
        }

        // Pembatalan suka harus ditolak agar kuota suka tidak bisa diakali
        try {
            repo.cancelLike(candidates[0].id)
            fail("cancelLike seharusnya ditolak")
        } catch (_: IllegalStateException) {
            // Diharapkan ditolak
        }

        // Kirim iklan ke 5 grup WA sebanyak 2 putaran (10 grup) -> +4 bonus kesempatan suka (total 6)
        repeat(10) { step ->
            val res = repo.recordWhatsAppShareStep()
            if ((step + 1) % 5 == 0) {
                assertTrue(res.rewardGranted)
                assertEquals(2, res.rewardAmount)
                assertEquals(0, res.waShareProgress)
            } else {
                assertFalse(res.rewardGranted)
            }
        }
        assertEquals(4, repo.getCurrentProfile()!!.bonusLikeQuota)
        assertEquals(6, repo.getCurrentProfile()!!.effectiveMaxLikes)

        // Setelah mendapat bonus WA, bisa menyukai 3 calon berikutnya
        repo.likeProfile(candidates[1])
        repo.likeProfile(candidates[2])
        repo.likeProfile(candidates[3])
        assertTrue(repo.getOutgoingLikeCount() >= 5)

        // 2. Paket Gratis: maks 3x chat per pilihan yang disukai
        val matches = repo.fetchMatches()
        assertTrue(matches.size >= 4)
        val partner1 = matches[0].profile.id
        val partner2 = matches[1].profile.id
        val partner3 = matches[2].profile.id
        val partner4 = matches[3].profile.id

        repo.sendMessage(partner1, "Assalamu'alaikum, perkenalkan saya Ahmad.")
        repo.sendMessage(partner1, "Bagaimana kesibukan harian ukhti saat ini?")
        repo.sendMessage(partner1, "Semoga Allah mudahkan ikhtiar ta'aruf kita.")

        // Pesan ke-4 pada partner1 harus terkena batas 3x chat/pilihan
        try {
            repo.sendMessage(partner1, "Pesan keempat seharusnya ditolak.")
            fail("Seharusnya melempar QuotaExceededException(MESSAGES)")
        } catch (e: QuotaExceededException) {
            assertEquals(QuotaKind.MESSAGES, e.kind)
        }

        // 3. Paket Gratis: maks 3 orang pilihan untuk berkomunikasi chat
        repo.sendMessage(partner2, "Assalamu'alaikum, salam kenal.")
        repo.sendMessage(partner3, "Assalamu'alaikum, mohon izin berkenalan.")

        val inbox = repo.fetchChatInbox()
        assertEquals(3, inbox.usedChatPartnersCount)

        // Orang ke-4 harus terkena batas 3 orang pilihan
        try {
            repo.sendMessage(partner4, "Assalamu'alaikum, ini orang keempat.")
            fail("Seharusnya melempar QuotaExceededException(CHAT_PARTNERS)")
        } catch (e: QuotaExceededException) {
            assertEquals(QuotaKind.CHAT_PARTNERS, e.kind)
        }

        // 4. Auto-delete nomor HP/WA (angka maupun huruf) + 3 peringatan -> ke-4 diblokir
        repo.signInDemoAccount("akhwat")
        val akhwatPartner = repo.fetchMatches().first().profile.id
        val initialCount = repo.fetchMessages(akhwatPartner).size

        val violatingMessages = listOf(
            "Ini nomor WA saya 0812-3456-7890",
            "Catat ya kosong delapan satu dua tiga empat lima enam tujuh",
            "Hubungi nol delapan 12 tiga empat 56 tujuh delapan",
            "Klik wa.me/6281234567890 ya"
        )
        violatingMessages.forEachIndexed { index, badMsg ->
            try {
                repo.sendMessage(akhwatPartner, badMsg)
                fail("Pesan pelanggaran ke-${index + 1} harus otomatis dihapus & ditolak")
            } catch (e: ChatModerationException) {
                assertEquals(index + 1, e.warningCount)
                assertEquals(index == 3, e.isChatBlocked)
            }
        }
        // Pastikan tidak satu pun pesan pelanggaran tersimpan di riwayat chat (auto-deleted)
        assertEquals(initialCount, repo.fetchMessages(akhwatPartner).size)
        assertTrue(repo.getCurrentProfile()!!.isChatBlocked)

        // Pesan biasa pun kini terblokir sampai Admin membuka blokiran
        try {
            repo.sendMessage(akhwatPartner, "Assalamu'alaikum, apakah pesan biasa bisa masuk?")
            fail("Akun yang obrolannya diblokir tidak boleh mengirim pesan")
        } catch (e: ChatModerationException) {
            assertTrue(e.isChatBlocked)
        }

        // 5. Super Admin membuka blokiran chat peserta
        val blockedUserId = repo.getCurrentProfile()!!.id
        repo.signIn("admin@sakinah.id", "admin123")
        val unblocked = repo.adminUpdateParticipant(
            userId = blockedUserId,
            isVerified = true,
            planTier = PlanTier.MEMBER_50,
            isActive = true,
            unblockChat = true
        )
        assertFalse(unblocked.isChatBlocked)
        assertEquals(0, unblocked.chatWarningCount)
        assertEquals(PlanTier.MEMBER_50, unblocked.planEnum)

        // Peserta kini bisa mengirim pesan sopan kembali
        repo.signInDemoAccount("akhwat")
        val sent = repo.sendMessage(akhwatPartner, "Alhamdulillah obrolan sudah dibuka kembali oleh Admin.")
        assertEquals("Alhamdulillah obrolan sudah dibuka kembali oleh Admin.", sent.content)
    }

    @Test
    fun cvFormatter_includesAllFourStructuredSections() {
        val profile = Profile(
            id = "p1",
            name = "Ahmad Fauzan",
            gender = "ikhwan",
            age = 27,
            city = "Bandung",
            ciriKarakter = CiriKarakter(tinggiCm = "173", bentukBadan = "Sedang", kondisiEmosional = "Penyabar"),
            quranDetail = QuranDetail(kemampuanBaca = "Baik", hafalanDisetorkan = "1–3 Juz"),
            biodata = BiodataMendalam(agamaIbadah = "Shalat berjamaah"),
            qaAgama = QaAgama(prinsipAqidah = "Ahlus Sunnah wal Jama'ah"),
            qaNikah = QaNikah(targetWaktuMenikah = "6 bulan ke depan")
        )

        val cv = CvFormatter.formatTaarufCv(profile)
        assertTrue(cv.contains("1. CIRI FISIK & KARAKTER DIRI"))
        assertTrue(cv.contains("2. BIODATA MENDALAM & DETAIL AL-QUR'AN"))
        assertTrue(cv.contains("3. TANYA-JAWAB PEMAHAMAN AGAMA"))
        assertTrue(cv.contains("4. TARGET & RENCANA MENIKAH"))
        assertTrue(cv.contains("Ahmad Fauzan"))
        assertEquals("CV_Taaruf_Ahmad_Fauzan.txt", CvFormatter.suggestedFileName(profile))
    }

    @Test
    fun cpanelApiJson_deserializesAuthMatchChatInboxAndErrorEnvelopes() {
        val json = SupabaseClientProvider.json

        val authJson = """
            {
              "token": "abc123token",
              "profile": {
                "id": "a983ee44-37c6-496b-9d19-9eb66e197462",
                "name": "Ahmad Fauzan",
                "role": "user",
                "gender": "ikhwan",
                "age": 28,
                "city": "Bandung",
                "job": "Insinyur",
                "bio": "Bismillah",
                "interests": ["Kajian Islam", "Teknologi"],
                "ciri_karakter": {"tinggi_cm": "172", "kondisi_emosional": "Penyabar"},
                "quran_detail": {},
                "biodata": {},
                "qa_agama": {},
                "qa_nikah": {},
                "last_active_at": "2026-12-22T04:04:37Z",
                "is_verified": false,
                "is_active": true,
                "hide_full_name_until_match": true,
                "plan_tier": "member_100",
                "chat_warning_count": 2,
                "is_chat_blocked": false,
                "chat_blocked_reason": "",
                "created_at": "2026-12-22T04:04:30Z"
              }
            }
        """.trimIndent()

        val auth = json.decodeFromString<CpanelAuthResponse>(authJson)
        assertEquals("abc123token", auth.token)
        assertEquals("Ahmad Fauzan", auth.profile.name)
        assertEquals(PlanTier.MEMBER_100, auth.profile.planEnum)
        assertEquals(2, auth.profile.chatWarningCount)
        assertFalse(auth.profile.isChatBlocked)
        assertEquals("172", auth.profile.ciriKarakter.tinggiCm)
        assertTrue(auth.profile.hideFullNameUntilMatch)
        assertEquals("Ahmad Fauzan", auth.profile.displayName(isMutualMatch = false))
        assertEquals("Sakinah A.F.", auth.profile.copy(photoAccess = PhotoAccess.NONE).displayName(isMutualMatch = false))
        assertTrue(ActivityStatusFormatter.parseEpochMillis(auth.profile.lastActiveAt) > 0L)

        val matchJson = """
            [
              {
                "profile": {
                  "id": "e0f0ecbc-1c12-4416-b9d3-23c68c02fa04",
                  "name": "Aisyah",
                  "gender": "akhwat",
                  "age": 25,
                  "city": "Bandung",
                  "interests": [],
                  "ciri_karakter": {},
                  "quran_detail": {},
                  "biodata": {},
                  "qa_agama": {},
                  "qa_nikah": {},
                  "last_active_at": "2026-12-22T04:04:37Z",
                  "is_verified": false,
                  "is_active": true,
                  "hide_full_name_until_match": false,
                  "plan_tier": "free",
                  "created_at": "2026-12-22T04:04:30Z"
                },
                "is_mutual": true,
                "liked_at": "2026-12-22T04:04:40Z",
                "note": {
                  "id": "n1",
                  "owner_id": "a983ee44-37c6-496b-9d19-9eb66e197462",
                  "target_user_id": "e0f0ecbc-1c12-4416-b9d3-23c68c02fa04",
                  "stage": "Tukar CV",
                  "note": "Bismillah",
                  "updated_at": "2026-12-22T04:04:45Z"
                }
              }
            ]
        """.trimIndent()

        val matches = json.decodeFromString<List<CpanelMatchSummaryDto>>(matchJson).map { it.toDomain() }
        assertEquals(1, matches.size)
        assertTrue(matches.first().isMutual)
        assertEquals("Tukar CV", matches.first().note?.stage)

        val chatInboxJson = """
            {
              "used_chat_partners_count": 2,
              "threads": [
                {
                  "profile": {
                    "id": "e0f0ecbc-1c12-4416-b9d3-23c68c02fa04",
                    "name": "Aisyah",
                    "gender": "akhwat",
                    "age": 25,
                    "city": "Bandung",
                    "plan_tier": "free"
                  },
                  "is_mutual": false,
                  "last_message": "Assalamu'alaikum",
                  "last_sender_id": "a983ee44-37c6-496b-9d19-9eb66e197462",
                  "last_message_at": "2026-12-22T04:12:00Z",
                  "sent_by_me_count": 1
                }
              ]
            }
        """.trimIndent()
        val inbox = json.decodeFromString<CpanelChatInboxDto>(chatInboxJson).toDomain()
        assertEquals(2, inbox.usedChatPartnersCount)
        assertEquals(1, inbox.threads.size)
        assertEquals(1, inbox.threads.first().sentByMeCount)

        val err = json.decodeFromString<CpanelErrorEnvelope>(
            """{"error":"Peringatan 2/3","code":"CHAT_CONTACT_WARNING","chat_warning_count":2,"is_chat_blocked":false}"""
        )
        assertEquals("CHAT_CONTACT_WARNING", err.code)
        assertEquals(2, err.chatWarningCount)
        assertEquals(false, err.isChatBlocked)
    }

    @Test
    fun superAdmin_canViewAllParticipantsAndManageAccounts() = runBlocking {
        val repo = DemoSakinahRepository()

        // Masuk sebagai Super Admin melalui kredensial admin demo
        val admin = repo.signIn("admin@sakinah.id", "admin123")
        assertTrue(admin.isSuperAdmin)

        val dashboard = repo.fetchAdminDashboard()
        assertTrue(dashboard.participants.any { it.genderEnum == Gender.IKHWAN })
        assertTrue(dashboard.participants.any { it.genderEnum == Gender.AKHWAT })
        assertTrue(dashboard.participants.none { it.isSuperAdmin })
        assertTrue(dashboard.participantEmails.isNotEmpty())
        assertTrue(dashboard.reports.isNotEmpty())
        assertTrue(dashboard.payments.isNotEmpty())

        // Super Admin dapat memverifikasi dan memperbarui paket peserta
        val unverifiedTarget = dashboard.participants.first { !it.isVerified }
        val updated = repo.adminUpdateParticipant(
            userId = unverifiedTarget.id,
            isVerified = true,
            planTier = PlanTier.MEMBER_200,
            isActive = false
        )
        assertTrue(updated.isVerified)
        assertEquals(PlanTier.MEMBER_200, updated.planEnum)
        assertFalse(updated.isActive)

        // Peserta biasa tidak boleh mengakses dashboard Super Admin & tidak melihat Super Admin di Explore
        repo.signInDemoAccount("ikhwan")
        val candidates = repo.fetchExploreCandidates()
        assertTrue(candidates.none { it.isSuperAdmin })

        try {
            repo.fetchAdminDashboard()
            fail("Peserta biasa seharusnya tidak dapat mengakses dashboard Super Admin")
        } catch (_: IllegalAccessException) {
            // Diharapkan ditolak
        }
    }

    @Test
    fun cpanelAdminDashboardJson_deserializesCorrectly() {
        val json = SupabaseClientProvider.json
        val raw = """
            {
              "participants": [
                {
                  "id": "u-1",
                  "name": "Nadia Khairunnisa",
                  "role": "user",
                  "gender": "akhwat",
                  "age": 25,
                  "city": "Bandung",
                  "interests": ["Kajian Islam"],
                  "ciri_karakter": {},
                  "quran_detail": {},
                  "biodata": {},
                  "qa_agama": {},
                  "qa_nikah": {},
                  "last_active_at": "2026-12-22T04:04:37Z",
                  "is_verified": true,
                  "is_active": true,
                  "hide_full_name_until_match": false,
                  "plan_tier": "member",
                  "chat_warning_count": 4,
                  "is_chat_blocked": true,
                  "chat_blocked_reason": "Mengulangi pengiriman nomor WA",
                  "created_at": "2026-12-22T04:04:30Z"
                }
              ],
              "participant_emails": {
                "u-1": "nadia@contoh.id"
              },
              "reports": [
                {
                  "id": "r-1",
                  "reporter_id": "u-2",
                  "reporter_name": "Ahmad",
                  "reported_id": "u-1",
                  "reported_name": "Nadia Khairunnisa",
                  "reason": "Alasan keamanan lainnya",
                  "details": "Cek profil",
                  "status": "pending",
                  "created_at": "2026-12-22T04:10:00Z"
                }
              ],
              "payments": [
                {
                  "order": {
                    "id": "po-1",
                    "order_id": "SAKINAH-MEMBER-123",
                    "user_id": "u-1",
                    "target_tier": "member",
                    "amount": 200000,
                    "status": "settlement",
                    "payment_type": "qris",
                    "created_at": "2026-12-22T04:05:00Z"
                  },
                  "user_name": "Nadia Khairunnisa",
                  "user_email": "nadia@contoh.id"
                }
              ],
              "total_mutual_matches": 3
            }
        """.trimIndent()

        val dashboard = json.decodeFromString<CpanelAdminDashboardDto>(raw).toDomain()
        assertEquals(1, dashboard.participants.size)
        assertTrue(dashboard.participants.first().isChatBlocked)
        assertEquals(4, dashboard.participants.first().chatWarningCount)
        assertEquals("nadia@contoh.id", dashboard.participantEmails["u-1"])
        assertEquals(1, dashboard.reports.size)
        assertEquals("Ahmad", dashboard.reports.first().reporterName)
        assertEquals(1, dashboard.payments.size)
        assertEquals(200_000, dashboard.payments.first().order.amount)
        assertEquals(3, dashboard.totalMutualMatches)
    }

    @Test
    fun appUpdateEvaluator_detectsNewerVersionAndParsesManifests() {
        assertTrue(AppUpdateEvaluator.isNewerVersion(15, "1.1.5", 14, "1.1.4"))
        assertFalse(AppUpdateEvaluator.isNewerVersion(14, "1.1.4", 14, "1.1.4"))
        assertFalse(AppUpdateEvaluator.isNewerVersion(13, "1.1.3", 14, "1.1.4"))

        // Fallback semver bila version_code == 0
        assertTrue(AppUpdateEvaluator.isNewerVersion(0, "1.2.0", 14, "1.1.9"))
        assertFalse(AppUpdateEvaluator.isNewerVersion(0, "1.1.0", 14, "1.1.0"))

        val manifestRaw = """
            {
              "version_code": 18,
              "version_name": "1.1.8",
              "apk_url": "https://github.com/reeennnooo/Taaruf-Sakinah/releases/download/v1.1.8/Sakinah-v1.1.8-vc18.apk",
              "release_notes": "Pembaruan fitur notifikasi update",
              "mandatory": false,
              "published_at": "2026-12-22T06:00:00Z"
            }
        """.trimIndent()
        val manifest = AppUpdateEvaluator.parseManifest(manifestRaw)
        assertEquals(18, manifest?.versionCode)
        assertEquals("1.1.8", manifest?.versionName)
        assertTrue(manifest?.apkUrl?.endsWith(".apk") == true)

        val ghRaw = """
            {
              "tag_name": "v1.1.9",
              "name": "Sakinah v1.1.9",
              "body": "Perbaikan performa obrolan",
              "published_at": "2026-12-22T07:00:00Z",
              "assets": [
                {
                  "name": "version.json",
                  "browser_download_url": "https://github.com/reeennnooo/Taaruf-Sakinah/releases/download/v1.1.9/version.json"
                },
                {
                  "name": "Sakinah-v1.1.9-vc19.apk",
                  "browser_download_url": "https://github.com/reeennnooo/Taaruf-Sakinah/releases/download/v1.1.9/Sakinah-v1.1.9-vc19.apk"
                }
              ]
            }
        """.trimIndent()
        val ghRelease = AppUpdateEvaluator.parseGitHubRelease(ghRaw)
        assertEquals(19, ghRelease?.versionCode)
        assertEquals("1.1.9", ghRelease?.versionName)
        assertEquals("Perbaikan performa obrolan", ghRelease?.releaseNotes)
        assertTrue(ghRelease?.apkUrl?.contains("Sakinah-v1.1.9-vc19.apk") == true)
    }

    @Test
    fun photoImageHelper_normalizesAndBuildsWaliWhatsappUrl() {
        assertEquals("6281234567890", PhotoImageHelper.normalizeWhatsappForWaMe("0812-3456-7890"))
        assertEquals("6281234567890", PhotoImageHelper.normalizeWhatsappForWaMe("+62 812 3456 7890"))
        assertEquals("0812-3456-7890", PhotoImageHelper.formatDisplayWhatsapp("081234567890"))
        assertEquals("0812-3456-7890", PhotoImageHelper.formatDisplayWhatsapp("6281234567890"))

        val sampleNadzor = NadzorInfo(
            partnerId = "p-1",
            waliRequested = true,
            hasWaliContact = true,
            waliName = "Bapak Drs. Ahmad Fauzi (Ayah)",
            waliWhatsapp = "0812-3456-7890",
            nadzorDay = "Ahad",
            nadzorDate = 18,
            nadzorMonth = "Mei",
            nadzorYear = 2026,
            nadzorTime = "10:00 WIB",
            notes = "Bertemu di rumah keluarga"
        )
        val url = PhotoImageHelper.buildWaliWhatsappUrl(
            waliWhatsapp = "0812-3456-7890",
            ikhwanName = "Ahmad Fauzan",
            akhwatName = "Nadia Khairunnisa",
            nadzorInfo = sampleNadzor
        )
        assertTrue(url.startsWith("https://wa.me/6281234567890?text="))
        assertTrue(url.contains("Ahmad") && url.contains("Nadia") && url.contains("18") && url.contains("Mei"))
    }

    @Test
    fun demoNadzorFlow_protectsWaliNumberUntilMutualMatchAndIkhwanRequest() = runBlocking {
        val repo = DemoSakinahRepository()
        val fakeAkhwatPhoto = "data:image/jpeg;base64,/9j/4AAQSkZJRgABAQAAAQABAAD/"
        val fakeIkhwanPhoto = "data:image/jpeg;base64,/9j/4AAQSkZJRgABAQEASABIAAD/"

        // 1. Akhwat mendaftar lengkap dengan foto & nomor WA wali
        val akhwat = repo.signUp(
            SignUpInput(
                email = "khadijah.baru@contoh.id",
                password = "password123",
                name = "Khadijah Putri",
                gender = Gender.AKHWAT,
                age = 24,
                city = "Bandung",
                photoUrl = fakeAkhwatPhoto,
                waliName = "Bapak H. Abdullah (Ayah)",
                waliWhatsapp = "0813-9988-7766"
            )
        )
        assertEquals(fakeAkhwatPhoto, akhwat.photoUrl)
        assertTrue(akhwat.hasWaliContact)
        assertEquals("081399887766", akhwat.waliWhatsapp)

        // 2. Ikhwan baru mendaftar dengan foto profil & melihat Khadijah di Explore — foto tampil, tapi WA Wali HARUS rahasia
        val ikhwan = repo.signUp(
            SignUpInput(
                email = "zaid.baru@contoh.id",
                password = "password123",
                name = "Zaid Al-Harits",
                gender = Gender.IKHWAN,
                age = 27,
                city = "Bandung",
                photoUrl = fakeIkhwanPhoto
            )
        )
        assertEquals(fakeIkhwanPhoto, ikhwan.photoUrl)

        val khadijahInExplore = repo.fetchExploreCandidates().first { it.id == akhwat.id }
        assertEquals("", khadijahInExplore.photoUrl)
        assertEquals(PhotoAccess.NONE, khadijahInExplore.photoAccess)
        assertTrue(khadijahInExplore.photoAvailable)
        assertTrue(khadijahInExplore.hasWaliContact)
        assertEquals("", khadijahInExplore.waliWhatsapp)
        assertEquals("", khadijahInExplore.waliName)

        // 3. Ikhwan menyukai Khadijah (belum saling cocok) -> belum boleh meminta WA wali
        val likeResult = repo.likeProfile(khadijahInExplore)
        assertFalse(likeResult.isMutualMatch)
        try {
            repo.saveNadzorAndRequestWali(akhwat.id, NadzorScheduleInput())
            fail("Seharusnya ditolak sebelum saling cocok")
        } catch (_: IllegalStateException) {
            // Diharapkan ditolak
        }

        // 4. Khadijah menyukai balik Ikhwan -> Saling Cocok!
        repo.signIn("khadijah.baru@contoh.id", "password123")
        val mutualResult = repo.likeProfile(ikhwan)
        assertTrue(mutualResult.isMutualMatch)

        // 5. Ikhwan membuka obrolan -> sebelum klik Hubungi Wali / Tentukan Waktu Nadzor, WA wali tetap tersembunyi
        repo.signIn("zaid.baru@contoh.id", "password123")
        val initialNadzor = repo.fetchNadzorInfo(akhwat.id)
        assertFalse(initialNadzor.waliRequested)
        assertTrue(initialNadzor.hasWaliContact)
        assertEquals("", initialNadzor.waliWhatsapp)
        assertFalse(initialNadzor.hasSchedule)

        // 6. Ikhwan menentukan waktu Nadzor (Hari, Tanggal, Bulan, Tahun, Jam) -> jadwal tersimpan & WA Wali otomatis tampil!
        val savedNadzor = repo.saveNadzorAndRequestWali(
            partnerId = akhwat.id,
            input = NadzorScheduleInput(
                day = "Ahad",
                date = 18,
                month = "Mei",
                year = 2026,
                time = "10:00 WIB",
                notes = "Silaturahim ke rumah orang tua didampingi wali"
            )
        )
        assertTrue(savedNadzor.waliRequested)
        assertTrue(savedNadzor.hasSchedule)
        assertEquals("Ahad, 18 Mei 2026 • Pukul 10:00 WIB", savedNadzor.formattedSchedule())
        assertEquals("Bapak H. Abdullah (Ayah)", savedNadzor.waliName)
        assertEquals("081399887766", savedNadzor.waliWhatsapp)

        // 7. Pihak Akhwat juga melihat jadwal Nadzor yang diajukan Ikhwan
        repo.signIn("khadijah.baru@contoh.id", "password123")
        val akhwatView = repo.fetchNadzorInfo(ikhwan.id)
        assertTrue(akhwatView.waliRequested)
        assertEquals("Ahad, 18 Mei 2026 • Pukul 10:00 WIB", akhwatView.formattedSchedule())
    }

    @Test
    fun demoPhotoAccessFlow_hidesPhotoUntilOwnerApproves() = runBlocking {
        val repo = DemoSakinahRepository()
        val photo = "data:image/jpeg;base64,/9j/4AAQSkZJRgABAQAAAQABAAD/"
        val akhwat = repo.signUp(
            SignUpInput(
                email = "aisyah.foto@contoh.id", password = "password123", name = "Aisyah Foto",
                gender = Gender.AKHWAT, age = 23, city = "Depok", photoUrl = photo,
                waliName = "Bapak Umar", waliWhatsapp = "081311112222"
            )
        )
        val ikhwan = repo.signUp(
            SignUpInput(
                email = "umar.foto@contoh.id", password = "password123", name = "Umar Foto",
                gender = Gender.IKHWAN, age = 28, city = "Depok", photoUrl = photo
            )
        )
        assertEquals(photo, ikhwan.photoUrl)

        val hidden = repo.fetchExploreCandidates().first { it.id == akhwat.id }
        assertEquals("Sakinah A.F.", hidden.name)
        assertEquals("Sakinah A.F.", hidden.displayName(false))
        assertEquals("", hidden.photoUrl)
        assertEquals(PhotoAccess.NONE, hidden.photoAccess)
        assertTrue(hidden.canRequestPhoto)
        assertFalse(hidden.hasPhoto)

        repo.requestPhotoAccess(akhwat.id)
        val pending = repo.fetchExploreCandidates().first { it.id == akhwat.id }
        assertEquals(PhotoAccess.PENDING, pending.photoAccess)
        assertEquals("", pending.photoUrl)
        assertEquals(1, repo.fetchPhotoRequests().outgoing.size)

        repo.signIn("aisyah.foto@contoh.id", "password123")
        val incoming = repo.fetchPhotoRequests().incoming
        assertEquals(1, incoming.size)
        assertEquals(PhotoAccess.PENDING, incoming.first().status)
        repo.respondPhotoRequest(incoming.first().id, approve = true)

        repo.signIn("umar.foto@contoh.id", "password123")
        val granted = repo.fetchExploreCandidates().first { it.id == akhwat.id }
        assertEquals(PhotoAccess.GRANTED, granted.photoAccess)
        assertEquals("Aisyah Foto", granted.name)
        assertEquals("Aisyah Foto", granted.displayName(false))
        assertEquals(photo, granted.photoUrl)

        // Akhwat menolak -> foto kembali tersembunyi, lalu bisa mengajukan lagi
        repo.signIn("aisyah.foto@contoh.id", "password123")
        repo.respondPhotoRequest(repo.fetchPhotoRequests().incoming.first().id, approve = false)
        repo.signIn("umar.foto@contoh.id", "password123")
        val declined = repo.fetchExploreCandidates().first { it.id == akhwat.id }
        assertEquals(PhotoAccess.DECLINED, declined.photoAccess)
        assertEquals("", declined.photoUrl)
        repo.requestPhotoAccess(akhwat.id)
        assertEquals(PhotoAccess.PENDING, repo.fetchExploreCandidates().first { it.id == akhwat.id }.photoAccess)
    }

    @Test
    fun demoPhotoAccess_rejectsSameGenderRequest() = runBlocking {
        val repo = DemoSakinahRepository()
        val a = repo.signUp(
            SignUpInput(
                email = "ikhwan.a@contoh.id", password = "password123", name = "Ikhwan A",
                gender = Gender.IKHWAN, age = 26, city = "Bogor", photoUrl = "data:image/jpeg;base64,/9j/4AAQ"
            )
        )
        val b = repo.signUp(
            SignUpInput(
                email = "ikhwan.b@contoh.id", password = "password123", name = "Ikhwan B",
                gender = Gender.IKHWAN, age = 27, city = "Bogor", photoUrl = "data:image/jpeg;base64,/9j/4AAQ"
            )
        )
        repo.signIn("ikhwan.a@contoh.id", "password123")
        try {
            repo.requestPhotoAccess(b.id)
            fail("Seharusnya ditolak untuk sesama jenis")
        } catch (_: IllegalStateException) {
            // Diharapkan ditolak
        } catch (_: IllegalArgumentException) {
            // Diharapkan ditolak
        }
        assertTrue(a.id != b.id)
    }

    @Test
    fun cpanelNadzorJson_deserializesCorrectly() {
        val json = SupabaseClientProvider.json
        val raw = """
            {
              "partner_id": "e0f0ecbc-1c12-4416-b9d3-23c68c02fa04",
              "wali_requested": true,
              "has_wali_contact": true,
              "wali_name": "Bapak Drs. Ahmad Fauzi (Ayah)",
              "wali_whatsapp": "081234567802",
              "nadzor_day": "Sabtu",
              "nadzor_date": 24,
              "nadzor_month": "Mei",
              "nadzor_year": 2026,
              "nadzor_time": "14:00 WIB",
              "notes": "Bertemu di rumah keluarga",
              "updated_at": "2026-12-23T08:00:00Z"
            }
        """.trimIndent()

        val parsed = json.decodeFromString<NadzorInfo>(raw)
        assertTrue(parsed.waliRequested)
        assertTrue(parsed.hasWaliContact)
        assertTrue(parsed.hasSchedule)
        assertEquals("Sabtu, 24 Mei 2026 • Pukul 14:00 WIB", parsed.formattedSchedule())
        assertEquals("Bapak Drs. Ahmad Fauzi (Ayah)", parsed.waliName)
        assertEquals("081234567802", parsed.waliWhatsapp)
    }

    @Test
    fun superAdmin_canChangePasswordAndReloginWithNewPassword() = runBlocking {
        val repo = DemoSakinahRepository()
        val admin = repo.signIn("reeennnooo@gmail.com", "admin123")
        assertTrue(admin.isSuperAdmin)

        // Sandi saat ini salah harus ditolak
        try {
            repo.changePassword("salah123", "sandibaru99")
            fail("Seharusnya ditolak karena kata sandi saat ini salah")
        } catch (_: IllegalArgumentException) {
            // Diharapkan
        }

        // Sandi baru valid berhasil diperbarui
        repo.changePassword("admin123", "sandibaru99")
        repo.signOut()

        // Sandi lama tidak lagi berlaku
        try {
            repo.signIn("reeennnooo@gmail.com", "admin123")
            fail("Sandi lama seharusnya tidak berlaku lagi")
        } catch (_: IllegalArgumentException) {
            // Diharapkan
        }

        // Masuk kembali dengan sandi baru berhasil
        val relogged = repo.signIn("reeennnooo@gmail.com", "sandibaru99")
        assertTrue(relogged.isSuperAdmin)
    }

    @Test
    fun whatsappShareAdText_containsDirectDownloadLink() {
        val adText = SakinahConstants.buildWhatsAppShareAdText()
        assertTrue(adText.contains(SakinahConstants.DIRECT_APK_DOWNLOAD_URL))
        assertTrue(adText.contains("Sakinah-latest.apk"))
        assertEquals(5, SakinahConstants.WA_SHARE_TARGET_GROUPS)
        assertEquals(2, SakinahConstants.WA_SHARE_BONUS_LIKES)
    }

    @Test
    fun demoActivityNotifications_notifyBiodataViewLikeMatchChatAndPhotoNamePermission() = runBlocking {
        val repo = DemoSakinahRepository()
        val akhwat = repo.signUp(
            SignUpInput(
                email = "fatimah.notif@contoh.id", password = "password123", name = "Fatimah Az-Zahra",
                gender = Gender.AKHWAT, age = 24, city = "Surabaya", photoUrl = ""
            )
        )
        val ikhwan = repo.signUp(
            SignUpInput(
                email = "bilal.notif@contoh.id", password = "password123", name = "Bilal Bin Rabah",
                gender = Gender.IKHWAN, age = 27, city = "Surabaya", photoUrl = ""
            )
        )

        // 1. Ikhwan melihat biodata, menyukai, dan meminta izin foto & nama (meski akhwat belum unggah foto)
        val target = repo.fetchExploreCandidates().first { it.id == akhwat.id }
        assertEquals("Sakinah F.A.", target.displayName(false))
        assertTrue(target.canRequestPhoto)

        repo.recordBiodataView(akhwat.id)
        repo.likeProfile(target)
        repo.requestPhotoAccess(akhwat.id)
        repo.sendMessage(akhwat.id, "Assalamu'alaikum warahmatullahi wabarakatuh.")

        // 2. Akhwat masuk & menerima seluruh notifikasi aktivitas dengan nama inisial "Sakinah B.B.R."
        repo.signIn("fatimah.notif@contoh.id", "password123")
        val akhwatNotifs = repo.fetchActivityNotifications()
        val types = akhwatNotifs.map { it.eventType }.toSet()
        assertTrue(ActivityEventType.BIODATA_VIEW in types)
        assertTrue(ActivityEventType.LIKE in types)
        assertTrue(ActivityEventType.PHOTO_REQUEST in types)
        assertTrue(ActivityEventType.CHAT_MESSAGE in types)
        assertTrue(akhwatNotifs.all { it.actorName == "Sakinah B.B.R." && !it.isRead })

        // 3. Akhwat menyetujui izin foto & nama + menyukai balik -> Ikhwan mendapat notifikasi & melihat nama asli!
        val reqId = repo.fetchPhotoRequests().incoming.first().id
        repo.respondPhotoRequest(reqId, approve = true)
        repo.likeProfile(ikhwan)
        repo.markNotificationsRead(null)
        assertTrue(repo.fetchActivityNotifications().all { it.isRead })

        repo.signIn("bilal.notif@contoh.id", "password123")
        val ikhwanNotifs = repo.fetchActivityNotifications()
        val ikhwanTypes = ikhwanNotifs.map { it.eventType }.toSet()
        assertTrue(ActivityEventType.PHOTO_APPROVED in ikhwanTypes)
        assertTrue(ActivityEventType.MUTUAL_MATCH in ikhwanTypes)
        // Karena Akhwat sudah mengizinkan, nama asli Akhwat tampil!
        assertTrue(ikhwanNotifs.any { it.actorName == "Fatimah Az-Zahra" })
        val revealedInMatches = repo.fetchMatches().first { it.profile.id == akhwat.id }.profile
        assertEquals("Fatimah Az-Zahra", revealedInMatches.displayName(true))
    }

    @Test
    fun demoDeleteAccount_requiresCorrectPasswordAndPurgesUser() = runBlocking {
        val repo = DemoSakinahRepository()
        repo.signUp(
            SignUpInput(
                email = "hapus.akun@contoh.id",
                password = "password123",
                name = "Calon Hapus",
                gender = Gender.IKHWAN,
                age = 26,
                city = "Bandung"
            )
        )
        assertTrue(repo.getCurrentProfile() != null)

        try {
            repo.deleteMyAccount("sandi-salah")
            fail("Seharusnya menolak kata sandi yang salah")
        } catch (_: IllegalArgumentException) {
            // Diharapkan ditolak
        }
        assertTrue(repo.getCurrentProfile() != null)

        repo.deleteMyAccount("password123")
        assertNull(repo.getCurrentProfile())

        try {
            repo.signIn("hapus.akun@contoh.id", "password123")
            fail("Akun yang sudah dihapus tidak boleh bisa login kembali")
        } catch (_: IllegalArgumentException) {
            // Diharapkan gagal masuk
        }
    }

    @Test
    fun whatsappShareAdText_supportsPlayStoreUrl() {
        val playAd = SakinahConstants.buildWhatsAppShareAdText(SakinahConstants.PLAY_STORE_URL)
        assertTrue(playAd.contains("play.google.com/store/apps/details?id=id.sakinah.taaruf"))
        assertTrue(playAd.contains("Google Play Store"))
    }
}
