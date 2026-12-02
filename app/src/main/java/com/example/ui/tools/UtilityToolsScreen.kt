package com.example.ui.tools

import android.Manifest
import android.app.ActivityManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.camera2.CameraManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.AppFileEntity
import com.example.localization.BrandingConstants
import com.example.localization.LocalStrings
import com.example.ui.theme.LocalAppColors
import com.example.ui.theme.SuccessGreen
import com.example.viewmodel.MainViewModel
import com.example.voice.NativeVoiceRecognizer
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import java.util.concurrent.TimeUnit
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

private data class DrawStroke(val points: List<Offset>, val colorArgb: Int, val width: Float)

@Composable
fun UtilityToolsScreen(
    initialToolId: Int,
    viewModel: MainViewModel,
    isFavorite: Boolean,
    onToggleFavorite: (Int) -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalAppColors.current
    val strings = LocalStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val settings by viewModel.settings.collectAsState()
    val storageStats by viewModel.storageStats.collectAsState()
    val profile by viewModel.userProfile.collectAsState()

    var activeTool by remember(initialToolId) { mutableIntStateOf(initialToolId.coerceIn(150, 170)) }

    val tabs = listOf(
        150 to "Flashlight",
        151 to "Magnifier",
        152 to "Ruler",
        153 to "Compass",
        154 to "Device Info",
        155 to "Battery",
        156 to "Storage",
        157 to "Network",
        158 to "Speed Test",
        159 to "Clipboard",
        160 to "Resize Img",
        161 to "Convert Img",
        162 to "PDF->Images",
        163 to "ZIP Compress",
        164 to "ZIP Extract",
        165 to "Doc Scanner",
        166 to "Color Picker",
        167 to "Drawing Pad",
        168 to "QR ID Card",
        169 to "RNG",
        170 to "Unit Calc"
    )

    fun saveAndRegisterOutput(file: File, mimeType: String, statusPrefix: String) {
        scope.launch(Dispatchers.IO) {
            viewModel.db.appFileDao().upsert(
                AppFileEntity(
                    name = file.name,
                    path = file.absolutePath,
                    folderPath = "Utilities",
                    mimeType = mimeType,
                    sizeBytes = file.length()
                )
            )
            viewModel.refreshStorageStats()
            viewModel.postStatusMessage("$statusPrefix: ${file.name}")
        }
    }

    fun shareFile(file: File, mimeType: String) {
        try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, strings.share))
        } catch (e: Exception) {
            viewModel.postStatusMessage("Share error: ${e.localizedMessage}")
        }
    }

    ToolScreenScaffold(
        title = tabs.find { it.first == activeTool }?.second ?: strings.catUtilities,
        subtitle = "Tools 150–170 • Hardware & Productivity Suite",
        isFavorite = isFavorite,
        onToggleFavorite = { onToggleFavorite(activeTool) },
        onBack = onBack
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(tabs) { (id, label) ->
                        FilterChip(
                            selected = activeTool == id,
                            onClick = { activeTool = id },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.accent,
                                selectedLabelColor = colors.background
                            )
                        )
                    }
                }
            }

            when (activeTool) {
                150 -> { // Flashlight
                    item {
                        var isOn by remember { mutableStateOf(false) }
                        var statusMsg by remember { mutableStateOf("Tap below to toggle device rear flash LED.") }
                        DisposableEffect(Unit) {
                            onDispose { NativeVoiceRecognizer.setTorchEnabled(context, false) }
                        }
                        LuxuryCard {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(110.dp)
                                        .clip(CircleShape)
                                        .background(if (isOn) colors.accent else colors.elevatedSurface)
                                        .border(2.dp, colors.accent, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isOn) Icons.Filled.FlashlightOn else Icons.Filled.FlashlightOff,
                                        contentDescription = "Flashlight",
                                        tint = if (isOn) colors.background else colors.accent,
                                        modifier = Modifier.size(48.dp)
                                    )
                                }
                                Text(statusMsg, color = colors.secondaryText, style = MaterialTheme.typography.bodySmall)
                                Button(
                                    onClick = {
                                        val next = !isOn
                                        val ok = NativeVoiceRecognizer.setTorchEnabled(context, next)
                                        if (ok) {
                                            isOn = next
                                            statusMsg = if (next) "Flashlight ON" else "Flashlight OFF"
                                        } else {
                                            statusMsg = "Camera flash unavailable on this device/emulator."
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("flashlight_toggle_btn"),
                                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                                ) {
                                    Text(if (isOn) "Turn OFF" else "Turn ON", color = colors.background, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                151 -> { // Camera Magnifier
                    item {
                        CameraMagnifierCard(onStatus = { viewModel.postStatusMessage(it) })
                    }
                }

                152 -> { // Calibrated Screen Ruler
                    item {
                        val density = LocalDensity.current
                        val dm = context.resources.displayMetrics
                        val pxPerMmBase = (dm.ydpi / 25.4f).coerceAtLeast(4f)
                        val pxPerMm = pxPerMmBase * settings.rulerCalibrationFactor
                        var showInches by remember { mutableStateOf(false) }

                        LuxuryCard {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Calibrated Screen Ruler", style = MaterialTheme.typography.titleMedium, color = colors.accent)
                                    FilterChip(selected = showInches, onClick = { showInches = !showInches }, label = { Text(if (showInches) "Inches" else "Centimeters") })
                                }
                                Text(
                                    "Calibration Factor: ${String.format("%.2f", settings.rulerCalibrationFactor)}x (Base ydpi=${dm.ydpi.roundToInt()})",
                                    color = colors.secondaryText,
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Slider(
                                    value = settings.rulerCalibrationFactor,
                                    onValueChange = { viewModel.setRulerCalibration(it) },
                                    valueRange = 0.7f..1.4f
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(340.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(colors.elevatedSurface)
                                        .border(1.dp, colors.accent, RoundedCornerShape(12.dp))
                                ) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val maxMm = (size.height / pxPerMm).toInt()
                                        for (mm in 0..maxMm) {
                                            val y = mm * pxPerMm
                                            val isMajor = if (showInches) (mm % 25 == 0) else (mm % 10 == 0)
                                            val isMid = !isMajor && (mm % 5 == 0)
                                            val len = when {
                                                isMajor -> 84f
                                                isMid -> 52f
                                                else -> 28f
                                            }
                                            drawLine(
                                                color = if (isMajor) colors.accent else colors.secondaryText,
                                                start = Offset(0f, y),
                                                end = Offset(len, y),
                                                strokeWidth = if (isMajor) 4f else 2f
                                            )
                                        }
                                    }
                                    Column(
                                        modifier = Modifier.align(Alignment.CenterEnd).padding(16.dp),
                                        horizontalAlignment = Alignment.End
                                    ) {
                                        val totalCm = with(density) { (340.dp.toPx() / pxPerMm) / 10f }
                                        Text("Visible Span:", color = colors.secondaryText, style = MaterialTheme.typography.labelSmall)
                                        Text("${String.format("%.1f", totalCm)} cm", color = colors.accent, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                                        Text("${String.format("%.2f", totalCm / 2.54f)} in", color = colors.primaryText, style = MaterialTheme.typography.titleMedium)
                                    }
                                }
                            }
                        }
                    }
                }

                153 -> { // Live Compass
                    item {
                        CompassCard()
                    }
                }

                154 -> { // Device Info
                    item {
                        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
                        val memInfo = ActivityManager.MemoryInfo()
                        am.getMemoryInfo(memInfo)
                        LuxuryCard {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Device Specifications", style = MaterialTheme.typography.titleMedium, color = colors.accent)
                                ResultHighlightRow("Manufacturer", Build.MANUFACTURER)
                                ResultHighlightRow("Model", Build.MODEL)
                                ResultHighlightRow("Android OS", "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
                                ResultHighlightRow("CPU Cores", Runtime.getRuntime().availableProcessors().toString())
                                ResultHighlightRow("ABIs", Build.SUPPORTED_ABIS.joinToString(", "))
                                ResultHighlightRow("Total RAM", "${memInfo.totalMem / (1024 * 1024)} MB")
                                ResultHighlightRow("Available RAM", "${memInfo.availMem / (1024 * 1024)} MB")
                            }
                        }
                    }
                }

                155 -> { // Battery Info
                    item {
                        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
                        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
                        val pct = if (level >= 0 && scale > 0) (level * 100) / scale else 0
                        val temp = (intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10f
                        val volt = intent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0
                        val statusCode = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
                        val statusStr = when (statusCode) {
                            BatteryManager.BATTERY_STATUS_CHARGING -> "Charging"
                            BatteryManager.BATTERY_STATUS_FULL -> "Full"
                            BatteryManager.BATTERY_STATUS_DISCHARGING -> "Discharging"
                            else -> "Unknown"
                        }
                        val tech = intent?.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY) ?: "Li-ion"
                        LuxuryCard {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Battery Telemetry", style = MaterialTheme.typography.titleMedium, color = colors.accent)
                                ResultHighlightRow("Charge Level", "$pct%")
                                LinearProgressIndicator(progress = { (pct / 100f).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                                ResultHighlightRow("Status", statusStr)
                                ResultHighlightRow("Temperature", "${String.format("%.1f", temp)} °C")
                                ResultHighlightRow("Voltage", "$volt mV")
                                ResultHighlightRow("Technology", tech)
                            }
                        }
                    }
                }

                156 -> { // Storage Info
                    item {
                        val usedDev = (storageStats.totalDeviceBytes - storageStats.freeDeviceBytes).coerceAtLeast(0L)
                        val pct = if (storageStats.totalDeviceBytes > 0) usedDev.toFloat() / storageStats.totalDeviceBytes else 0f
                        LuxuryCard {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Storage Analysis", style = MaterialTheme.typography.titleMedium, color = colors.accent)
                                ResultHighlightRow("Total Storage", formatBytes(storageStats.totalDeviceBytes))
                                ResultHighlightRow("Free Space", formatBytes(storageStats.freeDeviceBytes))
                                ResultHighlightRow("App Storage Used", formatBytes(storageStats.usedAppBytes))
                                ResultHighlightRow("Encrypted Vaults", formatBytes(storageStats.vaultBytes))
                                LinearProgressIndicator(progress = { pct.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                                OutlinedButton(onClick = { viewModel.refreshStorageStats() }, modifier = Modifier.fillMaxWidth()) {
                                    Text("Refresh Disk Telemetry")
                                }
                            }
                        }
                    }
                }

                157 -> { // Network Status
                    item {
                        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
                        val active = cm.activeNetwork
                        val caps = cm.getNetworkCapabilities(active)
                        val transport = when {
                            caps == null -> "Offline"
                            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
                            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular"
                            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
                            else -> "Connected"
                        }
                        LuxuryCard {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Network Diagnostics", style = MaterialTheme.typography.titleMedium, color = colors.accent)
                                ResultHighlightRow("Transport", transport)
                                ResultHighlightRow("Internet Validated", if (caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true) "Yes" else "No")
                                ResultHighlightRow("Downstream Est.", "${(caps?.linkDownstreamBandwidthKbps ?: 0) / 1000} Mbps")
                                ResultHighlightRow("Upstream Est.", "${(caps?.linkUpstreamBandwidthKbps ?: 0) / 1000} Mbps")
                                ResultHighlightRow("Metered", if (cm.isActiveNetworkMetered) "Yes" else "No")
                            }
                        }
                    }
                }

                158 -> { // Internet Speed Test
                    item {
                        var isTesting by remember { mutableStateOf(false) }
                        var speedMbps by remember { mutableStateOf<Double?>(null) }
                        var latencyMs by remember { mutableStateOf<Long?>(null) }
                        var speedErr by remember { mutableStateOf<String?>(null) }

                        LuxuryCard {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Internet Speed Test", style = MaterialTheme.typography.titleMedium, color = colors.accent)
                                Text("Measures real HTTPS latency and download throughput.", color = colors.secondaryText, style = MaterialTheme.typography.bodySmall)
                                speedMbps?.let { ResultHighlightRow("Download Speed", "${String.format("%.2f", it)} Mbps") }
                                latencyMs?.let { ResultHighlightRow("Latency", "$it ms") }
                                speedErr?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }

                                Button(
                                    onClick = {
                                        isTesting = true
                                        speedErr = null
                                        scope.launch(Dispatchers.IO) {
                                            try {
                                                val client = OkHttpClient.Builder()
                                                    .connectTimeout(8, TimeUnit.SECONDS)
                                                    .readTimeout(15, TimeUnit.SECONDS)
                                                    .build()
                                                val pingStart = System.nanoTime()
                                                val pingReq = Request.Builder().url("https://www.gstatic.com/generate_204").build()
                                                client.newCall(pingReq).execute().use { /* ping */ }
                                                val pingTimeMs = (System.nanoTime() - pingStart) / 1_000_000L

                                                val dlStart = System.nanoTime()
                                                val dlReq = Request.Builder().url("https://speed.cloudflare.com/__down?bytes=2000000").build()
                                                var bytesRead = 0L
                                                client.newCall(dlReq).execute().use { resp ->
                                                    val body = resp.body?.bytes() ?: ByteArray(0)
                                                    bytesRead = body.size.toLong()
                                                }
                                                val sec = ((System.nanoTime() - dlStart) / 1_000_000_000.0).coerceAtLeast(0.05)
                                                val mbps = (bytesRead * 8.0) / (sec * 1_000_000.0)
                                                withContext(Dispatchers.Main) {
                                                    latencyMs = pingTimeMs
                                                    speedMbps = mbps
                                                    isTesting = false
                                                }
                                            } catch (e: Exception) {
                                                withContext(Dispatchers.Main) {
                                                    speedErr = "Test failed (check connection): ${e.localizedMessage}"
                                                    isTesting = false
                                                }
                                            }
                                        }
                                    },
                                    enabled = !isTesting,
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                                ) {
                                    Text(if (isTesting) "Measuring..." else "Run Speed Test", color = colors.background, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                159 -> { // Privacy Clipboard Manager
                    item {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        var currentClip by remember {
                            mutableStateOf(cm.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString() ?: "")
                        }
                        var savedClips by remember { mutableStateOf(listOf<String>()) }
                        var reveal by remember { mutableStateOf(false) }

                        LuxuryCard {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Clipboard Privacy Manager", style = MaterialTheme.typography.titleMedium, color = colors.accent)
                                    Switch(checked = settings.clipboardPrivacyMask, onCheckedChange = { viewModel.setClipboardMask(it) })
                                }
                                val display = if (settings.clipboardPrivacyMask && !reveal && currentClip.isNotEmpty()) {
                                    "•".repeat(minOf(currentClip.length, 24)) + " (${currentClip.length} chars hidden)"
                                } else {
                                    currentClip.ifBlank { "[Clipboard Empty]" }
                                }
                                Text(display, color = colors.primaryText, style = MaterialTheme.typography.bodyMedium)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = {
                                        currentClip = cm.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString() ?: ""
                                        if (currentClip.isNotBlank() && !savedClips.contains(currentClip)) {
                                            savedClips = listOf(currentClip) + savedClips
                                        }
                                    }) { Text("Capture") }
                                    OutlinedButton(onClick = { reveal = !reveal }) { Text(if (reveal) "Hide" else "Reveal") }
                                    OutlinedButton(onClick = {
                                        cm.setPrimaryClip(ClipData.newPlainText("", ""))
                                        currentClip = ""
                                        viewModel.postStatusMessage("Clipboard cleared")
                                    }) { Text("Clear") }
                                }
                                savedClips.forEach { snippet ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            if (settings.clipboardPrivacyMask && !reveal) "•••••• (${snippet.length} chars)" else snippet.take(60),
                                            color = colors.secondaryText,
                                            modifier = Modifier.weight(1f)
                                        )
                                        TextButton(onClick = {
                                            cm.setPrimaryClip(ClipData.newPlainText("snippet", snippet))
                                            viewModel.postStatusMessage(strings.copied)
                                        }) { Text(strings.copy) }
                                    }
                                }
                            }
                        }
                    }
                }

                160, 161 -> { // Image Resizer & Format Converter
                    item {
                        var targetW by remember { mutableStateOf("1080") }
                        var targetH by remember { mutableStateOf("1080") }
                        var format by remember { mutableStateOf("PNG") }
                        var outputFile by remember { mutableStateOf<File?>(null) }

                        val imgPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
                            if (uri != null) {
                                scope.launch(Dispatchers.IO) {
                                    val bmp = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) } ?: return@launch
                                    val w = (targetW.toIntOrNull() ?: bmp.width).coerceIn(32, 4096)
                                    val h = (targetH.toIntOrNull() ?: bmp.height).coerceIn(32, 4096)
                                    val processed = if (activeTool == 160) Bitmap.createScaledBitmap(bmp, w, h, true) else bmp
                                    val ext = format.lowercase()
                                    val outDir = File(context.filesDir, "app_files").apply { mkdirs() }
                                    val outFile = File(outDir, "img_${System.currentTimeMillis()}.$ext")
                                    val compressFmt = when (format) {
                                        "JPEG" -> Bitmap.CompressFormat.JPEG
                                        "WEBP" -> if (Build.VERSION.SDK_INT >= 30) Bitmap.CompressFormat.WEBP_LOSSY else @Suppress("DEPRECATION") Bitmap.CompressFormat.WEBP
                                        else -> Bitmap.CompressFormat.PNG
                                    }
                                    FileOutputStream(outFile).use { processed.compress(compressFmt, 92, it) }
                                    saveAndRegisterOutput(outFile, "image/$ext", "Saved image")
                                    withContext(Dispatchers.Main) { outputFile = outFile }
                                }
                            }
                        }

                        LuxuryCard {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(if (activeTool == 160) "Image Resizer" else "Image Format Converter", style = MaterialTheme.typography.titleMedium, color = colors.accent)
                                if (activeTool == 160) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(value = targetW, onValueChange = { targetW = it }, label = { Text("Width px") }, modifier = Modifier.weight(1f))
                                        OutlinedTextField(value = targetH, onValueChange = { targetH = it }, label = { Text("Height px") }, modifier = Modifier.weight(1f))
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("PNG", "JPEG", "WEBP").forEach { fmt ->
                                        FilterChip(selected = format == fmt, onClick = { format = fmt }, label = { Text(fmt) })
                                    }
                                }
                                Button(
                                    onClick = { imgPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                                ) {
                                    Text("Pick Image & Process", color = colors.background, fontWeight = FontWeight.Bold)
                                }
                                outputFile?.let { f ->
                                    Text("Output: ${f.name} (${formatBytes(f.length())})", color = SuccessGreen)
                                    OutlinedButton(onClick = { shareFile(f, "image/*") }, modifier = Modifier.fillMaxWidth()) { Text(strings.share) }
                                }
                            }
                        }
                    }
                }

                162 -> { // PDF Image Export
                    item {
                        var exportedCount by remember { mutableIntStateOf(0) }
                        var previewBmp by remember { mutableStateOf<Bitmap?>(null) }
                        val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                            if (uri != null) {
                                scope.launch(Dispatchers.IO) {
                                    val pfd = context.contentResolver.openFileDescriptor(uri, "r") ?: return@launch
                                    pfd.use { fd ->
                                        val renderer = PdfRenderer(fd)
                                        val outDir = File(context.filesDir, "app_files").apply { mkdirs() }
                                        var first: Bitmap? = null
                                        for (i in 0 until renderer.pageCount) {
                                            renderer.openPage(i).use { page ->
                                                val bmp = Bitmap.createBitmap(page.width * 2, page.height * 2, Bitmap.Config.ARGB_8888)
                                                bmp.eraseColor(AndroidColor.WHITE)
                                                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                                val out = File(outDir, "pdf_page_${i + 1}_${System.currentTimeMillis()}.png")
                                                FileOutputStream(out).use { bmp.compress(Bitmap.CompressFormat.PNG, 95, it) }
                                                saveAndRegisterOutput(out, "image/png", "Exported PDF page ${i + 1}")
                                                if (first == null) first = bmp
                                            }
                                        }
                                        val total = renderer.pageCount
                                        renderer.close()
                                        withContext(Dispatchers.Main) {
                                            exportedCount = total
                                            previewBmp = first
                                        }
                                    }
                                }
                            }
                        }
                        LuxuryCard {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("PDF to PNG Images", style = MaterialTheme.typography.titleMedium, color = colors.accent)
                                Button(
                                    onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                                ) {
                                    Text("Select PDF & Export Pages", color = colors.background, fontWeight = FontWeight.Bold)
                                }
                                if (exportedCount > 0) Text("Exported $exportedCount PNG pages to File Manager", color = SuccessGreen)
                                previewBmp?.let { bmp ->
                                    Image(bitmap = bmp.asImageBitmap(), contentDescription = "First page", modifier = Modifier.fillMaxWidth().height(200.dp))
                                }
                            }
                        }
                    }
                }

                163, 164 -> { // File Compression & Extraction (ZIP)
                    item {
                        var status by remember { mutableStateOf("") }
                        val zipCreateLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
                            if (uris.isNotEmpty()) {
                                scope.launch(Dispatchers.IO) {
                                    val outDir = File(context.filesDir, "app_files").apply { mkdirs() }
                                    val zipFile = File(outDir, "archive_${System.currentTimeMillis()}.zip")
                                    ZipOutputStream(FileOutputStream(zipFile)).use { zos ->
                                        uris.forEachIndexed { idx, uri ->
                                            val name = queryDisplayName(context, uri) ?: "file_$idx"
                                            zos.putNextEntry(ZipEntry(name))
                                            context.contentResolver.openInputStream(uri)?.use { it.copyTo(zos) }
                                            zos.closeEntry()
                                        }
                                    }
                                    saveAndRegisterOutput(zipFile, "application/zip", "Created ZIP archive")
                                    withContext(Dispatchers.Main) { status = "Compressed ${uris.size} files -> ${zipFile.name}" }
                                }
                            }
                        }
                        val zipExtractLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                            if (uri != null) {
                                scope.launch(Dispatchers.IO) {
                                    val outDir = File(context.filesDir, "app_files/extracted_${System.currentTimeMillis()}").apply { mkdirs() }
                                    var count = 0
                                    context.contentResolver.openInputStream(uri)?.use { stream ->
                                        ZipInputStream(stream).use { zis ->
                                            var entry = zis.nextEntry
                                            while (entry != null) {
                                                val safeName = entry.name.replace("..", "_")
                                                if (!entry.isDirectory) {
                                                    val out = File(outDir, File(safeName).name)
                                                    FileOutputStream(out).use { zis.copyTo(it) }
                                                    saveAndRegisterOutput(out, "*/*", "Extracted")
                                                    count++
                                                }
                                                zis.closeEntry()
                                                entry = zis.nextEntry
                                            }
                                        }
                                    }
                                    withContext(Dispatchers.Main) { status = "Extracted $count files into File Manager." }
                                }
                            }
                        }
                        LuxuryCard {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(if (activeTool == 163) "ZIP File Compression" else "ZIP File Extraction", style = MaterialTheme.typography.titleMedium, color = colors.accent)
                                Button(
                                    onClick = {
                                        if (activeTool == 163) zipCreateLauncher.launch(arrayOf("*/*"))
                                        else zipExtractLauncher.launch(arrayOf("application/zip", "application/x-zip-compressed"))
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                                ) {
                                    Text(if (activeTool == 163) "Select Files to Compress (.zip)" else "Select .zip Archive to Extract", color = colors.background, fontWeight = FontWeight.Bold)
                                }
                                if (status.isNotBlank()) Text(status, color = SuccessGreen)
                            }
                        }
                    }
                }

                165 -> { // Document Scanner -> Enhanced PDF
                    item {
                        var scannedPages by remember { mutableStateOf(listOf<Bitmap>()) }
                        var savedPdf by remember { mutableStateOf<File?>(null) }

                        val scanPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
                            if (uri != null) {
                                scope.launch(Dispatchers.IO) {
                                    val raw = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) } ?: return@launch
                                    val enhanced = enhanceDocumentBitmap(raw)
                                    withContext(Dispatchers.Main) { scannedPages = scannedPages + enhanced }
                                }
                            }
                        }

                        LuxuryCard {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Document Scanner -> Multi-Page PDF", style = MaterialTheme.typography.titleMedium, color = colors.accent)
                                Text("Add pages via Photo Picker or Camera capture, enhance contrast automatically, and compile into a PDF.", color = colors.secondaryText, style = MaterialTheme.typography.bodySmall)
                                Button(
                                    onClick = { scanPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                                ) {
                                    Text("Add & Enhance Page (${scannedPages.size} added)", color = colors.background)
                                }
                                if (scannedPages.isNotEmpty()) {
                                    Button(
                                        onClick = {
                                            scope.launch(Dispatchers.IO) {
                                                val doc = PdfDocument()
                                                scannedPages.forEachIndexed { idx, bmp ->
                                                    val info = PdfDocument.PageInfo.Builder(595, 842, idx + 1).create()
                                                    val page = doc.startPage(info)
                                                    val scaled = Bitmap.createScaledBitmap(bmp, 555, 802, true)
                                                    page.canvas.drawBitmap(scaled, 20f, 20f, null)
                                                    doc.finishPage(page)
                                                }
                                                val outDir = File(context.filesDir, "app_files").apply { mkdirs() }
                                                val pdfFile = File(outDir, "Scanned_Doc_${System.currentTimeMillis()}.pdf")
                                                FileOutputStream(pdfFile).use { doc.writeTo(it) }
                                                doc.close()
                                                saveAndRegisterOutput(pdfFile, "application/pdf", "Saved scanned PDF")
                                                withContext(Dispatchers.Main) { savedPdf = pdfFile }
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen)
                                    ) {
                                        Text("Save as Multi-Page PDF", color = colors.background, fontWeight = FontWeight.Bold)
                                    }
                                }
                                savedPdf?.let { f ->
                                    OutlinedButton(onClick = { shareFile(f, "application/pdf") }, modifier = Modifier.fillMaxWidth()) { Text("Share ${f.name}") }
                                }
                            }
                        }
                    }
                }

                166 -> { // Color Picker
                    item {
                        var red by remember { mutableIntStateOf(212) }
                        var green by remember { mutableIntStateOf(175) }
                        var blue by remember { mutableIntStateOf(55) }
                        val hex = String.format("#%02X%02X%02X", red, green, blue)
                        LuxuryCard {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Interactive Color Picker", style = MaterialTheme.typography.titleMedium, color = colors.accent)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(84.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color(red, green, blue))
                                        .border(1.dp, colors.border, RoundedCornerShape(14.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(hex, fontWeight = FontWeight.Bold, color = if ((red * 0.299 + green * 0.587 + blue * 0.114) > 150) Color.Black else Color.White)
                                }
                                Text("Red: $red", color = colors.primaryText)
                                Slider(value = red.toFloat(), onValueChange = { red = it.roundToInt() }, valueRange = 0f..255f)
                                Text("Green: $green", color = colors.primaryText)
                                Slider(value = green.toFloat(), onValueChange = { green = it.roundToInt() }, valueRange = 0f..255f)
                                Text("Blue: $blue", color = colors.primaryText)
                                Slider(value = blue.toFloat(), onValueChange = { blue = it.roundToInt() }, valueRange = 0f..255f)
                                Button(
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("Color", hex))
                                        viewModel.postStatusMessage("Copied $hex")
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                                ) {
                                    Text("Copy HEX ($hex)", color = colors.background)
                                }
                            }
                        }
                    }
                }

                167 -> { // Drawing Pad
                    item {
                        var strokes by remember { mutableStateOf(listOf<DrawStroke>()) }
                        var currentPoints by remember { mutableStateOf(listOf<Offset>()) }
                        var brushColor by remember { mutableIntStateOf(AndroidColor.rgb(212, 175, 55)) }
                        var brushSize by remember { mutableFloatStateOf(8f) }

                        LuxuryCard {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Drawing Pad", style = MaterialTheme.typography.titleMedium, color = colors.accent)
                                    TextButton(onClick = { strokes = emptyList(); currentPoints = emptyList() }) { Text("Clear") }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(
                                        AndroidColor.rgb(212, 175, 55) to "Gold",
                                        AndroidColor.WHITE to "White",
                                        AndroidColor.CYAN to "Cyan",
                                        AndroidColor.RED to "Red",
                                        AndroidColor.GREEN to "Green"
                                    ).forEach { (c, lbl) ->
                                        FilterChip(selected = brushColor == c, onClick = { brushColor = c }, label = { Text(lbl) })
                                    }
                                }
                                Slider(value = brushSize, onValueChange = { brushSize = it }, valueRange = 3f..24f)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(300.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFF101010))
                                        .border(1.dp, colors.accent, RoundedCornerShape(12.dp))
                                        .pointerInput(brushColor, brushSize) {
                                            detectDragGestures(
                                                onDragStart = { offset -> currentPoints = listOf(offset) },
                                                onDrag = { change, _ ->
                                                    change.consume()
                                                    currentPoints = currentPoints + change.position
                                                },
                                                onDragEnd = {
                                                    if (currentPoints.isNotEmpty()) {
                                                        strokes = strokes + DrawStroke(currentPoints, brushColor, brushSize)
                                                        currentPoints = emptyList()
                                                    }
                                                }
                                            )
                                        }
                                ) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        fun drawOne(pts: List<Offset>, col: Int, w: Float) {
                                            if (pts.size < 2) return
                                            val path = Path().apply {
                                                moveTo(pts.first().x, pts.first().y)
                                                pts.drop(1).forEach { lineTo(it.x, it.y) }
                                            }
                                            drawPath(path, Color(col), style = Stroke(width = w))
                                        }
                                        strokes.forEach { drawOne(it.points, it.colorArgb, it.width) }
                                        drawOne(currentPoints, brushColor, brushSize)
                                    }
                                }
                                Button(
                                    onClick = {
                                        val bmp = Bitmap.createBitmap(900, 700, Bitmap.Config.ARGB_8888)
                                        val c = AndroidCanvas(bmp)
                                        c.drawColor(AndroidColor.rgb(16, 16, 16))
                                        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
                                        strokes.forEach { st ->
                                            paint.color = st.colorArgb
                                            paint.strokeWidth = st.width
                                            for (i in 0 until st.points.size - 1) {
                                                val p1 = st.points[i]; val p2 = st.points[i + 1]
                                                c.drawLine(p1.x, p1.y, p2.x, p2.y, paint)
                                            }
                                        }
                                        val outDir = File(context.filesDir, "app_files").apply { mkdirs() }
                                        val outFile = File(outDir, "Sketch_${System.currentTimeMillis()}.png")
                                        FileOutputStream(outFile).use { bmp.compress(Bitmap.CompressFormat.PNG, 95, it) }
                                        saveAndRegisterOutput(outFile, "image/png", "Saved sketch")
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                                ) {
                                    Text("Export Sketch PNG", color = colors.background)
                                }
                            }
                        }
                    }
                }

                168 -> { // Personal QR Identity Card
                    item {
                        val payload = remember(profile) {
                            "BEGIN:VCARD\nVERSION:3.0\nFN:${profile.fullName}\nTEL:${profile.phone}\nEMAIL:${profile.email}\nORG:${BrandingConstants.MINISTRY_ENGLISH}\nNOTE:Blood ${profile.bloodGroup}\nEND:VCARD"
                        }
                        val qrBmp = remember(payload) { generateUtilityQr(payload, 520) }
                        LuxuryCard {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("Personal QR Identity Card", style = MaterialTheme.typography.titleLarge, color = colors.accent)
                                Text("${profile.fullName} • ${BrandingConstants.MINISTRY_ENGLISH}", color = colors.secondaryText, style = MaterialTheme.typography.bodySmall)
                                qrBmp?.let {
                                    Image(bitmap = it.asImageBitmap(), contentDescription = "Personal QR Code", modifier = Modifier.size(220.dp))
                                }
                                Text(profile.phone.ifBlank { "Update phone/email in Profile" }, color = colors.primaryText)
                            }
                        }
                    }
                }

                169 -> { // Random Number Generator
                    item {
                        var minVal by remember { mutableStateOf("1") }
                        var maxVal by remember { mutableStateOf("100") }
                        var countVal by remember { mutableStateOf("1") }
                        var results by remember { mutableStateOf(listOf<Int>()) }

                        LuxuryCard {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Random Number Generator", style = MaterialTheme.typography.titleMedium, color = colors.accent)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(value = minVal, onValueChange = { minVal = it }, label = { Text("Min") }, modifier = Modifier.weight(1f))
                                    OutlinedTextField(value = maxVal, onValueChange = { maxVal = it }, label = { Text("Max") }, modifier = Modifier.weight(1f))
                                    OutlinedTextField(value = countVal, onValueChange = { countVal = it }, label = { Text("Count") }, modifier = Modifier.weight(1f))
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            val lo = minVal.toIntOrNull() ?: 1
                                            val hi = maxOf(lo, maxVal.toIntOrNull() ?: 100)
                                            val cnt = (countVal.toIntOrNull() ?: 1).coerceIn(1, 50)
                                            results = List(cnt) { Random.nextInt(lo, hi + 1) }
                                        },
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                                    ) { Text("Generate", color = colors.background, fontWeight = FontWeight.Bold) }
                                    OutlinedButton(onClick = { results = listOf(Random.nextInt(1, 7)) }) { Text("Dice 1–6") }
                                }
                                if (results.isNotEmpty()) {
                                    Text(results.joinToString(", "), style = MaterialTheme.typography.headlineMedium, color = colors.accent, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                170 -> { // Unit Calculator (Price per unit comparator)
                    item {
                        var pA by remember { mutableStateOf("120") }
                        var qA by remember { mutableStateOf("500") }
                        var pB by remember { mutableStateOf("210") }
                        var qB by remember { mutableStateOf("1000") }
                        val unitA = (pA.toDoubleOrNull() ?: 0.0) / ((qA.toDoubleOrNull() ?: 1.0).coerceAtLeast(0.0001))
                        val unitB = (pB.toDoubleOrNull() ?: 0.0) / ((qB.toDoubleOrNull() ?: 1.0).coerceAtLeast(0.0001))

                        LuxuryCard {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Unit Price Calculator & Comparator", style = MaterialTheme.typography.titleMedium, color = colors.accent)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(value = pA, onValueChange = { pA = it }, label = { Text("Pack A Price") }, modifier = Modifier.weight(1f))
                                    OutlinedTextField(value = qA, onValueChange = { qA = it }, label = { Text("Pack A Qty") }, modifier = Modifier.weight(1f))
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(value = pB, onValueChange = { pB = it }, label = { Text("Pack B Price") }, modifier = Modifier.weight(1f))
                                    OutlinedTextField(value = qB, onValueChange = { qB = it }, label = { Text("Pack B Qty") }, modifier = Modifier.weight(1f))
                                }
                                ResultHighlightRow("Pack A / Unit", String.format("%.4f", unitA))
                                ResultHighlightRow("Pack B / Unit", String.format("%.4f", unitB))
                                val best = when {
                                    abs(unitA - unitB) < 1e-6 -> "Equal Value"
                                    unitA < unitB -> "Pack A is cheaper per unit"
                                    else -> "Pack B is cheaper per unit"
                                }
                                ResultHighlightRow("Verdict", best)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CameraMagnifierCard(onStatus: (String) -> Unit) {
    val colors = LocalAppColors.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasPermission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    var zoomRatio by remember { mutableFloatStateOf(0.25f) }
    var cameraRef by remember { mutableStateOf<Camera?>(null) }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPermission = granted
        if (!granted) onStatus("Camera permission denied")
    }

    LuxuryCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Live Camera Magnifier", style = MaterialTheme.typography.titleMedium, color = colors.accent)
            if (!hasPermission) {
                Button(
                    onClick = { permLauncher.launch(Manifest.permission.CAMERA) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                ) {
                    Text("Grant Camera Permission", color = colors.background)
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                        .clip(RoundedCornerShape(14.dp))
                ) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            PreviewView(ctx).also { previewView ->
                                val providerFuture = ProcessCameraProvider.getInstance(ctx)
                                providerFuture.addListener({
                                    try {
                                        val provider = providerFuture.get()
                                        val preview = Preview.Builder().build().apply {
                                            surfaceProvider = previewView.surfaceProvider
                                        }
                                        provider.unbindAll()
                                        cameraRef = provider.bindToLifecycle(
                                            lifecycleOwner,
                                            CameraSelector.DEFAULT_BACK_CAMERA,
                                            preview
                                        )
                                        cameraRef?.cameraControl?.setLinearZoom(zoomRatio)
                                    } catch (_: Exception) {}
                                }, ContextCompat.getMainExecutor(ctx))
                            }
                        }
                    )
                }
                Text("Zoom: ${(1f + zoomRatio * 7f).let { String.format("%.1fx", it) }}", color = colors.primaryText)
                Slider(
                    value = zoomRatio,
                    onValueChange = {
                        zoomRatio = it
                        cameraRef?.cameraControl?.setLinearZoom(it)
                    },
                    valueRange = 0f..1f
                )
            }
        }
    }
}

@Composable
private fun CompassCard() {
    val colors = LocalAppColors.current
    val context = LocalContext.current
    var azimuthDeg by remember { mutableFloatStateOf(0f) }
    var sensorAvailable by remember { mutableStateOf(true) }

    DisposableEffect(context) {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val rot = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        if (rot == null) {
            sensorAvailable = false
            onDispose { }
        } else {
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val rotMat = FloatArray(9)
                    val orientation = FloatArray(3)
                    SensorManager.getRotationMatrixFromVector(rotMat, event.values)
                    SensorManager.getOrientation(rotMat, orientation)
                    val deg = Math.toDegrees(orientation[0].toDouble()).toFloat()
                    azimuthDeg = (deg + 360f) % 360f
                }
                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
            }
            sm.registerListener(listener, rot, SensorManager.SENSOR_DELAY_UI)
            onDispose { sm.unregisterListener(listener) }
        }
    }

    val cardinal = when {
        azimuthDeg < 22.5f || azimuthDeg >= 337.5f -> "N"
        azimuthDeg < 67.5f -> "NE"
        azimuthDeg < 112.5f -> "E"
        azimuthDeg < 157.5f -> "SE"
        azimuthDeg < 202.5f -> "S"
        azimuthDeg < 247.5f -> "SW"
        azimuthDeg < 292.5f -> "W"
        else -> "NW"
    }

    LuxuryCard {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Magnetic Compass", style = MaterialTheme.typography.titleMedium, color = colors.accent)
            if (!sensorAvailable) {
                Text("Magnetometer / Rotation Vector sensor not detected on this device.", color = colors.secondaryText)
            }
            Text("${azimuthDeg.roundToInt()}° $cardinal", style = MaterialTheme.typography.displayMedium, color = colors.accent, fontWeight = FontWeight.Bold)
            Canvas(modifier = Modifier.size(210.dp)) {
                drawCircle(color = colors.border, style = Stroke(width = 6f))
                rotate(-azimuthDeg) {
                    drawLine(
                        color = Color.Red,
                        start = Offset(center.x, center.y),
                        end = Offset(center.x, 20f),
                        strokeWidth = 10f
                    )
                    drawLine(
                        color = colors.accent,
                        start = Offset(center.x, center.y),
                        end = Offset(center.x, size.height - 20f),
                        strokeWidth = 6f
                    )
                }
                drawCircle(color = colors.accent, radius = 12f)
            }
        }
    }
}

private fun enhanceDocumentBitmap(src: Bitmap): Bitmap {
    val result = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
    val c = AndroidCanvas(result)
    val cm = ColorMatrix().apply {
        setSaturation(0f)
        val contrast = 1.45f
        val translate = (-0.5f * contrast + 0.5f) * 255f
        postConcat(
            ColorMatrix(
                floatArrayOf(
                    contrast, 0f, 0f, 0f, translate,
                    0f, contrast, 0f, 0f, translate,
                    0f, 0f, contrast, 0f, translate,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }
    val paint = Paint().apply { colorFilter = ColorMatrixColorFilter(cm) }
    c.drawBitmap(src, 0f, 0f, paint)
    return result
}

private fun generateUtilityQr(content: String, sizePx: Int): Bitmap? {
    return try {
        val bitMatrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx)
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.RGB_565)
        for (x in 0 until sizePx) {
            for (y in 0 until sizePx) {
                bmp.setPixel(x, y, if (bitMatrix[x, y]) AndroidColor.BLACK else AndroidColor.WHITE)
            }
        }
        bmp
    } catch (_: Exception) {
        null
    }
}

private fun queryDisplayName(context: Context, uri: android.net.Uri): String? {
    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (idx >= 0 && cursor.moveToFirst()) return cursor.getString(idx)
    }
    return uri.lastPathSegment
}

private fun formatBytes(bytes: Long): String {
    return when {
        bytes >= 1024L * 1024L * 1024L -> String.format("%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0))
        bytes >= 1024L * 1024L -> String.format("%.2f MB", bytes / (1024.0 * 1024.0))
        bytes >= 1024L -> String.format("%.1f KB", bytes / 1024.0)
        else -> "$bytes B"
    }
}
