package id.sakinah.taaruf.domain

import id.sakinah.taaruf.data.model.Profile

/**
 * Merangkum seluruh 4 bagian biodata peserta menjadi format teks CV Ta'aruf yang rapi
 * dan sopan untuk disalin, dibagikan ke wali/keluarga, atau disimpan sebagai berkas `.txt`.
 */
object CvFormatter {

    fun formatTaarufCv(profile: Profile): String {
        fun v(value: String): String = value.trim().ifEmpty { "-" }

        return buildString {
            appendLine("════════════════════════════════════════")
            appendLine("         CV TA'ARUF — SAKINAH")
            appendLine("════════════════════════════════════════")
            appendLine()
            appendLine("RINGKASAN DIRI")
            appendLine("• Nama              : ${v(profile.name)}")
            appendLine("• Jenis Kelamin     : ${profile.genderEnum.label}")
            appendLine("• Usia              : ${profile.age} tahun")
            appendLine("• Kota Domisili     : ${v(profile.city)}")
            appendLine("• Profesi           : ${v(profile.job)}")
            appendLine("• Status Verifikasi : ${if (profile.isVerified) "Terverifikasi" else "Belum Terverifikasi"}")
            appendLine("• Minat & Hobi      : ${if (profile.interests.isEmpty()) "-" else profile.interests.joinToString(", ")}")
            appendLine("• Tentang Diri      : ${v(profile.bio)}")
            appendLine()
            appendLine("1. CIRI FISIK & KARAKTER DIRI")
            appendLine("• Tinggi Badan      : ${if (profile.ciriKarakter.tinggiCm.isBlank()) "-" else "${profile.ciriKarakter.tinggiCm} cm"}")
            appendLine("• Berat Badan       : ${if (profile.ciriKarakter.beratKg.isBlank()) "-" else "${profile.ciriKarakter.beratKg} kg"}")
            appendLine("• Bentuk Badan      : ${v(profile.ciriKarakter.bentukBadan)}")
            appendLine("• Panjang Rambut    : ${v(profile.ciriKarakter.panjangRambut)}")
            appendLine("• Jenis Rambut      : ${v(profile.ciriKarakter.jenisRambut)}")
            appendLine("• Warna Kulit       : ${v(profile.ciriKarakter.warnaKulit)}")
            appendLine("• Kondisi Emosional : ${v(profile.ciriKarakter.kondisiEmosional)}")
            appendLine("• Keadaan Semangat  : ${v(profile.ciriKarakter.keadaanSemangat)}")
            appendLine("• Gaya Komunikasi   : ${v(profile.ciriKarakter.keadaanKomunikasi)}")
            appendLine()
            appendLine("2. BIODATA MENDALAM & DETAIL AL-QUR'AN")
            appendLine("• Agama & Ibadah")
            appendLine("  ${v(profile.biodata.agamaIbadah)}")
            appendLine("• Kemampuan Baca Al-Qur'an    : ${v(profile.quranDetail.kemampuanBaca)}")
            appendLine("• Hafalan Pernah Disetorkan   : ${v(profile.quranDetail.hafalanDisetorkan)}")
            appendLine("• Hafalan Dimurojaah Rutin    : ${v(profile.quranDetail.hafalanMurojaah)}")
            appendLine("• Tilawah Rutin Harian        : ${v(profile.quranDetail.tilawahHarian)}")
            appendLine("• Catatan Al-Qur'an           : ${v(profile.quranDetail.catatan)}")
            appendLine("• Ilmu Pengetahuan & Pendidikan")
            appendLine("  ${v(profile.biodata.pendidikan)}")
            appendLine("• Amal Saleh & Kegiatan Sosial")
            appendLine("  ${v(profile.biodata.amalSosial)}")
            appendLine("• Rencana Masa Depan, Target & Tujuan")
            appendLine("  ${v(profile.biodata.rencanaMasaDepan)}")
            appendLine()
            appendLine("3. TANYA-JAWAB PEMAHAMAN AGAMA")
            appendLine("• Prinsip Aqidah")
            appendLine("  ${v(profile.qaAgama.prinsipAqidah)}")
            appendLine("• Amalan Ibadah Wajib & Sunnah")
            appendLine("  ${v(profile.qaAgama.amalanIbadah)}")
            appendLine("• Manhaj & Pendekatan Agama")
            appendLine("  ${v(profile.qaAgama.manhajPendekatan)}")
            appendLine("• Ustadz yang Difavoritkan")
            appendLine("  ${v(profile.qaAgama.ustadzFavorit)}")
            appendLine("• Kajian Rutin yang Diikuti")
            appendLine("  ${v(profile.qaAgama.kajianRutin)}")
            appendLine("• Ulama Besar Zaman Ini yang Dijadikan Rujukan")
            appendLine("  ${v(profile.qaAgama.ulamaRujukan)}")
            appendLine()
            appendLine("4. TARGET & RENCANA MENIKAH")
            appendLine("• Target Waktu Menikah        : ${v(profile.qaNikah.targetWaktuMenikah)}")
            appendLine("• Gambaran Pasangan Diinginkan: ${v(profile.qaNikah.gambaranPasangan)}")
            appendLine("• Kriteria Utama Calon        : ${v(profile.qaNikah.kriteriaUtama)}")
            appendLine("• Pandangan Monogami/Poligami : ${v(profile.qaNikah.pandanganMonogamiPoligami)}")
            appendLine("• Rencana Nafkah & Keuangan   : ${v(profile.qaNikah.rencanaNafkahKeuangan)}")
            appendLine("• Rencana Tempat Tinggal      : ${v(profile.qaNikah.rencanaTempatTinggal)}")
            appendLine("• Rencana Peran & Pendidikan Anak")
            appendLine("  ${v(profile.qaNikah.rencanaPeranPendidikanAnak)}")
            appendLine()
            appendLine("────────────────────────────────────────")
            appendLine("Disusun melalui Aplikasi Sakinah (Ta'aruf Islami)")
            appendLine("Mohon menjaga amanah dan privasi data ini.")
        }
    }

    fun suggestedFileName(profile: Profile): String {
        val safeName = profile.name
            .trim()
            .replace(Regex("[^A-Za-z0-9]+"), "_")
            .trim('_')
            .ifEmpty { "Peserta" }
        return "CV_Taaruf_${safeName}.txt"
    }
}
