package com.example.ui.tools

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppFileEntity
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.LocalAppColors
import com.example.viewmodel.MainViewModel
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun FileManagerScreen(
    viewModel: MainViewModel,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalAppColors.current
    val context = LocalContext.current
    val allFiles by viewModel.appFiles.collectAsStateWithLifecycle()
    val storage by viewModel.storageStats.collectAsStateWithLifecycle()

    var currentFolder by remember { mutableStateOf("root") }
    var searchQuery by remember { mutableStateOf("") }
    var sortBy by remember { mutableStateOf("NAME") } // NAME, SIZE, DATE
    var filterMode by remember { mutableStateOf("ALL") } // ALL, FAVORITE, RECENT, PRIVATE, PDF, IMAGE, VCF
    var showCreateFolder by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<AppFileEntity?>(null) }
    var moveTarget by remember { mutableStateOf<AppFileEntity?>(null) }
    var infoTarget by remember { mutableStateOf<AppFileEntity?>(null) }
    var previewImageFile by remember { mutableStateOf<AppFileEntity?>(null) }
    var previewPdfFile by remember { mutableStateOf<AppFileEntity?>(null) }

    val safImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            var name = "file_${System.currentTimeMillis()}"
            context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (c.moveToFirst() && idx >= 0) name = c.getString(idx) ?: name
            }
            val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
            viewModel.importFileToManager(uri, name, mime, currentFolder, isPrivate = filterMode == "PRIVATE")
        }
    }

    val photoImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val name = "image_${System.currentTimeMillis()}.jpg"
            viewModel.importFileToManager(uri, name, "image/jpeg", currentFolder, isPrivate = filterMode == "PRIVATE")
        }
    }

    val displayed = remember(allFiles, currentFolder, searchQuery, sortBy, filterMode) {
        val q = searchQuery.trim().lowercase()
        val base = allFiles.filter { f ->
            val matchFilter = when (filterMode) {
                "FAVORITE" -> f.isFavorite
                "RECENT" -> !f.isFolder
                "PRIVATE" -> f.isPrivate
                "PDF" -> f.name.endsWith(".pdf", true) || f.mimeType.contains("pdf")
                "IMAGE" -> f.mimeType.startsWith("image/") || f.name.endsWith(".png", true) || f.name.endsWith(".jpg", true)
                "VCF" -> f.name.endsWith(".vcf", true)
                else -> if (q.isEmpty()) f.folderPath == currentFolder else true
            }
            val matchSearch = q.isEmpty() || f.name.lowercase().contains(q)
            matchFilter && matchSearch
        }
        when (sortBy) {
            "SIZE" -> base.sortedByDescending { it.sizeBytes }
            "DATE" -> base.sortedByDescending { it.createdAt }
            else -> base.sortedWith(compareByDescending<AppFileEntity> { it.isFolder }.thenBy { it.name.lowercase() })
        }
    }

    ToolScreenScaffold(
        title = "File Manager (86–105)",
        subtitle = "SAF Storage • Built-in Image & PDF Viewers • Folder Org",
        isFavorite = isFavorite,
        onToggleFavorite = onToggleFavorite,
        onBack = onBack,
        actions = {
            IconButton(onClick = { showCreateFolder = true }) {
                Icon(Icons.Filled.CreateNewFolder, contentDescription = "Create Folder", tint = colors.accent)
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Storage Analysis Card
            LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("App Storage: ${formatSize(storage.usedAppBytes)}", color = colors.accent, fontWeight = FontWeight.Bold)
                        Text("Device Free: ${formatSize(storage.freeDeviceBytes)}", color = colors.secondaryText, style = MaterialTheme.typography.bodySmall)
                    }
                    Text("${allFiles.size} items", color = colors.primaryText, style = MaterialTheme.typography.titleSmall)
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                label = { Text("Search files & folders...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("ALL", "FAVORITE", "RECENT", "PRIVATE", "PDF", "IMAGE", "VCF").forEach { mode ->
                    item {
                        FilterChip(selected = filterMode == mode, onClick = { filterMode = mode }, label = { Text(mode) })
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(
                    onClick = { safImportLauncher.launch(arrayOf("*/*")) },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Import Document", color = colors.background)
                }
                OutlinedButton(
                    onClick = { photoImportLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Import Photo")
                }
                TextButton(onClick = {
                    sortBy = when (sortBy) { "NAME" -> "SIZE"; "SIZE" -> "DATE"; else -> "NAME" }
                }) { Text("Sort: $sortBy", color = colors.accent) }
            }

            if (currentFolder != "root" && filterMode == "ALL") {
                TextButton(onClick = { currentFolder = "root" }) {
                    Text("← Back to root (Currently in: $currentFolder)", color = colors.accent)
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(displayed, key = { it.id }) { file ->
                    LuxuryCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            when {
                                file.isFolder -> currentFolder = file.name
                                file.mimeType.startsWith("image/") || file.name.endsWith(".png", true) || file.name.endsWith(".jpg", true) -> {
                                    viewModel.updateAppFile(file.copy(lastOpenedAt = System.currentTimeMillis()))
                                    previewImageFile = file
                                }
                                file.mimeType.contains("pdf") || file.name.endsWith(".pdf", true) -> {
                                    viewModel.updateAppFile(file.copy(lastOpenedAt = System.currentTimeMillis()))
                                    previewPdfFile = file
                                }
                                else -> infoTarget = file
                            }
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = when {
                                    file.isFolder -> Icons.Filled.Folder
                                    file.mimeType.contains("pdf") || file.name.endsWith(".pdf", true) -> Icons.Filled.PictureAsPdf
                                    file.mimeType.startsWith("image/") -> Icons.Filled.Image
                                    else -> Icons.Filled.InsertDriveFile
                                },
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(30.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(file.name, color = colors.primaryText, fontWeight = FontWeight.SemiBold)
                                Text(
                                    if (file.isFolder) "Folder • ${file.folderPath}" else "${formatSize(file.sizeBytes)} • ${file.folderPath}",
                                    color = colors.secondaryText,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            IconButton(onClick = { viewModel.updateAppFile(file.copy(isFavorite = !file.isFavorite)) }) {
                                Icon(if (file.isFavorite) Icons.Filled.Star else Icons.Filled.StarOutline, contentDescription = "Fav", tint = colors.accent)
                            }
                            if (!file.isFolder) {
                                IconButton(onClick = {
                                    val f = File(file.path)
                                    if (f.exists()) {
                                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f)
                                        val share = Intent(Intent.ACTION_SEND).apply {
                                            type = file.mimeType
                                            putExtra(Intent.EXTRA_STREAM, uri)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(Intent.createChooser(share, "Share File"))
                                    }
                                }) {
                                    Icon(Icons.Filled.Share, contentDescription = "Share", tint = colors.secondaryText)
                                }
                            }
                            IconButton(onClick = { infoTarget = file }) {
                                Icon(Icons.Filled.MoreVert, contentDescription = "Options", tint = colors.secondaryText)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateFolder) {
        var folderName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateFolder = false },
            containerColor = colors.cardBackground,
            title = { Text("Create Folder", color = colors.accent) },
            text = { OutlinedTextField(value = folderName, onValueChange = { folderName = it }, label = { Text("Folder Name") }, singleLine = true) },
            confirmButton = {
                Button(onClick = {
                    if (folderName.isNotBlank()) {
                        viewModel.createFolder(folderName, currentFolder, isPrivate = filterMode == "PRIVATE")
                        showCreateFolder = false
                    }
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showCreateFolder = false }) { Text("Cancel") } }
        )
    }

    infoTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { infoTarget = null },
            containerColor = colors.cardBackground,
            title = { Text(target.name, color = colors.accent) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Size: ${formatSize(target.sizeBytes)}", color = colors.primaryText)
                    Text("MIME: ${target.mimeType}", color = colors.secondaryText)
                    Text("Folder: ${target.folderPath}", color = colors.secondaryText)
                    Text("Private: ${if (target.isPrivate) "Yes" else "No"}", color = colors.secondaryText)
                    Text("Created: ${SimpleDateFormat("dd MMM yyyy HH:mm", Locale.US).format(Date(target.createdAt))}", color = colors.secondaryText)
                    HorizontalDivider(color = colors.border)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { renameTarget = target; infoTarget = null }) { Text("Rename") }
                        TextButton(onClick = { moveTarget = target; infoTarget = null }) { Text("Move") }
                        if (!target.isFolder) {
                            TextButton(onClick = { viewModel.copyAppFile(target, currentFolder); infoTarget = null }) { Text("Copy") }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.deleteAppFile(target); infoTarget = null }) { Text("Delete", color = ErrorRed) }
            },
            dismissButton = {
                TextButton(onClick = { infoTarget = null }) { Text("Close") }
            }
        )
    }

    renameTarget?.let { target ->
        var newName by remember { mutableStateOf(target.name) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = colors.cardBackground,
            title = { Text("Rename", color = colors.accent) },
            text = { OutlinedTextField(value = newName, onValueChange = { newName = it }, singleLine = true) },
            confirmButton = {
                Button(onClick = {
                    if (newName.isNotBlank()) {
                        viewModel.updateAppFile(target.copy(name = newName.trim()))
                        renameTarget = null
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { renameTarget = null }) { Text("Cancel") } }
        )
    }

    moveTarget?.let { target ->
        var destFolder by remember { mutableStateOf(target.folderPath) }
        AlertDialog(
            onDismissRequest = { moveTarget = null },
            containerColor = colors.cardBackground,
            title = { Text("Move to Folder", color = colors.accent) },
            text = { OutlinedTextField(value = destFolder, onValueChange = { destFolder = it }, label = { Text("Folder Name (or root)") }, singleLine = true) },
            confirmButton = {
                Button(onClick = {
                    viewModel.updateAppFile(target.copy(folderPath = destFolder.ifBlank { "root" }))
                    moveTarget = null
                }) { Text("Move") }
            },
            dismissButton = { TextButton(onClick = { moveTarget = null }) { Text("Cancel") } }
        )
    }

    previewImageFile?.let { imgFile ->
        val bmp = remember(imgFile.path) { BitmapFactory.decodeFile(imgFile.path) }
        AlertDialog(
            onDismissRequest = { previewImageFile = null },
            containerColor = colors.cardBackground,
            title = { Text(imgFile.name, color = colors.accent) },
            text = {
                if (bmp != null) {
                    Image(bitmap = bmp.asImageBitmap(), contentDescription = imgFile.name, modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp))
                } else {
                    Text("Unable to decode image", color = ErrorRed)
                }
            },
            confirmButton = { TextButton(onClick = { previewImageFile = null }) { Text("Close") } }
        )
    }

    previewPdfFile?.let { pdfFile ->
        val pages = remember(pdfFile.path) { renderPdfPages(File(pdfFile.path)) }
        AlertDialog(
            onDismissRequest = { previewPdfFile = null },
            containerColor = colors.cardBackground,
            title = { Text("${pdfFile.name} (${pages.size} pages)", color = colors.accent) },
            text = {
                if (pages.isEmpty()) {
                    Text("Unable to render PDF file.", color = ErrorRed)
                } else {
                    Column(modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        pages.forEachIndexed { idx, bmp ->
                            Text("Page ${idx + 1}", style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
                            Image(bitmap = bmp.asImageBitmap(), contentDescription = "PDF Page ${idx + 1}", modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { previewPdfFile = null }) { Text("Close") } }
        )
    }
}

fun formatSize(bytes: Long): String {
    return when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> "${bytes / 1024} KB"
        bytes < 1024 * 1024 * 1024 -> String.format(Locale.US, "%.1f MB", bytes / (1024f * 1024f))
        else -> String.format(Locale.US, "%.2f GB", bytes / (1024f * 1024f * 1024f))
    }
}

fun renderPdfPages(file: File, maxPages: Int = 10): List<Bitmap> {
    if (!file.exists()) return emptyList()
    val result = mutableListOf<Bitmap>()
    return try {
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                val count = minOf(renderer.pageCount, maxPages)
                for (i in 0 until count) {
                    renderer.openPage(i).use { page ->
                        val bmp = Bitmap.createBitmap(page.width.coerceAtLeast(1), page.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(android.graphics.Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        result.add(bmp)
                    }
                }
            }
        }
        result
    } catch (_: Exception) {
        emptyList()
    }
}
