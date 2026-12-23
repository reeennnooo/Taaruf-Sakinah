package id.sakinah.taaruf.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Payment
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.sakinah.taaruf.data.model.PaymentOrder
import id.sakinah.taaruf.data.model.PlanTier
import id.sakinah.taaruf.domain.ActivityStatusFormatter
import id.sakinah.taaruf.ui.theme.ActiveGreen
import id.sakinah.taaruf.ui.theme.DangerRed
import id.sakinah.taaruf.ui.theme.DangerRedSoft
import id.sakinah.taaruf.ui.theme.SakinahBackground
import id.sakinah.taaruf.ui.theme.SakinahRose
import id.sakinah.taaruf.ui.theme.SakinahRoseBorder
import id.sakinah.taaruf.ui.theme.SakinahRoseDark
import id.sakinah.taaruf.ui.theme.SakinahRoseSoft
import id.sakinah.taaruf.ui.theme.SakinahSurface
import id.sakinah.taaruf.ui.theme.SakinahTeal
import id.sakinah.taaruf.ui.theme.SakinahTealDark
import id.sakinah.taaruf.ui.theme.SakinahTealSoft
import id.sakinah.taaruf.ui.theme.SakinahTextMuted
import id.sakinah.taaruf.ui.theme.SakinahTextPrimary
import id.sakinah.taaruf.ui.theme.SakinahTextSecondary
import id.sakinah.taaruf.ui.theme.WarningAmber
import id.sakinah.taaruf.ui.theme.WarningAmberSoft

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpgradeMembershipBottomSheet(
    currentPlan: PlanTier,
    upgradeReason: String?,
    paymentOrders: List<PaymentOrder>,
    isProcessing: Boolean,
    isDemoMode: Boolean,
    onDismiss: () -> Unit,
    onSelectPlanToPay: (PlanTier) -> Unit,
    onCheckPaymentStatus: (orderId: String?) -> Unit,
    onReopenSnapUrl: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SakinahBackground,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Paket Keanggotaan Sakinah",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "Pembayaran mudah & aman via Midtrans (QRIS & Virtual Account)",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                PlanTierBadge(plan = currentPlan)
            }

            if (!upgradeReason.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = WarningAmberSoft,
                    border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = upgradeReason,
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF92400E),
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            if (isDemoMode) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SakinahTealSoft
                ) {
                    Text(
                        text = "Mode Demo Lokal: Klik tombol bayar untuk membuat pesanan simulasi, lalu tekan \"Cek Status Bayar\" agar paket langsung aktif dan bisa Anda uji.",
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = SakinahTealDark
                    )
                }
            }

            // 5 Paket Keanggotaan Sakinah (Suka tanpa batas di semua paket)
            PlanTierCard(
                plan = PlanTier.FREE,
                currentPlan = currentPlan,
                perks = listOf(
                    "Menyukai calon pasangan tanpa batas",
                    "3 kali pembicaraan chat di setiap pilihan yang disukai",
                    "Berkomunikasi obrolan maksimal 3 orang pilihan"
                ),
                highlightLabel = null,
                isProcessing = isProcessing,
                onPayClick = null
            )

            PlanTierCard(
                plan = PlanTier.MEMBER_50,
                currentPlan = currentPlan,
                perks = listOf(
                    "Menyukai calon pasangan tanpa batas",
                    "10 kali pembicaraan chat di setiap pilihan yang disukai",
                    "Berkomunikasi obrolan maksimal 10 orang pilihan"
                ),
                highlightLabel = "Hemat",
                isProcessing = isProcessing,
                onPayClick = { onSelectPlanToPay(PlanTier.MEMBER_50) }
            )

            PlanTierCard(
                plan = PlanTier.MEMBER_100,
                currentPlan = currentPlan,
                perks = listOf(
                    "Menyukai calon pasangan tanpa batas",
                    "20 kali pembicaraan chat di setiap pilihan yang disukai",
                    "Berkomunikasi obrolan maksimal 20 orang pilihan"
                ),
                highlightLabel = "Populer",
                isProcessing = isProcessing,
                onPayClick = { onSelectPlanToPay(PlanTier.MEMBER_100) }
            )

            PlanTierCard(
                plan = PlanTier.MEMBER_200,
                currentPlan = currentPlan,
                perks = listOf(
                    "Menyukai calon pasangan tanpa batas",
                    "30 kali pembicaraan chat di setiap pilihan yang disukai",
                    "Berkomunikasi obrolan maksimal 30 orang pilihan"
                ),
                highlightLabel = "Leluasa",
                isProcessing = isProcessing,
                onPayClick = { onSelectPlanToPay(PlanTier.MEMBER_200) }
            )

            PlanTierCard(
                plan = PlanTier.VIP,
                currentPlan = currentPlan,
                perks = listOf(
                    "Menyukai calon pasangan tanpa batas",
                    "Bebas pembicaraan chat di setiap pilihan yang disukai",
                    "Bebas berkomunikasi obrolan tanpa batas orang pilihan"
                ),
                highlightLabel = "Bebas Tanpa Batas",
                isProcessing = isProcessing,
                onPayClick = { onSelectPlanToPay(PlanTier.VIP) }
            )

            HorizontalDivider(color = SakinahRoseBorder)

            // Tombol Cek Status Bayar & Riwayat Pembayaran
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Riwayat Pembayaran",
                    style = MaterialTheme.typography.titleMedium
                )
                OutlinedButton(
                    onClick = { onCheckPaymentStatus(paymentOrders.firstOrNull { it.status == "pending" }?.orderId) },
                    enabled = !isProcessing,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, SakinahTeal)
                ) {
                    if (isProcessing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = SakinahTeal
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = SakinahTeal,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Cek Status Bayar", color = SakinahTeal)
                }
            }

            if (paymentOrders.isEmpty()) {
                SakinahCard {
                    Text(
                        text = "Belum ada riwayat transaksi pembayaran.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SakinahTextMuted
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    paymentOrders.forEach { order ->
                        PaymentOrderItemCard(
                            order = order,
                            onOpenSnap = { url -> onReopenSnapUrl(url) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlanTierCard(
    plan: PlanTier,
    currentPlan: PlanTier,
    perks: List<String>,
    highlightLabel: String?,
    isProcessing: Boolean,
    onPayClick: (() -> Unit)?
) {
    val isCurrent = currentPlan == plan
    val isAlreadyHigher = currentPlan.rank > plan.rank
    val borderColor = when {
        isCurrent -> SakinahTeal
        plan == PlanTier.VIP -> SakinahRose
        else -> SakinahRoseBorder
    }

    SakinahCard(
        containerColor = if (plan == PlanTier.VIP) Color(0xFFFFF8FA) else SakinahSurface,
        borderColor = borderColor
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (plan == PlanTier.VIP) {
                        Icon(
                            imageVector = Icons.Rounded.WorkspacePremium,
                            contentDescription = null,
                            tint = SakinahRose,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = plan.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = plan.tagline,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            if (isCurrent) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = SakinahTealSoft
                ) {
                    Text(
                        text = "Paket Aktif",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = SakinahTealDark,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else if (highlightLabel != null) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = SakinahRoseSoft
                ) {
                    Text(
                        text = highlightLabel,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = SakinahRoseDark,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = plan.priceLabel,
            style = MaterialTheme.typography.headlineMedium,
            color = if (plan == PlanTier.VIP) SakinahRose else SakinahTextPrimary
        )

        Spacer(modifier = Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            perks.forEach { perk ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = SakinahTeal,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = perk,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SakinahTextPrimary
                    )
                }
            }
        }

        if (onPayClick != null && !isCurrent && !isAlreadyHigher) {
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = onPayClick,
                enabled = !isProcessing,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (plan == PlanTier.VIP) SakinahRose else SakinahTeal
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.Payment,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Bayar ${plan.priceLabel} (QRIS / VA)")
            }
        }
    }
}

@Composable
private fun PaymentOrderItemCard(
    order: PaymentOrder,
    onOpenSnap: (String) -> Unit
) {
    val (statusLabel, statusBg, statusFg) = when (order.status.lowercase()) {
        "settlement", "capture" -> Triple("Berhasil", SakinahTealSoft, ActiveGreen)
        "pending" -> Triple("Menunggu Bayar", WarningAmberSoft, WarningAmber)
        "expire" -> Triple("Kedaluwarsa", DangerRedSoft, DangerRed)
        "cancel", "deny", "failure" -> Triple("Dibatalkan", DangerRedSoft, DangerRed)
        else -> Triple(order.status, SakinahRoseSoft, SakinahRoseDark)
    }

    SakinahCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = PlanTier.fromDb(order.targetTier).title,
                style = MaterialTheme.typography.titleSmall
            )
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = statusBg
            ) {
                Text(
                    text = statusLabel,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = statusFg,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "${ActivityStatusFormatter.formatRupiah(order.amount)} • ${order.orderId}",
            style = MaterialTheme.typography.bodySmall,
            color = SakinahTextSecondary
        )
        Text(
            text = buildString {
                append(ActivityStatusFormatter.formatDateTime(order.createdAt))
                if (!order.paymentType.isNullOrBlank()) {
                    append(" • ")
                    append(order.paymentType.uppercase())
                }
            },
            style = MaterialTheme.typography.labelSmall,
            color = SakinahTextMuted
        )

        if (order.status == "pending" && !order.snapRedirectUrl.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = { onOpenSnap(order.snapRedirectUrl) },
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, SakinahRose)
            ) {
                Text("Lanjutkan Pembayaran Midtrans", color = SakinahRose)
            }
        }
    }
}
