package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.commercial.ProvablyFairEngine
import com.example.data.firebase.CardVaultRepository
import com.example.data.model.BrandAccent
import com.example.data.model.CatalogCard
import com.example.data.model.DropshipOrder
import com.example.data.model.MarketListing
import com.example.data.model.OddsBand
import com.example.data.model.PackDefinition
import com.example.data.model.PartnerHouseDeal
import com.example.data.model.PayoutKycProfile
import com.example.data.model.PendingPull
import com.example.data.model.PullHistoryItem
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.VaultCard
import com.example.data.model.WhiteLabelConfig
import com.example.data.model.WithdrawalRequest
import com.example.BuildConfig
import com.example.data.network.CommercialConfigStatus
import com.example.data.network.GroundedCatalog
import com.example.data.network.LivePaymentResult
import com.example.data.network.OnePieceTcgApiService
import com.example.data.network.PartnerWebhookClient
import com.example.data.network.PokemonTcgApiService
import com.example.data.network.SportsCardsProApiService
import com.example.data.network.WebhookDispatchResult
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.roundToInt
import kotlin.random.Random

sealed interface ApiSyncStatus {
    data object Syncing : ApiSyncStatus
    data class Synced(
        val pokemonLiveCount: Int,
        val onePieceLiveCount: Int,
        val sportsLiveCount: Int,
        val totalPoolSize: Int
    ) : ApiSyncStatus
    data class Fallback(val totalPoolSize: Int) : ApiSyncStatus
}

data class ToastMessage(
    val id: Long = System.currentTimeMillis(),
    val text: String,
    val isError: Boolean = false
)

class CardVaultViewModel(
    private val repository: CardVaultRepository,
    private val apiService: PokemonTcgApiService,
    private val onePieceApi: OnePieceTcgApiService = OnePieceTcgApiService.create(),
    private val sportsApi: SportsCardsProApiService = SportsCardsProApiService.create(),
    private val webhookClient: PartnerWebhookClient = PartnerWebhookClient(),
    private val currentUserId: String,
    private val displayName: String?
) : ViewModel() {

    private fun <T> Flow<T>.toUiStateFlow(): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Stream error for user $currentUserId", rootError)
                emit(UiState.Error(rootError.message ?: "ไม่สามารถเชื่อมต่อข้อมูลคลาวด์ได้"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val profileState: StateFlow<UiState<UserProfile>> =
        repository.observeUserProfile(currentUserId).toUiStateFlow()

    val whiteLabelConfig: StateFlow<WhiteLabelConfig> =
        repository.observeWhiteLabelConfig(currentUserId)
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "White-label config observe error", error)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = WhiteLabelConfig(userId = currentUserId)
            )

    val payoutKycProfile: StateFlow<PayoutKycProfile> =
        repository.observePayoutKycProfile(currentUserId)
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "KYC profile observe error", error)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), PayoutKycProfile(userId = currentUserId))

    val withdrawalRequests: StateFlow<List<WithdrawalRequest>> =
        repository.observeWithdrawalRequests(currentUserId)
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Withdrawals observe error", error)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val vaultCards: StateFlow<List<VaultCard>> =
        repository.observeVaultCards(currentUserId)
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Vault cards observe error", error)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val pullHistory: StateFlow<List<PullHistoryItem>> =
        repository.observePullHistory(currentUserId)
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Pull history observe error", error)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val dropshipOrders: StateFlow<List<DropshipOrder>> =
        repository.observeDropshipOrders(currentUserId)
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Dropship orders observe error", error)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val activeMarketListings: StateFlow<List<MarketListing>> =
        repository.observeActiveMarketListings()
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Market listings observe error", error)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val sellerListings: StateFlow<List<MarketListing>> =
        repository.observeSellerListings(currentUserId)
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Seller listings observe error", error)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _cardPool = MutableStateFlow(GroundedCatalog.FALLBACK_POOL)
    val cardPool: StateFlow<List<CatalogCard>> = _cardPool.asStateFlow()

    private val _apiSyncStatus = MutableStateFlow<ApiSyncStatus>(ApiSyncStatus.Syncing)
    val apiSyncStatus: StateFlow<ApiSyncStatus> = _apiSyncStatus.asStateFlow()

    private val _soundEnabled = MutableStateFlow(true)
    val soundEnabled: StateFlow<Boolean> = _soundEnabled.asStateFlow()

    private val _rippingPack = MutableStateFlow<PackDefinition?>(null)
    val rippingPack: StateFlow<PackDefinition?> = _rippingPack.asStateFlow()

    private val _isRipping = MutableStateFlow(false)
    val isRipping: StateFlow<Boolean> = _isRipping.asStateFlow()

    private val _pendingPull = MutableStateFlow<PendingPull?>(null)
    val pendingPull: StateFlow<PendingPull?> = _pendingPull.asStateFlow()

    private val _listingTargetCard = MutableStateFlow<VaultCard?>(null)
    val listingTargetCard: StateFlow<VaultCard?> = _listingTargetCard.asStateFlow()

    private val _livePaymentResult = MutableStateFlow<LivePaymentResult?>(null)
    val livePaymentResult: StateFlow<LivePaymentResult?> = _livePaymentResult.asStateFlow()

    private val _toast = MutableStateFlow<ToastMessage?>(null)
    val toast: StateFlow<ToastMessage?> = _toast.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureUserInitialized(currentUserId, displayName)
                .onFailure { showToast("ไม่สามารถเริ่มต้นบัญชีได้: ${it.localizedMessage}", isError = true) }
        }
        syncLiveCards(silent = true)
    }

    fun clearToast() {
        _toast.value = null
    }

    fun showToast(message: String, isError: Boolean = false) {
        _toast.value = ToastMessage(text = message, isError = isError)
    }

    fun toggleSound() {
        _soundEnabled.value = !_soundEnabled.value
    }

    fun clearLivePaymentResult() {
        _livePaymentResult.value = null
    }

    private suspend fun <T> safeApiFetch(block: suspend () -> T): T? {
        return try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Partner API fetch warning: ${e.message}")
            null
        }
    }

    fun syncLiveCards(silent: Boolean = false) {
        viewModelScope.launch {
            _apiSyncStatus.value = ApiSyncStatus.Syncing
            try {
                val (pokemonLive, onePieceLive, sportsLive) = coroutineScope {
                    val pokeJob = async {
                        safeApiFetch {
                            apiService.fetchRareCards().data.map { card ->
                                val firstPrice = card.tcgplayer?.prices?.values?.firstOrNull()
                                val rawMarket = (firstPrice?.market ?: firstPrice?.mid ?: 0.0).let {
                                    if (it < 2.0) 12.0 + Random.nextDouble(0.0, 28.0) else it
                                }
                                val isTen = Random.nextDouble() > 0.45
                                val grade = if (isTen) "PSA 10 GEM MINT" else "PSA 9 MINT"
                                val slabFmv = ((rawMarket * if (isTen) 3.1 else 1.85) * 100.0).roundToInt() / 100.0
                                val numSuffix = card.number?.takeIf { it.isNotBlank() }?.let { " #$it" } ?: ""
                                CatalogCard(
                                    id = "pk-${card.id}",
                                    name = "${card.name}$numSuffix",
                                    setName = card.set?.name ?: "Pokémon TCG",
                                    grade = grade,
                                    fmvUsd = slabFmv,
                                    category = "Pokémon",
                                    imageUrl = card.images?.large ?: card.images?.small ?: ""
                                )
                            }
                        }.orEmpty()
                    }

                    val opJob = async {
                        safeApiFetch {
                            val op05 = onePieceApi.fetchSetCards("OP05")
                            val op01 = safeApiFetch { onePieceApi.fetchSetCards("OP01") }.orEmpty()
                            (op05 + op01)
                                .filter { !it.cardName.isNullOrBlank() && !it.cardId.isNullOrBlank() }
                                .sortedByDescending { it.marketPrice ?: 0.0 }
                                .take(24)
                                .map { card ->
                                    val rawUsd = (card.marketPrice ?: 6.5).coerceAtLeast(3.5)
                                    val isTen = Random.nextDouble() > 0.4
                                    val grade = if (isTen) "PSA 10 GEM MINT" else "PSA 9 MINT"
                                    val slabFmv = ((rawUsd * if (isTen) 3.2 else 1.9) * 100.0).roundToInt() / 100.0
                                    CatalogCard(
                                        id = "op-api-${card.cardId}",
                                        name = "${card.cardName} #${card.cardId}",
                                        setName = card.setName?.ifBlank { null } ?: "One Piece Card Game",
                                        grade = grade,
                                        fmvUsd = slabFmv,
                                        category = "One Piece",
                                        imageUrl = card.cardImage.orEmpty()
                                    )
                                }
                        }.orEmpty()
                    }

                    val sportsJob = async {
                        if (!CommercialConfigStatus.isSportsCardsProConfigured()) {
                            emptyList()
                        } else {
                            safeApiFetch {
                                sportsApi.searchProducts(
                                    token = BuildConfig.SPORTSCARDSPRO_API_TOKEN.trim(),
                                    query = "Prizm Rookie"
                                ).products
                                    .filter { !it.productName.isNullOrBlank() }
                                    .take(20)
                                    .mapNotNull { prod ->
                                        val cents = prod.psa10PriceCents
                                            ?: prod.gradedPriceCents
                                            ?: prod.loosePriceCents?.times(2L)
                                            ?: return@mapNotNull null
                                        if (cents <= 0L) return@mapNotNull null
                                        val fmv = ((cents / 100.0) * 100.0).roundToInt() / 100.0
                                        val grade = if (prod.psa10PriceCents != null) "PSA 10 GEM MINT" else "PSA 9 MINT"
                                        CatalogCard(
                                            id = "sp-api-${prod.id ?: prod.productName.hashCode()}",
                                            name = prod.productName.orEmpty(),
                                            setName = prod.consoleName?.ifBlank { null } ?: "Sports Cards",
                                            grade = grade,
                                            fmvUsd = fmv,
                                            category = "Sports",
                                            imageUrl = ""
                                        )
                                    }
                            }.orEmpty()
                        }
                    }

                    Triple(pokeJob.await(), opJob.await(), sportsJob.await())
                }

                val liveTotal = pokemonLive.size + onePieceLive.size + sportsLive.size
                if (liveTotal > 0) {
                    val merged = (pokemonLive + onePieceLive + sportsLive + GroundedCatalog.FALLBACK_POOL)
                        .distinctBy { it.id }
                    _cardPool.value = merged
                    _apiSyncStatus.value = ApiSyncStatus.Synced(
                        pokemonLiveCount = pokemonLive.size,
                        onePieceLiveCount = onePieceLive.size,
                        sportsLiveCount = sportsLive.size,
                        totalPoolSize = merged.size
                    )
                    if (!silent) {
                        showToast(
                            "ซิงก์ Live API สำเร็จ: Pokémon ${pokemonLive.size} • One Piece ${onePieceLive.size} • Sports ${sportsLive.size}"
                        )
                    }
                } else {
                    _apiSyncStatus.value = ApiSyncStatus.Fallback(_cardPool.value.size)
                    if (!silent) showToast("ใช้ข้อมูล Pool ที่บันทึกไว้ (${_cardPool.value.size} ใบ)")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Live API sync fallback: ${e.message}")
                _apiSyncStatus.value = ApiSyncStatus.Fallback(_cardPool.value.size)
                if (!silent) showToast("ใช้ข้อมูล Pool ที่บันทึกไว้ (${_cardPool.value.size} ใบ)")
            }
        }
    }

    fun acceptCommercialTerms() {
        viewModelScope.launch {
            repository.acceptCommercialTerms(currentUserId, "2026.1")
                .onSuccess { showToast("ยอมรับข้อตกลงการใช้งานและความโปร่งใสเรียบร้อย") }
                .onFailure { showToast("บันทึกข้อตกลงไม่สำเร็จ: ${it.localizedMessage}", isError = true) }
        }
    }

    fun updateClientSeed(newSeed: String) {
        viewModelScope.launch {
            repository.updateClientSeed(currentUserId, newSeed)
                .onSuccess { showToast("อัปเดต Client Seed สำหรับ Provably Fair แล้ว") }
                .onFailure { showToast("อัปเดต Seed ไม่สำเร็จ", isError = true) }
        }
    }

    fun toggleCurrency() {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val next = if (profile.currency == "THB") "USD" else "THB"
        viewModelScope.launch {
            repository.toggleCurrency(currentUserId, next)
                .onFailure { showToast("เปลี่ยนสกุลเงินไม่สำเร็จ", isError = true) }
        }
    }

    fun topUpWallet(amountUsd: Double) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.topUpWallet(currentUserId, amountUsd, profile.walletUsd)
                .onSuccess { showToast("เติมเครดิตทดสอบ +$${amountUsd.toInt()} สำเร็จ") }
                .onFailure { showToast("เติมเครดิตไม่สำเร็จ: ${it.localizedMessage}", isError = true) }
        }
    }

    fun requestLivePaymentCharge(amountUsd: Double, channel: String) {
        viewModelScope.launch {
            webhookClient.createBackendTopUpCharge(currentUserId, amountUsd, channel)
                .onSuccess { res ->
                    _livePaymentResult.value = res
                    showToast(res.message)
                }
                .onFailure { err ->
                    showToast("เชื่อมต่อเซิร์ฟเวอร์ชำระเงินไม่สำเร็จ: ${err.localizedMessage}", isError = true)
                }
        }
    }

    fun savePayoutKycProfile(
        accountHolderName: String,
        bankName: String,
        accountNumberRaw: String,
        promptPayId: String,
        taxIdLast4: String
    ) {
        viewModelScope.launch {
            repository.savePayoutKycProfile(
                userId = currentUserId,
                accountHolderName = accountHolderName,
                bankName = bankName,
                accountNumberRaw = accountNumberRaw,
                promptPayId = promptPayId,
                taxIdLast4 = taxIdLast4
            ).onSuccess {
                showToast("บันทึกข้อมูลบัญชีรับเงิน & KYC เรียบร้อย")
            }.onFailure {
                showToast("บันทึกไม่สำเร็จ: ${it.localizedMessage}", isError = true)
            }
        }
    }

    fun requestWithdrawal(amountUsd: Double, payoutMethod: String) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val kyc = payoutKycProfile.value
        viewModelScope.launch {
            repository.requestWithdrawal(
                userId = currentUserId,
                profile = profile,
                kycProfile = kyc,
                amountUsd = amountUsd,
                payoutMethod = payoutMethod
            ).onSuccess {
                showToast("ส่งคำขอถอนเงิน $${"%.2f".format(amountUsd)} เรียบร้อย")
            }.onFailure {
                showToast("ขอถอนเงินไม่สำเร็จ: ${it.localizedMessage}", isError = true)
            }
        }
    }

    private fun pickBandFromRoll(bands: List<OddsBand>, roll: Double): OddsBand {
        var acc = 0.0
        for (band in bands) {
            acc += band.probPct
            if (roll < acc) return band
        }
        return bands.last()
    }

    fun openPack(pack: PackDefinition, onInsufficientFunds: () -> Unit) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        if (profile.walletUsd < pack.priceUsd) {
            showToast("ยอดเงินไม่พอ กรุณาเติมเครดิต", isError = true)
            onInsufficientFunds()
            return
        }
        val config = whiteLabelConfig.value
        val activeClientSeed = profile.clientSeed.ifBlank {
            ProvablyFairEngine.generateDefaultClientSeed(currentUserId)
        }
        val fairRoll = ProvablyFairEngine.roll(activeClientSeed, profile.pullNonce)
        val band = pickBandFromRoll(pack.bands, fairRoll.rollValue)

        val intraFraction = (fairRoll.rollValue % 1.0).coerceIn(0.0, 0.9999)
        val rawFmv = band.minUsd + intraFraction * (band.maxUsd - band.minUsd)
        val targetFmv = (rawFmv * 100.0).roundToInt() / 100.0

        val pool = _cardPool.value
        val categoryPool = if (pack.category == "ALL") {
            pool
        } else {
            pool.filter { it.category == pack.category }.ifEmpty { pool }
        }
        val candidates = categoryPool.filter { it.fmvUsd >= band.minUsd * 0.6 && it.fmvUsd <= band.maxUsd * 1.4 }
        val base = if (candidates.isNotEmpty()) candidates.random() else categoryPool.random()

        val buybackRate = config.buybackRatePct.toDouble() / 100.0
        val buybackUsd = ((targetFmv * buybackRate) * 100.0).roundToInt() / 100.0
        val cert = "#" + Random.nextInt(1000000, 9999999)

        _rippingPack.value = pack
        _isRipping.value = true
        _pendingPull.value = PendingPull(
            cardName = base.name,
            setName = base.setName,
            grade = base.grade,
            category = base.category,
            imageUrl = base.imageUrl,
            fmvUsd = targetFmv,
            buybackUsd = buybackUsd,
            certNumber = cert,
            packName = pack.name,
            packPriceUsd = pack.priceUsd,
            tier = band.tier,
            partnerVault = config.partnerVault,
            serverSeed = fairRoll.serverSeed,
            serverSeedHash = fairRoll.serverSeedHash,
            clientSeed = fairRoll.clientSeed,
            nonce = fairRoll.nonce,
            rollValue = fairRoll.rollValue
        )

        viewModelScope.launch {
            delay(1150L)
            _isRipping.value = false
        }
    }

    fun finalizePullBuyback() {
        val pull = _pendingPull.value ?: return
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            val label = "ขายคืนทันที (+$${"%.2f".format(pull.buybackUsd)})"
            repository.resolvePullWithBuyback(currentUserId, profile, pull, label)
                .onSuccess {
                    _pendingPull.value = null
                    _rippingPack.value = null
                    showToast("ขายคืนสำเร็จ! รับเงินเข้ากระเป๋าแล้ว")
                }
                .onFailure { showToast("ดำเนินการไม่สำเร็จ: ${it.localizedMessage}", isError = true) }
        }
    }

    fun finalizePullToVault(openListingAfter: Boolean = false) {
        val pull = _pendingPull.value ?: return
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            val label = if (openListingAfter) "เก็บเข้าคลัง & เตรียมตั้งขาย" else "เก็บเข้าคลัง (Vaulted)"
            repository.resolvePullToVault(currentUserId, profile, pull, label)
                .onSuccess { newCardId ->
                    _pendingPull.value = null
                    _rippingPack.value = null
                    if (openListingAfter) {
                        _listingTargetCard.value = VaultCard(
                            id = newCardId,
                            userId = currentUserId,
                            name = pull.cardName,
                            setName = pull.setName,
                            grade = pull.grade,
                            category = pull.category,
                            imageUrl = pull.imageUrl,
                            fmvUsd = pull.fmvUsd,
                            buybackUsd = pull.buybackUsd,
                            certNumber = pull.certNumber,
                            packName = pull.packName,
                            tier = pull.tier,
                            status = "VAULTED",
                            partnerVault = pull.partnerVault
                        )
                    } else {
                        showToast("เก็บการ์ดเข้าคลังเรียบร้อย (ค่าฝาก 0%)")
                    }
                }
                .onFailure { showToast("เก็บเข้าคลังไม่สำเร็จ: ${it.localizedMessage}", isError = true) }
        }
    }

    fun setListingTarget(card: VaultCard?) {
        _listingTargetCard.value = card
    }

    fun buybackVaultCard(card: VaultCard) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.buybackVaultCard(currentUserId, profile, card)
                .onSuccess { showToast("ขายคืนสำเร็จ รับเงินเข้ากระเป๋าแล้ว") }
                .onFailure { showToast("ขายคืนไม่สำเร็จ: ${it.localizedMessage}", isError = true) }
        }
    }

    fun listVaultCard(card: VaultCard, priceUsd: Double) {
        val profile = (profileState.value as? UiState.Success)?.data
        val sellerName = profile?.displayName ?: displayName ?: "Collector"
        viewModelScope.launch {
            repository.listVaultCardOnMarket(currentUserId, sellerName, card, priceUsd)
                .onSuccess {
                    _listingTargetCard.value = null
                    showToast("ตั้งขายบนตลาด P2P เรียบร้อย")
                }
                .onFailure { showToast("ตั้งขายไม่สำเร็จ: ${it.localizedMessage}", isError = true) }
        }
    }

    fun delistVaultCard(card: VaultCard) {
        viewModelScope.launch {
            repository.delistVaultCard(currentUserId, card)
                .onSuccess { showToast("ยกเลิกการตั้งขายแล้ว การ์ดกลับเข้าคลัง") }
                .onFailure { showToast("ยกเลิกไม่สำเร็จ: ${it.localizedMessage}", isError = true) }
        }
    }

    fun cancelMarketListing(listing: MarketListing) {
        viewModelScope.launch {
            repository.cancelMarketListing(currentUserId, listing)
                .onSuccess { showToast("ยกเลิกรายการขายแล้ว") }
                .onFailure { showToast("ยกเลิกไม่สำเร็จ: ${it.localizedMessage}", isError = true) }
        }
    }

    fun claimSoldProceeds(card: VaultCard, listing: MarketListing) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val feePct = whiteLabelConfig.value.sellerFeePct
        viewModelScope.launch {
            repository.claimSoldListingPayout(currentUserId, profile, card, listing, feePct)
                .onSuccess { showToast("รับเงินจากการขาย P2P เรียบร้อย") }
                .onFailure { showToast("รับเงินไม่สำเร็จ: ${it.localizedMessage}", isError = true) }
        }
    }

    fun buyMarketListing(listing: MarketListing, onInsufficientFunds: () -> Unit) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        if (profile.walletUsd < listing.priceUsd) {
            showToast("ยอดเงินไม่พอ กรุณาเติมเครดิต", isError = true)
            onInsufficientFunds()
            return
        }
        val config = whiteLabelConfig.value
        viewModelScope.launch {
            repository.buyMarketListing(currentUserId, profile, listing, config.buybackRatePct, config.partnerVault)
                .onSuccess { showToast("ซื้อการ์ดเข้าคลังเรียบร้อย (0% ค่าธรรมเนียมผู้ซื้อ)") }
                .onFailure { showToast("ซื้อไม่สำเร็จ: ${it.localizedMessage}", isError = true) }
        }
    }

    fun buyPartnerHouseDeal(deal: PartnerHouseDeal, onInsufficientFunds: () -> Unit) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        if (profile.walletUsd < deal.priceUsd) {
            showToast("ยอดเงินไม่พอ กรุณาเติมเครดิต", isError = true)
            onInsufficientFunds()
            return
        }
        val config = whiteLabelConfig.value
        viewModelScope.launch {
            repository.buyPartnerHouseDeal(currentUserId, profile, deal, config.buybackRatePct)
                .onSuccess { showToast("ซื้อการ์ดจากคลังพาร์ทเนอร์เข้าตู้เซฟสำเร็จ") }
                .onFailure { showToast("ซื้อไม่สำเร็จ: ${it.localizedMessage}", isError = true) }
        }
    }

    fun createDropshipOrder(
        card: VaultCard,
        recipientName: String,
        recipientPhone: String,
        shippingAddress: String,
        onSuccess: () -> Unit,
        onInsufficientFunds: () -> Unit
    ) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        if (profile.walletUsd < 12.0) {
            showToast("ยอดเงินไม่พอสำหรับค่าจัดส่งพาร์ทเนอร์ ($12)", isError = true)
            onInsufficientFunds()
            return
        }
        val config = whiteLabelConfig.value
        viewModelScope.launch {
            val payload = JSONObject().apply {
                put("userId", currentUserId)
                put("vaultCardId", card.id)
                put("cardName", card.name)
                put("certNumber", card.certNumber)
                put("partnerVault", card.partnerVault)
                put("recipientName", recipientName)
            }
            val dispatchRes = webhookClient.dispatchEvent(
                webhookUrl = config.webhookUrl,
                eventName = "dropship.order.created",
                payload = payload
            )
            val webhookStatus = when (dispatchRes) {
                is WebhookDispatchResult.LiveDelivered -> "LIVE_DELIVERED"
                is WebhookDispatchResult.LiveFailed -> "LIVE_FAILED"
                is WebhookDispatchResult.SandboxNotConfigured -> "SANDBOX"
            }

            repository.createDropshipOrder(
                userId = currentUserId,
                profile = profile,
                card = card,
                recipientName = recipientName,
                recipientPhone = recipientPhone,
                shippingAddress = shippingAddress,
                webhookStatus = webhookStatus
            ).onSuccess {
                onSuccess()
                val msg = when (dispatchRes) {
                    is WebhookDispatchResult.LiveDelivered -> "ส่งคำสั่ง Dropship & ยิง Webhook สำเร็จ (HTTP ${dispatchRes.httpCode})"
                    is WebhookDispatchResult.LiveFailed -> "บันทึก Dropship แล้ว แต่ Webhook ตอบกลับผิดพลาด (${dispatchRes.reason})"
                    is WebhookDispatchResult.SandboxNotConfigured -> "สร้างคำสั่ง Dropship สำเร็จ (Sandbox Mode)"
                }
                showToast(msg)
            }.onFailure {
                showToast("ส่งคำสั่งจัดส่งไม่สำเร็จ: ${it.localizedMessage}", isError = true)
            }
        }
    }

    fun advanceDropshipOrder(order: DropshipOrder) {
        val config = whiteLabelConfig.value
        viewModelScope.launch {
            val dispatchRes = webhookClient.dispatchEvent(
                webhookUrl = config.webhookUrl,
                eventName = "dropship.order.sync",
                payload = JSONObject().apply {
                    put("orderId", order.id)
                    put("trackingCode", order.trackingCode)
                    put("currentStatus", order.status)
                }
            )
            val nextWebhookStatus = when (dispatchRes) {
                is WebhookDispatchResult.LiveDelivered -> "LIVE_DELIVERED"
                is WebhookDispatchResult.LiveFailed -> "LIVE_FAILED"
                is WebhookDispatchResult.SandboxNotConfigured -> "SANDBOX"
            }
            repository.advanceDropshipStatus(currentUserId, order, nextWebhookStatus)
                .onSuccess { showToast("อัปเดตสถานะคลังพาร์ทเนอร์แล้ว") }
                .onFailure { showToast("อัปเดตสถานะไม่สำเร็จ", isError = true) }
        }
    }

    fun testPartnerWebhook(url: String) {
        viewModelScope.launch {
            val res = webhookClient.dispatchEvent(
                webhookUrl = url,
                eventName = "cardvault.webhook.ping",
                payload = JSONObject().apply {
                    put("brandName", whiteLabelConfig.value.brandName)
                    put("partnerVault", whiteLabelConfig.value.partnerVault)
                }
            )
            when (res) {
                is WebhookDispatchResult.LiveDelivered ->
                    showToast("เชื่อมต่อ Webhook สำเร็จ (HTTP ${res.httpCode})")
                is WebhookDispatchResult.LiveFailed ->
                    showToast("ยิง Webhook ไม่สำเร็จ: ${res.reason}", isError = true)
                is WebhookDispatchResult.SandboxNotConfigured ->
                    showToast("ยังเป็น URL ตัวอย่าง (.example.com) — ระบุ HTTPS Webhook จริงเพื่อทดสอบยิง", isError = true)
            }
        }
    }

    fun saveWhiteLabelConfig(
        brandName: String,
        brandSlug: String,
        tagline: String,
        accent: BrandAccent,
        partnerVault: String,
        webhookUrl: String,
        buybackRatePct: Long,
        sellerFeePct: Long
    ) {
        viewModelScope.launch {
            repository.saveWhiteLabelConfig(
                userId = currentUserId,
                brandName = brandName,
                brandSlug = brandSlug,
                tagline = tagline,
                accent = accent,
                partnerVault = partnerVault,
                webhookUrl = webhookUrl,
                buybackRatePct = buybackRatePct,
                sellerFeePct = sellerFeePct
            ).onSuccess {
                showToast("บันทึกการตั้งค่าแบรนด์ White-Label สำเร็จ")
            }.onFailure {
                showToast("บันทึกการตั้งค่าไม่สำเร็จ: ${it.localizedMessage}", isError = true)
            }
        }
    }

    fun exportTenantBundleJson(): String {
        val cfg = whiteLabelConfig.value
        val root = JSONObject().apply {
            put("brandName", cfg.brandName)
            put("brandSlug", cfg.brandSlug)
            put("tagline", cfg.tagline)
            put("accentKey", cfg.accentKey)
            put("partnerVault", cfg.partnerVault)
            put("webhookUrl", cfg.webhookUrl)
            put("buybackRatePct", cfg.buybackRatePct)
            put("sellerFeePct", cfg.sellerFeePct)
            put("poolSize", _cardPool.value.size)
        }
        return root.toString(2)
    }

    fun exportPoolJson(): String {
        val arr = JSONArray()
        _cardPool.value.take(12).forEach { card ->
            arr.put(
                JSONObject().apply {
                    put("id", card.id)
                    put("name", card.name)
                    put("set", card.setName)
                    put("grade", card.grade)
                    put("fmv", card.fmvUsd)
                    put("category", card.category)
                    put("image", card.imageUrl)
                }
            )
        }
        return arr.toString(2)
    }

    fun importPoolJson(rawJson: String) {
        try {
            val arr = JSONArray(rawJson)
            if (arr.length() == 0) throw IllegalArgumentException("Empty array")
            val parsed = buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val name = obj.optString("name").trim()
                    if (name.isEmpty()) continue
                    add(
                        CatalogCard(
                            id = obj.optString("id").ifBlank { "custom-$i" },
                            name = name,
                            setName = obj.optString("set", "Custom Partner Set"),
                            grade = obj.optString("grade", "PSA 10 GEM MINT"),
                            fmvUsd = obj.optDouble("fmv", 25.0).coerceAtLeast(1.0),
                            category = obj.optString("category", "Pokémon"),
                            imageUrl = obj.optString("image", "")
                        )
                    )
                }
            }
            if (parsed.isEmpty()) throw IllegalArgumentException("No valid cards")
            _cardPool.value = parsed
            showToast("อัปเดต Pool การ์ดสำเร็จ (${parsed.size} ใบ)")
        } catch (_: Exception) {
            showToast("รูปแบบ JSON ไม่ถูกต้อง กรุณาตรวจสอบอีกครั้ง", isError = true)
        }
    }

    private companion object {
        const val TAG = "CardVaultVM"
    }
}
