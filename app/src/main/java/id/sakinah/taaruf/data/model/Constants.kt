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
}
