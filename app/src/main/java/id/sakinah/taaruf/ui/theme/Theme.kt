package id.sakinah.taaruf.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private fun buildSakinahColorScheme(floral: SakinahFloralTheme) = lightColorScheme(
    primary = floral.primary,
    onPrimary = Color.White,
    primaryContainer = floral.primarySoft,
    onPrimaryContainer = floral.primaryDark,
    secondary = floral.secondary,
    onSecondary = Color.White,
    secondaryContainer = floral.secondarySoft,
    onSecondaryContainer = SakinahTealDark,
    tertiary = floral.stamenGold,
    onTertiary = Color.White,
    background = floral.bgMid,
    onBackground = SakinahTextPrimary,
    surface = SakinahSurface,
    onSurface = SakinahTextPrimary,
    surfaceVariant = floral.primarySoft.copy(alpha = 0.55f),
    onSurfaceVariant = SakinahTextSecondary,
    outline = floral.border,
    outlineVariant = floral.primarySoft,
    error = DangerRed,
    onError = Color.White,
    errorContainer = DangerRedSoft,
    onErrorContainer = DangerRed
)

val SakinahShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SakinahTheme(
    floralTheme: SakinahFloralTheme = SakinahFloralTheme.MAWAR_SAKINAH,
    onSelectFloralTheme: (SakinahFloralTheme) -> Unit = {},
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(
        LocalFloralTheme provides floralTheme,
        LocalOnSelectFloralTheme provides onSelectFloralTheme
    ) {
        MaterialTheme(
            colorScheme = buildSakinahColorScheme(floralTheme),
            typography = SakinahTypography,
            shapes = SakinahShapes,
            content = content
        )
    }
}
