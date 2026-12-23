package com.example.ui.navigation

import android.Manifest
import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import coil.ImageLoader
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.R
import java.io.File
import com.example.data.repository.AdminOpsRepository
import com.example.data.repository.CartAndOrderRepository
import com.example.data.repository.RewardsRepository
import com.example.data.repository.StoreRepository
import com.example.data.util.AdminOrderAlertHelper
import com.example.data.util.AppLanguage
import com.example.data.util.AppThemeMode
import com.example.data.util.AppUpdateChecker
import com.example.data.util.AppUpdateInfo
import com.example.data.util.CloudImageFetcherFactory
import com.example.data.util.LocalNotificationHelper
import com.example.data.util.PreferencesManager
import com.example.data.util.UpdateCheckResult
import com.example.ui.auth.SignInScreen
import com.example.ui.auth.signOutUser
import com.example.ui.components.APP_SHARE_LINK
import com.example.ui.components.AppLaunchAnimationOverlay
import com.example.ui.components.LocalAppFirestore
import com.example.ui.components.LocalAppImageLoader
import com.example.ui.components.ShareQrDialog
import com.example.ui.components.ShareTarget
import com.example.ui.i18n.getStrings
import com.example.ui.screens.AccountScreen
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.CartScreen
import com.example.ui.screens.CatalogScreen
import com.example.ui.screens.CheckoutScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.ProductDetailScreen
import com.example.ui.screens.ReferAndEarnScreen
import com.example.ui.screens.SpinAndWinScreen
import com.example.ui.screens.VisualSearchScreen
import com.example.ui.screens.WalletScreen
import com.example.ui.viewmodel.BigBazerViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch

enum class MainTab { HOME, CATALOG, CART, ORDERS, ACCOUNT }

sealed interface OverlayRoute {
    data object None : OverlayRoute
    data class ProductDetail(val productId: String) : OverlayRoute
    data object Checkout : OverlayRoute
    data object AdminPanel : OverlayRoute
    data object VisualSearch : OverlayRoute
    data object SpinAndWin : OverlayRoute
    data object ReferAndEarn : OverlayRoute
    data object Wallet : OverlayRoute
}

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth -> trySend(auth.currentUser) }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

@Composable
fun BigBazerAppRoot(
    language: AppLanguage,
    themeMode: AppThemeMode,
    prefsManager: PreferencesManager,
    pendingOpenTarget: String? = null,
    onConsumeOpenTarget: () -> Unit = {}
) {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val db = remember(context) {
        FirebaseFirestore.getInstance(context.applicationContext.getString(R.string.firestore_database_id))
    }
    val imageLoader = remember(context, db) {
        val appCtx = context.applicationContext
        ImageLoader.Builder(appCtx)
            .components { add(CloudImageFetcherFactory(appCtx, db)) }
            .memoryCache {
                MemoryCache.Builder(appCtx)
                    .maxSizePercent(0.30)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(File(appCtx.cacheDir, "coil_image_cache"))
                    .maxSizeBytes(50L * 1024L * 1024L)
                    .build()
            }
            .allowRgb565(true)
            .crossfade(false)
            .build()
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    val strings = getStrings(language)
    var availableUpdate by remember { mutableStateOf<AppUpdateInfo?>(null) }
    var showUpdateDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (AppUpdateChecker.shouldAutoCheckNow()) {
            when (val res = AppUpdateChecker.checkForUpdate()) {
                is UpdateCheckResult.UpdateAvailable -> {
                    availableUpdate = res.info
                    showUpdateDialog = true
                }
                else -> Unit
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && AppUpdateChecker.shouldAutoCheckNow()) {
                scope.launch {
                    when (val res = AppUpdateChecker.checkForUpdate()) {
                        is UpdateCheckResult.UpdateAvailable -> {
                            val isNewerTag = availableUpdate?.buildNumber != res.info.buildNumber
                            availableUpdate = res.info
                            if (isNewerTag) showUpdateDialog = true
                        }
                        else -> Unit
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var showLaunchAnimation by rememberSaveable { mutableStateOf(pendingOpenTarget.isNullOrBlank()) }
    var splashProductsLoaded by remember { mutableStateOf(false) }
    var splashProductCount by remember { mutableIntStateOf(0) }

    if (showUpdateDialog && availableUpdate != null && !showLaunchAnimation) {
        val update = availableUpdate!!
        AlertDialog(
            onDismissRequest = { showUpdateDialog = false },
            title = { Text("${strings.updateAvailableTitle} (${update.versionTag})") },
            text = {
                Text(
                    buildString {
                        append(strings.updateAvailableBody)
                        append("\n\n${strings.currentVersionLabel}: ${AppUpdateChecker.currentVersionLabel()}")
                        if (update.releaseNotes.isNotBlank()) {
                            append("\n\n${update.releaseNotes.take(240)}")
                        }
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showUpdateDialog = false
                        AppUpdateChecker.openUpdateDownload(context, update)
                    },
                    modifier = Modifier.testTag("update_now_dialog_btn")
                ) {
                    Text(strings.updateNow)
                }
            },
            dismissButton = {
                TextButton(onClick = { showUpdateDialog = false }) {
                    Text(strings.later)
                }
            }
        )
    }

    CompositionLocalProvider(
        LocalAppImageLoader provides imageLoader,
        LocalAppFirestore provides db
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            val user = currentUser
            if (user == null) {
                SignInScreen(
                    language = language,
                    onLanguageChange = { lang -> scope.launch { prefsManager.setLanguage(lang) } },
                    onAuthSuccess = {}
                )
            } else {
                key(user.uid) {
                    AuthenticatedStoreApp(
                        currentUserId = user.uid,
                        language = language,
                        themeMode = themeMode,
                        deferHeavyUi = showLaunchAnimation,
                        availableUpdate = availableUpdate,
                        pendingOpenTarget = pendingOpenTarget,
                        onConsumeOpenTarget = onConsumeOpenTarget,
                        onCatalogStatusChange = { loaded, count ->
                            splashProductsLoaded = loaded
                            splashProductCount = count
                        },
                        onUpdateFound = { info, openDialog ->
                            availableUpdate = info
                            if (openDialog) showUpdateDialog = true
                        },
                        onLanguageChange = { lang -> scope.launch { prefsManager.setLanguage(lang) } },
                        onThemeChange = { mode -> scope.launch { prefsManager.setThemeMode(mode) } },
                        onSignOut = {
                            AdminOrderAlertHelper.setAdminDeviceEnabled(context, false)
                            val cm = CredentialManager.create(context)
                            signOutUser(cm, scope)
                        }
                    )
                }
            }

            AnimatedVisibility(
                visible = showLaunchAnimation,
                exit = fadeOut(animationSpec = tween(260))
            ) {
                AppLaunchAnimationOverlay(
                    language = language,
                    productsLoaded = splashProductsLoaded,
                    productCount = splashProductCount,
                    durationMs = 5_000,
                    onFinished = { showLaunchAnimation = false }
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedStoreApp(
    currentUserId: String,
    language: AppLanguage,
    themeMode: AppThemeMode,
    deferHeavyUi: Boolean = false,
    availableUpdate: AppUpdateInfo?,
    pendingOpenTarget: String? = null,
    onConsumeOpenTarget: () -> Unit = {},
    onCatalogStatusChange: (Boolean, Int) -> Unit = { _, _ -> },
    onUpdateFound: (AppUpdateInfo?, Boolean) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onThemeChange: (AppThemeMode) -> Unit,
    onSignOut: () -> Unit
) {
    val vm: BigBazerViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) as Application
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                BigBazerViewModel(
                    storeRepo = StoreRepository(db),
                    cartRepo = CartAndOrderRepository(db),
                    adminRepo = AdminOpsRepository(db),
                    rewardsRepo = RewardsRepository(db),
                    currentUserId = currentUserId,
                    appContext = app.applicationContext
                )
            }
        }
    )

    val strings = getStrings(language)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val statusMessage by vm.statusMessage.collectAsStateWithLifecycle()
    val isAdmin by vm.isAdmin.collectAsStateWithLifecycle()
    val isBusy by vm.isBusy.collectAsStateWithLifecycle()
    val userProfile by vm.userProfile.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val products by vm.products.collectAsStateWithLifecycle()
    val shuffledProducts by vm.shuffledProducts.collectAsStateWithLifecycle()
    val isProductsLoading by vm.isProductsLoading.collectAsStateWithLifecycle()
    val isHomeRefreshing by vm.isHomeRefreshing.collectAsStateWithLifecycle()
    val banners by vm.banners.collectAsStateWithLifecycle()

    LaunchedEffect(isProductsLoading, products.size) {
        onCatalogStatusChange(!isProductsLoading, products.size)
    }
    val coupons by vm.coupons.collectAsStateWithLifecycle()
    val shopSettings by vm.shopSettings.collectAsStateWithLifecycle()
    val cartItems by vm.cartItems.collectAsStateWithLifecycle()
    val checkoutSummary by vm.checkoutSummary.collectAsStateWithLifecycle()
    val appliedCoupon by vm.appliedCoupon.collectAsStateWithLifecycle()
    val addresses by vm.addresses.collectAsStateWithLifecycle()
    val wishlist by vm.wishlist.collectAsStateWithLifecycle()
    val recentlyViewedIds by vm.recentlyViewedIds.collectAsStateWithLifecycle()
    val notifications by vm.notifications.collectAsStateWithLifecycle()
    val userOrders by vm.userOrders.collectAsStateWithLifecycle()
    val userPayments by vm.userPayments.collectAsStateWithLifecycle()
    val userTickets by vm.userTickets.collectAsStateWithLifecycle()
    val searchQuery by vm.searchQuery.collectAsStateWithLifecycle()
    val selectedCategoryId by vm.selectedCategoryId.collectAsStateWithLifecycle()
    val maxPriceFilter by vm.maxPriceFilter.collectAsStateWithLifecycle()

    // Admin streams
    val analytics by vm.adminAnalytics.collectAsStateWithLifecycle()
    val allOrders by vm.allOrders.collectAsStateWithLifecycle()
    val allPayments by vm.allPayments.collectAsStateWithLifecycle()
    val allCustomers by vm.allCustomers.collectAsStateWithLifecycle()
    val allTickets by vm.allTickets.collectAsStateWithLifecycle()
    val deletedProducts by vm.deletedProducts.collectAsStateWithLifecycle()
    val backupRecords by vm.backupRecords.collectAsStateWithLifecycle()
    val auditLogs by vm.auditLogs.collectAsStateWithLifecycle()
    val cloudDiagnostics by vm.cloudDiagnostics.collectAsStateWithLifecycle()
    val isQuotaExceeded by vm.isQuotaExceeded.collectAsStateWithLifecycle()
    val liveNewOrders by vm.liveNewOrders.collectAsStateWithLifecycle()
    val incomingOrderAlert by vm.incomingOrderAlert.collectAsStateWithLifecycle()
    val visualSearchState by vm.visualSearchState.collectAsStateWithLifecycle()

    // Spin & Win, Refer & Earn, Customer Wallet
    val rewardSettings by vm.rewardSettings.collectAsStateWithLifecycle()
    val wallet by vm.wallet.collectAsStateWithLifecycle()
    val walletTransactions by vm.walletTransactions.collectAsStateWithLifecycle()
    val userSpinGrants by vm.userSpinGrants.collectAsStateWithLifecycle()
    val pendingSpinsCount by vm.pendingSpinsCount.collectAsStateWithLifecycle()
    val userReferrals by vm.userReferrals.collectAsStateWithLifecycle()
    val myAppliedReferral by vm.myAppliedReferral.collectAsStateWithLifecycle()
    val myReferralCode by vm.myReferralCode.collectAsStateWithLifecycle()
    val useWalletInCheckout by vm.useWalletInCheckout.collectAsStateWithLifecycle()
    val allWallets by vm.allWallets.collectAsStateWithLifecycle()
    val allWalletTransactions by vm.allWalletTransactions.collectAsStateWithLifecycle()
    val allSpinGrants by vm.allSpinGrants.collectAsStateWithLifecycle()
    val allReferrals by vm.allReferrals.collectAsStateWithLifecycle()

    var hasNotifPerm by remember { mutableStateOf(LocalNotificationHelper.hasNotificationPermission(context)) }
    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted -> hasNotifPerm = granted }
    var notifPromptDismissed by remember { mutableStateOf(false) }

    var tabStack by remember { mutableStateOf(listOf(MainTab.HOME)) }
    val currentTab = tabStack.lastOrNull() ?: MainTab.HOME
    var overlayStack by remember { mutableStateOf<List<OverlayRoute>>(emptyList()) }
    val overlay = overlayStack.lastOrNull() ?: OverlayRoute.None
    var adminInitialTab by remember { mutableIntStateOf(0) }

    fun navigateToTab(tab: MainTab) {
        if (tab == MainTab.HOME) {
            tabStack = listOf(MainTab.HOME)
        } else if (tabStack.lastOrNull() != tab) {
            tabStack = tabStack.filterNot { it == tab } + tab
        }
    }

    fun pushOverlay(route: OverlayRoute) {
        if (route != OverlayRoute.None && overlayStack.lastOrNull() != route) {
            overlayStack = overlayStack + route
        }
    }

    fun popOverlay() {
        if (overlayStack.isNotEmpty()) {
            val popped = overlayStack.last()
            if (popped == OverlayRoute.VisualSearch) {
                vm.clearVisualSearch()
            }
            overlayStack = overlayStack.dropLast(1)
        }
    }

    fun clearOverlays() {
        vm.clearVisualSearch()
        overlayStack = emptyList()
    }

    fun openVisualSearch() {
        vm.clearVisualSearch()
        pushOverlay(OverlayRoute.VisualSearch)
    }

    fun openAdminOrdersTab() {
        adminInitialTab = 3
        vm.dismissIncomingOrderAlert()
        pushOverlay(OverlayRoute.AdminPanel)
    }

    LaunchedEffect(overlay) {
        vm.setAdminConsoleOpen(overlay == OverlayRoute.AdminPanel)
    }

    LaunchedEffect(pendingOpenTarget, isAdmin) {
        when (pendingOpenTarget) {
            LocalNotificationHelper.TARGET_ADMIN_ORDERS -> {
                if (isAdmin) {
                    openAdminOrdersTab()
                    onConsumeOpenTarget()
                }
            }
            LocalNotificationHelper.TARGET_MY_ORDERS -> {
                clearOverlays()
                navigateToTab(MainTab.ORDERS)
                onConsumeOpenTarget()
            }
        }
    }
    var shareTarget by remember { mutableStateOf<ShareTarget?>(null) }
    var isCheckingUpdate by remember { mutableStateOf(false) }

    val openAppShareDialog = {
        val storeTitle = shopSettings.shopName.ifBlank { "BIG BAZER BEJJUR" }
        shareTarget = ShareTarget(
            title = storeTitle,
            subtitle = if (language == AppLanguage.TELUGU)
                "బిగ్ బజార్ బెజ్జూర్ యాప్ డౌన్‌లోడ్ చేయడానికి ఈ QR కోడ్ స్కాన్ చేయండి"
            else
                "Scan this QR code to download $storeTitle APK",
            qrContent = APP_SHARE_LINK,
            shareMessage = "Shop at $storeTitle! Download the Android app here: $APP_SHARE_LINK"
        )
    }

    if (shareTarget != null) {
        ShareQrDialog(
            target = shareTarget!!,
            language = language,
            onDismiss = { shareTarget = null }
        )
    }

    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            vm.clearStatusMessage()
        }
    }

    if (isAdmin && incomingOrderAlert != null && overlay != OverlayRoute.AdminPanel) {
        val alertOrder = incomingOrderAlert!!
        val isTe = language == AppLanguage.TELUGU
        val itemsShort = AdminOrderAlertHelper.formatOrderItemsShort(alertOrder)
        AlertDialog(
            onDismissRequest = { vm.dismissIncomingOrderAlert() },
            icon = {
                Icon(
                    imageVector = Icons.Default.NotificationsActive,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(
                    if (isTe) "కొత్త ఆర్డర్ వచ్చింది! • #${alertOrder.orderNumber}"
                    else "New Customer Order! • #${alertOrder.orderNumber}",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "₹${alertOrder.totalAmount.toInt()} • ${alertOrder.paymentMethod} (${alertOrder.paymentStatus})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text("👤 ${alertOrder.customerName.ifBlank { "Customer" }}")
                    if (alertOrder.customerPhone.isNotBlank()) {
                        Text("📞 ${alertOrder.customerPhone}")
                    }
                    val place = listOf(alertOrder.village, alertOrder.mandal)
                        .filter { it.isNotBlank() }
                        .distinct()
                        .joinToString(", ")
                    if (place.isNotBlank()) {
                        Text("📍 $place")
                    }
                    Text("🛍️ $itemsShort", style = MaterialTheme.typography.bodyMedium)
                    if (alertOrder.customerPhone.isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                val dial = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${alertOrder.customerPhone}"))
                                runCatching { context.startActivity(dial) }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isTe) "కస్టమర్‌కు కాల్ చేయండి" else "Call Customer")
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { openAdminOrdersTab() },
                    modifier = Modifier.testTag("incoming_order_view_btn")
                ) {
                    Text(if (isTe) "ఆర్డర్ చూడండి" else "View Order Now")
                }
            },
            dismissButton = {
                TextButton(onClick = { vm.dismissIncomingOrderAlert() }) {
                    Text(strings.later)
                }
            }
        )
    }

    if (overlayStack.isNotEmpty()) {
        BackHandler { popOverlay() }
    } else if (tabStack.size > 1) {
        BackHandler { tabStack = tabStack.dropLast(1) }
    }

    when (val route = overlay) {
        is OverlayRoute.ProductDetail -> {
            val product = products.firstOrNull { it.id == route.productId }
            if (product != null) {
                key("${overlayStack.size}_${route.productId}") {
                    ProductDetailScreen(
                        product = product,
                        allProducts = products,
                        language = language,
                        isWishlisted = wishlist.any { it.productId == product.id },
                        wishlistIds = wishlist.map { it.productId }.toSet(),
                        whatsappNumber = shopSettings.whatsappNumber,
                        deliveryAddress = shopSettings.shopAddress,
                        estimatedDeliveryDays = shopSettings.estimatedDeliveryDays.ifBlank { "Same-Day Local Delivery" },
                        cartBadgeCount = cartItems.sumOf { it.quantity }.toInt(),
                        reviewsFlow = vm.observeReviews(product.id),
                        onBack = ::popOverlay,
                        onRecordViewed = vm::recordRecentlyViewed,
                        onToggleWishlist = vm::toggleWishlist,
                        onAddToCart = { prod, qty, color, size, buyNow ->
                            vm.addToCart(prod, qty, color, size) {
                                if (buyNow) {
                                    navigateToTab(MainTab.CART)
                                    pushOverlay(OverlayRoute.Checkout)
                                }
                            }
                        },
                        onSubmitReview = { rating, comment -> vm.submitReview(product.id, rating, comment) },
                        onProductClick = { pid -> pushOverlay(OverlayRoute.ProductDetail(pid)) },
                        onShareProduct = { prod ->
                            val pName = prod.localizedName(language == AppLanguage.TELUGU)
                            val storeTitle = shopSettings.shopName.ifBlank { "BIG BAZER BEJJUR" }
                            shareTarget = ShareTarget(
                                title = pName,
                                subtitle = "₹${prod.sellingPrice.toInt()} • $storeTitle",
                                qrContent = APP_SHARE_LINK,
                                shareMessage = "Check out $pName for ₹${prod.sellingPrice.toInt()} on $storeTitle! Download app: $APP_SHARE_LINK"
                            )
                        },
                        onSearchClick = {
                            clearOverlays()
                            navigateToTab(MainTab.CATALOG)
                        },
                        onCartClick = {
                            clearOverlays()
                            navigateToTab(MainTab.CART)
                        },
                        onOpenOrders = {
                            clearOverlays()
                            navigateToTab(MainTab.ORDERS)
                        }
                    )
                }
            } else {
                popOverlay()
            }
            return
        }
        OverlayRoute.Checkout -> {
            CheckoutScreen(
                language = language,
                addresses = addresses,
                summary = checkoutSummary,
                shopSettings = shopSettings,
                isBusy = isBusy,
                defaultName = userProfile?.displayName.orEmpty(),
                defaultPhone = userProfile?.phone.orEmpty(),
                walletBalance = wallet.balance,
                useWalletInCheckout = useWalletInCheckout,
                onToggleUseWallet = vm::setUseWalletInCheckout,
                onBack = ::popOverlay,
                onSaveAddress = vm::saveAddress,
                onPlaceOrder = vm::placeOrder,
                onUpdateOrderPayment = vm::updateOrderPaymentOutcome,
                onFormatWhatsAppMessage = vm::formatWhatsAppMessage,
                onDoneToOrders = {
                    clearOverlays()
                    navigateToTab(MainTab.ORDERS)
                }
            )
            return
        }
        OverlayRoute.AdminPanel -> {
            if (isAdmin) {
                AdminPanelScreen(
                    analytics = analytics,
                    products = products,
                    categories = categories,
                    banners = banners,
                    coupons = coupons,
                    orders = allOrders,
                    payments = allPayments,
                    customers = allCustomers,
                    tickets = allTickets,
                    deletedProducts = deletedProducts,
                    backupRecords = backupRecords,
                    auditLogs = auditLogs,
                    shopSettings = shopSettings,
                    isBusy = isBusy,
                    cloudDiagnostics = cloudDiagnostics,
                    snackbarHostState = snackbarHostState,
                    initialTab = adminInitialTab,
                    liveNewOrdersCount = liveNewOrders.size,
                    onBack = ::popOverlay,
                    onUploadImage = vm::uploadSingleProductImage,
                    onUploadVideo = vm::uploadSingleProductVideo,
                    onSaveProduct = { prod, preferredNewId, onSaved -> vm.saveProduct(prod, onSaved, preferredNewId) },
                    onSoftDeleteProduct = vm::softDeleteProduct,
                    onSaveCategory = vm::saveCategory,
                    onInitDefaultCategories = vm::initializeDefaultCategories,
                    onSaveBanner = vm::saveBanner,
                    onDeleteBanner = vm::deleteBanner,
                    onSaveCoupon = vm::saveCoupon,
                    onUpdateOrderStatus = vm::updateOrderStatusAdmin,
                    onProcessRefund = vm::processRefundAdmin,
                    onUpdateTicket = vm::updateTicketAdmin,
                    onBroadcastNotification = vm::broadcastNotificationAdmin,
                    onRestoreProduct = vm::restoreProduct,
                    onPermanentDeleteProduct = vm::permanentlyDeleteProduct,
                    onCheckCloudDiagnostics = vm::checkCloudDiagnostics,
                    onRecoverHiddenProducts = vm::recoverHiddenProducts,
                    onRunBackup = vm::runBackupNow,
                    onRestoreFromBackup = vm::restoreFromBackup,
                    onUpdateShopSettings = vm::updateShopSettings,
                    rewardSettings = rewardSettings,
                    allSpinGrants = allSpinGrants,
                    allReferrals = allReferrals,
                    allWallets = allWallets,
                    allWalletTransactions = allWalletTransactions,
                    onSaveRewardSettings = vm::saveRewardSettingsAdmin,
                    onAdjustWallet = vm::adjustWalletAdmin
                )
                return
            } else {
                popOverlay()
            }
        }
        OverlayRoute.VisualSearch -> {
            VisualSearchScreen(
                language = language,
                uiState = visualSearchState,
                wishlist = wishlist,
                shopSettings = shopSettings,
                onAnalyzePhoto = vm::analyzeVisualSearchPhoto,
                onRetakePhoto = vm::clearVisualSearch,
                onProductClick = { pid -> pushOverlay(OverlayRoute.ProductDetail(pid)) },
                onToggleWishlist = vm::toggleWishlist,
                onQuickAdd = { prod -> vm.addToCart(prod) },
                onSearchKeywordClick = { kw ->
                    vm.setMaxPriceFilter(null)
                    vm.selectCategory(null)
                    vm.setSearchQuery(kw)
                    clearOverlays()
                    navigateToTab(MainTab.CATALOG)
                },
                onBrowseStore = {
                    vm.setSearchQuery("")
                    vm.selectCategory(null)
                    vm.setMaxPriceFilter(null)
                    clearOverlays()
                    navigateToTab(MainTab.CATALOG)
                },
                onBack = ::popOverlay
            )
            return
        }
        OverlayRoute.SpinAndWin -> {
            SpinAndWinScreen(
                language = language,
                rewardSettings = rewardSettings,
                spinGrants = userSpinGrants,
                walletBalance = wallet.balance,
                isBusy = isBusy,
                snackbarHostState = snackbarHostState,
                onSpinOrder = vm::spinWheelForOrder,
                onOpenWallet = { pushOverlay(OverlayRoute.Wallet) },
                onBack = ::popOverlay
            )
            return
        }
        OverlayRoute.ReferAndEarn -> {
            ReferAndEarnScreen(
                language = language,
                myReferralCode = myReferralCode,
                rewardSettings = rewardSettings,
                myAppliedReferral = myAppliedReferral,
                myReferrals = userReferrals,
                hasCompletedAnyOrder = userOrders.any { it.orderStatus == "DELIVERED" },
                isBusy = isBusy,
                snackbarHostState = snackbarHostState,
                onApplyCode = vm::applyFriendReferralCode,
                onCopyCodeSuccess = vm::showMessage,
                onBack = ::popOverlay
            )
            return
        }
        OverlayRoute.Wallet -> {
            WalletScreen(
                language = language,
                wallet = wallet,
                transactions = walletTransactions,
                pendingSpinsCount = pendingSpinsCount,
                showSpinOption = pendingSpinsCount > 0 || userSpinGrants.isNotEmpty(),
                onOpenSpinAndWin = { pushOverlay(OverlayRoute.SpinAndWin) },
                onOpenReferAndEarn = { pushOverlay(OverlayRoute.ReferAndEarn) },
                onBack = ::popOverlay
            )
            return
        }
        OverlayRoute.None -> Unit
    }

    if (deferHeavyUi) {
        Box(modifier = Modifier.fillMaxSize())
        return
    }

    val cartBadgeCount = cartItems.sumOf { it.quantity }.toInt()
    val navItems = listOf(
        Triple(MainTab.HOME, strings.navHome, Icons.Default.Home),
        Triple(MainTab.CATALOG, strings.navCategories, Icons.Default.Category),
        Triple(MainTab.CART, strings.navCart, Icons.Default.ShoppingCart),
        Triple(MainTab.ORDERS, strings.navOrders, Icons.AutoMirrored.Filled.ReceiptLong),
        Triple(MainTab.ACCOUNT, strings.navAccount, Icons.Default.Person)
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        navItems.forEach { (tab, label, icon) ->
                            NavigationBarItem(
                                selected = currentTab == tab,
                                onClick = { navigateToTab(tab) },
                                icon = {
                                    if (tab == MainTab.CART && cartBadgeCount > 0) {
                                        BadgedBox(badge = { Badge { Text("$cartBadgeCount") } }) {
                                            Icon(icon, contentDescription = label)
                                        }
                                    } else if (tab == MainTab.ACCOUNT && isAdmin && liveNewOrders.isNotEmpty()) {
                                        BadgedBox(badge = { Badge { Text("${liveNewOrders.size}") } }) {
                                            Icon(icon, contentDescription = label)
                                        }
                                    } else {
                                        Icon(icon, contentDescription = label)
                                    }
                                },
                                label = { Text(label, maxLines = 1) },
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
                    NavigationRail {
                        navItems.forEach { (tab, label, icon) ->
                            NavigationRailItem(
                                selected = currentTab == tab,
                                onClick = { navigateToTab(tab) },
                                icon = {
                                    if (tab == MainTab.CART && cartBadgeCount > 0) {
                                        BadgedBox(badge = { Badge { Text("$cartBadgeCount") } }) {
                                            Icon(icon, contentDescription = label)
                                        }
                                    } else if (tab == MainTab.ACCOUNT && isAdmin && liveNewOrders.isNotEmpty()) {
                                        BadgedBox(badge = { Badge { Text("${liveNewOrders.size}") } }) {
                                            Icon(icon, contentDescription = label)
                                        }
                                    } else {
                                        Icon(icon, contentDescription = label)
                                    }
                                },
                                label = { Text(label, maxLines = 1) }
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .statusBarsPadding()
                ) {
                    if (isQuotaExceeded) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (language == AppLanguage.TELUGU) {
                                    "Firebase ఉచిత రోజువారీ రీడ్ లిమిట్ (50,000/day) నిండింది. మీ డేటా సేఫ్‌గానే ఉంది — మధ్యాహ్నం 1:30 PM IST కి తిరిగి లోడ్ అవుతుంది."
                                } else {
                                    "Firebase daily free read limit (50,000/day) reached. Your data is safe — resets daily at 1:30 PM IST."
                                },
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                    if (isAdmin && !hasNotifPerm && !notifPromptDismissed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Default.NotificationsActive,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = if (language == AppLanguage.TELUGU)
                                        "కొత్త ఆర్డర్ల తక్షణ అలర్ట్ కోసం నోటిఫికేషన్లు అనుమతించండి"
                                    else
                                        "Allow notifications for instant new order alerts",
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = { notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                                    modifier = Modifier.testTag("admin_allow_notif_btn")
                                ) {
                                    Text(if (language == AppLanguage.TELUGU) "అనుమతించు" else "Allow")
                                }
                                TextButton(onClick = { notifPromptDismissed = true }) {
                                    Text("×")
                                }
                            }
                        }
                    }
                    if (isAdmin && liveNewOrders.isNotEmpty()) {
                        val latest = liveNewOrders.first()
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .clickable { openAdminOrdersTab() }
                                .testTag("admin_live_new_orders_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                BadgedBox(badge = { Badge { Text("${liveNewOrders.size}") } }) {
                                    Icon(
                                        Icons.Default.NotificationsActive,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (language == AppLanguage.TELUGU)
                                            "${liveNewOrders.size} కొత్త ఆర్డర్(లు) • #${latest.orderNumber} (₹${latest.totalAmount.toInt()})"
                                        else
                                            "${liveNewOrders.size} New Order(s) • #${latest.orderNumber} (₹${latest.totalAmount.toInt()})",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${latest.customerName} • ${latest.village} • ${latest.paymentMethod}",
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Button(onClick = { openAdminOrdersTab() }) {
                                    Text(if (language == AppLanguage.TELUGU) "చూడండి" else "View")
                                }
                            }
                        }
                    }
                    when (currentTab) {
                    MainTab.HOME -> HomeScreen(
                        language = language,
                        searchQuery = searchQuery,
                        categories = categories,
                        products = shuffledProducts,
                        banners = banners,
                        coupons = coupons,
                        wishlist = wishlist,
                        recentlyViewedIds = recentlyViewedIds,
                        notifications = notifications,
                        onLanguageToggle = {
                            onLanguageChange(if (language == AppLanguage.TELUGU) AppLanguage.ENGLISH else AppLanguage.TELUGU)
                        },
                        onSearchChange = vm::setSearchQuery,
                        onSearchSubmit = { navigateToTab(MainTab.CATALOG) },
                        onCategoryClick = { catId ->
                            vm.setSearchQuery("")
                            vm.setMaxPriceFilter(null)
                            vm.selectCategory(catId)
                            navigateToTab(MainTab.CATALOG)
                        },
                        onProductClick = { pid -> pushOverlay(OverlayRoute.ProductDetail(pid)) },
                        onToggleWishlist = vm::toggleWishlist,
                        onQuickAdd = { prod -> vm.addToCart(prod) },
                        onApplyCoupon = { code ->
                            vm.applyCouponCode(code)
                            navigateToTab(MainTab.CART)
                        },
                        onOpenNotifications = { navigateToTab(MainTab.ACCOUNT) },
                        onShareApp = openAppShareDialog,
                        onViewAllCatalog = {
                            vm.setSearchQuery("")
                            vm.selectCategory(null)
                            vm.setMaxPriceFilter(null)
                            navigateToTab(MainTab.CATALOG)
                        },
                        onBudgetClick = { cap ->
                            vm.setSearchQuery("")
                            vm.selectCategory(null)
                            vm.setMaxPriceFilter(cap)
                            navigateToTab(MainTab.CATALOG)
                        },
                        availableUpdate = availableUpdate,
                        onUpdateApp = {
                            val upd = availableUpdate
                            if (upd != null) AppUpdateChecker.openUpdateDownload(context, upd)
                        },
                        shopSettings = shopSettings,
                        onQuickTagClick = { term ->
                            val q = term.trim().lowercase()
                            val matchedCat = categories.firstOrNull { cat ->
                                cat.isActive && (
                                    cat.nameEn.equals(q, ignoreCase = true) ||
                                        cat.nameEn.lowercase().contains(q) ||
                                        cat.id.lowercase().contains(q)
                                    )
                            }
                            vm.setMaxPriceFilter(null)
                            if (matchedCat != null) {
                                vm.setSearchQuery("")
                                vm.selectCategory(matchedCat.id)
                            } else {
                                vm.selectCategory(null)
                                vm.setSearchQuery(term)
                            }
                            navigateToTab(MainTab.CATALOG)
                        },
                        onOpenOrders = { navigateToTab(MainTab.ORDERS) },
                        onOpenWishlist = { navigateToTab(MainTab.ACCOUNT) },
                        onReshuffleProducts = vm::reshuffleProducts,
                        onVisualSearchClick = ::openVisualSearch,
                        walletBalance = wallet.balance,
                        pendingSpinsCount = pendingSpinsCount,
                        showSpinOption = rewardSettings.spinEnabled && pendingSpinsCount > 0,
                        onOpenSpinAndWin = { pushOverlay(OverlayRoute.SpinAndWin) },
                        onOpenReferAndEarn = { pushOverlay(OverlayRoute.ReferAndEarn) },
                        onOpenWallet = { pushOverlay(OverlayRoute.Wallet) },
                        cartBadgeCount = cartBadgeCount,
                        onOpenCart = { navigateToTab(MainTab.CART) },
                        onOpenAccount = { navigateToTab(MainTab.ACCOUNT) },
                        isProductsLoading = isProductsLoading,
                        isRefreshing = isHomeRefreshing,
                        onRefresh = vm::refreshHomeFeed
                    )
                    MainTab.CATALOG -> CatalogScreen(
                        language = language,
                        searchQuery = searchQuery,
                        selectedCategoryId = selectedCategoryId,
                        maxPriceFilter = maxPriceFilter,
                        categories = categories,
                        products = shuffledProducts,
                        wishlist = wishlist,
                        onSearchChange = vm::setSearchQuery,
                        onCategorySelect = vm::selectCategory,
                        onMaxPriceChange = vm::setMaxPriceFilter,
                        onProductClick = { pid -> pushOverlay(OverlayRoute.ProductDetail(pid)) },
                        onToggleWishlist = vm::toggleWishlist,
                        onQuickAdd = { prod -> vm.addToCart(prod) },
                        onVisualSearchClick = ::openVisualSearch,
                        isProductsLoading = isProductsLoading
                    )
                    MainTab.CART -> CartScreen(
                        language = language,
                        cartItems = cartItems,
                        summary = checkoutSummary,
                        appliedCoupon = appliedCoupon,
                        availableCoupons = coupons,
                        shopSettings = shopSettings,
                        onUpdateQty = vm::updateCartQuantity,
                        onRemoveItem = vm::removeFromCart,
                        onApplyCoupon = vm::applyCouponCode,
                        onRemoveCoupon = vm::removeCoupon,
                        walletBalance = wallet.balance,
                        useWalletInCheckout = useWalletInCheckout,
                        onToggleUseWallet = vm::setUseWalletInCheckout,
                        onProceedToCheckout = { pushOverlay(OverlayRoute.Checkout) },
                        onBrowseStore = { navigateToTab(MainTab.CATALOG) }
                    )
                    MainTab.ORDERS -> OrdersScreen(
                        language = language,
                        orders = userOrders,
                        payments = userPayments,
                        products = products,
                        shopSettings = shopSettings,
                        onCancelOrder = vm::cancelOrder,
                        onRetryUpiPayment = vm::updateOrderPaymentOutcome,
                        onFormatWhatsAppMessage = vm::formatWhatsAppMessage,
                        onReorder = { order ->
                            vm.reorderFromOrder(order) {
                                navigateToTab(MainTab.CART)
                            }
                        }
                    )
                    MainTab.ACCOUNT -> AccountScreen(
                        language = language,
                        themeMode = themeMode,
                        userProfile = userProfile,
                        isAdmin = isAdmin,
                        addresses = addresses,
                        wishlist = wishlist,
                        notifications = notifications,
                        tickets = userTickets,
                        shopSettings = shopSettings,
                        onLanguageChange = onLanguageChange,
                        onThemeChange = onThemeChange,
                        onUpdateProfile = vm::updateProfile,
                        onSaveAddress = vm::saveAddress,
                        onDeleteAddress = vm::deleteAddress,
                        onMarkNotificationRead = vm::markNotificationRead,
                        onSubmitTicket = vm::submitSupportTicket,
                        onOpenProduct = { pid -> pushOverlay(OverlayRoute.ProductDetail(pid)) },
                        onOpenAdminPanel = {
                            if (isAdmin) {
                                adminInitialTab = 0
                                pushOverlay(OverlayRoute.AdminPanel)
                            }
                        },
                        newOrdersCount = liveNewOrders.size,
                        onOpenAdminOrders = {
                            if (isAdmin) openAdminOrdersTab()
                        },
                        onShareApp = openAppShareDialog,
                        walletBalance = wallet.balance,
                        pendingSpinsCount = pendingSpinsCount,
                        showSpinOption = pendingSpinsCount > 0 || userSpinGrants.isNotEmpty(),
                        myReferralCode = myReferralCode,
                        onOpenWallet = { pushOverlay(OverlayRoute.Wallet) },
                        onOpenSpinAndWin = { pushOverlay(OverlayRoute.SpinAndWin) },
                        onOpenReferAndEarn = { pushOverlay(OverlayRoute.ReferAndEarn) },
                        availableUpdate = availableUpdate,
                        isCheckingUpdate = isCheckingUpdate,
                        onCheckForUpdates = {
                            if (!isCheckingUpdate) {
                                isCheckingUpdate = true
                                scope.launch {
                                    when (val res = AppUpdateChecker.checkForUpdate()) {
                                        is UpdateCheckResult.UpdateAvailable -> {
                                            onUpdateFound(res.info, true)
                                        }
                                        UpdateCheckResult.UpToDate -> {
                                            onUpdateFound(null, false)
                                            vm.showMessage(strings.upToDateMessage)
                                        }
                                        is UpdateCheckResult.Error -> {
                                            vm.showMessage(res.message)
                                        }
                                    }
                                    isCheckingUpdate = false
                                }
                            }
                        },
                        onSignOut = onSignOut
                    )
                }
                }
            }
        }
    }
}
