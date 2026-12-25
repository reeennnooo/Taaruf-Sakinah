package id.sakinah.taaruf.ui.theme

import android.content.Context
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Pilihan tema bunga Sakinah — setiap tema menghadirkan gradasi lembut dan
 * ornamen bunga-bunga di seluruh layar, kartu, header, dan obrolan.
 */
enum class SakinahFloralTheme(
    val id: String,
    val title: String,
    val subtitle: String,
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
