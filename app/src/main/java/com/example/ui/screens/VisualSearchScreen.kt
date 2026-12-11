package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items as lazyRowItems
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.Product
import com.example.data.model.ShopSettings
import com.example.data.model.WishlistItem
import com.example.data.util.AppLanguage
import com.example.data.util.ImageProcessor
import com.example.data.util.VisualMatchStatus
import com.example.ui.components.ProductCard
import com.example.ui.i18n.getStrings
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.SuccessGreen
import com.example.ui.viewmodel.VisualSearchUiState
import kotlinx.coroutines.launch
import java.io.File

private const val TAG = "VisualSearchScreen"

@Composable
fun VisualSearchScreen(
    language: AppLanguage,
    uiState: VisualSearchUiState,
    wishlist: List<WishlistItem>,
    shopSettings: ShopSettings,
    onAnalyzePhoto: (Bitmap) -> Unit,
    onRetakePhoto: () -> Unit,
    onProductClick: (String) -> Unit,
    onToggleWishlist: (Product) -> Unit,
    onQuickAdd: (Product) -> Unit,
    onSearchKeywordClick: (String) -> Unit,
    onBrowseStore: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isTelugu = language == AppLanguage.TELUGU

    val galleryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val bmp = ImageProcessor.decodeForPreview(context, uri, maxPreviewPx = 1000)
                if (bmp != null) {
                    onAnalyzePhoto(bmp)
                }
            }
        }
    }

    val openGallery = {
        galleryPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    when (uiState) {
        is VisualSearchUiState.Idle -> {
            CameraScannerView(
                isTelugu = isTelugu,
                onCaptureBitmap = onAnalyzePhoto,
                onOpenGallery = openGallery,
                onBack = onBack
            )
        }
        is VisualSearchUiState.Analyzing -> {
            AnalyzingProductView(
                isTelugu = isTelugu,
                previewBitmap = uiState.previewBitmap,
                onCancel = onRetakePhoto,
                onBack = onBack
            )
        }
        is VisualSearchUiState.Error -> {
            VisualSearchErrorView(
                isTelugu = isTelugu,
                previewBitmap = uiState.previewBitmap,
                errorMessage = uiState.message,
                onRetry = {
                    uiState.previewBitmap?.let(onAnalyzePhoto) ?: onRetakePhoto()
                },
                onRetake = onRetakePhoto,
                onOpenGallery = openGallery,
                onBack = onBack
            )
        }
        is VisualSearchUiState.Result -> {
            VisualSearchResultsView(
                language = language,
                resultState = uiState,
                wishlist = wishlist,
                shopSettings = shopSettings,
                onRetake = onRetakePhoto,
                onOpenGallery = openGallery,
                onProductClick = onProductClick,
                onToggleWishlist = onToggleWishlist,
                onQuickAdd = onQuickAdd,
                onSearchKeywordClick = onSearchKeywordClick,
                onBrowseStore = onBrowseStore,
                onBack = onBack
            )
        }
    }
}

@Composable
private fun CameraScannerView(
    isTelugu: Boolean,
    onCaptureBitmap: (Bitmap) -> Unit,
    onOpenGallery: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionRequestedOnce by remember { mutableStateOf(false) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission && !permissionRequestedOnce) {
            permissionRequestedOnce = true
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    var useFrontCamera by remember { mutableStateOf(false) }
    var torchEnabled by remember { mutableStateOf(false) }
    var isCapturing by remember { mutableStateOf(false) }
    var cameraError by remember { mutableStateOf<String?>(null) }

    var previewView by remember { mutableStateOf<PreviewView?>(null) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var cameraProviderRef by remember { mutableStateOf<ProcessCameraProvider?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { cameraProviderRef?.unbindAll() }
        }
    }

    LaunchedEffect(hasCameraPermission, previewView, useFrontCamera) {
        val pv = previewView
        if (!hasCameraPermission || pv == null) return@LaunchedEffect
        cameraError = null
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            try {
                val provider = providerFuture.get()
                cameraProviderRef = provider
                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(pv.surfaceProvider)
                }
                val rotation = pv.display?.rotation ?: android.view.Surface.ROTATION_0
                val capture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .setTargetRotation(rotation)
                    .build()
                val selector = if (useFrontCamera && provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }
                provider.unbindAll()
                val camera = provider.bindToLifecycle(lifecycleOwner, selector, preview, capture)
                boundCamera = camera
                imageCapture = capture
                torchEnabled = false
            } catch (e: Exception) {
                Log.e(TAG, "Failed to bind CameraX use cases", e)
                cameraError = e.localizedMessage ?: "Camera unavailable on this device"
            }
        }, ContextCompat.getMainExecutor(context))
    }

    val hasFlash = boundCamera?.cameraInfo?.hasFlashUnit() == true

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (hasCameraPermission && cameraError == null) {
            AndroidView(
                factory = { ctx ->
                    PreviewView(ctx).apply {
                        implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                    }.also { pv -> previewView = pv }
                },
                modifier = Modifier.fillMaxSize()
            )

            // Scanner reticle corners
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 44.dp, vertical = 150.dp)
            ) {
                val cornerLen = 36.dp.toPx()
                val strokeW = 3.5.dp.toPx()
                val reticleColor = Color.White.copy(alpha = 0.92f)
                // Top-left
                drawLine(reticleColor, Offset(0f, 0f), Offset(cornerLen, 0f), strokeW, StrokeCap.Round)
                drawLine(reticleColor, Offset(0f, 0f), Offset(0f, cornerLen), strokeW, StrokeCap.Round)
                // Top-right
                drawLine(reticleColor, Offset(size.width, 0f), Offset(size.width - cornerLen, 0f), strokeW, StrokeCap.Round)
                drawLine(reticleColor, Offset(size.width, 0f), Offset(size.width, cornerLen), strokeW, StrokeCap.Round)
                // Bottom-left
                drawLine(reticleColor, Offset(0f, size.height), Offset(cornerLen, size.height), strokeW, StrokeCap.Round)
                drawLine(reticleColor, Offset(0f, size.height), Offset(0f, size.height - cornerLen), strokeW, StrokeCap.Round)
                // Bottom-right
                drawLine(reticleColor, Offset(size.width, size.height), Offset(size.width - cornerLen, size.height), strokeW, StrokeCap.Round)
                drawLine(reticleColor, Offset(size.width, size.height), Offset(size.width, size.height - cornerLen), strokeW, StrokeCap.Round)
            }
        } else {
            // Permission denied or device camera unavailable — Gallery works cleanly here too!
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                    modifier = Modifier.size(84.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.CameraAlt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                }
                Spacer(Modifier.height(18.dp))
                Text(
                    text = if (cameraError != null) {
                        if (isTelugu) "కెమెరా అందుబాటులో లేదు" else "Camera Unavailable"
                    } else {
                        if (isTelugu) "వస్తువు ఫోటో తీయడానికి కెమెరా అనుమతి అవసరం" else "Camera Permission Needed"
                    },
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = cameraError ?: if (isTelugu) {
                        "కెమెరా అనుమతి ఇవ్వండి లేదా నేరుగా గ్యాలరీ నుండి వస్తువు ఫోటో ఎంచుకోండి."
                    } else {
                        "Allow camera access to snap any product, or pick a photo directly from your Gallery."
                    },
                    color = Color.White.copy(alpha = 0.78f),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(22.dp))
                if (cameraError == null) {
                    Button(
                        onClick = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("visual_search_grant_camera_btn")
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (isTelugu) "కెమెరా అనుమతి ఇవ్వండి" else "Allow Camera")
                    }
                    Spacer(Modifier.height(10.dp))
                }
                OutlinedButton(
                    onClick = onOpenGallery,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.6f)),
                    modifier = Modifier.testTag("visual_search_fallback_gallery_btn")
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isTelugu) "గ్యాలరీ నుండి ఎంచుకోండి" else "Choose from Gallery",
                        color = Color.White
                    )
                }
            }
        }

        // Top Bar overlay
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent))
                )
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = Color.Black.copy(alpha = 0.45f),
                    shape = CircleShape
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("visual_search_back_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = if (isTelugu) "ఫోటోతో వెతకండి" else "Visual Product Search",
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isTelugu) "బిగ్ బజార్ బెజ్జూర్‌లో ఉందో లేదో చూడండి" else "Check if Big Bazer Bejjur has it",
                        color = Color.White.copy(alpha = 0.8f),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
            if (hasFlash) {
                Surface(
                    color = Color.Black.copy(alpha = 0.45f),
                    shape = CircleShape
                ) {
                    IconButton(
                        onClick = {
                            val next = !torchEnabled
                            boundCamera?.cameraControl?.enableTorch(next)
                            torchEnabled = next
                        },
                        modifier = Modifier.testTag("visual_search_flash_btn")
                    ) {
                        Icon(
                            imageVector = if (torchEnabled) Icons.Default.FlashOn else Icons.Default.FlashOff,
                            contentDescription = "Flash",
                            tint = if (torchEnabled) Color(0xFFFACC15) else Color.White
                        )
                    }
                }
            }
        }

        // Bottom Dock (Gallery + Capture Shutter + Flip Camera)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f)))
                )
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.56f),
                shape = RoundedCornerShape(20.dp)
            ) {
                Text(
                    text = if (isTelugu) {
                        "వస్తువును ఫ్రేమ్‌లో ఉంచి ఫోటో తీయండి లేదా గ్యాలరీ వాడండి"
                    } else {
                        "Snap a product photo or choose from Gallery"
                    },
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }

            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Gallery Option
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = !isCapturing, onClick = onOpenGallery)
                        .padding(8.dp)
                        .semantics(mergeDescendants = true) {}
                        .testTag("visual_search_gallery_btn")
                ) {
                    Surface(
                        color = Color.White.copy(alpha = 0.18f),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
                        modifier = Modifier.size(52.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.PhotoLibrary,
                                contentDescription = if (isTelugu) "గ్యాలరీ" else "Gallery",
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (isTelugu) "గ్యాలరీ" else "Gallery",
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                // Shutter Button
                Surface(
                    shape = CircleShape,
                    color = Color.Transparent,
                    border = BorderStroke(4.dp, Color.White),
                    modifier = Modifier
                        .size(78.dp)
                        .clip(CircleShape)
                        .clickable(enabled = hasCameraPermission && cameraError == null && !isCapturing) {
                            val cap = imageCapture ?: return@clickable
                            isCapturing = true
                            val outFile = runCatching {
                                File.createTempFile("vsearch_", ".jpg", context.cacheDir)
                            }.getOrNull()
                            if (outFile == null) {
                                isCapturing = false
                                return@clickable
                            }
                            val outputOpts = ImageCapture.OutputFileOptions.Builder(outFile).build()
                            cap.takePicture(
                                outputOpts,
                                ContextCompat.getMainExecutor(context),
                                object : ImageCapture.OnImageSavedCallback {
                                    override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                        scope.launch {
                                            val bmp = ImageProcessor.decodeForPreview(
                                                context,
                                                Uri.fromFile(outFile),
                                                maxPreviewPx = 1000
                                            )
                                            runCatching { outFile.delete() }
                                            isCapturing = false
                                            if (bmp != null) {
                                                onCaptureBitmap(bmp)
                                            }
                                        }
                                    }

                                    override fun onError(exception: ImageCaptureException) {
                                        Log.e(TAG, "Camera capture failed", exception)
                                        runCatching { outFile.delete() }
                                        isCapturing = false
                                        cameraError = exception.localizedMessage ?: "Capture failed"
                                    }
                                }
                            )
                        }
                        .testTag("visual_search_shutter_btn")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(6.dp)) {
                        Surface(
                            shape = CircleShape,
                            color = if (isCapturing) MaterialTheme.colorScheme.primary else Color.White,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (isCapturing) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.5.dp,
                                        modifier = Modifier.size(26.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = if (isTelugu) "ఫోటో తీసి వెతకండి" else "Capture and Search",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Switch Camera Button
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = hasCameraPermission && !isCapturing) {
                            useFrontCamera = !useFrontCamera
                        }
                        .padding(8.dp)
                        .semantics(mergeDescendants = true) {}
                        .testTag("visual_search_switch_camera_btn")
                ) {
                    Surface(
                        color = Color.White.copy(alpha = 0.18f),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
                        modifier = Modifier.size(52.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Cameraswitch,
                                contentDescription = if (isTelugu) "కెమెరా మార్చు" else "Flip",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (isTelugu) "తిప్పు" else "Flip",
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun AnalyzingProductView(
    isTelugu: Boolean,
    previewBitmap: Bitmap,
    onCancel: () -> Unit,
    onBack: () -> Unit
) {
    val transition = rememberInfiniteTransition(label = "scan_line")
    val scanProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scan_y"
    )
    val accent = MaterialTheme.colorScheme.primary

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF111827))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp)
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
        }

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(260.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.Black)
            ) {
                Image(
                    bitmap = previewBitmap.asImageBitmap(),
                    contentDescription = "Captured product",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val y = size.height * scanProgress
                    drawLine(
                        brush = Brush.horizontalGradient(
                            listOf(Color.Transparent, accent, Color.White, accent, Color.Transparent)
                        ),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 4.dp.toPx()
                    )
                }
            }

            CircularProgressIndicator(color = accent)

            Text(
                text = if (isTelugu) {
                    "వస్తువును గుర్తిస్తోంది...\nబిగ్ బజార్ బెజ్జూర్‌లో ఉందో లేదో వెతుకుతోంది"
                } else {
                    "Scanning product...\nChecking availability in Big Bazer Bejjur"
                },
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )

            OutlinedButton(
                onClick = onCancel,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(if (isTelugu) "రద్దు చేయండి" else "Cancel", color = Color.White)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VisualSearchErrorView(
    isTelugu: Boolean,
    previewBitmap: Bitmap?,
    errorMessage: String,
    onRetry: () -> Unit,
    onRetake: () -> Unit,
    onOpenGallery: () -> Unit,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isTelugu) "ఫోటోతో వెతకండి" else "Visual Search") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (previewBitmap != null) {
                Image(
                    bitmap = previewBitmap.asImageBitmap(),
                    contentDescription = "Selected photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(140.dp)
                        .clip(RoundedCornerShape(18.dp))
                )
                Spacer(Modifier.height(16.dp))
            }
            Icon(
                imageVector = Icons.Default.ErrorOutline,
                contentDescription = null,
                tint = ErrorRed,
                modifier = Modifier.size(44.dp)
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = if (isTelugu) "ఫోటో విశ్లేషణలో సమస్య వచ్చింది" else "Could Not Analyze Photo",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = onRetry, modifier = Modifier.testTag("visual_search_retry_btn")) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isTelugu) "మళ్ళీ ప్రయత్నించండి" else "Retry")
                }
                OutlinedButton(onClick = onRetake) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isTelugu) "కెమెరా" else "Camera")
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = onOpenGallery) {
                Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (isTelugu) "గ్యాలరీ నుండి ఎంచుకోండి" else "Pick from Gallery")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VisualSearchResultsView(
    language: AppLanguage,
    resultState: VisualSearchUiState.Result,
    wishlist: List<WishlistItem>,
    shopSettings: ShopSettings,
    onRetake: () -> Unit,
    onOpenGallery: () -> Unit,
    onProductClick: (String) -> Unit,
    onToggleWishlist: (Product) -> Unit,
    onQuickAdd: (Product) -> Unit,
    onSearchKeywordClick: (String) -> Unit,
    onBrowseStore: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val isTelugu = language == AppLanguage.TELUGU
    val strings = getStrings(language)
    val wishlistIds = remember(wishlist) { wishlist.map { it.productId }.toSet() }
    val analysis = resultState.analysis
    val matched = resultState.matchedProducts
    val related = resultState.relatedProducts

    val detectedName = if (isTelugu && analysis.detectedProductNameTe.isNotBlank()) {
        analysis.detectedProductNameTe
    } else {
        analysis.detectedProductNameEn
    }
    val visualSummary = if (isTelugu && analysis.visualSummaryTe.isNotBlank()) {
        analysis.visualSummaryTe
    } else {
        analysis.visualSummaryEn
    }

    val effectiveStatus = when {
        matched.isNotEmpty() && analysis.status == VisualMatchStatus.EXACT_OR_CLOSE_MATCH ->
            VisualMatchStatus.EXACT_OR_CLOSE_MATCH
        matched.isNotEmpty() || related.isNotEmpty() -> VisualMatchStatus.SIMILAR_ONLY
        else -> VisualMatchStatus.NOT_IN_STORE
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = strings.visualSearchTitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("visual_results_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = onRetake, modifier = Modifier.testTag("visual_results_retake_btn")) {
                        Icon(Icons.Default.CameraAlt, contentDescription = "Retake photo")
                    }
                    IconButton(onClick = onOpenGallery, modifier = Modifier.testTag("visual_results_gallery_btn")) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = "Pick from Gallery")
                    }
                }
            )
        }
    ) { padding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            val cols = when {
                maxWidth >= 900.dp -> 4
                maxWidth >= 600.dp -> 3
                else -> 2
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(cols),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                // Scanned Query Header Card
                item(key = "visual_summary_card", span = { GridItemSpan(maxLineSpan) }) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Image(
                                    bitmap = resultState.previewBitmap.asImageBitmap(),
                                    contentDescription = detectedName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(86.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable(onClick = onRetake)
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = if (isTelugu) "గుర్తించిన వస్తువు:" else "Identified Product:",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = detectedName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (visualSummary.isNotBlank()) {
                                        Text(
                                            text = visualSummary,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (analysis.detectedCategory.isNotBlank()) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.secondaryContainer,
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = analysis.detectedCategory,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Availability Banner
                        val (statusColor, statusBg, statusIcon, statusTitle) = when (effectiveStatus) {
                            VisualMatchStatus.EXACT_OR_CLOSE_MATCH -> Quadruple(
                                SuccessGreen,
                                SuccessGreen.copy(alpha = 0.12f),
                                Icons.Default.CheckCircle,
                                if (isTelugu) {
                                    "ఈ వస్తువు మన స్టోర్‌లో ఉంది! (${matched.size} దొరికాయి)"
                                } else {
                                    "Available in Big Bazer Bejjur! (${matched.size} match${if (matched.size == 1) "" else "es"})"
                                }
                            )
                            VisualMatchStatus.SIMILAR_ONLY -> Quadruple(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                Icons.Default.Info,
                                if (isTelugu) {
                                    "ఇలాంటి వస్తువులు మన స్టోర్‌లో ఉన్నాయి (${matched.size + related.size})"
                                } else {
                                    "Similar Items Found in Store (${matched.size + related.size})"
                                }
                            )
                            VisualMatchStatus.NOT_IN_STORE -> Quadruple(
                                ErrorRed,
                                ErrorRed.copy(alpha = 0.10f),
                                Icons.Default.SearchOff,
                                if (isTelugu) {
                                    "ఈ వస్తువు ప్రస్తుతం మన యాప్‌లో లేదు"
                                } else {
                                    "Not Available in Big Bazer Bejjur"
                                }
                            )
                        }

                        Surface(
                            color = statusBg,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, statusColor.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("visual_search_status_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = statusIcon,
                                    contentDescription = null,
                                    tint = statusColor,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = statusTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = statusColor
                                )
                            }
                        }

                        if (analysis.searchKeywords.isNotEmpty()) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                lazyRowItems(analysis.searchKeywords, key = { it }) { kw ->
                                    AssistChip(
                                        onClick = { onSearchKeywordClick(kw) },
                                        leadingIcon = {
                                            Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(15.dp))
                                        },
                                        label = { Text(kw, style = MaterialTheme.typography.labelMedium) }
                                    )
                                }
                            }
                        }
                    }
                }

                // Exact / Direct Matched Products
                if (matched.isNotEmpty()) {
                    item(key = "matched_header", span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            text = if (isTelugu) "స్టోర్‌లో సరిపోయే వస్తువులు (${matched.size})" else "Matching Products (${matched.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    gridItems(matched, key = { "m_${it.id}" }) { product ->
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

                // Secondary Related Products
                if (related.isNotEmpty()) {
                    item(key = "related_header", span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            text = if (isTelugu) "ఇలాంటి మరిన్ని వస్తువులు (${related.size})" else "More Similar Products (${related.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = if (matched.isNotEmpty()) 8.dp else 0.dp)
                        )
                    }
                    gridItems(related, key = { "r_${it.id}" }) { product ->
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

                // Not In Store Empty State + Actions
                if (matched.isEmpty() && related.isEmpty()) {
                    item(key = "not_in_store_card", span = { GridItemSpan(maxLineSpan) }) {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Storefront,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(44.dp)
                                )
                                Text(
                                    text = if (isTelugu) {
                                        "\"$detectedName\" ప్రస్తుతం మన యాప్‌లో లిస్ట్ కాలేదు."
                                    } else {
                                        "\"$detectedName\" is currently not stocked in our online catalog."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    textAlign = TextAlign.Center
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = onRetake,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (isTelugu) "మరో ఫోటో" else "Retake", maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = onOpenGallery,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (isTelugu) "గ్యాలరీ" else "Gallery", maxLines = 1)
                                    }
                                }
                                Button(
                                    onClick = onBrowseStore,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(if (isTelugu) "అన్ని వస్తువులు చూడండి" else "Browse All Store Items")
                                }
                                val cleanWa = shopSettings.whatsappNumber.filter { it.isDigit() }
                                if (cleanWa.length >= 10) {
                                    OutlinedButton(
                                        onClick = {
                                            val msg = if (isTelugu) {
                                                "నమస్తే ${shopSettings.shopName}! నాకు '${analysis.detectedProductNameEn}' ($detectedName) కావాలి — మీ దగ్గర ఉందా?"
                                            } else {
                                                "Hello ${shopSettings.shopName}! Do you have '${analysis.detectedProductNameEn}' in stock?"
                                            }
                                            val url = "https://wa.me/$cleanWa?text=${java.net.URLEncoder.encode(msg, "UTF-8")}"
                                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(if (isTelugu) "WhatsApp లో షాప్‌ను అడగండి" else "Ask Shop Owner on WhatsApp")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
