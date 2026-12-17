package com.example.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AppNotification
import com.example.data.model.AuditLog
import com.example.data.model.BackupRecord
import com.example.data.model.Banner
import com.example.data.model.CartItem
import com.example.data.model.Category
import com.example.data.model.Coupon
import com.example.data.model.CustomerAddress
import com.example.data.model.CustomerWallet
import com.example.data.model.DeletedProduct
import com.example.data.model.Order
import com.example.data.model.PaymentRecord
import com.example.data.model.Product
import com.example.data.model.ProductReview
import com.example.data.model.ReferralRecord
import com.example.data.model.RewardSettings
import com.example.data.model.ShopSettings
import com.example.data.model.SpinGrant
import com.example.data.model.SupportTicket
import com.example.data.model.UserProfile
import com.example.data.model.WalletTransaction
import com.example.data.model.WishlistItem
import com.example.data.repository.AdminAnalyticsSummary
import com.example.data.repository.AdminOpsRepository
import com.example.data.repository.CartAndOrderRepository
import com.example.data.repository.CloudDiagnosticsSummary
import com.example.data.repository.RewardsRepository
import com.example.data.repository.StoreRepository
import com.example.data.util.AdminOrderAlertHelper
import com.example.data.util.LocalNotificationHelper
import com.example.data.util.ProcessedImagePayload
import com.example.data.util.RewardCalculations
import com.example.data.util.VisualMatchStatus
import com.example.data.util.VisualProductSearchHelper
import com.example.data.util.VisualSearchResult
import com.example.data.util.isNonRetryableFirestoreError
import com.example.data.util.isQuotaExceededError
import com.example.data.util.unwrapFirestoreMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import kotlin.random.Random

data class CheckoutSummary(
    val subtotal: Double = 0.0,
    val discountAmount: Double = 0.0,
    val deliveryCharge: Double = 0.0,
    val walletUsedAmount: Double = 0.0,
    val totalAmount: Double = 0.0
)

sealed interface VisualSearchUiState {
    data object Idle : VisualSearchUiState
    data class Analyzing(val previewBitmap: android.graphics.Bitmap) : VisualSearchUiState
    data class Result(
        val previewBitmap: android.graphics.Bitmap,
        val analysis: VisualSearchResult,
        val matchedProducts: List<Product>,
        val relatedProducts: List<Product>
    ) : VisualSearchUiState
    data class Error(val previewBitmap: android.graphics.Bitmap?, val message: String) : VisualSearchUiState
}

class BigBazerViewModel(
    private val storeRepo: StoreRepository,
    private val cartRepo: CartAndOrderRepository,
    private val adminRepo: AdminOpsRepository,
    private val rewardsRepo: RewardsRepository,
    private val currentUserId: String,
    private val appContext: Context
) : ViewModel() {

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategoryId = MutableStateFlow<String?>(null)
    val selectedCategoryId: StateFlow<String?> = _selectedCategoryId.asStateFlow()

    private val _maxPriceFilter = MutableStateFlow<Int?>(null)
    val maxPriceFilter: StateFlow<Int?> = _maxPriceFilter.asStateFlow()

    private val _appliedCoupon = MutableStateFlow<Coupon?>(null)
    val appliedCoupon: StateFlow<Coupon?> = _appliedCoupon.asStateFlow()

    private val _cloudDiagnostics = MutableStateFlow<CloudDiagnosticsSummary?>(null)
    val cloudDiagnostics: StateFlow<CloudDiagnosticsSummary?> = _cloudDiagnostics.asStateFlow()

    private val _isQuotaExceeded = MutableStateFlow(false)
    val isQuotaExceeded: StateFlow<Boolean> = _isQuotaExceeded.asStateFlow()

    private val _adminConsoleOpen = MutableStateFlow(false)

    private val _incomingOrderAlert = MutableStateFlow<Order?>(null)
    val incomingOrderAlert: StateFlow<Order?> = _incomingOrderAlert.asStateFlow()

    private val visualSearchHelper by lazy { VisualProductSearchHelper() }
    private val _visualSearchState = MutableStateFlow<VisualSearchUiState>(VisualSearchUiState.Idle)
    val visualSearchState: StateFlow<VisualSearchUiState> = _visualSearchState.asStateFlow()
    private var visualSearchJob: Job? = null

    private val seenNotificationIds = mutableSetOf<String>()
    private val inFlightCartKeys = mutableSetOf<String>()
    private val _shuffleSeed = MutableStateFlow(Random.nextLong())

    private val _isProductsLoading = MutableStateFlow(true)
    val isProductsLoading: StateFlow<Boolean> = _isProductsLoading.asStateFlow()

    private val _isHomeRefreshing = MutableStateFlow(false)
    val isHomeRefreshing: StateFlow<Boolean> = _isHomeRefreshing.asStateFlow()

    private val _useWalletInCheckout = MutableStateFlow(false)
    val useWalletInCheckout: StateFlow<Boolean> = _useWalletInCheckout.asStateFlow()

    private val _myReferralCode = MutableStateFlow("")

    init {
        viewModelScope.launch {
            val adminResult = storeRepo.ensureUserSessionAndCheckAdmin()
            val admin = adminResult.getOrDefault(false)
            _isAdmin.value = admin
            AdminOrderAlertHelper.setAdminDeviceEnabled(appContext, admin)
            rewardsRepo.ensureCustomerReferralAndWallet(
                userId = currentUserId,
                displayName = userProfile.value?.displayName ?: "Customer"
            ).onSuccess { code ->
                if (code.isNotBlank()) _myReferralCode.value = code
            }
            if (admin) {
                runAutoDailyBackupIfNeeded()
            }
        }
    }

    fun dismissIncomingOrderAlert() {
        _incomingOrderAlert.value = null
    }

    fun setAdminConsoleOpen(open: Boolean) {
        _adminConsoleOpen.value = open
    }

    fun reshuffleProducts() {
        _shuffleSeed.value = Random.nextLong()
    }

    fun refreshHomeFeed() {
        if (_isHomeRefreshing.value) return
        viewModelScope.launch {
            _isHomeRefreshing.value = true
            val startedAt = System.currentTimeMillis()
            reshuffleProducts()
            storeRepo.refreshCatalogFromServer()
                .onFailure { err ->
                    if (err.isQuotaExceededError()) _isQuotaExceeded.value = true
                    _statusMessage.value = err.unwrapFirestoreMessage("Could not refresh catalog — showing saved items")
                }
            val elapsed = System.currentTimeMillis() - startedAt
            if (elapsed < 550L) {
                delay(550L - elapsed)
            }
            _isHomeRefreshing.value = false
        }
    }

    fun clearVisualSearch() {
        visualSearchJob?.cancel()
        _visualSearchState.value = VisualSearchUiState.Idle
    }

    fun analyzeVisualSearchPhoto(bitmap: android.graphics.Bitmap) {
        visualSearchJob?.cancel()
        visualSearchJob = viewModelScope.launch {
            _visualSearchState.value = VisualSearchUiState.Analyzing(bitmap)
            try {
                val activeProducts = products.value
                val activeCategories = categories.value
                val aiResult = visualSearchHelper.searchProductByImage(
                    bitmap = bitmap,
                    products = activeProducts,
                    categories = activeCategories
                )
                val (matched, related) = withContext(Dispatchers.Default) {
                    val byId = activeProducts.associateBy { it.id }
                    val directMatched = aiResult.matchedProductIds.mapNotNull { byId[it] }
                    val directIds = directMatched.map { it.id }.toSet()

                    val secondaryRelated = if (aiResult.status == VisualMatchStatus.NOT_IN_STORE) {
                        emptyList()
                    } else {
                        val kws = aiResult.searchKeywords.map { it.lowercase() }.filter { it.length >= 3 }
                        val catKw = aiResult.detectedCategory.lowercase()
                        activeProducts.asSequence()
                            .filter { it.id !in directIds && !it.isDeleted }
                            .map { p ->
                                val hay = "${p.nameEn} ${p.nameTe} ${p.categoryNameEn}".lowercase()
                                val kwHits = kws.count { kw -> hay.contains(kw) }
                                val catHit = if (catKw.isNotBlank() && p.categoryNameEn.lowercase().contains(catKw)) 2 else 0
                                p to (kwHits * 3 + catHit)
                            }
                            .filter { it.second > 0 }
                            .sortedByDescending { it.second }
                            .take(10)
                            .map { it.first }
                            .toList()
                    }
                    directMatched to secondaryRelated
                }
                _visualSearchState.value = VisualSearchUiState.Result(
                    previewBitmap = bitmap,
                    analysis = aiResult,
                    matchedProducts = matched,
                    relatedProducts = related
                )
            } catch (e: TimeoutCancellationException) {
                Log.e("BigBazerVM", "Visual search timed out", e)
                _visualSearchState.value = VisualSearchUiState.Error(
                    previewBitmap = bitmap,
                    message = "Visual search timed out. Please check internet connection and try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("BigBazerVM", "Visual product search failed", e)
                _visualSearchState.value = VisualSearchUiState.Error(
                    previewBitmap = bitmap,
                    message = e.localizedMessage ?: "Visual search failed. Please try again."
                )
            }
        }
    }

    val userProfile: StateFlow<UserProfile?> = storeRepo.observeUserProfile(currentUserId)
        .resilientStream("profile", null) { storeRepo.getCachedUserProfile(currentUserId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val categories: StateFlow<List<Category>> = storeRepo.observeCategories()
        .resilientStream("categories", emptyList()) { storeRepo.getCachedCategories() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val products: StateFlow<List<Product>> = storeRepo.observeActiveProducts()
        .resilientStream("products", emptyList()) { storeRepo.getCachedActiveProducts() }
        .onEach { _isProductsLoading.value = false }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val shuffledProducts: StateFlow<List<Product>> = combine(products, _shuffleSeed) { list, seed ->
        if (list.size <= 1) list
        else list.sortedBy { p -> mixSeed(seed, p.id) }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private fun mixSeed(seed: Long, id: String): Long {
        var h = seed xor id.hashCode().toLong()
        h = (h xor (h ushr 30)) * -0x40a7b892e31b1a47L
        h = (h xor (h ushr 27)) * -0x6b2fb644ecceee15L
        return h xor (h ushr 31)
    }

    val banners: StateFlow<List<Banner>> = storeRepo.observeBanners()
        .resilientStream("banners", emptyList()) { storeRepo.getCachedBanners() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val coupons: StateFlow<List<Coupon>> = storeRepo.observeCoupons()
        .resilientStream("coupons", emptyList()) { storeRepo.getCachedCoupons() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val shopSettings: StateFlow<ShopSettings> = storeRepo.observeShopSettings()
        .resilientStream("settings", ShopSettings()) { storeRepo.getCachedShopSettings() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), ShopSettings())

    val cartItems: StateFlow<List<CartItem>> = cartRepo.observeCart(currentUserId)
        .resilientStream("cart", emptyList())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val addresses: StateFlow<List<CustomerAddress>> = cartRepo.observeAddresses(currentUserId)
        .resilientStream("addresses", emptyList())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val wishlist: StateFlow<List<WishlistItem>> = storeRepo.observeWishlist(currentUserId)
        .resilientStream("wishlist", emptyList())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val recentlyViewedIds: StateFlow<List<String>> = storeRepo.observeRecentlyViewed(currentUserId)
        .resilientStream("recentlyViewed", emptyList())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val userOrders: StateFlow<List<Order>> = cartRepo.observeUserOrders(currentUserId)
        .resilientStream("userOrders", emptyList())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val userPayments: StateFlow<List<PaymentRecord>> = cartRepo.observeUserPayments(currentUserId)
        .resilientStream("userPayments", emptyList())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val userTickets: StateFlow<List<SupportTicket>> = cartRepo.observeUserTickets(currentUserId)
        .resilientStream("userTickets", emptyList())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val rewardSettings: StateFlow<RewardSettings> = rewardsRepo.observeRewardSettings()
        .resilientStream("rewardSettings", RewardSettings())
        .stateIn(viewModelScope, SharingStarted.Eagerly, RewardSettings())

    val wallet: StateFlow<CustomerWallet> = rewardsRepo.observeWallet(currentUserId)
        .resilientStream("wallet", CustomerWallet(id = currentUserId, userId = currentUserId))
        .stateIn(viewModelScope, SharingStarted.Eagerly, CustomerWallet(id = currentUserId, userId = currentUserId))

    val walletTransactions: StateFlow<List<WalletTransaction>> = rewardsRepo.observeWalletTransactions(currentUserId)
        .resilientStream("walletTransactions", emptyList())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val userSpinGrants: StateFlow<List<SpinGrant>> = rewardsRepo.observeUserSpinGrants(currentUserId)
        .resilientStream("spinGrants", emptyList())
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val pendingSpinsCount: StateFlow<Int> = userSpinGrants
        .map { list -> list.count { it.status == "PENDING" } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    val userReferrals: StateFlow<List<ReferralRecord>> = rewardsRepo.observeUserReferralsAsReferrer(currentUserId)
        .resilientStream("userReferrals", emptyList())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val myAppliedReferral: StateFlow<ReferralRecord?> = rewardsRepo.observeMyAppliedReferral(currentUserId)
        .resilientStream("myAppliedReferral", null)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val myReferralCode: StateFlow<String> = combine(userProfile, _myReferralCode) { profile, generated ->
        profile?.referralCode?.takeIf { it.isNotBlank() } ?: generated
    }.stateIn(viewModelScope, SharingStarted.Eagerly, "")

    @OptIn(ExperimentalCoroutinesApi::class)
    val notifications: StateFlow<List<AppNotification>> = isAdmin
        .flatMapLatest { admin ->
            storeRepo.observeUserNotifications(currentUserId, includeAdmin = admin)
                .resilientStream("notifications", emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val liveNewOrders: StateFlow<List<Order>> = isAdmin
        .flatMapLatest { admin ->
            if (admin) adminRepo.observeNewOrdersForAlert().resilientStream("liveNewOrders", emptyList())
            else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    init {
        viewModelScope.launch {
            notifications.collect { list ->
                list.filter {
                    !it.isRead &&
                        !(it.targetUserId == "ADMIN" && it.type == "ORDER") &&
                        seenNotificationIds.add(it.id)
                }.take(2).forEach { n ->
                    LocalNotificationHelper.showNotification(
                        context = appContext,
                        id = n.id.hashCode(),
                        title = n.titleEn,
                        body = n.bodyEn,
                        type = n.type,
                        openTarget = if (n.type == "ORDER") LocalNotificationHelper.TARGET_MY_ORDERS else ""
                    )
                }
            }
        }

        viewModelScope.launch {
            liveNewOrders.collect { orders ->
                if (!isAdmin.value || orders.isEmpty()) return@collect
                var freshLatest: Order? = null
                var firedCount = 0
                orders.forEach { order ->
                    if (AdminOrderAlertHelper.markOrderNotifiedIfNew(appContext, order.id)) {
                        if (freshLatest == null) freshLatest = order
                        if (firedCount < 3) {
                            AdminOrderAlertHelper.notifyOwnerOfOrder(appContext, order)
                            firedCount++
                        }
                    }
                }
                if (freshLatest != null) {
                    _incomingOrderAlert.value = freshLatest
                }
            }
        }

        viewModelScope.launch {
            combine(userOrders, rewardSettings) { orders, settings -> orders to settings }
                .collect { (orders, settings) ->
                    if (orders.isNotEmpty()) {
                        rewardsRepo.reconcileDeliveredOrders(orders, settings)
                    }
                }
        }
    }

    val checkoutSummary: StateFlow<CheckoutSummary> = combine(
        cartItems,
        appliedCoupon,
        shopSettings,
        wallet,
        _useWalletInCheckout
    ) { items, coupon, settings, currentWallet, useWallet ->
        val sub = items.sumOf { it.lineTotal() }
        val disc = coupon?.calculateDiscount(sub) ?: 0.0
        val afterDisc = (sub - disc).coerceAtLeast(0.0)
        val delivery = if (items.isEmpty() || afterDisc >= settings.freeDeliveryThreshold) 0.0 else settings.baseDeliveryCharge
        val walletCalc = RewardCalculations.computeWalletCheckoutTotals(
            subtotal = sub,
            discountAmount = disc,
            deliveryCharge = delivery,
            availableWalletBalance = currentWallet.balance,
            useWallet = useWallet && items.isNotEmpty()
        )
        CheckoutSummary(
            subtotal = sub,
            discountAmount = disc,
            deliveryCharge = delivery,
            walletUsedAmount = walletCalc.walletUsedAmount,
            totalAmount = walletCalc.finalPayableAmount
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), CheckoutSummary())

    // --- Admin-only Reactive Streams (strictly gated on isAdmin && adminConsoleOpen to save Firestore quota) ---
    private val adminActive: Flow<Boolean> = combine(isAdmin, _adminConsoleOpen) { admin, open -> admin && open }
        .distinctUntilChanged()

    @OptIn(ExperimentalCoroutinesApi::class)
    val allOrders: StateFlow<List<Order>> = adminActive.flatMapLatest { active ->
        if (active) adminRepo.observeAllOrders().resilientStream("allOrders", emptyList()) { adminRepo.getCachedAllOrders() }
        else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val allPayments: StateFlow<List<PaymentRecord>> = adminActive.flatMapLatest { active ->
        if (active) adminRepo.observeAllPayments().resilientStream("allPayments", emptyList())
        else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val allCustomers: StateFlow<List<UserProfile>> = adminActive.flatMapLatest { active ->
        if (active) adminRepo.observeAllCustomers().resilientStream("allCustomers", emptyList())
        else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val allTickets: StateFlow<List<SupportTicket>> = adminActive.flatMapLatest { active ->
        if (active) adminRepo.observeAllTickets().resilientStream("allTickets", emptyList())
        else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val deletedProducts: StateFlow<List<DeletedProduct>> = adminActive.flatMapLatest { active ->
        if (active) adminRepo.observeDeletedProducts().resilientStream("deletedProducts", emptyList()) { adminRepo.getCachedDeletedProducts() }
        else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val backupRecords: StateFlow<List<BackupRecord>> = adminActive.flatMapLatest { active ->
        if (active) adminRepo.observeBackupRecords().resilientStream("backupRecords", emptyList()) { adminRepo.getCachedBackupRecords() }
        else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val auditLogs: StateFlow<List<AuditLog>> = adminActive.flatMapLatest { active ->
        if (active) adminRepo.observeAuditLogs().resilientStream("auditLogs", emptyList()) { adminRepo.getCachedAuditLogs() }
        else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val allWallets: StateFlow<List<CustomerWallet>> = adminActive.flatMapLatest { active ->
        if (active) rewardsRepo.observeAllWallets().resilientStream("allWallets", emptyList())
        else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val allWalletTransactions: StateFlow<List<WalletTransaction>> = adminActive.flatMapLatest { active ->
        if (active) rewardsRepo.observeAllWalletTransactions().resilientStream("allWalletTransactions", emptyList())
        else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val allSpinGrants: StateFlow<List<SpinGrant>> = adminActive.flatMapLatest { active ->
        if (active) rewardsRepo.observeAllSpinGrants().resilientStream("allSpinGrants", emptyList())
        else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val allReferrals: StateFlow<List<ReferralRecord>> = adminActive.flatMapLatest { active ->
        if (active) rewardsRepo.observeAllReferrals().resilientStream("allReferrals", emptyList())
        else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminAnalytics: StateFlow<AdminAnalyticsSummary> = combine(
        allOrders,
        allCustomers,
        products
    ) { orders, customers, prods ->
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startOfDaySec = cal.timeInMillis / 1000L
        val nonCancelled = orders.filter { it.orderStatus != "CANCELLED" }
        val productSalesMap = mutableMapOf<String, Int>()
        nonCancelled.forEach { order ->
            order.itemsSummary.forEach { line ->
                val name = line["productNameEn"]?.toString() ?: "Item"
                val qty = (line["quantity"] as? Number)?.toInt() ?: 1
                productSalesMap[name] = (productSalesMap[name] ?: 0) + qty
            }
        }
        AdminAnalyticsSummary(
            totalRevenue = nonCancelled.sumOf { it.totalAmount },
            todayRevenue = nonCancelled.filter { (it.createdAt?.seconds ?: 0L) >= startOfDaySec }.sumOf { it.totalAmount },
            totalOrders = orders.size,
            newOrdersCount = orders.count { it.orderStatus == "NEW" },
            deliveredOrdersCount = orders.count { it.orderStatus == "DELIVERED" },
            cancelledOrdersCount = orders.count { it.orderStatus == "CANCELLED" },
            totalCustomers = customers.size,
            totalProducts = prods.size,
            lowStockProducts = prods.filter { it.stock <= it.lowStockThreshold },
            bestSellingProductNames = productSalesMap.entries.sortedByDescending { it.value }.take(5).map { it.key to it.value },
            codRevenue = nonCancelled.filter { it.paymentMethod == "COD" }.sumOf { it.totalAmount },
            upiRevenue = nonCancelled.filter { it.paymentMethod == "UPI" && it.paymentStatus == "PAID" }.sumOf { it.totalAmount },
            gatewayRevenue = nonCancelled.filter { it.paymentMethod == "GATEWAY" && it.paymentStatus == "PAID" }.sumOf { it.totalAmount }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AdminAnalyticsSummary())

    // --- UI Actions ---
    fun setSearchQuery(q: String) { _searchQuery.value = q }
    fun selectCategory(catId: String?) { _selectedCategoryId.value = catId }
    fun setMaxPriceFilter(maxPrice: Int?) { _maxPriceFilter.value = maxPrice }
    fun clearStatusMessage() { _statusMessage.value = null }
    fun showMessage(msg: String) { _statusMessage.value = msg }

    fun applyCouponCode(code: String) {
        val clean = code.trim().uppercase()
        if (clean.isBlank()) {
            _appliedCoupon.value = null
            return
        }
        val match = coupons.value.firstOrNull { it.code.equals(clean, ignoreCase = true) }
        val subtotal = cartItems.value.sumOf { it.lineTotal() }
        when {
            match == null -> _statusMessage.value = "Coupon '$clean' not found"
            !match.isActive -> _statusMessage.value = "Coupon '$clean' is inactive"
            match.usedCount >= match.usageLimit -> _statusMessage.value = "Coupon usage limit reached"
            match.expiresAtEpochMs > 0 && System.currentTimeMillis() > match.expiresAtEpochMs ->
                _statusMessage.value = "Coupon '$clean' has expired"
            subtotal < match.minPurchase ->
                _statusMessage.value = "Minimum purchase ₹${match.minPurchase.toInt()} required"
            else -> {
                _appliedCoupon.value = match
                _statusMessage.value = "Coupon ${match.code} applied!"
            }
        }
    }

    fun removeCoupon() { _appliedCoupon.value = null }

    fun observeReviews(productId: String) = storeRepo.observeReviews(productId)
        .catch { e -> handleStreamError("reviews", e); emit(emptyList()) }

    fun recordRecentlyViewed(productId: String) {
        viewModelScope.launch { storeRepo.recordRecentlyViewed(productId) }
    }

    fun toggleWishlist(product: Product) {
        val isSaved = wishlist.value.any { it.productId == product.id }
        viewModelScope.launch {
            storeRepo.toggleWishlist(product, isSaved)
                .onSuccess { _statusMessage.value = if (isSaved) "Removed from wishlist" else "Saved to wishlist" }
                .onFailure { _statusMessage.value = it.unwrapFirestoreMessage("Wishlist failed") }
        }
    }

    fun submitReview(productId: String, rating: Int, comment: String) {
        if (comment.isBlank()) return
        viewModelScope.launch {
            val name = userProfile.value?.displayName ?: "Customer"
            storeRepo.submitReview(productId, name, rating, comment)
                .onSuccess { _statusMessage.value = "Review published!" }
                .onFailure { _statusMessage.value = it.unwrapFirestoreMessage("Review failed") }
        }
    }

    fun addToCart(product: Product, qty: Int = 1, color: String = "", size: String = "", onDone: () -> Unit = {}) {
        val lockKey = "${product.id}_${color.ifBlank { "def" }}_${size.ifBlank { "def" }}"
        if (!inFlightCartKeys.add(lockKey)) return
        viewModelScope.launch {
            try {
                cartRepo.addToCart(product, qty, color, size)
                    .onSuccess {
                        _statusMessage.value = "${product.nameEn} added to cart"
                        onDone()
                    }
                    .onFailure { _statusMessage.value = it.unwrapFirestoreMessage("Could not add to cart") }
            } finally {
                inFlightCartKeys.remove(lockKey)
            }
        }
    }

    fun updateCartQuantity(cartItemId: String, qty: Long) {
        viewModelScope.launch {
            cartRepo.updateCartQuantity(cartItemId, qty)
                .onFailure { _statusMessage.value = it.unwrapFirestoreMessage("Cart update failed") }
        }
    }

    fun reorderFromOrder(order: Order, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val activeById = products.value.associateBy { it.id }
            var addedCount = 0
            order.itemsSummary.forEach { line ->
                val prodId = line["productId"]?.toString().orEmpty()
                val prod = activeById[prodId]
                val qty = ((line["quantity"] as? Number)?.toInt() ?: 1).coerceAtLeast(1)
                if (prod != null && prod.stock > 0 && prod.isAvailable) {
                    cartRepo.addToCart(prod, qty)
                        .onSuccess { addedCount++ }
                }
            }
            _statusMessage.value = if (addedCount > 0) {
                "$addedCount item(s) added to cart"
            } else {
                "Items from this order are currently out of stock"
            }
            if (addedCount > 0) onDone()
        }
    }

    fun removeFromCart(cartItemId: String) {
        viewModelScope.launch {
            cartRepo.removeFromCart(cartItemId)
                .onFailure { _statusMessage.value = it.unwrapFirestoreMessage("Remove failed") }
        }
    }

    fun saveAddress(address: CustomerAddress, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            cartRepo.saveAddress(address)
                .onSuccess {
                    _statusMessage.value = "Address saved"
                    onSaved()
                }
                .onFailure { _statusMessage.value = it.unwrapFirestoreMessage("Address save failed") }
        }
    }

    fun deleteAddress(addressId: String) {
        viewModelScope.launch {
            cartRepo.deleteAddress(addressId)
                .onFailure { _statusMessage.value = it.unwrapFirestoreMessage("Delete address failed") }
        }
    }

    fun updateProfile(name: String, phone: String, languageCode: String) {
        viewModelScope.launch {
            storeRepo.updateUserProfile(currentUserId, name, phone, languageCode)
                .onSuccess { _statusMessage.value = "Profile updated" }
                .onFailure { _statusMessage.value = it.unwrapFirestoreMessage("Profile update failed") }
        }
    }

    fun placeOrder(
        address: CustomerAddress,
        paymentMethod: String,
        initialPaymentStatus: String,
        transactionRef: String,
        onOrderCreated: (Order) -> Unit
    ) {
        val items = cartItems.value
        val summary = checkoutSummary.value
        val coupon = appliedCoupon.value
        val prodMap = products.value.associateBy { it.id }
        viewModelScope.launch {
            _isBusy.value = true
            cartRepo.placeOrder(
                items = items,
                productsById = prodMap,
                address = address,
                paymentMethod = paymentMethod,
                appliedCoupon = coupon,
                subtotal = summary.subtotal,
                discountAmount = summary.discountAmount,
                walletUsedAmount = summary.walletUsedAmount,
                deliveryCharge = summary.deliveryCharge,
                totalAmount = summary.totalAmount,
                initialPaymentStatus = initialPaymentStatus,
                transactionRef = transactionRef
            ).onSuccess { order ->
                _appliedCoupon.value = null
                _useWalletInCheckout.value = false
                _isBusy.value = false
                LocalNotificationHelper.showNotification(
                    appContext,
                    order.id.hashCode(),
                    "Order ${order.orderNumber} Placed",
                    "Total ₹${order.totalAmount.toInt()} via ${order.paymentMethod}",
                    "ORDER"
                )
                onOrderCreated(order)
            }.onFailure { err ->
                _isBusy.value = false
                _statusMessage.value = err.unwrapFirestoreMessage("Order placement failed")
            }
        }
    }

    // --- Spin & Win, Refer & Earn, and Customer Wallet Actions ---

    fun setUseWalletInCheckout(use: Boolean) {
        _useWalletInCheckout.value = use
    }

    fun spinWheelForOrder(
        orderId: String,
        onResult: (SpinGrant) -> Unit,
        onError: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            rewardsRepo.executeSpinForOrder(orderId)
                .onSuccess { grant ->
                    _isBusy.value = false
                    onResult(grant)
                }
                .onFailure { err ->
                    _isBusy.value = false
                    val msg = err.unwrapFirestoreMessage("Could not complete spin")
                    _statusMessage.value = msg
                    onError(msg)
                }
        }
    }

    fun applyFriendReferralCode(code: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val profile = userProfile.value
            rewardsRepo.applyReferralCode(
                rawCode = code,
                refereeName = profile?.displayName ?: "Customer",
                refereeEmail = profile?.email.orEmpty()
            ).onSuccess {
                _isBusy.value = false
                _statusMessage.value = "Referral code applied! Complete your first order to unlock ₹${rewardSettings.value.refereeRewardAmount.toInt()}."
                onSuccess()
            }.onFailure { err ->
                _isBusy.value = false
                _statusMessage.value = err.unwrapFirestoreMessage("Could not apply referral code")
            }
        }
    }

    fun saveRewardSettingsAdmin(settings: RewardSettings) {
        viewModelScope.launch {
            _isBusy.value = true
            rewardsRepo.saveRewardSettings(settings)
                .onSuccess {
                    _isBusy.value = false
                    _statusMessage.value = "Reward settings saved"
                }
                .onFailure { err ->
                    _isBusy.value = false
                    _statusMessage.value = err.unwrapFirestoreMessage("Failed to save reward settings")
                }
        }
    }

    fun adjustWalletAdmin(
        targetUserId: String,
        isCredit: Boolean,
        amount: Double,
        reason: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            rewardsRepo.adminAdjustWallet(targetUserId, isCredit, amount, reason)
                .onSuccess {
                    _isBusy.value = false
                    _statusMessage.value = if (isCredit) "Credited ₹${amount.toInt()} to wallet" else "Debited ₹${amount.toInt()} from wallet"
                    onDone()
                }
                .onFailure { err ->
                    _isBusy.value = false
                    _statusMessage.value = err.unwrapFirestoreMessage("Wallet adjustment failed")
                }
        }
    }

    fun updateOrderPaymentOutcome(orderId: String, status: String, txnRef: String, reason: String = "") {
        viewModelScope.launch {
            cartRepo.updateOrderPaymentOutcome(orderId, status, txnRef, reason)
                .onSuccess { _statusMessage.value = "Payment status updated: $status" }
                .onFailure { _statusMessage.value = it.unwrapFirestoreMessage("Payment update failed") }
        }
    }

    fun formatWhatsAppMessage(order: Order): String {
        viewModelScope.launch { cartRepo.markOrderWhatsappSent(order.id) }
        return cartRepo.formatWhatsAppOrderMessage(order, shopSettings.value)
    }

    fun cancelOrder(orderId: String) {
        viewModelScope.launch {
            cartRepo.cancelCustomerOrder(orderId)
                .onSuccess { _statusMessage.value = "Order cancelled" }
                .onFailure { _statusMessage.value = it.unwrapFirestoreMessage("Cancel failed") }
        }
    }

    fun submitSupportTicket(orderId: String, type: String, subject: String, message: String, onDone: () -> Unit) {
        viewModelScope.launch {
            val profile = userProfile.value
            cartRepo.submitSupportTicket(
                userName = profile?.displayName ?: "Customer",
                userPhone = profile?.phone.orEmpty(),
                orderId = orderId,
                type = type,
                subject = subject,
                message = message
            ).onSuccess {
                _statusMessage.value = "Support ticket submitted"
                onDone()
            }.onFailure {
                _statusMessage.value = it.unwrapFirestoreMessage("Ticket submission failed")
            }
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch { storeRepo.markNotificationRead(id) }
    }

    // --- Admin Actions ---
    suspend fun uploadSingleProductImage(
        productId: String,
        payload: ProcessedImagePayload,
        sortOrder: Int
    ): Result<Pair<String, String>> = storeRepo.uploadProductImage(productId, payload, sortOrder).onSuccess { (imageId, _) ->
        com.example.data.util.ImageProcessor.cacheCloudImageBytes(appContext, imageId, payload.bytes)
    }

    suspend fun uploadSingleProductVideo(
        productId: String,
        payload: com.example.data.util.ProcessedVideoPayload
    ): Result<Pair<String, String>> = storeRepo.uploadProductVideo(productId, payload).onSuccess { (videoId, _) ->
        com.example.data.util.VideoProcessor.cacheCloudVideoBytes(appContext, videoId, payload.bytes)
    }

    fun saveProduct(product: Product, onSaved: () -> Unit = {}, preferredNewId: String = "") {
        viewModelScope.launch {
            _isBusy.value = true
            storeRepo.saveProduct(product, preferredNewId)
                .onSuccess { prodId ->
                    _isBusy.value = false
                    adminRepo.logAudit(
                        if (product.id.isBlank()) "CREATE_PRODUCT" else "UPDATE_PRODUCT",
                        "products",
                        prodId,
                        product.nameEn
                    )
                    _statusMessage.value = "Product saved to Cloud!"
                    onSaved()
                }
                .onFailure {
                    _isBusy.value = false
                    _statusMessage.value = it.unwrapFirestoreMessage("Save product failed")
                }
        }
    }

    fun saveCategory(category: Category, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            storeRepo.saveCategory(category)
                .onSuccess {
                    _statusMessage.value = "Category saved"
                    onDone()
                }
                .onFailure { _statusMessage.value = it.unwrapFirestoreMessage("Category save failed") }
        }
    }

    fun initializeDefaultCategories() {
        viewModelScope.launch {
            storeRepo.bootstrapStoreDefaultsIfNeeded()
            _statusMessage.value = "Default categories & store settings initialized"
        }
    }

    fun saveBanner(banner: Banner, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            storeRepo.saveBanner(banner)
                .onSuccess {
                    _statusMessage.value = "Banner saved"
                    onDone()
                }
                .onFailure { _statusMessage.value = it.unwrapFirestoreMessage("Banner failed") }
        }
    }

    fun deleteBanner(bannerId: String) {
        viewModelScope.launch { storeRepo.deleteBanner(bannerId) }
    }

    fun saveCoupon(coupon: Coupon, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            storeRepo.saveCoupon(coupon)
                .onSuccess {
                    _statusMessage.value = "Coupon saved"
                    onDone()
                }
                .onFailure { _statusMessage.value = it.unwrapFirestoreMessage("Coupon save failed") }
        }
    }

    fun updateShopSettings(settings: ShopSettings) {
        viewModelScope.launch {
            storeRepo.updateShopSettings(settings)
                .onSuccess {
                    adminRepo.logAudit("UPDATE_SETTINGS", "settings", "shop", "Updated WhatsApp/UPI/Delivery")
                    _statusMessage.value = "Shop settings saved"
                }
                .onFailure { _statusMessage.value = it.unwrapFirestoreMessage("Settings failed") }
        }
    }

    fun updateOrderStatusAdmin(order: Order, newStatus: String, newPaymentStatus: String, note: String) {
        viewModelScope.launch {
            adminRepo.updateOrderStatus(order, newStatus, newPaymentStatus, note)
                .onSuccess { _statusMessage.value = "Order ${order.orderNumber} updated to $newStatus" }
                .onFailure { _statusMessage.value = it.unwrapFirestoreMessage("Order update failed") }
        }
    }

    fun processRefundAdmin(payment: PaymentRecord) {
        viewModelScope.launch {
            adminRepo.processRefund(payment)
                .onSuccess { _statusMessage.value = "Refund marked as REFUNDED" }
                .onFailure { _statusMessage.value = it.unwrapFirestoreMessage("Refund failed") }
        }
    }

    fun updateTicketAdmin(ticketId: String, status: String, reply: String) {
        viewModelScope.launch {
            adminRepo.updateSupportTicket(ticketId, status, reply)
                .onSuccess { _statusMessage.value = "Ticket updated" }
                .onFailure { _statusMessage.value = it.unwrapFirestoreMessage("Ticket update failed") }
        }
    }

    fun broadcastNotificationAdmin(titleEn: String, titleTe: String, bodyEn: String, bodyTe: String, type: String) {
        viewModelScope.launch {
            adminRepo.broadcastNotification(titleEn, titleTe, bodyEn, bodyTe, type)
                .onSuccess { _statusMessage.value = "Notification sent to all customers" }
                .onFailure { _statusMessage.value = it.unwrapFirestoreMessage("Broadcast failed") }
        }
    }

    fun softDeleteProduct(product: Product, reason: String) {
        viewModelScope.launch {
            adminRepo.softDeleteProduct(product, reason)
                .onSuccess { _statusMessage.value = "Moved '${product.nameEn}' to Recycle Bin" }
                .onFailure { _statusMessage.value = it.unwrapFirestoreMessage("Soft delete failed") }
        }
    }

    fun restoreProduct(deleted: DeletedProduct) {
        viewModelScope.launch {
            adminRepo.restoreDeletedProduct(deleted)
                .onSuccess { _statusMessage.value = "Restored '${deleted.nameEn}' with images" }
                .onFailure { _statusMessage.value = it.unwrapFirestoreMessage("Restore failed") }
        }
    }

    fun permanentlyDeleteProduct(deleted: DeletedProduct) {
        viewModelScope.launch {
            adminRepo.permanentlyDeleteProduct(deleted)
                .onSuccess { _statusMessage.value = "Permanently deleted '${deleted.nameEn}'" }
                .onFailure { _statusMessage.value = it.unwrapFirestoreMessage("Permanent delete blocked") }
        }
    }

    fun checkCloudDiagnostics() {
        viewModelScope.launch {
            _isBusy.value = true
            val adminResult = storeRepo.ensureUserSessionAndCheckAdmin()
            _isAdmin.value = adminResult.getOrDefault(_isAdmin.value)
            val summary = adminRepo.checkCloudDiagnostics()
            _cloudDiagnostics.value = summary
            _isQuotaExceeded.value = summary.error.contains("50,000", ignoreCase = true) ||
                summary.error.contains("RESOURCE_EXHAUSTED", ignoreCase = true)
            _isBusy.value = false
            _statusMessage.value = if (summary.error.isNotBlank()) {
                "Server check: ${summary.error}"
            } else {
                "Server: ${summary.activeProductsOnServer} active, ${summary.hiddenProductsOnServer} hidden, ${summary.recycleBinOnServer} bin, ${summary.backupsOnServer} backups"
            }
        }
    }

    fun recoverHiddenProducts() {
        viewModelScope.launch {
            _isBusy.value = true
            adminRepo.recoverHiddenProducts()
                .onSuccess { count ->
                    _cloudDiagnostics.value = adminRepo.checkCloudDiagnostics()
                    _isBusy.value = false
                    _statusMessage.value = if (count > 0) {
                        "Recovered $count hidden products!"
                    } else {
                        "No hidden products found on server"
                    }
                }
                .onFailure {
                    _isBusy.value = false
                    _statusMessage.value = it.unwrapFirestoreMessage("Recover hidden products failed")
                }
        }
    }

    fun runBackupNow(backupType: String, onBackupReady: (BackupRecord) -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val retention = shopSettings.value.backupRetentionDays.coerceIn(1L, 365L)
            adminRepo.createDatabaseBackup(backupType, retention)
                .onSuccess { record ->
                    if (_cloudDiagnostics.value != null) {
                        _cloudDiagnostics.value = adminRepo.checkCloudDiagnostics()
                    }
                    _isBusy.value = false
                    _statusMessage.value = "Backup $backupType completed (${record.itemCount} items, ${record.imageCount} images)"
                    onBackupReady(record)
                }
                .onFailure {
                    if (it.isQuotaExceededError()) _isQuotaExceeded.value = true
                    _isBusy.value = false
                    _statusMessage.value = it.unwrapFirestoreMessage("Backup failed — check connection & sign-in")
                }
        }
    }

    fun restoreFromBackup(record: BackupRecord) {
        viewModelScope.launch {
            _isBusy.value = true
            adminRepo.restoreFromBackup(record)
                .onSuccess { count ->
                    if (_cloudDiagnostics.value != null) {
                        _cloudDiagnostics.value = adminRepo.checkCloudDiagnostics()
                    }
                    _isBusy.value = false
                    _statusMessage.value = "Restored $count products from backup"
                }
                .onFailure {
                    if (it.isQuotaExceededError()) _isQuotaExceeded.value = true
                    _isBusy.value = false
                    _statusMessage.value = it.unwrapFirestoreMessage("Restore failed")
                }
        }
    }

    private suspend fun runAutoDailyBackupIfNeeded() {
        val settings = shopSettings.value
        if (!settings.autoBackupEnabled) return
        if (adminRepo.shouldRunAutoDailyBackup()) {
            adminRepo.createDatabaseBackup("FULL_SNAPSHOT", settings.backupRetentionDays)
        }
    }

    private fun <T> Flow<T>.resilientStream(
        name: String,
        fallback: T,
        cacheFallback: (suspend () -> T)? = null
    ): Flow<T> =
        this.retryWhen { cause, attempt ->
            if (cause is CancellationException && cause.cause == null) {
                false
            } else if (cause.isNonRetryableFirestoreError()) {
                handleStreamError(name, cause)
                false
            } else if (attempt < 3L) {
                handleStreamError(name, cause)
                delay(1200L * (attempt + 1L))
                true
            } else {
                false
            }
        }.catch { e ->
            handleStreamError(name, e)
            val quotaHit = e.isQuotaExceededError()
            if (quotaHit) {
                _isQuotaExceeded.value = true
            }
            if (name == "products" || name == "backupRecords" || name == "deletedProducts") {
                _statusMessage.value = e.unwrapFirestoreMessage("Could not load $name — check connection")
            }
            val cached = runCatching { cacheFallback?.invoke() }.getOrNull()
            emit(cached ?: fallback)
        }

    private fun handleStreamError(name: String, error: Throwable) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        Log.w("BigBazerVM", "Stream error on $name", firestoreError ?: error)
    }
}
