package id.sakinah.taaruf.data.repository

import id.sakinah.taaruf.data.model.ActivityEventType
import id.sakinah.taaruf.data.model.ActivityNotificationItem
import id.sakinah.taaruf.data.model.AdminDashboardData
import id.sakinah.taaruf.data.model.AdminPaymentItem
import id.sakinah.taaruf.data.model.AdminReportItem
import id.sakinah.taaruf.data.model.BiodataMendalam
import id.sakinah.taaruf.data.model.BlockedUserSummary
import id.sakinah.taaruf.data.model.ChatInboxData
import id.sakinah.taaruf.data.model.ChatModerationException
import id.sakinah.taaruf.data.model.ChatThreadSummary
import id.sakinah.taaruf.data.model.CiriKarakter
import id.sakinah.taaruf.data.model.Gender
import id.sakinah.taaruf.data.model.LikeActionResult
import id.sakinah.taaruf.data.model.LikeRecord
import id.sakinah.taaruf.data.model.MatchSummary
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
import id.sakinah.taaruf.data.model.Profile
import id.sakinah.taaruf.data.model.SakinahConstants
import id.sakinah.taaruf.data.model.ShareBonusResult
import id.sakinah.taaruf.data.model.ProfileUpdatePayload
import id.sakinah.taaruf.data.model.QaAgama
import id.sakinah.taaruf.data.model.QaNikah
import id.sakinah.taaruf.data.model.QuotaExceededException
import id.sakinah.taaruf.data.model.QuotaKind
import id.sakinah.taaruf.data.model.ReportRecord
import id.sakinah.taaruf.data.model.SignUpInput
import id.sakinah.taaruf.domain.ContactInfoDetector
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.filter
import kotlinx.datetime.Clock
import java.util.UUID
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

/**
 * Repository Mode Demo Lokal yang otomatis aktif jika SUPABASE_URL pada local.properties
 * belum diisi, sehingga seluruh alur aplikasi Sakinah dapat dicoba langsung di emulator.
 */
class DemoSakinahRepository : SakinahRepository {

    override val isDemoMode: Boolean = true

    private var currentUserId: String? = null
    private val credentials = mutableMapOf<String, Pair<String, String>>() // email -> (password, userId)
    private val participantEmails = mutableMapOf<String, String>() // userId -> email
    private val profiles = mutableMapOf<String, Profile>()
    private val likes = mutableListOf<LikeRecord>()
    private val messages = mutableListOf<MessageRecord>()
    private val privateNotes = mutableMapOf<Pair<String, String>, PrivateNote>()
    private val blocks = mutableMapOf<String, MutableList<Pair<String, String>>>() // blockerId -> list(blockedId, blockedAt)
    private val reports = mutableListOf<ReportRecord>()
    private val paymentOrders = mutableMapOf<String, MutableList<PaymentOrder>>()
    private val nadzorRequests = mutableMapOf<Pair<String, String>, NadzorInfo>()
    private val photoRequests = mutableListOf<DemoPhotoRequest>()
    private val messageStream = MutableSharedFlow<MessageRecord>(extraBufferCapacity = 64)

    init {
        seedInitialData()
    }

    private fun nowIso(offsetMinutesAgo: Long = 0, offsetHoursAgo: Long = 0, offsetDaysAgo: Long = 0): String {
        val instant = Clock.System.now() -
            offsetMinutesAgo.minutes -
            offsetHoursAgo.hours -
            offsetDaysAgo.days
        return instant.toString()
    }

    private fun seedInitialData() {
        val ikhwanMeId = "demo-ikhwan-1"
        val akhwatMeId = "demo-akhwat-1"

        val akhwatMatchId = "demo-akhwat-2"
        val akhwatExplore1 = "demo-akhwat-3"
        val akhwatExplore2 = "demo-akhwat-4"
        val akhwatExplore3 = "demo-akhwat-5"
        val akhwatExplore4 = "demo-akhwat-6"

        val ikhwanMatchId = "demo-ikhwan-2"
        val ikhwanExplore1 = "demo-ikhwan-3"
        val ikhwanExplore2 = "demo-ikhwan-4"

        val demoProfiles = listOf(
            Profile(
                id = ikhwanMeId,
                name = "Ahmad Fauzan",
                gender = "ikhwan",
                age = 27,
                city = "Bandung",
                job = "Insinyur Perangkat Lunak",
                bio = "Berikhtiar membangun rumah tangga sakinah, mawaddah, warahmah dengan komunikasi hangat dan saling menguatkan dalam ketaatan.",
                interests = listOf("Kajian Islam", "Tahsin & Tahfidz", "Membaca Buku", "Teknologi", "Olahraga Sunnah"),
                ciriKarakter = CiriKarakter(
                    tinggiCm = "173",
                    beratKg = "68",
                    bentukBadan = "Sedang",
                    panjangRambut = "Pendek",
                    jenisRambut = "Lurus",
                    warnaKulit = "Sawo Matang",
                    kondisiEmosional = "Penyabar",
                    keadaanSemangat = "Aktif",
                    keadaanKomunikasi = "Suka Ngobrol"
                ),
                quranDetail = id.sakinah.taaruf.data.model.QuranDetail(
                    kemampuanBaca = "Baik",
                    hafalanDisetorkan = "1–3 Juz",
                    hafalanMurojaah = "Juz 30",
                    tilawahHarian = "1–4 halaman/hari",
                    catatan = "Rutin mengikuti kelas tahsin pekanan di masjid sekitar rumah."
                ),
                biodata = BiodataMendalam(
                    agamaIbadah = "Menjaga shalat lima waktu berjamaah, shalat sunnah rawatib, dan puasa Senin-Kamis bila memungkinkan.",
                    pendidikan = "S1 Teknik Informatika ITB, lulus 2021.",
                    amalSosial = "Aktif sebagai relawan literasi masjid dan pengajar kelas coding gratis untuk remaja.",
                    rencanaMasaDepan = "Membangun keluarga yang mencintai Al-Qur'an, mandiri secara finansial, dan bermanfaat bagi masyarakat."
                ),
                qaAgama = QaAgama(
                    prinsipAqidah = "Ahlus Sunnah wal Jama'ah, mengutamakan tauhid yang lurus serta menjauhi syirik dan khurafat.",
                    amalanIbadah = "Shalat wajib berjamaah, dzikir pagi petang, tilawah harian, sedekah rutin.",
                    manhajPendekatan = "Mengikuti Al-Qur'an dan Sunnah sesuai pemahaman ulama mu'tabar dengan akhlak lembut dan bijak.",
                    ustadzFavorit = "Ustadz Adi Hidayat, Ustadz Khalid Basalamah, Ustadz Salim A. Fillah.",
                    kajianRutin = "Kajian tafsir Ahad pagi di Masjid Salman dan kajian fiqih keluarga pekanan.",
                    ulamaRujukan = "Prof. Dr. Wahbah Az-Zuhaili, Syaikh Yusuf Al-Qaradawi, Buya Hamka."
                ),
                qaNikah = QaNikah(
                    targetWaktuMenikah = "6–12 bulan ke depan (siap ta'aruf serius)",
                    gambaranPasangan = "Lembut tutur katanya, menjaga ibadah, siap diajak berdiskusi dan bertumbuh bersama.",
                    kriteriaUtama = "Berakhlak baik, berbakti kepada orang tua, dan memiliki visi pendidikan keluarga Islami.",
                    pandanganMonogamiPoligami = "Mengutamakan monogami",
                    rencanaNafkahKeuangan = "Nafkah utama dari gaji tetap, pengelolaan keuangan transparan bersama istri dengan prinsip bebas riba.",
                    rencanaTempatTinggal = "Mengontrak rumah sendiri di Bandung terlebih dahulu sambil menabung rumah syariah.",
                    rencanaPeranPendidikanAnak = "Ayah dan ibu berkolaborasi sebagai teladan utama, menanamkan adab dan kecintaan Al-Qur'an sejak dini."
                ),
                lastActiveAt = nowIso(offsetMinutesAgo = 1),
                isVerified = true,
                isActive = true,
                hideFullNameUntilMatch = false,
                planTier = "free",
                createdAt = nowIso(offsetDaysAgo = 10)
            ),
            Profile(
                id = akhwatMeId,
                name = "Aisyah Rahmadani",
                gender = "akhwat",
                age = 25,
                city = "Bandung",
                job = "Apoteker Klinis",
                bio = "Mencari pendamping hidup yang tenang, bertanggung jawab, dan bersemangat menuntut ilmu agama bersama.",
                interests = listOf("Kajian Islam", "Memasak", "Membaca Buku", "Kegiatan Sosial", "Tahsin & Tahfidz"),
                ciriKarakter = CiriKarakter(
                    tinggiCm = "159",
                    beratKg = "52",
                    bentukBadan = "Sedang",
                    panjangRambut = "Panjang",
                    jenisRambut = "Lurus",
                    warnaKulit = "Kuning",
                    kondisiEmosional = "Penyabar",
                    keadaanSemangat = "Aktif",
                    keadaanKomunikasi = "Suka Ngobrol"
                ),
                quranDetail = id.sakinah.taaruf.data.model.QuranDetail(
                    kemampuanBaca = "Baik",
                    hafalanDisetorkan = "4–10 Juz",
                    hafalanMurojaah = "1–3 Juz",
                    tilawahHarian = "½ Juz/hari",
                    catatan = "Alhamdulillah rutin murojaah ba'da Subuh bersama halaqah muslimah."
                ),
                biodata = BiodataMendalam(
                    agamaIbadah = "Menjaga shalat awal waktu, berhijab syar'i, dzikir pagi-petang, serta tilawah harian.",
                    pendidikan = "S1 Farmasi & Profesi Apoteker Universitas Padjadjaran.",
                    amalSosial = "Relawan edukasi kesehatan ibu dan anak di komunitas muslimah Bandung.",
                    rencanaMasaDepan = "Membina keluarga yang hangat, harmonis, dan melahirkan generasi penghafal Al-Qur'an."
                ),
                qaAgama = QaAgama(
                    prinsipAqidah = "Ahlus Sunnah wal Jama'ah, berpegang teguh pada Al-Qur'an dan Sunnah.",
                    amalanIbadah = "Shalat fardhu tepat waktu, shalat dhuha, tilawah ½ juz per hari, kajian rutin.",
                    manhajPendekatan = "Seimbang antara ilmu dan akhlak, mengedepankan kelembutan dan ukhuwah.",
                    ustadzFavorit = "Ustadz Adi Hidayat, Ustadzah Oki Setiana Dewi, Ustadz Oemar Mita.",
                    kajianRutin = "Halaqah tahsin & tadabbur Al-Qur'an setiap Sabtu pagi.",
                    ulamaRujukan = "Buya Hamka, Syaikh Ali Tantawi, Imam An-Nawawi."
                ),
                qaNikah = QaNikah(
                    targetWaktuMenikah = "Dalam 1 tahun ini atas izin Allah",
                    gambaranPasangan = "Imam keluarga yang penyabar, tegas dalam kebaikan, jujur, dan menghormati orang tua.",
                    kriteriaUtama = "Menjaga shalat, berpenghasilan halal, siap bermusyawarah dengan lembut.",
                    pandanganMonogamiPoligami = "Mengutamakan monogami",
                    rencanaNafkahKeuangan = "Menghargai ikhtiar nafkah suami, siap membantu pengelolaan anggaran rumah tangga secara amanah.",
                    rencanaTempatTinggal = "Siap mengikuti domisili suami yang disepakati bersama keluarga.",
                    rencanaPeranPendidikanAnak = "Fokus mendampingi tumbuh kembang anak, menanamkan aqidah dan adab sejak usia emas."
                ),
                lastActiveAt = nowIso(offsetMinutesAgo = 2),
                isVerified = true,
                isActive = true,
                hideFullNameUntilMatch = false,
                planTier = "free",
                createdAt = nowIso(offsetDaysAgo = 9)
            ),
            Profile(
                id = akhwatMatchId,
                name = "Nadia Khairunnisa",
                gender = "akhwat",
                age = 25,
                city = "Bandung",
                job = "Guru PAUD Islam",
                bio = "Menyukai dunia pendidikan anak usia dini, kajian sirah nabawiyah, dan memasak untuk keluarga.",
                interests = listOf("Pendidikan Anak", "Kajian Islam", "Memasak", "Tahsin & Tahfidz"),
                ciriKarakter = CiriKarakter(
                    tinggiCm = "160",
                    beratKg = "53",
                    bentukBadan = "Sedang",
                    panjangRambut = "Panjang",
                    jenisRambut = "Ikal",
                    warnaKulit = "Sawo Matang",
                    kondisiEmosional = "Penyabar",
                    keadaanSemangat = "Aktif",
                    keadaanKomunikasi = "Suka Ngobrol"
                ),
                quranDetail = id.sakinah.taaruf.data.model.QuranDetail(
                    kemampuanBaca = "Baik",
                    hafalanDisetorkan = "4–10 Juz",
                    hafalanMurojaah = "1–3 Juz",
                    tilawahHarian = "½ Juz/hari",
                    catatan = "Mengajar tahsin anak-anak di sore hari."
                ),
                biodata = BiodataMendalam(
                    agamaIbadah = "Berusaha istiqamah menjaga shalat tepat waktu, dhuha, dan puasa sunnah.",
                    pendidikan = "S1 Pendidikan Guru PAUD UPI Bandung.",
                    amalSosial = "Pengajar TPA gratis akhir pekan dan penggalang buku bacaan anak Islami.",
                    rencanaMasaDepan = "Membangun madrasah pertama yang penuh kasih sayang di dalam rumah."
                ),
                qaAgama = QaAgama(
                    prinsipAqidah = "Ahlus Sunnah wal Jama'ah yang menenangkan hati dan menguatkan amal.",
                    amalanIbadah = "Shalat lima waktu, tilawah rutin, dzikir pagi petang, birrul walidain.",
                    manhajPendekatan = "Berilmu sebelum beramal, mengutamakan adab dan kasih sayang.",
                    ustadzFavorit = "Ustadz Salim A. Fillah, Ustadz Bendri Jaisyurrahman.",
                    kajianRutin = "Kajian parenting Islami & tafsir juz 'amma setiap pekan.",
                    ulamaRujukan = "Buya Hamka dan Imam Al-Ghazali dalam adab & tazkiyatun nafs."
                ),
                qaNikah = QaNikah(
                    targetWaktuMenikah = "Tahun ini, insyaAllah setelah proses ta'aruf & restu orang tua",
                    gambaranPasangan = "Suami yang hangat, penyayang, mau belajar bersama, dan bertanggung jawab.",
                    kriteriaUtama = "Baik agamanya, tidak merokok, jujur, dan sayang kepada keluarga.",
                    pandanganMonogamiPoligami = "Mengutamakan monogami",
                    rencanaNafkahKeuangan = "Hidup qana'ah sesuai rezeki halal, terbuka menabung bersama untuk pendidikan anak.",
                    rencanaTempatTinggal = "Mandiri di rumah kontrakan atau rumah sendiri agar leluasa membangun ritme keluarga.",
                    rencanaPeranPendidikanAnak = "Menjadikan rumah penuh kisah teladan Nabi dan kebiasaan membaca Al-Qur'an."
                ),
                lastActiveAt = nowIso(offsetMinutesAgo = 6),
                isVerified = true,
                isActive = true,
                hideFullNameUntilMatch = false,
                planTier = "member",
                createdAt = nowIso(offsetDaysAgo = 6)
            ),
            Profile(
                id = akhwatExplore1,
                name = "Hafshah Maulida",
                gender = "akhwat",
                age = 26,
                city = "Yogyakarta",
                job = "Desainer Grafis & Ilustrator Buku Anak",
                bio = "Suka membaca buku sejarah Islam, berkarya lewat ilustrasi dakwah, dan mendalami tahsin Al-Qur'an.",
                interests = listOf("Desain & Seni", "Membaca Buku", "Kajian Islam", "Tahsin & Tahfidz"),
                ciriKarakter = CiriKarakter(
                    tinggiCm = "158",
                    beratKg = "50",
                    bentukBadan = "Kurus",
                    panjangRambut = "Sedang",
                    jenisRambut = "Lurus",
                    warnaKulit = "Putih",
                    kondisiEmosional = "Penyabar",
                    keadaanSemangat = "Sedang",
                    keadaanKomunikasi = "Sesekali"
                ),
                quranDetail = id.sakinah.taaruf.data.model.QuranDetail(
                    kemampuanBaca = "Baik",
                    hafalanDisetorkan = "11–20 Juz",
                    hafalanMurojaah = "4–10 Juz",
                    tilawahHarian = "1 Juz/hari",
                    catatan = "Alumni pesantren tahfidz, terus berikhtiar menjaga murojaah harian."
                ),
                biodata = BiodataMendalam(
                    agamaIbadah = "Menjaga shalat fardhu, tahajud bila diberi kemudahan, serta berpakaian syar'i.",
                    pendidikan = "S1 Desain Komunikasi Visual ISI Yogyakarta.",
                    amalSosial = "Membuat konten visual dakwah gratis untuk beberapa masjid dan lembaga zakat.",
                    rencanaMasaDepan = "Mengembangkan penerbitan buku anak Islami dari rumah sambil mendampingi keluarga."
                ),
                qaAgama = QaAgama(
                    prinsipAqidah = "Tauhid yang murni sesuai Al-Qur'an dan Sunnah Nabi shallallahu 'alaihi wa sallam.",
                    amalanIbadah = "Tilawah 1 juz/hari, shalat rawatib, puasa ayyamul bidh.",
                    manhajPendekatan = "Berpegang pada dalil shahih dengan sikap santun kepada sesama muslim.",
                    ustadzFavorit = "Ustadz Muhammad Nuzul Dzikri, Ustadz Firanda Andirja.",
                    kajianRutin = "Kajian kitab Riyadhus Shalihin di Masjid Pogung dan kajian daring.",
                    ulamaRujukan = "Syaikh Abdul Aziz bin Baz, Syaikh Muhammad bin Shalih Al-Utsaimin."
                ),
                qaNikah = QaNikah(
                    targetWaktuMenikah = "3–6 bulan setelah saling mengenal melalui wali",
                    gambaranPasangan = "Pemimpin rumah tangga yang lembut namun tegas dalam prinsip syariat.",
                    kriteriaUtama = "Taat beribadah, menjaga pandangan & lisan, serta memiliki keseriusan menikah.",
                    pandanganMonogamiPoligami = "Mengutamakan monogami",
                    rencanaNafkahKeuangan = "Mengedepankan keberkahan harta halal dan kesederhanaan.",
                    rencanaTempatTinggal = "Fleksibel mengikuti tempat kerja suami di Pulau Jawa.",
                    rencanaPeranPendidikanAnak = "Ingin mendidik anak dengan kurikulum fitrah, cinta masjid, dan hafalan Al-Qur'an."
                ),
                lastActiveAt = nowIso(offsetMinutesAgo = 1),
                isVerified = true,
                isActive = true,
                hideFullNameUntilMatch = true,
                planTier = "vip",
                createdAt = nowIso(offsetDaysAgo = 2)
            ),
            Profile(
                id = akhwatExplore2,
                name = "Zahra Salsabila",
                gender = "akhwat",
                age = 24,
                city = "Jakarta",
                job = "Analis Data Keuangan Syariah",
                bio = "Bersemangat dalam literasi ekonomi syariah, senang diskusi bermakna, dan suka kuliner halal bersama keluarga.",
                interests = listOf("Kewirausahaan", "Kuliner Halal", "Kajian Islam", "Membaca Buku", "Teknologi"),
                ciriKarakter = CiriKarakter(
                    tinggiCm = "163",
                    beratKg = "56",
                    bentukBadan = "Sedang",
                    panjangRambut = "Panjang",
                    jenisRambut = "Ikal",
                    warnaKulit = "Sawo Matang",
                    kondisiEmosional = "Biasa",
                    keadaanSemangat = "Aktif",
                    keadaanKomunikasi = "Banyak Ngobrol"
                ),
                quranDetail = id.sakinah.taaruf.data.model.QuranDetail(
                    kemampuanBaca = "Baik",
                    hafalanDisetorkan = "Juz 30",
                    hafalanMurojaah = "Juz 30",
                    tilawahHarian = "1–4 halaman/hari",
                    catatan = "Sedang mengikuti program tahsin intensif akhir pekan."
                ),
                biodata = BiodataMendalam(
                    agamaIbadah = "Menjaga kewajiban shalat lima waktu, zakat/infaq rutin, dan menjauhi transaksi riba.",
                    pendidikan = "S1 Ekonomi Islam Universitas Indonesia.",
                    amalSosial = "Relawan pemberdayaan UMKM halal untuk ibu rumah tangga.",
                    rencanaMasaDepan = "Membangun usaha keluarga berbasis syariah dan berkontribusi dalam pendidikan."
                ),
                qaAgama = QaAgama(
                    prinsipAqidah = "Ahlus Sunnah wal Jama'ah dengan semangat belajar sepanjang hayat.",
                    amalanIbadah = "Shalat tepat waktu, sedekah subuh, tilawah sebelum bekerja.",
                    manhajPendekatan = "Moderat, ilmiah, dan menghormati perbedaan khilafiyah fiqih yang mu'tabar.",
                    ustadzFavorit = "Ustadz Erwandi Tarmizi, Ustadz Adi Hidayat.",
                    kajianRutin = "Kajian fiqih muamalah bulanan dan kajian tafsir pekanan.",
                    ulamaRujukan = "Dr. Erwandi Tarmizi, Prof. Dr. Wahbah Az-Zuhaili."
                ),
                qaNikah = QaNikah(
                    targetWaktuMenikah = "Dalam 1 tahun ke depan",
                    gambaranPasangan = "Komunikatif, jujur, visioner, dan mampu menjadi sahabat diskusi seumur hidup.",
                    kriteriaUtama = "Bertanggung jawab, ramah terhadap keluarga, dan terbuka dalam komunikasi.",
                    pandanganMonogamiPoligami = "Mengutamakan monogami",
                    rencanaNafkahKeuangan = "Perencanaan keuangan bebas riba, dana darurat, dan porsi sedekah teratur.",
                    rencanaTempatTinggal = "Jabodetabek atau Bandung, terbuka berdiskusi.",
                    rencanaPeranPendidikanAnak = "Menanamkan kemandirian, kejujuran, serta pembiasaan ibadah sejak kecil."
                ),
                lastActiveAt = nowIso(offsetMinutesAgo = 11),
                isVerified = true,
                isActive = true,
                hideFullNameUntilMatch = false,
                planTier = "member",
                createdAt = nowIso(offsetDaysAgo = 4)
            ),
            Profile(
                id = akhwatExplore3,
                name = "Fatimah Az-Zahra",
                gender = "akhwat",
                age = 28,
                city = "Surabaya",
                job = "Dokter Umum",
                bio = "Menikmati pelayanan kesehatan bagi dhuafa, tenang dalam menghadapi masalah, dan siap membina rumah tangga penuh berkah.",
                interests = listOf("Kegiatan Sosial", "Kajian Islam", "Membaca Buku", "Olahraga Sunnah"),
                ciriKarakter = CiriKarakter(
                    tinggiCm = "161",
                    beratKg = "55",
                    bentukBadan = "Sedang",
                    panjangRambut = "Sedang",
                    jenisRambut = "Lurus",
                    warnaKulit = "Kuning",
                    kondisiEmosional = "Penyabar",
                    keadaanSemangat = "Aktif",
                    keadaanKomunikasi = "Suka Ngobrol"
                ),
                quranDetail = id.sakinah.taaruf.data.model.QuranDetail(
                    kemampuanBaca = "Baik",
                    hafalanDisetorkan = "1–3 Juz",
                    hafalanMurojaah = "1–3 Juz",
                    tilawahHarian = "1–4 halaman/hari",
                    catatan = "Menjaga tilawah rutin setiap selesai shalat Subuh dan Maghrib."
                ),
                biodata = BiodataMendalam(
                    agamaIbadah = "Berusaha menjaga shalat tepat waktu meski bertugas di klinik, rutin berinfaq.",
                    pendidikan = "Pendidikan Profesi Dokter Universitas Airlangga.",
                    amalSosial = "Bakti sosial kesehatan gratis di desa binaan Jawa Timur.",
                    rencanaMasaDepan = "Membuka klinik pratama ramah dhuafa bersama keluarga."
                ),
                qaAgama = QaAgama(
                    prinsipAqidah = "Ahlus Sunnah wal Jama'ah.",
                    amalanIbadah = "Shalat lima waktu, puasa sunnah, sedekah, dan dzikir harian.",
                    manhajPendekatan = "Mengamalkan syariat dengan penuh kasih sayang dan adab.",
                    ustadzFavorit = "Ustadz Syafiq Riza Basalamah, Ustadz Adi Hidayat.",
                    kajianRutin = "Kajian muslimah pekanan di Masjid Al-Akbar Surabaya.",
                    ulamaRujukan = "Syaikh Bin Baz dan ulama Ahlus Sunnah kontemporer."
                ),
                qaNikah = QaNikah(
                    targetWaktuMenikah = "Secepatnya bila sudah mantap dan mendapat restu orang tua",
                    gambaranPasangan = "Dewasa secara emosional, amanah, dan mendukung peran sosial yang syar'i.",
                    kriteriaUtama = "Shalih, jujur, pekerja keras, dan penyayang.",
                    pandanganMonogamiPoligami = "Mengutamakan monogami",
                    rencanaNafkahKeuangan = "Terbuka dan saling percaya dalam mengatur prioritas keluarga.",
                    rencanaTempatTinggal = "Surabaya, Malang, atau kota besar lainnya atas kesepakatan bersama.",
                    rencanaPeranPendidikanAnak = "Menyeimbangkan pendidikan agama yang kokoh dan kesehatan jasmani anak."
                ),
                lastActiveAt = nowIso(offsetHoursAgo = 3),
                isVerified = true,
                isActive = true,
                hideFullNameUntilMatch = false,
                planTier = "free",
                createdAt = nowIso(offsetDaysAgo = 1)
            ),
            Profile(
                id = akhwatExplore4,
                name = "Maryam Syifa",
                gender = "akhwat",
                age = 23,
                city = "Makassar",
                job = "Pengajar Tahfidz & Wirausaha Kuliner",
                bio = "Hobi membuat kue tradisional halal dan membimbing santriwati menghafal Al-Qur'an.",
                interests = listOf("Tahsin & Tahfidz", "Memasak", "Kuliner Halal", "Kewirausahaan"),
                ciriKarakter = CiriKarakter(
                    tinggiCm = "156",
                    beratKg = "51",
                    bentukBadan = "Sedang",
                    panjangRambut = "Panjang",
                    jenisRambut = "Keriting",
                    warnaKulit = "Coklat",
                    kondisiEmosional = "Penyabar",
                    keadaanSemangat = "Aktif",
                    keadaanKomunikasi = "Suka Ngobrol"
                ),
                quranDetail = id.sakinah.taaruf.data.model.QuranDetail(
                    kemampuanBaca = "Baik",
                    hafalanDisetorkan = "30 Juz",
                    hafalanMurojaah = "11–20 Juz",
                    tilawahHarian = "> 1 Juz/hari",
                    catatan = "Menjaga setoran murojaah bersama ustadzah setiap pekan."
                ),
                biodata = BiodataMendalam(
                    agamaIbadah = "Mengutamakan kedekatan dengan Al-Qur'an, menjaga shalat malam dan dhuha.",
                    pendidikan = "S1 Ilmu Al-Qur'an dan Tafsir UIN Alauddin Makassar.",
                    amalSosial = "Membina rumah tahfidz anak yatim di Makassar.",
                    rencanaMasaDepan = "Membangun keluarga ahlul Qur'an yang sederhana dan penuh keberkahan."
                ),
                qaAgama = QaAgama(
                    prinsipAqidah = "Ahlus Sunnah wal Jama'ah.",
                    amalanIbadah = "Murojaah harian, shalat sunnah rawatib, puasa Senin-Kamis.",
                    manhajPendekatan = "Menuntut ilmu dengan sanad guru yang jelas dan menjaga adab.",
                    ustadzFavorit = "Ustadz Harman Tajang, Ustadz Adi Hidayat.",
                    kajianRutin = "Majelis tafsir & fiqih wanita di Makassar.",
                    ulamaRujukan = "Syaikh Ayman Suwaid (bidang tajwid), Buya Hamka."
                ),
                qaNikah = QaNikah(
                    targetWaktuMenikah = "6–12 bulan ke depan",
                    gambaranPasangan = "Suami yang cinta Al-Qur'an, ramah kepada orang tua, dan sabar membimbing.",
                    kriteriaUtama = "Menjaga shalat berjamaah, bertanggung jawab, dan berakhlak lembut.",
                    pandanganMonogamiPoligami = "Terbuka berdiskusi sesuai syariat & kesiapan",
                    rencanaNafkahKeuangan = "Hidup sederhana penuh syukur dari usaha halal.",
                    rencanaTempatTinggal = "Siap mendampingi suami di mana pun bertugas.",
                    rencanaPeranPendidikanAnak = "Membiasakan suasana rumah dengan lantunan Al-Qur'an sejak dalam kandungan."
                ),
                lastActiveAt = nowIso(offsetDaysAgo = 1),
                isVerified = false,
                isActive = true,
                hideFullNameUntilMatch = false,
                planTier = "free",
                createdAt = nowIso(offsetDaysAgo = 5)
            ),
            Profile(
                id = ikhwanMatchId,
                name = "Muhammad Ridwan",
                gender = "ikhwan",
                age = 28,
                city = "Bandung",
                job = "Arsitek Masjid & Hunian Tropis",
                bio = "Menyukai ketenangan, rapi dalam perencanaan, dan berikhtiar membangun keluarga Islami yang hangat.",
                interests = listOf("Kajian Islam", "Desain & Seni", "Membaca Buku", "Kegiatan Sosial"),
                ciriKarakter = CiriKarakter(
                    tinggiCm = "175",
                    beratKg = "70",
                    bentukBadan = "Sedang",
                    panjangRambut = "Pendek",
                    jenisRambut = "Ikal",
                    warnaKulit = "Sawo Matang",
                    kondisiEmosional = "Penyabar",
                    keadaanSemangat = "Aktif",
                    keadaanKomunikasi = "Suka Ngobrol"
                ),
                quranDetail = id.sakinah.taaruf.data.model.QuranDetail(
                    kemampuanBaca = "Baik",
                    hafalanDisetorkan = "1–3 Juz",
                    hafalanMurojaah = "Juz 30",
                    tilawahHarian = "1–4 halaman/hari",
                    catatan = "Aktif tahsin pekanan bersama jamaah masjid."
                ),
                biodata = BiodataMendalam(
                    agamaIbadah = "Shalat berjamaah di masjid, kajian pekanan, dan berusaha konsisten dzikir pagi petang.",
                    pendidikan = "S1 Arsitektur ITB.",
                    amalSosial = "Membantu desain renovasi mushalla dan rumah tahfidz secara pro-bono.",
                    rencanaMasaDepan = "Membina keluarga sakinah dan membangun biro arsitektur berkah."
                ),
                qaAgama = QaAgama(
                    prinsipAqidah = "Ahlus Sunnah wal Jama'ah.",
                    amalanIbadah = "Shalat lima waktu berjamaah, tilawah rutin, sedekah Jumat.",
                    manhajPendekatan = "Berpegang pada Al-Qur'an & Sunnah dengan hikmah dan kelembutan.",
                    ustadzFavorit = "Ustadz Salim A. Fillah, Ustadz Adi Hidayat.",
                    kajianRutin = "Kajian Ahad pagi dan majelis tafsir tematik.",
                    ulamaRujukan = "Buya Hamka, Syaikh Wahbah Az-Zuhaili."
                ),
                qaNikah = QaNikah(
                    targetWaktuMenikah = "Dalam 6–9 bulan ke depan",
                    gambaranPasangan = "Istri yang teduh, penyayang, dan mau tumbuh bersama dalam ketaatan.",
                    kriteriaUtama = "Shalihah, berbakti pada orang tua, dan komunikatif.",
                    pandanganMonogamiPoligami = "Mengutamakan monogami",
                    rencanaNafkahKeuangan = "Komitmen penuh menafkahi keluarga dari pekerjaan halal bebas riba.",
                    rencanaTempatTinggal = "Hunian mandiri di kawasan Bandung Timur.",
                    rencanaPeranPendidikanAnak = "Mendidik anak dengan keteladanan langsung, kasih sayang, dan adab Qur'ani."
                ),
                lastActiveAt = nowIso(offsetMinutesAgo = 4),
                isVerified = true,
                isActive = true,
                hideFullNameUntilMatch = false,
                planTier = "member",
                createdAt = nowIso(offsetDaysAgo = 7)
            ),
            Profile(
                id = ikhwanExplore1,
                name = "Salman Al-Farisi",
                gender = "ikhwan",
                age = 29,
                city = "Jakarta",
                job = "Dosen & Peneliti Energi Terbarukan",
                bio = "Menikmati dunia pendidikan, diskusi ilmiah, dan olahraga memanah setiap akhir pekan.",
                interests = listOf("Membaca Buku", "Olahraga Sunnah", "Kajian Islam", "Teknologi"),
                ciriKarakter = CiriKarakter(
                    tinggiCm = "172",
                    beratKg = "67",
                    bentukBadan = "Sedang",
                    panjangRambut = "Pendek",
                    jenisRambut = "Lurus",
                    warnaKulit = "Kuning",
                    kondisiEmosional = "Penyabar",
                    keadaanSemangat = "Aktif",
                    keadaanKomunikasi = "Sesekali"
                ),
                quranDetail = id.sakinah.taaruf.data.model.QuranDetail(
                    kemampuanBaca = "Baik",
                    hafalanDisetorkan = "4–10 Juz",
                    hafalanMurojaah = "1–3 Juz",
                    tilawahHarian = "½ Juz/hari",
                    catatan = "Menjaga tilawah setiap pagi sebelum mengajar."
                ),
                biodata = BiodataMendalam(
                    agamaIbadah = "Shalat berjamaah, qiyamul lail sepekan beberapa kali, dan infaq rutin.",
                    pendidikan = "S2 Teknik Elektro Universitas Indonesia.",
                    amalSosial = "Pembina beasiswa mahasiswa berprestasi kurang mampu.",
                    rencanaMasaDepan = "Melanjutkan doktoral dan membangun keluarga pembelajar yang harmonis."
                ),
                qaAgama = QaAgama(
                    prinsipAqidah = "Ahlus Sunnah wal Jama'ah.",
                    amalanIbadah = "Shalat fardhu berjamaah, rawatib, tilawah harian.",
                    manhajPendekatan = "Ilmiah, santun, dan menjauhi perdebatan yang memecah belah.",
                    ustadzFavorit = "Ustadz Muhammad Nuzul Dzikri, Ustadz Khalid Basalamah.",
                    kajianRutin = "Kajian kitab adab penuntut ilmu setiap Sabtu.",
                    ulamaRujukan = "Syaikh Muhammad bin Shalih Al-Utsaimin, Imam An-Nawawi."
                ),
                qaNikah = QaNikah(
                    targetWaktuMenikah = "Tahun ini, insyaAllah",
                    gambaranPasangan = "Pendamping yang ramah, terbuka belajar bersama, dan mencintai ilmu.",
                    kriteriaUtama = "Menjaga agama dan kehormatan, lembut dalam berbicara.",
                    pandanganMonogamiPoligami = "Mengutamakan monogami",
                    rencanaNafkahKeuangan = "Pengelolaan keuangan transparan dan bebas riba.",
                    rencanaTempatTinggal = "Depok / Jakarta Selatan.",
                    rencanaPeranPendidikanAnak = "Menumbuhkan rasa ingin tahu dan kecintaan pada Al-Qur'an."
                ),
                lastActiveAt = nowIso(offsetMinutesAgo = 9),
                isVerified = true,
                isActive = true,
                hideFullNameUntilMatch = true,
                planTier = "vip",
                createdAt = nowIso(offsetDaysAgo = 3)
            ),
            Profile(
                id = ikhwanExplore2,
                name = "Rizky Hidayatullah",
                gender = "ikhwan",
                age = 26,
                city = "Yogyakarta",
                job = "Pengusaha Kopi & Kuliner Halal",
                bio = "Senang berwirausaha halal, silaturahim, dan aktif di kegiatan sosial masjid.",
                interests = listOf("Kewirausahaan", "Kuliner Halal", "Kegiatan Sosial", "Traveling Syar'i"),
                ciriKarakter = CiriKarakter(
                    tinggiCm = "170",
                    beratKg = "66",
                    bentukBadan = "Sedang",
                    panjangRambut = "Sedang",
                    jenisRambut = "Ikal",
                    warnaKulit = "Sawo Matang",
                    kondisiEmosional = "Biasa",
                    keadaanSemangat = "Aktif",
                    keadaanKomunikasi = "Banyak Ngobrol"
                ),
                quranDetail = id.sakinah.taaruf.data.model.QuranDetail(
                    kemampuanBaca = "Sedang",
                    hafalanDisetorkan = "Juz 30",
                    hafalanMurojaah = "Juz 30",
                    tilawahHarian = "1–4 halaman/hari",
                    catatan = "Sedang rutin memperbaiki makhraj di kelas tahsin."
                ),
                biodata = BiodataMendalam(
                    agamaIbadah = "Berusaha istiqamah shalat berjamaah dan memperbanyak sedekah.",
                    pendidikan = "S1 Manajemen UGM.",
                    amalSosial = "Program Jumat Berkah berbagi makan siang untuk pekerja harian.",
                    rencanaMasaDepan = "Membuka lebih banyak lapangan kerja halal dan membina keluarga harmonis."
                ),
                qaAgama = QaAgama(
                    prinsipAqidah = "Ahlus Sunnah wal Jama'ah.",
                    amalanIbadah = "Shalat lima waktu, shalat dhuha, sedekah Jumat.",
                    manhajPendekatan = "Belajar dari guru yang amanah dan mengutamakan adab bermuamalah.",
                    ustadzFavorit = "Ustadz Salim A. Fillah, Ustadz Erwandi Tarmizi.",
                    kajianRutin = "Kajian pengusaha muslim setiap pekan di Yogyakarta.",
                    ulamaRujukan = "Buya Hamka, Dr. Erwandi Tarmizi."
                ),
                qaNikah = QaNikah(
                    targetWaktuMenikah = "6–12 bulan ke depan",
                    gambaranPasangan = "Ceria, supportif, dan menghargai perjuangan membangun keluarga.",
                    kriteriaUtama = "Berakhlak baik, jujur, dan siap berkomunikasi terbuka.",
                    pandanganMonogamiPoligami = "Mengutamakan monogami",
                    rencanaNafkahKeuangan = "Memisahkan keuangan usaha dan rumah tangga dengan rapi.",
                    rencanaTempatTinggal = "Yogyakarta.",
                    rencanaPeranPendidikanAnak = "Menanamkan jiwa tangguh, mandiri, dan cinta ibadah."
                ),
                lastActiveAt = nowIso(offsetHoursAgo = 5),
                isVerified = false,
                isActive = true,
                hideFullNameUntilMatch = false,
                planTier = "free",
                createdAt = nowIso(offsetDaysAgo = 1)
            )
        )

        val superAdminId = "demo-super-admin"
        profiles[superAdminId] = Profile(
            id = superAdminId,
            name = "Super Admin Sakinah",
            role = "super_admin",
            gender = "ikhwan",
            age = 32,
            city = "Jakarta",
            job = "Pengelola & Verifikator Ta'aruf Sakinah",
            bio = "Akun Super Admin untuk memantau seluruh data peserta, verifikasi biodata, moderasi laporan, dan pembayaran.",
            lastActiveAt = nowIso(offsetMinutesAgo = 1),
            isVerified = true,
            isActive = false,
            hideFullNameUntilMatch = false,
            planTier = "vip",
            createdAt = nowIso(offsetDaysAgo = 30)
        )

        demoProfiles.forEach { profile ->
            val seeded = when (profile.id) {
                akhwatMeId -> profile.copy(
                    hasWaliContact = true,
                    waliName = "Bapak H. Hendra Wijaya (Ayah)",
                    waliWhatsapp = "081234567801"
                )
                akhwatMatchId -> profile.copy(
                    hasWaliContact = true,
                    waliName = "Bapak Drs. Ahmad Fauzi (Ayah)",
                    waliWhatsapp = "081234567802"
                )
                akhwatExplore1 -> profile.copy(
                    hasWaliContact = true,
                    waliName = "Bapak H. Mahmud (Ayah)",
                    waliWhatsapp = "081234567803"
                )
                akhwatExplore2 -> profile.copy(
                    hasWaliContact = true,
                    waliName = "Ustadz Rahmat (Kakak Kandung)",
                    waliWhatsapp = "081234567804"
                )
                akhwatExplore3 -> profile.copy(
                    hasWaliContact = true,
                    waliName = "Bapak H. Sulaiman (Ayah)",
                    waliWhatsapp = "081234567805"
                )
                akhwatExplore4 -> profile.copy(
                    hasWaliContact = true,
                    waliName = "Bapak Abdul Karim (Ayah)",
                    waliWhatsapp = "081234567806"
                )
                else -> profile
            }
            profiles[seeded.id] = seeded
        }

        credentials["ikhwan@sakinah.id"] = "sakinah123" to ikhwanMeId
        credentials["akhwat@sakinah.id"] = "sakinah123" to akhwatMeId
        credentials["admin@sakinah.id"] = "admin123" to superAdminId
        credentials["reeennnooo@gmail.com"] = "admin123" to superAdminId

        participantEmails[ikhwanMeId] = "ikhwan@sakinah.id"
        participantEmails[akhwatMeId] = "akhwat@sakinah.id"
        participantEmails[akhwatMatchId] = "nadia.khairunnisa@contoh.id"
        participantEmails[akhwatExplore1] = "hafshah.maulida@contoh.id"
        participantEmails[akhwatExplore2] = "zahra.salsabila@contoh.id"
        participantEmails[akhwatExplore3] = "fatimah.azzahra@contoh.id"
        participantEmails[akhwatExplore4] = "maryam.syifa@contoh.id"
        participantEmails[ikhwanMatchId] = "m.ridwan@contoh.id"
        participantEmails[ikhwanExplore1] = "salman.alfarisi@contoh.id"
        participantEmails[ikhwanExplore2] = "rizky.hidayatullah@contoh.id"
        participantEmails[superAdminId] = "admin@sakinah.id"

        // Sampel laporan moderasi & riwayat pembayaran agar Panel Super Admin langsung informatif
        reports.add(
            ReportRecord(
                id = "rep-demo-1",
                reporterId = ikhwanMeId,
                reportedId = akhwatExplore4,
                reason = "Identitas atau data profil diduga palsu",
                details = "Mohon tim verifikasi membantu mengecek kelengkapan biodata peserta.",
                status = "pending",
                createdAt = nowIso(offsetHoursAgo = 4)
            )
        )

        paymentOrders.getOrPut(akhwatMatchId) { mutableListOf() }.add(
            PaymentOrder(
                id = "ord-demo-1",
                orderId = "SAKINAH-MEMBER-102941",
                userId = akhwatMatchId,
                targetTier = "member",
                amount = 200_000,
                status = "settlement",
                paymentType = "qris",
                createdAt = nowIso(offsetDaysAgo = 3)
            )
        )
        paymentOrders.getOrPut(akhwatExplore1) { mutableListOf() }.add(
            PaymentOrder(
                id = "ord-demo-2",
                orderId = "SAKINAH-VIP-883420",
                userId = akhwatExplore1,
                targetTier = "vip",
                amount = 500_000,
                status = "settlement",
                paymentType = "bca_va",
                createdAt = nowIso(offsetDaysAgo = 2)
            )
        )
        paymentOrders.getOrPut(ikhwanExplore1) { mutableListOf() }.add(
            PaymentOrder(
                id = "ord-demo-3",
                orderId = "SAKINAH-VIP-994112",
                userId = ikhwanExplore1,
                targetTier = "vip",
                amount = 500_000,
                status = "settlement",
                paymentType = "qris",
                createdAt = nowIso(offsetDaysAgo = 1)
            )
        )

        // Saling cocok awal untuk akun contoh agar tab Cocok & Obrolan bisa langsung dicoba
        likes.add(LikeRecord("like-1", ikhwanMeId, akhwatMatchId, nowIso(offsetHoursAgo = 6)))
        likes.add(LikeRecord("like-2", akhwatMatchId, ikhwanMeId, nowIso(offsetHoursAgo = 5)))

        likes.add(LikeRecord("like-3", akhwatMeId, ikhwanMatchId, nowIso(offsetHoursAgo = 4)))
        likes.add(LikeRecord("like-4", ikhwanMatchId, akhwatMeId, nowIso(offsetHoursAgo = 3)))

        // Calon lain yang sudah menyukai akun contoh sehingga saat user klik "Suka" bisa merasakan Saling Cocok!
        likes.add(LikeRecord("like-5", akhwatExplore1, ikhwanMeId, nowIso(offsetHoursAgo = 2)))
        likes.add(LikeRecord("like-6", ikhwanExplore1, akhwatMeId, nowIso(offsetHoursAgo = 2)))

        // Pesan pembuka sopan pada ruang obrolan demo
        messages.add(
            MessageRecord(
                id = "msg-1",
                senderId = akhwatMatchId,
                receiverId = ikhwanMeId,
                content = "Assalamu'alaikum warahmatullahi wabarakatuh. Alhamdulillah kita saling cocok. Semoga Allah mudahkan ikhtiar ta'aruf kita dengan penuh adab.",
                createdAt = nowIso(offsetMinutesAgo = 25)
            )
        )
        messages.add(
            MessageRecord(
                id = "msg-2",
                senderId = ikhwanMatchId,
                receiverId = akhwatMeId,
                content = "Assalamu'alaikum warahmatullahi wabarakatuh. Terima kasih sudah berkenan memulai ta'aruf. Jika berkenan, kita bisa saling mendiskusikan visi keluarga terlebih dahulu.",
                createdAt = nowIso(offsetMinutesAgo = 18)
            )
        )

        privateNotes[ikhwanMeId to akhwatMatchId] = PrivateNote(
            id = "note-1",
            ownerId = ikhwanMeId,
            targetUserId = akhwatMatchId,
            stage = "Tukar CV",
            note = "Sudah membaca biodata lengkap. Visi pendidikan anak dan kota domisili sejalan. InsyaAllah istikharah pekan ini sebelum mengenalkan ke orang tua.",
            updatedAt = nowIso(offsetHoursAgo = 1)
        )
    }

    private fun requireActiveProfile(): Profile {
        val uid = currentUserId ?: throw IllegalStateException("Silakan masuk terlebih dahulu.")
        return profiles[uid] ?: throw IllegalStateException("Profil tidak ditemukan.")
    }

    private fun isBlockedBetween(a: String, b: String): Boolean {
        val aBlocksB = blocks[a]?.any { it.first == b } == true
        val bBlocksA = blocks[b]?.any { it.first == a } == true
        return aBlocksB || bBlocksA
    }

    private fun isMutualMatch(a: String, b: String): Boolean {
        if (isBlockedBetween(a, b)) return false
        val aLikesB = likes.any { it.fromUserId == a && it.toUserId == b }
        val bLikesA = likes.any { it.fromUserId == b && it.toUserId == a }
        return aLikesB && bLikesA
    }

    private fun canChatWith(senderId: String, partnerId: String): Boolean {
        if (isBlockedBetween(senderId, partnerId)) return false
        val liked = likes.any { it.fromUserId == senderId && it.toUserId == partnerId }
        val receivedFromPartner = messages.any { it.senderId == partnerId && it.receiverId == senderId }
        return liked || receivedFromPartner
    }

    /**
     * Tampilan profil untuk pengguna aktif: kontak wali selalu disembunyikan dan foto asli
     * hanya terlihat jika milik sendiri, Super Admin, atau pemilik foto sudah menyetujui.
     */
    private data class DemoActivityNotification(
        val id: String,
        val recipientId: String,
        val actorId: String?,
        val eventType: String,
        val titleTemplate: String,
        val bodyTemplate: String,
        var isRead: Boolean,
        val createdAt: String,
        val createdAtEpochMs: Long
    )

    private val activityNotifications = mutableListOf<DemoActivityNotification>()

    private fun pushActivityNotification(
        recipientId: String,
        actorId: String?,
        eventType: String,
        titleTemplate: String,
        bodyTemplate: String,
        dedupeMinutes: Int = 0
    ) {
        if (recipientId.isBlank() || (actorId != null && recipientId == actorId)) return
        val nowMs = System.currentTimeMillis()
        if (dedupeMinutes > 0 && actorId != null) {
            val cutoff = nowMs - dedupeMinutes * 60_000L
            if (activityNotifications.any {
                    it.recipientId == recipientId &&
                        it.actorId == actorId &&
                        it.eventType == eventType &&
                        it.createdAtEpochMs >= cutoff
                }
            ) return
        }
        activityNotifications.add(
            0,
            DemoActivityNotification(
                id = "notif-${UUID.randomUUID()}",
                recipientId = recipientId,
                actorId = actorId,
                eventType = eventType,
                titleTemplate = titleTemplate,
                bodyTemplate = bodyTemplate,
                isRead = false,
                createdAt = nowIso(),
                createdAtEpochMs = nowMs
            )
        )
    }

    private fun resolveDemoActorName(actorId: String?, viewerId: String): String {
        val actor = actorId?.let { profiles[it] } ?: return "Peserta Sakinah"
        val granted = photoRequests.any {
            it.requesterId == viewerId && it.ownerId == actor.id && it.status == "approved"
        }
        return if (granted) actor.name else Profile.formatSakinahInitialName(actor.name)
    }

    private fun Profile.publicView(): Profile {
        val stripped = copy(waliName = "", waliWhatsapp = "")
        val viewerId = currentUserId ?: return stripped
        if (viewerId == id || profiles[viewerId]?.isSuperAdmin == true) return stripped
        val hasUploaded = photoUrl.isNotBlank()
        val status = photoRequests.firstOrNull { it.requesterId == viewerId && it.ownerId == id }?.status
        return when (status) {
            "approved" -> stripped.copy(hasPhotoUploaded = hasUploaded, photoAccess = PhotoAccess.GRANTED)
            "pending" -> stripped.copy(
                name = Profile.formatSakinahInitialName(name),
                photoUrl = "",
                hasPhotoUploaded = hasUploaded,
                photoAccess = PhotoAccess.PENDING
            )
            "declined" -> stripped.copy(
                name = Profile.formatSakinahInitialName(name),
                photoUrl = "",
                hasPhotoUploaded = hasUploaded,
                photoAccess = PhotoAccess.DECLINED
            )
            else -> stripped.copy(
                name = Profile.formatSakinahInitialName(name),
                photoUrl = "",
                hasPhotoUploaded = hasUploaded,
                photoAccess = PhotoAccess.NONE
            )
        }
    }

    private data class DemoPhotoRequest(
        val id: String,
        val requesterId: String,
        val ownerId: String,
        var status: String,
        val createdAt: String,
        var updatedAt: String
    )

    override suspend fun getCurrentProfile(): Profile? {
        val uid = currentUserId ?: return null
        return profiles[uid]
    }

    override suspend fun signIn(email: String, password: String): Profile {
        delay(250)
        val normalized = email.trim().lowercase()
        val entry = credentials[normalized]
            ?: throw IllegalArgumentException(
                "Email belum terdaftar di Mode Demo. Gunakan ikhwan@sakinah.id / akhwat@sakinah.id (sandi: sakinah123) atau admin@sakinah.id (sandi: admin123)."
            )
        if (entry.first != password) {
            throw IllegalArgumentException("Kata sandi tidak sesuai.")
        }
        currentUserId = entry.second
        touchLastActive()
        return requireActiveProfile()
    }

    override suspend fun signUp(input: SignUpInput): Profile {
        delay(250)
        val normalized = input.email.trim().lowercase()
        if (credentials.containsKey(normalized)) {
            throw IllegalArgumentException("Email sudah terdaftar. Silakan masuk menggunakan akun tersebut.")
        }
        val newId = "demo-user-${UUID.randomUUID().toString().take(8)}"
        val now = nowIso()
        val isAkhwat = input.gender == Gender.AKHWAT
        val cleanWaliWa = if (isAkhwat) {
            input.waliWhatsapp.trim().replace(Regex("[^0-9+]"), "")
        } else {
            ""
        }
        val cleanWaliName = if (isAkhwat) input.waliName.trim() else ""
        val profile = Profile(
            id = newId,
            name = input.name.trim(),
            role = "user",
            gender = input.gender.dbValue,
            age = input.age,
            city = input.city,
            photoUrl = input.photoUrl,
            hasWaliContact = cleanWaliWa.isNotBlank(),
            waliName = cleanWaliName,
            waliWhatsapp = cleanWaliWa,
            lastActiveAt = now,
            isVerified = false,
            isActive = true,
            hideFullNameUntilMatch = false,
            planTier = "free",
            createdAt = now
        )
        profiles[newId] = profile
        credentials[normalized] = input.password to newId
        participantEmails[newId] = normalized
        currentUserId = newId

        // Agar pengguna baru di Mode Demo dapat langsung mencoba fitur Saling Cocok pada salah satu calon
        val autoLiker = profiles.values.firstOrNull {
            !it.isSuperAdmin && it.genderEnum == input.gender.opposite()
        }
        if (autoLiker != null) {
            likes.add(LikeRecord("like-auto-${UUID.randomUUID()}", autoLiker.id, newId, now))
        }

        return profile
    }

    override suspend fun signInDemoAccount(gender: String): Profile {
        delay(150)
        currentUserId = if (gender.equals("akhwat", ignoreCase = true)) {
            "demo-akhwat-1"
        } else {
            "demo-ikhwan-1"
        }
        touchLastActive()
        return requireActiveProfile()
    }

    override suspend fun signInDemoSuperAdmin(): Profile {
        delay(150)
        currentUserId = "demo-super-admin"
        touchLastActive()
        return requireActiveProfile()
    }

    override suspend fun changePassword(currentPassword: String, newPassword: String) {
        delay(200)
        val uid = currentUserId
            ?: throw IllegalStateException("Sesi masuk tidak ditemukan. Silakan masuk kembali.")
        require(currentPassword.isNotEmpty()) { "Mohon isi kata sandi saat ini." }
        require(newPassword.length >= 6) { "Kata sandi baru minimal 6 karakter." }
        require(newPassword != currentPassword) { "Kata sandi baru harus berbeda dari kata sandi saat ini." }

        val matchingEmails = credentials.filterValues { it.second == uid }.keys.toList()
        val storedPassword = matchingEmails.firstNotNullOfOrNull { credentials[it]?.first }
            ?: throw IllegalStateException("Kredensial akun tidak ditemukan.")
        if (storedPassword != currentPassword) {
            throw IllegalArgumentException("Kata sandi saat ini belum sesuai.")
        }
        matchingEmails.forEach { email ->
            credentials[email] = newPassword to uid
        }
    }

    override suspend fun signOut() {
        currentUserId = null
    }

    override suspend fun deleteMyAccount(password: String) {
        delay(200)
        val me = requireActiveProfile()
        val credEntry = credentials.entries.firstOrNull { it.value.second == me.id }
        if (credEntry == null || credEntry.value.first != password) {
            throw IllegalArgumentException("Kata sandi yang Anda masukkan belum sesuai.")
        }
        if (me.isSuperAdmin && profiles.values.count { it.isSuperAdmin } <= 1) {
            throw IllegalStateException("Akun Super Admin terakhir tidak dapat dihapus.")
        }
        credentials.remove(credEntry.key)
        participantEmails.remove(me.id)
        profiles.remove(me.id)
        likes.removeAll { it.fromUserId == me.id || it.toUserId == me.id }
        messages.removeAll { it.senderId == me.id || it.receiverId == me.id }
        photoRequests.removeAll { it.requesterId == me.id || it.ownerId == me.id }
        activityNotifications.removeAll { it.recipientId == me.id || it.actorId == me.id }
        blocks.remove(me.id)
        currentUserId = null
    }

    override suspend fun touchLastActive() {
        val uid = currentUserId ?: return
        val existing = profiles[uid] ?: return
        profiles[uid] = existing.copy(lastActiveAt = nowIso())
    }

    override suspend fun updateMyProfile(payload: ProfileUpdatePayload): Profile {
        val existing = requireActiveProfile()
        val isAkhwat = existing.genderEnum == Gender.AKHWAT
        val cleanWaliWa = if (isAkhwat) {
            payload.waliWhatsapp.trim().replace(Regex("[^0-9+]"), "")
        } else {
            ""
        }
        val cleanWaliName = if (isAkhwat) payload.waliName.trim() else ""
        val updated = existing.copy(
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
            hideFullNameUntilMatch = payload.hideFullNameUntilMatch,
            photoUrl = payload.photoUrl,
            hasWaliContact = cleanWaliWa.isNotBlank(),
            waliName = cleanWaliName,
            waliWhatsapp = cleanWaliWa,
            lastActiveAt = nowIso()
        )
        profiles[existing.id] = updated
        return updated
    }

    override suspend fun fetchExploreCandidates(): List<Profile> {
        val me = requireActiveProfile()
        if (me.isSuperAdmin) return emptyList()
        val opposite = me.genderEnum.opposite()
        val alreadyLiked = likes.filter { it.fromUserId == me.id }.map { it.toUserId }.toSet()

        return profiles.values
            .filter { candidate ->
                !candidate.isSuperAdmin &&
                    candidate.id != me.id &&
                    candidate.genderEnum == opposite &&
                    candidate.isActive &&
                    candidate.id !in alreadyLiked &&
                    !isBlockedBetween(me.id, candidate.id)
            }
            .sortedByDescending { it.lastActiveAt }
            .map { it.publicView() }
    }

    override suspend fun getOutgoingLikeCount(): Int {
        val me = requireActiveProfile()
        return likes.count { it.fromUserId == me.id }
    }

    override suspend fun likeProfile(targetProfile: Profile): LikeActionResult {
        val me = requireActiveProfile()
        if (isBlockedBetween(me.id, targetProfile.id)) {
            throw IllegalStateException("Interaksi tidak tersedia karena akun saling memblokir.")
        }

        val alreadyLiked = likes.any { it.fromUserId == me.id && it.toUserId == targetProfile.id }
        if (!alreadyLiked) {
            val maxLikes = me.effectiveMaxLikes
            if (maxLikes != null) {
                val used = likes.count { it.fromUserId == me.id }
                if (used >= maxLikes) {
                    throw QuotaExceededException(
                        kind = QuotaKind.LIKES,
                        message = "Kuota menyukai calon pasangan Anda sudah mencapai batas ($maxLikes orang). Silakan upgrade paket atau bagikan iklan ke 5 grup WhatsApp untuk mendapat +2 kesempatan menyukai."
                    )
                }
            }
            likes.add(
                LikeRecord(
                    id = "like-${UUID.randomUUID()}",
                    fromUserId = me.id,
                    toUserId = targetProfile.id,
                    createdAt = nowIso()
                )
            )
        }

        val mutual = isMutualMatch(me.id, targetProfile.id)
        if (!alreadyLiked) {
            if (mutual) {
                pushActivityNotification(
                    recipientId = targetProfile.id,
                    actorId = me.id,
                    eventType = ActivityEventType.MUTUAL_MATCH,
                    titleTemplate = "Saling Cocok Ta'aruf!",
                    bodyTemplate = "Alhamdulillah, Anda dan {{ACTOR}} kini saling cocok! Ruang obrolan & Nadzor telah terbuka."
                )
            } else {
                pushActivityNotification(
                    recipientId = targetProfile.id,
                    actorId = me.id,
                    eventType = ActivityEventType.LIKE,
                    titleTemplate = "Ada yang Menyukai Profil Anda",
                    bodyTemplate = "{{ACTOR}} menyukai profil ta'aruf Anda. Buka Sakinah untuk melihat biodatanya."
                )
            }
        }
        return LikeActionResult(isMutualMatch = mutual, targetProfile = targetProfile.publicView())
    }

    override suspend fun fetchMatches(): List<MatchSummary> {
        val me = requireActiveProfile()
        return likes
            .filter { it.fromUserId == me.id && !isBlockedBetween(me.id, it.toUserId) }
            .sortedByDescending { it.createdAt }
            .mapNotNull { like ->
                val partner = profiles[like.toUserId] ?: return@mapNotNull null
                MatchSummary(
                    profile = partner.publicView(),
                    isMutual = isMutualMatch(me.id, partner.id),
                    likedAt = like.createdAt,
                    note = privateNotes[me.id to partner.id]
                )
            }
    }

    override suspend fun cancelLike(targetUserId: String) {
        throw IllegalStateException("Pilihan calon yang sudah disukai tidak dapat dibatalkan.")
    }

    override suspend fun recordWhatsAppShareStep(): ShareBonusResult {
        delay(120)
        val me = requireActiveProfile()
        var nextProgress = me.waShareProgress + 1
        var bonus = me.bonusLikeQuota.coerceAtLeast(0)
        var granted = false
        var amount = 0
        if (nextProgress >= SakinahConstants.WA_SHARE_TARGET_GROUPS) {
            nextProgress = 0
            bonus += SakinahConstants.WA_SHARE_BONUS_LIKES
            granted = true
            amount = SakinahConstants.WA_SHARE_BONUS_LIKES
        }
        profiles[me.id] = me.copy(
            waShareProgress = nextProgress,
            bonusLikeQuota = bonus
        )
        val msg = if (granted) {
            "Alhamdulillah! Pengiriman ke ${SakinahConstants.WA_SHARE_TARGET_GROUPS} grup WhatsApp selesai. Anda mendapatkan +$amount kesempatan menyukai calon pasangan (total bonus aktif: +$bonus)."
        } else {
            val remaining = SakinahConstants.WA_SHARE_TARGET_GROUPS - nextProgress
            "Tercatat kirim ke grup WhatsApp ($nextProgress/${SakinahConstants.WA_SHARE_TARGET_GROUPS}). Kirim ke $remaining grup lagi untuk mendapat +${SakinahConstants.WA_SHARE_BONUS_LIKES} kesempatan menyukai."
        }
        return ShareBonusResult(
            waShareProgress = nextProgress,
            bonusLikeQuota = bonus,
            rewardGranted = granted,
            rewardAmount = amount,
            message = msg
        )
    }

    override suspend fun savePrivateNote(
        targetUserId: String,
        stage: String,
        note: String
    ): PrivateNote {
        val me = requireActiveProfile()
        val saved = PrivateNote(
            id = privateNotes[me.id to targetUserId]?.id ?: "note-${UUID.randomUUID()}",
            ownerId = me.id,
            targetUserId = targetUserId,
            stage = stage,
            note = note.trim(),
            updatedAt = nowIso()
        )
        privateNotes[me.id to targetUserId] = saved
        return saved
    }

    override suspend fun fetchChatInbox(): ChatInboxData {
        val me = requireActiveProfile()
        val myMessages = messages
            .filter {
                (it.senderId == me.id || it.receiverId == me.id) &&
                    !isBlockedBetween(me.id, if (it.senderId == me.id) it.receiverId else it.senderId)
            }
            .sortedByDescending { it.createdAt }

        val usedPartners = messages
            .filter { it.senderId == me.id }
            .map { it.receiverId }
            .distinct()
            .size

        val grouped = myMessages.groupBy { msg ->
            if (msg.senderId == me.id) msg.receiverId else msg.senderId
        }

        val threads = grouped.mapNotNull { (pid, msgs) ->
            val partner = profiles[pid] ?: return@mapNotNull null
            val latest = msgs.first()
            ChatThreadSummary(
                profile = partner.publicView(),
                isMutual = isMutualMatch(me.id, pid),
                lastMessage = latest.content,
                lastSenderId = latest.senderId,
                lastMessageAt = latest.createdAt,
                sentByMeCount = msgs.count { it.senderId == me.id }
            )
        }.sortedByDescending { it.lastMessageAt }

        return ChatInboxData(
            usedChatPartnersCount = usedPartners,
            threads = threads
        )
    }

    override suspend fun fetchMessages(partnerId: String): List<MessageRecord> {
        val me = requireActiveProfile()
        if (isBlockedBetween(me.id, partnerId)) return emptyList()
        return messages
            .filter {
                (it.senderId == me.id && it.receiverId == partnerId) ||
                    (it.senderId == partnerId && it.receiverId == me.id)
            }
            .sortedBy { it.createdAt }
    }

    override fun observeMessages(partnerId: String): Flow<MessageRecord> {
        val uid = currentUserId
        return messageStream.filter { msg ->
            uid != null &&
                !isBlockedBetween(uid, partnerId) &&
                ((msg.senderId == uid && msg.receiverId == partnerId) ||
                    (msg.senderId == partnerId && msg.receiverId == uid))
        }
    }

    override suspend fun sendMessage(partnerId: String, content: String): MessageRecord {
        val me = requireActiveProfile()
        val trimmed = content.trim()
        require(trimmed.isNotEmpty()) { "Pesan tidak boleh kosong." }

        if (isBlockedBetween(me.id, partnerId)) {
            throw IllegalStateException("Tidak dapat mengirim pesan karena akun saling memblokir.")
        }
        if (!canChatWith(me.id, partnerId)) {
            throw IllegalStateException("Sukai profil calon terlebih dahulu untuk memulai obrolan.")
        }

        if (me.isChatBlocked) {
            throw ChatModerationException(
                warningCount = me.chatWarningCount,
                isChatBlocked = true,
                message = "Fitur obrolan Anda diblokir karena mengulangi pengiriman nomor telepon/WA setelah 3 kali peringatan. Silakan hubungi Admin Sakinah untuk membuka blokiran."
            )
        }

        // Auto-delete jika terdeteksi mengirim nomor HP atau WhatsApp (angka maupun huruf)
        val detection = ContactInfoDetector.detect(trimmed)
        if (detection.detected) {
            val nextWarning = me.chatWarningCount + 1
            if (nextWarning <= 3) {
                profiles[me.id] = me.copy(chatWarningCount = nextWarning)
                val msg = if (nextWarning < 3) {
                    "Peringatan $nextWarning/3: Pesan Anda otomatis dihapus karena terdeteksi mengirimkan nomor telepon atau WhatsApp (angka/huruf). Mohon tetap berkomunikasi di ruang obrolan Sakinah."
                } else {
                    "Peringatan 3/3 (Terakhir): Pesan Anda otomatis dihapus karena terdeteksi mengirimkan nomor telepon atau WhatsApp. Jika masih diulangi, fitur obrolan Anda akan diblokir dan harus menghubungi Admin untuk membukanya."
                }
                throw ChatModerationException(
                    warningCount = nextWarning,
                    isChatBlocked = false,
                    message = msg
                )
            } else {
                val reason = "Fitur obrolan diblokir otomatis karena mengulangi pengiriman nomor telepon/WhatsApp setelah 3 kali peringatan."
                profiles[me.id] = me.copy(
                    chatWarningCount = nextWarning,
                    isChatBlocked = true,
                    chatBlockedReason = reason
                )
                throw ChatModerationException(
                    warningCount = nextWarning,
                    isChatBlocked = true,
                    message = "Pesan otomatis dihapus dan fitur obrolan Anda kini DIBLOKIR karena mengulangi pengiriman nomor telepon/WhatsApp setelah 3 kali peringatan. Silakan hubungi Admin Sakinah untuk membuka blokiran."
                )
            }
        }

        val alreadySent = messages.count { it.senderId == me.id && it.receiverId == partnerId }
        val maxPartners = me.planEnum.maxChatPartners
        if (alreadySent == 0 && maxPartners != null) {
            val distinctPartners = messages
                .filter { it.senderId == me.id }
                .map { it.receiverId }
                .distinct()
                .size
            if (distinctPartners >= maxPartners) {
                throw QuotaExceededException(
                    kind = QuotaKind.CHAT_PARTNERS,
                    message = "Batas berkomunikasi obrolan ${me.planEnum.title} (maksimal $maxPartners orang pilihan) telah tercapai. Silakan upgrade paket."
                )
            }
        }

        val maxMessages = me.planEnum.maxMessagesPerMatch
        if (maxMessages != null && alreadySent >= maxMessages) {
            throw QuotaExceededException(
                kind = QuotaKind.MESSAGES,
                message = "Kuota pembicaraan obrolan ${me.planEnum.title} (maksimal $maxMessages kali chat per pilihan) telah habis. Silakan upgrade paket."
            )
        }

        val record = MessageRecord(
            id = "msg-${UUID.randomUUID()}",
            senderId = me.id,
            receiverId = partnerId,
            content = trimmed,
            createdAt = nowIso()
        )
        messages.add(record)
        messageStream.tryEmit(record)
        val snippet = if (trimmed.length > 90) trimmed.take(87) + "..." else trimmed
        pushActivityNotification(
            recipientId = partnerId,
            actorId = me.id,
            eventType = ActivityEventType.CHAT_MESSAGE,
            titleTemplate = "Pesan Baru dari {{ACTOR}}",
            bodyTemplate = snippet
        )
        return record
    }

    override suspend fun blockUser(targetUserId: String) {
        val me = requireActiveProfile()
        val list = blocks.getOrPut(me.id) { mutableListOf() }
        if (list.none { it.first == targetUserId }) {
            list.add(targetUserId to nowIso())
        }
    }

    override suspend fun unblockUser(targetUserId: String) {
        val me = requireActiveProfile()
        blocks[me.id]?.removeAll { it.first == targetUserId }
    }

    override suspend fun fetchBlockedUsers(): List<BlockedUserSummary> {
        val me = requireActiveProfile()
        return blocks[me.id].orEmpty().mapNotNull { (blockedId, blockedAt) ->
            val p = profiles[blockedId] ?: return@mapNotNull null
            BlockedUserSummary(
                blockedId = blockedId,
                name = resolveDemoActorName(blockedId, me.id),
                city = p.city,
                gender = p.gender,
                blockedAt = blockedAt
            )
        }
    }

    override suspend fun reportUser(targetUserId: String, reason: String, details: String) {
        delay(200)
        val me = requireActiveProfile()
        reports.add(
            0,
            ReportRecord(
                id = "rep-${UUID.randomUUID().toString().take(8)}",
                reporterId = me.id,
                reportedId = targetUserId,
                reason = reason,
                details = details.trim(),
                status = "pending",
                createdAt = nowIso()
            )
        )
    }

    override suspend fun createMidtransPayment(targetTier: PlanTier): MidtransPaymentResponse {
        delay(250)
        val me = requireActiveProfile()
        require(targetTier in PlanTier.paidTiers) {
            "Paket pembayaran hanya tersedia untuk paket Member 50 Rb, 100 Rb, 200 Rb, atau VIP 500 Rb."
        }
        if (me.planEnum.rank >= targetTier.rank) {
            throw IllegalStateException("Paket aktif Anda saat ini sudah ${me.planEnum.title}.")
        }

        val orderId = "SAKINAH-${targetTier.dbValue.uppercase()}-${System.currentTimeMillis().toString().takeLast(6)}"
        val demoSnapUrl = "https://simulator.sandbox.midtrans.com/"
        val order = PaymentOrder(
            id = "ord-${UUID.randomUUID()}",
            orderId = orderId,
            userId = me.id,
            targetTier = targetTier.dbValue,
            amount = targetTier.priceRupiah,
            status = "pending",
            paymentType = "qris",
            snapToken = "demo-snap-token-$orderId",
            snapRedirectUrl = demoSnapUrl,
            createdAt = nowIso()
        )
        paymentOrders.getOrPut(me.id) { mutableListOf() }.add(0, order)

        return MidtransPaymentResponse(
            orderId = orderId,
            targetTier = targetTier.dbValue,
            amount = targetTier.priceRupiah,
            status = "pending",
            snapToken = order.snapToken,
            redirectUrl = demoSnapUrl
        )
    }

    override suspend fun fetchPaymentOrders(): List<PaymentOrder> {
        val me = requireActiveProfile()
        return paymentOrders[me.id].orEmpty().toList()
    }

    override suspend fun checkPaymentStatus(orderId: String?): Profile {
        delay(250)
        val me = requireActiveProfile()
        val orders = paymentOrders[me.id].orEmpty()
        val pendingIdx = if (!orderId.isNullOrBlank()) {
            orders.indexOfFirst { it.orderId == orderId && it.status == "pending" }
        } else {
            orders.indexOfFirst { it.status == "pending" }
        }

        if (pendingIdx >= 0) {
            val pending = orders[pendingIdx]
            val settled = pending.copy(status = "settlement", paymentType = "qris")
            paymentOrders[me.id]?.set(pendingIdx, settled)

            val targetPlan = PlanTier.fromDb(pending.targetTier)
            if (targetPlan.rank > me.planEnum.rank) {
                profiles[me.id] = me.copy(planTier = targetPlan.dbValue)
            }
        }
        return requireActiveProfile()
    }

    override suspend fun fetchAdminDashboard(): AdminDashboardData {
        val me = requireActiveProfile()
        if (!me.isSuperAdmin) {
            throw IllegalAccessException("Akses ditolak: akun Anda bukan Super Admin.")
        }

        val participants = profiles.values
            .filter { !it.isSuperAdmin }
            .sortedByDescending { it.createdAt }

        val reportItems = reports.map { r ->
            AdminReportItem(
                id = r.id,
                reporterId = r.reporterId,
                reporterName = profiles[r.reporterId]?.name ?: "Peserta",
                reportedId = r.reportedId,
                reportedName = profiles[r.reportedId]?.name ?: "Peserta",
                reason = r.reason,
                details = r.details,
                status = r.status,
                createdAt = r.createdAt
            )
        }

        val allPayments = paymentOrders.values
            .flatten()
            .sortedByDescending { it.createdAt }
            .map { order ->
                AdminPaymentItem(
                    order = order,
                    userName = profiles[order.userId]?.name ?: "Peserta",
                    userEmail = participantEmails[order.userId].orEmpty()
                )
            }

        val likePairs = likes.map { it.fromUserId to it.toUserId }.toSet()
        val mutualCount = likePairs.count { (a, b) -> a < b && (b to a) in likePairs }

        return AdminDashboardData(
            participants = participants,
            participantEmails = participantEmails.toMap(),
            reports = reportItems,
            payments = allPayments,
            totalMutualMatches = mutualCount
        )
    }

    override suspend fun adminUpdateParticipant(
        userId: String,
        isVerified: Boolean,
        planTier: PlanTier,
        isActive: Boolean,
        unblockChat: Boolean
    ): Profile {
        val me = requireActiveProfile()
        if (!me.isSuperAdmin) {
            throw IllegalAccessException("Akses ditolak: hanya Super Admin yang dapat mengelola akun peserta.")
        }
        val target = profiles[userId]
            ?: throw IllegalArgumentException("Peserta tidak ditemukan.")
        if (target.isSuperAdmin) {
            throw IllegalArgumentException("Akun Super Admin tidak dapat diubah dari daftar peserta.")
        }
        val updated = if (unblockChat) {
            target.copy(
                isVerified = isVerified,
                planTier = planTier.dbValue,
                isActive = isActive,
                isChatBlocked = false,
                chatWarningCount = 0,
                chatBlockedReason = ""
            )
        } else {
            target.copy(
                isVerified = isVerified,
                planTier = planTier.dbValue,
                isActive = isActive
            )
        }
        profiles[userId] = updated
        return updated
    }

    override suspend fun adminUpdateReportStatus(reportId: String, status: String) {
        val me = requireActiveProfile()
        if (!me.isSuperAdmin) {
            throw IllegalAccessException("Akses ditolak: hanya Super Admin yang dapat memperbarui laporan.")
        }
        val idx = reports.indexOfFirst { it.id == reportId }
        if (idx >= 0) {
            reports[idx] = reports[idx].copy(status = status)
        }
    }

    override suspend fun fetchNadzorInfo(partnerId: String): NadzorInfo {
        val me = requireActiveProfile()
        if (!isMutualMatch(me.id, partnerId)) {
            return NadzorInfo(partnerId = partnerId)
        }
        val partner = profiles[partnerId] ?: return NadzorInfo(partnerId = partnerId)
        val (ikhwanId, akhwatId) = if (me.genderEnum == Gender.IKHWAN) {
            me.id to partnerId
        } else {
            partnerId to me.id
        }
        val akhwatProfile = if (akhwatId == me.id) me else partner
        val stored = nadzorRequests[ikhwanId to akhwatId]
        val hasWali = akhwatProfile.waliWhatsapp.isNotBlank()
        val canReveal = (stored?.waliRequested == true) || (me.id == akhwatId)

        return NadzorInfo(
            partnerId = partnerId,
            waliRequested = stored?.waliRequested == true,
            hasWaliContact = hasWali,
            waliName = if (canReveal) akhwatProfile.waliName else "",
            waliWhatsapp = if (canReveal) akhwatProfile.waliWhatsapp else "",
            nadzorDay = stored?.nadzorDay.orEmpty(),
            nadzorDate = stored?.nadzorDate ?: 0,
            nadzorMonth = stored?.nadzorMonth.orEmpty(),
            nadzorYear = stored?.nadzorYear ?: 2026,
            nadzorTime = stored?.nadzorTime.orEmpty(),
            notes = stored?.notes.orEmpty(),
            updatedAt = stored?.updatedAt
        )
    }

    override suspend fun saveNadzorAndRequestWali(
        partnerId: String,
        input: NadzorScheduleInput
    ): NadzorInfo {
        delay(200)
        val me = requireActiveProfile()
        val partner = profiles[partnerId]
            ?: throw IllegalArgumentException("Profil calon pasangan tidak ditemukan.")
        if (!isMutualMatch(me.id, partnerId)) {
            throw IllegalStateException("Fitur hubungi wali & jadwal nadzor hanya terbuka untuk pasangan saling cocok.")
        }
        if (me.genderEnum != Gender.IKHWAN || partner.genderEnum != Gender.AKHWAT) {
            throw IllegalStateException("Permintaan kontak wali & jadwal nadzor diajukan oleh pihak Ikhwan kepada wali Akhwat.")
        }

        val key = me.id to partnerId
        val existing = nadzorRequests[key]
        val hasNewDate = input.date in 1..31
        val merged = NadzorInfo(
            partnerId = partnerId,
            waliRequested = true,
            hasWaliContact = partner.waliWhatsapp.isNotBlank(),
            waliName = partner.waliName,
            waliWhatsapp = partner.waliWhatsapp,
            nadzorDay = input.day.trim().ifBlank { existing?.nadzorDay.orEmpty() },
            nadzorDate = if (hasNewDate) input.date else (existing?.nadzorDate ?: 0),
            nadzorMonth = input.month.trim().ifBlank { existing?.nadzorMonth.orEmpty() },
            nadzorYear = if (hasNewDate) input.year else (existing?.nadzorYear ?: input.year),
            nadzorTime = input.time.trim().ifBlank { existing?.nadzorTime.orEmpty() },
            notes = input.notes.trim().ifBlank { existing?.notes.orEmpty() },
            updatedAt = nowIso()
        )
        nadzorRequests[key] = merged
        val nadzorBody = if (merged.hasSchedule) {
            "{{ACTOR}} mengajukan jadwal Nadzor (${merged.formattedSchedule()}) dan meminta kontak Wali."
        } else {
            "{{ACTOR}} menekan Hubungi Wali untuk melanjutkan proses ta'aruf."
        }
        pushActivityNotification(
            recipientId = partnerId,
            actorId = me.id,
            eventType = ActivityEventType.NADZOR_UPDATE,
            titleTemplate = if (merged.hasSchedule) "Jadwal Nadzor Diajukan" else "Permintaan Kontak Wali",
            bodyTemplate = nadzorBody
        )
        return merged
    }

    override suspend fun fetchPhotoRequests(): PhotoRequestsData {
        val me = requireActiveProfile()
        fun toItem(r: DemoPhotoRequest, peerId: String): PhotoRequestItem? {
            val peer = profiles[peerId] ?: return null
            if (isBlockedBetween(me.id, peerId)) return null
            return PhotoRequestItem(
                id = r.id,
                peerId = peerId,
                peerName = resolveDemoActorName(peerId, me.id),
                peerGender = peer.gender,
                peerAge = peer.age,
                peerCity = peer.city,
                status = r.status,
                createdAt = r.createdAt,
                updatedAt = r.updatedAt
            )
        }
        val incoming = photoRequests
            .filter { it.ownerId == me.id }
            .sortedWith(compareByDescending<DemoPhotoRequest> { it.status == "pending" }.thenByDescending { it.updatedAt })
            .mapNotNull { toItem(it, it.requesterId) }
        val outgoing = photoRequests
            .filter { it.requesterId == me.id }
            .sortedByDescending { it.updatedAt }
            .mapNotNull { toItem(it, it.ownerId) }
        return PhotoRequestsData(incoming = incoming, outgoing = outgoing)
    }

    override suspend fun requestPhotoAccess(ownerId: String) {
        delay(150)
        val me = requireActiveProfile()
        val owner = profiles[ownerId]
            ?: throw IllegalArgumentException("Calon pasangan tidak ditemukan.")
        if (owner.id == me.id || owner.genderEnum == me.genderEnum || owner.isSuperAdmin) {
            throw IllegalStateException("Permintaan izin hanya dapat diajukan kepada calon lawan jenis.")
        }
        if (isBlockedBetween(me.id, ownerId)) {
            throw IllegalStateException("Permintaan tidak dapat diproses.")
        }
        val existing = photoRequests.firstOrNull { it.requesterId == me.id && it.ownerId == ownerId }
        if (existing == null) {
            val now = nowIso()
            photoRequests.add(
                DemoPhotoRequest(
                    id = "photoreq-${UUID.randomUUID()}",
                    requesterId = me.id,
                    ownerId = ownerId,
                    status = "pending",
                    createdAt = now,
                    updatedAt = now
                )
            )
            pushActivityNotification(
                recipientId = ownerId,
                actorId = me.id,
                eventType = ActivityEventType.PHOTO_REQUEST,
                titleTemplate = "Permohonan Izin Foto & Nama",
                bodyTemplate = "{{ACTOR}} memohon izin untuk melihat foto dan nama asli Anda."
            )
        } else if (existing.status == "declined") {
            existing.status = "pending"
            existing.updatedAt = nowIso()
            pushActivityNotification(
                recipientId = ownerId,
                actorId = me.id,
                eventType = ActivityEventType.PHOTO_REQUEST,
                titleTemplate = "Permohonan Izin Foto & Nama",
                bodyTemplate = "{{ACTOR}} kembali memohon izin untuk melihat foto dan nama asli Anda."
            )
        }
    }

    override suspend fun respondPhotoRequest(requestId: String, approve: Boolean) {
        delay(150)
        val me = requireActiveProfile()
        val req = photoRequests.firstOrNull { it.id == requestId && it.ownerId == me.id }
            ?: throw IllegalArgumentException("Permintaan izin tidak ditemukan.")
        req.status = if (approve) "approved" else "declined"
        req.updatedAt = nowIso()
        pushActivityNotification(
            recipientId = req.requesterId,
            actorId = me.id,
            eventType = if (approve) ActivityEventType.PHOTO_APPROVED else ActivityEventType.PHOTO_DECLINED,
            titleTemplate = if (approve) "Izin Foto & Nama Disetujui" else "Permohonan Foto & Nama Belum Disetujui",
            bodyTemplate = if (approve) {
                "{{ACTOR}} mengizinkan Anda melihat foto dan nama aslinya."
            } else {
                "{{ACTOR}} belum berkenan membuka foto dan nama aslinya saat ini."
            }
        )
    }

    override suspend fun recordBiodataView(targetUserId: String) {
        val me = currentUserId?.let { profiles[it] } ?: return
        val target = profiles[targetUserId] ?: return
        if (me.id == target.id || me.isSuperAdmin || target.isSuperAdmin || me.genderEnum == target.genderEnum) return
        if (isBlockedBetween(me.id, target.id)) return
        pushActivityNotification(
            recipientId = target.id,
            actorId = me.id,
            eventType = ActivityEventType.BIODATA_VIEW,
            titleTemplate = "Biodata Anda Dilihat",
            bodyTemplate = "{{ACTOR}} baru saja melihat biodata ta'aruf Anda.",
            dedupeMinutes = 30
        )
    }

    override suspend fun fetchActivityNotifications(): List<ActivityNotificationItem> {
        val me = requireActiveProfile()
        return activityNotifications
            .filter { it.recipientId == me.id }
            .take(60)
            .map { n ->
                val actorLabel = resolveDemoActorName(n.actorId, me.id)
                val actorGender = n.actorId?.let { profiles[it]?.gender }.orEmpty()
                ActivityNotificationItem(
                    id = n.id,
                    eventType = n.eventType,
                    actorId = n.actorId,
                    actorName = actorLabel,
                    actorGender = actorGender,
                    title = n.titleTemplate.replace("{{ACTOR}}", actorLabel),
                    body = n.bodyTemplate.replace("{{ACTOR}}", actorLabel),
                    isRead = n.isRead,
                    createdAt = n.createdAt
                )
            }
    }

    override suspend fun markNotificationsRead(notificationId: String?) {
        val me = requireActiveProfile()
        activityNotifications.forEach { n ->
            if (n.recipientId == me.id && (notificationId.isNullOrBlank() || n.id == notificationId)) {
                n.isRead = true
            }
        }
    }
}
