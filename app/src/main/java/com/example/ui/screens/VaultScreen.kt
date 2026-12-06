package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.DropshipOrder
import com.example.data.model.DropshipStatus
import com.example.data.model.MarketListing
import com.example.data.model.UserProfile
import com.example.data.model.VaultCard
import com.example.data.model.VaultCardStatus
import com.example.data.model.WhiteLabelConfig
import com.example.ui.components.GradedSlabImage
import com.example.ui.components.formatMoney
import com.example.ui.theme.EmeraldLiquidity
import com.example.ui.theme.PsaGold
import com.example.ui.theme.PsaGoldLight
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.VaultBorder
import com.example.ui.theme.VaultObsidian
import com.example.ui.theme.VaultSlate
import com.example.ui.theme.VaultSurfaceHigh

enum class VaultFilter(val label: String) {
    ALL("ทั้งหมด"),
    VAULTED("ในคลัง"),
    LISTED("ตั้งขายอยู่"),
    DROPSHIP("คำสั่ง Dropship")
}

@Composable
fun VaultScreen(
    profile: UserProfile,
    whiteLabel: WhiteLabelConfig,
    vaultCards: List<VaultCard>,
    sellerListings: List<MarketListing>,
    dropshipOrders: List<DropshipOrder>,
    onBuybackCard: (VaultCard) -> Unit,
    onListCard: (VaultCard) -> Unit,
    onDelistCard: (VaultCard) -> Unit,
    onClaimSoldProceeds: (VaultCard, MarketListing) -> Unit,
    onRedeemDropship: (VaultCard) -> Unit,
    onAdvanceDropshipOrder: (DropshipOrder) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFilter by remember { mutableStateOf(VaultFilter.ALL) }
    val soldListingById = remember(sellerListings) {
        sellerListings.filter { it.status == "SOLD" }.associateBy { it.id }
    }

    val totalFmv = vaultCards.sumOf { it.fmvUsd }
    val filteredCards = when (selectedFilter) {
        VaultFilter.ALL -> vaultCards
        VaultFilter.VAULTED -> vaultCards.filter { it.status == VaultCardStatus.VAULTED.name }
        VaultFilter.LISTED -> vaultCards.filter { it.status == VaultCardStatus.LISTED.name }
        VaultFilter.DROPSHIP -> emptyList()
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = VaultSlate,
                border = BorderStroke(1.dp, VaultBorder),
                modifier = Modifier.fillMaxWidth()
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
                                text = "คลังเซฟการ์ด (${whiteLabel.partnerVault})",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "ฝากเก็บและทำประกันฟรี 0% • ซื้อคืน ${whiteLabel.buybackRatePct}% FMV • เบิกส่งตรงถึงบ้าน",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "มูลค่ารวม (FMV)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = formatMoney(totalFmv, profile.currency),
                                style = MaterialTheme.typography.titleLarge,
                                color = EmeraldLiquidity,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VaultFilter.entries.forEach { filter ->
                            val countSuffix = if (filter == VaultFilter.DROPSHIP && dropshipOrders.isNotEmpty()) {
                                " (${dropshipOrders.size})"
                            } else ""
                            FilterChip(
                                selected = selectedFilter == filter,
                                onClick = { selectedFilter = filter },
                                label = {
                                    Text(
                                        text = "${filter.label}$countSuffix",
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = Color.White
                                ),
                                modifier = Modifier.testTag("vault_filter_${filter.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        if (selectedFilter == VaultFilter.DROPSHIP) {
            if (dropshipOrders.isEmpty()) {
                item {
                    EmptyVaultCard(
                        title = "ยังไม่มีคำสั่งเบิกจัดส่ง (Dropship)",
                        subtitle = "เลือกการ์ดในคลังแล้วกด \"เบิกส่งบ้าน\" เพื่อให้คลังพาร์ทเนอร์แพ็กส่งตรงถึงผู้รับ"
                    )
                }
            } else {
                items(dropshipOrders.size, key = { dropshipOrders[it].id }) { idx ->
                    val order = dropshipOrders[idx]
                    DropshipOrderCard(
                        order = order,
                        currency = profile.currency,
                        webhookUrl = whiteLabel.webhookUrl,
                        onAdvanceStatus = { onAdvanceDropshipOrder(order) }
                    )
                }
            }
        } else {
            if (filteredCards.isEmpty()) {
                item {
                    EmptyVaultCard(
                        title = "ยังไม่มีการ์ดในหมวดนี้",
                        subtitle = "ลองสุ่มซองจากหน้าตู้สุ่ม หรือซื้อการ์ดจากตลาด P2P เพื่อเก็บเข้าคลังเซฟ"
                    )
                }
            } else {
                item {
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val columns = when {
                            maxWidth >= 900.dp -> 3
                            maxWidth >= 560.dp -> 2
                            else -> 1
                        }
                        val rows = filteredCards.chunked(columns)
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            rows.forEach { rowCards ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    rowCards.forEach { card ->
                                        val soldListing = card.listingId?.let { soldListingById[it] }
                                        VaultSlabCard(
                                            card = card,
                                            soldListing = soldListing,
                                            currency = profile.currency,
                                            sellerFeePct = whiteLabel.sellerFeePct,
                                            onBuyback = { onBuybackCard(card) },
                                            onList = { onListCard(card) },
                                            onDelist = { onDelistCard(card) },
                                            onClaimSold = {
                                                if (soldListing != null) onClaimSoldProceeds(card, soldListing)
                                            },
                                            onRedeem = { onRedeemDropship(card) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    repeat(columns - rowCards.size) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyVaultCard(
    title: String,
    subtitle: String
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = VaultSlate,
        border = BorderStroke(1.dp, VaultBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Inventory2,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(40.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun VaultSlabCard(
    card: VaultCard,
    soldListing: MarketListing?,
    currency: String,
    sellerFeePct: Long,
    onBuyback: () -> Unit,
    onList: () -> Unit,
    onDelist: () -> Unit,
    onClaimSold: () -> Unit,
    onRedeem: () -> Unit,
    modifier: Modifier = Modifier
) {
    val status = VaultCardStatus.fromRaw(card.status)
    val isSoldOnMarket = status == VaultCardStatus.LISTED && soldListing != null

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = VaultSlate,
        border = BorderStroke(1.dp, if (isSoldOnMarket) EmeraldLiquidity else VaultBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = null,
                        tint = EmeraldLiquidity,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = card.partnerVault,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }

                val badgeColor = when {
                    isSoldOnMarket -> EmeraldLiquidity
                    status == VaultCardStatus.LISTED -> MaterialTheme.colorScheme.primary
                    else -> EmeraldLiquidity
                }
                Surface(
                    shape = CircleShape,
                    color = badgeColor.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = if (isSoldOnMarket) "ขายออกแล้ว!" else status.labelTh,
                        style = MaterialTheme.typography.labelMedium,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }

            GradedSlabImage(
                cardName = card.name,
                grade = card.grade,
                certNumber = card.certNumber,
                imageUrl = card.imageUrl
            )

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = card.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = card.setName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = VaultObsidian,
                border = BorderStroke(1.dp, VaultBorder.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "FMV",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = formatMoney(card.fmvUsd, currency),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            if (status == VaultCardStatus.VAULTED) {
                Button(
                    onClick = onBuyback,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldLiquidity),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("vault_buyback_${card.id}")
                ) {
                    Text(
                        text = "ขายคืน (${formatMoney(card.buybackUsd, currency)})",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onList,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("vault_list_${card.id}")
                    ) {
                        Text("ตั้งขาย P2P", style = MaterialTheme.typography.labelMedium, color = Color.White)
                    }

                    OutlinedButton(
                        onClick = onRedeem,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, PsaGold.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("vault_redeem_${card.id}")
                    ) {
                        Text("เบิกส่งบ้าน", style = MaterialTheme.typography.labelMedium, color = PsaGoldLight)
                    }
                }
            } else if (isSoldOnMarket && soldListing != null) {
                val netUsd = soldListing.priceUsd * (1.0 - sellerFeePct / 100.0)
                Button(
                    onClick = onClaimSold,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldLiquidity),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("vault_claim_${card.id}")
                ) {
                    Text(
                        text = "รับเงินขาย P2P (${formatMoney(netUsd, currency)})",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
                    )
                }
            } else {
                Button(
                    onClick = onDelist,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RoseAlert),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("vault_delist_${card.id}")
                ) {
                    Text("ยกเลิกการตั้งขาย", style = MaterialTheme.typography.labelLarge, color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun DropshipOrderCard(
    order: DropshipOrder,
    currency: String,
    webhookUrl: String,
    onAdvanceStatus: () -> Unit
) {
    val status = DropshipStatus.fromRaw(order.status)
    val progress = (status.stepIndex + 1) / 4f

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = VaultSlate,
        border = BorderStroke(1.dp, VaultBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocalShipping,
                        contentDescription = null,
                        tint = PsaGold,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = order.cardName,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${order.grade} • ${order.certNumber}",
                            style = MaterialTheme.typography.labelSmall,
                            color = PsaGoldLight
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = VaultSurfaceHigh
                ) {
                    Text(
                        text = order.trackingCode,
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldLiquidity,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = status.labelTh,
                        style = MaterialTheme.typography.labelLarge,
                        color = EmeraldLiquidity
                    )
                    Text(
                        text = "${status.stepIndex + 1}/4",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                LinearProgressIndicator(
                    progress = { progress },
                    color = EmeraldLiquidity,
                    trackColor = VaultObsidian,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                )
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = VaultObsidian,
                border = BorderStroke(1.dp, VaultBorder.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "คลังจัดส่ง: ${order.partnerVault}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "ผู้รับ: ${order.recipientName} (${order.recipientPhone})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "ที่อยู่: ${order.shippingAddress}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val webhookLabel = when (order.webhookStatus) {
                        "LIVE_DELIVERED" -> "Live Webhook OK"
                        "LIVE_FAILED" -> "Webhook Retry Needed"
                        else -> "Sandbox Webhook"
                    }
                    Text(
                        text = "$webhookLabel • ${webhookUrl.ifBlank { "Partner Vault API" }} • ค่าส่ง ${formatMoney(order.shippingFeeUsd, currency)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = when (order.webhookStatus) {
                            "LIVE_DELIVERED" -> EmeraldLiquidity
                            "LIVE_FAILED" -> RoseAlert
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (status != DropshipStatus.DELIVERED) {
                OutlinedButton(
                    onClick = onAdvanceStatus,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("advance_dropship_${order.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.VerifiedUser,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("ซิงก์สถานะ & ยิง Partner Webhook", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
