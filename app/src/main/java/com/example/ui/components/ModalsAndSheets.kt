package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.commercial.ProvablyFairEngine
import com.example.data.model.KycStatus
import com.example.data.model.PackDefinition
import com.example.data.model.PayoutKycProfile
import com.example.data.model.PendingPull
import com.example.data.model.PullHistoryItem
import com.example.data.model.UserProfile
import com.example.data.model.VaultCard
import com.example.data.model.WithdrawalRequest
import com.example.data.network.CommercialConfigStatus
import com.example.data.network.LivePaymentResult
import com.example.ui.theme.EmeraldLiquidity
import com.example.ui.theme.HoloCyan
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PsaGold
import com.example.ui.theme.PsaGoldLight
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.VaultBorder
import com.example.ui.theme.VaultObsidian
import com.example.ui.theme.VaultSlate
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun PackOddsDialog(
    pack: PackDefinition,
    currency: String,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = VaultSlate,
            border = BorderStroke(1.dp, VaultBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${pack.name} — โอกาสออก",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "ปิดหน้าต่าง")
                    }
                }

                Text(
                    text = "ราคาเปิดซอง ${formatMoney(pack.priceUsd, currency)} • ขั้นต่ำ ${formatMoney(pack.floorUsd, currency)} • สูงสุด ${formatMoney(pack.ceilingUsd, currency)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                pack.bands.forEach { band ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = VaultObsidian,
                        border = BorderStroke(1.dp, VaultBorder.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(band.label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                Text("${band.probPct}%", style = MaterialTheme.typography.labelLarge, color = HoloCyan)
                            }
                            LinearProgressIndicator(
                                progress = { band.probPct / 100f },
                                color = EmeraldLiquidity,
                                trackColor = VaultSlate,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(CircleShape)
                            )
                        }
                    }
                }

                Text(
                    text = "สุ่มด้วยระบบ Provably Fair (SHA-256 + HMAC) ตรวจสอบย้อนหลังได้ทุกซอง",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldLiquidity
                )

                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("ปิดหน้าต่าง")
                }
            }
        }
    }
}

@Composable
fun FairnessProofDialog(
    pull: PullHistoryItem,
    currency: String,
    onDismiss: () -> Unit
) {
    val (verified, computedRoll) = remember(pull) {
        ProvablyFairEngine.verify(
            serverSeed = pull.serverSeed,
            expectedHash = pull.serverSeedHash,
            clientSeed = pull.clientSeed,
            nonce = pull.nonce
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = VaultSlate,
            border = BorderStroke(1.dp, VaultBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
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
                        Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = EmeraldLiquidity)
                        Text("Provably Fair Proof", style = MaterialTheme.typography.titleMedium)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "ปิดหน้าต่าง")
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (verified) EmeraldLiquidity.copy(alpha = 0.14f) else RoseAlert.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, if (verified) EmeraldLiquidity else RoseAlert),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = if (verified) EmeraldLiquidity else RoseAlert
                        )
                        Text(
                            text = if (verified) {
                                "ยืนยันความโปร่งใส SHA-256 & HMAC ตรงกัน 100%"
                            } else {
                                "รายการเก่าก่อนเปิดใช้ระบบ Provably Fair"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = if (verified) EmeraldLiquidity else RoseAlert
                        )
                    }
                }

                ProofField("การ์ดที่สุ่มได้", "${pull.cardName} (${pull.grade})")
                ProofField("Cert Number & FMV", "${pull.certNumber.ifBlank { "-" }} • ${formatMoney(pull.fmvUsd, currency)}")
                ProofField("Server Seed Hash (Commit)", pull.serverSeedHash.ifBlank { "-" }, mono = true)
                ProofField("Server Seed (Revealed)", pull.serverSeed.ifBlank { "-" }, mono = true)
                ProofField("Client Seed & Nonce", "${pull.clientSeed.ifBlank { "-" }} (Nonce #${pull.nonce})", mono = true)
                ProofField("HMAC Roll Value (0 - 99.99)", "%.4f (ตรวจซ้ำ: %.4f)".format(pull.rollValue, computedRoll), mono = true)

                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("ปิดหน้าต่าง")
                }
            }
        }
    }
}

@Composable
private fun ProofField(label: String, value: String, mono: Boolean = false) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = VaultObsidian,
        border = BorderStroke(1.dp, VaultBorder.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = if (mono) MonoFontFamily else MaterialTheme.typography.bodySmall.fontFamily
                ),
                color = if (mono) HoloCyan else Color.White
            )
        }
    }
}

@Composable
fun PackRipAndRevealDialog(
    pack: PackDefinition,
    isRipping: Boolean,
    pendingPull: PendingPull,
    currency: String,
    buybackRatePct: Long,
    soundEnabled: Boolean,
    onBuyback: () -> Unit,
    onKeepVault: () -> Unit,
    onListMarket: () -> Unit
) {
    LaunchedEffect(isRipping) {
        if (isRipping) {
            playSoundEffect(soundEnabled, android.media.ToneGenerator.TONE_PROP_BEEP2)
        } else {
            val isHit = pendingPull.fmvUsd >= pack.priceUsd * 1.4
            playSoundEffect(
                soundEnabled,
                if (isHit) android.media.ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD else android.media.ToneGenerator.TONE_PROP_ACK
            )
        }
    }

    Dialog(
        onDismissRequest = { /* User must choose post-pull resolution */ },
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (isRipping) {
                val transition = rememberInfiniteTransition(label = "rip")
                val shakeRot by transition.animateFloat(
                    initialValue = -5f,
                    targetValue = 5f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(120, easing = LinearEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "shake"
                )
                val scale by transition.animateFloat(
                    initialValue = 0.98f,
                    targetValue = 1.05f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(180, easing = LinearEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "scale"
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                    modifier = Modifier.padding(24.dp)
                ) {
                    Image(
                        painter = painterResource(id = pack.imageRes),
                        contentDescription = pack.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(width = 200.dp, height = 270.dp)
                            .graphicsLayer {
                                rotationZ = shakeRot
                                scaleX = scale
                                scaleY = scale
                            }
                            .clip(RoundedCornerShape(20.dp))
                    )
                    Text(
                        text = "กำลังฉีกซอง & คำนวณ HMAC Provably Fair...",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Hash: ${pendingPull.serverSeedHash.take(18)}...",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                        color = HoloCyan
                    )
                }
            } else {
                val isBigHit = pendingPull.fmvUsd >= pack.priceUsd * 1.4
                val multiplier = "%.2fx".format(pendingPull.fmvUsd / pack.priceUsd)

                Box(modifier = Modifier.fillMaxWidth()) {
                    if (isBigHit) {
                        ConfettiOverlay(modifier = Modifier.matchParentSize())
                    }

                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = VaultSlate,
                        border = BorderStroke(1.5.dp, if (isBigHit) PsaGold else VaultBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            val badgeColor = when (pendingPull.tier) {
                                "Grail" -> PsaGold
                                "Chase" -> Color(0xFFA855F7)
                                "Uncommon" -> HoloCyan
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            Surface(
                                shape = CircleShape,
                                color = badgeColor.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = "${pendingPull.tier.uppercase()} PULL • $multiplier",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = badgeColor,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                                )
                            }

                            GradedSlabImage(
                                cardName = pendingPull.cardName,
                                grade = pendingPull.grade,
                                certNumber = pendingPull.certNumber,
                                imageUrl = pendingPull.imageUrl,
                                showSheen = true,
                                modifier = Modifier.width(220.dp)
                            )

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = pendingPull.cardName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "${pendingPull.setName} • ${pendingPull.partnerVault}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Nonce #${pendingPull.nonce} • Roll ${"%.2f".format(pendingPull.rollValue)}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                    color = HoloCyan
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = VaultObsidian,
                                border = BorderStroke(1.dp, VaultBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("มูลค่าตลาด (FMV)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(formatMoney(pendingPull.fmvUsd, currency), style = MaterialTheme.typography.titleMedium, color = Color.White)
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("ข้อเสนอซื้อคืน ($buybackRatePct%)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(formatMoney(pendingPull.buybackUsd, currency), style = MaterialTheme.typography.titleMedium, color = EmeraldLiquidity)
                                    }
                                }
                            }

                            Button(
                                onClick = {
                                    playSoundEffect(soundEnabled, android.media.ToneGenerator.TONE_PROP_BEEP)
                                    onBuyback()
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldLiquidity),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("reveal_buyback_button")
                            ) {
                                Icon(Icons.Filled.AttachMoney, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "ขายคืนทันที รับ ${formatMoney(pendingPull.buybackUsd, currency)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = onKeepVault,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .minimumInteractiveComponentSize()
                                        .testTag("reveal_vault_button")
                                ) {
                                    Icon(Icons.Filled.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("เก็บเข้าคลังฟรี", style = MaterialTheme.typography.labelMedium, color = Color.White)
                                }

                                OutlinedButton(
                                    onClick = onListMarket,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, VaultBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .minimumInteractiveComponentSize()
                                        .testTag("reveal_list_button")
                                ) {
                                    Icon(Icons.Filled.LocalOffer, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("ตั้งขาย P2P", style = MaterialTheme.typography.labelMedium)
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
private fun ConfettiOverlay(modifier: Modifier = Modifier) {
    val particles = remember {
        List(36) {
            Triple(
                Random.nextFloat(),
                Random.nextFloat() * 360f,
                listOf(PsaGold, EmeraldLiquidity, HoloCyan, Color(0xFFA855F7), Color.White).random()
            )
        }
    }
    val anim = rememberInfiniteTransition(label = "confetti")
    val progress by anim.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing)),
        label = "fall"
    )

    Canvas(modifier = modifier) {
        particles.forEachIndexed { idx, (xRatio, angle, color) ->
            val x = size.width * xRatio + sin(progress * 6.28f + idx) * 24f
            val y = ((progress + idx * 0.08f) % 1f) * size.height
            drawCircle(
                color = color.copy(alpha = 0.85f),
                radius = 5f + (idx % 4),
                center = Offset(x, y + cos(angle) * 8f)
            )
        }
    }
}

@Composable
fun WalletAndPayoutDialog(
    profile: UserProfile,
    kycProfile: PayoutKycProfile,
    withdrawals: List<WithdrawalRequest>,
    livePaymentResult: LivePaymentResult?,
    onSandboxTopUp: (Double) -> Unit,
    onRequestLiveCharge: (Double, String) -> Unit,
    onSaveKyc: (holder: String, bank: String, account: String, promptPay: String, taxLast4: String) -> Unit,
    onRequestWithdrawal: (amountUsd: Double, method: String) -> Unit,
    onClearLivePayment: () -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val isLiveGatewayReady = CommercialConfigStatus.isLiveBackendConfigured()

    var holderName by remember(kycProfile) { mutableStateOf(kycProfile.accountHolderName) }
    var bankName by remember(kycProfile) { mutableStateOf(kycProfile.bankName.ifBlank { "Kasikornbank (KBANK)" }) }
    var accountNumber by remember(kycProfile) { mutableStateOf(kycProfile.accountNumberMasked) }
    var promptPayId by remember(kycProfile) { mutableStateOf(kycProfile.promptPayId) }
    var taxLast4 by remember(kycProfile) { mutableStateOf(kycProfile.taxIdLast4) }
    var withdrawAmountText by remember { mutableStateOf("25") }
    var withdrawMethod by remember { mutableStateOf("PromptPay") }
    var selectedChannel by remember { mutableStateOf("promptpay") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = VaultSlate,
            border = BorderStroke(1.dp, VaultBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "กระเป๋าเงิน & ชำระเงินพาณิชย์",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "ยอดคงเหลือ: ${formatMoney(profile.walletUsd, profile.currency)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = EmeraldLiquidity
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "ปิดหน้าต่าง")
                    }
                }

                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = VaultObsidian,
                    contentColor = Color.White,
                    modifier = Modifier.clip(RoundedCornerShape(12.dp))
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("เติมเงิน (Top-Up)") }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("ถอนเงิน & KYC") }
                    )
                }

                if (selectedTab == 0) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = VaultObsidian,
                        border = BorderStroke(1.dp, if (isLiveGatewayReady) EmeraldLiquidity else PsaGold.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = if (isLiveGatewayReady) {
                                    "LIVE GATEWAY READY (Omise / PromptPay / Card)"
                                } else {
                                    "SANDBOX MODE — เชื่อมต่อ Payment Gateway จริง"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isLiveGatewayReady) EmeraldLiquidity else PsaGoldLight
                            )
                            Text(
                                text = if (isLiveGatewayReady) {
                                    "ระบบเชื่อมต่อ Backend API สำหรับออก PromptPay QR และตัดบัตรจริงพร้อมแล้ว"
                                } else {
                                    "เพิ่ม COMMERCIAL_BACKEND_URL และ OMISE_PUBLIC_KEY ใน AI Studio Secrets panel เพื่อเปิดรับเงินจริงผ่าน PromptPay QR / บัตรเครดิต"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (isLiveGatewayReady) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = selectedChannel == "promptpay",
                                onClick = { selectedChannel = "promptpay" },
                                label = { Text("PromptPay QR") },
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = selectedChannel == "card",
                                onClick = { selectedChannel = "card" },
                                label = { Text("Credit / Debit") },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(50.0, 200.0, 1000.0).forEach { amt ->
                                Button(
                                    onClick = { onRequestLiveCharge(amt, selectedChannel) },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldLiquidity),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .minimumInteractiveComponentSize()
                                ) {
                                    Text("+$${amt.toInt()}", style = MaterialTheme.typography.labelLarge, color = Color.White)
                                }
                            }
                        }

                        livePaymentResult?.let { res ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = VaultObsidian,
                                border = BorderStroke(1.dp, HoloCyan),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text("Charge ID: ${res.chargeId} (${res.status})", style = MaterialTheme.typography.labelMedium, color = HoloCyan)
                                    Text(res.message, style = MaterialTheme.typography.bodySmall)
                                    OutlinedButton(onClick = onClearLivePayment, shape = RoundedCornerShape(10.dp)) {
                                        Text("ปิดสถานะการชำระเงิน")
                                    }
                                }
                            }
                        }
                    } else {
                        Text(
                            text = "เครดิตทดสอบ (Sandbox Test Credit)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(50.0, 200.0, 1000.0).forEach { amt ->
                                Button(
                                    onClick = {
                                        onSandboxTopUp(amt)
                                        onDismiss()
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .minimumInteractiveComponentSize()
                                        .testTag("topup_${amt.toInt()}")
                                ) {
                                    Text("+$${amt.toInt()}", style = MaterialTheme.typography.labelLarge, color = Color.White)
                                }
                            }
                        }
                    }
                } else {
                    val kycStatus = KycStatus.fromRaw(kycProfile.kycStatus)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = VaultObsidian,
                        border = BorderStroke(1.dp, VaultBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("สถานะบัญชี & KYC", style = MaterialTheme.typography.bodySmall)
                            Text(
                                text = kycStatus.labelTh,
                                style = MaterialTheme.typography.labelMedium,
                                color = when (kycStatus) {
                                    KycStatus.VERIFIED -> EmeraldLiquidity
                                    KycStatus.PENDING_REVIEW -> PsaGoldLight
                                    KycStatus.UNVERIFIED -> RoseAlert
                                }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = holderName,
                        onValueChange = { holderName = it.take(80) },
                        label = { Text("ชื่อ-นามสกุล เจ้าของบัญชี (ตรงกับบัตรประชาชน)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("kyc_holder_input")
                    )

                    OutlinedTextField(
                        value = bankName,
                        onValueChange = { bankName = it.take(60) },
                        label = { Text("ธนาคาร (เช่น KBANK / SCB / BBL)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("kyc_bank_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = accountNumber,
                            onValueChange = { accountNumber = it.take(24) },
                            label = { Text("เลขบัญชีธนาคาร") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("kyc_account_input")
                        )
                        OutlinedTextField(
                            value = taxLast4,
                            onValueChange = { taxLast4 = it.filter { ch -> ch.isDigit() }.take(4) },
                            label = { Text("เลขบัตร 4 หลักท้าย") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(0.75f).testTag("kyc_tax4_input")
                        )
                    }

                    OutlinedTextField(
                        value = promptPayId,
                        onValueChange = { promptPayId = it.take(32) },
                        label = { Text("PromptPay (เบอร์โทร / เลขประชาชน)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("kyc_promptpay_input")
                    )

                    OutlinedButton(
                        onClick = { onSaveKyc(holderName, bankName, accountNumber, promptPayId, taxLast4) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("save_kyc_button")
                    ) {
                        Text("บันทึกบัญชีรับเงิน & ส่งตรวจ KYC")
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = VaultObsidian,
                        border = BorderStroke(1.dp, VaultBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("แจ้งถอนเงิน (ขั้นต่ำ $10)", style = MaterialTheme.typography.titleSmall)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = withdrawMethod == "PromptPay",
                                    onClick = { withdrawMethod = "PromptPay" },
                                    label = { Text("PromptPay") },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.primary)
                                )
                                FilterChip(
                                    selected = withdrawMethod == "Bank Transfer",
                                    onClick = { withdrawMethod = "Bank Transfer" },
                                    label = { Text("โอนเข้าธนาคาร") },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.primary)
                                )
                            }
                            OutlinedTextField(
                                value = withdrawAmountText,
                                onValueChange = { withdrawAmountText = it },
                                label = { Text("จำนวนเงินที่ต้องการถอน (USD)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("withdraw_amount_input")
                            )
                            val wdAmt = withdrawAmountText.toDoubleOrNull() ?: 0.0
                            Button(
                                onClick = { onRequestWithdrawal(wdAmt, withdrawMethod) },
                                enabled = wdAmt >= 10.0 && profile.walletUsd >= wdAmt,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldLiquidity),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("request_withdraw_button")
                            ) {
                                Text("ส่งคำขอถอนเงิน $${"%.2f".format(wdAmt)}", color = Color.White)
                            }
                        }
                    }

                    if (withdrawals.isNotEmpty()) {
                        Text("ประวัติคำขอถอนเงิน (${withdrawals.size})", style = MaterialTheme.typography.labelLarge)
                        withdrawals.take(4).forEach { req ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = VaultObsidian,
                                border = BorderStroke(1.dp, VaultBorder.copy(alpha = 0.6f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text("${req.referenceCode} • ${req.payoutMethod}", style = MaterialTheme.typography.labelMedium)
                                        Text(req.destinationLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(formatMoney(req.amountUsd, profile.currency), style = MaterialTheme.typography.labelLarge, color = PsaGoldLight)
                                        Text(req.status, style = MaterialTheme.typography.labelSmall, color = EmeraldLiquidity)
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
fun LegalComplianceDialog(
    termsVersion: String,
    onAcceptTerms: () -> Unit,
    onDismiss: () -> Unit
) {
    val alreadyAccepted = termsVersion.isNotBlank()
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = VaultSlate,
            border = BorderStroke(1.dp, VaultBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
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
                        Icon(Icons.Filled.Gavel, contentDescription = null, tint = PsaGold)
                        Text("ข้อตกลง & ความโปร่งใสพาณิชย์", style = MaterialTheme.typography.titleMedium)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "ปิดหน้าต่าง")
                    }
                }

                CompliancePoint(
                    title = "1. การ์ดสะสมจริง & การเก็บรักษา (Physical Custody)",
                    detail = "ทุกรายการเปิดซองและการซื้อขาย P2P เป็นการโอนกรรมสิทธิ์การ์ดเกรดจริงที่ฝากเก็บในคลังพาร์ทเนอร์ (PSA Vault / Courtyard) ผู้ใช้สามารถเบิกส่งถึงบ้านได้จริงทุกใบ ไม่ใช่การพนันเงินสด"
                )
                CompliancePoint(
                    title = "2. ความโปร่งใสในการสุ่ม (Odds & Provably Fair)",
                    detail = "ทุกซองแสดงช่วงมูลค่าและอัตราส่วน % ชัดเจนก่อนเปิด พร้อมบันทึก SHA-256 Server Seed Hash, Client Seed และ Nonce เพื่อตรวจสอบย้อนหลังได้"
                )
                CompliancePoint(
                    title = "3. นโยบาย Buyback, P2P Fee และ PDPA",
                    detail = "การขายคืนทันทีคิดตามสัดส่วน FMV ที่แบรนด์กำหนด ค่าธรรมเนียม P2P หักจากผู้ขายเท่านั้น ข้อมูลที่อยู่จัดส่งและบัญชี KYC ถูกจำกัดสิทธิ์การเข้าถึงเฉพาะเจ้าของบัญชี"
                )
                CompliancePoint(
                    title = "4. ข้อกำหนดผู้ใช้งาน (18+ Collector Policy)",
                    detail = "ผู้ใช้งานต้องมีอายุ 18 ปีบริบูรณ์ขึ้นไป หรือได้รับความยินยอมจากผู้ปกครองในการทำธุรกรรมซื้อขายการ์ดสะสม"
                )

                if (alreadyAccepted) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = EmeraldLiquidity.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, EmeraldLiquidity),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "คุณได้ยอมรับข้อตกลงเวอร์ชัน $termsVersion เรียบร้อยแล้ว",
                            style = MaterialTheme.typography.labelLarge,
                            color = EmeraldLiquidity,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                    Button(onClick = onDismiss, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Text("ปิดหน้าต่าง")
                    }
                } else {
                    Button(
                        onClick = {
                            onAcceptTerms()
                            onDismiss()
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldLiquidity),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("accept_terms_button")
                    ) {
                        Text("ยืนยันอายุ 18+ และยอมรับข้อตกลง (2026.1)", color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun CompliancePoint(title: String, detail: String) {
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
            Text(title, style = MaterialTheme.typography.labelLarge, color = PsaGoldLight)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun ListMarketDialog(
    card: VaultCard,
    sellerFeePct: Long,
    currency: String,
    onConfirmList: (Double) -> Unit,
    onDismiss: () -> Unit
) {
    var priceText by remember(card) { mutableStateOf("%.2f".format(card.fmvUsd.coerceAtLeast(1.0))) }
    val priceUsd = priceText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val feeUsd = priceUsd * (sellerFeePct / 100.0)
    val netUsd = (priceUsd - feeUsd).coerceAtLeast(0.0)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = VaultSlate,
            border = BorderStroke(1.dp, VaultBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("ตั้งขายบนตลาด P2P", style = MaterialTheme.typography.titleMedium)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "ปิดหน้าต่าง")
                    }
                }

                Text(
                    text = "${card.name} (${card.grade})",
                    style = MaterialTheme.typography.bodySmall,
                    color = HoloCyan
                )

                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    label = { Text("ราคาตั้งขาย (USD)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("list_price_input")
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = VaultObsidian,
                    border = BorderStroke(1.dp, VaultBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("ค่าธรรมเนียมผู้ขาย ($sellerFeePct%)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("-${formatMoney(feeUsd, currency)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("รับสุทธิเมื่อขายออก", style = MaterialTheme.typography.labelLarge, color = EmeraldLiquidity)
                            Text(formatMoney(netUsd, currency), style = MaterialTheme.typography.labelLarge, color = EmeraldLiquidity)
                        }
                    }
                }

                Button(
                    onClick = { if (priceUsd >= 1.0) onConfirmList(priceUsd) },
                    enabled = priceUsd >= 1.0,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("confirm_list_button")
                ) {
                    Text("ยืนยันลงขายทันที", color = Color.White)
                }
            }
        }
    }
}

@Composable
fun DropshipRedeemDialog(
    card: VaultCard,
    currency: String,
    onSubmitDropship: (name: String, phone: String, address: String) -> Unit,
    onDismiss: () -> Unit
) {
    var recipientName by remember { mutableStateOf("") }
    var recipientPhone by remember { mutableStateOf("") }
    var shippingAddress by remember { mutableStateOf("") }
    val isValid = recipientName.trim().length >= 2 &&
        recipientPhone.trim().length >= 6 &&
        shippingAddress.trim().length >= 5

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = VaultSlate,
            border = BorderStroke(1.dp, VaultBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "เบิกการ์ดจริง (Dropship)",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "ปิดหน้าต่าง")
                    }
                }

                Text(
                    text = "คำสั่งเบิกจะถูกส่งตรงไปยัง ${card.partnerVault} เพื่อแพ็กและจัดส่งถึงผู้รับโดยที่คุณไม่ต้องสต็อกหรือส่งเอง",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = VaultObsidian,
                    border = BorderStroke(1.dp, VaultBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "${card.name} • ${card.grade} (${card.certNumber})",
                        style = MaterialTheme.typography.labelMedium,
                        color = PsaGoldLight,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                OutlinedTextField(
                    value = recipientName,
                    onValueChange = { recipientName = it.take(80) },
                    label = { Text("ชื่อ-นามสกุล ผู้รับ") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("redeem_name_input")
                )

                OutlinedTextField(
                    value = recipientPhone,
                    onValueChange = { recipientPhone = it.take(25) },
                    label = { Text("เบอร์โทรศัพท์ติดต่อ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("redeem_phone_input")
                )

                OutlinedTextField(
                    value = shippingAddress,
                    onValueChange = { shippingAddress = it.take(250) },
                    label = { Text("ที่อยู่จัดส่ง (จังหวัด / รหัสไปรษณีย์)") },
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("redeem_address_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("ค่าจัดส่งพาร์ทเนอร์แบบมีประกันภัย", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(formatMoney(12.0, currency), style = MaterialTheme.typography.labelLarge, color = Color.White)
                }

                Button(
                    onClick = { onSubmitDropship(recipientName, recipientPhone, shippingAddress) },
                    enabled = isValid,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PsaGold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("confirm_dropship_button")
                ) {
                    Text(
                        text = "ส่งคำสั่ง Dropship ไปยังคลังพาร์ทเนอร์",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFF111827)
                    )
                }
            }
        }
    }
}
