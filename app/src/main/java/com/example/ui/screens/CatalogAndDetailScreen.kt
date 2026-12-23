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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoubleArrow
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Category
import com.example.data.model.Product
import com.example.data.model.ProductReview
import com.example.data.model.WishlistItem
import com.example.data.util.AppLanguage
import com.example.ui.components.CategoryAvatarImage
import com.example.ui.components.CloudProductImage
import com.example.ui.components.ProductCard
import com.example.ui.components.ProductCardShimmerPlaceholder
import com.example.ui.components.ProductVideoPlayer
import com.example.ui.components.ZoomableProductImageDialog
import com.example.ui.i18n.getStrings
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.MarketAccentDark
import com.example.ui.theme.MarketAccentLight
import com.example.ui.theme.MarketAccentSoftDark
import com.example.ui.theme.MarketAccentSoftLight
import com.example.ui.theme.MarketDiscountStartDark
import com.example.ui.theme.MarketDiscountStartLight
import com.example.ui.theme.MarketHairlineDark
import com.example.ui.theme.MarketHairlineLight
import com.example.ui.theme.MarketStripBgDark
import com.example.ui.theme.MarketStripBgLight
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

@Composable
fun CatalogScreen(
    language: AppLanguage,
    searchQuery: String,
    selectedCategoryId: String?,
    maxPriceFilter: Int? = null,
    categories: List<Category>,
    products: List<Product>,
    wishlist: List<WishlistItem>,
    onSearchChange: (String) -> Unit,
    onCategorySelect: (String?) -> Unit,
    onMaxPriceChange: (Int?) -> Unit = {},
    onProductClick: (String) -> Unit,
    onToggleWishlist: (Product) -> Unit,
    onQuickAdd: (Product) -> Unit,
    onVisualSearchClick: () -> Unit = {},
    isProductsLoading: Boolean = false
) {
    val isTelugu = language == AppLanguage.TELUGU
    val strings = getStrings(language)
    val scope = rememberCoroutineScope()
    val wishlistIds = remember(wishlist) { wishlist.map { it.productId }.toSet() }
    val activeCategories = remember(categories) { categories.filter { it.isActive } }
    var sortMode by remember { mutableStateOf("RANDOM") }
    var inStockOnly by remember { mutableStateOf(false) }
    val gridState = rememberLazyGridState()
    val showScrollToTop by remember { derivedStateOf { gridState.firstVisibleItemIndex >= 4 } }
    val hasActiveFilter = searchQuery.isNotBlank() || selectedCategoryId != null || maxPriceFilter != null || inStockOnly || sortMode != "RANDOM"

    LaunchedEffect(selectedCategoryId, maxPriceFilter, searchQuery, sortMode, inStockOnly) {
        gridState.scrollToItem(0)
    }

    val selectedCategory = remember(selectedCategoryId, activeCategories) {
        activeCategories.firstOrNull { it.id == selectedCategoryId }
    }
    val categoryMap = remember(activeCategories) {
        activeCategories.associateBy { it.id }
    }

    val filtered = remember(products, searchQuery, selectedCategoryId, selectedCategory, categoryMap, maxPriceFilter, sortMode, inStockOnly) {
        val q = searchQuery.trim().lowercase()
        val qSingular = if (q.length >= 4 && q.endsWith("s")) q.dropLast(1) else q
        val selectedNameNorm = selectedCategory?.nameEn?.trim()?.lowercase().orEmpty()
        val selectedNameSingular = if (selectedNameNorm.length >= 4 && selectedNameNorm.endsWith("s")) {
            selectedNameNorm.dropLast(1)
        } else selectedNameNorm

        products.filter { p ->
            val pCatNorm = p.categoryNameEn.trim().lowercase()
            val pCatSingular = if (pCatNorm.length >= 4 && pCatNorm.endsWith("s")) pCatNorm.dropLast(1) else pCatNorm
            val matchesCat = selectedCategoryId == null ||
                p.categoryId == selectedCategoryId ||
                (selectedCategory != null && (
                    pCatNorm == selectedNameNorm ||
                        p.categoryNameEn.equals(selectedCategory.nameTe, ignoreCase = true) ||
                        (selectedNameSingular.isNotBlank() && pCatSingular == selectedNameSingular)
                    ))
            val matchesPrice = maxPriceFilter == null || p.sellingPrice <= maxPriceFilter
            val catTe = categoryMap[p.categoryId]?.nameTe?.lowercase().orEmpty()
            val matchesQuery = q.isBlank() ||
                p.nameEn.lowercase().contains(q) ||
                p.nameTe.lowercase().contains(q) ||
                pCatNorm.contains(q) ||
                pCatNorm.contains(qSingular) ||
                catTe.contains(q) ||
                p.sku.lowercase().contains(q)
            val matchesStock = !inStockOnly || (p.stock > 0 && p.isAvailable)
            matchesCat && matchesPrice && matchesQuery && matchesStock
        }.let { list ->
            when (sortMode) {
                "NEWEST" -> list.sortedByDescending { it.createdAt?.seconds ?: 0L }
                "PRICE_ASC" -> list.sortedBy { it.sellingPrice }
                "PRICE_DESC" -> list.sortedByDescending { it.sellingPrice }
                "DISCOUNT" -> list.sortedByDescending { it.computedDiscountPercent() }
                else -> list
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text(strings.searchPlaceholder) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (searchQuery.isNotBlank()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear search")
                            }
                        }
                        IconButton(
                            onClick = onVisualSearchClick,
                            modifier = Modifier.testTag("catalog_camera_search_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.CameraAlt,
                                contentDescription = strings.cameraSearchDesc,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("catalog_search_input")
            )
            Spacer(Modifier.height(10.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item(key = "cat_all", contentType = "cat_chip") {
                    FilterChip(
                        selected = selectedCategoryId == null,
                        onClick = { onCategorySelect(null) },
                        label = { Text(if (isTelugu) "అన్నీ" else "All") }
                    )
                }
                items(activeCategories, key = { it.id }, contentType = { "cat_chip" }) { cat ->
                    FilterChip(
                        selected = selectedCategoryId == cat.id,
                        onClick = { onCategorySelect(if (selectedCategoryId == cat.id) null else cat.id) },
                        leadingIcon = {
                            CategoryAvatarImage(
                                category = cat,
                                modifier = Modifier.size(22.dp),
                                shape = CircleShape
                            )
                        },
                        label = { Text(cat.localizedName(isTelugu)) }
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = sortMode == "RANDOM",
                        onClick = { sortMode = "RANDOM" },
                        label = { Text(if (isTelugu) "మిక్స్ (రాండమ్)" else "Mix (Random)") }
                    )
                }
                item {
                    FilterChip(
                        selected = sortMode == "NEWEST",
                        onClick = { sortMode = "NEWEST" },
                        label = { Text(if (isTelugu) "కొత్తవి" else "Newest") }
                    )
                }
                item {
                    FilterChip(
                        selected = sortMode == "PRICE_ASC",
                        onClick = { sortMode = "PRICE_ASC" },
                        label = { Text(if (isTelugu) "తక్కువ ధర" else "Price: Low-High") }
                    )
                }
                item {
                    FilterChip(
                        selected = sortMode == "PRICE_DESC",
                        onClick = { sortMode = "PRICE_DESC" },
                        label = { Text(if (isTelugu) "ఎక్కువ ధర" else "Price: High-Low") }
                    )
                }
                item {
                    FilterChip(
                        selected = sortMode == "DISCOUNT",
                        onClick = { sortMode = "DISCOUNT" },
                        label = { Text(if (isTelugu) "ఎక్కువ తగ్గింపు" else "Best Discount") }
                    )
                }
                item {
                    FilterChip(
                        selected = inStockOnly,
                        onClick = { inStockOnly = !inStockOnly },
                        label = { Text(strings.inStock) }
                    )
                }
                listOf(99, 199, 499).forEach { cap ->
                    item {
                        FilterChip(
                            selected = maxPriceFilter == cap,
                            onClick = { onMaxPriceChange(if (maxPriceFilter == cap) null else cap) },
                            label = { Text(if (isTelugu) "≤ ₹$cap" else "Under ₹$cap") }
                        )
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isTelugu) "${filtered.size} వస్తువులు చూపిస్తున్నాము" else "${filtered.size} items shown",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (hasActiveFilter) {
                    TextButton(
                        onClick = {
                            onSearchChange("")
                            onCategorySelect(null)
                            onMaxPriceChange(null)
                            sortMode = "RANDOM"
                            inStockOnly = false
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                    ) {
                        Text(if (isTelugu) "ఫిల్టర్లు క్లియర్" else "Clear Filters")
                    }
                }
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val cols = when {
                maxWidth >= 900.dp -> 4
                maxWidth >= 600.dp -> 3
                else -> 2
            }
            if (filtered.isEmpty() && isProductsLoading && products.isEmpty()) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(cols),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 72.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(count = cols * 3, key = { idx -> "catalog_shimmer_$idx" }) {
                        ProductCardShimmerPlaceholder()
                    }
                }
            } else if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = if (products.isEmpty()) {
                                strings.noProductsYet
                            } else if (isTelugu) {
                                "ఈ వర్గంలో లేదా ఫిల్టర్‌లో వస్తువులు లేవు"
                            } else {
                                "No matching products found for this filter"
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (products.isNotEmpty() && hasActiveFilter) {
                            OutlinedButton(
                                onClick = {
                                    onSearchChange("")
                                    onCategorySelect(null)
                                    onMaxPriceChange(null)
                                    sortMode = "RANDOM"
                                    inStockOnly = false
                                }
                            ) {
                                Text(if (isTelugu) "అన్ని వస్తువులు చూపించు (${products.size})" else "Show All Products (${products.size})")
                            }
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Fixed(cols),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 72.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filtered, key = { it.id }, contentType = { "catalog_product" }) { product ->
                        ProductCard(
                            product = product,
                            isTelugu = isTelugu,
                            isWishlisted = product.id in wishlistIds,
                            onClick = { onProductClick(product.id) },
                            onToggleWishlist = { onToggleWishlist(product) },
                            onQuickAdd = { onQuickAdd(product) }
                        )
                    }
                }
            }

            androidx.compose.animation.AnimatedVisibility(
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
                    modifier = Modifier.testTag("catalog_scroll_top_btn")
                ) {
                    Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Back to top")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProductDetailScreen(
    product: Product,
    allProducts: List<Product>,
    language: AppLanguage,
    isWishlisted: Boolean,
    wishlistIds: Set<String> = emptySet(),
    whatsappNumber: String = "",
    deliveryAddress: String = "",
    estimatedDeliveryDays: String = "Same-Day Local Delivery",
    cartBadgeCount: Int = 0,
    reviewsFlow: Flow<List<ProductReview>>,
    onBack: () -> Unit,
    onRecordViewed: (String) -> Unit,
    onToggleWishlist: (Product) -> Unit,
    onAddToCart: (Product, Int, String, String, Boolean) -> Unit,
    onSubmitReview: (Int, String) -> Unit,
    onProductClick: (String) -> Unit,
    onShareProduct: (Product) -> Unit = {},
    onSearchClick: () -> Unit = {},
    onCartClick: () -> Unit = {},
    onOpenOrders: () -> Unit = {}
) {
    val context = LocalContext.current
    val isTelugu = language == AppLanguage.TELUGU
    val strings = getStrings(language)
    val reviews by reviewsFlow.collectAsStateWithLifecycle(initialValue = emptyList())

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val marketAccent = if (isDark) MarketAccentDark else MarketAccentLight
    val marketAccentSoft = if (isDark) MarketAccentSoftDark else MarketAccentSoftLight
    val marketStripBg = if (isDark) MarketStripBgDark else MarketStripBgLight
    val discountStart = if (isDark) MarketDiscountStartDark else MarketDiscountStartLight
    val hairlineColor = if (isDark) MarketHairlineDark else MarketHairlineLight
    val pageSurface = if (isDark) MaterialTheme.colorScheme.background else Color.White
    val sectionGapColor = if (isDark) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f) else Color(0xFFF3F1F6)

    var selectedColor by remember(product.id) { mutableStateOf(product.colors.firstOrNull().orEmpty()) }
    var selectedSize by remember(product.id) { mutableStateOf(product.sizes.firstOrNull().orEmpty()) }
    var quantity by remember(product.id) { mutableIntStateOf(1) }
    var zoomedImageUrl by remember(product.id) { mutableStateOf<String?>(null) }
    var showReviewDialog by remember { mutableStateOf(false) }
    val detailListState = rememberLazyListState()

    val shortTown = remember(deliveryAddress) {
        val raw = deliveryAddress.trim()
        if (raw.isNotBlank()) raw.take(30) else "Bejjur - 504299"
    }
    val inStock = product.stock > 0 && product.isAvailable
    val discount = product.computedDiscountPercent()

    val reviewCount = reviews.size
    val avgRating = remember(reviews) {
        if (reviews.isEmpty()) 0.0 else (reviews.sumOf { it.rating }.toDouble() / reviews.size)
    }
    val avgFormatted = remember(avgRating) { String.format(Locale.US, "%.1f", avgRating) }
    val ratingBuckets = remember(reviews) {
        IntArray(6).also { arr ->
            reviews.forEach { r ->
                val star = r.rating.toInt().coerceIn(1, 5)
                arr[star]++
            }
        }
    }

    if (zoomedImageUrl != null) {
        ZoomableProductImageDialog(
            imageUrl = zoomedImageUrl!!,
            title = product.localizedName(isTelugu),
            subtitle = "₹${product.sellingPrice.toInt()} • ${product.categoryNameEn}",
            onDismiss = { zoomedImageUrl = null }
        )
    }

    if (showReviewDialog) {
        var reviewRating by remember { mutableIntStateOf(5) }
        var reviewText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showReviewDialog = false },
            title = { Text(strings.writeReview, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
                        (1..5).forEach { star ->
                            IconButton(onClick = { reviewRating = star }) {
                                Icon(
                                    imageVector = if (star <= reviewRating) Icons.Default.Star else Icons.Default.StarBorder,
                                    contentDescription = "Star $star",
                                    tint = if (star <= reviewRating) SuccessGreen else MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = reviewText,
                        onValueChange = { reviewText = it },
                        label = { Text(if (isTelugu) "మీ అభిప్రాయం రాయండి" else "Share your experience") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSubmitReview(reviewRating, reviewText)
                        showReviewDialog = false
                    },
                    enabled = reviewText.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = marketAccent)
                ) {
                    Text(strings.submitReview, color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showReviewDialog = false }) {
                    Text(if (isTelugu) "రద్దు" else "Cancel")
                }
            }
        )
    }

    LaunchedEffect(product.id) {
        detailListState.scrollToItem(0)
        onRecordViewed(product.id)
    }

    val similar = remember(allProducts, product.id) {
        val keywords = "${product.nameEn} ${product.nameTe} ${product.categoryNameEn}"
            .lowercase()
            .split(Regex("\\s+"))
            .filter { it.length >= 3 }
            .toSet()

        allProducts
            .asSequence()
            .filter { it.id != product.id && !it.isDeleted }
            .sortedWith(
                compareByDescending<Product> { it.categoryId == product.categoryId }
                    .thenByDescending { candidate ->
                        val text = "${candidate.nameEn} ${candidate.nameTe} ${candidate.categoryNameEn}".lowercase()
                        keywords.count { kw -> text.contains(kw) }
                    }
                    .thenByDescending {
                        product.sellingPrice > 0 &&
                            kotlin.math.abs(it.sellingPrice - product.sellingPrice) <= product.sellingPrice * 0.5
                    }
                    .thenByDescending { it.isAvailable && it.stock > 0 }
            )
            .take(16)
            .toList()
    }
    val images = product.resolvedImageUrls().ifEmpty { listOf("") }
    val pagerState = rememberPagerState(pageCount = { images.size })
    LaunchedEffect(product.id) {
        pagerState.scrollToPage(0)
    }

    Scaffold(
        containerColor = pageSurface,
        topBar = {
            Surface(
                color = pageSurface,
                modifier = Modifier.fillMaxWidth().statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_btn")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onSearchClick, modifier = Modifier.testTag("detail_search_btn")) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(onClick = { onToggleWishlist(product) }, modifier = Modifier.testTag("detail_header_wishlist_btn")) {
                            Icon(
                                imageVector = if (isWishlisted) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = "Wishlist",
                                tint = if (isWishlisted) marketAccent else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(onClick = onCartClick, modifier = Modifier.testTag("detail_cart_btn")) {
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
            }
        },
        bottomBar = {
            Surface(
                color = pageSurface,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding()) {
                    HorizontalDivider(thickness = 0.7.dp, color = hairlineColor)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onAddToCart(product, quantity, selectedColor, selectedSize, false) },
                            enabled = inStock,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.3.dp, if (inStock) marketAccent else MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("detail_add_to_cart_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ShoppingCart,
                                contentDescription = null,
                                tint = if (inStock) marketAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = strings.addToCart,
                                color = if (inStock) marketAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                        Button(
                            onClick = { onAddToCart(product, quantity, selectedColor, selectedSize, true) },
                            enabled = inStock,
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = marketAccent),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("detail_buy_now_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DoubleArrow,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = strings.buyNow,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    ) { padding ->
        LazyColumn(
            state = detailListState,
            modifier = Modifier
                .fillMaxSize()
                .background(pageSurface)
                .padding(padding),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            // 1. Soft Lavender Delivery Location Strip
            item(key = "detail_location_strip") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(marketStripBg)
                        .clickable(onClick = onOpenOrders)
                        .heightIn(min = 42.dp)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = marketAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isTelugu) "డెలివరీ: $shortTown" else "Delivering to $shortTown",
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

            // 2. Swipeable Image Gallery & Optional Video Player + Magenta Dot Indicators
            item(key = "detail_image_gallery") {
                val productVideoUrl = product.resolvedVideoUrl()
                var showVideoPlayer by remember(product.id) { mutableStateOf(false) }

                Column(modifier = Modifier.fillMaxWidth().background(pageSurface)) {
                    if (!productVideoUrl.isNullOrBlank()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = !showVideoPlayer,
                                onClick = { showVideoPlayer = false },
                                leadingIcon = {
                                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = { Text("${strings.photosTab} (${images.size})") },
                                modifier = Modifier.testTag("detail_photos_tab")
                            )
                            FilterChip(
                                selected = showVideoPlayer,
                                onClick = { showVideoPlayer = true },
                                leadingIcon = {
                                    Icon(Icons.Default.Videocam, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = { Text(strings.watchVideoTab) },
                                modifier = Modifier.testTag("detail_video_tab")
                            )
                        }
                    }

                    if (showVideoPlayer && !productVideoUrl.isNullOrBlank()) {
                        ProductVideoPlayer(
                            videoUrl = productVideoUrl,
                            loadingText = strings.loadingVideo,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(360.dp)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(360.dp)
                                .background(pageSurface)
                        ) {
                            HorizontalPager(
                                state = pagerState,
                                modifier = Modifier.fillMaxSize()
                            ) { page ->
                                val img = images[page]
                                CloudProductImage(
                                    imageUrl = img,
                                    contentDescription = product.localizedName(isTelugu),
                                    contentScale = ContentScale.Fit,
                                    decodeMaxPx = 900,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clickable(enabled = img.isNotBlank()) { zoomedImageUrl = img }
                                )
                            }
                            if (images.getOrNull(pagerState.currentPage)?.isNotBlank() == true) {
                                Surface(
                                    color = pageSurface.copy(alpha = 0.9f),
                                    shape = CircleShape,
                                    shadowElevation = 2.dp,
                                    border = BorderStroke(0.8.dp, hairlineColor),
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(12.dp)
                                        .clickable {
                                            val img = images.getOrNull(pagerState.currentPage).orEmpty()
                                            if (img.isNotBlank()) zoomedImageUrl = img
                                        }
                                ) {
                                    Box(modifier = Modifier.padding(10.dp), contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.ZoomIn,
                                            contentDescription = "Zoom",
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (images.size > 1) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 10.dp, bottom = 6.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                repeat(images.size) { idx ->
                                    val selected = pagerState.currentPage == idx
                                    Box(
                                        modifier = Modifier
                                            .padding(horizontal = 3.dp)
                                            .width(if (selected) 16.dp else 7.dp)
                                            .height(5.dp)
                                            .clip(CircleShape)
                                            .background(if (selected) marketAccent else hairlineColor)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Title + Stacked Wishlist/Share + Price + Mint Offer Strip + Rating Pill
            item(key = "detail_price_block") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(pageSurface)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = product.localizedName(isTelugu),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                            fontWeight = FontWeight.Medium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(top = 4.dp)
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onToggleWishlist(product) }
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                                    .testTag("detail_wishlist_stack_btn")
                            ) {
                                Icon(
                                    imageVector = if (isWishlisted) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                    contentDescription = strings.wishlist,
                                    tint = if (isWishlisted) marketAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = if (isTelugu) "సేవ్" else "Wishlist",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 10.sp
                                )
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onShareProduct(product) }
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                                    .testTag("detail_share_qr_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = strings.shareWithQr,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = if (isTelugu) "షేర్" else "Share",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "₹${product.sellingPrice.toInt()}",
                            fontSize = 26.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (product.originalPrice > product.sellingPrice) {
                            Text(
                                text = "₹${product.originalPrice.toInt()}",
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textDecoration = TextDecoration.LineThrough,
                                modifier = Modifier.padding(bottom = 3.dp)
                            )
                        }
                        if (discount > 0) {
                            Text(
                                text = if (isTelugu) "$discount% తగ్గింపు" else "$discount% off",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = SuccessGreen,
                                modifier = Modifier.padding(bottom = 3.dp)
                            )
                        }
                    }

                    // Soft Mint Offer Banner (UPI / COD / Wallet)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Brush.horizontalGradient(listOf(discountStart, Color.Transparent)))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocalOffer,
                            contentDescription = null,
                            tint = SuccessGreen,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (isTelugu)
                                "UPI & క్యాష్ ఆన్ డెలివరీ అందుబాటులో ఉంది"
                            else
                                "UPI & Cash on Delivery available at checkout",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    // Real Rating Pill (strictly shown only if real reviews exist) + Stock Status
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (reviewCount > 0) {
                            Surface(
                                color = SuccessGreen,
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = avgFormatted,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Icon(
                                        imageVector = Icons.Default.Star,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                            Text(
                                text = "($reviewCount)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            color = if (inStock) SuccessGreen.copy(alpha = 0.12f) else ErrorRed.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = if (inStock)
                                    "${strings.inStock} (${product.stock})"
                                else strings.outOfStock,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (inStock) SuccessGreen else ErrorRed,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = "${product.categoryNameEn} • ${product.sku}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // 4. Variant Selectors (Size / Color / Quantity)
            item(key = "detail_variants_block") {
                Box(modifier = Modifier.fillMaxWidth().height(8.dp).background(sectionGapColor))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(pageSurface)
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (product.sizes.isNotEmpty()) {
                        Text(strings.selectSize, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            product.sizes.forEach { size ->
                                FilterChip(
                                    selected = selectedSize == size,
                                    onClick = { selectedSize = size },
                                    label = { Text(size) }
                                )
                            }
                        }
                    }
                    if (product.colors.isNotEmpty()) {
                        Text(strings.selectColor, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            product.colors.forEach { color ->
                                FilterChip(
                                    selected = selectedColor == color,
                                    onClick = { selectedColor = color },
                                    label = { Text(color) }
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isTelugu) "పరిమాణం (Qty)" else "Quantity",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { if (quantity > 1) quantity-- },
                                enabled = quantity > 1,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text("-") }
                            Text(
                                text = "$quantity",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            OutlinedButton(
                                onClick = { if (quantity < product.stock) quantity++ },
                                enabled = quantity < product.stock,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text("+") }
                        }
                    }
                }
            }

            // 5. Product Details / Description & Specs
            item(key = "detail_description_block") {
                Box(modifier = Modifier.fillMaxWidth().height(8.dp).background(sectionGapColor))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(pageSurface)
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (isTelugu) "ప్రొడక్ట్ వివరాలు" else "Product Details",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = product.localizedDescription(isTelugu).ifBlank { product.nameEn },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (product.specifications.isNotBlank()) {
                        HorizontalDivider(color = hairlineColor, modifier = Modifier.padding(vertical = 6.dp))
                        Text(strings.specifications, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            text = product.specifications,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 6. Customer Ratings & Reviews (Exact Screenshot 1 design — 100% REAL Firestore data!)
            item(key = "detail_reviews_block") {
                Box(modifier = Modifier.fillMaxWidth().height(8.dp).background(sectionGapColor))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(pageSurface)
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isTelugu) "కస్టమర్ రేటింగ్స్ & సమీక్షలు" else "Customer Ratings & Reviews",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        TextButton(
                            onClick = { showReviewDialog = true },
                            modifier = Modifier.testTag("detail_write_review_btn")
                        ) {
                            Text(
                                text = strings.writeReview,
                                color = marketAccent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Left Green Rating Summary Card
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, hairlineColor),
                            color = pageSurface,
                            modifier = Modifier.width(108.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(if (reviewCount > 0) SuccessGreen else MaterialTheme.colorScheme.surfaceVariant)
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = if (reviewCount > 0) avgFormatted else "—",
                                            color = if (reviewCount > 0) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontSize = 22.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Icon(
                                            imageVector = Icons.Default.Star,
                                            contentDescription = null,
                                            tint = if (reviewCount > 0) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "$reviewCount ${if (isTelugu) "సమీక్షలు" else "reviews"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        // Right 5 Breakdown Progress Bars
                        val barLabels = if (isTelugu) {
                            listOf(
                                Triple(5, "అద్భుతం", SuccessGreen),
                                Triple(4, "బాగుంది", Color(0xFF10B981)),
                                Triple(3, "పరవాలేదు", WarningAmber),
                                Triple(2, "తక్కువ", Color(0xFFF97316)),
                                Triple(1, "బాగాలేదు", ErrorRed)
                            )
                        } else {
                            listOf(
                                Triple(5, "Very Good", SuccessGreen),
                                Triple(4, "Good", Color(0xFF10B981)),
                                Triple(3, "Ok-Ok", WarningAmber),
                                Triple(2, "Bad", Color(0xFFF97316)),
                                Triple(1, "Very Bad", ErrorRed)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            barLabels.forEach { (star, label, barColor) ->
                                val count = ratingBuckets[star]
                                val frac = if (reviewCount > 0) count.toFloat() / reviewCount.toFloat() else 0f
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.width(62.dp),
                                        maxLines = 1
                                    )
                                    LinearProgressIndicator(
                                        progress = { frac },
                                        color = barColor,
                                        trackColor = hairlineColor,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(5.dp)
                                            .clip(CircleShape)
                                    )
                                    Text(
                                        text = "$count",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.width(22.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (reviews.isEmpty()) {
                        Text(
                            text = if (isTelugu)
                                "ఇంకా సమీక్షలు లేవు. మొదటి సమీక్ష రాయండి!"
                            else
                                "No reviews yet. Be the first customer to review this product!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        HorizontalDivider(color = hairlineColor)
                        reviews.take(5).forEach { r ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val starInt = r.rating.toInt()
                                    Surface(
                                        color = if (starInt >= 4) SuccessGreen else if (starInt == 3) WarningAmber else ErrorRed,
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = "$starInt",
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp
                                            )
                                            Spacer(Modifier.width(2.dp))
                                            Icon(
                                                imageVector = Icons.Default.Star,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(10.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = when (starInt) {
                                            5 -> if (isTelugu) "అద్భుతం" else "Very Good"
                                            4 -> if (isTelugu) "బాగుంది" else "Good"
                                            3 -> if (isTelugu) "పరవాలేదు" else "Ok-Ok"
                                            2 -> if (isTelugu) "తక్కువ" else "Bad"
                                            else -> if (isTelugu) "బాగాలేదు" else "Very Bad"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    val dateSec = r.createdAt?.seconds ?: 0L
                                    if (dateSec > 0L) {
                                        val formatted = remember(dateSec) {
                                            runCatching {
                                                SimpleDateFormat("dd MMM, yyyy", Locale.getDefault()).format(Date(dateSec * 1000L))
                                            }.getOrDefault("")
                                        }
                                        if (formatted.isNotBlank()) {
                                            Text(
                                                text = "• $formatted",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = r.comment,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "~ ${r.userName.ifBlank { "Customer" }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                HorizontalDivider(color = hairlineColor, modifier = Modifier.padding(top = 6.dp))
                            }
                        }
                    }
                }
            }

            // 7. Delivery Info & 2-Column Trust Bar (STRICTLY NO "7-8 days return" badge!)
            item(key = "detail_delivery_and_trust") {
                Box(modifier = Modifier.fillMaxWidth().height(8.dp).background(sectionGapColor))
                Column(modifier = Modifier.fillMaxWidth().background(pageSurface)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocalShipping,
                                contentDescription = null,
                                tint = marketAccent,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = if (isTelugu) "డెలివరీ: $estimatedDeliveryDays" else "Delivery: $estimatedDeliveryDays",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = shortTown,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = onOpenOrders,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, marketAccent),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(
                                text = if (isTelugu) "ఆర్డర్లు" else "Orders",
                                color = marketAccent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    HorizontalDivider(thickness = 0.8.dp, color = hairlineColor)

                    // Trust Strip: ONLY Lowest Price + Cash on Delivery (NO 7-day Return!)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(marketStripBg.copy(alpha = 0.55f))
                            .padding(vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocalOffer,
                                contentDescription = null,
                                tint = SuccessGreen,
                                modifier = Modifier.size(26.dp)
                            )
                            Text(
                                text = if (isTelugu) "తక్కువ ధర" else "Lowest Price",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(36.dp)
                                .background(hairlineColor)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Payments,
                                contentDescription = null,
                                tint = SuccessGreen,
                                modifier = Modifier.size(26.dp)
                            )
                            Text(
                                text = if (isTelugu) "క్యాష్ ఆన్ డెలివరీ" else "Cash on Delivery",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    val cleanWaPhone = whatsappNumber.filter { it.isDigit() }
                    if (cleanWaPhone.length >= 10) {
                        OutlinedButton(
                            onClick = {
                                val msg = "Hello! I have a question about ${product.nameEn} (SKU: ${product.sku}, Price: ₹${product.sellingPrice.toInt()})."
                                val url = "https://wa.me/$cleanWaPhone?text=${java.net.URLEncoder.encode(msg, "UTF-8")}"
                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                .height(48.dp)
                                .testTag("detail_ask_whatsapp_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.askOnWhatsapp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // 8. PEOPLE ALSO VIEWED 2-Column Edge-to-Edge Product Grid
            if (similar.isNotEmpty()) {
                item(key = "people_also_viewed_header") {
                    Box(modifier = Modifier.fillMaxWidth().height(8.dp).background(sectionGapColor))
                    Text(
                        text = if (isTelugu) "మీకు నచ్చే ఇతర వస్తువులు" else "PEOPLE ALSO VIEWED",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(pageSurface)
                            .padding(horizontal = 14.dp, vertical = 14.dp)
                    )
                }
                val simRows = similar.chunked(2)
                items(simRows.size, key = { idx -> "sim_row_$idx" }) { rowIdx ->
                    val pair = simRows[rowIdx]
                    Row(modifier = Modifier.fillMaxWidth()) {
                        pair.forEach { p ->
                            ProductCard(
                                product = p,
                                isTelugu = isTelugu,
                                isWishlisted = p.id in wishlistIds,
                                onClick = { onProductClick(p.id) },
                                onToggleWishlist = { onToggleWishlist(p) },
                                onQuickAdd = { onAddToCart(p, 1, "", "", false) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}
