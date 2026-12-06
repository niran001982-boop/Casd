package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.SettingsSuggest
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.firebase.CardVaultRepository
import com.example.data.firebase.authStateFlow
import com.example.data.firebase.signOutUser
import com.example.data.model.BrandAccent
import com.example.data.model.PackDefinition
import com.example.data.model.PullHistoryItem
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.VaultCard
import com.example.data.network.GroundedCatalog
import com.example.data.network.PokemonTcgApiService
import com.example.ui.components.DropshipRedeemDialog
import com.example.ui.components.FairnessProofDialog
import com.example.ui.components.LegalComplianceDialog
import com.example.ui.components.ListMarketDialog
import com.example.ui.components.LivePullTicker
import com.example.ui.components.PackOddsDialog
import com.example.ui.components.PackRipAndRevealDialog
import com.example.ui.components.TopWalletBar
import com.example.ui.components.WalletAndPayoutDialog
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.MarketScreen
import com.example.ui.screens.VaultScreen
import com.example.ui.screens.VendingScreen
import com.example.ui.screens.WhiteLabelScreen
import com.example.ui.theme.CardVaultTheme
import com.example.ui.theme.VaultSlate
import com.example.ui.viewmodel.CardVaultViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CardVaultTheme {
                AppNavigation()
            }
        }
    }
}

private enum class MainTab(val label: String, val icon: ImageVector) {
    VENDING("ตู้สุ่มการ์ด", Icons.Filled.Style),
    VAULT("คลังของฉัน", Icons.Filled.Inventory2),
    MARKET("ตลาด P2P", Icons.Filled.Storefront),
    WHITELABEL("White-Label", Icons.Filled.SettingsSuggest)
}

@Composable
fun AppNavigation(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(
            onAuthSuccess = { /* AuthStateListener updates automatically */ },
            modifier = Modifier.statusBarsPadding()
        )
    } else {
        val uid = user.uid
        key(uid) {
            CardVaultAuthenticatedShell(
                currentUserId = uid,
                displayName = user.displayName ?: user.email ?: "Collector"
            )
        }
    }
}

@Composable
private fun CardVaultAuthenticatedShell(
    currentUserId: String,
    displayName: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val viewModel: CardVaultViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                CardVaultViewModel(
                    repository = CardVaultRepository(db),
                    apiService = PokemonTcgApiService.create(),
                    currentUserId = currentUserId,
                    displayName = displayName
                )
            }
        }
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val whiteLabel by viewModel.whiteLabelConfig.collectAsStateWithLifecycle()
    val kycProfile by viewModel.payoutKycProfile.collectAsStateWithLifecycle()
    val withdrawals by viewModel.withdrawalRequests.collectAsStateWithLifecycle()
    val vaultCards by viewModel.vaultCards.collectAsStateWithLifecycle()
    val pullHistory by viewModel.pullHistory.collectAsStateWithLifecycle()
    val dropshipOrders by viewModel.dropshipOrders.collectAsStateWithLifecycle()
    val activeMarketListings by viewModel.activeMarketListings.collectAsStateWithLifecycle()
    val sellerListings by viewModel.sellerListings.collectAsStateWithLifecycle()
    val cardPool by viewModel.cardPool.collectAsStateWithLifecycle()
    val apiSyncStatus by viewModel.apiSyncStatus.collectAsStateWithLifecycle()
    val soundEnabled by viewModel.soundEnabled.collectAsStateWithLifecycle()
    val rippingPack by viewModel.rippingPack.collectAsStateWithLifecycle()
    val isRipping by viewModel.isRipping.collectAsStateWithLifecycle()
    val pendingPull by viewModel.pendingPull.collectAsStateWithLifecycle()
    val listingTargetCard by viewModel.listingTargetCard.collectAsStateWithLifecycle()
    val livePaymentResult by viewModel.livePaymentResult.collectAsStateWithLifecycle()
    val toast by viewModel.toast.collectAsStateWithLifecycle()

    var activeTab by remember { mutableStateOf(MainTab.VENDING) }
    var oddsPack by remember { mutableStateOf<PackDefinition?>(null) }
    var showTopUp by remember { mutableStateOf(false) }
    var showLegalDialog by remember { mutableStateOf(false) }
    var inspectingPull by remember { mutableStateOf<PullHistoryItem?>(null) }
    var redeemTargetCard by remember { mutableStateOf<VaultCard?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(toast) {
        val current = toast
        if (current != null) {
            snackbarHostState.showSnackbar(current.text)
            viewModel.clearToast()
        }
    }

    if (activeTab != MainTab.VENDING) {
        BackHandler { activeTab = MainTab.VENDING }
    }

    val brandAccent = BrandAccent.fromRaw(whiteLabel.accentKey).color
    val profile = (profileState as? UiState.Success)?.data ?: UserProfile(
        userId = currentUserId,
        displayName = displayName
    )

    CardVaultTheme(brandAccentColor = brandAccent) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    Column {
                        LivePullTicker(items = GroundedCatalog.TICKER_ITEMS)
                        TopWalletBar(
                            brandName = whiteLabel.brandName,
                            walletUsd = profile.walletUsd,
                            currency = profile.currency,
                            soundEnabled = soundEnabled,
                            userDisplayName = profile.displayName,
                            onToggleCurrency = { viewModel.toggleCurrency() },
                            onToggleSound = { viewModel.toggleSound() },
                            onOpenTopUp = { showTopUp = true },
                            onOpenLegal = { showLegalDialog = true },
                            onSignOut = {
                                signOutUser(credentialManager, scope)
                            }
                        )
                    }
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(containerColor = VaultSlate) {
                            MainTab.entries.forEach { tab ->
                                NavigationBarItem(
                                    selected = activeTab == tab,
                                    onClick = { activeTab = tab },
                                    icon = {
                                        if (tab == MainTab.VAULT && vaultCards.isNotEmpty()) {
                                            BadgedBox(badge = { Badge { Text("${vaultCards.size}") } }) {
                                                Icon(tab.icon, contentDescription = tab.label)
                                            }
                                        } else {
                                            Icon(tab.icon, contentDescription = tab.label)
                                        }
                                    },
                                    label = { Text(tab.label, maxLines = 1) },
                                    modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(containerColor = VaultSlate) {
                            MainTab.entries.forEach { tab ->
                                NavigationRailItem(
                                    selected = activeTab == tab,
                                    onClick = { activeTab = tab },
                                    icon = {
                                        if (tab == MainTab.VAULT && vaultCards.isNotEmpty()) {
                                            BadgedBox(badge = { Badge { Text("${vaultCards.size}") } }) {
                                                Icon(tab.icon, contentDescription = tab.label)
                                            }
                                        } else {
                                            Icon(tab.icon, contentDescription = tab.label)
                                        }
                                    },
                                    label = { Text(tab.label) },
                                    modifier = Modifier.testTag("rail_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        when (profileState) {
                            UiState.Loading -> {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator()
                                }
                            }
                            is UiState.Error -> {
                                val err = (profileState as UiState.Error).message
                                Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "เกิดข้อผิดพลาด: $err",
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                            is UiState.Success -> {
                                when (activeTab) {
                                    MainTab.VENDING -> VendingScreen(
                                        profile = profile,
                                        whiteLabel = whiteLabel,
                                        apiSyncStatus = apiSyncStatus,
                                        pullHistory = pullHistory,
                                        onSyncApi = { viewModel.syncLiveCards(silent = false) },
                                        onShowOdds = { oddsPack = it },
                                        onOpenPack = { pack ->
                                            viewModel.openPack(pack) { showTopUp = true }
                                        },
                                        onInspectPull = { inspectingPull = it },
                                        onOpenLegal = { showLegalDialog = true }
                                    )
                                    MainTab.VAULT -> VaultScreen(
                                        profile = profile,
                                        whiteLabel = whiteLabel,
                                        vaultCards = vaultCards,
                                        sellerListings = sellerListings,
                                        dropshipOrders = dropshipOrders,
                                        onBuybackCard = { viewModel.buybackVaultCard(it) },
                                        onListCard = { viewModel.setListingTarget(it) },
                                        onDelistCard = { viewModel.delistVaultCard(it) },
                                        onClaimSoldProceeds = { card, listing ->
                                            viewModel.claimSoldProceeds(card, listing)
                                        },
                                        onRedeemDropship = { redeemTargetCard = it },
                                        onAdvanceDropshipOrder = { viewModel.advanceDropshipOrder(it) }
                                    )
                                    MainTab.MARKET -> MarketScreen(
                                        currentUserId = currentUserId,
                                        profile = profile,
                                        whiteLabel = whiteLabel,
                                        activeListings = activeMarketListings,
                                        onBuyListing = { listing ->
                                            viewModel.buyMarketListing(listing) { showTopUp = true }
                                        },
                                        onCancelListing = { viewModel.cancelMarketListing(it) },
                                        onBuyHouseDeal = { deal ->
                                            viewModel.buyPartnerHouseDeal(deal) { showTopUp = true }
                                        }
                                    )
                                    MainTab.WHITELABEL -> WhiteLabelScreen(
                                        profile = profile,
                                        whiteLabel = whiteLabel,
                                        kycProfile = kycProfile,
                                        apiSyncStatus = apiSyncStatus,
                                        poolSize = cardPool.size,
                                        initialPoolJson = remember(cardPool) { viewModel.exportPoolJson() },
                                        onSaveWhiteLabel = { brandNameArg, slugArg, taglineArg, accentArg, vaultArg, webhookArg, buybackArg, feeArg ->
                                            viewModel.saveWhiteLabelConfig(
                                                brandName = brandNameArg,
                                                brandSlug = slugArg,
                                                tagline = taglineArg,
                                                accent = accentArg,
                                                partnerVault = vaultArg,
                                                webhookUrl = webhookArg,
                                                buybackRatePct = buybackArg,
                                                sellerFeePct = feeArg
                                            )
                                        },
                                        onTestWebhook = { viewModel.testPartnerWebhook(it) },
                                        onExportTenantJson = { viewModel.exportTenantBundleJson() },
                                        onExportPoolJson = { viewModel.exportPoolJson() },
                                        onImportPoolJson = { viewModel.importPoolJson(it) },
                                        onOpenWalletKyc = { showTopUp = true },
                                        onOpenLegal = { showLegalDialog = true },
                                        onNotify = { viewModel.showToast(it) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            oddsPack?.let { pack ->
                PackOddsDialog(
                    pack = pack,
                    currency = profile.currency,
                    onDismiss = { oddsPack = null }
                )
            }

            val currentRipPack = rippingPack
            val currentPull = pendingPull
            if (currentRipPack != null && currentPull != null) {
                PackRipAndRevealDialog(
                    pack = currentRipPack,
                    isRipping = isRipping,
                    pendingPull = currentPull,
                    currency = profile.currency,
                    buybackRatePct = whiteLabel.buybackRatePct,
                    soundEnabled = soundEnabled,
                    onBuyback = { viewModel.finalizePullBuyback() },
                    onKeepVault = { viewModel.finalizePullToVault(openListingAfter = false) },
                    onListMarket = { viewModel.finalizePullToVault(openListingAfter = true) }
                )
            }

            if (showTopUp) {
                WalletAndPayoutDialog(
                    profile = profile,
                    kycProfile = kycProfile,
                    withdrawals = withdrawals,
                    livePaymentResult = livePaymentResult,
                    onSandboxTopUp = { viewModel.topUpWallet(it) },
                    onRequestLiveCharge = { amt, channel -> viewModel.requestLivePaymentCharge(amt, channel) },
                    onSaveKyc = { holder, bank, acct, pp, tax4 ->
                        viewModel.savePayoutKycProfile(holder, bank, acct, pp, tax4)
                    },
                    onRequestWithdrawal = { amt, method -> viewModel.requestWithdrawal(amt, method) },
                    onClearLivePayment = { viewModel.clearLivePaymentResult() },
                    onDismiss = { showTopUp = false }
                )
            }

            if (showLegalDialog) {
                LegalComplianceDialog(
                    termsVersion = profile.termsVersion,
                    onAcceptTerms = { viewModel.acceptCommercialTerms() },
                    onDismiss = { showLegalDialog = false }
                )
            }

            inspectingPull?.let { pullItem ->
                FairnessProofDialog(
                    pull = pullItem,
                    currency = profile.currency,
                    onDismiss = { inspectingPull = null }
                )
            }

            listingTargetCard?.let { card ->
                ListMarketDialog(
                    card = card,
                    sellerFeePct = whiteLabel.sellerFeePct,
                    currency = profile.currency,
                    onConfirmList = { price -> viewModel.listVaultCard(card, price) },
                    onDismiss = { viewModel.setListingTarget(null) }
                )
            }

            redeemTargetCard?.let { card ->
                DropshipRedeemDialog(
                    card = card,
                    currency = profile.currency,
                    onSubmitDropship = { name, phone, address ->
                        viewModel.createDropshipOrder(
                            card = card,
                            recipientName = name,
                            recipientPhone = phone,
                            shippingAddress = address,
                            onSuccess = { redeemTargetCard = null },
                            onInsufficientFunds = {
                                redeemTargetCard = null
                                showTopUp = true
                            }
                        )
                    },
                    onDismiss = { redeemTargetCard = null }
                )
            }
        }
    }
}
