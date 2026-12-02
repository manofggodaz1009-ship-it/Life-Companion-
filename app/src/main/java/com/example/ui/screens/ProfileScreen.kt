package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.rememberAsyncImagePainter
import com.example.R
import com.example.localization.AppLanguage
import com.example.localization.BrandingConstants
import com.example.localization.LocalStrings
import com.example.security.BiometricHelper
import com.example.security.CustomNumericKeypad
import com.example.ui.theme.AppColorTheme
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.LocalAppColors
import com.example.ui.theme.SuccessGreen
import com.example.ui.tools.LuxuryCard
import com.example.ui.tools.ResultHighlightRow
import com.example.viewmodel.MainViewModel
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(
    viewModel: MainViewModel,
    signedInUserEmail: String?,
    onOpenCloudSync: () -> Unit,
    onOpenAuth: () -> Unit
) {
    val colors = LocalAppColors.current
    val strings = LocalStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val settings by viewModel.settings.collectAsState()
    val profile by viewModel.userProfile.collectAsState()

    var fullName by remember(profile.fullName) { mutableStateOf(profile.fullName) }
    var email by remember(profile.email) { mutableStateOf(profile.email) }
    var phone by remember(profile.phone) { mutableStateOf(profile.phone) }
    var bio by remember(profile.bio) { mutableStateOf(profile.bio) }

    var showPinSetupDialog by remember { mutableStateOf(false) }
    var showPasswordSetupDialog by remember { mutableStateOf(false) }
    var showRecoverySetupDialog by remember { mutableStateOf(false) }
    var showBackupPassphraseDialog by remember { mutableStateOf<String?>(null) } // "EXPORT" or "RESTORE"
    var pendingPassphrase by remember { mutableStateOf("") }
    var infoModalTitle by remember { mutableStateOf<String?>(null) }
    var infoModalBody by remember { mutableStateOf("") }

    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            viewModel.saveProfile(profile.copy(photoUri = uri.toString()))
        }
    }

    val backupExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri != null && pendingPassphrase.length >= 6) {
            viewModel.exportBackup(uri, pendingPassphrase)
            pendingPassphrase = ""
        }
    }

    val backupRestoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && pendingPassphrase.length >= 6) {
            viewModel.restoreBackup(uri, pendingPassphrase)
            pendingPassphrase = ""
        }
    }

    val notifPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) viewModel.sendTestNotification(BrandingConstants.APP_NAME, "${BrandingConstants.OWNER_NAME} • Local notification active")
        else viewModel.postStatusMessage(strings.errorPermissionDenied)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp)
    ) {
        // Branding Header Card
        item {
            LuxuryCard {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val painter = if (profile.photoUri.isNotBlank()) {
                        rememberAsyncImagePainter(profile.photoUri)
                    } else {
                        painterResource(id = R.drawable.img_app_emblem)
                    }
                    Image(
                        painter = painter,
                        contentDescription = BrandingConstants.OWNER_NAME,
                        modifier = Modifier
                            .size(86.dp)
                            .clip(CircleShape)
                            .border(2.dp, colors.accent, CircleShape),
                        contentScale = ContentScale.Crop
                    )
                    TextButton(onClick = { avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                        Text("Change Avatar", color = colors.accent)
                    }
                    Text(BrandingConstants.APP_NAME, style = MaterialTheme.typography.titleLarge, color = colors.accent, fontWeight = FontWeight.Bold)
                    Text(BrandingConstants.OWNER_NAME, style = MaterialTheme.typography.titleMedium, color = colors.primaryText, fontWeight = FontWeight.SemiBold)
                    Text(BrandingConstants.MINISTRY_TAMIL, style = MaterialTheme.typography.bodyMedium, color = colors.accent, textAlign = TextAlign.Center)
                    Text(BrandingConstants.MINISTRY_ENGLISH, style = MaterialTheme.typography.bodySmall, color = colors.secondaryText, textAlign = TextAlign.Center)
                }
            }
        }

        // Personal Information Editor
        item {
            LuxuryCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(strings.profileDetails, style = MaterialTheme.typography.titleMedium, color = colors.accent, fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = bio, onValueChange = { bio = it }, label = { Text("Ministry / Bio") }, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            viewModel.saveProfile(
                                profile.copy(fullName = fullName.trim(), email = email.trim(), phone = phone.trim(), bio = bio.trim())
                            )
                        },
                        modifier = Modifier.fillMaxWidth().testTag("save_profile_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                    ) {
                        Text(strings.save, color = colors.background, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 8-Language Localization
        item {
            LuxuryCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.languageSettings, style = MaterialTheme.typography.titleMedium, color = colors.accent, fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AppLanguage.entries) { lang ->
                            FilterChip(
                                selected = settings.language == lang,
                                onClick = { viewModel.setLanguage(lang) },
                                label = { Text("${lang.nativeName} (${lang.englishName})") },
                                modifier = Modifier.testTag("lang_chip_${lang.code}"),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.accent,
                                    selectedLabelColor = colors.background
                                )
                            )
                        }
                    }
                }
            }
        }

        // Theme, Color & Adjustable Text Size
        item {
            LuxuryCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.appearanceSettings, style = MaterialTheme.typography.titleMedium, color = colors.accent, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            AppThemeMode.DARK to strings.darkMode,
                            AppThemeMode.LIGHT to strings.lightMode,
                            AppThemeMode.SYSTEM to strings.systemMode
                        ).forEach { (mode, lbl) ->
                            FilterChip(
                                selected = settings.themeMode == mode,
                                onClick = { viewModel.setThemeMode(mode) },
                                label = { Text(lbl) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.accent,
                                    selectedLabelColor = colors.background
                                )
                            )
                        }
                    }
                    Text(strings.colorTheme, style = MaterialTheme.typography.labelLarge, color = colors.secondaryText)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AppColorTheme.entries) { theme ->
                            val themeLabel = when (theme) {
                                AppColorTheme.ROYAL_GOLD -> "Royal Gold"
                                AppColorTheme.OBSIDIAN_EMERALD -> "Obsidian Emerald"
                                AppColorTheme.MIDNIGHT_SAPPHIRE -> "Midnight Sapphire"
                                AppColorTheme.CRIMSON_VELVET -> "Crimson Velvet"
                            }
                            FilterChip(
                                selected = settings.colorTheme == theme,
                                onClick = { viewModel.setColorTheme(theme) },
                                label = { Text(themeLabel) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.accent,
                                    selectedLabelColor = colors.background
                                )
                            )
                        }
                    }
                    Text("${strings.textSize}: ${String.format("%.2fx", settings.textScale)}", style = MaterialTheme.typography.labelLarge, color = colors.secondaryText)
                    Slider(
                        value = settings.textScale,
                        onValueChange = { viewModel.setTextScale(it) },
                        valueRange = 0.85f..1.35f
                    )
                }
            }
        }

        // Security & App Lock System
        item {
            val biometricAvailable = remember { BiometricHelper.isBiometricAvailable(context) }
            LuxuryCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(strings.securityAndAppLock, style = MaterialTheme.typography.titleMedium, color = colors.accent, fontWeight = FontWeight.Bold)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(strings.enableAppLock, color = colors.primaryText)
                        Switch(
                            checked = settings.appLockEnabled,
                            onCheckedChange = { enable ->
                                if (enable && !settings.hasConfiguredPin && !settings.hasConfiguredPassword) {
                                    showPinSetupDialog = true
                                } else {
                                    scope.launch { viewModel.settingsStore.setAppLockEnabled(enable) }
                                }
                            },
                            modifier = Modifier.testTag("app_lock_switch")
                        )
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(strings.biometricUnlock, color = colors.primaryText)
                            if (!biometricAvailable) Text("Enroll device fingerprint to activate", color = colors.secondaryText, style = MaterialTheme.typography.labelSmall)
                        }
                        Switch(
                            checked = settings.useBiometric,
                            enabled = biometricAvailable,
                            onCheckedChange = { scope.launch { viewModel.settingsStore.setUseBiometric(it) } }
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { showPinSetupDialog = true }, modifier = Modifier.weight(1f)) {
                            Text(if (settings.hasConfiguredPin) strings.changePin else "Set PIN")
                        }
                        OutlinedButton(onClick = { showPasswordSetupDialog = true }, modifier = Modifier.weight(1f)) {
                            Text(if (settings.hasConfiguredPassword) strings.changePassword else "Set Password")
                        }
                    }
                    OutlinedButton(onClick = { showRecoverySetupDialog = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (settings.hasConfiguredRecovery) "Update ${strings.recoveryQuestion}" else "Configure ${strings.recoveryQuestion}")
                    }
                    Text("Inactivity Auto-Lock Timeout", style = MaterialTheme.typography.labelMedium, color = colors.secondaryText)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0 to "Immediate", 30 to "30s", 60 to "60s", 300 to "5m").forEach { (sec, lbl) ->
                            FilterChip(
                                selected = settings.inactivityTimeoutSeconds == sec,
                                onClick = { scope.launch { viewModel.settingsStore.setInactivityTimeout(sec) } },
                                label = { Text(lbl) }
                            )
                        }
                    }
                    Text("Per-Module Locks", style = MaterialTheme.typography.labelMedium, color = colors.secondaryText)
                    val moduleSpecs = listOf(
                        "FINANCE" to "Finance & Ledger",
                        "NOTES" to "Notes & Diary",
                        "PERSONAL_DOCS" to "File Manager",
                        "VAULT_FILE" to "File Vault",
                        "VAULT_VIDEO" to "Video Vault",
                        "VAULT_DOCUMENT" to "Doc Vault",
                        "VAULT_AUDIO" to "Audio Vault",
                        "VAULT_IMAGE" to "Image Vault"
                    )
                    moduleSpecs.forEach { (key, lbl) ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(lbl, color = colors.primaryText, style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = settings.lockedModules.contains(key),
                                onCheckedChange = { checked -> scope.launch { viewModel.settingsStore.toggleModuleLock(key, checked) } }
                            )
                        }
                    }
                }
            }
        }

        // E2EE Cloud Sync & Local Encrypted Backup
        item {
            LuxuryCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.cloudSyncTitle, style = MaterialTheme.typography.titleMedium, color = colors.accent, fontWeight = FontWeight.Bold)
                    ResultHighlightRow(
                        "Cloud Status",
                        if (signedInUserEmail != null) "Signed in ($signedInUserEmail)" else "Offline Mode"
                    )
                    Button(
                        onClick = onOpenCloudSync,
                        modifier = Modifier.fillMaxWidth().testTag("profile_open_cloud_sync_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                    ) {
                        Icon(Icons.Filled.CloudSync, contentDescription = null, tint = colors.background)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.cloudSyncTitle, color = colors.background, fontWeight = FontWeight.Bold)
                    }
                    if (signedInUserEmail == null) {
                        OutlinedButton(onClick = onOpenAuth, modifier = Modifier.fillMaxWidth()) {
                            Text(strings.signInWithGoogle)
                        }
                    }
                    HorizontalDivider(color = colors.border)
                    Text(strings.backupAndRestore, style = MaterialTheme.typography.titleMedium, color = colors.accent, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { showBackupPassphraseDialog = "EXPORT" }, modifier = Modifier.weight(1f)) {
                            Text(strings.exportEncryptedBackup)
                        }
                        OutlinedButton(onClick = { showBackupPassphraseDialog = "RESTORE" }, modifier = Modifier.weight(1f)) {
                            Text(strings.restoreEncryptedBackup)
                        }
                    }
                }
            }
        }

        // Notifications
        item {
            LuxuryCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(strings.notificationSettings, style = MaterialTheme.typography.titleMedium, color = colors.accent, fontWeight = FontWeight.Bold)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(strings.notifications, color = colors.primaryText)
                        Switch(checked = settings.notificationsEnabled, onCheckedChange = { viewModel.setNotificationsEnabled(it) })
                    }
                    OutlinedButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= 33) {
                                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                viewModel.sendTestNotification(BrandingConstants.APP_NAME, "${BrandingConstants.OWNER_NAME} • Local notification active")
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(strings.testNotification)
                    }
                }
            }
        }

        // About, Developer, Ministry & Privacy Information
        item {
            LuxuryCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(strings.aboutApplication, style = MaterialTheme.typography.titleMedium, color = colors.accent, fontWeight = FontWeight.Bold)
                    ResultHighlightRow("Application", BrandingConstants.APP_NAME)
                    ResultHighlightRow("Owner", BrandingConstants.OWNER_NAME)
                    ResultHighlightRow("Developer", BrandingConstants.DEVELOPER_NAME)
                    Text(BrandingConstants.MINISTRY_TAMIL, color = colors.accent, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Text(BrandingConstants.MINISTRY_ENGLISH, color = colors.secondaryText, style = MaterialTheme.typography.bodySmall)

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                infoModalTitle = strings.developerInformation
                                infoModalBody = "Owner & Lead Architect: ${BrandingConstants.OWNER_NAME}\nDeveloper: ${BrandingConstants.DEVELOPER_NAME}\nMinistry (Tamil): ${BrandingConstants.MINISTRY_TAMIL}\nMinistry (English): ${BrandingConstants.MINISTRY_ENGLISH}\nEdition: ANTONY DANIEL PREMIUM EDITION v1.0"
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Developer Info") }
                        OutlinedButton(
                            onClick = {
                                infoModalTitle = strings.privacyAndPermissions
                                infoModalBody = "• Zero Accessibility Services used.\n• Zero auto-calls or automatic SOS SMS.\n• All 5 Personal Wallet vaults use hardware-backed Android Keystore AES-256-GCM encryption.\n• Cloud Sync uses client-side E2EE AES-256-GCM before Firestore upload.\n• Runtime permissions (Camera, Microphone, Contacts import, Location) are requested strictly when you open the corresponding tool."
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Privacy") }
                    }
                }
            }
        }
    }

    // Custom Numeric PIN Setup Dialog
    if (showPinSetupDialog) {
        var stepPin by remember { mutableStateOf("") }
        var firstPin by remember { mutableStateOf<String?>(null) }
        var err by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showPinSetupDialog = false },
            containerColor = colors.cardBackground,
            title = { Text(if (firstPin == null) strings.enterPin else strings.confirmPin, color = colors.accent) },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("•".repeat(stepPin.length).ifBlank { "Enter 4–8 digits" }, style = MaterialTheme.typography.headlineMedium, color = colors.primaryText)
                    err?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                    CustomNumericKeypad(
                        onDigit = { if (stepPin.length < 8) { stepPin += it; err = null } },
                        onBackspace = { if (stepPin.isNotEmpty()) stepPin = stepPin.dropLast(1) },
                        onClear = { stepPin = ""; err = null }
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = stepPin.length >= 4,
                    onClick = {
                        if (firstPin == null) {
                            firstPin = stepPin
                            stepPin = ""
                        } else if (firstPin == stepPin) {
                            val finalPin = stepPin
                            scope.launch {
                                viewModel.settingsStore.setPin(finalPin)
                                viewModel.settingsStore.setLockMethod("PIN")
                                viewModel.settingsStore.setAppLockEnabled(true)
                                viewModel.postStatusMessage("PIN lock configured")
                            }
                            showPinSetupDialog = false
                        } else {
                            err = "PINs do not match"
                            firstPin = null
                            stepPin = ""
                        }
                    }
                ) { Text(if (firstPin == null) "Next" else strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { showPinSetupDialog = false }) { Text(strings.cancel) }
            }
        )
    }

    if (showPasswordSetupDialog) {
        var pwd by remember { mutableStateOf("") }
        var confirmPwd by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showPasswordSetupDialog = false },
            containerColor = colors.cardBackground,
            title = { Text(strings.changePassword, color = colors.accent) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = pwd, onValueChange = { pwd = it; err = null }, label = { Text(strings.enterPassword) }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                    OutlinedTextField(value = confirmPwd, onValueChange = { confirmPwd = it; err = null }, label = { Text("Confirm Password") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                    err?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (pwd.length < 4) err = "Minimum 4 characters"
                    else if (pwd != confirmPwd) err = "Passwords do not match"
                    else {
                        scope.launch {
                            viewModel.settingsStore.setPassword(pwd)
                            viewModel.settingsStore.setLockMethod("PASSWORD")
                            viewModel.settingsStore.setAppLockEnabled(true)
                            viewModel.postStatusMessage("Password lock configured")
                        }
                        showPasswordSetupDialog = false
                    }
                }) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showPasswordSetupDialog = false }) { Text(strings.cancel) } }
        )
    }

    if (showRecoverySetupDialog) {
        var q by remember { mutableStateOf(settings.recoveryQuestion.ifBlank { "What is your favorite Bible verse or city?" }) }
        var a by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showRecoverySetupDialog = false },
            containerColor = colors.cardBackground,
            title = { Text(strings.recoveryQuestion, color = colors.accent) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = q, onValueChange = { q = it }, label = { Text("Question") })
                    OutlinedTextField(value = a, onValueChange = { a = it }, label = { Text("Secret Answer") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (q.isNotBlank() && a.isNotBlank()) {
                        scope.launch {
                            viewModel.settingsStore.setRecovery(q, a)
                            viewModel.postStatusMessage("Recovery question saved")
                        }
                        showRecoverySetupDialog = false
                    }
                }) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showRecoverySetupDialog = false }) { Text(strings.cancel) } }
        )
    }

    showBackupPassphraseDialog?.let { mode ->
        var pass by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showBackupPassphraseDialog = null },
            containerColor = colors.cardBackground,
            title = { Text(if (mode == "EXPORT") strings.exportEncryptedBackup else strings.restoreEncryptedBackup, color = colors.accent) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Enter an encryption passphrase (min 6 characters) to protect your .lcbackup file:", color = colors.secondaryText, style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(value = pass, onValueChange = { pass = it }, label = { Text("Passphrase") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    enabled = pass.length >= 6,
                    onClick = {
                        pendingPassphrase = pass
                        showBackupPassphraseDialog = null
                        if (mode == "EXPORT") backupExportLauncher.launch("LifeCompanion_${System.currentTimeMillis()}.lcbackup")
                        else backupRestoreLauncher.launch(arrayOf("*/*"))
                    }
                ) { Text(if (mode == "EXPORT") "Choose File & Export" else "Choose Backup File") }
            },
            dismissButton = { TextButton(onClick = { showBackupPassphraseDialog = null }) { Text(strings.cancel) } }
        )
    }

    infoModalTitle?.let { t ->
        AlertDialog(
            onDismissRequest = { infoModalTitle = null },
            containerColor = colors.cardBackground,
            title = { Text(t, color = colors.accent) },
            text = { Text(infoModalBody, color = colors.primaryText, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = { TextButton(onClick = { infoModalTitle = null }) { Text("OK") } }
        )
    }
}
