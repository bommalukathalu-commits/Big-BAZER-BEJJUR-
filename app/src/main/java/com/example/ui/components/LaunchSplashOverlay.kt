package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.util.AppLanguage
import com.example.ui.i18n.getStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private sealed class SplashCardVisual {
    data object TrendingFlame : SplashCardVisual()
    data class CategoryPhoto(@DrawableRes val imageRes: Int) : SplashCardVisual()
}

private data class SplashSlideCard(
    val titleEn: String,
    val titleTe: String,
    val visual: SplashCardVisual
)

private val splashSlideCards = listOf(
    SplashSlideCard("Trending", "ట్రెండింగ్", SplashCardVisual.TrendingFlame),
    SplashSlideCard("Toys", "బొమ్మలు", SplashCardVisual.CategoryPhoto(R.drawable.img_cat_toys)),
    SplashSlideCard("Gifts", "గిఫ్ట్స్", SplashCardVisual.CategoryPhoto(R.drawable.img_cat_gifts)),
    SplashSlideCard("Bangles", "గాజులు", SplashCardVisual.CategoryPhoto(R.drawable.img_cat_bangles))
)

@Composable
fun AppLaunchAnimationOverlay(
    language: AppLanguage,
    productsLoaded: Boolean,
    productCount: Int,
    durationMs: Int = 5_000,
    onFinished: () -> Unit
) {
    val isTelugu = language == AppLanguage.TELUGU
    val strings = getStrings(language)
    val context = LocalContext.current
    val density = LocalDensity.current

    // Animation drivers — NEVER read `.value` in Composable scope; read ONLY inside draw/graphicsLayer lambdas
    val bDrawProgress = remember { Animatable(0f) }
    val bPopScale = remember { Animatable(0.84f) }
    val headerMoveProgress = remember { Animatable(0f) } // 0f = screen center, 1f = docked top
    val discoverAlpha = remember { Animatable(0f) }

    // Discrete card index (re-renders only 4 times total across 5 seconds)
    var activeCardIndex by remember { mutableIntStateOf(0) }

    // Pre-decode small downsampled category bitmaps off the main thread during initial B intro
    var predecodedImages by remember { mutableStateOf<Map<Int, ImageBitmap>>(emptyMap()) }
    LaunchedEffect(Unit) {
        val decoded = withContext(Dispatchers.IO) {
            val ids = listOf(
                R.drawable.img_cat_toys,
                R.drawable.img_cat_gifts,
                R.drawable.img_cat_bangles
            )
            buildMap {
                ids.forEach { resId ->
                    runCatching {
                        val optsBounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        BitmapFactory.decodeResource(context.resources, resId, optsBounds)
                        var sample = 1
                        val targetPx = 280
                        while (optsBounds.outWidth / (sample * 2) >= targetPx &&
                            optsBounds.outHeight / (sample * 2) >= targetPx
                        ) {
                            sample *= 2
                        }
                        val decodeOpts = BitmapFactory.Options().apply {
                            inSampleSize = sample
                            inPreferredConfig = Bitmap.Config.RGB_565
                        }
                        BitmapFactory.decodeResource(context.resources, resId, decodeOpts)
                            ?.asImageBitmap()
                            ?.let { put(resId, it) }
                    }
                }
            }
        }
        predecodedImages = decoded
    }

    LaunchedEffect(durationMs) {
        val totalMs = durationMs.coerceAtLeast(2_500)
        val drawDuration = (totalMs * 0.12f).toInt().coerceIn(360, 620)
        val holdCenterDelay = (totalMs * 0.17f).toLong().coerceIn(500L, 860L)
        val dockDuration = (totalMs * 0.10f).toInt().coerceIn(320, 480)
        val carouselMs = (totalMs - holdCenterDelay - (dockDuration * 0.4f).toLong()).coerceAtLeast(1_600L)
        val perCardMs = (carouselMs / splashSlideCards.size).coerceAtLeast(450L)

        bDrawProgress.snapTo(0f)
        bPopScale.snapTo(0.84f)
        headerMoveProgress.snapTo(0f)
        discoverAlpha.snapTo(0f)
        activeCardIndex = 0

        launch {
            bDrawProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = drawDuration, easing = FastOutSlowInEasing)
            )
        }
        launch {
            bPopScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }

        delay(holdCenterDelay)

        launch {
            headerMoveProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = dockDuration, easing = FastOutSlowInEasing)
            )
        }
        launch {
            delay((dockDuration * 0.30f).toLong())
            discoverAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
            )
        }

        delay((dockDuration * 0.40f).toLong())
        for (idx in 1 until splashSlideCards.size) {
            delay(perCardMs)
            activeCardIndex = idx
        }
        delay(perCardMs)
        onFinished()
    }

    val centerDropPx = remember(density) { with(density) { 148.dp.toPx() } }

    val backdropBrush = remember {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF630056),
                Color(0xFF5A004D),
                Color(0xFF4C0041)
            )
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backdropBrush)
            .pointerInput(Unit) { detectTapGestures { } }
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .align(Alignment.Center)
                .padding(vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Animated rounded golden-orange "B" (GPU-only graphicsLayer + cached Canvas path)
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            val dockT = headerMoveProgress.value
                            val s = (1.82f - 0.82f * dockT) * bPopScale.value
                            translationY = centerDropPx * (1f - dockT)
                            scaleX = s
                            scaleY = s
                        },
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedRoundedBLogo(
                        progressProvider = { bDrawProgress.value },
                        modifier = Modifier.size(64.dp)
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = if (isTelugu) "బిగ్ బజార్ బెజ్జూర్" else "big bazer bejjur",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.3.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.graphicsLayer {
                        val a = discoverAlpha.value
                        alpha = a
                        translationY = (1f - a) * 18f
                    }
                )

                Spacer(modifier = Modifier.height(42.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            val a = discoverAlpha.value
                            val s = 0.95f + 0.05f * a
                            alpha = a
                            scaleX = s
                            scaleY = s
                            translationY = (1f - a) * 28f
                        },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (isTelugu) "మరిన్ని చూడండి" else "Discover More",
                        color = Color.White,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.2.sp,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(244.dp)
                            .clipToBounds(),
                        contentAlignment = Alignment.Center
                    ) {
                        AnimatedContent(
                            targetState = activeCardIndex,
                            transitionSpec = {
                                (slideInHorizontally(
                                    animationSpec = tween(
                                        durationMillis = 320,
                                        easing = FastOutSlowInEasing
                                    ),
                                    initialOffsetX = { fullWidth -> fullWidth }
                                ) + fadeIn(tween(180))) togetherWith
                                    (slideOutHorizontally(
                                        animationSpec = tween(
                                            durationMillis = 320,
                                            easing = FastOutSlowInEasing
                                        ),
                                        targetOffsetX = { fullWidth -> -fullWidth }
                                    ) + fadeOut(tween(160)))
                            },
                            label = "discover_more_card_carousel"
                        ) { index ->
                            val card = splashSlideCards[index]
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(244.dp),
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                DiscoverShowcaseCard(
                                    title = if (isTelugu) card.titleTe else card.titleEn,
                                    visual = card.visual,
                                    predecodedImages = predecodedImages
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        splashSlideCards.indices.forEach { idx ->
                            val isSelected = idx == activeCardIndex
                            Box(
                                modifier = Modifier
                                    .height(7.dp)
                                    .width(if (isSelected) 20.dp else 7.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelected) Color(0xFFFFA726)
                                        else Color.White.copy(alpha = 0.34f)
                                    )
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .graphicsLayer {
                        alpha = 0.35f + 0.65f * discoverAlpha.value
                    },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    if (productsLoaded && productCount > 0) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF81C784),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "$productCount ${strings.openingStoreReady}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.ShoppingBag,
                            contentDescription = null,
                            tint = Color(0xFFFFB74D),
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = strings.openingStoreSyncing,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.80f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(Modifier.width(12.dp))

                FilledTonalButton(
                    onClick = onFinished,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = Color.White.copy(alpha = 0.16f),
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("splash_skip_btn")
                ) {
                    Text(
                        text = strings.skipIntro,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AnimatedRoundedBLogo(
    progressProvider: () -> Float,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.drawWithCache {
            val w = size.width
            val h = size.height
            val fullPath = Path().apply {
                moveTo(w * 0.24f, h * 0.85f)
                lineTo(w * 0.24f, h * 0.15f)
                lineTo(w * 0.50f, h * 0.15f)
                cubicTo(w * 0.78f, h * 0.15f, w * 0.78f, h * 0.49f, w * 0.50f, h * 0.49f)
                lineTo(w * 0.26f, h * 0.49f)
                lineTo(w * 0.53f, h * 0.49f)
                cubicTo(w * 0.83f, h * 0.49f, w * 0.83f, h * 0.85f, w * 0.53f, h * 0.85f)
                lineTo(w * 0.24f, h * 0.85f)
            }
            val pathMeasure = PathMeasure().apply { setPath(fullPath, forceClosed = false) }
            val totalLength = pathMeasure.length
            val segmentPath = Path()
            val brush = Brush.linearGradient(
                colors = listOf(Color(0xFFFFB703), Color(0xFFFF9100)),
                start = Offset.Zero,
                end = Offset(w, h)
            )
            val stroke = Stroke(
                width = w * 0.175f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )

            onDrawBehind {
                val clamped = progressProvider().coerceIn(0f, 1f)
                if (clamped >= 0.995f) {
                    drawPath(path = fullPath, brush = brush, style = stroke)
                } else if (clamped > 0.01f) {
                    segmentPath.reset()
                    pathMeasure.getSegment(
                        startDistance = 0f,
                        stopDistance = totalLength * clamped,
                        destination = segmentPath,
                        startWithMoveTo = true
                    )
                    drawPath(path = segmentPath, brush = brush, style = stroke)
                }
            }
        }
    )
}

@Composable
private fun DiscoverShowcaseCard(
    title: String,
    visual: SplashCardVisual,
    predecodedImages: Map<Int, ImageBitmap>
) {
    val cardGradient = remember {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFFFFFFFF),
                Color(0xFFF6F8FE),
                Color(0xFFE7ECF8)
            )
        )
    }

    Box(
        modifier = Modifier
            .width(204.dp)
            .height(234.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        // Avoid shadowElevation on sliding cards so RenderNode translates cleanly at 60/120fps
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = Color.Transparent,
            shadowElevation = 0.dp,
            border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.90f)),
            modifier = Modifier
                .width(204.dp)
                .height(198.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(cardGradient),
                contentAlignment = Alignment.BottomCenter
            ) {
                Text(
                    text = title,
                    color = Color(0xFF2B2B2B),
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 22.dp)
                )
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = 2.dp),
            contentAlignment = Alignment.Center
        ) {
            when (visual) {
                SplashCardVisual.TrendingFlame -> {
                    GlossyFlameIllustration(modifier = Modifier.size(124.dp))
                }

                is SplashCardVisual.CategoryPhoto -> {
                    val bitmap = predecodedImages[visual.imageRes]
                    Box(
                        modifier = Modifier
                            .size(116.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .padding(5.dp)
                            .clip(CircleShape)
                            .border(2.dp, Color(0xFFFFA726), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (bitmap != null) {
                            Image(
                                bitmap = bitmap,
                                contentDescription = title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.ShoppingBag,
                                contentDescription = title,
                                tint = Color(0xFFFF9100),
                                modifier = Modifier.size(44.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlossyFlameIllustration(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.drawWithCache {
            val w = size.width
            val h = size.height

            val outerFlame = Path().apply {
                moveTo(w * 0.48f, h * 0.04f)
                cubicTo(w * 0.64f, h * 0.22f, w * 0.87f, h * 0.42f, w * 0.85f, h * 0.68f)
                cubicTo(w * 0.83f, h * 0.88f, w * 0.67f, h * 0.96f, w * 0.50f, h * 0.96f)
                cubicTo(w * 0.28f, h * 0.96f, w * 0.14f, h * 0.82f, w * 0.15f, h * 0.62f)
                cubicTo(w * 0.16f, h * 0.45f, w * 0.27f, h * 0.34f, w * 0.32f, h * 0.25f)
                cubicTo(w * 0.33f, h * 0.34f, w * 0.37f, h * 0.39f, w * 0.40f, h * 0.35f)
                cubicTo(w * 0.44f, h * 0.25f, w * 0.43f, h * 0.13f, w * 0.48f, h * 0.04f)
                close()
            }
            val outerBrush = Brush.verticalGradient(
                colors = listOf(Color(0xFFFF3D00), Color(0xFFFF6D00), Color(0xFFE62100)),
                startY = 0f,
                endY = h
            )

            val midFlame = Path().apply {
                moveTo(w * 0.52f, h * 0.26f)
                cubicTo(w * 0.68f, h * 0.42f, w * 0.78f, h * 0.56f, w * 0.76f, h * 0.73f)
                cubicTo(w * 0.74f, h * 0.89f, w * 0.62f, h * 0.95f, w * 0.50f, h * 0.95f)
                cubicTo(w * 0.34f, h * 0.95f, w * 0.24f, h * 0.83f, w * 0.26f, h * 0.67f)
                cubicTo(w * 0.27f, h * 0.54f, w * 0.38f, h * 0.45f, w * 0.52f, h * 0.26f)
                close()
            }
            val midBrush = Brush.verticalGradient(
                colors = listOf(Color(0xFFFF9100), Color(0xFFFF5722)),
                startY = h * 0.25f,
                endY = h * 0.95f
            )

            val innerCore = Path().apply {
                moveTo(w * 0.53f, h * 0.45f)
                cubicTo(w * 0.64f, h * 0.58f, w * 0.70f, h * 0.69f, w * 0.67f, h * 0.82f)
                cubicTo(w * 0.64f, h * 0.91f, w * 0.56f, h * 0.94f, w * 0.49f, h * 0.94f)
                cubicTo(w * 0.39f, h * 0.94f, w * 0.33f, h * 0.85f, w * 0.35f, h * 0.73f)
                cubicTo(w * 0.37f, h * 0.62f, w * 0.45f, h * 0.56f, w * 0.53f, h * 0.45f)
                close()
            }
            val innerBrush = Brush.verticalGradient(
                colors = listOf(Color(0xFFFFEE58), Color(0xFFFFC107)),
                startY = h * 0.45f,
                endY = h * 0.94f
            )
            val highlightCenter = Offset(w * 0.31f, h * 0.58f)
            val highlightRadius = w * 0.055f

            onDrawBehind {
                drawPath(path = outerFlame, brush = outerBrush)
                drawPath(path = midFlame, brush = midBrush)
                drawPath(path = innerCore, brush = innerBrush)
                drawCircle(
                    color = Color.White.copy(alpha = 0.24f),
                    radius = highlightRadius,
                    center = highlightCenter
                )
            }
        }
    )
}
