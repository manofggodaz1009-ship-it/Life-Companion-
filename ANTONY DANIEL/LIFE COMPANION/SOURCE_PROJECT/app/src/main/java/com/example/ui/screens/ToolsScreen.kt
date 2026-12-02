package com.example.ui.screens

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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.localization.LocalStrings
import com.example.tools.ToolCategory
import com.example.tools.ToolRegistry
import com.example.ui.theme.LocalAppColors
import com.example.ui.tools.LuxuryCard
import com.example.viewmodel.MainViewModel

@Composable
fun ToolsScreen(
    viewModel: MainViewModel,
    onOpenTool: (Int) -> Unit,
    onOpenVoice: () -> Unit,
    onOpenCloudSync: () -> Unit
) {
    val colors = LocalAppColors.current
    val strings = LocalStrings.current
    val settings by viewModel.settings.collectAsState()
    val favoriteIds by viewModel.favoriteToolIds.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<ToolCategory?>(null) }

    val filtered = remember(searchQuery, selectedCategory) {
        ToolRegistry.search(searchQuery).filter { tool ->
            selectedCategory == null || tool.category == selectedCategory
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp)
    ) {
        item {
            Text(
                text = strings.all170Tools,
                style = MaterialTheme.typography.headlineLarge,
                color = colors.accent,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${ToolRegistry.allTools.size} Working Tools & Encrypted Vaults",
                style = MaterialTheme.typography.bodySmall,
                color = colors.secondaryText
            )
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text(strings.searchAllTools) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = colors.accent) },
                trailingIcon = {
                    IconButton(onClick = onOpenVoice) {
                        Icon(Icons.Filled.Mic, contentDescription = strings.voiceCommandTitle, tint = colors.accent)
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("tools_search_input")
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onOpenVoice,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.RecordVoiceOver, contentDescription = null, tint = colors.accent)
                    Spacer(Modifier.width(6.dp))
                    Text("Voice AI Cmd", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onOpenCloudSync,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.CloudSync, contentDescription = null, tint = colors.accent)
                    Spacer(Modifier.width(6.dp))
                    Text("Cloud Sync", maxLines = 1)
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("All (${ToolRegistry.allTools.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.accent,
                            selectedLabelColor = colors.background
                        )
                    )
                }
                items(ToolCategory.entries) { cat ->
                    val title = when (cat) {
                        ToolCategory.CALCULATOR -> strings.catCalculator
                        ToolCategory.FINANCIAL -> strings.catFinancial
                        ToolCategory.UNIT_CONVERTERS -> strings.catUnitConverters
                        ToolCategory.DATE_TIME -> strings.catDateTime
                        ToolCategory.TEXT_DOCS -> strings.catTextDocs
                        ToolCategory.CONTACTS -> strings.catContacts
                        ToolCategory.FILE_MANAGER -> strings.catFileManager
                        ToolCategory.ORGANIZER -> strings.catOrganizer
                        ToolCategory.FINANCE_MGR -> strings.catFinanceMgr
                        ToolCategory.EMERGENCY -> strings.catEmergency
                        ToolCategory.UTILITIES -> strings.catUtilities
                        ToolCategory.VAULTS -> strings.catVaults
                    }
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                        label = { Text(title) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.accent,
                            selectedLabelColor = colors.background
                        )
                    )
                }
            }
        }

        items(filtered, key = { it.id }) { tool ->
            val isPinned = favoriteIds.contains(tool.id)
            val isModuleLocked = tool.moduleLockKey != null && settings.lockedModules.contains(tool.moduleLockKey)
            LuxuryCard(
                onClick = { onOpenTool(tool.id) },
                modifier = Modifier.fillMaxWidth().testTag("tool_card_${tool.id}")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(tool.icon, contentDescription = tool.title, tint = colors.accent, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = if (tool.id in 1..170) "#${tool.id} ${tool.title}" else tool.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.primaryText,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = tool.category.defaultTitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.secondaryText
                        )
                    }
                    if (isModuleLocked) {
                        Icon(Icons.Filled.Lock, contentDescription = strings.locked, tint = colors.accent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                    }
                    IconButton(onClick = { viewModel.toggleFavoriteTool(tool.id) }) {
                        Icon(
                            imageVector = if (isPinned) Icons.Filled.Star else Icons.Filled.StarOutline,
                            contentDescription = "Favorite",
                            tint = if (isPinned) colors.accent else colors.secondaryText
                        )
                    }
                }
            }
        }
    }
}
