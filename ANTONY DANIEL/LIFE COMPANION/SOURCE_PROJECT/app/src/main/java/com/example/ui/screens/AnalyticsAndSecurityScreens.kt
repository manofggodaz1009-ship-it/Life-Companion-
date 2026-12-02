package com.example.ui.screens

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.localization.BrandingConstants
import com.example.localization.LocalStrings
import com.example.security.BiometricHelper
import com.example.security.CryptoManager
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.LocalAppColors
import com.example.ui.theme.SuccessGreen
import com.example.ui.tools.LuxuryCard
import com.example.ui.tools.ResultHighlightRow
import com.example.ui.tools.ToolScreenScaffold
import com.example.viewmodel.MainViewModel
import java.text.DateFormat
import java.util.Date

/**
 * Tool #183: Life Analytics & Productivity Insights Studio
 * Live Compose Canvas charts + cross-module metrics across Tasks, Habits, Finance, Prayer, E-Books, and Vaults.
 */
@Composable
fun LifeAnalyticsInsightsScreen(
    viewModel: MainViewModel,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalAppColors.current
    val strings = LocalStrings.current
    val context = LocalContext.current

    val tasks by viewModel.tasks.collectAsState()
    val reminders by viewModel.reminders.collectAsState()
    val transactions by viewModel.transactions.collectAsState()
    val notes by viewModel.notes.collectAsState()
    val eBooks by viewModel.localEBooks.collectAsState()
    val vaultItems by viewModel.allVaultItems.collectAsState()
    val settings by viewModel.settings.collectAsState()

    val completedTasks = tasks.count { it.isCompleted }
    val totalTasks = tasks.size
    val taskRatio = if (totalTasks > 0) completedTasks.toFloat() / totalTasks.toFloat() else 0f

    val totalIncome = transactions.filter { it.type == "INCOME" }.sumOf { it.amount }
    val totalExpense = transactions.filter { it.type == "EXPENSE" && !it.category.equals("Giving", ignoreCase = true) }.sumOf { it.amount }
    val totalGiving = transactions.filter { it.category.equals("Giving", ignoreCase = true) }.sumOf { it.amount }
    val netBalance = totalIncome - totalExpense - totalGiving

    val prayerCount = notes.count { it.category == "PRAYER" }
    val praiseCount = notes.count { it.category == "PRAISE" }
    val activeReminders = reminders.count { it.isEnabled }
    val publicBooks = eBooks.count { it.visibility == "PUBLIC" }
    val privateBooks = eBooks.count { it.visibility != "PUBLIC" }

    val executiveReport = remember(
        totalTasks, completedTasks, totalIncome, totalExpense, totalGiving,
        prayerCount, praiseCount, activeReminders, settings.pomodoroSessions, eBooks.size, vaultItems.size
    ) {
        buildString {
            appendLine("=== ${BrandingConstants.APP_NAME} — Executive Life Report ===")
            appendLine("Owner: ${BrandingConstants.OWNER_NAME}")
            appendLine("Ministry: ${BrandingConstants.MINISTRY_TAMIL} / ${BrandingConstants.MINISTRY_ENGLISH}")
            appendLine("Generated: ${DateFormat.getDateTimeInstance().format(Date())}")
            appendLine()
            appendLine("[Productivity]")
            appendLine("Tasks Completed: $completedTasks / $totalTasks (${(taskRatio * 100).toInt()}%)")
            appendLine("Active Reminders: $activeReminders")
            appendLine("Pomodoro Focus Sessions: ${settings.pomodoroSessions}")
            appendLine()
            appendLine("[Finance]")
            appendLine("Total Income: ${String.format("%.2f", totalIncome)}")
            appendLine("Total Expenses: ${String.format("%.2f", totalExpense)}")
            appendLine("Tithe & Ministry Giving: ${String.format("%.2f", totalGiving)}")
            appendLine("Net Balance: ${String.format("%.2f", netBalance)}")
            appendLine()
            appendLine("[Faith, Knowledge & Security]")
            appendLine("Active Prayers: $prayerCount | Answered Praises: $praiseCount")
            appendLine("E-Books: ${eBooks.size} (Public: $publicBooks, Private: $privateBooks)")
            appendLine("AES-256-GCM Encrypted Vault Items: ${vaultItems.size}")
        }
    }

    ToolScreenScaffold(
        title = "Life Analytics & Insights Studio",
        subtitle = "Cross-Module Visual Charts & Executive Summary",
        onBack = onBack,
        isFavorite = isFavorite,
        onToggleFavorite = onToggleFavorite
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            // Task Completion & Focus Ring
            item {
                LuxuryCard {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Productivity & Focus Completion", style = MaterialTheme.typography.titleMedium, color = colors.accent, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            Box(modifier = Modifier.size(120.dp), contentAlignment = Alignment.Center) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val stroke = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
                                    drawArc(
                                        color = colors.border,
                                        startAngle = -90f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        style = stroke
                                    )
                                    drawArc(
                                        color = SuccessGreen,
                                        startAngle = -90f,
                                        sweepAngle = (360f * taskRatio).coerceAtLeast(if (completedTasks > 0) 8f else 0f),
                                        useCenter = false,
                                        style = stroke
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("${(taskRatio * 100).toInt()}%", style = MaterialTheme.typography.titleLarge, color = colors.primaryText, fontWeight = FontWeight.Bold)
                                    Text("Tasks Done", style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
                                }
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                ResultHighlightRow("Completed / Total", "$completedTasks / $totalTasks")
                                ResultHighlightRow("Active Reminders", "$activeReminders")
                                ResultHighlightRow("Pomodoro Sessions", "${settings.pomodoroSessions}")
                            }
                        }
                    }
                }
            }

            // Financial Breakdown Bar Chart (Canvas)
            item {
                LuxuryCard {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Income vs Expenses vs Giving", style = MaterialTheme.typography.titleMedium, color = colors.accent, fontWeight = FontWeight.Bold)
                        val maxVal = maxOf(totalIncome, totalExpense, totalGiving, 1.0).toFloat()
                        val barItems = listOf(
                            Triple("Income", totalIncome.toFloat(), SuccessGreen),
                            Triple("Expense", totalExpense.toFloat(), ErrorRed),
                            Triple("Giving", totalGiving.toFloat(), colors.accent)
                        )
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp)
                                .padding(horizontal = 8.dp)
                        ) {
                            val barWidth = size.width / (barItems.size * 2f)
                            val maxBarH = size.height - 16f
                            barItems.forEachIndexed { idx, (_, amount, barColor) ->
                                val ratio = (amount / maxVal).coerceIn(0f, 1f)
                                val barHeight = (maxBarH * ratio).coerceAtLeast(if (amount > 0f) 10f else 4f)
                                val left = (idx * 2f + 0.5f) * barWidth
                                drawRect(
                                    color = barColor,
                                    topLeft = Offset(left, size.height - barHeight),
                                    size = Size(barWidth, barHeight)
                                )
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            barItems.forEach { (label, amt, barColor) ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(label, style = MaterialTheme.typography.labelSmall, color = barColor, fontWeight = FontWeight.Bold)
                                    Text(String.format("%.0f", amt), style = MaterialTheme.typography.bodySmall, color = colors.primaryText)
                                }
                            }
                        }
                        HorizontalDivider(color = colors.border)
                        ResultHighlightRow("Net Balance", String.format("%.2f", netBalance))
                    }
                }
            }

            // Faith, E-Books & Encrypted Vault Summary
            item {
                LuxuryCard {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Faith, Knowledge & Vault Health", style = MaterialTheme.typography.titleMedium, color = colors.accent, fontWeight = FontWeight.Bold)
                        ResultHighlightRow("Prayers / Answered Praises", "$prayerCount / $praiseCount")
                        ResultHighlightRow("E-Books (Public / Private)", "${eBooks.size} ($publicBooks / $privateBooks)")
                        ResultHighlightRow("AES-256 Vault Items", "${vaultItems.size}")
                        ResultHighlightRow("All Notes & Diary Entries", "${notes.size}")
                    }
                }
            }

            // Share / Export Executive Report
            item {
                Button(
                    onClick = {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "${BrandingConstants.APP_NAME} — Life Analytics Report")
                            putExtra(Intent.EXTRA_TEXT, executiveReport)
                        }
                        context.startActivity(Intent.createChooser(intent, strings.share))
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("share_analytics_report_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, tint = colors.background)
                    Spacer(Modifier.width(8.dp))
                    Text("Share Executive Life Report", color = colors.background, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/**
 * Tool #184: Hardware Biometric & Security Center
 * Uses ONLY Official Android Framework APIs (android.hardware.biometrics.*, KeyGenParameterSpec, KeyInfo, PackageManager).
 */
@Composable
fun HardwareSecurityCenterScreen(
    viewModel: MainViewModel,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalAppColors.current
    val context = LocalContext.current
    val activity = context as? Activity

    val report = remember { BiometricHelper.inspectHardwareSecurity(context) }
    val appFingerprints = remember { BiometricHelper.getAppSigningFingerprints(context) }

    var testResultMsg by remember { mutableStateOf<String?>(null) }
    var testPassed by remember { mutableStateOf(false) }

    // File / Text SHA-256 Integrity Inspector
    var textToHash by remember { mutableStateOf("") }
    var fileHashResult by remember { mutableStateOf<String?>(null) }

    val fileDigestLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            try {
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                if (bytes != null) {
                    val hex = CryptoManager.sha256Hex(bytes)
                    fileHashResult = "File Size: ${bytes.size} bytes\nSHA-256:\n$hex"
                }
            } catch (e: Exception) {
                fileHashResult = "Error reading file: ${e.localizedMessage}"
            }
        }
    }

    ToolScreenScaffold(
        title = "Hardware Biometric & Security Center",
        subtitle = "Official Android OS Biometrics • Keystore TEE • Signing Verification",
        onBack = onBack,
        isFavorite = isFavorite,
        onToggleFavorite = onToggleFavorite
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            // Official OS Hardware Biometric Status Card
            item {
                LuxuryCard {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Fingerprint, contentDescription = null, tint = colors.accent)
                            Text("Official Android OS Hardware Biometric", style = MaterialTheme.typography.titleMedium, color = colors.accent, fontWeight = FontWeight.Bold)
                        }
                        ResultHighlightRow("Android API Level", "API ${report.apiLevel} (Android ${Build.VERSION.RELEASE})")
                        ResultHighlightRow(
                            "Sensor Readiness",
                            when (report.biometricStatus) {
                                BiometricHelper.BiometricStatus.AVAILABLE -> "Hardware Ready"
                                BiometricHelper.BiometricStatus.NONE_ENROLLED -> "Hardware Present (Not Enrolled)"
                                BiometricHelper.BiometricStatus.UNAVAILABLE -> "Unavailable on Device"
                            }
                        )
                        ResultHighlightRow("BIOMETRIC_STRONG (Class 3)", if (report.strongBiometricHardware) "Supported" else "Not Detected")
                        ResultHighlightRow("Fingerprint / Face / Iris", "${report.hasFingerprintFeature} / ${report.hasFaceFeature} / ${report.hasIrisFeature}")
                        ResultHighlightRow("StrongBox HSM", if (report.hasStrongBoxKeystore) "Available" else "TEE Standard")
                        ResultHighlightRow("Keystore Security Level", report.keystoreSecurityLevel)
                        Text(
                            report.officialEngine,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.secondaryText
                        )

                        Button(
                            onClick = {
                                if (activity == null) {
                                    testPassed = false
                                    testResultMsg = "Activity context unavailable."
                                } else {
                                    BiometricHelper.authenticate(
                                        activity = activity,
                                        title = "Hardware Biometric Verification",
                                        subtitle = "Official Android OS BiometricPrompt + Hardware CryptoObject",
                                        negativeButtonText = "Cancel",
                                        onSuccess = {},
                                        onSuccessWithProof = { hwVerified ->
                                            testPassed = true
                                            testResultMsg = if (hwVerified) {
                                                "Hardware TEE ECDSA CryptoObject signature verified successfully!"
                                            } else {
                                                "Official Android OS Biometric authentication succeeded!"
                                            }
                                        },
                                        onError = { err ->
                                            testPassed = false
                                            testResultMsg = err
                                        },
                                        onFallbackToPin = {
                                            testPassed = false
                                            testResultMsg = "Biometric prompt dismissed or unavailable."
                                        }
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("hw_biometric_selftest_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                        ) {
                            Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = colors.background)
                            Spacer(Modifier.width(8.dp))
                            Text("Test Hardware Biometric Sensor", color = colors.background, fontWeight = FontWeight.Bold)
                        }

                        testResultMsg?.let { msg ->
                            Surface(
                                color = if (testPassed) SuccessGreen.copy(alpha = 0.16f) else ErrorRed.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (testPassed) SuccessGreen else ErrorRed)
                            ) {
                                Text(
                                    msg,
                                    color = if (testPassed) SuccessGreen else ErrorRed,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            // Live APK Signing Certificate Ownership Verifier
            item {
                LuxuryCard {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Key, contentDescription = null, tint = colors.accent)
                            Text("App Signing Certificate Ownership", style = MaterialTheme.typography.titleMedium, color = colors.accent, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            "Package: ${context.packageName} • Owner: ${BrandingConstants.OWNER_NAME}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.secondaryText
                        )
                        if (appFingerprints.isEmpty()) {
                            Text("Certificate info unavailable.", color = colors.secondaryText, style = MaterialTheme.typography.bodySmall)
                        } else {
                            appFingerprints.forEachIndexed { idx, (sha1, sha256) ->
                                Text("Signer #${idx + 1} SHA-1:", style = MaterialTheme.typography.labelMedium, color = colors.accent, fontWeight = FontWeight.Bold)
                                Text(sha1, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace, color = colors.primaryText)
                                Text("Signer #${idx + 1} SHA-256:", style = MaterialTheme.typography.labelMedium, color = colors.accent, fontWeight = FontWeight.Bold)
                                Text(sha256, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace, color = colors.primaryText)
                                OutlinedButton(
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("App Signing Fingerprints", "SHA-1: $sha1\nSHA-256: $sha256"))
                                        viewModel.postStatusMessage("Copied signing fingerprints")
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Copy SHA-1 & SHA-256 Fingerprints")
                                }
                            }
                        }
                    }
                }
            }

            // SHA-256 File & Text Integrity Verifier
            item {
                LuxuryCard {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("SHA-256 File & Text Integrity Verifier", style = MaterialTheme.typography.titleMedium, color = colors.accent, fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = textToHash,
                            onValueChange = { textToHash = it },
                            label = { Text("Enter text to compute SHA-256 digest") },
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth().testTag("sha256_text_input")
                        )
                        if (textToHash.isNotEmpty()) {
                            val digest = remember(textToHash) { CryptoManager.sha256Hex(textToHash.toByteArray(Charsets.UTF_8)) }
                            Text(
                                "Text SHA-256:\n$digest",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                color = SuccessGreen
                            )
                        }
                        OutlinedButton(
                            onClick = { fileDigestLauncher.launch(arrayOf("*/*")) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.FileOpen, contentDescription = null, tint = colors.accent)
                            Spacer(Modifier.width(8.dp))
                            Text("Verify Any File SHA-256 Checksum")
                        }
                        fileHashResult?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace, color = colors.primaryText)
                        }
                    }
                }
            }
        }
    }
}
