package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Pending
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warehouse
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.BrandAccent
import com.example.data.model.KycStatus
import com.example.data.model.PayoutKycProfile
import com.example.data.model.UserProfile
import com.example.data.model.WhiteLabelConfig
import com.example.data.network.CommercialConfigStatus
import com.example.data.network.GroundedCatalog
import com.example.ui.components.formatMoney
import com.example.ui.theme.EmeraldLiquidity
import com.example.ui.theme.HoloCyan
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PsaGold
import com.example.ui.theme.PsaGoldLight
import com.example.ui.theme.VaultBorder
import com.example.ui.theme.VaultObsidian
import com.example.ui.theme.VaultSlate
import com.example.ui.theme.VaultSurfaceHigh
import com.example.ui.viewmodel.ApiSyncStatus
import kotlin.math.roundToLong

@Composable
fun WhiteLabelScreen(
    profile: UserProfile,
    whiteLabel: WhiteLabelConfig,
    kycProfile: PayoutKycProfile,
    apiSyncStatus: ApiSyncStatus,
    poolSize: Int,
    initialPoolJson: String,
    onSaveWhiteLabel: (
        brandName: String,
        brandSlug: String,
        tagline: String,
        accent: BrandAccent,
        partnerVault: String,
        webhookUrl: String,
        buybackRatePct: Long,
        sellerFeePct: Long
    ) -> Unit,
    onTestWebhook: (String) -> Unit,
    onExportTenantJson: () -> String,
    onExportPoolJson: () -> String,
    onImportPoolJson: (String) -> Unit,
    onOpenWalletKyc: () -> Unit,
    onOpenLegal: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var brandName by remember(whiteLabel) { mutableStateOf(whiteLabel.brandName) }
    var brandSlug by remember(whiteLabel) { mutableStateOf(whiteLabel.brandSlug) }
    var tagline by remember(whiteLabel) { mutableStateOf(whiteLabel.tagline) }
    var selectedAccent by remember(whiteLabel) { mutableStateOf(BrandAccent.fromRaw(whiteLabel.accentKey)) }
    var partnerVault by remember(whiteLabel) { mutableStateOf(whiteLabel.partnerVault) }
    var webhookUrl by remember(whiteLabel) { mutableStateOf(whiteLabel.webhookUrl) }
    var buybackRatePct by remember(whiteLabel) { mutableLongStateOf(whiteLabel.buybackRatePct) }
    var sellerFeePct by remember(whiteLabel) { mutableLongStateOf(whiteLabel.sellerFeePct) }

    var poolJsonText by remember { mutableStateOf(initialPoolJson) }
    val clipboard = LocalClipboardManager.current

    LaunchedEffect(initialPoolJson) {
        if (poolJsonText.isBlank()) {
            poolJsonText = initialPoolJson
        }
    }

    val isLiveWebhook = webhookUrl.trim().startsWith("https://") && !webhookUrl.contains("example.com", ignoreCase = true)
    val isLiveGateway = CommercialConfigStatus.isLiveBackendConfigured()
    val hasKyc = kycProfile.kycStatus != KycStatus.UNVERIFIED.name && kycProfile.accountHolderName.isNotBlank()
    val hasTerms = profile.termsVersion.isNotBlank()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 0. Commercial Launch Readiness Checklist
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = VaultSlate,
                border = BorderStroke(1.dp, EmeraldLiquidity.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = EmeraldLiquidity)
                        Text(
                            text = "สถานะความพร้อมเปิดขายเชิงพาณิชย์",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    ReadinessRow(
                        title = "1. Provably Fair SHA-256 RNG & Audit Log",
                        ready = true,
                        statusText = "พร้อมใช้งาน"
                    )
                    ReadinessRow(
                        title = "2. บัญชีรับเงิน & KYC สำหรับถอนรายได้",
                        ready = hasKyc,
                        statusText = if (hasKyc) KycStatus.fromRaw(kycProfile.kycStatus).labelTh else "แตะเพื่อตั้งค่า",
                        onClick = onOpenWalletKyc
                    )
                    ReadinessRow(
                        title = "3. Payment Gateway (PromptPay / Card)",
                        ready = isLiveGateway,
                        statusText = if (isLiveGateway) "Live API เชื่อมแล้ว" else "Sandbox (ตั้งค่าใน Secrets)",
                        onClick = onOpenWalletKyc
                    )
                    ReadinessRow(
                        title = "4. Partner Dropship Webhook (HTTPS)",
                        ready = isLiveWebhook,
                        statusText = if (isLiveWebhook) "Live HTTPS" else "Sandbox URL"
                    )
                    ReadinessRow(
                        title = "5. ข้อตกลงกฎหมาย & ความโปร่งใส (18+ / PDPA)",
                        ready = hasTerms,
                        statusText = if (hasTerms) "v${profile.termsVersion}" else "แตะเพื่อยืนยัน",
                        onClick = onOpenLegal
                    )
                    val synced = apiSyncStatus as? ApiSyncStatus.Synced
                    val onePieceReady = (synced?.onePieceLiveCount ?: 0) > 0
                    val sportsTokenReady = CommercialConfigStatus.isSportsCardsProConfigured()
                    ReadinessRow(
                        title = "6. One Piece Live API (optcgapi.com)",
                        ready = onePieceReady,
                        statusText = if (onePieceReady) "Live ${synced?.onePieceLiveCount} ใบ" else "Curated OP Pool"
                    )
                    ReadinessRow(
                        title = "7. Sports Cards API (SportsCardsPro)",
                        ready = sportsTokenReady,
                        statusText = if (sportsTokenReady) "Token เชื่อมแล้ว" else "Pool + ใส่ Token ใน Secrets"
                    )
                }
            }
        }
        // 1. Live White-Label Storefront Preview & Brand Studio
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = VaultSlate,
                border = BorderStroke(1.dp, VaultBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Storefront,
                            contentDescription = null,
                            tint = selectedAccent.color
                        )
                        Text(
                            text = "White-Label Mystery Box Studio",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Text(
                        text = "สร้างแบรนด์ตู้สุ่มของคุณเอง ปรับแต่งธีมสี โดเมนหน้าร้าน และเชื่อมต่อคลังสินค้าพาร์ทเนอร์โดยไม่ต้องสต็อกการ์ด",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Live Storefront Preview Box
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = VaultObsidian,
                        border = BorderStroke(1.5.dp, selectedAccent.color.copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .background(
                                    Brush.linearGradient(
                                        listOf(selectedAccent.color.copy(alpha = 0.22f), VaultObsidian)
                                    )
                                )
                                .padding(14.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "LIVE STOREFRONT PREVIEW",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = selectedAccent.color
                                )
                                Text(
                                    text = brandName.ifBlank { "CardVault" },
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White
                                )
                                Text(
                                    text = "https://${brandSlug.ifBlank { "cardvault.mysterybox.th" }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HoloCyan
                                )
                                Text(
                                    text = tagline.ifBlank { "Zero-Stock Graded Slab Mystery Box" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = brandName,
                        onValueChange = { brandName = it.take(40) },
                        label = { Text("ชื่อแบรนด์ Mystery Box (Brand Name)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("whitelabel_brand_name_input")
                    )

                    OutlinedTextField(
                        value = brandSlug,
                        onValueChange = { brandSlug = it.take(60) },
                        label = { Text("โดเมน / Storefront URL") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("whitelabel_slug_input")
                    )

                    OutlinedTextField(
                        value = tagline,
                        onValueChange = { tagline = it.take(120) },
                        label = { Text("คำโปรยหน้าร้าน (Tagline)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("whitelabel_tagline_input")
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "สีธีมแบรนด์หลัก (Brand Accent)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            BrandAccent.entries.forEach { accent ->
                                val selected = accent == selectedAccent
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(accent.color)
                                        .border(
                                            width = if (selected) 3.dp else 1.dp,
                                            color = if (selected) Color.White else VaultBorder,
                                            shape = CircleShape
                                        )
                                        .clickable { selectedAccent = accent }
                                        .testTag("accent_${accent.name.lowercase()}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = accent.label,
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("อัตรารับซื้อคืนทันที (Instant Buyback)", style = MaterialTheme.typography.bodySmall)
                            Text("${buybackRatePct}% FMV", style = MaterialTheme.typography.labelLarge, color = EmeraldLiquidity)
                        }
                        Slider(
                            value = buybackRatePct.toFloat(),
                            onValueChange = { buybackRatePct = it.roundToLong().coerceIn(70L, 95L) },
                            valueRange = 70f..95f,
                            colors = SliderDefaults.colors(
                                thumbColor = EmeraldLiquidity,
                                activeTrackColor = EmeraldLiquidity
                            )
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("ค่าธรรมเนียมผู้ขาย P2P (Seller Fee)", style = MaterialTheme.typography.bodySmall)
                            Text("${sellerFeePct}%", style = MaterialTheme.typography.labelLarge, color = PsaGold)
                        }
                        Slider(
                            value = sellerFeePct.toFloat(),
                            onValueChange = { sellerFeePct = it.roundToLong().coerceIn(1L, 15L) },
                            valueRange = 1f..15f,
                            colors = SliderDefaults.colors(
                                thumbColor = PsaGold,
                                activeTrackColor = PsaGold
                            )
                        )
                    }
                }
            }
        }

        // 2. Partner Warehouse & Fulfillment Webhook Configuration
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = VaultSlate,
                border = BorderStroke(1.dp, VaultBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Warehouse,
                            contentDescription = null,
                            tint = PsaGold
                        )
                        Text(
                            text = "คลังสินค้าพาร์ทเนอร์ (Partner Vault & Dropship)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        GroundedCatalog.PARTNER_VAULTS.chunked(2).forEach { rowVaults ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowVaults.forEach { vaultOption ->
                                    FilterChip(
                                        selected = partnerVault == vaultOption,
                                        onClick = { partnerVault = vaultOption },
                                        label = {
                                            Text(
                                                text = vaultOption,
                                                style = MaterialTheme.typography.labelMedium,
                                                maxLines = 1
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = selectedAccent.color,
                                            selectedLabelColor = Color.White
                                        ),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = webhookUrl,
                        onValueChange = { webhookUrl = it.take(200) },
                        label = { Text("Partner Fulfillment Webhook Endpoint") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("whitelabel_webhook_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onTestWebhook(webhookUrl) },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, VaultBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("test_webhook_button")
                        ) {
                            Icon(Icons.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("ทดสอบยิง Webhook", style = MaterialTheme.typography.labelMedium)
                        }

                        OutlinedButton(
                            onClick = {
                                val tenantJson = onExportTenantJson()
                                clipboard.setText(AnnotatedString(tenantJson))
                                onNotify("คัดลอก White-Label Tenant Config JSON แล้ว")
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, VaultBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("export_tenant_button")
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Export Tenant", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    Button(
                        onClick = {
                            onSaveWhiteLabel(
                                brandName,
                                brandSlug,
                                tagline,
                                selectedAccent,
                                partnerVault,
                                webhookUrl,
                                buybackRatePct,
                                sellerFeePct
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = selectedAccent.color),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("save_whitelabel_button")
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("บันทึกการตั้งค่า White-Label & คลังพาร์ทเนอร์", color = Color.White)
                    }
                }
            }
        }

        // 3. Zero-Stock Architecture & Live Margin Metrics
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = VaultSlate,
                border = BorderStroke(1.dp, VaultBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Layers,
                            contentDescription = null,
                            tint = HoloCyan
                        )
                        Text(
                            text = "โครงสร้างธุรกิจไร้สต็อก (Zero-Stock Architecture)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    val spreadPct = 100L - buybackRatePct
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MetricTile(
                            label = "ซองที่เปิดสะสม",
                            value = "${profile.totalPacksOpened} ซอง",
                            accent = HoloCyan,
                            modifier = Modifier.weight(1f)
                        )
                        MetricTile(
                            label = "ยอดเปิดซองรวม",
                            value = formatMoney(profile.totalSpentUsd, profile.currency),
                            accent = PsaGold,
                            modifier = Modifier.weight(1f)
                        )
                        MetricTile(
                            label = "Liquidity Spread",
                            value = "$spreadPct% + ${sellerFeePct}%",
                            accent = EmeraldLiquidity,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    ArchitecturePillar(
                        step = "1. Multi-Partner Price & Image APIs",
                        description = "ดึงข้อมูลจริงจาก Pokémon TCG API (pokemontcg.io), One Piece OPTCG API (optcgapi.com) และ SportsCardsPro API (รวม $poolSize ใบใน Pool)"
                    )
                    ArchitecturePillar(
                        step = "2. Buyback ${buybackRatePct}% + P2P Fee ${sellerFeePct}%",
                        description = "ผู้เล่น ~70-80% เลือกขายคืนทันทีที่ ${buybackRatePct}% FMV ทำให้ร้านได้ส่วนต่างสภาพคล่อง $spreadPct% + ค่าธรรมเนียม P2P โดยไม่ต้องส่งของ"
                    )
                    ArchitecturePillar(
                        step = "3. Partner Vault & Dropship Webhook",
                        description = "เมื่อมีการกดเบิกของจริง ระบบจะส่งคำสั่งพร้อม HMAC Signature ไปยัง $partnerVault เพื่อแพ็กกันกระแทกและจัดส่งตรงถึงลูกค้า"
                    )
                    val simGrossUsd = 5000.0 // 100 packs @ $50 avg
                    val estMdrUsd = simGrossUsd * 0.018
                    val estSpreadUsd = (simGrossUsd * 0.75) * ((100L - buybackRatePct) / 100.0)
                    val estP2pFeeUsd = (simGrossUsd * 0.25) * (sellerFeePct / 100.0)
                    val estNetUsd = (estSpreadUsd + estP2pFeeUsd - estMdrUsd).coerceAtLeast(0.0)
                    ArchitecturePillar(
                        step = "4. ประมาณการกำไรสุทธิต่อ 100 ซอง (หลังหัก Payment MDR ~1.8%)",
                        description = "ส่วนต่าง Buyback (${formatMoney(estSpreadUsd, profile.currency)}) + ค่าธรรมเนียม P2P (${formatMoney(estP2pFeeUsd, profile.currency)}) − MDR (${formatMoney(estMdrUsd, profile.currency)}) = กำไรประมาณ ${formatMoney(estNetUsd, profile.currency)}"
                    )
                }
            }
        }

        // 4. Supplier JSON Pool Importer / Exporter
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = VaultSlate,
                border = BorderStroke(1.dp, VaultBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Code,
                            contentDescription = null,
                            tint = EmeraldLiquidity
                        )
                        Column {
                            Text(
                                text = "นำเข้า Pool การ์ดของร้าน/พาร์ทเนอร์ (JSON)",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "แก้ไขหรือวางรายการการ์ดจากซัพพลายเออร์เพื่อใช้สุ่มในตู้ทันที",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    OutlinedTextField(
                        value = poolJsonText,
                        onValueChange = { poolJsonText = it },
                        textStyle = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = MonoFontFamily,
                            color = EmeraldLiquidity
                        ),
                        minLines = 6,
                        maxLines = 10,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pool_json_editor")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val exported = onExportPoolJson()
                                poolJsonText = exported
                                clipboard.setText(AnnotatedString(exported))
                                onNotify("คัดลอกและส่งออก Pool JSON แล้ว")
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, VaultBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("export_pool_button")
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Export Pool", style = MaterialTheme.typography.labelMedium)
                        }

                        Button(
                            onClick = { onImportPoolJson(poolJsonText) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("import_pool_button")
                        ) {
                            Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("อัปเดต Pool การ์ด", style = MaterialTheme.typography.labelMedium, color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = VaultObsidian,
        border = BorderStroke(1.dp, VaultBorder.copy(alpha = 0.7f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = accent
            )
        }
    }
}

@Composable
private fun ArchitecturePillar(
    step: String,
    description: String
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = VaultSurfaceHigh.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, VaultBorder.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = step,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ReadinessRow(
    title: String,
    ready: Boolean,
    statusText: String,
    onClick: (() -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = VaultObsidian,
        border = BorderStroke(1.dp, if (ready) EmeraldLiquidity.copy(alpha = 0.5f) else VaultBorder),
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = if (ready) Icons.Filled.CheckCircle else Icons.Filled.Pending,
                    contentDescription = null,
                    tint = if (ready) EmeraldLiquidity else PsaGold,
                    modifier = Modifier.size(18.dp)
                )
                Text(title, style = MaterialTheme.typography.bodySmall, color = Color.White)
            }
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelSmall,
                color = if (ready) EmeraldLiquidity else PsaGoldLight
            )
        }
    }
}
