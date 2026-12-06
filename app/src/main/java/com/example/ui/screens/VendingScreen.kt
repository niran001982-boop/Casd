package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.example.data.model.PackDefinition
import com.example.data.model.PullHistoryItem
import com.example.data.model.UserProfile
import com.example.data.model.WhiteLabelConfig
import com.example.data.network.CommercialConfigStatus
import com.example.data.network.GroundedCatalog
import com.example.ui.components.FallbackSlabArtwork
import com.example.ui.components.formatMoney
import com.example.ui.theme.EmeraldLiquidity
import com.example.ui.theme.HoloCyan
import com.example.ui.theme.PsaGold
import com.example.ui.theme.PsaGoldLight
import com.example.ui.theme.VaultBorder
import com.example.ui.theme.VaultObsidian
import com.example.ui.theme.VaultSlate
import com.example.ui.theme.VaultSurfaceHigh
import com.example.ui.viewmodel.ApiSyncStatus

@Composable
fun VendingScreen(
    profile: UserProfile,
    whiteLabel: WhiteLabelConfig,
    apiSyncStatus: ApiSyncStatus,
    pullHistory: List<PullHistoryItem>,
    onSyncApi: () -> Unit,
    onShowOdds: (PackDefinition) -> Unit,
    onOpenPack: (PackDefinition) -> Unit,
    onInspectPull: (PullHistoryItem) -> Unit,
    onOpenLegal: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedPackCategory by remember { mutableStateOf("ALL") }
    val filteredPacks = remember(selectedPackCategory) {
        if (selectedPackCategory == "ALL") {
            GroundedCatalog.PACKS
        } else {
            GroundedCatalog.PACKS.filter { it.category == selectedPackCategory || it.category == "ALL" }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (profile.termsVersion.isBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = PsaGold.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, PsaGold.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenLegal() }
                        .testTag("compliance_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Filled.Gavel, contentDescription = null, tint = PsaGold)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("ยืนยันอายุ 18+ และข้อตกลงการใช้งานพาณิชย์", style = MaterialTheme.typography.labelLarge, color = PsaGoldLight)
                            Text("แตะเพื่ออ่านนโยบายการฝากการ์ดจริง, Odds และ PDPA", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        item {
            HeroBannerCard(
                whiteLabel = whiteLabel,
                apiSyncStatus = apiSyncStatus,
                onSyncApi = onSyncApi
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "ALL" to "ทุกหมวด (${GroundedCatalog.PACKS.size})",
                    "Pokémon" to "Pokémon",
                    "One Piece" to "One Piece TCG",
                    "Sports" to "Sports Cards"
                ).forEach { (key, label) ->
                    FilterChip(
                        selected = selectedPackCategory == key,
                        onClick = { selectedPackCategory = key },
                        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier.testTag("vending_cat_${key.lowercase().replace(" ", "_")}")
                    )
                }
            }
        }

        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val columns = when {
                    maxWidth >= 900.dp -> 4
                    maxWidth >= 560.dp -> 2
                    else -> 1
                }
                val rows = filteredPacks.chunked(columns)
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    rows.forEach { rowPacks ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            rowPacks.forEach { pack ->
                                PackCard(
                                    pack = pack,
                                    currency = profile.currency,
                                    onShowOdds = { onShowOdds(pack) },
                                    onOpenPack = { onOpenPack(pack) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(columns - rowPacks.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        item {
            PullHistorySection(
                history = pullHistory,
                currency = profile.currency,
                onInspectPull = onInspectPull
            )
        }
    }
}

@Composable
private fun HeroBannerCard(
    whiteLabel: WhiteLabelConfig,
    apiSyncStatus: ApiSyncStatus,
    onSyncApi: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = VaultSlate,
        border = BorderStroke(1.dp, VaultBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                            VaultSlate,
                            VaultObsidian
                        )
                    )
                )
                .padding(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(EmeraldLiquidity)
                        )
                        Text(
                            text = "${whiteLabel.brandName} • ${whiteLabel.partnerVault}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Text(
                    text = "เปิดซองการ์ดดิจิทัล รับสิทธิ์ความเป็นเจ้าของการ์ดจริง 1:1",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = "สุ่มได้การ์ดราคาดี สามารถกดขายคืนทันที (${whiteLabel.buybackRatePct}% FMV), เก็บเข้าคลังเพื่อตั้งขาย P2P (ค่าธรรมเนียม ${whiteLabel.sellerFeePct}%) หรือสั่งเบิกส่งตรงจากคลังพาร์ทเนอร์ (Dropship)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = VaultObsidian.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, VaultBorder.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            when (apiSyncStatus) {
                                ApiSyncStatus.Syncing -> {
                                    CircularProgressIndicator(
                                        strokeWidth = 2.dp,
                                        color = PsaGold,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "กำลังซิงก์ Pokémon + One Piece + Sports APIs...",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                is ApiSyncStatus.Synced -> {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(EmeraldLiquidity)
                                    )
                                    val sportsLabel = if (apiSyncStatus.sportsLiveCount > 0) {
                                        "Sports ${apiSyncStatus.sportsLiveCount}"
                                    } else if (CommercialConfigStatus.isSportsCardsProConfigured()) {
                                        "Sports 0"
                                    } else {
                                        "Sports Pool"
                                    }
                                    Text(
                                        text = "Live: Pokémon ${apiSyncStatus.pokemonLiveCount} • OP ${apiSyncStatus.onePieceLiveCount} • $sportsLabel (รวม ${apiSyncStatus.totalPoolSize})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = EmeraldLiquidity,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                is ApiSyncStatus.Fallback -> {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(HoloCyan)
                                    )
                                    Text(
                                        text = "ใช้ Pool พาร์ทเนอร์ที่บันทึกไว้ (${apiSyncStatus.totalPoolSize} ใบ)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = HoloCyan,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = onSyncApi,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, VaultBorder),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("sync_api_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "ดึงข้อมูล Live API",
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text("ซิงก์ API", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PackCard(
    pack: PackDefinition,
    currency: String,
    onShowOdds: () -> Unit,
    onOpenPack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accentColor = Color(pack.accentHex)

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
                Surface(
                    shape = CircleShape,
                    color = accentColor.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = pack.badge,
                        style = MaterialTheme.typography.labelMedium,
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                TextButton(
                    onClick = onShowOdds,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("odds_button_${pack.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "ดูโอกาสออก",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.76f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(VaultObsidian)
            ) {
                Image(
                    painter = painterResource(id = pack.imageRes),
                    contentDescription = pack.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = pack.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = pack.subtitle,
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
                        text = "ต่ำสุด ${formatMoney(pack.floorUsd, currency)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "สูงสุด ${formatMoney(pack.ceilingUsd, currency)}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = PsaGoldLight
                    )
                }
            }

            Button(
                onClick = onOpenPack,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("open_pack_${pack.id}")
            ) {
                Text(
                    text = "เปิดซอง • ${formatMoney(pack.priceUsd, currency)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun PullHistorySection(
    history: List<PullHistoryItem>,
    currency: String,
    onInspectPull: (PullHistoryItem) -> Unit
) {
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "ประวัติการสุ่มในคลังคลาวด์",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (history.isNotEmpty()) {
                    val totalFmv = history.sumOf { it.fmvUsd }
                    Text(
                        text = "${history.size} ซอง • FMV ${formatMoney(totalFmv, currency)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = EmeraldLiquidity
                    )
                }
            }

            if (history.isEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(VaultSurfaceHigh.copy(alpha = 0.5f))
                        .padding(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Style,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "ยังไม่มีการสุ่ม กดเลือกซองด้านบนเพื่อเริ่มสุ่มการ์ดใบแรกของคุณ",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    history.take(8).forEach { item ->
                        Surface(
                            onClick = { onInspectPull(item) },
                            shape = RoundedCornerShape(14.dp),
                            color = VaultObsidian,
                            border = BorderStroke(1.dp, VaultBorder.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pull_history_${item.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 44.dp, height = 58.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(VaultSurfaceHigh)
                                ) {
                                    if (item.imageUrl.isNotBlank()) {
                                        SubcomposeAsyncImage(
                                            model = item.imageUrl,
                                            contentDescription = item.cardName,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.fillMaxSize(),
                                            error = { FallbackSlabArtwork(item.cardName, item.grade) }
                                        )
                                    } else {
                                        FallbackSlabArtwork(item.cardName, item.grade)
                                    }
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = item.cardName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${item.grade} • FMV ${formatMoney(item.fmvUsd, currency)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = PsaGoldLight
                                    )
                                    Text(
                                        text = item.resolution,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = EmeraldLiquidity,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Surface(
                                    shape = CircleShape,
                                    color = HoloCyan.copy(alpha = 0.14f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.VerifiedUser,
                                            contentDescription = "ตรวจสอบความโปร่งใส",
                                            tint = HoloCyan,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = "Fair",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = HoloCyan
                                        )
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
