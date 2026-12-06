package com.example.data.firebase

import com.example.data.commercial.ProvablyFairEngine
import com.example.data.model.BrandAccent
import com.example.data.model.DropshipOrder
import com.example.data.model.DropshipStatus
import com.example.data.model.KycStatus
import com.example.data.model.MarketListing
import com.example.data.model.PartnerHouseDeal
import com.example.data.model.PayoutKycProfile
import com.example.data.model.PendingPull
import com.example.data.model.PullHistoryItem
import com.example.data.model.UserProfile
import com.example.data.model.VaultCard
import com.example.data.model.VaultCardStatus
import com.example.data.model.WhiteLabelConfig
import com.example.data.model.WithdrawalRequest
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CardVaultRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun <T> wrapSnapshotErrors(path: String, operation: OperationType, upstream: Flow<T>): Flow<T> =
        upstream.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser != null) {
                handleFirestoreError(exceptionToLog, operation, path)
            }
            throw error
        }

    fun observeUserProfile(userId: String): Flow<UserProfile> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User mismatch" }
        val docRef = db.collection("users").document(userId)
        emitAll(
            wrapSnapshotErrors(docRef.path, OperationType.GET, docRef.snapshots())
                .map { snapshot ->
                    snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: UserProfile(userId = userId)
                }
        )
    }

    fun observeWhiteLabelConfig(userId: String): Flow<WhiteLabelConfig> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User mismatch" }
        val docRef = db.collection("users").document(userId).collection("config").document("whitelabel")
        emitAll(
            wrapSnapshotErrors(docRef.path, OperationType.GET, docRef.snapshots())
                .map { snapshot ->
                    snapshot.toObject(WhiteLabelConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: WhiteLabelConfig(userId = userId)
                }
        )
    }

    fun observePayoutKycProfile(userId: String): Flow<PayoutKycProfile> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User mismatch" }
        val docRef = db.collection("users").document(userId).collection("payout_profile").document("default")
        emitAll(
            wrapSnapshotErrors(docRef.path, OperationType.GET, docRef.snapshots())
                .map { snapshot ->
                    snapshot.toObject(PayoutKycProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: PayoutKycProfile(userId = userId)
                }
        )
    }

    fun observeWithdrawalRequests(userId: String): Flow<List<WithdrawalRequest>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User mismatch" }
        val colRef = db.collection("users").document(userId).collection("withdrawal_requests")
        emitAll(
            wrapSnapshotErrors(colRef.path, OperationType.LIST, colRef.snapshots())
                .map { snapshot ->
                    snapshot.toObjects(WithdrawalRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
        )
    }

    fun observeVaultCards(userId: String): Flow<List<VaultCard>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User mismatch" }
        val colRef = db.collection("users").document(userId).collection("vault_cards")
        emitAll(
            wrapSnapshotErrors(colRef.path, OperationType.LIST, colRef.snapshots())
                .map { snapshot ->
                    snapshot.toObjects(VaultCard::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
        )
    }

    fun observePullHistory(userId: String): Flow<List<PullHistoryItem>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User mismatch" }
        val colRef = db.collection("users").document(userId).collection("pull_history")
        emitAll(
            wrapSnapshotErrors(colRef.path, OperationType.LIST, colRef.snapshots())
                .map { snapshot ->
                    snapshot.toObjects(PullHistoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
        )
    }

    fun observeDropshipOrders(userId: String): Flow<List<DropshipOrder>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User mismatch" }
        val colRef = db.collection("users").document(userId).collection("dropship_orders")
        emitAll(
            wrapSnapshotErrors(colRef.path, OperationType.LIST, colRef.snapshots())
                .map { snapshot ->
                    snapshot.toObjects(DropshipOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
        )
    }

    fun observeActiveMarketListings(): Flow<List<MarketListing>> = flow {
        requireUserId()
        val query = db.collection("market_listings").whereEqualTo("status", "ACTIVE")
        emitAll(
            wrapSnapshotErrors("market_listings", OperationType.LIST, query.snapshots())
                .map { snapshot ->
                    snapshot.toObjects(MarketListing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
        )
    }

    fun observeSellerListings(userId: String): Flow<List<MarketListing>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User mismatch" }
        val query = db.collection("market_listings").whereEqualTo("sellerId", userId)
        emitAll(
            wrapSnapshotErrors("market_listings", OperationType.LIST, query.snapshots())
                .map { snapshot ->
                    snapshot.toObjects(MarketListing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
        )
    }

    suspend fun ensureUserInitialized(userId: String, displayName: String?): Result<Unit> {
        val profilePath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "User mismatch" }
            val safeName = (displayName?.takeIf { it.isNotBlank() } ?: "Collector").take(60)
            val userRef = db.collection("users").document(userId)
            val configRef = userRef.collection("config").document("whitelabel")

            val userSnap = userRef.get().await()
            if (!userSnap.exists()) {
                val profilePayload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "walletUsd" to 250.0,
                    "currency" to "THB",
                    "totalPacksOpened" to 0L,
                    "totalSpentUsd" to 0.0,
                    "totalFmvPulledUsd" to 0.0,
                    "termsVersion" to "",
                    "clientSeed" to ProvablyFairEngine.generateDefaultClientSeed(uid),
                    "pullNonce" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.set(profilePayload).await()
            }

            val configSnap = configRef.get().await()
            if (!configSnap.exists()) {
                val configPayload = mapOf(
                    "userId" to uid,
                    "brandName" to "CardVault",
                    "brandSlug" to "cardvault.mysterybox.th",
                    "tagline" to "Zero-Stock Graded Slab Mystery Box & Partner Vault",
                    "accentKey" to BrandAccent.INDIGO.name,
                    "partnerVault" to "PSA Vault (Delaware, US)",
                    "webhookUrl" to "https://partner-vault.example.com/webhooks/fulfill",
                    "buybackRatePct" to 90L,
                    "sellerFeePct" to 6L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                configRef.set(configPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, profilePath)
            Result.failure(e)
        }
    }

    suspend fun acceptCommercialTerms(userId: String, version: String = "2026.1"): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "User mismatch" }
            val safeVer = version.trim().ifEmpty { "2026.1" }.take(20)
            db.collection("users").document(uid).update(
                mapOf(
                    "termsVersion" to safeVer,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateClientSeed(userId: String, clientSeed: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "User mismatch" }
            val safeSeed = clientSeed.trim().ifEmpty { ProvablyFairEngine.generateDefaultClientSeed(uid) }.take(64)
            db.collection("users").document(uid).update(
                mapOf(
                    "clientSeed" to safeSeed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun topUpWallet(userId: String, amountUsd: Double, currentWalletUsd: Double): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "User mismatch" }
            require(amountUsd > 0.0) { "Amount must be positive" }
            val nextWallet = (currentWalletUsd + amountUsd).coerceAtMost(1_000_000.0)
            db.collection("users").document(uid).update(
                mapOf(
                    "walletUsd" to nextWallet,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleCurrency(userId: String, nextCurrency: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "User mismatch" }
            require(nextCurrency in listOf("THB", "USD")) { "Invalid currency" }
            db.collection("users").document(uid).update(
                mapOf(
                    "currency" to nextCurrency,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveWhiteLabelConfig(
        userId: String,
        brandName: String,
        brandSlug: String,
        tagline: String,
        accent: BrandAccent,
        partnerVault: String,
        webhookUrl: String,
        buybackRatePct: Long,
        sellerFeePct: Long
    ): Result<Unit> {
        val path = "users/$userId/config/whitelabel"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "User mismatch" }
            val safeBrand = brandName.trim().ifEmpty { "CardVault" }.take(40)
            val safeSlug = brandSlug.trim().ifEmpty { "cardvault.mysterybox.th" }.take(60)
            val safeTagline = tagline.trim().take(120)
            val safeVault = partnerVault.trim().ifEmpty { "PSA Vault (Delaware, US)" }.take(60)
            val safeWebhook = webhookUrl.trim().take(200)
            val safeBuyback = buybackRatePct.coerceIn(70L, 95L)
            val safeFee = sellerFeePct.coerceIn(1L, 15L)

            db.collection("users").document(uid).collection("config").document("whitelabel").update(
                mapOf(
                    "brandName" to safeBrand,
                    "brandSlug" to safeSlug,
                    "tagline" to safeTagline,
                    "accentKey" to accent.name,
                    "partnerVault" to safeVault,
                    "webhookUrl" to safeWebhook,
                    "buybackRatePct" to safeBuyback,
                    "sellerFeePct" to safeFee,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun savePayoutKycProfile(
        userId: String,
        accountHolderName: String,
        bankName: String,
        accountNumberRaw: String,
        promptPayId: String,
        taxIdLast4: String
    ): Result<Unit> {
        val path = "users/$userId/payout_profile/default"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "User mismatch" }
            val safeHolder = accountHolderName.trim().take(80)
            val safeBank = bankName.trim().take(60)
            val digitsOnly = accountNumberRaw.filter { it.isDigit() }
            val maskedAccount = if (digitsOnly.length >= 4) {
                "••••" + digitsOnly.takeLast(4)
            } else {
                accountNumberRaw.trim().take(24)
            }
            val safePromptPay = promptPayId.trim().take(32)
            val safeTaxLast4 = taxIdLast4.filter { it.isDigit() }.takeLast(4)
            require(safeHolder.length >= 2) { "กรุณากรอกชื่อบัญชีผู้รับเงิน" }
            require(safeBank.length >= 2) { "กรุณาเลือกหรือกรอกชื่อธนาคาร" }
            require(maskedAccount.length >= 4 || safePromptPay.length >= 9) { "กรุณากรอกเลขบัญชีหรือ PromptPay" }
            require(safeTaxLast4.length == 4) { "กรุณากรอกเลขบัตรประชาชน/ผู้เสียภาษี 4 หลักท้าย" }

            val docRef = db.collection("users").document(uid).collection("payout_profile").document("default")
            val snap = docRef.get().await()
            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "accountHolderName" to safeHolder,
                        "bankName" to safeBank,
                        "accountNumberMasked" to maskedAccount,
                        "promptPayId" to safePromptPay,
                        "taxIdLast4" to safeTaxLast4,
                        "kycStatus" to KycStatus.PENDING_REVIEW.name,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "accountHolderName" to safeHolder,
                        "bankName" to safeBank,
                        "accountNumberMasked" to maskedAccount,
                        "promptPayId" to safePromptPay,
                        "taxIdLast4" to safeTaxLast4,
                        "kycStatus" to KycStatus.PENDING_REVIEW.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun requestWithdrawal(
        userId: String,
        profile: UserProfile,
        kycProfile: PayoutKycProfile,
        amountUsd: Double,
        payoutMethod: String
    ): Result<Unit> {
        val path = "users/$userId/withdrawal_requests"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "User mismatch" }
            require(amountUsd >= 10.0) { "ถอนขั้นต่ำ $10" }
            require(profile.walletUsd >= amountUsd) { "ยอดเงินในกระเป๋าไม่พอ" }
            val dest = if (payoutMethod == "PromptPay" && kycProfile.promptPayId.isNotBlank()) {
                "PromptPay ${kycProfile.promptPayId}"
            } else {
                "${kycProfile.bankName} ${kycProfile.accountNumberMasked}"
            }.trim().take(80)
            require(dest.length >= 4) { "กรุณาบันทึกบัญชีรับเงินและ KYC ก่อนถอนเงิน" }

            val nextWallet = (profile.walletUsd - amountUsd).coerceAtLeast(0.0)
            val refCode = "WD-" + (100000..999999).random()
            val userRef = db.collection("users").document(uid)
            val reqRef = userRef.collection("withdrawal_requests").document()
            val batch = db.batch()
            batch.update(
                userRef,
                mapOf(
                    "walletUsd" to nextWallet,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                reqRef,
                mapOf(
                    "userId" to uid,
                    "amountUsd" to amountUsd,
                    "payoutMethod" to payoutMethod.take(30),
                    "destinationLabel" to dest,
                    "status" to "REQUESTED",
                    "referenceCode" to refCode,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun resolvePullWithBuyback(
        userId: String,
        profile: UserProfile,
        pull: PendingPull,
        resolutionLabel: String
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "User mismatch" }
            val nextWallet = (profile.walletUsd - pull.packPriceUsd + pull.buybackUsd)
                .coerceIn(0.0, 1_000_000.0)
            val batch = db.batch()
            val userRef = db.collection("users").document(uid)
            batch.update(
                userRef,
                mapOf(
                    "walletUsd" to nextWallet,
                    "totalPacksOpened" to profile.totalPacksOpened + 1L,
                    "totalSpentUsd" to (profile.totalSpentUsd + pull.packPriceUsd).coerceAtMost(10_000_000.0),
                    "totalFmvPulledUsd" to (profile.totalFmvPulledUsd + pull.fmvUsd).coerceAtMost(10_000_000.0),
                    "pullNonce" to (profile.pullNonce + 1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val histRef = userRef.collection("pull_history").document()
            batch.set(
                histRef,
                mapOf(
                    "userId" to uid,
                    "cardName" to pull.cardName.take(120),
                    "grade" to pull.grade.take(40),
                    "imageUrl" to pull.imageUrl.take(500),
                    "packName" to pull.packName.take(80),
                    "packPriceUsd" to pull.packPriceUsd,
                    "fmvUsd" to pull.fmvUsd,
                    "tier" to pull.tier.take(20),
                    "resolution" to resolutionLabel.take(100),
                    "certNumber" to pull.certNumber.take(30),
                    "serverSeedHash" to pull.serverSeedHash.take(64),
                    "serverSeed" to pull.serverSeed.take(64),
                    "clientSeed" to pull.clientSeed.take(64),
                    "nonce" to pull.nonce,
                    "rollValue" to pull.rollValue,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun resolvePullToVault(
        userId: String,
        profile: UserProfile,
        pull: PendingPull,
        resolutionLabel: String
    ): Result<String> {
        val path = "users/$userId/vault_cards"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "User mismatch" }
            val nextWallet = (profile.walletUsd - pull.packPriceUsd).coerceIn(0.0, 1_000_000.0)
            val batch = db.batch()
            val userRef = db.collection("users").document(uid)
            batch.update(
                userRef,
                mapOf(
                    "walletUsd" to nextWallet,
                    "totalPacksOpened" to profile.totalPacksOpened + 1L,
                    "totalSpentUsd" to (profile.totalSpentUsd + pull.packPriceUsd).coerceAtMost(10_000_000.0),
                    "totalFmvPulledUsd" to (profile.totalFmvPulledUsd + pull.fmvUsd).coerceAtMost(10_000_000.0),
                    "pullNonce" to (profile.pullNonce + 1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val cardRef = userRef.collection("vault_cards").document()
            batch.set(
                cardRef,
                mapOf(
                    "userId" to uid,
                    "name" to pull.cardName.take(120),
                    "setName" to pull.setName.take(100),
                    "grade" to pull.grade.take(40),
                    "category" to pull.category.take(40),
                    "imageUrl" to pull.imageUrl.take(500),
                    "fmvUsd" to pull.fmvUsd,
                    "buybackUsd" to pull.buybackUsd,
                    "certNumber" to pull.certNumber.take(30),
                    "packName" to pull.packName.take(80),
                    "tier" to pull.tier,
                    "status" to VaultCardStatus.VAULTED.name,
                    "partnerVault" to pull.partnerVault.take(60),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val histRef = userRef.collection("pull_history").document()
            batch.set(
                histRef,
                mapOf(
                    "userId" to uid,
                    "cardName" to pull.cardName.take(120),
                    "grade" to pull.grade.take(40),
                    "imageUrl" to pull.imageUrl.take(500),
                    "packName" to pull.packName.take(80),
                    "packPriceUsd" to pull.packPriceUsd,
                    "fmvUsd" to pull.fmvUsd,
                    "tier" to pull.tier.take(20),
                    "resolution" to resolutionLabel.take(100),
                    "certNumber" to pull.certNumber.take(30),
                    "serverSeedHash" to pull.serverSeedHash.take(64),
                    "serverSeed" to pull.serverSeed.take(64),
                    "clientSeed" to pull.clientSeed.take(64),
                    "nonce" to pull.nonce,
                    "rollValue" to pull.rollValue,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(cardRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun buybackVaultCard(
        userId: String,
        profile: UserProfile,
        card: VaultCard
    ): Result<Unit> {
        val path = "users/$userId/vault_cards/${card.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "User mismatch" }
            require(card.id.isNotBlank()) { "Card ID blank" }
            val nextWallet = (profile.walletUsd + card.buybackUsd).coerceAtMost(1_000_000.0)
            val batch = db.batch()
            val userRef = db.collection("users").document(uid)
            batch.update(
                userRef,
                mapOf(
                    "walletUsd" to nextWallet,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.delete(userRef.collection("vault_cards").document(card.id))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun listVaultCardOnMarket(
        userId: String,
        sellerName: String,
        card: VaultCard,
        priceUsd: Double
    ): Result<Unit> {
        val path = "market_listings"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "User mismatch" }
            require(card.id.isNotBlank()) { "Card ID blank" }
            val safePrice = priceUsd.coerceIn(1.0, 1_000_000.0)
            val listingRef = db.collection("market_listings").document()
            val cardRef = db.collection("users").document(uid).collection("vault_cards").document(card.id)
            val batch = db.batch()
            batch.set(
                listingRef,
                mapOf(
                    "sellerId" to uid,
                    "sellerName" to sellerName.trim().ifEmpty { "Collector" }.take(60),
                    "vaultCardId" to card.id,
                    "cardName" to card.name.take(120),
                    "setName" to card.setName.take(100),
                    "grade" to card.grade.take(40),
                    "category" to card.category.take(40),
                    "imageUrl" to card.imageUrl.take(500),
                    "fmvUsd" to card.fmvUsd,
                    "priceUsd" to safePrice,
                    "status" to "ACTIVE",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                cardRef,
                mapOf(
                    "status" to VaultCardStatus.LISTED.name,
                    "listingId" to listingRef.id,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun delistVaultCard(userId: String, card: VaultCard): Result<Unit> {
        val path = "users/$userId/vault_cards/${card.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "User mismatch" }
            require(card.id.isNotBlank()) { "Card ID blank" }
            val batch = db.batch()
            val cardRef = db.collection("users").document(uid).collection("vault_cards").document(card.id)
            batch.update(
                cardRef,
                mapOf(
                    "status" to VaultCardStatus.VAULTED.name,
                    "listingId" to FieldValue.delete(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val listingId = card.listingId
            if (!listingId.isNullOrBlank()) {
                val listingSnap = db.collection("market_listings").document(listingId).get().await()
                if (listingSnap.exists() && listingSnap.getString("status") == "ACTIVE") {
                    batch.delete(db.collection("market_listings").document(listingId))
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelMarketListing(userId: String, listing: MarketListing): Result<Unit> {
        val path = "market_listings/${listing.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId && listing.sellerId == uid) { "Only seller can cancel" }
            require(listing.id.isNotBlank()) { "Listing ID blank" }
            val batch = db.batch()
            batch.delete(db.collection("market_listings").document(listing.id))
            if (listing.vaultCardId.isNotBlank()) {
                val cardRef = db.collection("users").document(uid).collection("vault_cards").document(listing.vaultCardId)
                val cardSnap = cardRef.get().await()
                if (cardSnap.exists()) {
                    batch.update(
                        cardRef,
                        mapOf(
                            "status" to VaultCardStatus.VAULTED.name,
                            "listingId" to FieldValue.delete(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun claimSoldListingPayout(
        userId: String,
        profile: UserProfile,
        card: VaultCard,
        listing: MarketListing,
        sellerFeePct: Long
    ): Result<Double> {
        val path = "users/$userId/vault_cards/${card.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "User mismatch" }
            val netPayout = listing.priceUsd * (1.0 - sellerFeePct / 100.0)
            val nextWallet = (profile.walletUsd + netPayout).coerceAtMost(1_000_000.0)
            val batch = db.batch()
            val userRef = db.collection("users").document(uid)
            batch.update(
                userRef,
                mapOf(
                    "walletUsd" to nextWallet,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.delete(userRef.collection("vault_cards").document(card.id))
            batch.commit().await()
            Result.success(netPayout)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun buyMarketListing(
        userId: String,
        profile: UserProfile,
        listing: MarketListing,
        buybackRatePct: Long,
        partnerVault: String
    ): Result<Unit> {
        val path = "market_listings/${listing.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "User mismatch" }
            require(listing.sellerId != uid) { "Cannot buy own listing" }
            require(profile.walletUsd >= listing.priceUsd) { "Insufficient balance" }

            val nextWallet = (profile.walletUsd - listing.priceUsd).coerceAtLeast(0.0)
            val cert = "#" + (1000000..9999999).random()
            val buybackUsd = listing.fmvUsd * (buybackRatePct / 100.0)
            val userRef = db.collection("users").document(uid)
            val newCardRef = userRef.collection("vault_cards").document()
            val listingRef = db.collection("market_listings").document(listing.id)

            val batch = db.batch()
            batch.update(
                listingRef,
                mapOf(
                    "status" to "SOLD",
                    "buyerId" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                userRef,
                mapOf(
                    "walletUsd" to nextWallet,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                newCardRef,
                mapOf(
                    "userId" to uid,
                    "name" to listing.cardName.take(120),
                    "setName" to listing.setName.take(100),
                    "grade" to listing.grade.take(40),
                    "category" to listing.category.take(40),
                    "imageUrl" to listing.imageUrl.take(500),
                    "fmvUsd" to listing.fmvUsd,
                    "buybackUsd" to buybackUsd,
                    "certNumber" to cert,
                    "packName" to "P2P Marketplace",
                    "tier" to "Market",
                    "status" to VaultCardStatus.VAULTED.name,
                    "partnerVault" to partnerVault.take(60),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun buyPartnerHouseDeal(
        userId: String,
        profile: UserProfile,
        deal: PartnerHouseDeal,
        buybackRatePct: Long
    ): Result<Unit> {
        val path = "users/$userId/vault_cards"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "User mismatch" }
            require(profile.walletUsd >= deal.priceUsd) { "Insufficient balance" }

            val nextWallet = (profile.walletUsd - deal.priceUsd).coerceAtLeast(0.0)
            val cert = "#" + (1000000..9999999).random()
            val buybackUsd = deal.fmvUsd * (buybackRatePct / 100.0)
            val userRef = db.collection("users").document(uid)
            val newCardRef = userRef.collection("vault_cards").document()

            val batch = db.batch()
            batch.update(
                userRef,
                mapOf(
                    "walletUsd" to nextWallet,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                newCardRef,
                mapOf(
                    "userId" to uid,
                    "name" to deal.name.take(120),
                    "setName" to deal.setName.take(100),
                    "grade" to deal.grade.take(40),
                    "category" to deal.category.take(40),
                    "imageUrl" to deal.imageUrl.take(500),
                    "fmvUsd" to deal.fmvUsd,
                    "buybackUsd" to buybackUsd,
                    "certNumber" to cert,
                    "packName" to "Partner Vault Deal",
                    "tier" to "Market",
                    "status" to VaultCardStatus.VAULTED.name,
                    "partnerVault" to deal.partnerVault.take(60),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun createDropshipOrder(
        userId: String,
        profile: UserProfile,
        card: VaultCard,
        recipientName: String,
        recipientPhone: String,
        shippingAddress: String,
        shippingFeeUsd: Double = 12.0,
        webhookStatus: String = "SANDBOX"
    ): Result<String> {
        val path = "users/$userId/dropship_orders"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "User mismatch" }
            require(card.id.isNotBlank()) { "Card ID blank" }
            require(profile.walletUsd >= shippingFeeUsd) { "Insufficient balance for shipping fee" }
            val safeName = recipientName.trim().take(80)
            val safePhone = recipientPhone.trim().take(25)
            val safeAddress = shippingAddress.trim().take(250)
            val safeWebhookStatus = webhookStatus.take(30).ifBlank { "SANDBOX" }
            require(safeName.length >= 2) { "Recipient name too short" }
            require(safePhone.length >= 6) { "Phone number too short" }
            require(safeAddress.length >= 5) { "Shipping address too short" }

            val tracking = "PV-" + (100000..999999).random() + "-TH"
            val nextWallet = (profile.walletUsd - shippingFeeUsd).coerceAtLeast(0.0)
            val userRef = db.collection("users").document(uid)
            val orderRef = userRef.collection("dropship_orders").document()

            val batch = db.batch()
            batch.update(
                userRef,
                mapOf(
                    "walletUsd" to nextWallet,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.delete(userRef.collection("vault_cards").document(card.id))
            batch.set(
                orderRef,
                mapOf(
                    "userId" to uid,
                    "vaultCardId" to card.id,
                    "cardName" to card.name.take(120),
                    "grade" to card.grade.take(40),
                    "certNumber" to card.certNumber.take(30),
                    "partnerVault" to card.partnerVault.take(60),
                    "recipientName" to safeName,
                    "recipientPhone" to safePhone,
                    "shippingAddress" to safeAddress,
                    "shippingFeeUsd" to shippingFeeUsd,
                    "status" to DropshipStatus.QUEUED.name,
                    "trackingCode" to tracking,
                    "webhookStatus" to safeWebhookStatus,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(tracking)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun advanceDropshipStatus(
        userId: String,
        order: DropshipOrder,
        webhookStatus: String? = null
    ): Result<Unit> {
        val path = "users/$userId/dropship_orders/${order.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "User mismatch" }
            val current = DropshipStatus.fromRaw(order.status)
            val next = when (current) {
                DropshipStatus.QUEUED -> DropshipStatus.PACKING
                DropshipStatus.PACKING -> DropshipStatus.SHIPPED
                DropshipStatus.SHIPPED -> DropshipStatus.DELIVERED
                DropshipStatus.DELIVERED -> return Result.success(Unit)
            }
            val updates = buildMap<String, Any> {
                put("status", next.name)
                if (!webhookStatus.isNullOrBlank()) {
                    put("webhookStatus", webhookStatus.take(30))
                }
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("users").document(uid)
                .collection("dropship_orders").document(order.id)
                .update(updates)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
