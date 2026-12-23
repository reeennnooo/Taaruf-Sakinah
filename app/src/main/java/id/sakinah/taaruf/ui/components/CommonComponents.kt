package id.sakinah.taaruf.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import id.sakinah.taaruf.data.model.Gender
import id.sakinah.taaruf.data.model.PlanTier
import id.sakinah.taaruf.domain.ActivityStatusFormatter
import id.sakinah.taaruf.ui.theme.ActiveGreen
import id.sakinah.taaruf.ui.theme.InactiveGray
import id.sakinah.taaruf.ui.theme.SakinahRose
import id.sakinah.taaruf.ui.theme.SakinahRoseBorder
import id.sakinah.taaruf.ui.theme.SakinahRoseDark
import id.sakinah.taaruf.ui.theme.SakinahRoseSoft
import id.sakinah.taaruf.ui.theme.SakinahSurface
import id.sakinah.taaruf.ui.theme.SakinahTeal
import id.sakinah.taaruf.ui.theme.SakinahTealDark
import id.sakinah.taaruf.ui.theme.SakinahTealSoft
import id.sakinah.taaruf.ui.theme.SakinahTextMuted
import id.sakinah.taaruf.ui.theme.SakinahTextSecondary
import id.sakinah.taaruf.ui.theme.WarningAmber
import id.sakinah.taaruf.ui.theme.WarningAmberSoft

@Composable
fun SakinahCard(
    modifier: Modifier = Modifier,
    containerColor: Color = SakinahSurface,
    borderColor: Color = SakinahRoseBorder,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

@Composable
fun ProfileAvatarCircle(
    initials: String,
    gender: Gender,
    size: Dp = 54.dp,
    modifier: Modifier = Modifier
) {
    val gradient = if (gender == Gender.AKHWAT) {
        Brush.linearGradient(listOf(SakinahRose, Color(0xFFEC4899)))
    } else {
        Brush.linearGradient(listOf(SakinahTeal, Color(0xFF14B8A6)))
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(gradient),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            style = if (size >= 52.dp) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelLarge,
            color = Color.White,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun VerifiedBadge(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = SakinahTealSoft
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
        color = SakinahRoseSoft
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
        PlanTier.VIP -> WarningAmberSoft to WarningAmber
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
            shape = RoundedCornerShape(12.dp),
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
