package com.ramagro.ai.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil3.compose.AsyncImage
import com.ramagro.ai.R
import com.ramagro.ai.data.seed.AgriData
import com.ramagro.ai.ui.components.ButtonVariant
import com.ramagro.ai.ui.components.FilterChipPill
import com.ramagro.ai.ui.components.PrimaryButton
import com.ramagro.ai.ui.theme.AgroTheme
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScannerScreen(
    lang: String,
    initialMode: String = "disease",
    initialImagePath: String = "",
    nimKeySet: Boolean,
    onClose: () -> Unit,
    onAnalyze: (mode: String, crop: String, part: String, imagePath: String) -> Unit,
    onShowToast: (String) -> Unit
) {
    val c = AgroTheme.colors
    val ctx = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    fun t(hi: String, en: String) = if (lang == "en") en else hi

    var mode by remember { mutableStateOf(initialMode) }
    var crop by remember { mutableStateOf("गेहूँ") }
    var part by remember { mutableStateOf("leaf") }
    var useFront by remember { mutableStateOf(false) }
    var torchOn by remember { mutableStateOf(false) }
    var previewUri by remember { mutableStateOf(initialImagePath) }
    var showTips by remember { mutableStateOf(false) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }

    var hasCameraPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasCameraPerm = granted
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) previewUri = uri.toString()
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPerm && initialImagePath.isBlank()) {
            permLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val modes = listOf(
        Triple("disease", t("फ़सल रोग", "Disease"), Icons.Default.Eco),
        Triple("pest", t("कीट", "Pest"), Icons.Default.BugReport),
        Triple("nutrient", t("पोषण", "Nutrient"), Icons.Default.WaterDrop),
        Triple("weed", t("खरपतवार", "Weed"), Icons.Default.Spa),
        Triple("plant", t("पौधा पहचान", "Plant ID"), Icons.Default.Search)
    )
    val parts = listOf(
        "leaf" to t("पत्ती", "Leaf"),
        "stem" to t("तना", "Stem"),
        "fruit" to t("फल / बाली", "Fruit/Ear"),
        "root" to t("जड़", "Root")
    )

    val placeholderPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_leaf_scanner) else null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF141C16))
    ) {
        // Camera / Image Background Layer
        if (previewUri.isNotBlank()) {
            val model: Any = if (previewUri == "sample") R.drawable.img_leaf_scanner else previewUri
            AsyncImage(
                model = model,
                contentDescription = "Captured crop leaf",
                placeholder = placeholderPainter,
                error = placeholderPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else if (hasCameraPerm) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { context -> PreviewView(context) },
                update = { previewView ->
                    val providerFuture = ProcessCameraProvider.getInstance(ctx)
                    providerFuture.addListener({
                        runCatching {
                            val provider = providerFuture.get()
                            val preview = Preview.Builder().build().also {
                                it.surfaceProvider = previewView.surfaceProvider
                            }
                            val capture = ImageCapture.Builder()
                                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                                .build()
                            imageCapture = capture
                            val selector = if (useFront) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
                            provider.unbindAll()
                            boundCamera = provider.bindToLifecycle(lifecycleOwner, selector, preview, capture)
                            boundCamera?.cameraControl?.enableTorch(torchOn)
                        }
                    }, ContextCompat.getMainExecutor(ctx))
                }
            )
        } else {
            AsyncImage(
                model = R.drawable.img_leaf_scanner,
                contentDescription = "Sample crop leaf",
                placeholder = placeholderPainter,
                error = placeholderPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Top Overlay Controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xB80D1411))
                    .border(1.dp, Color(0x26FFFFFF), RoundedCornerShape(16.dp))
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onClose, modifier = Modifier.testTag("scanner_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White, modifier = Modifier.size(19.dp))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(t("फ़सल स्कैनर", "Crop Scanner"), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text(
                        if (nimKeySet) "NVIDIA NIM + ICAR" else t("ऑफ़लाइन ICAR गाइड", "Offline ICAR Guide"),
                        fontSize = 10.5.sp,
                        color = Color(0xFFA7F3D0),
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Row {
                    IconButton(
                        onClick = {
                            val hasFlash = boundCamera?.cameraInfo?.hasFlashUnit() == true
                            if (hasFlash) {
                                torchOn = !torchOn
                                boundCamera?.cameraControl?.enableTorch(torchOn)
                            } else {
                                onShowToast(t("फ़्लैशलाइट समर्थित नहीं है", "Flashlight not supported"))
                            }
                        }
                    ) {
                        Icon(if (torchOn) Icons.Default.FlashOn else Icons.Default.FlashOff, contentDescription = "Flash", tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = { useFront = !useFront }) {
                        Icon(Icons.Default.Cameraswitch, contentDescription = "Switch camera", tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                }
            }

            if (previewUri.isBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    modes.forEach { (id, lbl, icon) ->
                        val active = mode == id
                        Surface(
                            onClick = { mode = id },
                            shape = RoundedCornerShape(999.dp),
                            color = if (active) Color(0xFF00875A) else Color(0xEBFFFFFF),
                            contentColor = if (active) Color.White else Color(0xFF171717),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp))
                                Text(lbl, fontSize = 12.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium)
                            }
                        }
                    }
                }
            }
        }

        // Center Reticle Frame
        if (previewUri.isBlank()) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(220.dp)
                        .border(2.5.dp, Color(0xAA34D399), RoundedCornerShape(24.dp))
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xB80D1411),
                    border = BorderStroke(1.dp, Color(0x28FFFFFF))
                ) {
                    Text(
                        text = t("पत्ती या प्रभावित हिस्से को फ्रेम के बीच रखें", "Center the leaf or symptom inside the frame"),
                        color = Color.White,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            }
        }

        // Bottom Confirmation Sheet or Shutter Dock
        if (previewUri.isNotBlank()) {
            Surface(
                color = c.surface,
                shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(t("फ़ोटो की पुष्टि करें", "Confirm Photo Details"), style = MaterialTheme.typography.titleMedium, color = c.text)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(t("सही फ़सल चुनें (गलत पहचान रोकने हेतु)", "Verify Crop"), fontSize = 12.sp, color = c.textMuted, fontWeight = FontWeight.Medium)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AgriData.SCAN_CROPS.forEach { cropName ->
                                FilterChipPill(
                                    text = cropName,
                                    selected = crop == cropName,
                                    onClick = { crop = cropName }
                                )
                            }
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(t("प्रभावित हिस्सा", "Affected Part"), fontSize = 12.sp, color = c.textMuted, fontWeight = FontWeight.Medium)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            parts.forEach { (id, lbl) ->
                                FilterChipPill(
                                    text = lbl,
                                    selected = part == id,
                                    onClick = { part = id },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PrimaryButton(
                            text = t("दोबारा लें", "Retake"),
                            icon = Icons.Default.Replay,
                            variant = ButtonVariant.OUTLINE,
                            onClick = { previewUri = "" },
                            modifier = Modifier.weight(1f)
                        )
                        PrimaryButton(
                            text = t("जाँच करें", "Analyze"),
                            icon = Icons.Default.Check,
                            onClick = {
                                val img = if (previewUri == "sample") "" else previewUri
                                onAnalyze(mode, crop, part, img)
                            },
                            modifier = Modifier.weight(1f).testTag("scanner_analyze_button")
                        )
                    }
                }
            }
        } else {
            Column(modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
                if (!hasCameraPerm) {
                    Surface(
                        color = Color(0xD90D1411),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth()
                    ) {
                        Text(
                            text = t("कैमरा अनुमति नहीं मिली — आप गैलरी से फ़ोटो चुन सकते हैं या नमूना स्कैन कर सकते हैं।", "Camera unavailable — pick from Gallery or tap capture to try sample."),
                            color = Color.White,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
                Surface(
                    color = c.surface,
                    shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .fillMaxWidth()
                            .padding(horizontal = 28.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable {
                                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier.size(44.dp).clip(CircleShape).background(c.greenTint),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.PhotoLibrary, contentDescription = "Gallery", tint = c.primary, modifier = Modifier.size(21.dp))
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(t("गैलरी", "Gallery"), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = c.text)
                        }

                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .border(3.dp, c.primary, CircleShape)
                                .padding(4.dp)
                                .clip(CircleShape)
                                .background(c.primary)
                                .clickable {
                                    val cap = imageCapture
                                    if (hasCameraPerm && cap != null) {
                                        val dir = File(ctx.cacheDir, "scans").apply { mkdirs() }
                                        val file = File(dir, "scan_${System.currentTimeMillis()}.jpg")
                                        val opts = ImageCapture.OutputFileOptions.Builder(file).build()
                                        cap.takePicture(
                                            opts,
                                            ContextCompat.getMainExecutor(ctx),
                                            object : ImageCapture.OnImageSavedCallback {
                                                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                                                    previewUri = Uri.fromFile(file).toString()
                                                }
                                                override fun onError(exception: ImageCaptureException) {
                                                    previewUri = "sample"
                                                }
                                            }
                                        )
                                    } else {
                                        previewUri = "sample"
                                    }
                                }
                                .testTag("scanner_capture_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Eco, contentDescription = "Capture photo", tint = c.btnDarkFg, modifier = Modifier.size(26.dp))
                        }

                        Column(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { showTips = true },
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier.size(44.dp).clip(CircleShape).background(c.skyCard),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.HelpOutline, contentDescription = "Tips", tint = c.info, modifier = Modifier.size(21.dp))
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(t("टिप्स", "Tips"), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = c.text)
                        }
                    }
                }
            }
        }
    }

    if (showTips) {
        ModalBottomSheet(onDismissRequest = { showTips = false }, containerColor = c.surface) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(t("अच्छी फ़ोटो लेने के सुझाव", "Photo Tips"), style = MaterialTheme.typography.titleMedium, color = c.text)
                Text("• ${t("पत्ती को साफ़ प्राकृतिक रोशनी में रखें, छाया न पड़ने दें।", "Keep the leaf in bright natural daylight without shadow.")}", fontSize = 13.5.sp, color = c.text2)
                Text("• ${t("धब्बों या कीट के पास से स्थिर फ़ोटो लें।", "Hold steady close to the affected spots.")}", fontSize = 13.5.sp, color = c.text2)
                Text("• ${t("जाँच से पहले हमेशा सही फ़सल का चुनाव करें।", "Always confirm the exact crop before analysis.")}", fontSize = 13.5.sp, color = c.text2)
                Spacer(Modifier.height(14.dp))
            }
        }
    }
}
