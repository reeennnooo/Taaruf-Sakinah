package id.sakinah.taaruf.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import id.sakinah.taaruf.ui.theme.LocalFloralTheme
import id.sakinah.taaruf.ui.theme.SakinahFloralTheme
import id.sakinah.taaruf.ui.theme.SakinahSurface
import id.sakinah.taaruf.ui.theme.SakinahTextPrimary
import id.sakinah.taaruf.ui.theme.SakinahTextSecondary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Menggambar satu kuntum bunga kelopak lembut (mawar/sakura/melati) berlapis
 * dengan benang sari emas di tengahnya.
 */
private fun DrawScope.drawBlossom(
    center: Offset,
    radius: Float,
    petalCount: Int = 5,
    outerColor: Color,
    innerColor: Color,
    stamenColor: Color,
    rotationDeg: Float = 0f
) {
    val stepDeg = 360f / petalCount
    // Lapisan kelopak luar
    for (i in 0 until petalCount) {
        val angle = rotationDeg + i * stepDeg
        rotate(degrees = angle, pivot = center) {
            val petal = Path().apply {
                moveTo(center.x, center.y)
                cubicTo(
                    center.x - radius * 0.44f, center.y - radius * 0.32f,
                    center.x - radius * 0.40f, center.y - radius * 0.96f,
                    center.x, center.y - radius
                )
                cubicTo(
                    center.x + radius * 0.40f, center.y - radius * 0.96f,
                    center.x + radius * 0.44f, center.y - radius * 0.32f,
                    center.x, center.y
                )
                close()
            }
            drawPath(path = petal, color = outerColor)
        }
    }

    // Lapisan kelopak dalam yang lebih cerah & sedikit diputar
    val innerRadius = radius * 0.62f
    for (i in 0 until petalCount) {
        val angle = rotationDeg + stepDeg * 0.5f + i * stepDeg
        rotate(degrees = angle, pivot = center) {
            val petal = Path().apply {
                moveTo(center.x, center.y)
                cubicTo(
                    center.x - innerRadius * 0.40f, center.y - innerRadius * 0.30f,
                    center.x - innerRadius * 0.34f, center.y - innerRadius * 0.95f,
                    center.x, center.y - innerRadius
                )
                cubicTo(
                    center.x + innerRadius * 0.34f, center.y - innerRadius * 0.95f,
                    center.x + innerRadius * 0.40f, center.y - innerRadius * 0.30f,
                    center.x, center.y
                )
                close()
            }
            drawPath(path = petal, color = innerColor)
        }
    }

    // Inti & titik benang sari emas
    drawCircle(color = stamenColor, radius = radius * 0.16f, center = center)
    val dotDist = radius * 0.27f
    for (i in 0 until petalCount) {
        val rad = ((rotationDeg + i * stepDeg) * PI / 180.0)
        val dx = (cos(rad) * dotDist).toFloat()
        val dy = (sin(rad) * dotDist).toFloat()
        drawCircle(
            color = stamenColor.copy(alpha = (stamenColor.alpha * 0.85f).coerceAtMost(1f)),
            radius = radius * 0.045f,
            center = Offset(center.x + dx, center.y + dy)
        )
    }
}

/**
 * Menggambar sehelai daun botani melengkung runcing dengan tulang daun halus.
 */
private fun DrawScope.drawBotanicalLeaf(
    base: Offset,
    length: Float,
    angleDeg: Float,
    color: Color
) {
    rotate(degrees = angleDeg, pivot = base) {
        val leaf = Path().apply {
            moveTo(base.x, base.y)
            cubicTo(
                base.x - length * 0.36f, base.y - length * 0.32f,
                base.x - length * 0.26f, base.y - length * 0.78f,
                base.x, base.y - length
            )
            cubicTo(
                base.x + length * 0.26f, base.y - length * 0.78f,
                base.x + length * 0.36f, base.y - length * 0.32f,
                base.x, base.y
            )
            close()
        }
        drawPath(path = leaf, color = color)
        drawLine(
            color = Color.White.copy(alpha = (color.alpha * 0.65f).coerceAtMost(0.4f)),
            start = base,
            end = Offset(base.x, base.y - length * 0.82f),
            strokeWidth = (length * 0.04f).coerceAtLeast(1f),
            cap = StrokeCap.Round
        )
    }
}

/**
 * Menggambar satu kelopak bunga yang melayang ringan.
 */
private fun DrawScope.drawFloatingPetal(
    center: Offset,
    size: Float,
    angleDeg: Float,
    color: Color
) {
    rotate(degrees = angleDeg, pivot = center) {
        val path = Path().apply {
            moveTo(center.x, center.y + size * 0.5f)
            cubicTo(
                center.x - size * 0.45f, center.y + size * 0.1f,
                center.x - size * 0.38f, center.y - size * 0.45f,
                center.x, center.y - size * 0.55f
            )
            cubicTo(
                center.x + size * 0.38f, center.y - size * 0.45f,
                center.x + size * 0.45f, center.y + size * 0.1f,
                center.x, center.y + size * 0.5f
            )
            close()
        }
        drawPath(path = path, color = color)
    }
}

/**
 * Latar belakang utama bertema bunga lembut untuk seluruh layar Sakinah
 * (Masuk/Daftar, Jelajahi, Suka/Cocok, Obrolan, Profil, Super Admin).
 */
@Composable
fun SakinahFloralBackdrop(
    modifier: Modifier = Modifier,
    theme: SakinahFloralTheme = LocalFloralTheme.current,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(theme.bgTop, theme.bgMid, theme.bgBottom)
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val baseUnit = minOf(w, h)

            // 1. Rangkaian bunga pojok kanan atas
            val trOrigin = Offset(w * 0.94f, h * 0.055f)
            drawBotanicalLeaf(
                base = Offset(trOrigin.x - baseUnit * 0.09f, trOrigin.y + baseUnit * 0.07f),
                length = baseUnit * 0.17f,
                angleDeg = -132f,
                color = theme.leafColor.copy(alpha = 0.22f)
            )
            drawBotanicalLeaf(
                base = Offset(trOrigin.x - baseUnit * 0.02f, trOrigin.y + baseUnit * 0.11f),
                length = baseUnit * 0.16f,
                angleDeg = -168f,
                color = theme.leafColor.copy(alpha = 0.18f)
            )
            drawBotanicalLeaf(
                base = Offset(trOrigin.x - baseUnit * 0.15f, trOrigin.y + baseUnit * 0.02f),
                length = baseUnit * 0.13f,
                angleDeg = -96f,
                color = theme.leafColor.copy(alpha = 0.17f)
            )
            drawBlossom(
                center = trOrigin,
                radius = baseUnit * 0.16f,
                petalCount = 6,
                outerColor = theme.petalOuter.copy(alpha = 0.22f),
                innerColor = theme.petalInner.copy(alpha = 0.42f),
                stamenColor = theme.stamenGold.copy(alpha = 0.42f),
                rotationDeg = 18f
            )
            drawBlossom(
                center = Offset(w * 0.77f, h * 0.095f),
                radius = baseUnit * 0.085f,
                petalCount = 5,
                outerColor = theme.petalOuter.copy(alpha = 0.18f),
                innerColor = theme.petalInner.copy(alpha = 0.36f),
                stamenColor = theme.stamenGold.copy(alpha = 0.38f),
                rotationDeg = 40f
            )
            drawBlossom(
                center = Offset(w * 0.91f, h * 0.185f),
                radius = baseUnit * 0.068f,
                petalCount = 5,
                outerColor = theme.primaryGlow.copy(alpha = 0.20f),
                innerColor = Color.White.copy(alpha = 0.45f),
                stamenColor = theme.stamenGold.copy(alpha = 0.36f),
                rotationDeg = 12f
            )

            // 2. Rangkaian bunga pojok kiri bawah
            val blOrigin = Offset(w * 0.06f, h * 0.92f)
            drawBotanicalLeaf(
                base = Offset(blOrigin.x + baseUnit * 0.08f, blOrigin.y - baseUnit * 0.06f),
                length = baseUnit * 0.18f,
                angleDeg = 46f,
                color = theme.leafColor.copy(alpha = 0.22f)
            )
            drawBotanicalLeaf(
                base = Offset(blOrigin.x + baseUnit * 0.02f, blOrigin.y - baseUnit * 0.11f),
                length = baseUnit * 0.15f,
                angleDeg = 12f,
                color = theme.leafColor.copy(alpha = 0.18f)
            )
            drawBotanicalLeaf(
                base = Offset(blOrigin.x + baseUnit * 0.14f, blOrigin.y - baseUnit * 0.01f),
                length = baseUnit * 0.13f,
                angleDeg = 76f,
                color = theme.leafColor.copy(alpha = 0.16f)
            )
            drawBlossom(
                center = blOrigin,
                radius = baseUnit * 0.165f,
                petalCount = 6,
                outerColor = theme.petalOuter.copy(alpha = 0.22f),
                innerColor = theme.petalInner.copy(alpha = 0.42f),
                stamenColor = theme.stamenGold.copy(alpha = 0.42f),
                rotationDeg = -15f
            )
            drawBlossom(
                center = Offset(w * 0.23f, h * 0.885f),
                radius = baseUnit * 0.082f,
                petalCount = 5,
                outerColor = theme.petalOuter.copy(alpha = 0.18f),
                innerColor = theme.petalInner.copy(alpha = 0.36f),
                stamenColor = theme.stamenGold.copy(alpha = 0.36f),
                rotationDeg = 28f
            )
            drawBlossom(
                center = Offset(w * 0.09f, h * 0.79f),
                radius = baseUnit * 0.065f,
                petalCount = 5,
                outerColor = theme.primaryGlow.copy(alpha = 0.18f),
                innerColor = Color.White.copy(alpha = 0.45f),
                stamenColor = theme.stamenGold.copy(alpha = 0.34f),
                rotationDeg = -32f
            )

            // 3. Bunga lembut di sisi kiri atas & kanan tengah-bawah agar selalu tampak saat scroll
            drawBotanicalLeaf(
                base = Offset(w * 0.04f, h * 0.31f),
                length = baseUnit * 0.11f,
                angleDeg = 58f,
                color = theme.leafColor.copy(alpha = 0.16f)
            )
            drawBlossom(
                center = Offset(w * 0.03f, h * 0.34f),
                radius = baseUnit * 0.095f,
                petalCount = 5,
                outerColor = theme.petalOuter.copy(alpha = 0.16f),
                innerColor = theme.petalInner.copy(alpha = 0.32f),
                stamenColor = theme.stamenGold.copy(alpha = 0.34f),
                rotationDeg = 22f
            )

            drawBotanicalLeaf(
                base = Offset(w * 0.96f, h * 0.59f),
                length = baseUnit * 0.12f,
                angleDeg = -118f,
                color = theme.leafColor.copy(alpha = 0.16f)
            )
            drawBlossom(
                center = Offset(w * 0.96f, h * 0.62f),
                radius = baseUnit * 0.10f,
                petalCount = 6,
                outerColor = theme.petalOuter.copy(alpha = 0.16f),
                innerColor = theme.petalInner.copy(alpha = 0.32f),
                stamenColor = theme.stamenGold.copy(alpha = 0.34f),
                rotationDeg = -24f
            )

            // 4. Kelopak bunga melayang halus tersebar
            val petals = listOf(
                Triple(Offset(w * 0.18f, h * 0.16f), 26f, 24f),
                Triple(Offset(w * 0.56f, h * 0.24f), 20f, -35f),
                Triple(Offset(w * 0.84f, h * 0.38f), 24f, 48f),
                Triple(Offset(w * 0.15f, h * 0.54f), 22f, -22f),
                Triple(Offset(w * 0.66f, h * 0.72f), 26f, 36f),
                Triple(Offset(w * 0.85f, h * 0.86f), 24f, -45f),
                Triple(Offset(w * 0.42f, h * 0.93f), 20f, 18f)
            )
            petals.forEachIndexed { idx, (pos, sz, rot) ->
                drawFloatingPetal(
                    center = pos,
                    size = sz,
                    angleDeg = rot,
                    color = if (idx % 2 == 0) {
                        theme.petalOuter.copy(alpha = 0.16f)
                    } else {
                        theme.petalInner.copy(alpha = 0.42f)
                    }
                )
            }
        }
        content()
    }
}

/**
 * Ornamen bunga sudut halus untuk melengkapi setiap kartu SakinahCard.
 */
@Composable
fun SakinahFloralCardCorner(
    modifier: Modifier = Modifier,
    theme: SakinahFloralTheme = LocalFloralTheme.current
) {
    Canvas(modifier = modifier.size(72.dp)) {
        val r = size.minDimension * 0.28f
        val c = Offset(size.width * 0.80f, size.height * 0.20f)
        drawBotanicalLeaf(
            base = Offset(c.x - r * 0.8f, c.y + r * 0.6f),
            length = r * 1.35f,
            angleDeg = -132f,
            color = theme.leafColor.copy(alpha = 0.16f)
        )
        drawBotanicalLeaf(
            base = Offset(c.x - r * 0.1f, c.y + r * 0.9f),
            length = r * 1.15f,
            angleDeg = -168f,
            color = theme.leafColor.copy(alpha = 0.13f)
        )
        drawBlossom(
            center = c,
            radius = r,
            petalCount = 5,
            outerColor = theme.petalOuter.copy(alpha = 0.16f),
            innerColor = theme.petalInner.copy(alpha = 0.34f),
            stamenColor = theme.stamenGold.copy(alpha = 0.32f),
            rotationDeg = 14f
        )
        drawFloatingPetal(
            center = Offset(size.width * 0.36f, size.height * 0.34f),
            size = r * 0.48f,
            angleDeg = -32f,
            color = theme.petalOuter.copy(alpha = 0.13f)
        )
    }
}

/**
 * Ornamen bunga putih & emas transparan untuk banner hero SakinahHeroBanner.
 */
@Composable
fun SakinahFloralBannerOverlay(
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val unit = minOf(w, h)

        // Kuntum bunga besar sudut kanan atas
        val c1 = Offset(w * 0.92f, h * 0.16f)
        drawBotanicalLeaf(
            base = Offset(c1.x - unit * 0.24f, c1.y + unit * 0.18f),
            length = unit * 0.34f,
            angleDeg = -130f,
            color = Color.White.copy(alpha = 0.16f)
        )
        drawBlossom(
            center = c1,
            radius = unit * 0.34f,
            petalCount = 6,
            outerColor = Color.White.copy(alpha = 0.18f),
            innerColor = Color.White.copy(alpha = 0.28f),
            stamenColor = Color(0xFFFDE68A).copy(alpha = 0.65f),
            rotationDeg = 20f
        )

        // Kuntum bunga lembut sudut kiri bawah
        val c2 = Offset(w * 0.08f, h * 0.86f)
        drawBotanicalLeaf(
            base = Offset(c2.x + unit * 0.22f, c2.y - unit * 0.14f),
            length = unit * 0.30f,
            angleDeg = 48f,
            color = Color.White.copy(alpha = 0.14f)
        )
        drawBlossom(
            center = c2,
            radius = unit * 0.28f,
            petalCount = 5,
            outerColor = Color.White.copy(alpha = 0.15f),
            innerColor = Color.White.copy(alpha = 0.24f),
            stamenColor = Color(0xFFFDE68A).copy(alpha = 0.55f),
            rotationDeg = -18f
        )

        // Kelopak melayang
        drawFloatingPetal(
            center = Offset(w * 0.74f, h * 0.76f),
            size = unit * 0.12f,
            angleDeg = 35f,
            color = Color.White.copy(alpha = 0.18f)
        )
        drawFloatingPetal(
            center = Offset(w * 0.26f, h * 0.22f),
            size = unit * 0.10f,
            angleDeg = -28f,
            color = Color.White.copy(alpha = 0.16f)
        )
    }
}

/**
 * Garis pemisah elegan dengan kuntum bunga mungil di tengahnya.
 */
@Composable
fun FloralAccentDivider(
    modifier: Modifier = Modifier,
    theme: SakinahFloralTheme = LocalFloralTheme.current
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(22.dp)
    ) {
        val midY = size.height / 2f
        val midX = size.width / 2f
        val gap = 28.dp.toPx()

        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, theme.border, theme.petalOuter.copy(alpha = 0.45f)),
                startX = 0f,
                endX = (midX - gap).coerceAtLeast(0f)
            ),
            start = Offset(0f, midY),
            end = Offset((midX - gap).coerceAtLeast(0f), midY),
            strokeWidth = 1.2.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(theme.petalOuter.copy(alpha = 0.45f), theme.border, Color.Transparent),
                startX = (midX + gap).coerceAtMost(size.width),
                endX = size.width
            ),
            start = Offset((midX + gap).coerceAtMost(size.width), midY),
            end = Offset(size.width, midY),
            strokeWidth = 1.2.dp.toPx(),
            cap = StrokeCap.Round
        )

        val leafLen = 11.dp.toPx()
        drawBotanicalLeaf(
            base = Offset(midX - 8.dp.toPx(), midY),
            length = leafLen,
            angleDeg = -78f,
            color = theme.leafColor.copy(alpha = 0.55f)
        )
        drawBotanicalLeaf(
            base = Offset(midX + 8.dp.toPx(), midY),
            length = leafLen,
            angleDeg = 78f,
            color = theme.leafColor.copy(alpha = 0.55f)
        )
        drawBlossom(
            center = Offset(midX, midY),
            radius = 8.dp.toPx(),
            petalCount = 5,
            outerColor = theme.petalOuter.copy(alpha = 0.78f),
            innerColor = theme.petalInner,
            stamenColor = theme.stamenGold,
            rotationDeg = 0f
        )
    }
}

/**
 * Emblem bunga mekar mungil untuk ikon brand Sakinah di bilah atas & layar muat.
 */
@Composable
fun FloralEmblemBadge(
    size: Dp = 32.dp,
    theme: SakinahFloralTheme = LocalFloralTheme.current
) {
    Surface(
        modifier = Modifier.size(size),
        shape = RoundedCornerShape(10.dp),
        color = theme.primarySoft,
        border = BorderStroke(1.dp, theme.border)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(this.size.width / 2f, this.size.height / 2f)
            val r = this.size.minDimension * 0.36f
            drawBlossom(
                center = c,
                radius = r,
                petalCount = 6,
                outerColor = theme.primary,
                innerColor = theme.petalInner,
                stamenColor = theme.stamenGold,
                rotationDeg = 12f
            )
        }
    }
}

/**
 * Laci pemilihan 4 nuansa tema bunga Sakinah.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FloralThemePickerBottomSheet(
    currentTheme: SakinahFloralTheme,
    onSelectTheme: (SakinahFloralTheme) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SakinahSurface,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FloralEmblemBadge(size = 38.dp, theme = currentTheme)
                Column {
                    Text(
                        text = "Pilih Tema Bunga Sakinah",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = SakinahTextPrimary
                    )
                    Text(
                        text = "Nuansa bunga tampil lembut di seluruh layar & obrolan",
                        style = MaterialTheme.typography.bodySmall,
                        color = SakinahTextSecondary
                    )
                }
            }

            FloralAccentDivider(theme = currentTheme)

            SakinahFloralTheme.entries.forEach { option ->
                val selected = option == currentTheme
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = option.bgTop,
                    border = BorderStroke(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) option.primary else option.border
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onSelectTheme(option)
                            onDismiss()
                        }
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        SakinahFloralCardCorner(
                            modifier = Modifier.align(Alignment.TopEnd),
                            theme = option
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(option.heroGradient)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalFlorist,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = option.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = SakinahTextPrimary
                                )
                                Text(
                                    text = option.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SakinahTextSecondary
                                )
                            }
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Tema aktif",
                                    tint = option.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                            } else {
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

/**
 * Dekorasi bunga tipis untuk melengkapi bilah atas atau bilah navigasi bawah.
 */
@Composable
fun FloralStripDecoration(
    modifier: Modifier = Modifier,
    theme: SakinahFloralTheme = LocalFloralTheme.current
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val h = size.height
        val w = size.width
        drawBlossom(
            center = Offset(w * 0.04f, h * 0.25f),
            radius = h * 0.32f,
            petalCount = 5,
            outerColor = theme.petalOuter.copy(alpha = 0.14f),
            innerColor = theme.petalInner.copy(alpha = 0.28f),
            stamenColor = theme.stamenGold.copy(alpha = 0.30f),
            rotationDeg = 10f
        )
        drawBlossom(
            center = Offset(w * 0.96f, h * 0.75f),
            radius = h * 0.34f,
            petalCount = 6,
            outerColor = theme.petalOuter.copy(alpha = 0.14f),
            innerColor = theme.petalInner.copy(alpha = 0.28f),
            stamenColor = theme.stamenGold.copy(alpha = 0.30f),
            rotationDeg = -18f
        )
        drawLine(
            color = theme.border.copy(alpha = 0.7f),
            start = Offset(0f, h - 1f),
            end = Offset(w, h - 1f),
            strokeWidth = 1.dp.toPx()
        )
    }
}
