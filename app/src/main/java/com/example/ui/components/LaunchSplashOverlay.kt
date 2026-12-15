package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.util.AppLanguage
import com.example.ui.i18n.getStrings
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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
    val density = LocalDensity.current

    // Phase 1 (0..900ms): Center "B" stroke draws in & bounces like the Meesho "m" opening
    // Phase 2 (900..1450ms): "B" shrinks & glides smoothly up to header, wordmark + "Discover More" + card appear
    // Phase 3 (1450..5000ms): Cards slide horizontally one after another (side-to-side) until 5s finish
    val bDrawProgress = remember { Animatable(0f) }
    val bPopScale = remember { Animatable(0.84f) }
    val headerMoveProgress = remember { Animatable(0f) } // 0f = center splash B, 1f = docked at top
    val discoverAlpha = remember { Animatable(0f) }
    val carouselProgress = remember { Animatable(0f) }

    LaunchedEffect(durationMs) {
        val totalMs = durationMs.coerceAtLeast(2_500)
        val drawDuration = (totalMs * 0.13f).toInt().coerceIn(380, 680)
        val holdCenterDelay = (totalMs * 0.18f).toLong().coerceIn(550L, 920L)
        val dockDuration = (totalMs * 0.11f).toInt().coerceIn(360, 560)
        val carouselDuration = (totalMs - holdCenterDelay - 260L).toInt().coerceAtLeast(1_500)

        bDrawProgress.snapTo(0f)
        bPopScale.snapTo(0.84f)
        headerMoveProgress.snapTo(0f)
        discoverAlpha.snapTo(0f)
        carouselProgress.snapTo(0f)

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
            delay((dockDuration * 0.35f).toLong())
            discoverAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)
            )
        }

        delay((dockDuration * 0.45f).toLong())
        carouselProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = carouselDuration, easing = LinearEasing)
        )
        onFinished()
    }

    val activeCardIndex = remember(carouselProgress.value) {
        ((carouselProgress.value * splashSlideCards.size).toInt())
            .coerceIn(0, splashSlideCards.lastIndex)
    }

    val centerDropPx = with(density) { 148.dp.toPx() }
    val dockT = headerMoveProgress.value
    val logoScale = (1.82f - 0.82f * dockT) * bPopScale.value
    val logoTranslationY = centerDropPx * (1f - dockT)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF630056),
                        Color(0xFF5A004D),
                        Color(0xFF4C0041)
                    )
                )
            )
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

            // Center Brand Lockup + "Discover More" + Horizontal Sequential Sliding Cards
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Animated rounded golden-orange "B" emblem (starts large in screen center, then docks above title)
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            translationY = logoTranslationY
                            scaleX = logoScale
                            scaleY = logoScale
                        },
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedRoundedBLogo(
                        drawProgress = bDrawProgress.value,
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
                    modifier = Modifier
                        .alpha(discoverAlpha.value)
                        .graphicsLayer {
                            translationY = (1f - discoverAlpha.value) * 18f
                        }
                )

                Spacer(modifier = Modifier.height(42.dp))

                // Discover More + Horizontal Card Carousel revealed right after "B" docks
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(discoverAlpha.value)
                        .graphicsLayer {
                            val s = 0.94f + 0.06f * discoverAlpha.value
                            scaleX = s
                            scaleY = s
                            translationY = (1f - discoverAlpha.value) * 32f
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
                                        durationMillis = 360,
                                        easing = FastOutSlowInEasing
                                    ),
                                    initialOffsetX = { fullWidth -> fullWidth }
                                ) + fadeIn(tween(220))) togetherWith
                                    (slideOutHorizontally(
                                        animationSpec = tween(
                                            durationMillis = 360,
                                            easing = FastOutSlowInEasing
                                        ),
                                        targetOffsetX = { fullWidth -> -fullWidth }
                                    ) + fadeOut(tween(200)))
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
                                    visual = card.visual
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
                            val dotWidth by animateDpAsState(
                                targetValue = if (isSelected) 20.dp else 7.dp,
                                animationSpec = tween(240),
                                label = "dot_width_$idx"
                            )
                            Box(
                                modifier = Modifier
                                    .height(7.dp)
                                    .width(dotWidth)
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

            // Discreet bottom sync status + Skip pill (visible smoothly once Discover More reveals)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .alpha(0.35f + 0.65f * discoverAlpha.value),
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
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = Color(0xFFFFB74D)
                        )
                        Spacer(Modifier.width(8.dp))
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
    drawProgress: Float,
    modifier: Modifier = Modifier
) {
    val pathMeasure = remember { PathMeasure() }
    val segmentPath = remember { Path() }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeWidth = w * 0.175f

        // Smooth continuous rounded "B" inspired by the rounded double-arch emblem in the reference video
        val fullPath = Path().apply {
            // Vertical stem rising from bottom-left to top-left
            moveTo(w * 0.24f, h * 0.85f)
            lineTo(w * 0.24f, h * 0.15f)
            // Top rounded bowl
            lineTo(w * 0.50f, h * 0.15f)
            cubicTo(
                w * 0.78f, h * 0.15f,
                w * 0.78f, h * 0.49f,
                w * 0.50f, h * 0.49f
            )
            lineTo(w * 0.26f, h * 0.49f)
            // Bottom rounded bowl (slightly wider for balanced visual weight)
            lineTo(w * 0.53f, h * 0.49f)
            cubicTo(
                w * 0.83f, h * 0.49f,
                w * 0.83f, h * 0.85f,
                w * 0.53f, h * 0.85f
            )
            lineTo(w * 0.24f, h * 0.85f)
        }

        val brush = Brush.linearGradient(
            colors = listOf(Color(0xFFFFB703), Color(0xFFFF9100)),
            start = Offset(0f, 0f),
            end = Offset(w, h)
        )
        val stroke = Stroke(
            width = strokeWidth,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )

        val clamped = drawProgress.coerceIn(0f, 1f)
        if (clamped >= 0.995f) {
            drawPath(path = fullPath, brush = brush, style = stroke)
        } else if (clamped > 0.01f) {
            pathMeasure.setPath(fullPath, forceClosed = false)
            segmentPath.reset()
            pathMeasure.getSegment(
                startDistance = 0f,
                stopDistance = pathMeasure.length * clamped,
                destination = segmentPath,
                startWithMoveTo = true
            )
            drawPath(path = segmentPath, brush = brush, style = stroke)
        }
    }
}

@Composable
private fun DiscoverShowcaseCard(
    title: String,
    visual: SplashCardVisual
) {
    Box(
        modifier = Modifier
            .width(204.dp)
            .height(234.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = Color.Transparent,
            shadowElevation = 16.dp,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.85f)),
            modifier = Modifier
                .width(204.dp)
                .height(198.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFFFFFFFF),
                                Color(0xFFF6F8FE),
                                Color(0xFFEAEFF9)
                            )
                        )
                    ),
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
                    GlossyFlameIllustration(
                        modifier = Modifier.size(124.dp)
                    )
                }

                is SplashCardVisual.CategoryPhoto -> {
                    Surface(
                        shape = CircleShape,
                        color = Color.White,
                        shadowElevation = 10.dp,
                        modifier = Modifier.size(116.dp)
                    ) {
                        Image(
                            painter = painterResource(id = visual.imageRes),
                            contentDescription = title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(5.dp)
                                .clip(CircleShape)
                                .border(2.dp, Color(0xFFFFA726), CircleShape)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GlossyFlameIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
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
        drawPath(
            path = outerFlame,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFFF3D00), Color(0xFFFF6D00), Color(0xFFE62100)),
                startY = 0f,
                endY = h
            )
        )

        val midFlame = Path().apply {
            moveTo(w * 0.52f, h * 0.26f)
            cubicTo(w * 0.68f, h * 0.42f, w * 0.78f, h * 0.56f, w * 0.76f, h * 0.73f)
            cubicTo(w * 0.74f, h * 0.89f, w * 0.62f, h * 0.95f, w * 0.50f, h * 0.95f)
            cubicTo(w * 0.34f, h * 0.95f, w * 0.24f, h * 0.83f, w * 0.26f, h * 0.67f)
            cubicTo(w * 0.27f, h * 0.54f, w * 0.38f, h * 0.45f, w * 0.52f, h * 0.26f)
            close()
        }
        drawPath(
            path = midFlame,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFFF9100), Color(0xFFFF5722)),
                startY = h * 0.25f,
                endY = h * 0.95f
            )
        )

        val innerCore = Path().apply {
            moveTo(w * 0.53f, h * 0.45f)
            cubicTo(w * 0.64f, h * 0.58f, w * 0.70f, h * 0.69f, w * 0.67f, h * 0.82f)
            cubicTo(w * 0.64f, h * 0.91f, w * 0.56f, h * 0.94f, w * 0.49f, h * 0.94f)
            cubicTo(w * 0.39f, h * 0.94f, w * 0.33f, h * 0.85f, w * 0.35f, h * 0.73f)
            cubicTo(w * 0.37f, h * 0.62f, w * 0.45f, h * 0.56f, w * 0.53f, h * 0.45f)
            close()
        }
        drawPath(
            path = innerCore,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFFFEE58), Color(0xFFFFC107)),
                startY = h * 0.45f,
                endY = h * 0.94f
            )
        )

        drawCircle(
            color = Color.White.copy(alpha = 0.24f),
            radius = w * 0.055f,
            center = Offset(w * 0.31f, h * 0.58f)
        )
    }
}
