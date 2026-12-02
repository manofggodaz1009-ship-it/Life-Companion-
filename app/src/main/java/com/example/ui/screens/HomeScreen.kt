package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.localization.BrandingConstants
import com.example.localization.LocalStrings
import com.example.tools.ToolRegistry
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.LocalAppColors
import com.example.ui.theme.SuccessGreen
import com.example.ui.tools.LuxuryCard
import com.example.ui.tools.ResultHighlightRow
import com.example.viewmodel.MainViewModel
import kotlinx.coroutines.delay
import java.text.DateFormat
import java.util.Date

@Composable
fun HomeScreen(
    viewModel: MainViewModel,
    onOpenTool: (Int) -> Unit,
    onOpenVoice: () -> Unit,
    onOpenCloudSync: () -> Unit
) {
    val colors = LocalAppColors.current
    val strings = LocalStrings.current

    val settings by viewModel.settings.collectAsState()
    val profile by viewModel.userProfile.collectAsState()
    val tasks by viewModel.tasks.collectAsState()
    val reminders by viewModel.reminders.collectAsState()
    val transactions by viewModel.transactions.collectAsState()
    val appFiles by viewModel.appFiles.collectAsState()
    val contacts by viewModel.contacts.collectAsState()
    val notes by viewModel.notes.collectAsState()
    val vaultItems by viewModel.allVaultItems.collectAsState()
    val favoriteIds by viewModel.favoriteToolIds.collectAsState()
    val activities by viewModel.activities.collectAsState()
    val notifications by viewModel.notifications.collectAsState()
    val storageStats by viewModel.storageStats.collectAsState()

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(15_000L)
        }
    }

    var globalSearch by remember { mutableStateOf("") }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var showCustomizeDialog by remember { mutableStateOf(false) }

    val hidden = settings.hiddenDashboardWidgets

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp)
    ) {
        // Welcome Header + Date/Time + Notifications + Customize
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "${strings.welcomeBack}, ${profile.fullName.ifBlank { BrandingConstants.OWNER_NAME }}",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.accent,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(nowMillis)),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText
                    )
                }
                Row {
                    IconButton(
                        onClick = onOpenVoice,
                        modifier = Modifier.testTag("home_voice_btn")
                    ) {
                        Icon(Icons.Filled.Mic, contentDescription = strings.voiceCommandTitle, tint = colors.accent)
                    }
                    IconButton(
                        onClick = { showNotificationsSheet = true },
                        modifier = Modifier.testTag("home_notifications_btn")
                    ) {
                        BadgedBox(badge = {
                            if (notifications.isNotEmpty()) {
                                Badge { Text(notifications.size.coerceAtMost(99).toString()) }
                            }
                        }) {
                            Icon(Icons.Filled.Notifications, contentDescription = strings.notifications, tint = colors.accent)
                        }
                    }
                    IconButton(
                        onClick = { showCustomizeDialog = true },
                        modifier = Modifier.testTag("home_customize_btn")
                    ) {
                        Icon(Icons.Filled.Tune, contentDescription = strings.customizeDashboard, tint = colors.accent)
                    }
                }
            }
        }

        // Luxury Branding Hero Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = colors.cardBackground)
            ) {
                Box(modifier = Modifier.fillMaxWidth().heightIn(min = 152.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.img_luxury_banner),
                        contentDescription = null,
                        modifier = Modifier.matchParentSize(),
                        contentScale = ContentScale.Crop,
                        alpha = 0.28f
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(colors.background.copy(alpha = 0.92f), colors.cardBackground.copy(alpha = 0.72f))
                                )
                            )
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_app_emblem),
                            contentDescription = BrandingConstants.APP_NAME,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .border(2.dp, colors.accent, CircleShape),
                            contentScale = ContentScale.Crop
                        )
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = BrandingConstants.APP_NAME,
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.accent,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = BrandingConstants.OWNER_NAME,
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.primaryText,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = BrandingConstants.MINISTRY_TAMIL,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.accent.copy(alpha = 0.95f)
                            )
                            Text(
                                text = BrandingConstants.MINISTRY_ENGLISH,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.secondaryText
                            )
                        }
                    }
                }
            }
        }

        // Global Feature Search
        item {
            OutlinedTextField(
                value = globalSearch,
                onValueChange = { globalSearch = it },
                label = { Text(strings.searchAllTools) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = colors.accent) },
                trailingIcon = {
                    if (globalSearch.isNotEmpty()) {
                        IconButton(onClick = { globalSearch = "" }) {
                            Icon(Icons.Filled.Clear, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("home_global_search")
            )
        }

        if (globalSearch.isNotBlank()) {
            val matchedTools = ToolRegistry.search(globalSearch).take(12)
            val matchedContacts = contacts.filter { it.name.contains(globalSearch, true) || it.phone.contains(globalSearch, true) }.take(4)
            val matchedNotes = notes.filter { it.title.contains(globalSearch, true) }.take(4)
            val matchedTasks = tasks.filter { it.title.contains(globalSearch, true) }.take(4)

            items(matchedTools, key = { "tool_${it.id}" }) { tool ->
                LuxuryCard(onClick = { onOpenTool(tool.id) }) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(tool.icon, contentDescription = null, tint = colors.accent)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(tool.title, color = colors.primaryText, style = MaterialTheme.typography.titleSmall)
                            Text("Tool • ${tool.category.defaultTitle}", color = colors.secondaryText, style = MaterialTheme.typography.labelSmall)
                        }
                        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = colors.accent)
                    }
                }
            }
            items(matchedContacts, key = { "c_${it.id}" }) { c ->
                LuxuryCard(onClick = { onOpenTool(78) }) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Person, contentDescription = null, tint = colors.accent)
                        Spacer(Modifier.width(10.dp))
                        Text("Contact: ${c.name} (${c.phone})", color = colors.primaryText)
                    }
                }
            }
            items(matchedNotes, key = { "n_${it.id}" }) { n ->
                LuxuryCard(onClick = { onOpenTool(111) }) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Note, contentDescription = null, tint = colors.accent)
                        Spacer(Modifier.width(10.dp))
                        Text("Note: ${n.title}", color = colors.primaryText)
                    }
                }
            }
            items(matchedTasks, key = { "t_${it.id}" }) { t ->
                LuxuryCard(onClick = { onOpenTool(106) }) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = colors.accent)
                        Spacer(Modifier.width(10.dp))
                        Text("Task: ${t.title}", color = colors.primaryText)
                    }
                }
            }
        } else {
            // Quick Actions
            if (!hidden.contains("QUICK_ACTIONS")) {
                item {
                    Text(strings.quickActions, style = MaterialTheme.typography.titleMedium, color = colors.accent, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    val quickList = listOf(
                        Triple(0, "Calculator", Icons.Filled.Calculate),
                        Triple(183, "Analytics", Icons.Filled.Insights),
                        Triple(184, "HW Security", Icons.Filled.VerifiedUser),
                        Triple(178, "E-Books", Icons.Filled.MenuBook),
                        Triple(179, "Prayer", Icons.Filled.AutoAwesome),
                        Triple(180, "Pomodoro", Icons.Filled.Timer),
                        Triple(181, "Voice Memo", Icons.Filled.GraphicEq),
                        Triple(182, "Tithe/Loan", Icons.Filled.Compare),
                        Triple(25, "Currency", Icons.Filled.CurrencyExchange),
                        Triple(106, "To-Do", Icons.Filled.CheckCircle),
                        Triple(176, "Voice AI", Icons.Filled.Mic),
                        Triple(177, "Cloud Sync", Icons.Filled.CloudSync)
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(quickList) { (id, label, icon) ->
                            LuxuryCard(
                                onClick = {
                                    when (id) {
                                        176 -> onOpenVoice()
                                        177 -> onOpenCloudSync()
                                        else -> onOpenTool(id)
                                    }
                                },
                                modifier = Modifier.width(104.dp).testTag("quick_action_$id")
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(icon, contentDescription = label, tint = colors.accent, modifier = Modifier.size(26.dp))
                                    Text(label, style = MaterialTheme.typography.labelMedium, color = colors.primaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }

            // Personal Wallet (5 Vaults)
            if (!hidden.contains("WALLET")) {
                item {
                    LuxuryCard(
                        onClick = { onOpenTool(171) },
                        modifier = Modifier.fillMaxWidth().testTag("home_personal_wallet_card")
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text(strings.personalWallet, style = MaterialTheme.typography.titleLarge, color = colors.accent, fontWeight = FontWeight.Bold)
                                    Text(strings.fiveVaultsSubtitle, style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
                                }
                                Icon(Icons.Filled.EnhancedEncryption, contentDescription = null, tint = colors.accent)
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                listOf(
                                    Triple(171, "Files", "FILE"),
                                    Triple(172, "Videos", "VIDEO"),
                                    Triple(173, "Docs", "DOCUMENT"),
                                    Triple(174, "Audio", "AUDIO"),
                                    Triple(175, "Images", "IMAGE")
                                ).forEach { (id, lbl, key) ->
                                    val cnt = vaultItems.count { it.vaultType == key }
                                    Column(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { onOpenTool(id) }
                                            .padding(horizontal = 8.dp, vertical = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text("$cnt", style = MaterialTheme.typography.titleMedium, color = colors.accent, fontWeight = FontWeight.Bold)
                                        Text(lbl, style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Favorite Tools
            if (!hidden.contains("FAVORITES") && favoriteIds.isNotEmpty()) {
                item {
                    Text(strings.favoriteTools, style = MaterialTheme.typography.titleMedium, color = colors.accent, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(favoriteIds.mapNotNull { ToolRegistry.byId(it) }) { tool ->
                            LuxuryCard(
                                onClick = { onOpenTool(tool.id) },
                                modifier = Modifier.width(140.dp)
                            ) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(tool.icon, contentDescription = tool.title, tint = colors.accent)
                                    Text(tool.title, color = colors.primaryText, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }

            // Expense Summary
            if (!hidden.contains("EXPENSES")) {
                item {
                    val income = transactions.filter { it.type == "INCOME" }.sumOf { it.amount }
                    val expense = transactions.filter { it.type == "EXPENSE" }.sumOf { it.amount }
                    LuxuryCard(onClick = { onOpenTool(124) }) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(strings.expenseSummary, style = MaterialTheme.typography.titleMedium, color = colors.accent, fontWeight = FontWeight.Bold)
                                Text("Open Ledger", style = MaterialTheme.typography.labelSmall, color = colors.accent)
                            }
                            ResultHighlightRow("Income", String.format("%.2f", income))
                            ResultHighlightRow("Expense", String.format("%.2f", expense))
                            ResultHighlightRow("Net Balance", String.format("%.2f", income - expense))
                        }
                    }
                }
            }

            // Tasks & Reminders
            if (!hidden.contains("TASKS")) {
                item {
                    val pendingTasks = tasks.filter { !it.isCompleted }.take(3)
                    LuxuryCard(onClick = { onOpenTool(106) }) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(strings.tasksAndReminders, style = MaterialTheme.typography.titleMedium, color = colors.accent, fontWeight = FontWeight.Bold)
                            Text("${tasks.count { !it.isCompleted }} pending tasks • ${reminders.count { it.isEnabled }} active reminders", color = colors.secondaryText, style = MaterialTheme.typography.bodySmall)
                            pendingTasks.forEach { t ->
                                Text("• ${t.title}", color = colors.primaryText, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }

            // Recent Files
            if (!hidden.contains("RECENT_FILES")) {
                item {
                    val recent = appFiles.filter { !it.isFolder && !it.isPrivate }.take(3)
                    LuxuryCard(onClick = { onOpenTool(98) }) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(strings.recentFiles, style = MaterialTheme.typography.titleMedium, color = colors.accent, fontWeight = FontWeight.Bold)
                            if (recent.isEmpty()) Text(strings.noItemsYet, color = colors.secondaryText, style = MaterialTheme.typography.bodySmall)
                            recent.forEach { f ->
                                Text("• ${f.name} (${f.sizeBytes / 1024} KB)", color = colors.primaryText, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            // Recent Activities
            if (!hidden.contains("ACTIVITIES") && activities.isNotEmpty()) {
                item {
                    LuxuryCard {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(strings.recentActivities, style = MaterialTheme.typography.titleMedium, color = colors.accent, fontWeight = FontWeight.Bold)
                            activities.take(4).forEach { act ->
                                Text("• [${act.category}] ${act.title}", color = colors.secondaryText, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            // Storage Usage
            if (!hidden.contains("STORAGE")) {
                item {
                    val usedPct = if (storageStats.totalDeviceBytes > 0) {
                        ((storageStats.totalDeviceBytes - storageStats.freeDeviceBytes).toFloat() / storageStats.totalDeviceBytes).coerceIn(0f, 1f)
                    } else 0f
                    LuxuryCard(onClick = { onOpenTool(101) }) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(strings.storageUsage, style = MaterialTheme.typography.titleMedium, color = colors.accent, fontWeight = FontWeight.Bold)
                            LinearProgressIndicator(progress = { usedPct }, modifier = Modifier.fillMaxWidth())
                            Text(
                                "App: ${storageStats.usedAppBytes / 1024} KB • Vaults: ${storageStats.vaultBytes / 1024} KB • Free: ${storageStats.freeDeviceBytes / (1024 * 1024)} MB",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.secondaryText
                            )
                        }
                    }
                }
            }
        }
    }

    if (showNotificationsSheet) {
        AlertDialog(
            onDismissRequest = { showNotificationsSheet = false },
            containerColor = colors.cardBackground,
            title = { Text(strings.notifications, color = colors.accent) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (notifications.isEmpty()) {
                        Text("No notifications yet.", color = colors.secondaryText)
                    } else {
                        notifications.take(8).forEach { n ->
                            Column {
                                Text(n.title, color = colors.primaryText, fontWeight = FontWeight.SemiBold)
                                Text(n.body, color = colors.secondaryText, style = MaterialTheme.typography.bodySmall)
                                HorizontalDivider(color = colors.border, modifier = Modifier.padding(top = 4.dp))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showNotificationsSheet = false }) { Text("OK") }
            }
        )
    }

    if (showCustomizeDialog) {
        val widgets = listOf(
            "QUICK_ACTIONS" to strings.quickActions,
            "WALLET" to strings.personalWallet,
            "FAVORITES" to strings.favoriteTools,
            "EXPENSES" to strings.expenseSummary,
            "TASKS" to strings.tasksAndReminders,
            "RECENT_FILES" to strings.recentFiles,
            "ACTIVITIES" to strings.recentActivities,
            "STORAGE" to strings.storageUsage
        )
        AlertDialog(
            onDismissRequest = { showCustomizeDialog = false },
            containerColor = colors.cardBackground,
            title = { Text(strings.customizeDashboard, color = colors.accent) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    widgets.forEach { (key, label) ->
                        val isVisible = !hidden.contains(key)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(label, color = colors.primaryText)
                            Switch(checked = isVisible, onCheckedChange = { viewModel.toggleDashboardWidget(key, it) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showCustomizeDialog = false }) { Text(strings.save) }
            }
        )
    }
}
