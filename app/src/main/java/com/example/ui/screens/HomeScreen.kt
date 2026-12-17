package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import kotlinx.coroutines.launch
import com.example.data.model.AppNotification
import com.example.data.model.Banner
import com.example.data.model.Category
import com.example.data.model.Coupon
import com.example.data.model.Product
import com.example.data.model.ShopSettings
import com.example.data.model.WishlistItem
import com.example.data.util.AppLanguage
import com.example.data.util.AppUpdateInfo
import com.example.ui.components.CategoryAvatarImage
import com.example.ui.components.CloudProductImage
import com.example.ui.components.ProductCard
import com.example.ui.components.ProductCardShimmerPlaceholder
import com.example.ui.components.categoryAccentColor
import com.example.ui.i18n.getStrings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    language: AppLanguage,
    searchQuery: String,
    categories: List<Category>,
    products: List<Product>,
    banners: List<Banner>,
    coupons: List<Coupon>,
    wishlist: List<WishlistItem>,
    recentlyViewedIds: List<String>,
    notifications: List<AppNotification>,
    onLanguageToggle: () -> Unit,
    onSearchChange: (String) -> Unit,
    onSearchSubmit: () -> Unit,
    onCategoryClick: (String) -> Unit,
    onProductClick: (String) -> Unit,
    onToggleWishlist: (Product) -> Unit,
    onQuickAdd: (Product) -> Unit,
    onApplyCoupon: (String) -> Unit,
    onOpenNotifications: () -> Unit,
    onShareApp: () -> Unit,
    onViewAllCatalog: () -> Unit,
    onBudgetClick: (Int?) -> Unit = {},
    availableUpdate: AppUpdateInfo? = null,
    onUpdateApp: () -> Unit = {},
    shopSettings: ShopSettings = ShopSettings(),
    onQuickTagClick: (String) -> Unit = {},
    onOpenOrders: () -> Unit = {},
    onOpenWishlist: () -> Unit = {},
    onReshuffleProducts: () -> Unit = {},
    onVisualSearchClick: () -> Unit = {},
    walletBalance: Double = 0.0,
    pendingSpinsCount: Int = 0,
    showSpinOption: Boolean = false,
    onOpenSpinAndWin: () -> Unit = {},
    onOpenReferAndEarn: () -> Unit = {},
    onOpenWallet: () -> Unit = {},
    isProductsLoading: Boolean = false,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val gridState = rememberLazyGridState()
    val pullRefreshState = rememberPullToRefreshState()
    val showScrollToTop by remember { derivedStateOf { gridState.firstVisibleItemIndex >= 6 } }
    val isTelugu = language == AppLanguage.TELUGU
    val strings = getStrings(language)
    val unreadCount = remember(notifications) { notifications.count { !it.isRead } }
    val wishlistIds = remember(wishlist) { wishlist.map { it.productId }.toSet() }
    val activeCategories = remember(categories) { categories.filter { it.isActive } }
    val activeBanners = remember(banners) { banners.filter { it.isActive } }
    val activeCoupons = remember(coupons) { coupons.filter { it.isActive && it.usedCount < it.usageLimit } }

    val budgetTiers = remember(products, isTelugu) {
        listOf(
            Triple(99, if (isTelugu) "₹99 లోపు" else "Under ₹99", Color(0xFF047857)),
            Triple(199, if (isTelugu) "₹199 లోపు" else "Under ₹199", Color(0xFF1D4ED8)),
            Triple(499, if (isTelugu) "₹499 లోపు" else "Under ₹499", Color(0xFFB45309)),
            Triple(null, if (isTelugu) "అన్ని వస్తువులు" else "All Store Items", Color(0xFF7C3AED))
        ).map { (cap, label, accent) ->
            val count = if (cap == null) products.size else products.count { it.sellingPrice <= cap }
            Triple(cap to count, label, accent)
        }
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        state = pullRefreshState,
        indicator = {
            PullToRefreshDefaults.Indicator(
                state = pullRefreshState,
                isRefreshing = isRefreshing,
                containerColor = MaterialTheme.colorScheme.surface,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        },
        modifier = Modifier
            .fillMaxSize()
            .testTag("home_pull_to_refresh")
    ) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val cols = when {
            maxWidth >= 900.dp -> 4
            maxWidth >= 600.dp -> 3
            else -> 2
        }
    LazyVerticalGrid(
        columns = GridCells.Fixed(cols),
        state = gridState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Brand Top Bar + Search
        item(key = "home_top_bar", span = { GridItemSpan(maxLineSpan) }, contentType = "top_bar") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                MaterialTheme.colorScheme.background
                            )
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "B",
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = strings.appName,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Bejjur • Komaram Bheem Asifabad",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier
                                .clickable(onClick = onLanguageToggle)
                                .testTag("home_lang_toggle")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Translate,
                                    contentDescription = strings.languageLabel,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (isTelugu) "EN" else "తెలుగు",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                        IconButton(
                            onClick = onShareApp,
                            modifier = Modifier.testTag("home_share_qr_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.QrCode2,
                                contentDescription = strings.shareAppQr,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = onOpenNotifications,
                            modifier = Modifier.testTag("notifications_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (unreadCount > 0) {
                                        Badge { Text("$unreadCount") }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Notifications,
                                    contentDescription = strings.notifications
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text(strings.searchPlaceholder, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingIcon = {
                        IconButton(onClick = onSearchSubmit) {
                            Icon(Icons.Default.Search, contentDescription = "Search")
                        }
                    },
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (searchQuery.isNotBlank()) {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear search")
                                }
                            }
                            IconButton(
                                onClick = onVisualSearchClick,
                                modifier = Modifier.testTag("home_camera_search_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CameraAlt,
                                    contentDescription = strings.cameraSearchDesc,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearchSubmit() }),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_search_input")
                )

                Spacer(Modifier.height(10.dp))

                val quickTags = remember(isTelugu) {
                    listOf(
                        "Toys" to (if (isTelugu) "బొమ్మలు" else "Toys"),
                        "Gifts" to (if (isTelugu) "గిఫ్ట్స్" else "Gifts"),
                        "Bangles" to (if (isTelugu) "గాజులు" else "Bangles"),
                        "Ladies" to (if (isTelugu) "లేడీస్" else "Ladies"),
                        "Kitchen" to (if (isTelugu) "వంటగది" else "Kitchen"),
                        "School" to (if (isTelugu) "స్కూల్" else "School")
                    )
                }
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(quickTags, key = { it.first }, contentType = { "quick_tag" }) { (queryTerm, label) ->
                        AssistChip(
                            onClick = { onQuickTagClick(queryTerm) },
                            label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                            modifier = Modifier.testTag("quick_tag_${queryTerm.lowercase()}")
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Additive Rewards Strip: Spin & Win (only after purchase) + Refer & Earn + Wallet
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (showSpinOption) {
                        Surface(
                            onClick = onOpenSpinAndWin,
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("home_spin_and_win_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_logo_spin_win),
                                    contentDescription = strings.spinAndWin,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (pendingSpinsCount > 0) "${strings.spinAndWin} ($pendingSpinsCount)" else strings.spinAndWin,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    Surface(
                        onClick = onOpenReferAndEarn,
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("home_refer_and_earn_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_logo_refer_earn),
                                contentDescription = strings.referAndEarn,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = strings.referAndEarn,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Surface(
                        onClick = onOpenWallet,
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("home_wallet_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.AccountBalanceWallet,
                                contentDescription = strings.walletBalanceTitle,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "₹${walletBalance.toInt()}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        if (availableUpdate != null) {
            item(key = "home_update_card", span = { GridItemSpan(maxLineSpan) }, contentType = "update_banner") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clickable(onClick = onUpdateApp)
                        .testTag("home_update_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SystemUpdate,
                            contentDescription = strings.updateAvailableTitle,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${strings.updateAvailableTitle} (${availableUpdate.versionTag})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = strings.updateNow,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // Admin Custom Active Banners (only shown if Owner created custom banners)
        if (activeBanners.isNotEmpty()) {
            item(key = "custom_banners_strip", span = { GridItemSpan(maxLineSpan) }, contentType = "banners") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(activeBanners, key = { it.id }, contentType = { "banner" }) { banner ->
                        BannerCard(
                            title = if (isTelugu) banner.titleTe else banner.titleEn,
                            subtitle = if (isTelugu) banner.subtitleTe else banner.subtitleEn,
                            drawableRes = R.drawable.img_deals_banner,
                            remoteUrl = banner.imageUrl.takeIf { it.isNotBlank() },
                            onClick = {
                                if (banner.actionCategoryId.isNotBlank()) onCategoryClick(banner.actionCategoryId)
                                else onViewAllCatalog()
                            }
                        )
                    }
                }
            }
        }

        // Categories Strip
        item(key = "categories_strip", span = { GridItemSpan(maxLineSpan) }, contentType = "categories") {
            Column {
                SectionHeader(title = strings.shopByCategory, actionLabel = strings.viewAll, onAction = onViewAllCatalog)
                Spacer(Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(activeCategories, key = { it.id }, contentType = { "category_avatar" }) { category ->
                        val accent = categoryAccentColor(category.id, category.iconKey, category.nameEn, category.nameTe)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(86.dp)
                                .clickable { onCategoryClick(category.id) }
                                .testTag("home_category_${category.id}")
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(2.dp, accent.copy(alpha = 0.55f)),
                                shadowElevation = 0.dp,
                                modifier = Modifier.size(74.dp)
                            ) {
                                CategoryAvatarImage(
                                    category = category,
                                    modifier = Modifier.fillMaxSize(),
                                    shape = CircleShape
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = category.localizedName(isTelugu),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Active Offers & Coupons
        if (activeCoupons.isNotEmpty()) {
            item(key = "coupons_strip", span = { GridItemSpan(maxLineSpan) }, contentType = "coupons") {
                Column {
                    SectionHeader(title = strings.specialOffers, actionLabel = null, onAction = {})
                    Spacer(Modifier.height(8.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(activeCoupons, key = { it.id }, contentType = { "coupon" }) { coupon ->
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                                ),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .width(220.dp)
                                    .clickable { onApplyCoupon(coupon.code) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.LocalOffer,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = coupon.code,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                        Text(
                                            text = if (isTelugu) coupon.titleTe else coupon.titleEn,
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Min ₹${coupon.minPurchase.toInt()}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Budget Store Quick Deals (Under ₹99, ₹199, ₹499)
        if (products.isNotEmpty()) {
            item(key = "budget_strip", span = { GridItemSpan(maxLineSpan) }, contentType = "budget") {
                Column {
                    SectionHeader(title = strings.budgetStore, actionLabel = strings.viewAll, onAction = onViewAllCatalog)
                    Spacer(Modifier.height(8.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(budgetTiers, key = { it.second }, contentType = { "budget_card" }) { (capAndCount, label, accent) ->
                            val (cap, count) = capAndCount
                            Card(
                                colors = CardDefaults.cardColors(containerColor = accent.copy(alpha = 0.12f)),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .width(136.dp)
                                    .clickable { onBudgetClick(cap) }
                                    .testTag("budget_card_${cap ?: "all"}")
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = accent
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = if (isTelugu) "$count వస్తువులు" else "$count items",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (products.isEmpty() && isProductsLoading) {
            item(key = "home_loading_header", span = { GridItemSpan(maxLineSpan) }, contentType = "loading_header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = strings.loadingProductsTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = strings.loadingProductsSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            items(
                count = cols * 3,
                key = { idx -> "home_shimmer_$idx" },
                contentType = { "shimmer_card" }
            ) { idx ->
                val col = idx % cols
                val padStart = if (col == 0) 16.dp else 6.dp
                val padEnd = if (col == cols - 1) 16.dp else 6.dp
                ProductCardShimmerPlaceholder(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = padStart, end = padEnd)
                )
            }
        } else if (products.isEmpty()) {
            item(key = "home_empty_products", span = { GridItemSpan(maxLineSpan) }, contentType = "empty_state") {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Storefront,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = strings.noProductsYet,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            item(key = "all_products_header", span = { GridItemSpan(maxLineSpan) }, contentType = "section_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isTelugu) "అన్ని వస్తువులు (${products.size})" else "All Products (${products.size})",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(
                        onClick = onReshuffleProducts,
                        modifier = Modifier.testTag("home_shuffle_products_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shuffle,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(if (isTelugu) "మిక్స్" else "Shuffle")
                    }
                }
            }
            itemsIndexed(
                items = products,
                key = { _, p -> p.id },
                contentType = { _, _ -> "product_card" }
            ) { index, product ->
                val col = index % cols
                val padStart = if (col == 0) 16.dp else 6.dp
                val padEnd = if (col == cols - 1) 16.dp else 6.dp
                val onCardClick = remember(product.id) { { onProductClick(product.id) } }
                val onWishlistClick = remember(product.id) { { onToggleWishlist(product) } }
                val onAddClick = remember(product.id) { { onQuickAdd(product) } }
                ProductCard(
                    product = product,
                    isTelugu = isTelugu,
                    isWishlisted = product.id in wishlistIds,
                    onClick = onCardClick,
                    onToggleWishlist = onWishlistClick,
                    onQuickAdd = onAddClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = padStart, end = padEnd)
                )
            }
        }

        // Bejjur Store Promise & Quick Customer Actions Card
        item(key = "home_promise_card", span = { GridItemSpan(maxLineSpan) }, contentType = "promise_card") {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                ),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Verified,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = strings.bejjurPromiseTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.LocalShipping,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${strings.bejjurPromiseSubtitle} • ${if (isTelugu) "₹${shopSettings.freeDeliveryThreshold.toInt()}+ పై ఉచిత డెలివరీ" else "Free Delivery ₹${shopSettings.freeDeliveryThreshold.toInt()}+"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOpenWishlist,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_wishlist_shortcut")
                        ) {
                            Icon(Icons.Default.Favorite, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("${strings.myWishlistShortcut} (${wishlist.size})", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onOpenOrders,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_orders_shortcut")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.myOrdersShortcut, maxLines = 1)
                        }
                    }
                    val cleanWa = shopSettings.whatsappNumber.filter { it.isDigit() }
                    if (cleanWa.length >= 10) {
                        OutlinedButton(
                            onClick = {
                                val msg = if (isTelugu) {
                                    "నమస్తే ${shopSettings.shopName}! నాకు ఒక వస్తువు గురించి వివరాలు కావాలి."
                                } else {
                                    "Hello ${shopSettings.shopName}! I would like help finding an item."
                                }
                                val url = "https://wa.me/$cleanWa?text=${java.net.URLEncoder.encode(msg, "UTF-8")}"
                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_whatsapp_help_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.chatStoreHelp)
                        }
                    }
                }
            }
        }
    }

    AnimatedVisibility(
        visible = showScrollToTop,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(end = 16.dp, bottom = 16.dp)
    ) {
        SmallFloatingActionButton(
            onClick = { scope.launch { gridState.animateScrollToItem(0) } },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.testTag("home_scroll_top_btn")
        ) {
            Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Back to top")
        }
    }
    }
    }
}

@Composable
private fun BannerCard(
    title: String,
    subtitle: String,
    drawableRes: Int,
    remoteUrl: String?,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .width(310.dp)
            .height(165.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
    ) {
        if (remoteUrl != null) {
            CloudProductImage(
                imageUrl = remoteUrl,
                contentDescription = title,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Image(
                painter = painterResource(id = drawableRes),
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent)
                    )
                )
                .padding(16.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primary,
                shape = CircleShape,
                shadowElevation = 4.dp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "B",
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth(0.75f)
            ) {
                Text(
                    text = title,
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    color = Color.White.copy(alpha = 0.9f),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, actionLabel: String?, onAction: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        if (actionLabel != null) {
            TextButton(onClick = onAction) {
                Text(actionLabel)
            }
        }
    }
}
