package id.sakinah.taaruf.domain

import id.sakinah.taaruf.data.model.Profile
import kotlin.math.abs
import kotlin.math.min

/**
 * Menghitung persentase kecocokan (50%–99%) berdasarkan kesamaan kota domisili,
 * kedekatan usia, dan irisan minat antara pengguna aktif dan calon peserta.
 */
object CompatibilityCalculator {

    fun calculateScore(me: Profile, candidate: Profile): Int {
        // 1. Skor Kota (bobot 30 poin)
        val cityScore = when {
            me.city.equals(candidate.city, ignoreCase = true) -> 30
            sameRegion(me.city, candidate.city) -> 18
            else -> 10
        }

        // 2. Skor Kedekatan Usia (bobot 35 poin)
        val ageDiff = abs(me.age - candidate.age)
        val ageScore = when {
            ageDiff <= 2 -> 35
            ageDiff <= 5 -> 30
            ageDiff <= 8 -> 23
            ageDiff <= 12 -> 16
            else -> 10
        }

        // 3. Skor Minat Bersama (bobot 35 poin)
        val myInterests = me.interests.map { it.trim().lowercase() }.filter { it.isNotEmpty() }.toSet()
        val theirInterests = candidate.interests.map { it.trim().lowercase() }.filter { it.isNotEmpty() }.toSet()
        val interestScore = if (myInterests.isEmpty() || theirInterests.isEmpty()) {
            18
        } else {
            val shared = myInterests.intersect(theirInterests).size
            val denom = min(myInterests.size, theirInterests.size).coerceAtLeast(1)
            val ratio = shared.toFloat() / denom.toFloat()
            (12 + (ratio * 23)).toInt()
        }

        return (cityScore + ageScore + interestScore).coerceIn(50, 99)
    }

    private fun sameRegion(cityA: String, cityB: String): Boolean {
        val jabodetabek = setOf("jakarta", "bogor", "depok", "tangerang", "bekasi")
        val jabar = setOf("bandung", "cimahi", "cirebon", "tasikmalaya")
        val jatengDiy = setOf("semarang", "solo (surakarta)", "yogyakarta", "magelang", "purwokerto")
        val jatim = setOf("surabaya", "malang", "kediri", "madiun")
        val sumatra = setOf(
            "banda aceh", "medan", "padang", "bukittinggi", "pekanbaru",
            "batam", "jambi", "palembang", "bengkulu", "bandar lampung", "pangkalpinang"
        )
        val kalimantan = setOf("pontianak", "palangkaraya", "banjarmasin", "balikpapan", "samarinda")
        val sulawesi = setOf("makassar", "manado", "palu", "kendari", "gorontalo")

        val a = cityA.trim().lowercase()
        val b = cityB.trim().lowercase()
        val clusters = listOf(jabodetabek, jabar, jatengDiy, jatim, sumatra, kalimantan, sulawesi)
        return clusters.any { a in it && b in it }
    }
}
