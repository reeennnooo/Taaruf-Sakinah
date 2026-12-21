package id.sakinah.taaruf

import id.sakinah.taaruf.data.model.BiodataMendalam
import id.sakinah.taaruf.data.model.CiriKarakter
import id.sakinah.taaruf.data.model.PlanTier
import id.sakinah.taaruf.data.model.Profile
import id.sakinah.taaruf.data.model.QaAgama
import id.sakinah.taaruf.data.model.QaNikah
import id.sakinah.taaruf.data.model.QuranDetail
import id.sakinah.taaruf.data.model.SakinahConstants
import id.sakinah.taaruf.domain.ActivityStatusFormatter
import id.sakinah.taaruf.domain.CompatibilityCalculator
import id.sakinah.taaruf.domain.CvFormatter
import kotlinx.datetime.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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
    fun profilePrivacy_hidesFullNameUntilMutualMatch() {
        val profile = Profile(
            id = "u1",
            name = "Hafshah Maulida",
            gender = "akhwat",
            age = 26,
            city = "Yogyakarta",
            hideFullNameUntilMatch = true
        )
        assertEquals("H. M.", profile.displayName(isMutualMatch = false))
        assertEquals("Hafshah Maulida", profile.displayName(isMutualMatch = true))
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
        assertEquals(0, PlanTier.FREE.priceRupiah)
        assertEquals(2, PlanTier.FREE.maxLikes)
        assertEquals(2, PlanTier.FREE.maxMessagesPerMatch)

        assertEquals(200_000, PlanTier.MEMBER.priceRupiah)
        assertEquals(5, PlanTier.MEMBER.maxLikes)
        assertEquals(10, PlanTier.MEMBER.maxMessagesPerMatch)

        assertEquals(500_000, PlanTier.VIP.priceRupiah)
        assertNull(PlanTier.VIP.maxLikes)
        assertNull(PlanTier.VIP.maxMessagesPerMatch)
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
}
