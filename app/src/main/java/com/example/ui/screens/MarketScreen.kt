package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import com.example.data.model.MarketListing
import com.example.data.model.PartnerHouseDeal
import com.example.data.model.UserProfile
import com.example.data.model.WhiteLabelConfig
import com.example.data.network.GroundedCatalog
import com.example.ui.components.GradedSlabImage
import com.example.ui.components.formatMoney
import com.example.ui.theme.EmeraldLiquidity
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.VaultBorder
import com.example.ui.theme.VaultObsidian
import com.example.ui.theme.VaultSlate
import kotlin.math.roundToInt

private enum class MarketCategory(val label: String, val key: String) {
    ALL("ทั้งหมด", "all"),
    POKEMON("Pokémon", "Pokémon"),
    ONE_PIECE("One Piece", "One Piece"),
    SPORTS("Sports", "Sports"),
    MARVEL("Marvel", "Marvel")
}

@Composable
fun MarketScreen(
    currentUserId: String,
    profile: UserProfile,
    whiteLabel: WhiteLabelConfig,
    activeListings: List<MarketListing>,
    onBuyListing: (MarketListing) -> Unit,
    onCancelListing: (MarketListing) -> Unit,
    onBuyHouseDeal: (PartnerHouseDeal) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedCategory by remember { mutableStateOf(MarketCategory.ALL) }

    val filteredP2p = remember(activeListings, selectedCategory) {
        activeListings.filter {
            selectedCategory == MarketCategory.ALL || it.category == selectedCategory.key
        }
    }

    val filteredDeals = remember(selectedCategory) {
        GroundedCatalog.PARTNER_HOUSE_DEALS.filter {
            selectedCategory == MarketCategory.ALL || it.category == selectedCategory.key
        }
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
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "ตลาดซื้อขายการ์ด P2P (0% ค่าธรรมเนียมผู้ซื้อ)",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "เปลี่ยนมือความเป็นเจ้าของทันทีบนระบบ • ผู้ขายเสียค่าธรรมเนียมคงที่ ${whiteLabel.sellerFeePct}% • ไม่ต้องส่งของระหว่างกัน",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MarketCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat.label, style = MaterialTheme.typography.labelMedium) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = Color.White
                                ),
                                modifier = Modifier.testTag("market_cat_${cat.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        if (filteredP2p.isNotEmpty()) {
            item {
                Text(
                    text = "รายการจากผู้เล่น P2P บนคลาวด์ (${filteredP2p.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            item {
                MarketGrid(itemsCount = filteredP2p.size) { index, mod ->
                    val item = filteredP2p[index]
                    val isOwn = item.sellerId == currentUserId
                    MarketCard(
                        name = item.cardName,
                        setName = item.setName,
                        grade = item.grade,
                        imageUrl = item.imageUrl,
                        fmvUsd = item.fmvUsd,
                        priceUsd = item.priceUsd,
                        sellerLabel = if (isOwn) "คุณ (You)" else item.sellerName,
                        currency = profile.currency,
                        isOwn = isOwn,
                        onPrimaryClick = {
                            if (isOwn) onCancelListing(item) else onBuyListing(item)
                        },
                        testTag = "p2p_listing_${item.id}",
                        modifier = mod
                    )
                }
            }
        }

        item {
            Text(
                text = "ดีลการ์ดจากคลังพาร์ทเนอร์ (${filteredDeals.size})",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            MarketGrid(itemsCount = filteredDeals.size) { index, mod ->
                val deal = filteredDeals[index]
                MarketCard(
                    name = deal.name,
                    setName = deal.setName,
                    grade = deal.grade,
                    imageUrl = deal.imageUrl,
                    fmvUsd = deal.fmvUsd,
                    priceUsd = deal.priceUsd,
                    sellerLabel = deal.sellerLabel,
                    currency = profile.currency,
                    isOwn = false,
                    onPrimaryClick = { onBuyHouseDeal(deal) },
                    testTag = "partner_deal_${deal.id}",
                    modifier = mod
                )
            }
        }
    }
}

@Composable
private fun MarketGrid(
    itemsCount: Int,
    itemContent: @Composable (Int, Modifier) -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val columns = when {
            maxWidth >= 900.dp -> 3
            maxWidth >= 560.dp -> 2
            else -> 1
        }
        val indices = (0 until itemsCount).toList().chunked(columns)
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            indices.forEach { rowIndices ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowIndices.forEach { idx ->
                        itemContent(idx, Modifier.weight(1f))
                    }
                    repeat(columns - rowIndices.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun MarketCard(
    name: String,
    setName: String,
    grade: String,
    imageUrl: String,
    fmvUsd: Double,
    priceUsd: Double,
    sellerLabel: String,
    currency: String,
    isOwn: Boolean,
    onPrimaryClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val discountPct = if (fmvUsd > priceUsd && fmvUsd > 0) {
        (((fmvUsd - priceUsd) / fmvUsd) * 100.0).roundToInt()
    } else 0

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = VaultSlate,
        border = BorderStroke(1.dp, VaultBorder),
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
                Text(
                    text = "ผู้ขาย: $sellerLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (discountPct > 0) {
                    Surface(
                        shape = CircleShape,
                        color = EmeraldLiquidity.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = "ถูกกว่าตลาด $discountPct%",
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldLiquidity,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            GradedSlabImage(
                cardName = name,
                grade = grade,
                certNumber = "",
                imageUrl = imageUrl
            )

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = setName,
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
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "ราคาขาย (0% Fee)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = formatMoney(priceUsd, currency),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "FMV",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = formatMoney(fmvUsd, currency),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (isOwn) {
                OutlinedButton(
                    onClick = onPrimaryClick,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, RoseAlert.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .minimumInteractiveComponentSize()
                        .testTag(testTag)
                ) {
                    Text("ยกเลิกรายการของคุณ", style = MaterialTheme.typography.labelLarge, color = RoseAlert)
                }
            } else {
                Button(
                    onClick = onPrimaryClick,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .minimumInteractiveComponentSize()
                        .testTag(testTag)
                ) {
                    Text(
                        text = "ซื้อเข้าคลังทันที (${formatMoney(priceUsd, currency)})",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
                    )
                }
            }
        }
    }
}
