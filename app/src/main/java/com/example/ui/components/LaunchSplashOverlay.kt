package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.util.AppLanguage
import com.example.ui.i18n.getStrings
import com.example.ui.theme.EmeraldSecondary
import com.example.ui.theme.MarigoldDarkTertiary
import com.example.ui.theme.SaffronPrimary
import com.example.ui.theme.SuccessGreen
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin

private data class SplashShowcaseItem(
    val labelEn: String,
    val labelTe: String,
    @DrawableRes val imageRes: Int
)

private val splashShowcaseItems = listOf(
    SplashShowcaseItem("Toys", "బొమ్మలు", R.drawable.img_cat_toys),
    SplashShowcaseItem("Gifts", "గిఫ్ట్స్", R.drawable.img_cat_gifts),
    SplashShowcaseItem("Bangles", "గాజులు", R.drawable.img_cat_bangles),
    SplashShowcaseItem("Ladies", "లేడీస్", R.drawable.img_cat_ladies),
    SplashShowcaseItem("Kitchen", "వంటగది", R.drawable.img_cat_kitchen),
    SplashShowcaseItem("Beauty", "బ్యూటీ", R.drawable.img_cat_beauty),
    SplashShowcaseItem("School", "స్కూల్", R.drawable.img_cat_school),
    SplashShowcaseItem("Decor", "అలంకరణ", R.drawable.img_cat_decor)
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppLaunchAnimationOverlay(
    language: AppLanguage,
    productsLoaded: Boolean,
    productCount: Int,
    durationMs: Int = 10_000,
    onFinished: () -> Unit
) {
    val isTelugu = language == AppLanguage.TELUGU
    val strings = getStrings(language)

    val progress = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.35f) }
    var showTitle by remember { mutableStateOf(false) }
    var showTagline by remember { mutableStateOf(false) }
    var showCategories by remember { mutableStateOf(false) }

    val infiniteTransition = rememberInfiniteTransition(label = "splash_infinite")
    val orbitAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit"
    )
    val auraPulse by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.10f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aura"
    )
    val sparkleDrift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sparkle"
    )

    LaunchedEffect(Unit) {
        logoScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessLow
            )
        )
    }

    LaunchedEffect(Unit) {
        delay(180L)
        showTitle = true
        delay(260L)
        showTagline = true
        delay(280L)
        showCategories = true
    }

    LaunchedEffect(durationMs) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = durationMs, easing = LinearEasing)
        )
        onFinished()
    }

    val remainingSeconds = remember(progress.value, durationMs) {
        val remMs = ((1f - progress.value) * durationMs).coerceAtLeast(0f)
        ceil(remMs / 1000f).toInt().coerceAtLeast(1)
    }
    val activeHighlightIndex = ((progress.value * 10f).toInt()) % splashShowcaseItems.size

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFFFF3E6),
                        Color(0xFFFFE5CC),
                        Color(0xFFFFFBF6)
                    )
                )
            )
            .pointerInput(Unit) { detectTapGestures { } }
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Decorative festive background canvas (orbiting particles & soft rings)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height * 0.30f

            drawCircle(
                color = SaffronPrimary.copy(alpha = 0.08f),
                radius = 155.dp.toPx() * auraPulse,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = MarigoldDarkTertiary.copy(alpha = 0.14f),
                radius = 115.dp.toPx() * auraPulse,
                center = Offset(cx, cy),
                style = Stroke(width = 2.dp.toPx())
            )

            // Orbiting golden & emerald festive dots around logo
            val orbitRadius = 92.dp.toPx()
            val dotCount = 8
            for (i in 0 until dotCount) {
                val deg = orbitAngle + i * (360f / dotCount)
                val rad = deg * (PI / 180.0)
                val dx = cx + (orbitRadius * cos(rad)).toFloat()
                val dy = cy + (orbitRadius * sin(rad)).toFloat()
                val dotColor = when (i % 3) {
                    0 -> SaffronPrimary.copy(alpha = 0.72f)
                    1 -> EmeraldSecondary.copy(alpha = 0.72f)
                    else -> MarigoldDarkTertiary.copy(alpha = 0.85f)
                }
                drawCircle(
                    color = dotColor,
                    radius = (if (i % 2 == 0) 5.dp else 3.5.dp).toPx(),
                    center = Offset(dx, dy)
                )
            }

            // Floating ambient sparkles across upper & lower sky
            for (j in 0 until 10) {
                val fx = size.width * ((j * 0.17f + 0.08f) % 0.92f)
                val baseY = size.height * ((j * 0.23f + 0.06f) % 0.88f)
                val fy = baseY + sin(sparkleDrift + j * 0.9f) * 14.dp.toPx()
                drawCircle(
                    color = if (j % 2 == 0) SaffronPrimary.copy(alpha = 0.14f) else EmeraldSecondary.copy(alpha = 0.12f),
                    radius = (6 + (j % 4) * 3).dp.toPx(),
                    center = Offset(fx, fy)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .align(Alignment.Center)
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top badge
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, EmeraldSecondary.copy(alpha = 0.28f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.LocalOffer,
                        contentDescription = null,
                        tint = EmeraldSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (isTelugu) "బెజ్జూర్ ఫ్యామిలీ షాపింగ్ మాల్" else "Bejjur's Family Shopping Store",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            // Center emblem + brand + category showcase
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(120.dp)
                        .scale(logoScale.value)
                ) {
                    Surface(
                        color = SaffronPrimary,
                        shape = RoundedCornerShape(32.dp),
                        shadowElevation = 12.dp,
                        border = BorderStroke(3.dp, Color.White.copy(alpha = 0.9f)),
                        modifier = Modifier.size(96.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.background(
                                Brush.linearGradient(
                                    listOf(SaffronPrimary, Color(0xFFE65100))
                                )
                            )
                        ) {
                            Text(
                                text = "B",
                                color = Color.White,
                                fontSize = 52.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))

                AnimatedVisibility(
                    visible = showTitle,
                    enter = fadeIn(tween(450)) + slideInVertically(tween(450)) { it / 2 }
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (isTelugu) "బిగ్ బజార్ బెజ్జూర్" else "BIG BAZER BEJJUR",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = SaffronPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Bejjur • Komaram Bheem Asifabad",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = EmeraldSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                AnimatedVisibility(
                    visible = showTagline,
                    enter = fadeIn(tween(500)) + slideInVertically(tween(500)) { it / 2 }
                ) {
                    Text(
                        text = strings.tagline,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF4A372D),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }

                Spacer(Modifier.height(22.dp))

                AnimatedVisibility(
                    visible = showCategories,
                    enter = fadeIn(tween(500)) + slideInVertically(tween(500)) { it / 3 }
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        splashShowcaseItems.forEachIndexed { idx, item ->
                            val isActive = idx == activeHighlightIndex
                            val chipScale by animateFloatAsState(
                                targetValue = if (isActive) 1.09f else 0.96f,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                label = "cat_chip_scale_$idx"
                            )
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = if (isActive) SaffronPrimary else Color.White.copy(alpha = 0.92f),
                                shadowElevation = if (isActive) 6.dp else 1.dp,
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (isActive) SaffronPrimary else SaffronPrimary.copy(alpha = 0.22f)
                                ),
                                modifier = Modifier.scale(chipScale)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(start = 6.dp, end = 12.dp, top = 5.dp, bottom = 5.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = item.imageRes),
                                        contentDescription = item.labelEn,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .border(1.dp, Color.White, CircleShape)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (isTelugu) item.labelTe else item.labelEn,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isActive) Color.White else Color(0xFF3E2723)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom loading status + 10s countdown progress + Skip button
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, SaffronPrimary.copy(alpha = 0.16f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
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
                                        tint = SuccessGreen,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "$productCount ${strings.openingStoreReady}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = SuccessGreen
                                    )
                                } else {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = SaffronPrimary
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = strings.openingStoreSyncing,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF4A372D)
                                    )
                                }
                            }
                            Surface(
                                color = SaffronPrimary.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = "${remainingSeconds}s",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = SaffronPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        LinearProgressIndicator(
                            progress = { progress.value.coerceIn(0f, 1f) },
                            color = SaffronPrimary,
                            trackColor = SaffronPrimary.copy(alpha = 0.15f),
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                    }
                }

                FilledTonalButton(
                    onClick = onFinished,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = SaffronPrimary,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("splash_skip_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Storefront,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = strings.skipIntro,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
