package id.sakinah.taaruf.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import id.sakinah.taaruf.data.model.Gender
import id.sakinah.taaruf.data.model.PlanTier
import id.sakinah.taaruf.domain.ActivityStatusFormatter
import id.sakinah.taaruf.domain.PhotoImageHelper
import id.sakinah.taaruf.ui.theme.ActiveGreen
import id.sakinah.taaruf.ui.theme.LocalFloralTheme
import id.sakinah.taaruf.ui.theme.InactiveGray
import id.sakinah.taaruf.ui.theme.SakinahGold
import id.sakinah.taaruf.ui.theme.SakinahGoldSoft
import id.sakinah.taaruf.ui.theme.SakinahRose
import id.sakinah.taaruf.ui.theme.SakinahRoseBorder
import id.sakinah.taaruf.ui.theme.SakinahRoseDark
import id.sakinah.taaruf.ui.theme.SakinahRoseGlow
import id.sakinah.taaruf.ui.theme.SakinahRoseSoft
import id.sakinah.taaruf.ui.theme.SakinahSurface
import id.sakinah.taaruf.ui.theme.SakinahTeal
import id.sakinah.taaruf.ui.theme.SakinahTealDark
import id.sakinah.taaruf.ui.theme.SakinahTealGlow
import id.sakinah.taaruf.ui.theme.SakinahTealSoft
import id.sakinah.taaruf.ui.theme.SakinahTextMuted
import id.sakinah.taaruf.ui.theme.SakinahTextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URL

@Composable
fun SakinahCard(
    modifier: Modifier = Modifier,
    containerColor: Color = SakinahSurface,
    borderColor: Color = SakinahRoseBorder,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    showFloralAccent: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    val floral = LocalFloralTheme.current
    val resolvedContainer = if (containerColor == SakinahSurface) {
        SakinahSurface.copy(alpha = 0.94f)
    } else {
        containerColor
    }
    val resolvedBorder = if (borderColor == SakinahRoseBorder) {
        floral.border
    } else {
        borderColor
    }
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = resolvedContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, resolvedBorder)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            if (showFloralAccent) {
                SakinahFloralCardCorner(
                    modifier = Modifier.align(Alignment.TopEnd),
                    theme = floral
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(contentPadding),
                content = content
            )
        }
    }
}

@Composable
fun SakinahHeroBanner(
    modifier: Modifier = Modifier,
    gradientColors: List<Color>? = null,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val floral = LocalFloralTheme.current
    val resolvedGradient = gradientColors ?: floral.heroGradient
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(elevation = 6.dp, shape = RoundedCornerShape(24.dp), clip = false)
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(resolvedGradient))
    ) {
        // Aksen lingkaran dekoratif + rangkaian bunga putih emas lembut di latar banner
        Box(
            modifier = Modifier
                .size(140.dp)
                .align(Alignment.TopEnd)
                .offset(x = 36.dp, y = (-36).dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.10f))
        )
        Box(
            modifier = Modifier
                .size(96.dp)
                .align(Alignment.BottomStart)
                .offset(x = (-28).dp, y = 28.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.08f))
        )
        SakinahFloralBannerOverlay(modifier = Modifier.matchParentSize())
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun rememberProfileImageBitmap(photoUrl: String): ImageBitmap? {
    val trimmed = photoUrl.trim()
    val dataBitmap = remember(trimmed) {
        if (trimmed.startsWith("data:image", ignoreCase = true)) {
            PhotoImageHelper.decodeDataUrlToImageBitmap(trimmed)
        } else {
            null
        }
    }
    if (dataBitmap != null) return dataBitmap

    val remoteBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = trimmed) {
        value = if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            withContext(Dispatchers.IO) {
                runCatching {
                    URL(trimmed).openStream().use { stream ->
                        BitmapFactory.decodeStream(stream)?.asImageBitmap()
                    }
                }.getOrNull()
            }
        } else {
            null
        }
    }
    return remoteBitmap
}

@Composable
fun ProfileAvatarCircle(
    initials: String,
    gender: Gender,
    size: Dp = 54.dp,
    photoUrl: String = "",
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    hiddenPhoto: Boolean = false
) {
    val bitmap = rememberProfileImageBitmap(photoUrl)
    val gradient = if (gender == Gender.AKHWAT) {
        Brush.linearGradient(listOf(SakinahRoseDark, SakinahRose, SakinahRoseGlow))
    } else {
        Brush.linearGradient(listOf(SakinahTealDark, SakinahTeal, SakinahTealGlow))
    }
    val ringColor = if (gender == Gender.AKHWAT) {
        SakinahRoseBorder
    } else {
        SakinahTealSoft
    }

    Box(
        modifier = modifier
            .size(size)
            .shadow(elevation = 3.dp, shape = CircleShape, clip = false)
            .clip(CircleShape)
            .background(gradient)
            .border(2.dp, ringColor.copy(alpha = 0.9f), CircleShape)
            .let { base -> if (onClick != null) base.clickable(onClick = onClick) else base },
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = "Foto profil $initials",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else if (hiddenPhoto) {
            PhotoSilhouette(gender = gender, modifier = Modifier.fillMaxSize())
        } else {
            Text(
                text = initials,
                style = if (size >= 52.dp) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelLarge,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun ProfilePhotoFrame(
    photoUrl: String,
    initials: String,
    gender: Gender,
    width: Dp = 96.dp,
    height: Dp = 116.dp,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    hiddenPhoto: Boolean = false,
    hiddenCaption: String = "Foto disembunyikan"
) {
    val bitmap = rememberProfileImageBitmap(photoUrl)
    val gradient = if (gender == Gender.AKHWAT) {
        Brush.linearGradient(listOf(SakinahRoseDark, SakinahRose, SakinahRoseGlow))
    } else {
        Brush.linearGradient(listOf(SakinahTealDark, SakinahTeal, SakinahTealGlow))
    }

    Box(
        modifier = modifier
            .width(width)
            .height(height)
            .shadow(elevation = 4.dp, shape = RoundedCornerShape(18.dp), clip = false)
            .clip(RoundedCornerShape(18.dp))
            .background(gradient)
            .border(2.dp, Color.White, RoundedCornerShape(18.dp))
            .let { base -> if (onClick != null) base.clickable(onClick = onClick) else base },
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = "Foto calon pasangan",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Lencana kecil "Perbesar" di pojok bawah foto
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 6.dp),
                shape = RoundedCornerShape(999.dp),
                color = Color.Black.copy(alpha = 0.56f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ZoomIn,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(11.dp)
                    )
                    Text(
                        text = "Lihat Foto",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White
                    )
                }
            }
        } else if (hiddenPhoto) {
            PhotoSilhouette(gender = gender, modifier = Modifier.fillMaxSize())
            SilhouetteCaption(
                text = hiddenCaption,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 6.dp)
            )
        } else {
            Column(
                modifier = Modifier.padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = initials,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoCamera,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = "Belum ada foto",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.9f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
fun PhotoPreviewDialog(
    photoUrl: String,
    name: String,
    onDismiss: () -> Unit
) {
    val bitmap = rememberProfileImageBitmap(photoUrl)
    if (bitmap == null) {
        onDismiss()
        return
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            shape = RoundedCornerShape(24.dp),
            color = SakinahSurface,
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Foto Profil Ta'aruf",
                            style = MaterialTheme.typography.labelMedium,
                            color = SakinahRose
                        )
                        Text(
                            text = name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Tutup"
                        )
                    }
                }
                Image(
                    bitmap = bitmap,
                    contentDescription = "Foto $name",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(0.85f)
                        .clip(RoundedCornerShape(18.dp))
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SakinahTealSoft
                ) {
                    Text(
                        text = "Mohon jaga adab & amanah: foto ini hanya untuk ikhtiar ta'aruf dan nadzor, dilarang menyimpan atau menyebarluaskan tanpa izin.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SakinahTealDark,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun VerifiedBadge(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = SakinahTealSoft,
        border = BorderStroke(1.dp, SakinahTeal.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Verified,
                contentDescription = "Terverifikasi",
                tint = SakinahTeal,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = "Terverifikasi",
                style = MaterialTheme.typography.labelSmall,
                color = SakinahTealDark,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun CompatibilityBadge(scorePercent: Int, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = SakinahRoseSoft,
        border = BorderStroke(1.dp, SakinahRoseBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = SakinahRose,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = "$scorePercent% Cocok",
                style = MaterialTheme.typography.labelSmall,
                color = SakinahRoseDark,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun PlanTierBadge(plan: PlanTier, modifier: Modifier = Modifier) {
    val (bg, fg) = when (plan) {
        PlanTier.VIP -> SakinahGoldSoft to SakinahGold
        PlanTier.MEMBER_200 -> SakinahTealSoft to SakinahTealDark
        PlanTier.MEMBER_100 -> SakinahTealSoft to SakinahTeal
        PlanTier.MEMBER_50 -> SakinahRoseSoft to SakinahRose
        PlanTier.FREE -> SakinahRoseSoft to SakinahRoseDark
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = bg
    ) {
        Text(
            text = when (plan) {
                PlanTier.VIP -> "VIP 500 Rb"
                PlanTier.MEMBER_200 -> "Member 200 Rb"
                PlanTier.MEMBER_100 -> "Member 100 Rb"
                PlanTier.MEMBER_50 -> "Member 50 Rb"
                PlanTier.FREE -> "Gratis"
            },
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun LastActiveStatusRow(
    lastActiveIso: String,
    modifier: Modifier = Modifier
) {
    val status = remember(lastActiveIso) { ActivityStatusFormatter.format(lastActiveIso) }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(if (status.isRecentlyActive) ActiveGreen else InactiveGray)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = status.label,
            style = MaterialTheme.typography.bodySmall,
            color = if (status.isRecentlyActive) ActiveGreen else SakinahTextMuted,
            fontWeight = if (status.isRecentlyActive) FontWeight.Medium else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SakinahDropdownField(
    label: String,
    selectedValue: String,
    options: List<String>,
    onSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Pilih..."
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = selectedValue.ifBlank { placeholder },
            onValueChange = {},
            readOnly = true,
            label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = SakinahRose,
                unfocusedBorderColor = SakinahRoseBorder,
                focusedContainerColor = SakinahSurface,
                unfocusedContainerColor = SakinahSurface,
                focusedLabelColor = SakinahRose,
                unfocusedLabelColor = SakinahTextSecondary
            ),
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier
                .background(SakinahSurface)
                .heightIn(max = 280.dp)
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = option,
                            fontWeight = if (option == selectedValue) FontWeight.Bold else FontWeight.Normal,
                            color = if (option == selectedValue) SakinahRose else MaterialTheme.colorScheme.onSurface
                        )
                    },
                    onClick = {
                        onSelected(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

/**
 * Membuka halaman Midtrans Snap (QRIS / Virtual Account) melalui Chrome Custom Tabs,
 * dengan fallback aman ke browser perangkat bila Custom Tabs tidak tersedia.
 */
fun launchCustomTabUrl(context: Context, url: String) {
    val uri = Uri.parse(url)
    runCatching {
        val colorParams = CustomTabColorSchemeParams.Builder()
            .setToolbarColor(SakinahRose.toArgb())
            .build()
        val customTabsIntent = CustomTabsIntent.Builder()
            .setDefaultColorSchemeParams(colorParams)
            .setShowTitle(true)
            .build()
        customTabsIntent.launchUrl(context, uri)
    }.onFailure {
        runCatching {
            val fallback = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(fallback)
        }
    }
}

/**
 * Membuka tautan WhatsApp Wali (https://wa.me/62...) di aplikasi WhatsApp atau browser perangkat.
 */
fun launchWhatsAppUrl(context: Context, url: String): Boolean {
    if (url.isBlank()) return false
    val uri = Uri.parse(url)
    return runCatching {
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)
}

/**
 * Membuka aplikasi email perangkat untuk menghubungi Admin Sakinah
 * guna mengajukan pembukaan blokir obrolan. Mengembalikan false bila perangkat tidak memiliki aplikasi email.
 */
fun launchContactAdminEmail(
    context: Context,
    userName: String,
    userId: String,
    reason: String = ""
): Boolean {
    val subject = "Permohonan Buka Blokir Obrolan Sakinah — $userName"
    val body = buildString {
        appendLine("Assalamu'alaikum Admin Sakinah,")
        appendLine()
        appendLine("Saya memohon bantuan untuk membuka kembali blokiran fitur obrolan pada akun Sakinah saya.")
        appendLine("Saya berkomitmen tidak lagi mengirimkan nomor telepon atau WhatsApp di dalam ruang obrolan.")
        appendLine()
        appendLine("Nama Akun : $userName")
        appendLine("ID Peserta: $userId")
        if (reason.isNotBlank()) {
            appendLine("Keterangan: $reason")
        }
        appendLine()
        append("Jazakumullahu khairan.")
    }
    val mailtoUri = Uri.parse(
        "mailto:${id.sakinah.taaruf.data.model.SakinahConstants.ADMIN_CONTACT_EMAIL}" +
            "?subject=${Uri.encode(subject)}" +
            "&body=${Uri.encode(body)}"
    )
    return runCatching {
        val intent = Intent(Intent.ACTION_SENDTO, mailtoUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)
}
