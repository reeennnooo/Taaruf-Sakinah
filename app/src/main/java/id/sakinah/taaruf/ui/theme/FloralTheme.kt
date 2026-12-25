package id.sakinah.taaruf.ui.theme

import android.content.Context
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Ragam gaya ornamen bunga yang digambar di latar, kartu, dan banner.
 */
enum class FloralPatternStyle(val label: String) {
    ROSE_GARDEN("Taman Mawar"),
    LOTUS_MIST("Teratai & Embun"),
    GOLDEN_VINE("Sulur Emas"),
    STARLIGHT_JASMINE("Melati & Bintang")
}

/**
 * 10 pilihan warna & jenis tema bunga Sakinah — setiap tema menghadirkan gradasi,
 * palet warna, serta gaya ornamen bunga berbeda di seluruh layar & kartu.
 */
enum class SakinahFloralTheme(
    val id: String,
    val title: String,
    val subtitle: String,
    val patternStyle: FloralPatternStyle,
    val primary: Color,
    val primaryGlow: Color,
    val primaryDark: Color,
    val primarySoft: Color,
    val border: Color,
    val secondary: Color,
    val secondarySoft: Color,
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val petalOuter: Color,
    val petalInner: Color,
    val stamenGold: Color,
    val leafColor: Color,
    val topBarContainer: Color,
    val navBarContainer: Color
) {
    MAWAR_SAKINAH(
        id = "mawar_sakinah",
        title = "Mawar Sakinah",
        subtitle = "Mawar merah muda lembut, daun sage & aksen emas",
        patternStyle = FloralPatternStyle.ROSE_GARDEN,
        primary = Color(0xFFD91E6E),
        primaryGlow = Color(0xFFFB7185),
        primaryDark = Color(0xFF881349),
        primarySoft = Color(0xFFFDEBF3),
        border = Color(0xFFF2CFE0),
        secondary = Color(0xFF0D7A6F),
        secondarySoft = Color(0xFFDEF7F4),
        bgTop = Color(0xFFFFF0F6),
        bgMid = Color(0xFFFFFBF8),
        bgBottom = Color(0xFFEDF9F5),
        petalOuter = Color(0xFFEC4899),
        petalInner = Color(0xFFFBCFE8),
        stamenGold = Color(0xFFE5A93C),
        leafColor = Color(0xFF2E8B78),
        topBarContainer = Color(0xFFFFF7FA),
        navBarContainer = Color(0xFFFFF8FB)
    ),
    MELATI_ZAMRUD(
        id = "melati_zamrud",
        title = "Melati Zamrud",
        subtitle = "Bunga melati gading & hijau zamrud Islami yang sejuk",
        patternStyle = FloralPatternStyle.ROSE_GARDEN,
        primary = Color(0xFF0D7A6F),
        primaryGlow = Color(0xFF2DD4BF),
        primaryDark = Color(0xFF084C45),
        primarySoft = Color(0xFFDDF7F3),
        border = Color(0xFFBBE7DF),
        secondary = Color(0xFFB45309),
        secondarySoft = Color(0xFFFEF3C7),
        bgTop = Color(0xFFECFBF7),
        bgMid = Color(0xFFFFFDF8),
        bgBottom = Color(0xFFF3FBF2),
        petalOuter = Color(0xFF14B8A6),
        petalInner = Color(0xFFCCFBF1),
        stamenGold = Color(0xFFD99B26),
        leafColor = Color(0xFF15803D),
        topBarContainer = Color(0xFFF4FCF9),
        navBarContainer = Color(0xFFF5FCF9)
    ),
    ANGGREK_UNGU(
        id = "anggrek_ungu",
        title = "Anggrek Ungu",
        subtitle = "Kelopak anggrek lavender elegan & nuansa mutiara",
        patternStyle = FloralPatternStyle.STARLIGHT_JASMINE,
        primary = Color(0xFF8B2FC9),
        primaryGlow = Color(0xFFC084FC),
        primaryDark = Color(0xFF581C87),
        primarySoft = Color(0xFFF3E8FF),
        border = Color(0xFFE4CCF9),
        secondary = Color(0xFF0D7A6F),
        secondarySoft = Color(0xFFDEF7F4),
        bgTop = Color(0xFFF6EEFF),
        bgMid = Color(0xFFFFFCFF),
        bgBottom = Color(0xFFF1F5FF),
        petalOuter = Color(0xFFA855F7),
        petalInner = Color(0xFFE9D5FF),
        stamenGold = Color(0xFFE0A73A),
        leafColor = Color(0xFF2D8A76),
        topBarContainer = Color(0xFFFAF5FF),
        navBarContainer = Color(0xFFFAF6FF)
    ),
    SAKURA_SENJA(
        id = "sakura_senja",
        title = "Sakura Senja",
        subtitle = "Kelopak sakura persik hangat & cahaya emas senja",
        patternStyle = FloralPatternStyle.ROSE_GARDEN,
        primary = Color(0xFFD94662),
        primaryGlow = Color(0xFFFB923C),
        primaryDark = Color(0xFF8C1D38),
        primarySoft = Color(0xFFFFEDE8),
        border = Color(0xFFF8D2C6),
        secondary = Color(0xFF0D7A6F),
        secondarySoft = Color(0xFFDEF7F4),
        bgTop = Color(0xFFFFF2EC),
        bgMid = Color(0xFFFFFBF5),
        bgBottom = Color(0xFFFFF0F6),
        petalOuter = Color(0xFFF97373),
        petalInner = Color(0xFFFDE68A),
        stamenGold = Color(0xFFD97706),
        leafColor = Color(0xFF2E8B78),
        topBarContainer = Color(0xFFFFF8F5),
        navBarContainer = Color(0xFFFFF8F6)
    ),
    BIRU_TERATAI(
        id = "biru_teratai",
        title = "Biru Safir & Teratai",
        subtitle = "Bunga teratai biru langit yang tenang, bersih & anggun",
        patternStyle = FloralPatternStyle.LOTUS_MIST,
        primary = Color(0xFF1D4ED8),
        primaryGlow = Color(0xFF60A5FA),
        primaryDark = Color(0xFF1E3A8A),
        primarySoft = Color(0xFFE8F1FF),
        border = Color(0xFFC7DCFE),
        secondary = Color(0xFF0D7A6F),
        secondarySoft = Color(0xFFDEF7F4),
        bgTop = Color(0xFFEEF5FF),
        bgMid = Color(0xFFFAFCFF),
        bgBottom = Color(0xFFEDF9FB),
        petalOuter = Color(0xFF3B82F6),
        petalInner = Color(0xFFDBEAFE),
        stamenGold = Color(0xFFEAB308),
        leafColor = Color(0xFF0E7490),
        topBarContainer = Color(0xFFF5F9FF),
        navBarContainer = Color(0xFFF5F9FF)
    ),
    TOSKA_SAMUDRA(
        id = "toska_samudra",
        title = "Toska Samudra",
        subtitle = "Teratai biru-toska segar berpadu kilau perak & emas",
        patternStyle = FloralPatternStyle.LOTUS_MIST,
        primary = Color(0xFF0891B2),
        primaryGlow = Color(0xFF38BDF8),
        primaryDark = Color(0xFF155E75),
        primarySoft = Color(0xFFE0F7FA),
        border = Color(0xFFB5E8F2),
        secondary = Color(0xFFD91E6E),
        secondarySoft = Color(0xFFFDEBF3),
        bgTop = Color(0xFFECFAFD),
        bgMid = Color(0xFFFBFEFF),
        bgBottom = Color(0xFFEDF8F5),
        petalOuter = Color(0xFF06B6D4),
        petalInner = Color(0xFFCFFAFE),
        stamenGold = Color(0xFFE5A93C),
        leafColor = Color(0xFF0F766E),
        topBarContainer = Color(0xFFF2FCFE),
        navBarContainer = Color(0xFFF2FCFE)
    ),
    MATAHARI_EMAS(
        id = "matahari_emas",
        title = "Matahari Keemasan",
        subtitle = "Sulur bunga keemasan, madu hangat & daun zaitun",
        patternStyle = FloralPatternStyle.GOLDEN_VINE,
        primary = Color(0xFFB45309),
        primaryGlow = Color(0xFFF59E0B),
        primaryDark = Color(0xFF78350F),
        primarySoft = Color(0xFFFEF3C7),
        border = Color(0xFFF6D992),
        secondary = Color(0xFF15803D),
        secondarySoft = Color(0xFFDCFCE7),
        bgTop = Color(0xFFFFF8E6),
        bgMid = Color(0xFFFFFDF7),
        bgBottom = Color(0xFFF4F9EC),
        petalOuter = Color(0xFFF59E0B),
        petalInner = Color(0xFFFEF08A),
        stamenGold = Color(0xFFB45309),
        leafColor = Color(0xFF4D7C0F),
        topBarContainer = Color(0xFFFFFBF0),
        navBarContainer = Color(0xFFFFFBF0)
    ),
    MOKA_MELATI(
        id = "moka_melati",
        title = "Moka & Melati Klasik",
        subtitle = "Sulur melati krem lembut dengan sentuhan moka hangat",
        patternStyle = FloralPatternStyle.GOLDEN_VINE,
        primary = Color(0xFF9A4E38),
        primaryGlow = Color(0xFFD98A6C),
        primaryDark = Color(0xFF5C2B1E),
        primarySoft = Color(0xFFFBECE6),
        border = Color(0xFFEED2C7),
        secondary = Color(0xFF0D7A6F),
        secondarySoft = Color(0xFFDEF7F4),
        bgTop = Color(0xFFFDF3EE),
        bgMid = Color(0xFFFFFBF8),
        bgBottom = Color(0xFFF7F2EC),
        petalOuter = Color(0xFFC97B63),
        petalInner = Color(0xFFF5DDD3),
        stamenGold = Color(0xFFD49A3A),
        leafColor = Color(0xFF4F7942),
        topBarContainer = Color(0xFFFEF8F5),
        navBarContainer = Color(0xFFFEF8F5)
    ),
    DELIMA_MARUN(
        id = "delima_marun",
        title = "Delima Merah Marun",
        subtitle = "Mawar marun mewah, kelopak beludru & aksen sampanye",
        patternStyle = FloralPatternStyle.ROSE_GARDEN,
        primary = Color(0xFF9F1239),
        primaryGlow = Color(0xFFE11D48),
        primaryDark = Color(0xFF6B0B27),
        primarySoft = Color(0xFFFEEBEF),
        border = Color(0xFFF4C6D2),
        secondary = Color(0xFFB45309),
        secondarySoft = Color(0xFFFEF3C7),
        bgTop = Color(0xFFFFEFF3),
        bgMid = Color(0xFFFFFBF9),
        bgBottom = Color(0xFFFCF3EE),
        petalOuter = Color(0xFFBE123C),
        petalInner = Color(0xFFFECDD3),
        stamenGold = Color(0xFFD99B26),
        leafColor = Color(0xFF1E6B52),
        topBarContainer = Color(0xFFFFF6F8),
        navBarContainer = Color(0xFFFFF6F8)
    ),
    MALAM_LAVENDER(
        id = "malam_lavender",
        title = "Indigo & Melati Bintang",
        subtitle = "Melati malam indigo lembut bertabur kilau bintang emas",
        patternStyle = FloralPatternStyle.STARLIGHT_JASMINE,
        primary = Color(0xFF4338CA),
        primaryGlow = Color(0xFF818CF8),
        primaryDark = Color(0xFF312E81),
        primarySoft = Color(0xFFEEF2FF),
        border = Color(0xFFD1D7FE),
        secondary = Color(0xFFDB2777),
        secondarySoft = Color(0xFFFCE7F3),
        bgTop = Color(0xFFF1F2FF),
        bgMid = Color(0xFFFCFCFF),
        bgBottom = Color(0xFFF6EEFF),
        petalOuter = Color(0xFF6366F1),
        petalInner = Color(0xFFE0E7FF),
        stamenGold = Color(0xFFEAB308),
        leafColor = Color(0xFF0D9488),
        topBarContainer = Color(0xFFF6F7FF),
        navBarContainer = Color(0xFFF6F7FF)
    );

    val heroGradient: List<Color>
        get() = listOf(primaryDark, primary, primaryGlow)

    companion object {
        fun fromId(id: String?): SakinahFloralTheme =
            entries.firstOrNull { it.id == id } ?: MAWAR_SAKINAH
    }
}

object FloralThemePreferences {
    private const val PREFS_NAME = "sakinah_floral_theme_prefs"
    private const val KEY_THEME_ID = "selected_floral_theme_id"

    fun load(context: Context): SakinahFloralTheme {
        val id = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_THEME_ID, null)
        return SakinahFloralTheme.fromId(id)
    }

    fun save(context: Context, theme: SakinahFloralTheme) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_THEME_ID, theme.id)
            .apply()
    }
}

val LocalFloralTheme = staticCompositionLocalOf { SakinahFloralTheme.MAWAR_SAKINAH }
val LocalOnSelectFloralTheme = staticCompositionLocalOf<(SakinahFloralTheme) -> Unit> { {} }
