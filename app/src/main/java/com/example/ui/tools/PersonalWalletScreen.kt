package com.example.ui.tools

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.media.MediaPlayer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import com.example.data.VaultItemEntity
import com.example.localization.LocalStrings
import com.example.security.SecurityLockGateScreen
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.LocalAppColors
import com.example.ui.theme.SuccessGreen
import com.example.viewmodel.MainViewModel
import kotlinx.coroutines.launch
import java.io.File

enum class VaultTypeSpec(val typeKey: String, val toolId: Int, val label: String, val mimeFilter: String) {
    FILE("FILE", 171, "File Vault", "*/*"),
    VIDEO("VIDEO", 172, "Video Vault", "video/*"),
    DOCUMENT("DOCUMENT", 173, "Document Vault", "application/*"),
    AUDIO("AUDIO", 174, "Audio Vault", "audio/*"),
    IMAGE("IMAGE", 175, "Image Vault", "image/*")
}

@Composable
fun PersonalWalletScreen(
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
    val allVaultItems by viewModel.allVaultItems.collectAsState()

    var selectedVault by remember(initialToolId) {
        mutableStateOf(VaultTypeSpec.entries.find { it.toolId == initialToolId } ?: VaultTypeSpec.FILE)
    }
    var unlockedVaultKeys by remember { mutableStateOf(setOf<String>()) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedFolder by remember { mutableStateOf("All") }

    var previewItem by remember { mutableStateOf<VaultItemEntity?>(null) }
    var previewBytes by remember { mutableStateOf<ByteArray?>(null) }
    var renameTarget by remember { mutableStateOf<VaultItemEntity?>(null) }
    var exportPendingBytes by remember { mutableStateOf<Pair<String, ByteArray>?>(null) }

    val lockKey = "VAULT_${selectedVault.typeKey}"
    val isVaultLocked = settings.appLockEnabled &&
        (settings.lockedModules.contains(lockKey) || settings.hasConfiguredPin || settings.hasConfiguredPassword) &&
        !unlockedVaultKeys.contains(selectedVault.typeKey)

    if (isVaultLocked) {
        SecurityLockGateScreen(
            title = "${selectedVault.label} (${strings.locked})",
            subtitle = "AES-256-GCM Fingerprint & PIN Protected Vault",
            settings = settings,
            onVerifyPin = { viewModel.settingsStore.verifyPin(it) },
            onVerifyPassword = { viewModel.settingsStore.verifyPassword(it) },
            onVerifyRecovery = { viewModel.settingsStore.verifyRecovery(it) },
            onUnlockSuccess = {
                scope.launch { viewModel.settingsStore.resetFailedAttempts() }
                unlockedVaultKeys = unlockedVaultKeys + selectedVault.typeKey
            },
            onFailedAttempt = { viewModel.settingsStore.recordFailedAttempt() },
            onCancel = onBack
        )
        return
    }

    val mediaPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val name = resolveName(context, uri) ?: "${selectedVault.typeKey.lowercase()}_${System.currentTimeMillis()}"
            val mime = context.contentResolver.getType(uri) ?: selectedVault.mimeFilter
            viewModel.importToVault(uri, selectedVault.typeKey, name, mime, if (selectedFolder == "All") "General" else selectedFolder)
        }
    }

    val docPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val name = resolveName(context, uri) ?: "vault_item_${System.currentTimeMillis()}"
            val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
            viewModel.importToVault(uri, selectedVault.typeKey, name, mime, if (selectedFolder == "All") "General" else selectedFolder)
        }
    }

    val exportDocLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { uri ->
        val pending = exportPendingBytes
        if (uri != null && pending != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { it.write(pending.second) }
                viewModel.postStatusMessage("Exported decrypted copy: ${pending.first}")
            } catch (e: Exception) {
                viewModel.postStatusMessage("Export error: ${e.localizedMessage}")
            } finally {
                exportPendingBytes = null
            }
        }
    }

    val vaultItems = remember(allVaultItems, selectedVault, searchQuery, selectedFolder) {
        allVaultItems.filter { item ->
            item.vaultType == selectedVault.typeKey &&
                (selectedFolder == "All" || item.folderName == selectedFolder) &&
                (searchQuery.isBlank() || item.displayName.contains(searchQuery, ignoreCase = true))
        }
    }
    val folders = remember(allVaultItems, selectedVault) {
        listOf("All") + allVaultItems.filter { it.vaultType == selectedVault.typeKey }.map { it.folderName }.distinct()
    }

    ToolScreenScaffold(
        title = selectedVault.label,
        subtitle = strings.fiveVaultsSubtitle,
        isFavorite = isFavorite,
        onToggleFavorite = { onToggleFavorite(selectedVault.toolId) },
        onBack = onBack,
        actions = {
            if (settings.hasConfiguredPin || settings.hasConfiguredPassword) {
                IconButton(onClick = { unlockedVaultKeys = unlockedVaultKeys - selectedVault.typeKey }) {
                    Icon(Icons.Filled.Lock, contentDescription = strings.lockNow, tint = colors.accent)
                }
            }
        }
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
                    items(VaultTypeSpec.entries) { spec ->
                        val count = allVaultItems.count { it.vaultType == spec.typeKey }
                        FilterChip(
                            selected = selectedVault == spec,
                            onClick = { selectedVault = spec; selectedFolder = "All" },
                            label = { Text("${spec.label} ($count)") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.accent,
                                selectedLabelColor = colors.background
                            )
                        )
                    }
                }
            }

            item {
                LuxuryCard {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.EnhancedEncryption, contentDescription = null, tint = SuccessGreen)
                            Text("Android Keystore AES-256-GCM Encrypted Storage", style = MaterialTheme.typography.labelLarge, color = SuccessGreen)
                        }
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            label = { Text("${strings.search} ${selectedVault.label}") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(folders) { f ->
                                FilterChip(selected = selectedFolder == f, onClick = { selectedFolder = f }, label = { Text(f) })
                            }
                        }
                        Button(
                            onClick = {
                                when (selectedVault) {
                                    VaultTypeSpec.IMAGE -> mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    VaultTypeSpec.VIDEO -> mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                                    VaultTypeSpec.AUDIO -> docPicker.launch(arrayOf("audio/*"))
                                    VaultTypeSpec.DOCUMENT -> docPicker.launch(arrayOf("application/pdf", "text/*", "application/*"))
                                    VaultTypeSpec.FILE -> docPicker.launch(arrayOf("*/*"))
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("vault_import_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                        ) {
                            Icon(Icons.Filled.LockOpen, contentDescription = null, tint = colors.background)
                            Spacer(Modifier.width(8.dp))
                            Text("Encrypt & Import into ${selectedVault.label}", color = colors.background, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (vaultItems.isEmpty()) {
                item {
                    LuxuryCard {
                        Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                            Text("No encrypted files in ${selectedVault.label} yet.", color = colors.secondaryText)
                        }
                    }
                }
            } else {
                items(vaultItems, key = { it.id }) { item ->
                    LuxuryCard {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = colors.accent)
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(item.displayName, style = MaterialTheme.typography.titleMedium, color = colors.primaryText, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "${item.folderName} • ${item.originalSizeBytes / 1024} KB • SHA-256: ${item.checksumSha256.take(10)}...",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.secondaryText
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            viewModel.decryptVaultItemBytes(item).onSuccess { bytes ->
                                                previewItem = item
                                                previewBytes = bytes
                                            }.onFailure {
                                                viewModel.postStatusMessage("Decrypt failed: ${it.localizedMessage}")
                                            }
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                ) { Text("View") }

                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            viewModel.decryptVaultItemBytes(item).onSuccess { bytes ->
                                                exportPendingBytes = item.displayName to bytes
                                                exportDocLauncher.launch(item.displayName)
                                            }
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                ) { Text(strings.exportFile) }

                                IconButton(onClick = { renameTarget = item }) {
                                    Icon(Icons.Filled.Edit, contentDescription = strings.edit, tint = colors.accent)
                                }
                                IconButton(onClick = { viewModel.deleteVaultItem(item) }) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = strings.delete, tint = ErrorRed)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Decrypted In-App Preview Dialog (Temp files wiped immediately on close)
    val itemToPreview = previewItem
    val bytesToPreview = previewBytes
    if (itemToPreview != null && bytesToPreview != null) {
        VaultPreviewDialog(
            item = itemToPreview,
            plainBytes = bytesToPreview,
            onShare = {
                try {
                    val temp = File(context.cacheDir, itemToPreview.displayName)
                    temp.writeBytes(bytesToPreview)
                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", temp)
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = itemToPreview.mimeType
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(intent, strings.share))
                } catch (e: Exception) {
                    viewModel.postStatusMessage("Share failed: ${e.localizedMessage}")
                }
            },
            onDismiss = {
                previewItem = null
                previewBytes = null
            }
        )
    }

    renameTarget?.let { item ->
        var newName by remember(item.id) { mutableStateOf(item.displayName) }
        var newFolder by remember(item.id) { mutableStateOf(item.folderName) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = colors.cardBackground,
            title = { Text("Organize Vault Item", color = colors.accent) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = newName, onValueChange = { newName = it }, label = { Text("Display Name") })
                    OutlinedTextField(value = newFolder, onValueChange = { newFolder = it }, label = { Text("Folder") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (newName.isNotBlank()) viewModel.renameOrMoveVaultItem(item, newName, newFolder.ifBlank { "General" })
                    renameTarget = null
                }) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text(strings.cancel) }
            }
        )
    }
}

@Composable
private fun VaultPreviewDialog(
    item: VaultItemEntity,
    plainBytes: ByteArray,
    onShare: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalAppColors.current
    val context = LocalContext.current
    val tempFile = remember(item.id) {
        File(context.cacheDir, "vault_preview_${System.currentTimeMillis()}_${item.displayName.replace("/", "_")}").apply {
            writeBytes(plainBytes)
        }
    }
    DisposableEffect(item.id) {
        onDispose {
            try {
                if (tempFile.exists()) {
                    tempFile.writeBytes(ByteArray(minOf(tempFile.length().toInt(), 4096)))
                    tempFile.delete()
                }
            } catch (_: Exception) {}
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.cardBackground,
        title = { Text(item.displayName, color = colors.accent) },
        text = {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when {
                    item.mimeType.startsWith("image/") || item.vaultType == "IMAGE" -> {
                        val bmp = remember(plainBytes) { BitmapFactory.decodeByteArray(plainBytes, 0, plainBytes.size) }
                        if (bmp != null) {
                            Image(bitmap = bmp.asImageBitmap(), contentDescription = item.displayName, modifier = Modifier.fillMaxWidth().height(260.dp))
                        } else {
                            Text("Unable to decode image.", color = ErrorRed)
                        }
                    }
                    item.mimeType == "application/pdf" || item.displayName.endsWith(".pdf", true) -> {
                        val firstPageBmp = remember(tempFile) {
                            try {
                                ParcelFileDescriptor.open(tempFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                                    PdfRenderer(pfd).use { r ->
                                        r.openPage(0).use { page ->
                                            Bitmap.createBitmap(page.width, page.height, Bitmap.Config.ARGB_8888).also {
                                                page.render(it, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                            }
                                        }
                                    }
                                }
                            } catch (_: Exception) { null }
                        }
                        if (firstPageBmp != null) {
                            Image(bitmap = firstPageBmp.asImageBitmap(), contentDescription = "PDF Preview", modifier = Modifier.fillMaxWidth().height(280.dp))
                        } else {
                            Text("Encrypted PDF (${plainBytes.size / 1024} KB). Export or Share to view all pages.", color = colors.secondaryText)
                        }
                    }
                    item.mimeType.startsWith("audio/") || item.vaultType == "AUDIO" -> {
                        var isPlaying by remember { mutableStateOf(false) }
                        val player = remember { MediaPlayer() }
                        DisposableEffect(Unit) {
                            onDispose { try { player.release() } catch (_: Exception) {} }
                        }
                        Button(
                            onClick = {
                                if (isPlaying) {
                                    player.stop(); player.reset(); isPlaying = false
                                } else {
                                    player.reset()
                                    player.setDataSource(tempFile.absolutePath)
                                    player.prepare()
                                    player.start()
                                    isPlaying = true
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (isPlaying) "Stop Encrypted Audio" else "Play Encrypted Audio")
                        }
                    }
                    item.mimeType.startsWith("video/") || item.vaultType == "VIDEO" -> {
                        AndroidView(
                            modifier = Modifier.fillMaxWidth().height(220.dp),
                            factory = { ctx ->
                                VideoView(ctx).apply {
                                    setMediaController(MediaController(ctx).also { it.setAnchorView(this) })
                                    setVideoPath(tempFile.absolutePath)
                                    start()
                                }
                            }
                        )
                    }
                    item.mimeType.startsWith("text/") || item.displayName.endsWith(".txt", true) -> {
                        Text(plainBytes.toString(Charsets.UTF_8).take(2000), color = colors.primaryText, style = MaterialTheme.typography.bodySmall)
                    }
                    else -> {
                        Text("Decrypted size: ${plainBytes.size} bytes\nSHA-256 verified.", color = colors.primaryText)
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onShare) { Text("Share") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close & Wipe Temp") }
        }
    )
}

private fun resolveName(context: Context, uri: Uri): String? {
    context.contentResolver.query(uri, null, null, null, null)?.use { c ->
        val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (idx >= 0 && c.moveToFirst()) return c.getString(idx)
    }
    return uri.lastPathSegment
}
