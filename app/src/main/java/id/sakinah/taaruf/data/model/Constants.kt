package id.sakinah.taaruf.data.model

object SakinahConstants {
    const val ALL_CITIES_OPTION = "Semua Kota"
    const val MIN_AGE = 15
    const val MAX_AGE = 60
    const val MAX_CHAT_WARNINGS = 3
    const val ADMIN_CONTACT_EMAIL = "reeennnooo@gmail.com"

    /**
     * 47 kota besar di Indonesia secara alfabetis (Ambon hingga Yogyakarta).
     */
    val INDONESIA_CITIES: List<String> = listOf(
        "Ambon",
        "Balikpapan",
        "Banda Aceh",
        "Bandar Lampung",
        "Bandung",
        "Banjarmasin",
        "Batam",
        "Bekasi",
        "Bengkulu",
        "Bogor",
        "Bukittinggi",
        "Cimahi",
        "Cirebon",
        "Denpasar",
        "Depok",
        "Gorontalo",
        "Jakarta",
        "Jambi",
        "Jayapura",
        "Kediri",
        "Kendari",
        "Kupang",
        "Madiun",
        "Magelang",
        "Makassar",
        "Malang",
        "Manado",
        "Mataram",
        "Medan",
        "Padang",
        "Palangkaraya",
        "Palembang",
        "Palu",
        "Pangkalpinang",
        "Pekanbaru",
        "Pontianak",
        "Purwokerto",
        "Samarinda",
        "Semarang",
        "Serang",
        "Solo (Surakarta)",
        "Sorong",
        "Surabaya",
        "Tangerang",
        "Tasikmalaya",
        "Ternate",
        "Yogyakarta"
    )

    val FILTER_CITIES: List<String> = listOf(ALL_CITIES_OPTION) + INDONESIA_CITIES

    // Pilihan Bagian 1: Ciri Fisik & Karakter Diri
    val BENTUK_BADAN_OPTIONS = listOf("Kurus", "Sedang", "Gemuk")
    val PANJANG_RAMBUT_OPTIONS = listOf("Pendek", "Sedang", "Panjang")
    val JENIS_RAMBUT_OPTIONS = listOf("Lurus", "Ikal", "Keriting")
    val WARNA_KULIT_OPTIONS = listOf("Putih", "Kuning", "Sawo Matang", "Coklat", "Hitam")
    val KONDISI_EMOSIONAL_OPTIONS = listOf("Penyabar", "Biasa", "Pemarah")
    val KEADAAN_SEMANGAT_OPTIONS = listOf("Aktif", "Sedang", "Malas")
    val KEADAAN_KOMUNIKASI_OPTIONS = listOf(
        "Banyak Ngobrol",
        "Suka Ngobrol",
        "Sesekali",
        "Pendiam"
    )

    // Pilihan Bagian 2: Detail Al-Qur'an Terstruktur
    val QURAN_KEMAMPUAN_BACA_OPTIONS = listOf("Baik", "Sedang", "Kurang")
    val QURAN_HAFALAN_OPTIONS = listOf(
        "Belum ada",
        "Juz 30",
        "1–3 Juz",
        "4–10 Juz",
        "11–20 Juz",
        "21–29 Juz",
        "30 Juz"
    )
    val QURAN_TILAWAH_OPTIONS = listOf(
        "Belum rutin",
        "< 1 halaman/hari",
        "1–4 halaman/hari",
        "½ Juz/hari",
        "1 Juz/hari",
        "> 1 Juz/hari"
    )

    // Pilihan Bagian 4: Pandangan Monogami/Poligami
    val MONOGAMI_POLIGAMI_OPTIONS = listOf(
        "Mengutamakan monogami",
        "Terbuka berdiskusi sesuai syariat & kesiapan",
        "Belum memutuskan, ingin bermusyawarah dengan keluarga"
    )

    // 6 Tahap Ta'aruf pada Catatan Pribadi
    val TAARUF_STAGES = listOf(
        "Perkenalan",
        "Tukar CV",
        "Musyawarah Keluarga",
        "Nadzor",
        "Khitbah",
        "Siap Akad"
    )

    // Alasan Pelaporan Moderasi
    val REPORT_REASONS = listOf(
        "Identitas atau data profil diduga palsu",
        "Ucapan atau perilaku tidak sopan / melanggar adab ta'aruf",
        "Terindikasi penipuan atau meminta uang",
        "Mempromosikan spam atau tautan mencurigakan",
        "Foto atau konten tidak pantas",
        "Alasan keamanan lainnya"
    )

    // Saran Minat Umum
    val SUGGESTED_INTERESTS = listOf(
        "Kajian Islam",
        "Tahsin & Tahfidz",
        "Membaca Buku",
        "Memasak",
        "Kuliner Halal",
        "Olahraga Sunnah",
        "Kewirausahaan",
        "Pendidikan Anak",
        "Kegiatan Sosial",
        "Desain & Seni",
        "Teknologi",
        "Traveling Syar'i"
    )

    // Pilihan Jadwal Nadzor (Hari, Tanggal, Bulan, Tahun, Jam)
    val NADZOR_DAYS = listOf(
        "Senin",
        "Selasa",
        "Rabu",
        "Kamis",
        "Jumat",
        "Sabtu",
        "Ahad"
    )

    val NADZOR_DATES: List<Int> = (1..31).toList()

    val NADZOR_MONTHS = listOf(
        "Januari",
        "Februari",
        "Maret",
        "April",
        "Mei",
        "Juni",
        "Juli",
        "Agustus",
        "September",
        "Oktober",
        "November",
        "Desember"
    )

    val NADZOR_YEARS = listOf(2026, 2027, 2028)

    val NADZOR_TIMES = listOf(
        "08:00 WIB",
        "09:00 WIB",
        "10:00 WIB",
        "11:00 WIB",
        "13:00 WIB",
        "14:00 WIB",
        "15:00 WIB",
        "16:00 WIB",
        "17:00 WIB",
        "19:00 WIB",
        "20:00 WIB",
        "21:00 WIB"
    )

    const val DIRECT_APK_DOWNLOAD_URL =
        "https://github.com/reeennnooo/Taaruf-Sakinah/releases/latest/download/Sakinah-latest.apk"

    const val WA_SHARE_TARGET_GROUPS = 5
    const val WA_SHARE_BONUS_LIKES = 2

    const val PLAY_STORE_URL =
        "https://play.google.com/store/apps/details?id=id.sakinah.taaruf"

    fun buildWhatsAppShareAdText(downloadUrl: String = DIRECT_APK_DOWNLOAD_URL): String = buildString {
        val isPlayStore = downloadUrl.contains("play.google.com", ignoreCase = true)
        appendLine("Assalamu'alaikum warahmatullahi wabarakatuh \uD83C\uDF3F")
        appendLine()
        appendLine("Sedang berikhtiar mencari pasangan hidup dengan cara yang syar'i, aman, dan terjaga adabnya?")
        appendLine("Yuk bergabung di *Aplikasi Ta'aruf Islami Sakinah*!")
        appendLine()
        appendLine("\u2728 Fitur unggulan Sakinah:")
        appendLine("\u2022 Biodata ta'aruf mendalam & privasi terjaga")
        appendLine("\u2022 Foto & nama calon dilindungi (izin khusus pemilik)")
        appendLine("\u2022 Obrolan terawasi & langsung terhubung dengan Wali untuk Nadzor")
        appendLine()
        if (isPlayStore) {
            appendLine("\uD83D\uDCF2 Unduh aplikasi Sakinah di Google Play Store:")
        } else {
            appendLine("\uD83D\uDCF2 Unduh langsung aplikasi Sakinah (APK resmi) di sini:")
        }
        appendLine(downloadUrl)
        appendLine()
        append("Semoga Allah memudahkan ikhtiar kita menuju keluarga sakinah, mawaddah, warahmah. Aamiin \uD83E\uDD32")
    }
}
