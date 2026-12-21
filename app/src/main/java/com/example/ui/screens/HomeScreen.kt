package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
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
import com.example.ui.i18n.getStrings
import com.example.ui.theme.MarketAccentDark
import com.example.ui.theme.MarketAccentLight
import com.example.ui.theme.MarketAccentSoftDark
import com.example.ui.theme.MarketAccentSoftLight
import com.example.ui.theme.MarketHairlineDark
import com.example.ui.theme.MarketHairlineLight
import com.example.ui.theme.MarketStripBgDark
import com.example.ui.theme.MarketStripBgLight
import kotlinx.coroutines.launch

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
    cartBadgeCount: Int = 0,
    onOpenCart: () -> Unit = {},
    onOpenAccount: () -> Unit = onOpenNotifications,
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
    val wishlistIds = remember(wishlist) { wishlist.map { it.productId }.toSet() }
    val activeCategories = remember(categories) { categories.filter { it.isActive } }
    val activeBanners = remember(banners) { banners.filter { it.isActive } }
    val activeCoupons = remember(coupons) { coupons.filter { it.isActive && it.usedCount < it.usageLimit } }

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val marketAccent = if (isDark) MarketAccentDark else MarketAccentLight
    val marketAccentSoft = if (isDark) MarketAccentSoftDark else MarketAccentSoftLight
    val marketStripBg = if (isDark) MarketStripBgDark else MarketStripBgLight
    val hairlineColor = if (isDark) MarketHairlineDark else MarketHairlineLight
    val pageSurface = if (isDark) MaterialTheme.colorScheme.background else Color.White

    val deliveryLocationText = remember(shopSettings.shopAddress, isTelugu) {
        val raw = shopSettings.shopAddress.trim()
        val label = if (raw.isNotBlank()) raw.take(32) else "Bejjur - 504299"
        if (isTelugu) "డెలివరీ: $label" else "Delivering to $label"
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
                color = marketAccent,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        },
        modifier = Modifier
            .fillMaxSize()
            .background(pageSurface)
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
                modifier = Modifier
                    .fillMaxSize()
                    .background(pageSurface),
                contentPadding = PaddingValues(bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(0.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                // 1. Clean Top Header Bar (Avatar + Wallet Pill + Language / Wishlist / Cart)
                item(key = "home_top_bar", span = { GridItemSpan(maxLineSpan) }, contentType = "top_bar") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(pageSurface)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .clickable(onClick = onOpenAccount)
                                        .testTag("home_profile_avatar_btn"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Surface(
                                        color = marketAccent,
                                        shape = CircleShape,
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = "B",
                                                color = Color.White,
                                                fontSize = 18.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                }
                                Surface(
                                    onClick = onOpenWallet,
                                    shape = RoundedCornerShape(20.dp),
                                    color = marketAccentSoft,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("home_wallet_chip")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AccountBalanceWallet,
                                            contentDescription = strings.walletBalanceTitle,
                                            tint = marketAccent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = if (isTelugu) "వాలెట్ ₹${walletBalance.toInt()}" else "Wallet ₹${walletBalance.toInt()}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = marketAccent,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = onLanguageToggle,
                                    modifier = Modifier.testTag("home_lang_toggle")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Translate,
                                        contentDescription = strings.languageLabel,
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                IconButton(
                                    onClick = onOpenWishlist,
                                    modifier = Modifier.testTag("home_wishlist_header_btn")
                                ) {
                                    BadgedBox(
                                        badge = {
                                            if (wishlist.isNotEmpty()) {
                                                Badge(containerColor = marketAccent) {
                                                    Text("${wishlist.size}", color = Color.White)
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (wishlist.isNotEmpty()) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                            contentDescription = strings.myWishlistShortcut,
                                            tint = if (wishlist.isNotEmpty()) marketAccent else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = onOpenCart,
                                    modifier = Modifier.testTag("home_cart_header_btn")
                                ) {
                                    BadgedBox(
                                        badge = {
                                            if (cartBadgeCount > 0) {
                                                Badge(containerColor = marketAccent) {
                                                    Text("$cartBadgeCount", color = Color.White)
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ShoppingCart,
                                            contentDescription = strings.navCart,
                                            tint = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }

                        // 2. Rounded Clean Search Pill (with Camera Visual Search)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = pageSurface,
                            border = BorderStroke(1.dp, hairlineColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp)
                                .heightIn(min = 48.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = "Search",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clickable(onClick = onSearchSubmit)
                                )
                                Spacer(Modifier.width(10.dp))
                                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                    if (searchQuery.isEmpty()) {
                                        Text(
                                            text = strings.searchPlaceholder,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    BasicTextField(
                                        value = searchQuery,
                                        onValueChange = onSearchChange,
                                        singleLine = true,
                                        textStyle = TextStyle(
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontSize = 14.sp
                                        ),
                                        cursorBrush = SolidColor(marketAccent),
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                        keyboardActions = KeyboardActions(onSearch = { onSearchSubmit() }),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("home_search_input")
                                    )
                                }
                                if (searchQuery.isNotBlank()) {
                                    IconButton(onClick = { onSearchChange("") }) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Clear search",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = onVisualSearchClick,
                                    modifier = Modifier.testTag("home_camera_search_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CameraAlt,
                                        contentDescription = strings.cameraSearchDesc,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        // 3. Soft Lavender Delivery Location Strip
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(marketStripBg)
                                .clickable(onClick = onShareApp)
                                .heightIn(min = 42.dp)
                                .padding(horizontal = 14.dp, vertical = 9.dp)
                                .testTag("home_location_strip"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = marketAccent,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = deliveryLocationText,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // 4. Featured Highlight Tiles Row ("For You", Spin & Win [only after purchase], Refer & Earn, Deals, Shuffle)
                item(key = "home_feature_tiles", span = { GridItemSpan(maxLineSpan) }, contentType = "feature_tiles") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(pageSurface)
                    ) {
                        item(key = "tile_for_you") {
                            FeaturedStoryTile(
                                label = if (isTelugu) "మీ కోసం" else "For You",
                                isSelected = true,
                                tileBg = marketStripBg,
                                accentColor = marketAccent,
                                onClick = onViewAllCatalog,
                                testTag = "home_tile_for_you",
                                visual = {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(marketAccentSoft),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ShoppingBag,
                                            contentDescription = null,
                                            tint = marketAccent,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                }
                            )
                        }
                        if (showSpinOption) {
                            item(key = "tile_spin_win") {
                                FeaturedStoryTile(
                                    label = if (pendingSpinsCount > 0) "${strings.spinAndWin} ($pendingSpinsCount)" else strings.spinAndWin,
                                    isSelected = false,
                                    tileBg = marketStripBg,
                                    accentColor = marketAccent,
                                    onClick = onOpenSpinAndWin,
                                    testTag = "home_spin_and_win_btn",
                                    visual = {
                                        Image(
                                            painter = painterResource(id = R.drawable.ic_logo_spin_win),
                                            contentDescription = strings.spinAndWin,
                                            modifier = Modifier.size(44.dp)
                                        )
                                    }
                                )
                            }
                        }
                        item(key = "tile_refer_earn") {
                            FeaturedStoryTile(
                                label = strings.referAndEarn,
                                isSelected = false,
                                tileBg = marketStripBg,
                                accentColor = marketAccent,
                                onClick = onOpenReferAndEarn,
                                testTag = "home_refer_and_earn_btn",
                                visual = {
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_logo_refer_earn),
                                        contentDescription = strings.referAndEarn,
                                        modifier = Modifier.size(44.dp)
                                    )
                                }
                            )
                        }
                        item(key = "tile_trending_shuffle") {
                            FeaturedStoryTile(
                                label = if (isTelugu) "మిక్స్" else "Trending",
                                isSelected = false,
                                tileBg = marketStripBg,
                                accentColor = marketAccent,
                                onClick = onReshuffleProducts,
                                testTag = "home_shuffle_products_btn",
                                visual = {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFFFEDD5)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Shuffle,
                                            contentDescription = null,
                                            tint = Color(0xFFEA580C),
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                }
                            )
                        }
                        item(key = "tile_under_99") {
                            FeaturedStoryTile(
                                label = if (isTelugu) "₹99 లోపు" else "Under ₹99",
                                isSelected = false,
                                tileBg = marketStripBg,
                                accentColor = marketAccent,
                                onClick = { onBudgetClick(99) },
                                testTag = "budget_card_99",
                                visual = {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color(0xFFD1FAE5)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "₹99",
                                            color = Color(0xFF047857),
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 14.sp
                                        )
                                    }
                                }
                            )
                        }
                        item(key = "tile_under_199") {
                            FeaturedStoryTile(
                                label = if (isTelugu) "₹199 లోపు" else "Under ₹199",
                                isSelected = false,
                                tileBg = marketStripBg,
                                accentColor = marketAccent,
                                onClick = { onBudgetClick(199) },
                                testTag = "budget_card_199",
                                visual = {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color(0xFFDBEAFE)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "₹199",
                                            color = Color(0xFF1D4ED8),
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 13.sp
                                        )
                                    }
                                }
                            )
                        }
                        if (activeCoupons.isNotEmpty()) {
                            item(key = "tile_offers") {
                                val firstCoupon = activeCoupons.first()
                                FeaturedStoryTile(
                                    label = if (isTelugu) "ఆఫర్లు" else "Offers",
                                    isSelected = false,
                                    tileBg = marketStripBg,
                                    accentColor = marketAccent,
                                    onClick = { onApplyCoupon(firstCoupon.code) },
                                    testTag = "home_offers_tile",
                                    visual = {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(Color(0xFFFEF3C7)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.LocalOffer,
                                                contentDescription = null,
                                                tint = Color(0xFFB45309),
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                // 5. Rounded-Square Category Strip (Matching Reference Photo)
                if (activeCategories.isNotEmpty()) {
                    item(key = "categories_strip", span = { GridItemSpan(maxLineSpan) }, contentType = "categories") {
                        LazyRow(
                            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 2.dp, bottom = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(pageSurface)
                        ) {
                            items(activeCategories, key = { it.id }, contentType = { "category_square" }) { category ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .width(68.dp)
                                        .clickable { onCategoryClick(category.id) }
                                        .testTag("home_category_${category.id}")
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = pageSurface,
                                        border = BorderStroke(1.dp, hairlineColor),
                                        modifier = Modifier.size(64.dp)
                                    ) {
                                        CategoryAvatarImage(
                                            category = category,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(2.dp),
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                    }
                                    Spacer(Modifier.height(5.dp))
                                    Text(
                                        text = category.localizedName(isTelugu),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Medium,
                                        textAlign = TextAlign.Center,
                                        lineHeight = 14.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Optional App Update Card (only when a newer APK is available)
                if (availableUpdate != null) {
                    item(key = "home_update_card", span = { GridItemSpan(maxLineSpan) }, contentType = "update_banner") {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = marketAccentSoft),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .clickable(onClick = onUpdateApp)
                                .testTag("home_update_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SystemUpdate,
                                    contentDescription = strings.updateAvailableTitle,
                                    tint = marketAccent,
                                    modifier = Modifier.size(24.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${strings.updateAvailableTitle} (${availableUpdate.versionTag})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = strings.updateNow,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = marketAccent,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                // Optional Admin Custom Banners (only if Owner added banners)
                if (activeBanners.isNotEmpty()) {
                    item(key = "custom_banners_strip", span = { GridItemSpan(maxLineSpan) }, contentType = "banners") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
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

                // Subtle divider between category row and edge-to-edge 2-column product feed
                item(key = "grid_top_divider", span = { GridItemSpan(maxLineSpan) }, contentType = "divider") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(hairlineColor)
                    )
                }

                // 6. Edge-to-Edge 2-Column Marketplace Product Grid (ALL user products preserved!)
                if (products.isEmpty() && isProductsLoading) {
                    item(key = "home_loading_header", span = { GridItemSpan(maxLineSpan) }, contentType = "loading_header") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = strings.loadingProductsTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = marketAccent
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
                    ) {
                        ProductCardShimmerPlaceholder(modifier = Modifier.fillMaxWidth())
                    }
                } else if (products.isEmpty()) {
                    item(key = "home_empty_products", span = { GridItemSpan(maxLineSpan) }, contentType = "empty_state") {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Storefront,
                                    contentDescription = null,
                                    tint = marketAccent,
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
                    itemsIndexed(
                        items = products,
                        key = { _, p -> p.id },
                        contentType = { _, _ -> "product_card" }
                    ) { _, product ->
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
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // 7. Store Promise & Support Footer below all products
                item(key = "home_promise_card", span = { GridItemSpan(maxLineSpan) }, contentType = "promise_card") {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = marketStripBg),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Verified,
                                    contentDescription = null,
                                    tint = marketAccent
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "${strings.appName} • ${strings.bejjurPromiseTitle}",
                                    style = MaterialTheme.typography.titleSmall,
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
                                        .heightIn(min = 48.dp)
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
                                        .heightIn(min = 48.dp)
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
                                        .heightIn(min = 48.dp)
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
                    containerColor = marketAccent,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("home_scroll_top_btn")
                ) {
                    Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Back to top")
                }
            }
        }
    }
}

@Composable
private fun FeaturedStoryTile(
    label: String,
    isSelected: Boolean,
    tileBg: Color,
    accentColor: Color,
    onClick: () -> Unit,
    testTag: String,
    visual: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .width(74.dp)
            .clickable(onClick = onClick)
            .padding(bottom = 8.dp)
            .testTag(testTag),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(82.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(tileBg)
                .then(
                    if (isSelected) Modifier.border(1.8.dp, accentColor, RoundedCornerShape(12.dp))
                    else Modifier
                )
                .padding(top = 6.dp, start = 4.dp, end = 4.dp, bottom = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            visual()
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                color = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontSize = 10.5.sp
            )
        }
        if (isSelected) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = 6.dp)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(accentColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(12.dp)
                )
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
            .width(300.dp)
            .height(145.dp)
            .clip(RoundedCornerShape(16.dp))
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
                .padding(14.dp)
        ) {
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
                Spacer(Modifier.height(3.dp))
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
