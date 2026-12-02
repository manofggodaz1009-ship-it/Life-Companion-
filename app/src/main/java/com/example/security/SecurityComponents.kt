package com.example.security

import android.app.Activity
import android.os.CancellationSignal
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.AppSettingsState
import com.example.localization.BrandingConstants
import com.example.localization.LocalStrings
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.LocalAppColors
import kotlinx.coroutines.delay

@Composable
fun CustomNumericKeypad(
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf("C", "0", "⌫")
    )
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        rows.forEach { row ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                row.forEach { key ->
                    Surface(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(CircleShape)
                            .testTag("keypad_btn_$key")
                            .clickable {
                                when (key) {
                                    "C" -> onClear()
                                    "⌫" -> onBackspace()
                                    else -> onDigit(key)
                                }
                            },
                        shape = CircleShape,
                        color = colors.cardBackground,
                        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.35f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (key == "⌫") {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Backspace,
                                    contentDescription = "Backspace",
                                    tint = colors.accent
                                )
                            } else {
                                Text(
                                    text = key,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = if (key == "C") colors.accent else colors.primaryText,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SecurityLockGateScreen(
    title: String,
    subtitle: String,
    settings: AppSettingsState,
    onVerifyPin: suspend (String) -> Boolean,
    onVerifyPassword: suspend (String) -> Boolean,
    onVerifyRecovery: suspend (String) -> Boolean,
    onUnlockSuccess: () -> Unit,
    onFailedAttempt: suspend () -> Long,
    onCancel: (() -> Unit)? = null
) {
    val colors = LocalAppColors.current
    val strings = LocalStrings.current
    val context = LocalContext.current
    val activity = context as? Activity

    var pinInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var usePasswordMode by remember {
        mutableStateOf(settings.lockMethod == "PASSWORD" && settings.hasConfiguredPassword)
    }
    var showRecoveryDialog by remember { mutableStateOf(false) }
    var lockoutRemainingSec by remember { mutableIntStateOf(0) }
    var legacyCancelSignal by remember { mutableStateOf<CancellationSignal?>(null) }

    val biometricReady = remember(settings.useBiometric) {
        settings.useBiometric && BiometricHelper.isBiometricAvailable(context)
    }

    DisposableEffect(Unit) {
        onDispose { legacyCancelSignal?.cancel() }
    }

    LaunchedEffect(settings.lockoutUntilMillis) {
        while (true) {
            val diff = settings.lockoutUntilMillis - System.currentTimeMillis()
            if (diff > 0) {
                lockoutRemainingSec = ((diff + 999) / 1000).toInt()
                delay(500)
            } else {
                lockoutRemainingSec = 0
                break
            }
        }
    }

    // Trigger official Android OS hardware BiometricPrompt automatically if enabled and available
    LaunchedEffect(biometricReady) {
        if (biometricReady && activity != null && lockoutRemainingSec == 0) {
            BiometricHelper.authenticate(
                activity = activity,
                title = title,
                subtitle = subtitle,
                negativeButtonText = strings.pinLock,
                onSuccess = {
                    legacyCancelSignal = null
                    onUnlockSuccess()
                },
                onLegacyListening = { legacyCancelSignal = it },
                onError = { msg ->
                    legacyCancelSignal = null
                    errorMessage = msg
                },
                onFallbackToPin = { legacyCancelSignal = null }
            )
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = colors.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(colors.accent.copy(alpha = 0.14f))
                        .border(1.5.dp, colors.accent, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Lock, contentDescription = "Locked", tint = colors.accent, modifier = Modifier.size(30.dp))
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineLarge,
                    color = colors.accent,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.secondaryText,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${BrandingConstants.OWNER_NAME} • ${BrandingConstants.APP_NAME}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.accent.copy(alpha = 0.8f)
                )
            }

            if (lockoutRemainingSec > 0) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = ErrorRed.copy(alpha = 0.15f)),
                    border = BorderStroke(1.dp, ErrorRed)
                ) {
                    Text(
                        text = "${strings.tooManyAttempts} (${lockoutRemainingSec}s)",
                        color = ErrorRed,
                        modifier = Modifier.padding(16.dp),
                        textAlign = TextAlign.Center
                    )
                }
            } else if (usePasswordMode) {
                Column(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = passwordInput,
                        onValueChange = { passwordInput = it; errorMessage = null },
                        label = { Text(strings.enterPassword) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("lock_password_input")
                    )
                    // Verify password on tap
                    var triggerPwdVerify by remember { mutableStateOf(false) }
                    LaunchedEffect(triggerPwdVerify) {
                        if (triggerPwdVerify) {
                            triggerPwdVerify = false
                            if (onVerifyPassword(passwordInput)) {
                                passwordInput = ""
                                onUnlockSuccess()
                            } else {
                                onFailedAttempt()
                                errorMessage = strings.wrongCredentials
                            }
                        }
                    }
                    Button(
                        onClick = { triggerPwdVerify = true },
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("unlock_password_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                    ) {
                        Text(strings.unlock, color = colors.background, fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    // PIN dots indicator
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 12.dp)
                    ) {
                        val displayLen = maxOf(4, pinInput.length)
                        repeat(displayLen.coerceAtMost(8)) { idx ->
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(if (idx < pinInput.length) colors.accent else colors.elevatedSurface)
                                    .border(1.dp, colors.accent.copy(alpha = 0.5f), CircleShape)
                            )
                        }
                    }

                    var verifyPinTrigger by remember { mutableIntStateOf(0) }
                    LaunchedEffect(verifyPinTrigger) {
                        if (verifyPinTrigger > 0 && pinInput.isNotEmpty()) {
                            val ok = onVerifyPin(pinInput)
                            if (ok) {
                                pinInput = ""
                                onUnlockSuccess()
                            } else {
                                onFailedAttempt()
                                pinInput = ""
                                errorMessage = strings.wrongCredentials
                            }
                        }
                    }

                    CustomNumericKeypad(
                        onDigit = { d ->
                            if (pinInput.length < 8) {
                                pinInput += d
                                errorMessage = null
                            }
                        },
                        onBackspace = {
                            if (pinInput.isNotEmpty()) pinInput = pinInput.dropLast(1)
                        },
                        onClear = { pinInput = ""; errorMessage = null }
                    )

                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = { verifyPinTrigger++ },
                        enabled = pinInput.length >= 4,
                        modifier = Modifier.fillMaxWidth().widthIn(max = 260.dp).height(48.dp).testTag("unlock_pin_submit_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                    ) {
                        Text(strings.unlock, color = colors.background, fontWeight = FontWeight.Bold)
                    }
                }
            }

            errorMessage?.let { err ->
                Text(err, color = ErrorRed, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (biometricReady && activity != null) {
                        OutlinedButton(
                            onClick = {
                                BiometricHelper.authenticate(
                                    activity = activity,
                                    title = title,
                                    subtitle = subtitle,
                                    negativeButtonText = strings.pinLock,
                                    onSuccess = {
                                        legacyCancelSignal = null
                                        onUnlockSuccess()
                                    },
                                    onLegacyListening = { legacyCancelSignal = it },
                                    onError = {
                                        legacyCancelSignal = null
                                        errorMessage = it
                                    },
                                    onFallbackToPin = { legacyCancelSignal = null }
                                )
                            },
                            border = BorderStroke(1.dp, colors.accent)
                        ) {
                            Icon(Icons.Filled.Fingerprint, contentDescription = null, tint = colors.accent)
                            Spacer(Modifier.width(6.dp))
                            Text(strings.unlockWithBiometric, color = colors.accent)
                        }
                    }
                    if (settings.hasConfiguredPassword && settings.hasConfiguredPin) {
                        TextButton(onClick = { usePasswordMode = !usePasswordMode; errorMessage = null }) {
                            Text(
                                if (usePasswordMode) strings.pinLock else strings.passwordLock,
                                color = colors.accent
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    if (settings.hasConfiguredRecovery) {
                        TextButton(onClick = { showRecoveryDialog = true }) {
                            Text(strings.forgotPinRecover, color = colors.secondaryText)
                        }
                    }
                    if (onCancel != null) {
                        TextButton(onClick = onCancel) {
                            Text(strings.cancel, color = colors.secondaryText)
                        }
                    }
                }
            }
        }
    }

    if (showRecoveryDialog) {
        var answer by remember { mutableStateOf("") }
        var recError by remember { mutableStateOf<String?>(null) }
        var verifyRecTrigger by remember { mutableIntStateOf(0) }
        LaunchedEffect(verifyRecTrigger) {
            if (verifyRecTrigger > 0) {
                if (onVerifyRecovery(answer)) {
                    showRecoveryDialog = false
                    onUnlockSuccess()
                } else {
                    recError = strings.wrongCredentials
                }
            }
        }
        AlertDialog(
            onDismissRequest = { showRecoveryDialog = false },
            containerColor = colors.cardBackground,
            title = { Text(strings.recoveryQuestion, color = colors.accent) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(settings.recoveryQuestion.ifBlank { "Security Answer" }, color = colors.primaryText)
                    OutlinedTextField(
                        value = answer,
                        onValueChange = { answer = it; recError = null },
                        singleLine = true,
                        label = { Text("Answer") }
                    )
                    recError?.let { Text(it, color = ErrorRed, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                Button(onClick = { verifyRecTrigger++ }) { Text(strings.unlock) }
            },
            dismissButton = {
                TextButton(onClick = { showRecoveryDialog = false }) { Text(strings.cancel) }
            }
        )
    }
}
