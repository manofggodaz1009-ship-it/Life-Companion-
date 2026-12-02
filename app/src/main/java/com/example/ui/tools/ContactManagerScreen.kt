package com.example.ui.tools

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ContactEntity
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.LocalAppColors
import com.example.viewmodel.MainViewModel
import java.io.File

/**
 * Complete Contact Manager (Tools 71–85):
 * Create, Edit, Delete, Import, Export, Groups, Favorites, Search, Duplicate Detection,
 * Backup, Restore, Sharing, Notes, Emergency Contacts, VCF Import/Export.
 * STRICTLY NO outgoing calls, dialer, or call execution!
 */
@Composable
fun ContactManagerScreen(
    viewModel: MainViewModel,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalAppColors.current
    val context = LocalContext.current
    val contacts by viewModel.contacts.collectAsStateWithLifecycle()
    val groups by viewModel.contactGroups.collectAsStateWithLifecycle()

    var searchQuery by remember { mutableStateOf("") }
    var selectedGroup by remember { mutableStateOf("All") }
    var showFavoritesOnly by remember { mutableStateOf(false) }
    var showEmergencyOnly by remember { mutableStateOf(false) }
    var showDuplicatesOnly by remember { mutableStateOf(false) }

    var editingContact by remember { mutableStateOf<ContactEntity?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showAddGroupDialog by remember { mutableStateOf(false) }

    val vcfExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/vcard")) { uri ->
        if (uri != null) {
            val vcf = buildVcf(contacts)
            context.contentResolver.openOutputStream(uri)?.use { it.write(vcf.toByteArray(Charsets.UTF_8)) }
            viewModel.postStatusMessage("Exported ${contacts.size} contacts to VCF")
        }
    }

    val vcfImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText() ?: ""
            val imported = parseVcf(raw)
            imported.forEach { viewModel.saveContact(it) }
            viewModel.postStatusMessage("Imported ${imported.size} contacts from VCF")
        }
    }

    val readContactsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            val cursor = context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER
                ),
                null,
                null,
                null
            )
            var count = 0
            cursor?.use { c ->
                val nameIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                while (c.moveToNext() && count < 200) {
                    val name = c.getString(nameIdx) ?: continue
                    val num = c.getString(numIdx) ?: ""
                    if (contacts.none { it.name.equals(name, ignoreCase = true) && it.phone == num }) {
                        viewModel.saveContact(ContactEntity(name = name, phone = num, groupName = "Imported"))
                        count++
                    }
                }
            }
            viewModel.postStatusMessage("Imported $count device contacts")
        } else {
            viewModel.postStatusMessage("Contacts permission denied")
        }
    }

    val duplicatePhones = remember(contacts) {
        contacts.groupBy { it.phone.filter { ch -> ch.isDigit() } }
            .filter { it.key.isNotEmpty() && it.value.size > 1 }
            .keys
    }

    val filtered = remember(contacts, searchQuery, selectedGroup, showFavoritesOnly, showEmergencyOnly, showDuplicatesOnly) {
        contacts.filter { c ->
            val q = searchQuery.trim().lowercase()
            val matchesQ = q.isEmpty() || c.name.lowercase().contains(q) || c.phone.contains(q) || c.notes.lowercase().contains(q)
            val matchesGrp = selectedGroup == "All" || c.groupName == selectedGroup
            val matchesFav = !showFavoritesOnly || c.isFavorite
            val matchesEmg = !showEmergencyOnly || c.isEmergency
            val matchesDup = !showDuplicatesOnly || duplicatePhones.contains(c.phone.filter { it.isDigit() })
            matchesQ && matchesGrp && matchesFav && matchesEmg && matchesDup
        }
    }

    ToolScreenScaffold(
        title = "Contact Manager (71–85)",
        subtitle = "Directory, VCF Backup & Emergency Contacts (No Calling)",
        isFavorite = isFavorite,
        onToggleFavorite = onToggleFavorite,
        onBack = onBack,
        actions = {
            IconButton(onClick = { showCreateDialog = true }) {
                Icon(Icons.Filled.PersonAdd, contentDescription = "Add Contact", tint = colors.accent)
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
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                label = { Text("Search contacts & notes...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item { FilterChip(selected = selectedGroup == "All", onClick = { selectedGroup = "All" }, label = { Text("All (${contacts.size})") }) }
                item { FilterChip(selected = showFavoritesOnly, onClick = { showFavoritesOnly = !showFavoritesOnly }, label = { Text("Favorites") }) }
                item { FilterChip(selected = showEmergencyOnly, onClick = { showEmergencyOnly = !showEmergencyOnly }, label = { Text("Emergency") }) }
                item { FilterChip(selected = showDuplicatesOnly, onClick = { showDuplicatesOnly = !showDuplicatesOnly }, label = { Text("Duplicates (${duplicatePhones.size})") }) }
                items(groups, key = { it.id }) { g ->
                    FilterChip(selected = selectedGroup == g.name, onClick = { selectedGroup = g.name }, label = { Text(g.name) })
                }
                item {
                    AssistChip(onClick = { showAddGroupDialog = true }, label = { Text("+ Group") })
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    OutlinedButton(onClick = {
                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED) {
                            readContactsLauncher.launch(Manifest.permission.READ_CONTACTS)
                        } else {
                            readContactsLauncher.launch(Manifest.permission.READ_CONTACTS)
                        }
                    }) { Text("Import Device") }
                }
                item {
                    OutlinedButton(onClick = { vcfImportLauncher.launch(arrayOf("text/vcard", "text/x-vcard", "*/*")) }) {
                        Text("Import VCF")
                    }
                }
                item {
                    OutlinedButton(onClick = { vcfExportLauncher.launch("life_companion_contacts.vcf") }) {
                        Text("Export / Backup VCF")
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(filtered, key = { it.id }) { contact ->
                    LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(contact.name, color = colors.primaryText, fontWeight = FontWeight.Bold)
                                        if (contact.isEmergency) {
                                            Text("SOS", color = ErrorRed, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    Text(contact.phone, color = colors.accent, style = MaterialTheme.typography.bodyMedium)
                                    if (contact.email.isNotBlank()) {
                                        Text(contact.email, color = colors.secondaryText, style = MaterialTheme.typography.bodySmall)
                                    }
                                    Text("Group: ${contact.groupName}", color = colors.secondaryText, style = MaterialTheme.typography.labelSmall)
                                    if (contact.notes.isNotBlank()) {
                                        Text("Note: ${contact.notes}", color = colors.secondaryText, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                Row {
                                    IconButton(onClick = {
                                        viewModel.saveContact(contact.copy(isFavorite = !contact.isFavorite))
                                    }) {
                                        Icon(
                                            if (contact.isFavorite) Icons.Filled.Star else Icons.Filled.StarOutline,
                                            contentDescription = "Favorite",
                                            tint = colors.accent
                                        )
                                    }
                                    IconButton(onClick = {
                                        val vcfFile = File(context.cacheDir, "${contact.name.replace(" ", "_")}.vcf")
                                        vcfFile.writeText(buildVcf(listOf(contact)))
                                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", vcfFile)
                                        val share = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/vcard"
                                            putExtra(Intent.EXTRA_STREAM, uri)
                                            putExtra(Intent.EXTRA_TEXT, "${contact.name}\n${contact.phone}\n${contact.email}")
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(Intent.createChooser(share, "Share Contact"))
                                    }) {
                                        Icon(Icons.Filled.Share, contentDescription = "Share", tint = colors.secondaryText)
                                    }
                                    IconButton(onClick = { editingContact = contact }) {
                                        Icon(Icons.Filled.Edit, contentDescription = "Edit", tint = colors.accent)
                                    }
                                    IconButton(onClick = { viewModel.deleteContact(contact.id) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = ErrorRed)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog || editingContact != null) {
        val base = editingContact
        var name by remember(base) { mutableStateOf(base?.name ?: "") }
        var phone by remember(base) { mutableStateOf(base?.phone ?: "") }
        var email by remember(base) { mutableStateOf(base?.email ?: "") }
        var group by remember(base) { mutableStateOf(base?.groupName ?: "General") }
        var notes by remember(base) { mutableStateOf(base?.notes ?: "") }
        var isEmergency by remember(base) { mutableStateOf(base?.isEmergency ?: false) }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false; editingContact = null },
            containerColor = colors.cardBackground,
            title = { Text(if (base == null) "Create Contact" else "Edit Contact", color = colors.accent) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone Number") }, singleLine = true)
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true)
                    OutlinedTextField(value = group, onValueChange = { group = it }, label = { Text("Group") }, singleLine = true)
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") })
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Emergency Contact", color = colors.primaryText)
                        Switch(checked = isEmergency, onCheckedChange = { isEmergency = it })
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        viewModel.saveContact(
                            (base ?: ContactEntity(name = "", phone = "")).copy(
                                name = name.trim(),
                                phone = phone.trim(),
                                email = email.trim(),
                                groupName = group.ifBlank { "General" },
                                notes = notes.trim(),
                                isEmergency = isEmergency
                            )
                        )
                        showCreateDialog = false; editingContact = null
                    }
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false; editingContact = null }) { Text("Cancel") }
            }
        )
    }

    if (showAddGroupDialog) {
        var gName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddGroupDialog = false },
            containerColor = colors.cardBackground,
            title = { Text("New Contact Group", color = colors.accent) },
            text = { OutlinedTextField(value = gName, onValueChange = { gName = it }, label = { Text("Group Name") }, singleLine = true) },
            confirmButton = {
                Button(onClick = {
                    if (gName.isNotBlank()) {
                        viewModel.addContactGroup(gName)
                        showAddGroupDialog = false
                    }
                }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showAddGroupDialog = false }) { Text("Cancel") } }
        )
    }
}

private fun buildVcf(list: List<ContactEntity>): String = buildString {
    list.forEach { c ->
        appendLine("BEGIN:VCARD")
        appendLine("VERSION:3.0")
        appendLine("FN:${c.name}")
        if (c.phone.isNotBlank()) appendLine("TEL;TYPE=CELL:${c.phone}")
        if (c.email.isNotBlank()) appendLine("EMAIL:${c.email}")
        if (c.notes.isNotBlank()) appendLine("NOTE:${c.notes}")
        appendLine("CATEGORIES:${c.groupName}")
        appendLine("END:VCARD")
    }
}

private fun parseVcf(raw: String): List<ContactEntity> {
    val result = mutableListOf<ContactEntity>()
    val cards = raw.split("BEGIN:VCARD")
    for (card in cards) {
        if (!card.contains("END:VCARD")) continue
        var name = ""
        var phone = ""
        var email = ""
        var note = ""
        var group = "Imported"
        card.lines().forEach { line ->
            when {
                line.startsWith("FN:") -> name = line.removePrefix("FN:").trim()
                line.startsWith("TEL") -> phone = line.substringAfter(":").trim()
                line.startsWith("EMAIL") -> email = line.substringAfter(":").trim()
                line.startsWith("NOTE:") -> note = line.removePrefix("NOTE:").trim()
                line.startsWith("CATEGORIES:") -> group = line.removePrefix("CATEGORIES:").trim().ifBlank { "Imported" }
            }
        }
        if (name.isNotBlank()) {
            result.add(ContactEntity(name = name, phone = phone, email = email, notes = note, groupName = group))
        }
    }
    return result
}
