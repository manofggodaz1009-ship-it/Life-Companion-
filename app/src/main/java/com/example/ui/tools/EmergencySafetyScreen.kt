package com.example.ui.tools

import android.Manifest
import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.ContactEntity
import com.example.data.TaskEntity
import com.example.localization.LocalStrings
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.LocalAppColors
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.viewmodel.MainViewModel

@Composable
fun EmergencySafetyScreen(
    initialToolId: Int,
    viewModel: MainViewModel,
    isFavorite: Boolean,
    onToggleFavorite: (Int) -> Unit,
    onOpenTool: (Int) -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalAppColors.current
    val strings = LocalStrings.current
    val context = LocalContext.current

    val profile by viewModel.userProfile.collectAsState()
    val contacts by viewModel.contacts.collectAsState()
    val tasks by viewModel.tasks.collectAsState()
    val appFiles by viewModel.appFiles.collectAsState()

    var activeTool by remember(initialToolId) { mutableIntStateOf(initialToolId.coerceIn(141, 149)) }

    val toolTabs = listOf(
        141 to "SOS Card",
        142 to "Contacts",
        143 to "Medical",
        144 to "Blood Group",
        145 to "Family",
        146 to "Checklist",
        147 to "Location Share",
        148 to "Docs Access",
        149 to "SOS Message"
    )

    // Editable profile fields buffered locally
    var bloodGroup by remember(profile.bloodGroup) { mutableStateOf(profile.bloodGroup) }
    var medicalInfo by remember(profile.medicalInfo) { mutableStateOf(profile.medicalInfo) }
    var emergencyInstructions by remember(profile.emergencyInstructions) { mutableStateOf(profile.emergencyInstructions) }
    var familyInfo by remember(profile.familyInfo) { mutableStateOf(profile.familyInfo) }
    var address by remember(profile.address) { mutableStateOf(profile.address) }

    // Location state (user-triggered only)
    var latLonText by remember { mutableStateOf<String?>(null) }
    var locationStatus by remember { mutableStateOf("Tap Fetch GPS Coordinates when needed. Nothing is sent automatically.") }

    fun shareText(title: String, body: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }

    fun copyText(label: String, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
        viewModel.postStatusMessage(strings.copied)
    }

    @SuppressLint("MissingPermission")
    fun fetchCurrentLocation() {
        val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!hasFine && !hasCoarse) {
            locationStatus = strings.errorPermissionDenied
            return
        }
        try {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            val providers = lm.getProviders(true)
            var best: Location? = null
            for (p in providers) {
                val loc = lm.getLastKnownLocation(p) ?: continue
                if (best == null || loc.accuracy < best.accuracy) best = loc
            }
            if (best != null) {
                val lat = String.format("%.6f", best.latitude)
                val lon = String.format("%.6f", best.longitude)
                latLonText = "$lat, $lon"
                locationStatus = "Coordinates ready: $lat, $lon (Accuracy ~${best.accuracy.toInt()}m)"
            } else {
                locationStatus = "No cached GPS fix available yet. Ensure device Location is turned on."
            }
        } catch (e: Exception) {
            locationStatus = "Unable to read location: ${e.localizedMessage}"
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        if (perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        ) {
            fetchCurrentLocation()
        } else {
            locationStatus = strings.errorPermissionDenied
        }
    }

    ToolScreenScaffold(
        title = toolTabs.find { it.first == activeTool }?.second ?: strings.catEmergency,
        subtitle = "Tools 141–149 • User-Controlled Safety Suite",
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
                    items(toolTabs) { (id, label) ->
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

            // Safety Policy Notice
            item {
                LuxuryCard {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Filled.Shield, contentDescription = null, tint = WarningAmber)
                        Text(
                            "Offline-safe & user-initiated: No automatic calls or messages are ever placed without your explicit share action.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText
                        )
                    }
                }
            }

            when (activeTool) {
                141 -> { // Emergency Info Card
                    item {
                        val emergencyContacts = contacts.filter { it.isEmergency }
                        val cardSummary = buildString {
                            appendLine("=== EMERGENCY INFO CARD ===")
                            appendLine("Name: ${profile.fullName}")
                            appendLine("Phone: ${profile.phone.ifBlank { "Not set" }}")
                            appendLine("Blood Group: ${profile.bloodGroup.ifBlank { "Not set" }}")
                            appendLine("Medical Info: ${profile.medicalInfo.ifBlank { "None recorded" }}")
                            appendLine("Instructions: ${profile.emergencyInstructions.ifBlank { "None" }}")
                            appendLine("Family: ${profile.familyInfo.ifBlank { "Not set" }}")
                            appendLine("Address: ${profile.address.ifBlank { "Not set" }}")
                            if (emergencyContacts.isNotEmpty()) {
                                appendLine("Emergency Contacts:")
                                emergencyContacts.forEach { appendLine("- ${it.name}: ${it.phone}") }
                            }
                        }
                        LuxuryCard {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.MedicalInformation, contentDescription = null, tint = ErrorRed)
                                    Spacer(Modifier.width(8.dp))
                                    Text("ICE — ${profile.fullName}", style = MaterialTheme.typography.titleLarge, color = colors.accent)
                                }
                                HorizontalDivider(color = colors.border)
                                ResultHighlightRow("Blood Group", profile.bloodGroup.ifBlank { "Not set" })
                                ResultHighlightRow("Phone", profile.phone.ifBlank { "Not set" })
                                Text("Medical Notes: ${profile.medicalInfo.ifBlank { "Tap Medical tab to fill" }}", color = colors.primaryText, style = MaterialTheme.typography.bodyMedium)
                                Text("Instructions: ${profile.emergencyInstructions.ifBlank { "None" }}", color = colors.secondaryText, style = MaterialTheme.typography.bodySmall)
                                Text("Family / Address: ${profile.familyInfo.ifBlank { "-" }} • ${profile.address.ifBlank { "-" }}", color = colors.secondaryText, style = MaterialTheme.typography.bodySmall)

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { shareText("Emergency Card", cardSummary) },
                                        modifier = Modifier.weight(1f).testTag("share_emergency_card_btn"),
                                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                                    ) {
                                        Icon(Icons.Filled.Share, contentDescription = null, tint = colors.background)
                                        Spacer(Modifier.width(6.dp))
                                        Text(strings.share, color = colors.background)
                                    }
                                    OutlinedButton(
                                        onClick = { copyText("Emergency Card", cardSummary) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(strings.copy)
                                    }
                                }
                            }
                        }
                    }
                }

                142 -> { // Emergency Contact List (NO outgoing calls)
                    item {
                        var newName by remember { mutableStateOf("") }
                        var newPhone by remember { mutableStateOf("") }
                        LuxuryCard {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Add Emergency Contact", style = MaterialTheme.typography.titleMedium, color = colors.accent)
                                OutlinedTextField(value = newName, onValueChange = { newName = it }, label = { Text("Name") }, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = newPhone, onValueChange = { newPhone = it }, label = { Text("Phone Number") }, modifier = Modifier.fillMaxWidth())
                                Button(
                                    onClick = {
                                        if (newName.isNotBlank() && newPhone.isNotBlank()) {
                                            viewModel.saveContact(
                                                ContactEntity(
                                                    name = newName.trim(),
                                                    phone = newPhone.trim(),
                                                    groupName = "Emergency",
                                                    isEmergency = true
                                                )
                                            )
                                            newName = ""; newPhone = ""
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                                ) {
                                    Text("Add Emergency Contact", color = colors.background)
                                }
                            }
                        }
                    }
                    val sosContacts = contacts.filter { it.isEmergency }
                    items(sosContacts, key = { it.id }) { c ->
                        LuxuryCard {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(c.name, style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                                    Text(c.phone, style = MaterialTheme.typography.bodyMedium, color = colors.accent)
                                }
                                Row {
                                    IconButton(onClick = { copyText(c.name, c.phone) }) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = "Copy phone", tint = colors.accent)
                                    }
                                    IconButton(onClick = { shareText("Emergency Contact", "${c.name}: ${c.phone}") }) {
                                        Icon(Icons.Filled.Share, contentDescription = "Share contact", tint = colors.primaryText)
                                    }
                                    IconButton(onClick = { viewModel.saveContact(c.copy(isEmergency = false)) }) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove from emergency", tint = ErrorRed)
                                    }
                                }
                            }
                        }
                    }
                }

                143, 144, 145 -> { // Medical Info, Blood Group, Family Info
                    item {
                        LuxuryCard {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Blood Group", style = MaterialTheme.typography.titleMedium, color = colors.accent)
                                val groups = listOf("A+", "A-", "B+", "B-", "O+", "O-", "AB+", "AB-")
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(groups) { g ->
                                        FilterChip(
                                            selected = bloodGroup.equals(g, ignoreCase = true),
                                            onClick = { bloodGroup = g },
                                            label = { Text(g) }
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = medicalInfo,
                                    onValueChange = { medicalInfo = it },
                                    label = { Text("Medical Conditions, Allergies & Medications") },
                                    minLines = 3,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = emergencyInstructions,
                                    onValueChange = { emergencyInstructions = it },
                                    label = { Text("Emergency Care Instructions") },
                                    minLines = 2,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = familyInfo,
                                    onValueChange = { familyInfo = it },
                                    label = { Text("Family Members & Primary Physician") },
                                    minLines = 2,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = address,
                                    onValueChange = { address = it },
                                    label = { Text("Home Address") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = {
                                        viewModel.saveProfile(
                                            profile.copy(
                                                bloodGroup = bloodGroup.trim(),
                                                medicalInfo = medicalInfo.trim(),
                                                emergencyInstructions = emergencyInstructions.trim(),
                                                familyInfo = familyInfo.trim(),
                                                address = address.trim()
                                            )
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                                ) {
                                    Text(strings.save, color = colors.background, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                146 -> { // Emergency Kit Checklist
                    val kitTasks = tasks.filter { it.category == "EMERGENCY_KIT" }
                    item {
                        var newItem by remember { mutableStateOf("") }
                        LuxuryCard {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Emergency Preparedness Checklist", style = MaterialTheme.typography.titleMedium, color = colors.accent)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(
                                        value = newItem,
                                        onValueChange = { newItem = it },
                                        label = { Text("Checklist item") },
                                        modifier = Modifier.weight(1f)
                                    )
                                    Button(
                                        onClick = {
                                            if (newItem.isNotBlank()) {
                                                viewModel.saveTask(TaskEntity(title = newItem.trim(), category = "EMERGENCY_KIT", priority = 2))
                                                newItem = ""
                                            }
                                        }
                                    ) { Text(strings.add) }
                                }
                                if (kitTasks.isEmpty()) {
                                    OutlinedButton(
                                        onClick = {
                                            listOf(
                                                "First Aid Kit & Prescriptions",
                                                "Drinking Water & Dry Rations",
                                                "Flashlight & Spare Power Bank",
                                                "Copies of ID & Insurance Docs",
                                                "Emergency Cash & Whistle"
                                            ).forEach {
                                                viewModel.saveTask(TaskEntity(title = it, category = "EMERGENCY_KIT", priority = 2))
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Populate Standard Safety Kit")
                                    }
                                }
                            }
                        }
                    }
                    items(kitTasks, key = { it.id }) { task ->
                        LuxuryCard {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(checked = task.isCompleted, onCheckedChange = { viewModel.toggleTaskCompleted(task) })
                                Text(task.title, modifier = Modifier.weight(1f), color = colors.primaryText)
                                IconButton(onClick = { viewModel.deleteTask(task.id) }) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = strings.delete, tint = ErrorRed)
                                }
                            }
                        }
                    }
                }

                147 -> { // User-controlled Location Sharing
                    item {
                        LuxuryCard {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("User-Controlled GPS Location Sharing", style = MaterialTheme.typography.titleMedium, color = colors.accent)
                                Text(locationStatus, style = MaterialTheme.typography.bodyMedium, color = colors.secondaryText)
                                latLonText?.let { coords ->
                                    val mapsUrl = "https://maps.google.com/?q=$coords"
                                    ResultHighlightRow("Coordinates", coords)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { shareText("My Current Location", "My location (${profile.fullName}): $mapsUrl") },
                                            modifier = Modifier.weight(1f),
                                            colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen)
                                        ) {
                                            Icon(Icons.Filled.ShareLocation, contentDescription = null, tint = colors.background)
                                            Spacer(Modifier.width(6.dp))
                                            Text("Share Location", color = colors.background)
                                        }
                                        OutlinedButton(
                                            onClick = { copyText("GPS Coordinates", mapsUrl) },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Copy Link")
                                        }
                                    }
                                }
                                Button(
                                    onClick = {
                                        locationPermissionLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                            )
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                                ) {
                                    Icon(Icons.Filled.MyLocation, contentDescription = null, tint = colors.background)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Fetch Current Coordinates", color = colors.background, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                148 -> { // Emergency Document Access
                    item {
                        LuxuryCard {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Quick Document Access", style = MaterialTheme.typography.titleMedium, color = colors.accent)
                                Text(
                                    "Access your stored medical PDFs, ID scans, and encrypted Document Vault.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.secondaryText
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { onOpenTool(173) },
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                                    ) {
                                        Text("Open Doc Vault", color = colors.background)
                                    }
                                    OutlinedButton(
                                        onClick = { onOpenTool(95) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("File Manager")
                                    }
                                }
                            }
                        }
                    }
                    val docs = appFiles.filter { !it.isFolder && !it.isPrivate }.take(10)
                    items(docs, key = { it.id }) { doc ->
                        LuxuryCard {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.Description, contentDescription = null, tint = colors.accent)
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(doc.name, color = colors.primaryText, style = MaterialTheme.typography.titleSmall)
                                    Text("${doc.sizeBytes / 1024} KB • ${doc.mimeType}", color = colors.secondaryText, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }

                149 -> { // Emergency Message Prep (NO auto-send)
                    item {
                        val defaultMsg = remember(profile, latLonText) {
                            buildString {
                                append("URGENT: This is ${profile.fullName}. I need assistance.")
                                if (profile.bloodGroup.isNotBlank()) append(" Blood Group: ${profile.bloodGroup}.")
                                if (profile.medicalInfo.isNotBlank()) append(" Medical: ${profile.medicalInfo}.")
                                if (latLonText != null) append(" Location: https://maps.google.com/?q=$latLonText")
                            }
                        }
                        var draftMessage by remember(defaultMsg) { mutableStateOf(defaultMsg) }
                        LuxuryCard {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Emergency Message Preparation", style = MaterialTheme.typography.titleMedium, color = colors.accent)
                                Text("Review & edit below, then tap Share to send manually through your messaging app.", style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                                OutlinedTextField(
                                    value = draftMessage,
                                    onValueChange = { draftMessage = it },
                                    minLines = 4,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { shareText("Emergency Message", draftMessage) },
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.buttonColors(containerColor = ErrorRed)
                                    ) {
                                        Icon(Icons.Filled.Send, contentDescription = null, tint = colors.primaryText)
                                        Spacer(Modifier.width(6.dp))
                                        Text("Share Manually", color = colors.primaryText)
                                    }
                                    OutlinedButton(
                                        onClick = { copyText("SOS Message", draftMessage) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(strings.copy)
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
