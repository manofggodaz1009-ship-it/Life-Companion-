package com.example.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.cloud.EBookCloudItem
import com.example.cloud.EBookRepository
import com.example.data.EBookEntity
import com.example.localization.BrandingConstants
import com.example.localization.LocalStrings
import com.example.ui.theme.LocalAppColors
import com.example.ui.theme.SuccessGreen
import com.example.ui.tools.LuxuryCard
import com.example.viewmodel.MainViewModel
import java.io.File

@Composable
fun EBooksScreen(
    viewModel: MainViewModel,
    userId: String?,
    userDisplayName: String?,
    onOpenAuth: () -> Unit
) {
    val colors = LocalAppColors.current
    val strings = LocalStrings.current
    val context = LocalContext.current

    val settings by viewModel.settings.collectAsState()
    val localEBooks by viewModel.localEBooks.collectAsState()
    val profile by viewModel.userProfile.collectAsState()
    val effectiveOwnerName = userDisplayName?.ifBlank { null } ?: profile.fullName.ifBlank { BrandingConstants.OWNER_NAME }

    // Sub-tab: 0 = My Library, 1 = Public Library
    var activeSegment by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }

    // Upload metadata dialog state
    var pendingUploadUri by remember { mutableStateOf<Uri?>(null) }
    var pendingUploadMime by remember { mutableStateOf("application/pdf") }
    var uploadTitle by remember { mutableStateOf("") }
    var uploadAuthor by remember { mutableStateOf(effectiveOwnerName) }
    var uploadCategory by remember { mutableStateOf("Spiritual") }
    var uploadDesc by remember { mutableStateOf("") }
    var uploadIsPublic by remember { mutableStateOf(false) }
    var uploadToCloud by remember { mutableStateOf(userId != null) }

    // Write e-book dialog state
    var showWriteDialog by remember { mutableStateOf(false) }
    var writeTitle by remember { mutableStateOf("") }
    var writeAuthor by remember { mutableStateOf(effectiveOwnerName) }
    var writeCategory by remember { mutableStateOf("Spiritual") }
    var writeDesc by remember { mutableStateOf("") }
    var writeBody by remember { mutableStateOf("") }
    var writeIsPublic by remember { mutableStateOf(false) }
    var writePublishToCloud by remember { mutableStateOf(userId != null) }

    // Reader dialog state
    var readingTitle by remember { mutableStateOf<String?>(null) }
    var readingAuthor by remember { mutableStateOf("") }
    var readingMime by remember { mutableStateOf("text/plain") }
    var readingText by remember { mutableStateOf("") }
    var readingFile by remember { mutableStateOf<File?>(null) }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            var fileName = "Untitled E-Book"
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) {
                    fileName = cursor.getString(idx) ?: fileName
                }
            }
            val mime = context.contentResolver.getType(uri) ?: when {
                fileName.endsWith(".pdf", ignoreCase = true) -> "application/pdf"
                fileName.endsWith(".epub", ignoreCase = true) -> "application/epub+zip"
                else -> "text/plain"
            }
            pendingUploadUri = uri
            pendingUploadMime = mime
            uploadTitle = fileName.substringBeforeLast(".")
            uploadAuthor = effectiveOwnerName
            uploadDesc = ""
            uploadIsPublic = false
            uploadToCloud = userId != null
        }
    }

    val categories = listOf("All", "Bookmarked", "Spiritual", "Study", "Biography", "Tech", "General")

    // Cloud Public Feed when authenticated
    val cloudPublicBooks: List<EBookCloudItem> = if (userId != null) {
        val repo = remember(userId) { EBookRepository(context) }
        val items by repo.observePublicEBooks().collectAsState(initial = emptyList())
        items
    } else {
        emptyList()
    }

    val filteredLocal = remember(localEBooks, searchQuery, selectedCategory, settings.bookmarkedEBooks) {
        localEBooks.filter { b ->
            val q = searchQuery.trim().lowercase()
            val matchQ = q.isEmpty() || b.title.lowercase().contains(q) || b.author.lowercase().contains(q) || b.description.lowercase().contains(q)
            val matchCat = when (selectedCategory) {
                "All" -> true
                "Bookmarked" -> settings.bookmarkedEBooks.contains(b.id)
                else -> b.category.equals(selectedCategory, ignoreCase = true)
            }
            matchQ && matchCat
        }
    }

    val filteredCloudPublic = remember(cloudPublicBooks, searchQuery, selectedCategory, settings.bookmarkedEBooks) {
        cloudPublicBooks.filter { b ->
            val q = searchQuery.trim().lowercase()
            val matchQ = q.isEmpty() || b.title.lowercase().contains(q) || b.author.lowercase().contains(q) || b.description.lowercase().contains(q)
            val matchCat = when (selectedCategory) {
                "All" -> true
                "Bookmarked" -> settings.bookmarkedEBooks.contains(b.id)
                else -> b.category.equals(selectedCategory, ignoreCase = true)
            }
            matchQ && matchCat
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp)
    ) {
        item {
            LuxuryCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                strings.tabEBooks,
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.accent,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "${localEBooks.size} Local • ${cloudPublicBooks.size} Public Cloud",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.secondaryText
                            )
                        }
                        Surface(
                            color = colors.accent.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.4f))
                        ) {
                            Icon(
                                Icons.Filled.MenuBook,
                                contentDescription = strings.tabEBooks,
                                tint = colors.accent,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                filePicker.launch(arrayOf("application/pdf", "text/plain", "application/epub+zip"))
                            },
                            modifier = Modifier.weight(1f).testTag("upload_ebook_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Filled.UploadFile, contentDescription = null, tint = colors.background)
                            Spacer(Modifier.width(6.dp))
                            Text(strings.uploadEBook, color = colors.background, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }

                        OutlinedButton(
                            onClick = {
                                writeTitle = ""
                                writeAuthor = effectiveOwnerName
                                writeDesc = ""
                                writeBody = ""
                                writeIsPublic = false
                                writePublishToCloud = userId != null
                                showWriteDialog = true
                            },
                            modifier = Modifier.weight(1f).testTag("write_ebook_btn"),
                            border = BorderStroke(1.dp, colors.accent),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Filled.EditNote, contentDescription = null, tint = colors.accent)
                            Spacer(Modifier.width(6.dp))
                            Text("Write Book", color = colors.accent, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                    }
                }
            }
        }

        // My Library vs Public Library switch
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = activeSegment == 0,
                    onClick = { activeSegment = 0 },
                    label = { Text("${strings.myLibrary} (${localEBooks.size})") },
                    leadingIcon = { Icon(Icons.Filled.LibraryBooks, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.weight(1f).testTag("ebooks_tab_my"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colors.accent,
                        selectedLabelColor = colors.background
                    )
                )
                FilterChip(
                    selected = activeSegment == 1,
                    onClick = { activeSegment = 1 },
                    label = { Text("${strings.publicLibrary} (${cloudPublicBooks.size})") },
                    leadingIcon = { Icon(Icons.Filled.Public, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.weight(1f).testTag("ebooks_tab_public"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colors.accent,
                        selectedLabelColor = colors.background
                    )
                )
            }
        }

        // Search & Category filter
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text(strings.search) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = colors.accent) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("ebook_search_input")
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(categories) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.accent,
                                selectedLabelColor = colors.background
                            )
                        )
                    }
                }
            }
        }

        if (activeSegment == 0) {
            if (filteredLocal.isEmpty()) {
                item {
                    LuxuryCard {
                        Column(
                            Modifier.fillMaxWidth().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.MenuBook, contentDescription = null, tint = colors.accent, modifier = Modifier.size(44.dp))
                            Text(strings.noItemsYet, color = colors.secondaryText)
                            Text(
                                "Upload PDF, EPUB, or TXT e-books and toggle Public or Private anytime.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.secondaryText
                            )
                        }
                    }
                }
            } else {
                items(filteredLocal, key = { it.id }) { book ->
                    val isPublic = book.visibility == "PUBLIC"
                    LuxuryCard {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(book.title, style = MaterialTheme.typography.titleMedium, color = colors.primaryText, fontWeight = FontWeight.Bold)
                                    Text("${book.author} • ${book.category}", style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                                }
                                Surface(
                                    color = if (isPublic) SuccessGreen.copy(alpha = 0.18f) else colors.accent.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = if (isPublic) "PUBLIC" else "PRIVATE",
                                        color = if (isPublic) SuccessGreen else colors.accent,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            if (book.description.isNotBlank()) {
                                Text(book.description, style = MaterialTheme.typography.bodySmall, color = colors.secondaryText, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }

                            val fmt = when (book.mimeType) {
                                "application/pdf" -> "PDF"
                                "application/epub+zip" -> "EPUB"
                                else -> "TXT"
                            }
                            Text(
                                "$fmt • ${formatFileBytes(book.fileSizeBytes)}" + if (book.isSyncedToCloud) " • Cloud Synced" else " • Local Only",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.secondaryText
                            )

                            // Public / Private Visibility Toggle Row
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(colors.elevatedSurface, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(
                                        imageVector = if (isPublic) Icons.Filled.Public else Icons.Filled.Lock,
                                        contentDescription = null,
                                        tint = if (isPublic) SuccessGreen else colors.accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        if (isPublic) strings.publicVisibility else strings.privateVisibility,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.primaryText
                                    )
                                }
                                Switch(
                                    checked = isPublic,
                                    onCheckedChange = {
                                        viewModel.toggleLocalEBookVisibility(book, userId, effectiveOwnerName)
                                    },
                                    modifier = Modifier.testTag("toggle_vis_${book.id}")
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = {
                                        readingTitle = book.title
                                        readingAuthor = book.author
                                        readingMime = book.mimeType
                                        readingText = book.textContent
                                        readingFile = if (book.localFilePath.isNotBlank()) File(book.localFilePath) else null
                                    },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                                ) {
                                    Icon(Icons.Filled.AutoStories, contentDescription = null, tint = colors.background, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Read", color = colors.background, fontWeight = FontWeight.Bold)
                                }

                                if (userId != null && !book.isSyncedToCloud) {
                                    OutlinedButton(
                                        onClick = { viewModel.publishLocalEBookToCloud(book, userId, effectiveOwnerName) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Publish", maxLines = 1)
                                    }
                                }

                                val isBookmarked = settings.bookmarkedEBooks.contains(book.id)
                                IconButton(onClick = { viewModel.toggleEBookBookmark(book.id) }) {
                                    Icon(
                                        imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                        contentDescription = "Bookmark",
                                        tint = colors.accent
                                    )
                                }

                                IconButton(onClick = {
                                    val shareBody = buildString {
                                        append("E-Book: ${book.title}\nBy ${book.author}\nCategory: ${book.category}\n")
                                        if (book.description.isNotBlank()) append("\n${book.description}\n")
                                        if (book.textContent.isNotBlank()) append("\n${book.textContent.take(1500)}")
                                    }
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, book.title)
                                        putExtra(Intent.EXTRA_TEXT, shareBody)
                                    }
                                    context.startActivity(Intent.createChooser(intent, strings.share))
                                }) {
                                    Icon(Icons.Filled.Share, contentDescription = strings.share, tint = colors.accent)
                                }

                                IconButton(onClick = { viewModel.deleteLocalEBook(book) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Public Cloud Library Tab
            if (userId == null) {
                item {
                    LuxuryCard {
                        Column(
                            Modifier.fillMaxWidth().padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.Public, contentDescription = null, tint = colors.accent, modifier = Modifier.size(44.dp))
                            Text("Sign In to Browse & Publish Public E-Books", style = MaterialTheme.typography.titleMedium, color = colors.accent)
                            Text(
                                "Sign in with Google or Phone OTP to view all public community e-books and publish your own e-books for everyone.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.secondaryText
                            )
                            Button(
                                onClick = onOpenAuth,
                                colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Sign In (Google / Phone OTP)", color = colors.background, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else if (filteredCloudPublic.isEmpty()) {
                item {
                    LuxuryCard {
                        Column(
                            Modifier.fillMaxWidth().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Public, contentDescription = null, tint = colors.accent, modifier = Modifier.size(40.dp))
                            Text("No public e-books shared yet.", color = colors.secondaryText)
                            Text("Switch any book in My Library to PUBLIC to share it with everyone!", style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                        }
                    }
                }
            } else {
                items(filteredCloudPublic, key = { it.id }) { cloudBook ->
                    val isMine = cloudBook.ownerUid == userId
                    LuxuryCard {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(cloudBook.title, style = MaterialTheme.typography.titleMedium, color = colors.primaryText, fontWeight = FontWeight.Bold)
                                    Text("${cloudBook.author} • Shared by ${cloudBook.ownerName}", style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                                }
                                Surface(color = SuccessGreen.copy(alpha = 0.18f), shape = RoundedCornerShape(8.dp)) {
                                    Text("PUBLIC", color = SuccessGreen, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                }
                            }
                            if (cloudBook.description.isNotBlank()) {
                                Text(cloudBook.description, style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = {
                                        val bytes = cloudBook.decodeBytes()
                                        if (cloudBook.mimeType == "application/pdf" && bytes.isNotEmpty()) {
                                            val cachePdf = File(context.cacheDir, "pub_${cloudBook.id}.pdf")
                                            cachePdf.writeBytes(bytes)
                                            readingTitle = cloudBook.title
                                            readingAuthor = cloudBook.author
                                            readingMime = "application/pdf"
                                            readingText = ""
                                            readingFile = cachePdf
                                        } else {
                                            readingTitle = cloudBook.title
                                            readingAuthor = cloudBook.author
                                            readingMime = "text/plain"
                                            readingText = if (bytes.isNotEmpty()) String(bytes, Charsets.UTF_8) else cloudBook.description
                                            readingFile = null
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                                ) {
                                    Icon(Icons.Filled.AutoStories, contentDescription = null, tint = colors.background, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Read Now", color = colors.background, fontWeight = FontWeight.Bold)
                                }
                                if (isMine) {
                                    OutlinedButton(onClick = { viewModel.toggleCloudEBookVisibility(cloudBook.id, cloudBook.visibility) }) {
                                        Text("Make Private")
                                    }
                                    IconButton(onClick = { viewModel.deleteCloudEBook(cloudBook.id) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Upload File Metadata Dialog
    if (pendingUploadUri != null) {
        AlertDialog(
            onDismissRequest = { pendingUploadUri = null },
            containerColor = colors.cardBackground,
            title = { Text(strings.uploadEBook, color = colors.accent, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = uploadTitle, onValueChange = { uploadTitle = it }, label = { Text("Book Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = uploadAuthor, onValueChange = { uploadAuthor = it }, label = { Text("Author") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = uploadCategory, onValueChange = { uploadCategory = it }, label = { Text("Category") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = uploadDesc, onValueChange = { uploadDesc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth(), maxLines = 3)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(if (uploadIsPublic) strings.publicVisibility else strings.privateVisibility, color = colors.primaryText)
                        Switch(checked = uploadIsPublic, onCheckedChange = { uploadIsPublic = it })
                    }
                    if (userId != null) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Upload to Cloud Firestore", color = colors.primaryText)
                            Switch(checked = uploadToCloud, onCheckedChange = { uploadToCloud = it })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val uri = pendingUploadUri ?: return@Button
                        viewModel.importLocalEBook(
                            uri = uri,
                            title = uploadTitle,
                            author = uploadAuthor,
                            category = uploadCategory,
                            description = uploadDesc,
                            mimeType = pendingUploadMime,
                            visibility = if (uploadIsPublic) "PUBLIC" else "PRIVATE",
                            ownerUid = userId,
                            ownerName = effectiveOwnerName,
                            publishToCloud = uploadToCloud && userId != null
                        )
                        pendingUploadUri = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                ) { Text(strings.save, color = colors.background, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { pendingUploadUri = null }) { Text(strings.cancel) }
            }
        )
    }

    // Write New Text E-Book Dialog
    if (showWriteDialog) {
        AlertDialog(
            onDismissRequest = { showWriteDialog = false },
            containerColor = colors.cardBackground,
            title = { Text("Create New E-Book", color = colors.accent, fontWeight = FontWeight.Bold) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = writeTitle, onValueChange = { writeTitle = it }, label = { Text("Book Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = writeAuthor, onValueChange = { writeAuthor = it }, label = { Text("Author") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = writeCategory, onValueChange = { writeCategory = it }, label = { Text("Category") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = writeDesc, onValueChange = { writeDesc = it }, label = { Text("Summary") }, modifier = Modifier.fillMaxWidth(), maxLines = 2)
                    OutlinedTextField(value = writeBody, onValueChange = { writeBody = it }, label = { Text("Book Content") }, modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp), maxLines = 8)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(if (writeIsPublic) strings.publicVisibility else strings.privateVisibility, color = colors.primaryText)
                        Switch(checked = writeIsPublic, onCheckedChange = { writeIsPublic = it })
                    }
                    if (userId != null) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Publish to Cloud Firestore", color = colors.primaryText)
                            Switch(checked = writePublishToCloud, onCheckedChange = { writePublishToCloud = it })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = writeTitle.isNotBlank() && writeBody.isNotBlank(),
                    onClick = {
                        viewModel.createTextEBook(
                            title = writeTitle,
                            author = writeAuthor,
                            category = writeCategory,
                            description = writeDesc,
                            bodyText = writeBody,
                            visibility = if (writeIsPublic) "PUBLIC" else "PRIVATE",
                            ownerUid = userId,
                            ownerName = effectiveOwnerName,
                            publishToCloud = writePublishToCloud && userId != null
                        )
                        showWriteDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                ) { Text(strings.save, color = colors.background, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showWriteDialog = false }) { Text(strings.cancel) }
            }
        )
    }

    // Built-in PDF / Text E-Book Reader Dialog
    readingTitle?.let { bookTitle ->
        EBookReaderDialog(
            title = bookTitle,
            author = readingAuthor,
            mimeType = readingMime,
            textContent = readingText,
            file = readingFile,
            onDismiss = { readingTitle = null }
        )
    }
}

@Composable
private fun EBookReaderDialog(
    title: String,
    author: String,
    mimeType: String,
    textContent: String,
    file: File?,
    onDismiss: () -> Unit
) {
    val colors = LocalAppColors.current
    var pdfPageIdx by remember { mutableIntStateOf(0) }
    var pdfPageCount by remember { mutableIntStateOf(0) }
    var renderedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var pdfError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(file, pdfPageIdx, mimeType) {
        if (mimeType == "application/pdf" && file != null && file.exists()) {
            try {
                ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        pdfPageCount = renderer.pageCount
                        if (renderer.pageCount > 0) {
                            val safeIdx = pdfPageIdx.coerceIn(0, renderer.pageCount - 1)
                            renderer.openPage(safeIdx).use { page ->
                                val w = (page.width * 2).coerceAtMost(1400)
                                val h = (page.height * 2).coerceAtMost(2000)
                                val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                                bmp.eraseColor(android.graphics.Color.WHITE)
                                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                renderedBitmap = bmp
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                pdfError = e.localizedMessage ?: "Unable to render PDF"
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            color = colors.cardBackground,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.4f))
        ) {
            Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.titleMedium, color = colors.accent, fontWeight = FontWeight.Bold)
                        Text("By $author", style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close Reader", tint = colors.primaryText)
                    }
                }
                HorizontalDivider(color = colors.border)

                if (mimeType == "application/pdf") {
                    pdfError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    renderedBitmap?.let { bmp ->
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = title,
                            modifier = Modifier.weight(1f).fillMaxWidth()
                        )
                    } ?: Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        if (pdfError == null) CircularProgressIndicator(color = colors.accent)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(enabled = pdfPageIdx > 0, onClick = { pdfPageIdx-- }) { Text("Prev") }
                        Text("Page ${if (pdfPageCount == 0) 0 else pdfPageIdx + 1} / $pdfPageCount", color = colors.primaryText)
                        OutlinedButton(enabled = pdfPageIdx < pdfPageCount - 1, onClick = { pdfPageIdx++ }) { Text("Next") }
                    }
                } else {
                    val resolvedText = remember(file, textContent) {
                        if (textContent.isNotBlank()) textContent
                        else if (file != null && file.exists()) {
                            try { file.readText() } catch (_: Exception) { "Binary EPUB/Archive file saved locally." }
                        } else "No text content available."
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(8.dp)
                    ) {
                        Text(resolvedText, color = colors.primaryText, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
    }
}

private fun formatFileBytes(bytes: Long): String {
    return when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> "${bytes / 1024L} KB"
        else -> String.format("%.2f MB", bytes / (1024.0 * 1024.0))
    }
}
