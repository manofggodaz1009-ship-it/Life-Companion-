package com.example.ui.tools

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.NoteEntity
import com.example.security.CryptoManager
import com.example.tools.ToolRegistry
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalAppColors
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.viewmodel.MainViewModel
import com.google.zxing.*
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeWriter
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.Executors
import kotlin.math.log2

@Composable
fun TextDocToolsScreen(
    initialToolId: Int,
    viewModel: MainViewModel,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalAppColors.current
    val context = LocalContext.current
    val textTools = remember { ToolRegistry.allTools.filter { it.id in 55..70 } }
    var selectedToolId by remember { mutableIntStateOf(if (initialToolId in 55..70) initialToolId else 55) }

    var inputText by remember { mutableStateOf("") }
    var compareTextB by remember { mutableStateOf("") }
    var qrInput by remember { mutableStateOf("LIFE COMPANION - ANTONY DANIEL") }
    var qrBitmap by remember { mutableStateOf<Bitmap?>(null) }

    // Scanner state
    var scannedCode by remember { mutableStateOf<String?>(null) }
    var hasCamPerm by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val camPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasCamPerm = granted
    }
    val imageScanLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val bmp = BitmapFactory.decodeStream(stream)
                    if (bmp != null) {
                        scannedCode = decodeBitmapBarcode(bmp) ?: "No QR/Barcode detected in image"
                    }
                }
            } catch (e: Exception) {
                scannedCode = "Scan error: ${e.localizedMessage}"
            }
        }
    }

    // Secure text storage
    val allNotes by viewModel.notes.collectAsStateWithLifecycle()
    val secureNotes = remember(allNotes) { allNotes.filter { it.category == "SECURE_TEXT" } }
    var secTitle by remember { mutableStateOf("") }
    var secBody by remember { mutableStateOf("") }

    // Password generator & strength checker
    var pwdLength by remember { mutableFloatStateOf(16f) }
    var incUpper by remember { mutableStateOf(true) }
    var incDigits by remember { mutableStateOf(true) }
    var incSymbols by remember { mutableStateOf(true) }
    var generatedPwd by remember { mutableStateOf(CryptoManager.generateStrongPassword(16)) }
    var pwdCheckInput by remember { mutableStateOf("") }

    val activeTool = textTools.find { it.id == selectedToolId } ?: textTools.first()

    ToolScreenScaffold(
        title = "${activeTool.id}. ${activeTool.title}",
        subtitle = "16 Text, QR, Barcode & Password Tools",
        isFavorite = isFavorite,
        onToggleFavorite = onToggleFavorite,
        onBack = onBack
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(textTools, key = { it.id }) { tool ->
                    FilterChip(
                        selected = selectedToolId == tool.id,
                        onClick = { selectedToolId = tool.id },
                        label = { Text("${tool.id}. ${tool.title}") }
                    )
                }
            }

            when (selectedToolId) {
                in 55..63 -> {
                    LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = inputText,
                                onValueChange = { inputText = it },
                                label = { Text("Enter or paste text") },
                                minLines = 5,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { inputText = inputText.uppercase() }) { Text("UPPER") }
                                OutlinedButton(onClick = { inputText = inputText.lowercase() }) { Text("lower") }
                                OutlinedButton(onClick = {
                                    inputText = inputText.trim().replace(Regex("[ \\t]+"), " ").replace(Regex("\\n{3,}"), "\n\n")
                                }) { Text("Clean") }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = {
                                    inputText = inputText.lines().distinct().joinToString("\n")
                                }) { Text("Remove Dupes") }
                                OutlinedButton(onClick = {
                                    inputText = inputText.lines().sorted().joinToString("\n")
                                }) { Text("Sort A-Z") }
                                OutlinedButton(onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("Text", inputText))
                                    viewModel.postStatusMessage("Copied to clipboard")
                                }) { Text("Copy") }
                            }
                            HorizontalDivider(color = colors.border)
                            val words = inputText.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.size
                            val chars = inputText.length
                            val charsNoSpace = inputText.count { !it.isWhitespace() }
                            val sentences = inputText.split(Regex("[.!?]+")).filter { it.isNotBlank() }.size
                            val paragraphs = inputText.split(Regex("\\n\\s*\\n")).filter { it.isNotBlank() }.size
                            ResultHighlightRow("Words", "$words")
                            ResultHighlightRow("Characters (with spaces)", "$chars")
                            ResultHighlightRow("Characters (no spaces)", "$charsNoSpace")
                            ResultHighlightRow("Sentences", "$sentences")
                            ResultHighlightRow("Paragraphs", "$paragraphs")
                        }
                    }
                }
                64 -> {
                    LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(value = inputText, onValueChange = { inputText = it }, label = { Text("Original Text (A)") }, minLines = 4, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = compareTextB, onValueChange = { compareTextB = it }, label = { Text("Modified Text (B)") }, minLines = 4, modifier = Modifier.fillMaxWidth())
                            val linesA = inputText.lines()
                            val linesB = compareTextB.lines()
                            val maxLines = maxOf(linesA.size, linesB.size)
                            val diffs = (0 until maxLines).mapNotNull { idx ->
                                val a = linesA.getOrNull(idx)
                                val b = linesB.getOrNull(idx)
                                if (a != b) "Line ${idx + 1}: '${a ?: "<empty>"}' -> '${b ?: "<empty>"}'" else null
                            }
                            HorizontalDivider(color = colors.border)
                            ResultHighlightRow("Exact Match", if (inputText == compareTextB) "Yes" else "No (${diffs.size} diff lines)")
                            diffs.take(15).forEach { Text(it, color = colors.secondaryText, style = MaterialTheme.typography.bodySmall) }
                        }
                    }
                }
                65 -> {
                    LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("AES-256-GCM Keystore Encrypted Notes", color = colors.accent, fontWeight = FontWeight.Bold)
                            OutlinedTextField(value = secTitle, onValueChange = { secTitle = it }, label = { Text("Title") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = secBody, onValueChange = { secBody = it }, label = { Text("Confidential Text") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                            Button(
                                onClick = {
                                    if (secTitle.isNotBlank() && secBody.isNotBlank()) {
                                        viewModel.saveNote(NoteEntity(title = secTitle.trim(), content = secBody, category = "SECURE_TEXT", isEncrypted = true))
                                        secTitle = ""; secBody = ""
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Encrypt & Store", color = colors.background) }
                        }
                    }
                    secureNotes.forEach { note ->
                        var revealed by remember { mutableStateOf(false) }
                        LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(note.title, color = colors.accent, fontWeight = FontWeight.Bold)
                                    Row {
                                        TextButton(onClick = { revealed = !revealed }) { Text(if (revealed) "Hide" else "Decrypt") }
                                        IconButton(onClick = { viewModel.deleteNote(note.id) }) { Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = colors.secondaryText) }
                                    }
                                }
                                Text(if (revealed) viewModel.decryptNoteContent(note) else "•••••••••••••••••••• (AES-GCM)", color = colors.primaryText)
                            }
                        }
                    }
                }
                66 -> {
                    LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedTextField(value = qrInput, onValueChange = { qrInput = it }, label = { Text("Text, URL, or Contact") }, modifier = Modifier.fillMaxWidth())
                            Button(
                                onClick = { if (qrInput.isNotBlank()) qrBitmap = generateQrBitmap(qrInput, 512) },
                                colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Generate QR Code", color = colors.background, fontWeight = FontWeight.Bold) }
                            qrBitmap?.let { bmp ->
                                Image(bitmap = bmp.asImageBitmap(), contentDescription = "Generated QR Code", modifier = Modifier.size(220.dp))
                                OutlinedButton(onClick = {
                                    val file = File(context.cacheDir, "qr_code_${System.currentTimeMillis()}.png")
                                    FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "image/png"
                                        putExtra(Intent.EXTRA_STREAM, uri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(intent, "Share QR Code"))
                                }) {
                                    Icon(Icons.Filled.Share, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Share QR PNG")
                                }
                            }
                        }
                    }
                }
                67, 68 -> {
                    LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(if (selectedToolId == 67) "QR Code Scanner" else "Barcode & QR Scanner", color = colors.accent, fontWeight = FontWeight.Bold)
                            if (hasCamPerm) {
                                Box(modifier = Modifier.fillMaxWidth().height(260.dp)) {
                                    BarcodeCameraPreview(onDetected = { code -> scannedCode = code })
                                }
                            } else {
                                Button(
                                    onClick = { camPermLauncher.launch(Manifest.permission.CAMERA) },
                                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                                ) { Text("Grant Camera Permission", color = colors.background) }
                            }
                            OutlinedButton(
                                onClick = { imageScanLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Or Pick Image to Scan (Photo Picker)") }

                            scannedCode?.let { code ->
                                HorizontalDivider(color = colors.border)
                                Text("Detected Result:", style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
                                Text(code, color = colors.accent, fontWeight = FontWeight.Bold)
                                Button(onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("Scanned", code))
                                    viewModel.postStatusMessage("Copied scanned value")
                                }) { Text("Copy Scanned Text") }
                            }
                        }
                    }
                }
                69 -> {
                    LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Length: ${pwdLength.toInt()}", color = colors.primaryText)
                            Slider(value = pwdLength, onValueChange = { pwdLength = it }, valueRange = 8f..32f)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                FilterChip(selected = incUpper, onClick = { incUpper = !incUpper }, label = { Text("A-Z") })
                                FilterChip(selected = incDigits, onClick = { incDigits = !incDigits }, label = { Text("0-9") })
                                FilterChip(selected = incSymbols, onClick = { incSymbols = !incSymbols }, label = { Text("!@#\$") })
                            }
                            Text(generatedPwd, fontFamily = JetBrainsMonoFontFamily, color = colors.accent, style = MaterialTheme.typography.titleMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { generatedPwd = CryptoManager.generateStrongPassword(pwdLength.toInt(), incUpper, true, incDigits, incSymbols) },
                                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                                    modifier = Modifier.weight(1f)
                                ) { Text("Generate", color = colors.background) }
                                OutlinedButton(onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("Password", generatedPwd))
                                    viewModel.postStatusMessage("Copied password")
                                }, modifier = Modifier.weight(1f)) { Text("Copy") }
                            }
                        }
                    }
                }
                70 -> {
                    LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(value = pwdCheckInput, onValueChange = { pwdCheckInput = it }, label = { Text("Test Password Strength") }, modifier = Modifier.fillMaxWidth())
                            val entropy = estimateEntropy(pwdCheckInput)
                            val (label, col) = when {
                                entropy < 35 -> "Weak" to ErrorRed
                                entropy < 60 -> "Moderate" to WarningAmber
                                entropy < 80 -> "Strong" to colors.accent
                                else -> "Very Strong" to SuccessGreen
                            }
                            LinearProgressIndicator(
                                progress = { (entropy / 100.0).toFloat().coerceIn(0f, 1f) },
                                color = col,
                                modifier = Modifier.fillMaxWidth().height(8.dp)
                            )
                            ResultHighlightRow("Strength Rating", label)
                            ResultHighlightRow("Estimated Entropy", "${entropy.toInt()} bits")
                            ResultHighlightRow("Length", "${pwdCheckInput.length} chars")
                        }
                    }
                }
            }
        }
    }
}

fun generateQrBitmap(content: String, size: Int = 512): Bitmap {
    val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, size, size)
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.RGB_565)
    for (x in 0 until size) {
        for (y in 0 until size) {
            bmp.setPixel(x, y, if (matrix[x, y]) AndroidColor.BLACK else AndroidColor.WHITE)
        }
    }
    return bmp
}

private fun decodeBitmapBarcode(bmp: Bitmap): String? {
    val intArray = IntArray(bmp.width * bmp.height)
    bmp.getPixels(intArray, 0, bmp.width, 0, 0, bmp.width, bmp.height)
    val source = RGBLuminanceSource(bmp.width, bmp.height, intArray)
    val binaryBitmap = BinaryBitmap(HybridBinarizer(source))
    return try {
        MultiFormatReader().decode(binaryBitmap).text
    } catch (_: Exception) {
        null
    }
}

@Composable
private fun BarcodeCameraPreview(onDetected: (String) -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val executor = remember { Executors.newSingleThreadExecutor() }
    val reader = remember { MultiFormatReader() }

    DisposableEffect(Unit) {
        onDispose { executor.shutdown() }
    }

    AndroidView(
        factory = { ctx ->
            val previewView = PreviewView(ctx)
            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
            cameraProviderFuture.addListener({
                val provider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val analysis = ImageAnalysis.Builder()
                    .setTargetResolution(Size(640, 480))
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                analysis.setAnalyzer(executor) { imageProxy ->
                    try {
                        val buffer = imageProxy.planes[0].buffer
                        val bytes = ByteArray(buffer.remaining())
                        buffer.get(bytes)
                        val source = PlanarYUVLuminanceSource(
                            bytes,
                            imageProxy.width,
                            imageProxy.height,
                            0,
                            0,
                            imageProxy.width,
                            imageProxy.height,
                            false
                        )
                        val result = reader.decodeWithState(BinaryBitmap(HybridBinarizer(source)))
                        onDetected(result.text)
                    } catch (_: Exception) {
                        // Frame did not contain barcode
                    } finally {
                        reader.reset()
                        imageProxy.close()
                    }
                }
                try {
                    provider.unbindAll()
                    provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis)
                } catch (_: Exception) {}
            }, ContextCompat.getMainExecutor(ctx))
            previewView
        },
        modifier = Modifier.fillMaxSize()
    )
}

private fun estimateEntropy(pwd: String): Double {
    if (pwd.isEmpty()) return 0.0
    var pool = 0
    if (pwd.any { it.isLowerCase() }) pool += 26
    if (pwd.any { it.isUpperCase() }) pool += 26
    if (pwd.any { it.isDigit() }) pool += 10
    if (pwd.any { !it.isLetterOrDigit() }) pool += 32
    return if (pool == 0) 0.0 else pwd.length * log2(pool.toDouble())
}
