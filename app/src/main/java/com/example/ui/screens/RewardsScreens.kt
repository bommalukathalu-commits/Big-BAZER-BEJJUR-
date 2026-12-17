package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.CustomerWallet
import com.example.data.model.ReferralRecord
import com.example.data.model.RewardSettings
import com.example.data.model.SpinGrant
import com.example.data.model.SpinSegmentConfig
import com.example.data.model.WalletTransaction
import com.example.data.util.AppLanguage
import com.example.ui.components.APP_SHARE_LINK
import com.example.ui.i18n.getStrings
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import kotlinx.coroutines.launch
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpinAndWinScreen(
    language: AppLanguage,
    rewardSettings: RewardSettings,
    spinGrants: List<SpinGrant>,
    walletBalance: Double,
    isBusy: Boolean,
    snackbarHostState: SnackbarHostState? = null,
    onSpinOrder: (String, (SpinGrant) -> Unit, (String) -> Unit) -> Unit,
    onOpenWallet: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = getStrings(language)
    val isTelugu = language == AppLanguage.TELUGU
    val scope = rememberCoroutineScope()

    val pendingSpins = remember(spinGrants) { spinGrants.filter { it.status == "PENDING" } }
    val pastSpins = remember(spinGrants) { spinGrants.filter { it.status == "SPUN" } }
    val activeSegments = remember(rewardSettings.spinSegments) {
        rewardSettings.spinSegments.filter { it.active }.ifEmpty { SpinSegmentConfig.defaults() }
    }

    val wheelRotation = remember { Animatable(0f) }
    var isAnimatingWheel by remember { mutableStateOf(false) }
    var wonGrantDialog by remember { mutableStateOf<SpinGrant?>(null) }

    val nextPendingSpin = pendingSpins.firstOrNull()

    Scaffold(
        snackbarHost = { if (snackbarHostState != null) SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(strings.spinAndWin, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("spin_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(20.dp),
                        onClick = onOpenWallet,
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .heightIn(min = 48.dp)
                            .testTag("spin_header_wallet_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.AccountBalanceWallet,
                                contentDescription = strings.walletBalanceTitle,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "₹${walletBalance.toInt()}",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Spins Remaining Banner
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (pendingSpins.isNotEmpty())
                            MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant
                    ),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_logo_spin_win),
                            contentDescription = strings.spinAndWin,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${strings.spinsRemaining}: ${pendingSpins.size}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = if (nextPendingSpin != null) {
                                    if (isTelugu) "ఆర్డర్ #${nextPendingSpin.orderNumber} (₹${nextPendingSpin.orderAmount.toInt()}) కోసం స్పిన్ సిద్ధంగా ఉంది"
                                    else "Ready to spin for Order #${nextPendingSpin.orderNumber} (₹${nextPendingSpin.orderAmount.toInt()})"
                                } else {
                                    strings.noSpinsAvailable
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (rewardSettings.minOrderAmountForSpin > 0.0) {
                                Text(
                                    text = if (isTelugu) "కనీస ఆర్డర్: ₹${rewardSettings.minOrderAmountForSpin.toInt()}"
                                    else "Min qualifying order: ₹${rewardSettings.minOrderAmountForSpin.toInt()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            if (!rewardSettings.spinEnabled) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = WarningAmber.copy(alpha = 0.16f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (isTelugu) "ప్రస్తుతం స్టోర్ అడ్మిన్ స్పిన్ & విన్ ని తాత్కాలికంగా ఆపారు."
                            else "Spin & Win is currently paused by the store admin.",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            // Colorful Spin Wheel
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = strings.spinAndWinSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(Modifier.height(14.dp))

                        Box(
                            modifier = Modifier.size(300.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            SpinWheelCanvas(
                                segments = activeSegments,
                                rotationDeg = wheelRotation.value,
                                isTelugu = isTelugu,
                                modifier = Modifier.fillMaxSize()
                            )
                            // Center Hub Badge
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(3.dp, MaterialTheme.colorScheme.primary),
                                shadowElevation = 6.dp,
                                modifier = Modifier.size(52.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "B",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(18.dp))

                        Button(
                            onClick = {
                                val ticket = nextPendingSpin ?: return@Button
                                if (isAnimatingWheel || isBusy) return@Button
                                isAnimatingWheel = true
                                onSpinOrder(
                                    ticket.orderId,
                                    { resultGrant ->
                                        scope.launch {
                                            val targetIdx = activeSegments.indexOfFirst {
                                                it.segmentId == resultGrant.segmentId ||
                                                    it.rewardAmount == resultGrant.rewardAmount
                                            }.coerceAtLeast(0)
                                            val sweep = 360f / activeSegments.size.coerceAtLeast(1)
                                            val desiredMod = ((360f - (targetIdx * sweep) % 360f) + 360f) % 360f
                                            val currentMod = ((wheelRotation.value % 360f) + 360f) % 360f
                                            val deltaMod = (desiredMod - currentMod + 360f) % 360f
                                            val jitter = (Random.nextFloat() - 0.5f) * (sweep * 0.42f)
                                            val targetRot = wheelRotation.value + (5f * 360f) + deltaMod + jitter

                                            wheelRotation.animateTo(
                                                targetValue = targetRot,
                                                animationSpec = tween(
                                                    durationMillis = 3400,
                                                    easing = FastOutSlowInEasing
                                                )
                                            )
                                            isAnimatingWheel = false
                                            wonGrantDialog = resultGrant
                                        }
                                    },
                                    {
                                        isAnimatingWheel = false
                                    }
                                )
                            },
                            enabled = rewardSettings.spinEnabled && nextPendingSpin != null && !isAnimatingWheel && !isBusy,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("spin_now_btn")
                        ) {
                            if (isAnimatingWheel || isBusy) {
                                CircularProgressIndicator(
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                            } else {
                                Icon(Icons.Default.Casino, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                            }
                            Text(
                                text = strings.spinNow,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Spin History
            if (pastSpins.isNotEmpty()) {
                item {
                    Text(
                        text = if (isTelugu) "స్పిన్ చరిత్ర (${pastSpins.size})" else "Spin History (${pastSpins.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(pastSpins, key = { it.id }) { spin ->
                    Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.CardGiftcard,
                                contentDescription = null,
                                tint = if (spin.rewardAmount > 0) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Order #${spin.orderNumber}", fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = spin.rewardLabel.ifBlank { "Try Again Next Time" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = formatTimestampShort(spin.spunAt?.seconds ?: spin.createdAt?.seconds),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = if (spin.rewardAmount > 0) "+₹${spin.rewardAmount.toInt()}" else "₹0",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (spin.rewardAmount > 0) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    val won = wonGrantDialog
    if (won != null) {
        AlertDialog(
            onDismissRequest = { wonGrantDialog = null },
            icon = {
                Icon(
                    imageVector = if (won.rewardAmount > 0) Icons.Default.Celebration else Icons.Default.Casino,
                    contentDescription = null,
                    tint = if (won.rewardAmount > 0) SuccessGreen else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(44.dp)
                )
            },
            title = {
                Text(
                    text = if (won.rewardAmount > 0) {
                        if (isTelugu) "అభినందనలు! మీరు ₹${won.rewardAmount.toInt()} గెలుచుకున్నారు!"
                        else "Congratulations! You Won ₹${won.rewardAmount.toInt()}!"
                    } else {
                        if (isTelugu) "మళ్ళీ ప్రయత్నించండి!"
                        else "Try Again Next Time!"
                    },
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Text(
                    text = if (won.rewardAmount > 0) {
                        if (isTelugu) "₹${won.rewardAmount.toInt()} మీ BIG BAZER వాలెట్‌లో జమ అయింది. తదుపరి ఆర్డర్‌లో ఉపయోగించుకోవచ్చు."
                        else "₹${won.rewardAmount.toInt()} has been credited to your BIG BAZER Wallet for your next order!"
                    } else {
                        if (isTelugu) "ఈసారి బహుమతి రాలేదు. తదుపరి డెలివరీ ఆర్డర్‌తో మరో ఉచిత స్పిన్ పొందండి!"
                        else "Better luck on your next completed order!"
                    },
                    textAlign = TextAlign.Center
                )
            },
            confirmButton = {
                Button(
                    onClick = { wonGrantDialog = null },
                    modifier = Modifier.testTag("spin_result_ok_btn")
                ) {
                    Text(if (isTelugu) "సరే" else "Awesome!")
                }
            }
        )
    }
}

@Composable
private fun SpinWheelCanvas(
    segments: List<SpinSegmentConfig>,
    rotationDeg: Float,
    isTelugu: Boolean,
    modifier: Modifier = Modifier
) {
    val fallbackPalette = listOf(
        Color(0xFF10B981),
        Color(0xFF3B82F6),
        Color(0xFF8B5CF6),
        Color(0xFFF59E0B),
        Color(0xFFEF4444),
        Color(0xFF64748B)
    )
    val primaryColor = MaterialTheme.colorScheme.primary
    val textPaint = remember {
        Paint().apply {
            color = android.graphics.Color.WHITE
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
            isFakeBoldText = true
        }
    }

    Canvas(modifier = modifier.padding(top = 12.dp)) {
        val outerDiameter = size.minDimension - 12f
        val radius = outerDiameter / 2f
        val center = Offset(size.width / 2f, size.height / 2f + 6f)
        val topLeft = Offset(center.x - radius, center.y - radius)
        val arcSize = Size(outerDiameter, outerDiameter)
        val count = segments.size.coerceAtLeast(1)
        val sweepAngle = 360f / count

        // Outer metallic gold rim
        drawCircle(
            color = Color(0xFFF59E0B),
            radius = radius + 6f,
            center = center
        )

        segments.forEachIndexed { index, seg ->
            val sliceColor = parseHexColorSafe(seg.colorHex, fallbackPalette[index % fallbackPalette.size])
            val startAngle = rotationDeg + (index * sweepAngle) - 90f - (sweepAngle / 2f)

            drawArc(
                color = sliceColor,
                startAngle = startAngle,
                sweepAngle = sweepAngle,
                useCenter = true,
                topLeft = topLeft,
                size = arcSize
            )
            drawArc(
                color = Color.White.copy(alpha = 0.8f),
                startAngle = startAngle,
                sweepAngle = sweepAngle,
                useCenter = true,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = 3f)
            )

            // Label placed along slice centerline
            val midAngleRad = Math.toRadians((startAngle + sweepAngle / 2f).toDouble())
            val labelDist = radius * 0.63f
            val lx = center.x + (cos(midAngleRad) * labelDist).toFloat()
            val ly = center.y + (sin(midAngleRad) * labelDist).toFloat()
            val shortText = if (seg.rewardAmount > 0) {
                "₹${seg.rewardAmount.toInt()}"
            } else {
                if (isTelugu) "మళ్ళీ" else "Try\nAgain"
            }

            textPaint.textSize = if (seg.rewardAmount > 0) radius * 0.145f else radius * 0.095f
            drawIntoCanvas { canvas ->
                val lines = shortText.split("\n")
                val lineHeight = textPaint.textSize * 1.1f
                val startY = ly - ((lines.size - 1) * lineHeight / 2f) + (textPaint.textSize * 0.35f)
                lines.forEachIndexed { lineIdx, line ->
                    canvas.nativeCanvas.drawText(line, lx, startY + lineIdx * lineHeight, textPaint)
                }
            }
        }

        // Top Pointer Triangle pointing downward into 12 o'clock slice
        val pointerPath = Path().apply {
            moveTo(center.x, center.y - radius + 16f)
            lineTo(center.x - 18f, center.y - radius - 14f)
            lineTo(center.x + 18f, center.y - radius - 14f)
            close()
        }
        drawPath(path = pointerPath, color = primaryColor)
        drawPath(path = pointerPath, color = Color.White, style = Stroke(width = 3f))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReferAndEarnScreen(
    language: AppLanguage,
    myReferralCode: String,
    rewardSettings: RewardSettings,
    myAppliedReferral: ReferralRecord?,
    myReferrals: List<ReferralRecord>,
    hasCompletedAnyOrder: Boolean,
    isBusy: Boolean,
    snackbarHostState: SnackbarHostState? = null,
    onApplyCode: (String, () -> Unit) -> Unit,
    onCopyCodeSuccess: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val strings = getStrings(language)
    val isTelugu = language == AppLanguage.TELUGU
    var friendCodeInput by remember { mutableStateOf("") }

    val successfulCount = remember(myReferrals) { myReferrals.count { it.status == "COMPLETED" } }
    val earnedTotal = remember(myReferrals) {
        myReferrals.filter { it.rewardCredited }.sumOf { it.referrerRewardAmount }
    }

    Scaffold(
        snackbarHost = { if (snackbarHostState != null) SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(strings.referAndEarn, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("refer_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Invite Card
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_logo_refer_earn),
                                contentDescription = strings.referAndEarn,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = strings.referAndEarn,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = if (isTelugu)
                                        "మీకు ₹${rewardSettings.referrerRewardAmount.toInt()} • స్నేహితుడికి ₹${rewardSettings.refereeRewardAmount.toInt()}"
                                    else
                                        "You get ₹${rewardSettings.referrerRewardAmount.toInt()} • Friend gets ₹${rewardSettings.refereeRewardAmount.toInt()}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Text(
                            text = if (isTelugu)
                                "మీ కోడ్‌తో కొత్త కస్టమర్ సైన్ ఇన్ అయి, వారి మొదటి అర్హత కలిగిన ఆర్డర్ డెలివరీ పూర్తయిన తర్వాత ఇద్దరి వాలెట్‌లో డబ్బులు జమ అవుతాయి."
                            else
                                "Share your code. When your friend applies it and completes their first qualifying delivered order, both wallets get rewarded automatically!",
                            style = MaterialTheme.typography.bodySmall
                        )

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(strings.myReferralCode, style = MaterialTheme.typography.labelSmall)
                                    Text(
                                        text = myReferralCode.ifBlank { "..." },
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.testTag("my_referral_code_text")
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        if (myReferralCode.isNotBlank()) {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            cm.setPrimaryClip(ClipData.newPlainText("Referral Code", myReferralCode))
                                            onCopyCodeSuccess("Referral code $myReferralCode copied!")
                                        }
                                    },
                                    enabled = myReferralCode.isNotBlank(),
                                    modifier = Modifier.testTag("copy_referral_code_btn")
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.copyCode)
                                }
                            }
                        }

                        Button(
                            onClick = {
                                if (myReferralCode.isBlank()) return@Button
                                val msg = if (isTelugu) {
                                    "🛍️ BIG BAZER BEJJUR లో షాపింగ్ చేయండి! నా రిఫరల్ కోడ్ *$myReferralCode* వాడి మీ మొదటి ఆర్డర్ పూర్తి చేస్తే మీకు ₹${rewardSettings.refereeRewardAmount.toInt()} వాలెట్ రివార్డ్ వస్తుంది! యాప్ డౌన్‌లోడ్: $APP_SHARE_LINK"
                                } else {
                                    "🛍️ Shop on BIG BAZER BEJJUR! Apply my referral code *$myReferralCode* before your first order and get ₹${rewardSettings.refereeRewardAmount.toInt()} Wallet Reward on delivery! Download app: $APP_SHARE_LINK"
                                }
                                val url = "https://wa.me/?text=${URLEncoder.encode(msg, "UTF-8")}"
                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                            },
                            enabled = myReferralCode.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("whatsapp_referral_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(strings.shareOnWhatsapp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Summary Stats
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    RewardStatCard(strings.friendsInvited, "${myReferrals.size}", Modifier.weight(1f))
                    RewardStatCard(strings.successfulReferrals, "$successfulCount", Modifier.weight(1f))
                    RewardStatCard(strings.totalRewardsEarned, "₹${earnedTotal.toInt()}", Modifier.weight(1f))
                }
            }

            // Apply Friend's Referral Code
            item {
                Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(strings.applyFriendCode, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        if (myAppliedReferral != null) {
                            val isDone = myAppliedReferral.status == "COMPLETED"
                            Surface(
                                color = if (isDone) SuccessGreen.copy(alpha = 0.14f) else MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = if (isTelugu)
                                            "కోడ్ వర్తింపజేయబడింది: ${myAppliedReferral.referrerCode} (${myAppliedReferral.referrerName})"
                                        else
                                            "Applied Code: ${myAppliedReferral.referrerCode} (${myAppliedReferral.referrerName})",
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (isDone) {
                                            if (isTelugu) "విజయవంతం! ₹${myAppliedReferral.refereeRewardAmount.toInt()} మీ వాలెట్‌లో జమ అయింది (ఆర్డర్ #${myAppliedReferral.qualifyingOrderNumber})"
                                            else "Reward Credited! +₹${myAppliedReferral.refereeRewardAmount.toInt()} from Order #${myAppliedReferral.qualifyingOrderNumber}"
                                        } else {
                                            if (isTelugu) "పెండింగ్ — మీ మొదటి ఆర్డర్ డెలివరీ అయిన తర్వాత ₹${rewardSettings.refereeRewardAmount.toInt()} వస్తుంది"
                                            else "Pending — Complete your first delivered order to unlock ₹${rewardSettings.refereeRewardAmount.toInt()}"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isDone) SuccessGreen else MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        } else if (hasCompletedAnyOrder) {
                            Text(
                                text = if (isTelugu) "రిఫరల్ కోడ్ మొదటి ఆర్డర్ పూర్తి చేయకముందే ఉపయోగించాలి."
                                else "Referral codes can only be applied before your first completed order.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = friendCodeInput,
                                    onValueChange = { friendCodeInput = it.uppercase() },
                                    label = { Text("BBBXXXXX") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("referral_code_input")
                                )
                                Button(
                                    onClick = {
                                        onApplyCode(friendCodeInput) { friendCodeInput = "" }
                                    },
                                    enabled = rewardSettings.referralEnabled && friendCodeInput.trim().length >= 5 && !isBusy,
                                    modifier = Modifier
                                        .height(52.dp)
                                        .testTag("apply_referral_code_btn")
                                ) {
                                    Text(strings.applyCodeBtn)
                                }
                            }
                        }
                    }
                }
            }

            // Invited Friends List
            item {
                Text(
                    text = if (isTelugu) "మీరు ఆహ్వానించిన స్నేహితులు (${myReferrals.size})"
                    else "Your Invited Friends (${myReferrals.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            if (myReferrals.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (isTelugu) "ఇంకా ఎవరూ జాయిన్ కాలేదు. WhatsApp ద్వారా కోడ్ పంపండి!"
                            else "No referrals yet. Share your code on WhatsApp to start earning ₹${rewardSettings.referrerRewardAmount.toInt()} per friend!",
                            modifier = Modifier.padding(16.dp),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            } else {
                items(myReferrals, key = { it.id }) { ref ->
                    Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ref.refereeName.ifBlank { "Friend" }, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = if (ref.status == "COMPLETED") {
                                        if (isTelugu) "పూర్తయింది • ఆర్డర్ #${ref.qualifyingOrderNumber}"
                                        else "Completed • Order #${ref.qualifyingOrderNumber}"
                                    } else {
                                        if (isTelugu) "మొదటి ఆర్డర్ కోసం వేచి ఉంది"
                                        else "Waiting for 1st delivered order"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (ref.rewardCredited) SuccessGreen.copy(alpha = 0.14f) else WarningAmber.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = if (ref.rewardCredited) "+₹${ref.referrerRewardAmount.toInt()}" else "PENDING",
                                    color = if (ref.rewardCredited) SuccessGreen else WarningAmber,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletScreen(
    language: AppLanguage,
    wallet: CustomerWallet,
    transactions: List<WalletTransaction>,
    pendingSpinsCount: Int,
    showSpinOption: Boolean = false,
    onOpenSpinAndWin: () -> Unit,
    onOpenReferAndEarn: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = getStrings(language)
    val isTelugu = language == AppLanguage.TELUGU

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.walletBalanceTitle, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("wallet_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Wallet Balance Card
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.primary,
                                        MaterialTheme.colorScheme.secondary
                                    )
                                )
                            )
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.AccountBalanceWallet,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = strings.availableBalance,
                                color = Color.White.copy(alpha = 0.9f),
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Text(
                            text = "₹${wallet.balance.toInt()}",
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            modifier = Modifier.testTag("wallet_available_balance_text")
                        )
                        Text(
                            text = if (isTelugu) "చెక్అవుట్‌లో 'వాలెట్ బ్యాలెన్స్ ఉపయోగించండి' ఎంచుకుని డబ్బులు ఆదా చేయండి."
                            else "Toggle 'Use Wallet Balance' during Checkout to pay less on your next order.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                }
            }

            // Spin vs Referral breakdown
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    RewardStatCard(strings.spinRewardsLabel, "₹${wallet.spinRewardsTotal.toInt()}", Modifier.weight(1f))
                    RewardStatCard(strings.referralRewardsLabel, "₹${wallet.referralRewardsTotal.toInt()}", Modifier.weight(1f))
                }
            }

            // Quick Earn Actions
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (showSpinOption) {
                        Button(
                            onClick = onOpenSpinAndWin,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("wallet_open_spin_btn")
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_logo_spin_win),
                                contentDescription = strings.spinAndWin,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (pendingSpinsCount > 0) "${strings.spinAndWin} ($pendingSpinsCount)"
                                else strings.spinAndWin,
                                maxLines = 1
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onOpenReferAndEarn,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("wallet_open_refer_btn")
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_logo_refer_earn),
                            contentDescription = strings.referAndEarn,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(strings.referAndEarn, maxLines = 1)
                    }
                }
            }

            // Ledger History
            item {
                Text(
                    text = "${strings.walletHistory} (${transactions.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            if (transactions.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (isTelugu) "ఇంకా వాలెట్ లావాదేవీలు లేవు. స్పిన్ & విన్ లేదా రిఫర్ & ఎర్న్ ద్వారా సంపాదించండి!"
                            else "No wallet transactions yet. Earn rewards from Spin & Win or Refer & Earn!",
                            modifier = Modifier.padding(16.dp),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            } else {
                items(transactions, key = { it.id.ifBlank { it.transactionId } }) { txn ->
                    val isCredit = txn.direction == "CREDIT"
                    Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = (if (isCredit) SuccessGreen else ErrorRed).copy(alpha = 0.14f),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isCredit) Icons.Default.ArrowDownward else Icons.Default.ArrowUpward,
                                        contentDescription = txn.direction,
                                        tint = if (isCredit) SuccessGreen else ErrorRed,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isTelugu) txn.descriptionTe.ifBlank { txn.descriptionEn } else txn.descriptionEn,
                                    fontWeight = FontWeight.SemiBold,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = "${formatTimestampShort(txn.createdAt?.seconds)} • Bal ₹${txn.balanceAfter.toInt()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "${if (isCredit) "+" else "-"}₹${txn.amount.toInt()}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isCredit) SuccessGreen else ErrorRed
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RewardStatCard(title: String, value: String, modifier: Modifier = Modifier) {
    Card(shape = RoundedCornerShape(14.dp), modifier = modifier) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        }
    }
}

private fun parseHexColorSafe(hex: String, fallback: Color): Color = runCatching {
    Color(android.graphics.Color.parseColor(hex))
}.getOrDefault(fallback)

internal fun formatTimestampShort(epochSeconds: Long?): String {
    if (epochSeconds == null || epochSeconds <= 0L) return "Just now"
    return runCatching {
        SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(epochSeconds * 1000L))
    }.getOrDefault("Recent")
}
