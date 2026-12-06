package com.example.data.model

import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class BrandAccent(val label: String, val color: Color) {
    INDIGO("Electric Indigo", Color(0xFF6366F1)),
    EMERALD("Vault Emerald", Color(0xFF10B981)),
    GOLD("PSA Gold", Color(0xFFF59E0B)),
    ROSE("Crimson Hit", Color(0xFFF43F5E)),
    CYAN("Holo Cyan", Color(0xFF06B6D4));

    companion object {
        fun fromRaw(raw: String?): BrandAccent =
            entries.firstOrNull { it.name == raw } ?: INDIGO
    }
}

enum class VaultCardStatus(val labelTh: String) {
    VAULTED("ในคลัง"),
    LISTED("กำลังตั้งขาย"),
    REDEEMING("รอจัดส่ง");

    companion object {
        fun fromRaw(raw: String?): VaultCardStatus =
            entries.firstOrNull { it.name == raw } ?: VAULTED
    }
}

enum class DropshipStatus(val labelTh: String, val stepIndex: Int) {
    QUEUED("ส่งคำสั่งเข้าคลังพาร์ทเนอร์", 0),
    PACKING("กำลังตรวจ Slab & แพ็กกันกระแทก", 1),
    SHIPPED("จัดส่งแบบมีประกันภัยแล้ว", 2),
    DELIVERED("ส่งถึงผู้รับเรียบร้อย", 3);

    companion object {
        fun fromRaw(raw: String?): DropshipStatus =
            entries.firstOrNull { it.name == raw } ?: QUEUED
    }
}

enum class KycStatus(val labelTh: String) {
    UNVERIFIED("ยังไม่ยืนยันตัวตน"),
    PENDING_REVIEW("รอตรวจสอบบัญชี & KYC"),
    VERIFIED("ยืนยันแล้ว (พร้อมรับเงิน)");

    companion object {
        fun fromRaw(raw: String?): KycStatus =
            entries.firstOrNull { it.name == raw } ?: UNVERIFIED
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Collector",
    val walletUsd: Double = 250.0,
    val currency: String = "THB",
    val totalPacksOpened: Long = 0L,
    val totalSpentUsd: Double = 0.0,
    val totalFmvPulledUsd: Double = 0.0,
    val termsVersion: String = "",
    val clientSeed: String = "",
    val pullNonce: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WhiteLabelConfig(
    @DocumentId val id: String = "",
    val userId: String = "",
    val brandName: String = "CardVault",
    val brandSlug: String = "cardvault.mysterybox.th",
    val tagline: String = "Zero-Stock Graded Slab Mystery Box & Partner Vault",
    val accentKey: String = BrandAccent.INDIGO.name,
    val partnerVault: String = "PSA Vault (Delaware, US)",
    val webhookUrl: String = "https://partner-vault.example.com/webhooks/fulfill",
    val buybackRatePct: Long = 90L,
    val sellerFeePct: Long = 6L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VaultCard(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val setName: String = "",
    val grade: String = "PSA 10 GEM MINT",
    val category: String = "Pokémon",
    val imageUrl: String = "",
    val fmvUsd: Double = 0.0,
    val buybackUsd: Double = 0.0,
    val certNumber: String = "",
    val packName: String = "",
    val tier: String = "Common",
    val status: String = VaultCardStatus.VAULTED.name,
    val partnerVault: String = "PSA Vault (Delaware, US)",
    val listingId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PullHistoryItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val cardName: String = "",
    val grade: String = "",
    val imageUrl: String = "",
    val packName: String = "",
    val packPriceUsd: Double = 0.0,
    val fmvUsd: Double = 0.0,
    val tier: String = "Common",
    val resolution: String = "",
    val certNumber: String = "",
    val serverSeedHash: String = "",
    val serverSeed: String = "",
    val clientSeed: String = "",
    val nonce: Long = 0L,
    val rollValue: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DropshipOrder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val vaultCardId: String = "",
    val cardName: String = "",
    val grade: String = "",
    val certNumber: String = "",
    val partnerVault: String = "",
    val recipientName: String = "",
    val recipientPhone: String = "",
    val shippingAddress: String = "",
    val shippingFeeUsd: Double = 12.0,
    val status: String = DropshipStatus.QUEUED.name,
    val trackingCode: String = "",
    val webhookStatus: String = "SANDBOX",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MarketListing(
    @DocumentId val id: String = "",
    val sellerId: String = "",
    val sellerName: String = "",
    val vaultCardId: String = "",
    val cardName: String = "",
    val setName: String = "",
    val grade: String = "",
    val category: String = "Pokémon",
    val imageUrl: String = "",
    val fmvUsd: Double = 0.0,
    val priceUsd: Double = 0.0,
    val status: String = "ACTIVE",
    val buyerId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PayoutKycProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val accountHolderName: String = "",
    val bankName: String = "",
    val accountNumberMasked: String = "",
    val promptPayId: String = "",
    val taxIdLast4: String = "",
    val kycStatus: String = KycStatus.UNVERIFIED.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WithdrawalRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val amountUsd: Double = 0.0,
    val payoutMethod: String = "PromptPay",
    val destinationLabel: String = "",
    val status: String = "REQUESTED",
    val referenceCode: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class OddsBand(
    val label: String,
    val minUsd: Double,
    val maxUsd: Double,
    val probPct: Int,
    val tier: String
)

data class PackDefinition(
    val id: String,
    val name: String,
    val subtitle: String,
    val category: String = "Pokémon",
    val priceUsd: Double,
    val floorUsd: Double,
    val ceilingUsd: Double,
    val badge: String,
    val accentHex: Long,
    @DrawableRes val imageRes: Int,
    val bands: List<OddsBand>
)

data class CatalogCard(
    val id: String,
    val name: String,
    val setName: String,
    val grade: String,
    val fmvUsd: Double,
    val category: String,
    val imageUrl: String
)

data class PartnerHouseDeal(
    val id: String,
    val name: String,
    val setName: String,
    val grade: String,
    val fmvUsd: Double,
    val priceUsd: Double,
    val category: String,
    val sellerLabel: String,
    val imageUrl: String,
    val partnerVault: String
)

data class PendingPull(
    val cardName: String,
    val setName: String,
    val grade: String,
    val category: String,
    val imageUrl: String,
    val fmvUsd: Double,
    val buybackUsd: Double,
    val certNumber: String,
    val packName: String,
    val packPriceUsd: Double,
    val tier: String,
    val partnerVault: String,
    val serverSeed: String = "",
    val serverSeedHash: String = "",
    val clientSeed: String = "",
    val nonce: Long = 0L,
    val rollValue: Double = 0.0
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
