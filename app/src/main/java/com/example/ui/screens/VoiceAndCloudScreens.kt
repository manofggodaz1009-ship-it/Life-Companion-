package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import com.example.R
import com.example.cloud.CloudSyncRepository
import com.example.cloud.GoogleAuthHelper
import com.example.cloud.UserSyncAccount
import com.example.localization.BrandingConstants
import com.example.localization.LocalStrings
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.LocalAppColors
import com.example.ui.theme.SuccessGreen
import com.example.ui.tools.LuxuryCard
import com.example.ui.tools.ResultHighlightRow
import com.example.ui.tools.ToolScreenScaffold
import com.example.viewmodel.MainViewModel
import com.example.voice.NativeVoiceRecognizer
import com.example.voice.VoiceActionResult
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

@Composable
fun VoiceCommandScreen(
    viewModel: MainViewModel,
    onOpenTool: (Int) -> Unit,
    onSwitchTab: (Int) -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalAppColors.current
    val strings = LocalStrings.current
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsState()

    val recognizer = remember { NativeVoiceRecognizer(context) }
    DisposableEffect(Unit) {
        onDispose { recognizer.stop() }
    }

    var isListening by remember { mutableStateOf(false) }
    var rmsLevel by remember { mutableFloatStateOf(0f) }
    var partialText by remember { mutableStateOf("") }
    var manualCommand by remember { mutableStateOf("") }
    var feedbackLog by remember { mutableStateOf(listOf<String>()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    fun handleCommand(raw: String) {
        if (raw.isBlank()) return
        val res = viewModel.executeVoiceCommand(raw, onOpenTool = onOpenTool, onSwitchTab = onSwitchTab)
        val msg = when (res) {
            is VoiceActionResult.OpenTool -> res.spokenFeedback
            is VoiceActionResult.SwitchTab -> res.spokenFeedback
            is VoiceActionResult.CreateReminder -> res.feedback
            is VoiceActionResult.CreateTask -> res.feedback
            is VoiceActionResult.CreateNote -> res.feedback
            is VoiceActionResult.LogFinance -> res.feedback
            is VoiceActionResult.ToggleFlashlight -> res.feedback
            is VoiceActionResult.ShowCalculation -> "${res.expression} = ${res.result}"
            is VoiceActionResult.Unknown -> res.suggestion
        }
        feedbackLog = listOf("You: \"$raw\"\n-> $msg") + feedbackLog
    }

    fun startSpeech() {
        errorMsg = null
        partialText = ""
        isListening = true
        recognizer.startListening(
            languageTag = "${settings.language.code}-IN",
            onRmsChanged = { rmsLevel = it },
            onPartialResult = { partialText = it },
            onFinalResult = { spoken ->
                isListening = false
                partialText = spoken
                handleCommand(spoken)
            },
            onError = { err ->
                isListening = false
                errorMsg = err
            }
        )
    }

    val micPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startSpeech()
        else errorMsg = strings.errorPermissionDenied
    }

    val infiniteTransition = rememberInfiniteTransition(label = "micPulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isListening) 1.18f else 1f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "pulse"
    )

    ToolScreenScaffold(
        title = strings.voiceCommandTitle,
        subtitle = "Native Android SpeechRecognizer • Zero Accessibility Services",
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
                LuxuryCard {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(104.dp)
                                .scale(pulseScale)
                                .clip(CircleShape)
                                .background(if (isListening) colors.accent else colors.elevatedSurface)
                                .border(2.dp, colors.accent, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            IconButton(
                                onClick = {
                                    if (isListening) {
                                        recognizer.stop()
                                        isListening = false
                                    } else {
                                        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                        if (granted) startSpeech() else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                },
                                modifier = Modifier.fillMaxSize().testTag("voice_mic_btn")
                            ) {
                                Icon(
                                    imageVector = if (isListening) Icons.Filled.Stop else Icons.Filled.Mic,
                                    contentDescription = strings.tapMicToSpeak,
                                    tint = if (isListening) colors.background else colors.accent,
                                    modifier = Modifier.size(44.dp)
                                )
                            }
                        }
                        Text(
                            text = if (isListening) strings.listeningNow else strings.tapMicToSpeak,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.accent,
                            fontWeight = FontWeight.Bold
                        )
                        if (partialText.isNotBlank()) {
                            Text("\"$partialText\"", color = colors.primaryText, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
                        }
                        if (isListening) {
                            LinearProgressIndicator(
                                progress = { ((rmsLevel + 2f) / 12f).coerceIn(0.1f, 1f) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        errorMsg?.let { Text(it, color = ErrorRed, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center) }
                    }
                }
            }

            item {
                LuxuryCard {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Run Command by Text or Preset", style = MaterialTheme.typography.titleSmall, color = colors.accent)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = manualCommand,
                                onValueChange = { manualCommand = it },
                                label = { Text(strings.voiceCommandHint) },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("voice_manual_input")
                            )
                            Button(
                                onClick = {
                                    handleCommand(manualCommand)
                                    manualCommand = ""
                                },
                                modifier = Modifier.testTag("voice_execute_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                            ) {
                                Text("Run", color = colors.background, fontWeight = FontWeight.Bold)
                            }
                        }

                        val examples = listOf(
                            "Set a reminder for 5 PM",
                            "Open the currency converter",
                            "Open EMI calculator",
                            "Add task Evening Bible Study",
                            "Calculate 1000 + 10%",
                            "Log expense 250 Groceries"
                        )
                        examples.forEach { sample ->
                            OutlinedButton(
                                onClick = { handleCommand(sample) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = colors.accent)
                                Spacer(Modifier.width(8.dp))
                                Text(sample, modifier = Modifier.weight(1f), color = colors.primaryText)
                            }
                        }
                    }
                }
            }

            items(feedbackLog) { log ->
                LuxuryCard {
                    Text(log, modifier = Modifier.padding(14.dp), color = colors.primaryText, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
fun AuthScreen(
    onSignedIn: () -> Unit,
    onContinueOffline: () -> Unit
) {
    val colors = LocalAppColors.current
    val strings = LocalStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    var isLoading by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = colors.background
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(top = 24.dp, bottom = 32.dp)
        ) {
            item {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.img_app_emblem),
                        contentDescription = BrandingConstants.APP_NAME,
                        modifier = Modifier
                            .size(104.dp)
                            .clip(CircleShape)
                            .border(2.dp, colors.accent, CircleShape),
                        contentScale = ContentScale.Crop
                    )
                    Text(
                        text = BrandingConstants.APP_NAME,
                        style = MaterialTheme.typography.displaySmall,
                        color = colors.accent,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = BrandingConstants.TAGLINE,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.primaryText
                    )
                    LuxuryCard(modifier = Modifier.fillMaxWidth().widthIn(max = 480.dp)) {
                        Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(BrandingConstants.OWNER_NAME, style = MaterialTheme.typography.titleMedium, color = colors.accent, fontWeight = FontWeight.Bold)
                            Text(BrandingConstants.MINISTRY_TAMIL, style = MaterialTheme.typography.bodyMedium, color = colors.primaryText, textAlign = TextAlign.Center)
                            Text(BrandingConstants.MINISTRY_ENGLISH, style = MaterialTheme.typography.bodySmall, color = colors.secondaryText, textAlign = TextAlign.Center)
                        }
                    }
                }
            }

            item {
                LuxuryCard(modifier = Modifier.fillMaxWidth().widthIn(max = 480.dp)) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = colors.accent)
                            Text(
                                strings.signInWithGoogle,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.accent,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Text(
                            "Sign in securely with your Google Account for End-to-End Encrypted Cloud Sync and E-Book publishing.",
                            color = colors.secondaryText,
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center
                        )

                        errorText?.let {
                            Text(it, color = ErrorRed, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                        }

                        Button(
                            onClick = {
                                isLoading = true
                                errorText = null
                                GoogleAuthHelper.onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    onAuthSuccess = {
                                        isLoading = false
                                        onSignedIn()
                                    },
                                    onAuthError = { err ->
                                        isLoading = false
                                        errorText = err
                                    },
                                    onAuthCancelled = { isLoading = false },
                                    scope = scope
                                )
                            },
                            enabled = !isLoading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("google_sign_in_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = colors.background, strokeWidth = 2.dp)
                                Spacer(Modifier.width(10.dp))
                            } else {
                                Icon(Icons.Filled.Login, contentDescription = null, tint = colors.background)
                                Spacer(Modifier.width(8.dp))
                            }
                            Text(strings.signInWithGoogle, color = colors.background, fontWeight = FontWeight.Bold)
                        }

                        HorizontalDivider(color = colors.border)

                        TextButton(
                            onClick = onContinueOffline,
                            modifier = Modifier.testTag("continue_offline_btn")
                        ) {
                            Text(strings.continueOffline, color = colors.secondaryText)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CloudSyncScreen(
    userId: String?,
    userDisplayName: String?,
    userEmail: String?,
    viewModel: MainViewModel,
    onSignedOut: () -> Unit,
    onSignInCompleted: () -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalAppColors.current
    val strings = LocalStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val settings by viewModel.settings.collectAsState()
    val isSyncing by viewModel.isSyncing.collectAsState()

    var passphraseInput by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    ToolScreenScaffold(
        title = strings.cloudSyncTitle,
        subtitle = strings.cloudSyncSubtitle,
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
                LuxuryCard {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.EnhancedEncryption, contentDescription = null, tint = SuccessGreen)
                            Text(strings.e2eeActiveBadge, color = SuccessGreen, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            "Zero-knowledge client-side AES-256-GCM encryption: Your data is encrypted with PBKDF2-SHA256 using your private Sync Passphrase and verified by SHA-256 checksums BEFORE uploading to Cloud Firestore.",
                            color = colors.secondaryText,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            if (userId == null) {
                item {
                    LuxuryCard {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Google Sign-In Required", style = MaterialTheme.typography.titleMedium, color = colors.accent)
                            Text(
                                "Sign in with your Google Account to synchronize your AES-256-GCM encrypted records across devices.",
                                color = colors.secondaryText,
                                style = MaterialTheme.typography.bodySmall
                            )
                            localError?.let { Text(it, color = ErrorRed, style = MaterialTheme.typography.bodySmall) }
                            Button(
                                onClick = {
                                    GoogleAuthHelper.onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = credentialManager,
                                        onAuthSuccess = onSignInCompleted,
                                        onAuthError = { localError = it },
                                        scope = scope
                                    )
                                },
                                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("cloud_google_sign_in_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                            ) {
                                Icon(Icons.Filled.Login, contentDescription = null, tint = colors.background)
                                Spacer(Modifier.width(8.dp))
                                Text(strings.signInWithGoogle, color = colors.background, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                // Authenticated userId scope — safely instantiate CloudSyncRepository
                item {
                    key(userId) {
                        val repo = remember(userId) {
                            CloudSyncRepository(context, viewModel.db, viewModel.settingsStore)
                        }
                        val syncAccount by repo.observeSyncAccount(userId).collectAsState(initial = null)
                        val remoteCount by repo.observeEncryptedRecordCount(userId).collectAsState(initial = 0)

                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            LuxuryCard {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Authenticated Cloud Identity", style = MaterialTheme.typography.titleMedium, color = colors.accent)
                                    ResultHighlightRow("Account", userDisplayName?.ifBlank { "Cloud User" } ?: "Cloud User")
                                    ResultHighlightRow("Identity", userEmail?.ifBlank { userId.take(12) } ?: userId.take(12))
                                    ResultHighlightRow("Remote Encrypted Records", remoteCount.toString())
                                    ResultHighlightRow(
                                        "Last Cloud Sync",
                                        if (settings.lastCloudSyncTime > 0L)
                                            DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(settings.lastCloudSyncTime))
                                        else "Never"
                                    )
                                    syncAccount?.lastSyncSummary?.let { summary ->
                                        ResultHighlightRow("Server Status", summary)
                                    }
                                }
                            }

                            LuxuryCard {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        if (syncAccount == null) "Initialize E2EE Sync Key" else "Unlock / Verify E2EE Passphrase",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.accent
                                    )
                                    OutlinedTextField(
                                        value = passphraseInput,
                                        onValueChange = { passphraseInput = it; localError = null },
                                        label = { Text(strings.enterSyncPassphrase) },
                                        visualTransformation = PasswordVisualTransformation(),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("sync_passphrase_input")
                                    )
                                    localError?.let { Text(it, color = ErrorRed, style = MaterialTheme.typography.bodySmall) }

                                    Button(
                                        onClick = {
                                            if (passphraseInput.length < 6) {
                                                localError = "Passphrase must be at least 6 characters."
                                            } else {
                                                viewModel.initializeE2eeSync(
                                                    userId = userId,
                                                    displayName = userDisplayName ?: BrandingConstants.OWNER_NAME,
                                                    passphrase = passphraseInput
                                                ) { res ->
                                                    res.onSuccess { passphraseInput = "" }
                                                    res.onFailure { localError = it.localizedMessage }
                                                }
                                            }
                                        },
                                        enabled = !isSyncing,
                                        modifier = Modifier.fillMaxWidth().testTag("init_e2ee_btn"),
                                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                                    ) {
                                        Text(
                                            if (syncAccount == null) "Create & Verify E2EE Key" else "Verify & Save Sync Key",
                                            color = colors.background,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    Button(
                                        onClick = { viewModel.syncCloudNow(userId) },
                                        enabled = !isSyncing && settings.cloudSyncEnabled,
                                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("sync_cloud_now_btn"),
                                        colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen)
                                    ) {
                                        if (isSyncing) {
                                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = colors.background, strokeWidth = 2.dp)
                                            Spacer(Modifier.width(8.dp))
                                        } else {
                                            Icon(Icons.Filled.CloudSync, contentDescription = null, tint = colors.background)
                                            Spacer(Modifier.width(8.dp))
                                        }
                                        Text(strings.syncNow, color = colors.background, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            OutlinedButton(
                                onClick = {
                                    GoogleAuthHelper.signOut(credentialManager, scope) {
                                        onSignedOut()
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().testTag("cloud_sign_out_btn")
                            ) {
                                Icon(Icons.Filled.Logout, contentDescription = null, tint = ErrorRed)
                                Spacer(Modifier.width(8.dp))
                                Text(strings.signOut, color = ErrorRed)
                            }
                        }
                    }
                }
            }
        }
    }
}
