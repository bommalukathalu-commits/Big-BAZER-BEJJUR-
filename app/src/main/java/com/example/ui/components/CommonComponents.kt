package com.example.ui.components

import android.graphics.Bitmap
import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.annotation.OptIn
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.FaceRetouchingNatural
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Toys
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material.icons.filled.Weekend
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.example.R
import com.example.data.model.Category
import com.example.data.model.Product
import com.example.data.util.ImageProcessor
import com.example.data.util.VideoProcessor
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.MarketDiscountStartDark
import com.example.ui.theme.MarketDiscountStartLight
import com.example.ui.theme.MarketHairlineDark
import com.example.ui.theme.MarketHairlineLight
import com.example.ui.theme.SuccessGreen
import androidx.compose.ui.graphics.luminance
import com.google.firebase.firestore.FirebaseFirestore

val LocalAppImageLoader = compositionLocalOf<ImageLoader> {
    error("LocalAppImageLoader not provided")
}

val LocalAppFirestore = compositionLocalOf<FirebaseFirestore> {
    error("LocalAppFirestore not provided")
}

@Composable
fun CloudProductImage(
    imageUrl: String?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    decodeMaxPx: Int = 360
) {
    val context = LocalContext.current
    val imageLoader = LocalAppImageLoader.current
    val cleanUrl = imageUrl?.trim().orEmpty()
    if (cleanUrl.isBlank()) {
        Box(
            modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.ShoppingBag,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(32.dp)
            )
        }
    } else {
        var retryAttempt by remember(cleanUrl) { mutableIntStateOf(0) }
        var loadFailed by remember(cleanUrl) { mutableStateOf(false) }
        val request = remember(cleanUrl, retryAttempt, decodeMaxPx) {
            ImageRequest.Builder(context)
                .data(cleanUrl)
                .size(decodeMaxPx)
                .precision(Precision.INEXACT)
                .allowRgb565(true)
                .apply {
                    if (retryAttempt > 0) setParameter("retry", retryAttempt, memoryCacheKey = null)
                }
                .build()
        }
        Box(
            modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            AsyncImage(
                model = request,
                imageLoader = imageLoader,
                contentDescription = contentDescription,
                contentScale = contentScale,
                onSuccess = { if (loadFailed) loadFailed = false },
                onError = { if (!loadFailed) loadFailed = true },
                modifier = Modifier.fillMaxSize()
            )
            if (loadFailed) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable {
                            loadFailed = false
                            retryAttempt++
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.BrokenImage,
                        contentDescription = contentDescription,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    )
                }
            }
        }
    }
}

@Composable
fun ZoomableProductImageDialog(
    imageUrl: String,
    title: String,
    subtitle: String = "",
    onDismiss: () -> Unit
) {
    var scale by remember(imageUrl) { mutableFloatStateOf(1f) }
    var offsetX by remember(imageUrl) { mutableFloatStateOf(0f) }
    var offsetY by remember(imageUrl) { mutableFloatStateOf(0f) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = Color.Black.copy(alpha = 0.94f),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                CloudProductImage(
                    imageUrl = imageUrl,
                    contentDescription = title,
                    contentScale = ContentScale.Fit,
                    decodeMaxPx = 1400,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 72.dp, horizontal = 12.dp)
                        .graphicsLayer(
                            scaleX = scale,
                            scaleY = scale,
                            translationX = offsetX,
                            translationY = offsetY
                        )
                        .pointerInput(imageUrl) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val newScale = (scale * zoom).coerceIn(1f, 4f)
                                scale = newScale
                                if (newScale > 1f) {
                                    offsetX += pan.x
                                    offsetY += pan.y
                                } else {
                                    offsetX = 0f
                                    offsetY = 0f
                                }
                            }
                        }
                        .pointerInput(imageUrl) {
                            detectTapGestures(
                                onDoubleTap = {
                                    if (scale > 1.2f) {
                                        scale = 1f
                                        offsetX = 0f
                                        offsetY = 0f
                                    } else {
                                        scale = 2.5f
                                    }
                                }
                            )
                        }
                )

                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = title,
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (subtitle.isNotBlank()) {
                            Text(
                                text = subtitle,
                                color = Color.White.copy(alpha = 0.78f),
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Surface(
                        color = Color.White.copy(alpha = 0.16f),
                        shape = CircleShape
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("zoom_image_close_btn")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                        }
                    }
                }

                // Bottom Zoom Controls
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = Color.White.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    scale = (scale - 0.5f).coerceAtLeast(1f)
                                    if (scale <= 1f) {
                                        offsetX = 0f
                                        offsetY = 0f
                                    }
                                }
                            ) {
                                Icon(Icons.Default.ZoomOut, contentDescription = "Zoom out", tint = Color.White)
                            }
                            TextButton(
                                onClick = {
                                    scale = 1f
                                    offsetX = 0f
                                    offsetY = 0f
                                }
                            ) {
                                Text("${(scale * 100).toInt()}%", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                            IconButton(
                                onClick = { scale = (scale + 0.5f).coerceAtMost(4f) }
                            ) {
                                Icon(Icons.Default.ZoomIn, contentDescription = "Zoom in", tint = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
fun ProductVideoPlayer(
    videoUrl: String,
    loadingText: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val db = LocalAppFirestore.current
    var resolvedUri by remember(videoUrl) { mutableStateOf<Uri?>(null) }
    var isLoading by remember(videoUrl) { mutableStateOf(true) }
    var errorText by remember(videoUrl) { mutableStateOf<String?>(null) }
    var retryTick by remember(videoUrl) { mutableIntStateOf(0) }

    LaunchedEffect(videoUrl, retryTick) {
        isLoading = true
        errorText = null
        val res = VideoProcessor.resolveVideoPlayUri(context, db, videoUrl)
        res.fold(
            onSuccess = {
                resolvedUri = it
                isLoading = false
            },
            onFailure = { err ->
                errorText = err.localizedMessage ?: "Video unavailable"
                isLoading = false
            }
        )
    }

    Box(
        modifier = modifier.background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        val uri = resolvedUri
        when {
            isLoading -> {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.height(8.dp))
                    Text(loadingText, color = Color.White, style = MaterialTheme.typography.labelMedium)
                }
            }
            errorText != null || uri == null -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(16.dp)
                ) {
                    Icon(Icons.Default.Videocam, contentDescription = null, tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(32.dp))
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = errorText ?: "Video unavailable",
                        color = Color.White.copy(alpha = 0.85f),
                        style = MaterialTheme.typography.labelMedium
                    )
                    Spacer(Modifier.height(6.dp))
                    TextButton(onClick = { retryTick++ }) {
                        Icon(Icons.Default.Refresh, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Retry", color = Color.White)
                    }
                }
            }
            else -> {
                val exoPlayer = remember(uri) {
                    ExoPlayer.Builder(context).build().apply {
                        setMediaItem(MediaItem.fromUri(uri))
                        repeatMode = Player.REPEAT_MODE_ONE
                        prepare()
                        playWhenReady = true
                    }
                }
                DisposableEffect(exoPlayer) {
                    onDispose { exoPlayer.release() }
                }
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            player = exoPlayer
                            useController = true
                        }
                    },
                    update = { view ->
                        if (view.player !== exoPlayer) view.player = exoPlayer
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

fun categoryIconFor(iconKey: String): ImageVector = when (iconKey.lowercase()) {
    "toys" -> Icons.Default.Toys
    "gift" -> Icons.Default.CardGiftcard
    "diamond" -> Icons.Default.Diamond
    "watch" -> Icons.Default.Watch
    "child" -> Icons.Default.ChildCare
    "store" -> Icons.Default.Storefront
    "bottle" -> Icons.Default.LocalDrink
    "photo" -> Icons.Default.Photo
    "sparkles" -> Icons.Default.Star
    "home" -> Icons.Default.Home
    "bucket" -> Icons.Default.Inventory2
    "kitchen" -> Icons.Default.Kitchen
    "beauty" -> Icons.Default.FaceRetouchingNatural
    "school" -> Icons.Default.School
    "decor" -> Icons.Default.Weekend
    "cleaning" -> Icons.Default.CleaningServices
    else -> Icons.Default.Category
}

data class CategoryPhotoPreset(
    val iconKey: String,
    val label: String,
    @DrawableRes val drawableRes: Int
)

val categoryPhotoPresets: List<CategoryPhotoPreset> = listOf(
    CategoryPhotoPreset("toys", "Toys", R.drawable.img_cat_toys),
    CategoryPhotoPreset("gift", "Gifts", R.drawable.img_cat_gifts),
    CategoryPhotoPreset("diamond", "Ladies", R.drawable.img_cat_ladies),
    CategoryPhotoPreset("watch", "Men's", R.drawable.img_cat_mens),
    CategoryPhotoPreset("child", "Kids", R.drawable.img_cat_kids),
    CategoryPhotoPreset("sparkles", "Bangles", R.drawable.img_cat_bangles),
    CategoryPhotoPreset("beauty", "Beauty", R.drawable.img_cat_beauty),
    CategoryPhotoPreset("kitchen", "Kitchen", R.drawable.img_cat_kitchen),
    CategoryPhotoPreset("bottle", "Bottles", R.drawable.img_cat_bottles),
    CategoryPhotoPreset("bucket", "Plastic", R.drawable.img_cat_plastic),
    CategoryPhotoPreset("home", "Household", R.drawable.img_cat_household),
    CategoryPhotoPreset("decor", "Decor", R.drawable.img_cat_decor),
    CategoryPhotoPreset("photo", "Frames", R.drawable.img_cat_frames),
    CategoryPhotoPreset("school", "School", R.drawable.img_cat_school),
    CategoryPhotoPreset("electronics", "Electronics", R.drawable.img_cat_electronics),
    CategoryPhotoPreset("footwear", "Footwear", R.drawable.img_cat_footwear),
    CategoryPhotoPreset("clothing", "Clothing", R.drawable.img_cat_clothing),
    CategoryPhotoPreset("snacks", "Snacks", R.drawable.img_cat_snacks),
    CategoryPhotoPreset("store", "General", R.drawable.img_cat_general)
)

fun inferCategoryIconKey(nameEn: String, nameTe: String = ""): String {
    val text = "$nameEn $nameTe".lowercase().trim()
    if (text.isBlank()) return "store"
    return when {
        listOf("toy", "doll", "teddy", "puzzle", "car", "game", "play", "బొమ్మ", "ఆట").any { it in text } -> "toys"
        listOf("gift", "present", "hamper", "birthday", "anniversary", "surprise", "బహుమతి", "గిఫ్ట్").any { it in text } -> "gift"
        listOf("bangle", "bracelet", "kangan", "chudi", "గాజు").any { it in text } -> "sparkles"
        listOf("ladies", "women", "female", "girl", "earring", "jhumka", "necklace", "jewel", "handbag", "purse", "clip", "లేడీస్", "మహిళ", "నగలు").any { it in text } -> "diamond"
        listOf("mens", "men", "male", "boy", "watch", "wallet", "belt", "sunglass", "goggle", "మెన్స్", "పురుష", "వాచ్", "బెల్ట్").any { it in text } -> "watch"
        listOf("kid", "child", "baby", "infant", "diaper", "పిల్ల", "బేబీ", "కిడ్స్").any { it in text } -> "child"
        listOf("beauty", "cosmetic", "makeup", "lipstick", "cream", "lotion", "perfume", "soap", "shampoo", "powder", "face", "బ్యూటీ", "మేకప్", "క్రీమ్", "సబ్బు").any { it in text } -> "beauty"
        listOf("bottle", "flask", "thermos", "sipper", "jug", "water", "బాటిల్", "ఫ్లాస్క్", "నీళ్ల").any { it in text } -> "bottle"
        listOf("frame", "photo", "album", "portrait", "ఫోటో", "ఫ్రేమ్").any { it in text } -> "photo"
        listOf("kitchen", "cook", "cookware", "pan", "vessel", "steel", "tiffin", "utensil", "plate", "spoon", "mixer", "వంట", "కిచెన్", "గిన్నె", "టిఫిన్").any { it in text } -> "kitchen"
        listOf("plastic", "bucket", "mug", "tub", "basket", "container", "dabba", "organizer", "ప్లాస్టిక్", "బకెట్", "డబ్బా", "బాస్కెట్").any { it in text } -> "bucket"
        listOf("household", "clean", "mop", "broom", "detergent", "surf", "wash", "home care", "గృహ", "క్లీన్", "చీపురు").any { it in text } -> "home"
        listOf("decor", "decoration", "flower", "vase", "lamp", "diya", "pooja", "idol", "clock", "curtain", "అలంకరణ", "పూజ", "దీపం", "గడియారం").any { it in text } -> "decor"
        listOf("school", "book", "notebook", "pen", "pencil", "stationery", "bag", "geometry", "study", "స్కూల్", "పుస్తక", "పెన్", "బ్యాగ్").any { it in text } -> "school"
        listOf("electronic", "mobile", "phone", "charger", "earbud", "headphone", "speaker", "cable", "torch", "light", "bulb", "led", "fan", "మొబైల్", "ఎలక్ట్రానిక్", "చార్జర్", "లైట్").any { it in text } -> "electronics"
        listOf("shoe", "slipper", "sandal", "footwear", "chappal", "heel", "boot", "చెప్పు", "షూ", "సాండల్").any { it in text } -> "footwear"
        listOf("cloth", "saree", "kurti", "dress", "shirt", "pant", "tshirt", "t-shirt", "garment", "wear", "dupatta", "frock", "బట్ట", "చీర", "డ్రెస్", "షర్ట్").any { it in text } -> "clothing"
        listOf("snack", "sweet", "chocolate", "biscuit", "cake", "candy", "chip", "dry fruit", "namkeen", "grocery", "kirana", "స్వీట్", "చాక్లెట్", "బిస్కెట్", "కిరాణా", "తిండి").any { it in text } -> "snacks"
        else -> "store"
    }
}

@DrawableRes
fun categoryIllustrationRes(
    categoryId: String,
    iconKey: String,
    nameEn: String = "",
    nameTe: String = ""
): Int {
    val idLower = categoryId.lowercase()
    val keyLower = iconKey.lowercase()
    val inferred = if (keyLower == "category" || keyLower.isBlank() || keyLower == "store") {
        inferCategoryIconKey(nameEn, nameTe)
    } else {
        keyLower
    }
    return when {
        inferred == "toys" || idLower.contains("toy") -> R.drawable.img_cat_toys
        inferred == "gift" || idLower.contains("gift") -> R.drawable.img_cat_gifts
        inferred == "diamond" || idLower.contains("ladies") -> R.drawable.img_cat_ladies
        inferred == "watch" || idLower.contains("mens") -> R.drawable.img_cat_mens
        inferred == "child" || idLower.contains("kid") -> R.drawable.img_cat_kids
        inferred == "bottle" || idLower.contains("bottle") -> R.drawable.img_cat_bottles
        inferred == "photo" || idLower.contains("frame") -> R.drawable.img_cat_frames
        inferred == "sparkles" || idLower.contains("bangle") -> R.drawable.img_cat_bangles
        inferred == "home" || idLower.contains("household") -> R.drawable.img_cat_household
        inferred == "bucket" || idLower.contains("plastic") -> R.drawable.img_cat_plastic
        inferred == "kitchen" || idLower.contains("kitchen") -> R.drawable.img_cat_kitchen
        inferred == "beauty" || idLower.contains("beauty") -> R.drawable.img_cat_beauty
        inferred == "school" || idLower.contains("school") -> R.drawable.img_cat_school
        inferred == "decor" || idLower.contains("decor") -> R.drawable.img_cat_decor
        inferred == "electronics" || idLower.contains("electronic") -> R.drawable.img_cat_electronics
        inferred == "footwear" || idLower.contains("footwear") -> R.drawable.img_cat_footwear
        inferred == "clothing" || idLower.contains("cloth") -> R.drawable.img_cat_clothing
        inferred == "snacks" || idLower.contains("snack") -> R.drawable.img_cat_snacks
        inferred == "store" || idLower.contains("general") -> R.drawable.img_cat_general
        else -> {
            val byName = inferCategoryIconKey(nameEn, nameTe)
            if (byName != "store") categoryIllustrationRes(categoryId, byName, "", "")
            else R.drawable.img_cat_general
        }
    }
}

@Composable
fun CategoryAvatarImage(
    category: Category,
    modifier: Modifier = Modifier,
    shape: Shape = CircleShape
) {
    val customUrl = category.imageUrl.trim()
    if (customUrl.isNotBlank()) {
        CloudProductImage(
            imageUrl = customUrl,
            contentDescription = category.nameEn,
            contentScale = ContentScale.Crop,
            modifier = modifier.clip(shape)
        )
    } else {
        Image(
            painter = painterResource(
                id = categoryIllustrationRes(
                    categoryId = category.id,
                    iconKey = category.iconKey,
                    nameEn = category.nameEn,
                    nameTe = category.nameTe
                )
            ),
            contentDescription = category.nameEn,
            contentScale = ContentScale.Crop,
            modifier = modifier.clip(shape)
        )
    }
}

fun categoryAccentColor(categoryId: String, iconKey: String, nameEn: String = "", nameTe: String = ""): Color {
    val idLower = categoryId.lowercase()
    val keyLower = iconKey.lowercase()
    val effective = if (keyLower == "category" || keyLower.isBlank()) inferCategoryIconKey(nameEn, nameTe) else keyLower
    return when {
        effective == "toys" || idLower.contains("toy") -> Color(0xFFEF4444)
        effective == "gift" || idLower.contains("gift") -> Color(0xFFE11D48)
        effective == "diamond" || idLower.contains("ladies") -> Color(0xFFEC4899)
        effective == "watch" || idLower.contains("mens") -> Color(0xFF6366F1)
        effective == "child" || idLower.contains("kid") -> Color(0xFF0284C7)
        effective == "store" || idLower.contains("general") -> Color(0xFFEA580C)
        effective == "bottle" || idLower.contains("bottle") -> Color(0xFF0D9488)
        effective == "photo" || idLower.contains("frame") -> Color(0xFFB45309)
        effective == "sparkles" || idLower.contains("bangle") -> Color(0xFFD97706)
        effective == "home" || idLower.contains("household") -> Color(0xFF059669)
        effective == "bucket" || idLower.contains("plastic") -> Color(0xFF2563EB)
        effective == "kitchen" || idLower.contains("kitchen") -> Color(0xFFDC2626)
        effective == "beauty" || idLower.contains("beauty") -> Color(0xFFDB2777)
        effective == "school" || idLower.contains("school") -> Color(0xFF4F46E5)
        effective == "decor" || idLower.contains("decor") -> Color(0xFF16A34A)
        effective == "electronics" -> Color(0xFF0EA5E9)
        effective == "footwear" -> Color(0xFF9333EA)
        effective == "clothing" -> Color(0xFFC026D3)
        effective == "snacks" -> Color(0xFFD97706)
        else -> Color(0xFFF97316)
    }
}

private val ProductCardShape = RoundedCornerShape(0.dp)
private val VideoBadgeShape = RoundedCornerShape(8.dp)
private val AddBtnShape = RoundedCornerShape(8.dp)
private val DiscountStripShape = RoundedCornerShape(4.dp)
private val OverlayBadgeBg = Color.Black.copy(alpha = 0.72f)

@Composable
fun ProductCard(
    product: Product,
    isTelugu: Boolean,
    isWishlisted: Boolean,
    onClick: () -> Unit,
    onToggleWishlist: () -> Unit,
    onQuickAdd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val hairlineColor = if (isDark) MarketHairlineDark else MarketHairlineLight
    val discountStart = if (isDark) MarketDiscountStartDark else MarketDiscountStartLight
    val discount = remember(product.id, product.originalPrice, product.sellingPrice, product.discountPercent) {
        product.computedDiscountPercent()
    }
    val primaryImage = remember(product.id, product.imageUrls, product.imageIds) {
        product.primaryImageUrl()
    }
    val hasVideo = remember(product.id, product.videoUrl, product.videoId) {
        product.hasVideo()
    }
    val inStock = product.stock > 0 && product.isAvailable
    val displayTitle = remember(product.id, isTelugu, product.nameEn, product.nameTe) {
        product.localizedName(isTelugu)
    }

    Card(
        shape = ProductCardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(0.5.dp, hairlineColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag("product_card_${product.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.95f)
            ) {
                CloudProductImage(
                    imageUrl = primaryImage,
                    contentDescription = displayTitle,
                    decodeMaxPx = 360,
                    modifier = Modifier.fillMaxSize()
                )
                IconButton(
                    onClick = onToggleWishlist,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .testTag("wishlist_btn_${product.id}")
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.88f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isWishlisted) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Wishlist",
                            tint = if (isWishlisted) ErrorRed else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                if (hasVideo && inStock) {
                    Surface(
                        color = OverlayBadgeBg,
                        shape = VideoBadgeShape,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = "Video",
                                tint = Color.White,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(2.dp))
                            Text(
                                text = if (isTelugu) "వీడియో" else "Video",
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
                if (!inStock) {
                    Surface(
                        color = OverlayBadgeBg,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                    ) {
                        Text(
                            text = if (isTelugu) "స్టాక్ లేదు" else "Out of Stock",
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(vertical = 4.dp, horizontal = 8.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 9.dp, vertical = 8.dp)
            ) {
                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(5.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(DiscountStripShape)
                        .background(
                            Brush.horizontalGradient(
                                listOf(discountStart, Color.Transparent)
                            )
                        )
                        .padding(horizontal = 5.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = "₹${product.sellingPrice.toInt()}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                    if (product.originalPrice > product.sellingPrice) {
                        Text(
                            text = "₹${product.originalPrice.toInt()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textDecoration = TextDecoration.LineThrough,
                            maxLines = 1
                        )
                    }
                    if (discount > 0) {
                        Text(
                            text = if (isTelugu) "$discount% తగ్గింపు" else "$discount% off",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = SuccessGreen,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = product.categoryNameEn,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(end = 6.dp)
                    )
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(AddBtnShape)
                            .background(
                                if (inStock) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                            .clickable(enabled = inStock, onClick = onQuickAdd)
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                            .testTag("quick_add_${product.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isTelugu) "+ కార్ట్" else "+ Add",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (inStock)
                                MaterialTheme.colorScheme.onPrimaryContainer
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ProductCardShimmerPlaceholder(modifier: Modifier = Modifier) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val hairlineColor = if (isDark) MarketHairlineDark else MarketHairlineLight
    val transition = rememberInfiniteTransition(label = "card_shimmer")
    val shift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 800f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1050, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_shift"
    )
    val baseColor = MaterialTheme.colorScheme.surfaceVariant
    val highlightColor = MaterialTheme.colorScheme.surface
    val shimmerBrush = Brush.linearGradient(
        colors = listOf(baseColor, highlightColor, baseColor),
        start = Offset(shift - 300f, 0f),
        end = Offset(shift, 300f)
    )

    Card(
        shape = ProductCardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(0.5.dp, hairlineColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier.testTag("product_card_shimmer")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.95f)
                    .background(shimmerBrush)
            )
            Column(modifier = Modifier.padding(horizontal = 9.dp, vertical = 10.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.85f)
                        .height(12.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(shimmerBrush)
                )
                Spacer(Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.95f)
                        .height(22.dp)
                        .clip(DiscountStripShape)
                        .background(shimmerBrush)
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(64.dp)
                            .height(10.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(shimmerBrush)
                    )
                    Box(
                        modifier = Modifier
                            .width(50.dp)
                            .height(24.dp)
                            .clip(AddBtnShape)
                            .background(shimmerBrush)
                    )
                }
            }
        }
    }
}

@Composable
fun ImageCropEditorDialog(
    sourceBitmap: Bitmap,
    onDismiss: () -> Unit,
    onConfirmCropped: (Bitmap) -> Unit
) {
    var rotation by remember(sourceBitmap) { mutableFloatStateOf(0f) }
    var trimHorizontal by remember(sourceBitmap) { mutableFloatStateOf(0f) }
    var trimVertical by remember(sourceBitmap) { mutableFloatStateOf(0f) }
    var aspectPreset by remember(sourceBitmap) { mutableStateOf("FREE") }

    val previewBitmap = remember(sourceBitmap, rotation, trimHorizontal, trimVertical, aspectPreset) {
        val left = trimHorizontal.coerceIn(0f, 0.35f)
        val right = (1f - trimHorizontal).coerceIn(0.65f, 1f)
        val top = trimVertical.coerceIn(0f, 0.35f)
        val bottom = (1f - trimVertical).coerceIn(0.65f, 1f)
        val cropped = ImageProcessor.cropAndRotate(sourceBitmap, rotation, left, top, right, bottom)
        if (aspectPreset == "SQUARE") {
            val side = minOf(cropped.width, cropped.height)
            val x = (cropped.width - side) / 2
            val y = (cropped.height - side) / 2
            Bitmap.createBitmap(cropped, x, y, side, side)
        } else {
            cropped
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Crop & Edit Image") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Image(
                    bitmap = previewBitmap.asImageBitmap(),
                    contentDescription = "Crop preview",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = aspectPreset == "FREE",
                        onClick = { aspectPreset = "FREE" },
                        label = { Text("Original") }
                    )
                    FilterChip(
                        selected = aspectPreset == "SQUARE",
                        onClick = { aspectPreset = "SQUARE" },
                        label = { Text("1:1 Square") }
                    )
                    IconButton(onClick = { rotation = (rotation + 90f) % 360f }) {
                        Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = "Rotate 90°")
                    }
                }
                Text("Crop Width: ${((1f - trimHorizontal * 2) * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                Slider(value = trimHorizontal, onValueChange = { trimHorizontal = it }, valueRange = 0f..0.3f)
                Text("Crop Height: ${((1f - trimVertical * 2) * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                Slider(value = trimVertical, onValueChange = { trimVertical = it }, valueRange = 0f..0.3f)
                Text(
                    "Output: ${previewBitmap.width}x${previewBitmap.height}px (Compressed before Cloud Upload)",
                    style = MaterialTheme.typography.labelSmall,
                    color = SuccessGreen
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmCropped(previewBitmap) },
                modifier = Modifier.testTag("confirm_crop_btn")
            ) {
                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Use & Upload")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Cancel")
            }
        }
    )
}
