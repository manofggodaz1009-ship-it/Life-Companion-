package com.example.ui.tools

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.localization.LocalStrings
import com.example.tools.CalcResult
import com.example.tools.MathExpressionParser
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalAppColors
import com.example.viewmodel.MainViewModel

@Composable
fun AdvancedCalculatorScreen(
    viewModel: MainViewModel,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalAppColors.current
    val strings = LocalStrings.current
    val context = LocalContext.current
    val history by viewModel.calcHistory.collectAsStateWithLifecycle()

    var exprField by remember { mutableStateOf(TextFieldValue("")) }
    var memoryValue by remember { mutableDoubleStateOf(0.0) }
    var showScientific by remember { mutableStateOf(false) }
    var showHistorySheet by remember { mutableStateOf(false) }
    var finalResultText by remember { mutableStateOf<String?>(null) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val liveEval by remember(exprField.text) {
        derivedStateOf {
            if (exprField.text.isBlank()) null
            else MathExpressionParser.evaluate(exprField.text)
        }
    }

    fun insertAtCursor(token: String) {
        val text = exprField.text
        val sel = exprField.selection
        val start = sel.min.coerceIn(0, text.length)
        val end = sel.max.coerceIn(0, text.length)
        val newText = text.substring(0, start) + token + text.substring(end)
        exprField = TextFieldValue(newText, TextRange(start + token.length))
        errorText = null
        finalResultText = null
    }

    fun backspaceAtCursor() {
        val text = exprField.text
        val sel = exprField.selection
        val start = sel.min.coerceIn(0, text.length)
        val end = sel.max.coerceIn(0, text.length)
        if (start != end) {
            val newText = text.removeRange(start, end)
            exprField = TextFieldValue(newText, TextRange(start))
        } else if (start > 0) {
            val newText = text.removeRange(start - 1, start)
            exprField = TextFieldValue(newText, TextRange(start - 1))
        }
        errorText = null
        finalResultText = null
    }

    fun evaluateNow() {
        when (val res = MathExpressionParser.evaluate(exprField.text)) {
            is CalcResult.Success -> {
                finalResultText = res.formatted
                errorText = null
                viewModel.saveCalcHistory(exprField.text, res.formatted)
            }
            is CalcResult.Error -> {
                errorText = if (res.isDivisionByZero) strings.errorDivisionByZero else strings.errorInvalidExpression
                finalResultText = null
            }
        }
    }

    ToolScreenScaffold(
        title = strings.catCalculator,
        subtitle = "Smart % • Scientific • Direct Editing",
        isFavorite = isFavorite,
        onToggleFavorite = onToggleFavorite,
        onBack = onBack,
        actions = {
            IconButton(onClick = { showScientific = !showScientific }) {
                Icon(
                    imageVector = Icons.Filled.Functions,
                    contentDescription = "Scientific mode",
                    tint = if (showScientific) colors.accent else colors.secondaryText
                )
            }
            IconButton(onClick = { showHistorySheet = !showHistorySheet }) {
                Icon(Icons.Filled.History, contentDescription = "History", tint = colors.accent)
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Expression Display & Editable Input
            LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (memoryValue != 0.0) "M = ${MathExpressionParser.formatNumber(memoryValue)}" else "MEM: 0",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.accent
                        )
                        Row {
                            IconButton(
                                onClick = {
                                    val copyVal = finalResultText ?: (liveEval as? CalcResult.Success)?.formatted ?: exprField.text
                                    if (copyVal.isNotBlank()) {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("Calculator Result", copyVal))
                                        viewModel.postStatusMessage(strings.copied)
                                    }
                                },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = strings.copy, tint = colors.secondaryText, modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = {
                                    val res = finalResultText ?: (liveEval as? CalcResult.Success)?.formatted ?: ""
                                    if (exprField.text.isNotBlank()) {
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, "${exprField.text} = $res")
                                        }
                                        context.startActivity(Intent.createChooser(shareIntent, strings.share))
                                    }
                                },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = strings.share, tint = colors.secondaryText, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    BasicTextField(
                        value = exprField,
                        onValueChange = {
                            exprField = it
                            errorText = null
                            finalResultText = null
                        },
                        textStyle = TextStyle(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 26.sp,
                            color = colors.primaryText,
                            textAlign = TextAlign.End
                        ),
                        cursorBrush = SolidColor(colors.accent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                            .testTag("calc_expression_input"),
                        decorationBox = { inner ->
                            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                                if (exprField.text.isEmpty()) {
                                    Text(
                                        text = "1000 × 10%",
                                        style = TextStyle(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 24.sp,
                                            color = colors.secondaryText.copy(alpha = 0.45f)
                                        )
                                    )
                                }
                                inner()
                            }
                        }
                    )

                    HorizontalDivider(color = colors.border)
                    Spacer(Modifier.height(6.dp))

                    val displayVal = when {
                        errorText != null -> errorText!!
                        finalResultText != null -> "= $finalResultText"
                        liveEval is CalcResult.Success -> "= ${(liveEval as CalcResult.Success).formatted}"
                        else -> "0"
                    }
                    Text(
                        text = displayVal,
                        style = TextStyle(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = if (errorText != null) 16.sp else 30.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (errorText != null) ErrorRed else colors.accent
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("calc_result_text"),
                        textAlign = TextAlign.End
                    )
                }
            }

            // Quick Memory & Percentage Examples Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("MC", "MR", "M+", "M-", "MS").forEach { mem ->
                    AssistChip(
                        onClick = {
                            val currentVal = (liveEval as? CalcResult.Success)?.value ?: 0.0
                            when (mem) {
                                "MC" -> memoryValue = 0.0
                                "MR" -> insertAtCursor(MathExpressionParser.formatNumber(memoryValue))
                                "M+" -> memoryValue += currentVal
                                "M-" -> memoryValue -= currentVal
                                "MS" -> memoryValue = currentVal
                            }
                        },
                        label = { Text(mem, style = MaterialTheme.typography.labelSmall, color = colors.accent) }
                    )
                }
                AssistChip(
                    onClick = { exprField = TextFieldValue("1000 × 10%", TextRange(10)) },
                    label = { Text("1000×10%", style = MaterialTheme.typography.labelSmall) }
                )
                AssistChip(
                    onClick = { exprField = TextFieldValue("(1000 + 500) × 10%", TextRange(18)) },
                    label = { Text("(1000+500)×10%", style = MaterialTheme.typography.labelSmall) }
                )
            }

            if (showScientific) {
                val sciRows = listOf(
                    listOf("sin(", "cos(", "tan(", "ln(", "log("),
                    listOf("√(", "^", "!", "1/(", " mod "),
                    listOf("π", "e", "asin(", "acos(", "abs(")
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    sciRows.forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            row.forEach { key ->
                                OutlinedButton(
                                    onClick = { insertAtCursor(key) },
                                    modifier = Modifier.weight(1f).height(40.dp),
                                    contentPadding = PaddingValues(0.dp),
                                    border = BorderStroke(1.dp, colors.border)
                                ) {
                                    Text(key.trim(), fontSize = 12.sp, color = colors.accent)
                                }
                            }
                        }
                    }
                }
            }

            // Main Keypad
            val keypadRows = listOf(
                listOf("AC", "(", ")", "%", "÷"),
                listOf("7", "8", "9", "×", "√("),
                listOf("4", "5", "6", "−", "^"),
                listOf("1", "2", "3", "+", "!"),
                listOf("±", "0", ".", "⌫", "=")
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                keypadRows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        row.forEach { label ->
                            val isEquals = label == "="
                            val isOp = label in listOf("÷", "×", "−", "+", "%", "(", ")", "√(", "^", "!")
                            val isClear = label == "AC"
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .testTag("calc_btn_$label")
                                    .clickable {
                                        when (label) {
                                            "AC" -> {
                                                exprField = TextFieldValue("")
                                                finalResultText = null
                                                errorText = null
                                            }
                                            "⌫" -> backspaceAtCursor()
                                            "=" -> evaluateNow()
                                            "±" -> {
                                                val t = exprField.text
                                                exprField = if (t.startsWith("-")) {
                                                    TextFieldValue(t.drop(1), TextRange((t.length - 1).coerceAtLeast(0)))
                                                } else {
                                                    TextFieldValue("-$t", TextRange(t.length + 1))
                                                }
                                            }
                                            else -> insertAtCursor(label)
                                        }
                                    },
                                shape = RoundedCornerShape(14.dp),
                                color = when {
                                    isEquals -> colors.accent
                                    isClear -> ErrorRed.copy(alpha = 0.2f)
                                    isOp -> colors.elevatedSurface
                                    else -> colors.cardBackground
                                },
                                border = BorderStroke(1.dp, if (isEquals) colors.accent else colors.border)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (label == "⌫") {
                                        Icon(
                                            Icons.AutoMirrored.Filled.Backspace,
                                            contentDescription = "Backspace",
                                            tint = colors.accent
                                        )
                                    } else {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = when {
                                                isEquals -> colors.background
                                                isClear -> ErrorRed
                                                isOp -> colors.accent
                                                else -> colors.primaryText
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showHistorySheet) {
        AlertDialog(
            onDismissRequest = { showHistorySheet = false },
            containerColor = colors.cardBackground,
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Expression History", color = colors.accent)
                    TextButton(onClick = { viewModel.clearCalcHistory() }) {
                        Text("Clear", color = ErrorRed)
                    }
                }
            },
            text = {
                if (history.isEmpty()) {
                    Text("No calculations yet.", color = colors.secondaryText)
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                        items(history, key = { it.id }) { item ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        exprField = TextFieldValue(item.expression, TextRange(item.expression.length))
                                        finalResultText = item.result
                                        showHistorySheet = false
                                    }
                                    .padding(vertical = 8.dp)
                            ) {
                                Text(item.expression, color = colors.secondaryText, style = MaterialTheme.typography.bodySmall)
                                Text("= ${item.result}", color = colors.accent, style = MaterialTheme.typography.titleMedium)
                                HorizontalDivider(color = colors.border, modifier = Modifier.padding(top = 6.dp))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHistorySheet = false }) { Text("Close") }
            }
        )
    }
}
