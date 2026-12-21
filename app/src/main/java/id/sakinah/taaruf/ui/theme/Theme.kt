package id.sakinah.taaruf.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val SakinahColorScheme = lightColorScheme(
    primary = SakinahRose,
    onPrimary = Color.White,
    primaryContainer = SakinahRoseSoft,
    onPrimaryContainer = SakinahRoseDark,
    secondary = SakinahTeal,
    onSecondary = Color.White,
    secondaryContainer = SakinahTealSoft,
    onSecondaryContainer = SakinahTealDark,
    tertiary = SakinahTeal,
    onTertiary = Color.White,
    background = SakinahBackground,
    onBackground = SakinahTextPrimary,
    surface = SakinahSurface,
    onSurface = SakinahTextPrimary,
    surfaceVariant = SakinahSurfaceVariant,
    onSurfaceVariant = SakinahTextSecondary,
    outline = SakinahRoseBorder,
    outlineVariant = Color(0xFFF6E4EA),
    error = DangerRed,
    onError = Color.White,
    errorContainer = DangerRedSoft,
    onErrorContainer = DangerRed
)

val SakinahShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SakinahTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SakinahColorScheme,
        typography = SakinahTypography,
        shapes = SakinahShapes,
        content = content
    )
}
