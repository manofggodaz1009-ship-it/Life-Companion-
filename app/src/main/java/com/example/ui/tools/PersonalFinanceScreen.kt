package com.example.ui.tools

import android.content.Intent
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.BudgetEntity
import com.example.data.FinanceTransactionEntity
import com.example.tools.MathExpressionParser
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.LocalAppColors
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.viewmodel.MainViewModel
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun PersonalFinanceScreen(
    initialToolId: Int,
    viewModel: MainViewModel,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalAppColors.current
    val context = LocalContext.current
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val budgets by viewModel.budgets.collectAsStateWithLifecycle()

    val subTabs = listOf("Ledger", "Debt/Lend/Borrow", "Budgets & Goals", "Reports & Export")
    var activeTab by remember {
        mutableIntStateOf(
            when (initialToolId) {
                in 131..133 -> 1
                in 134..136 -> 2
                in 137..140 -> 3
                else -> 0
            }
        )
    }

    var searchQuery by remember { mutableStateOf("") }
    var txTitle by remember { mutableStateOf("") }
    var txAmount by remember { mutableStateOf("") }
    var txType by remember { mutableStateOf("EXPENSE") }
    var txMode by remember { mutableStateOf("Cash") }
    var txCategory by remember { mutableStateOf("General") }
    var txCounterparty by remember { mutableStateOf("") }

    val totalIncome = remember(transactions) { transactions.filter { it.type == "INCOME" || it.type == "CREDIT" }.sumOf { it.amount } }
    val totalExpense = remember(transactions) { transactions.filter { it.type == "EXPENSE" || it.type == "DEBIT" }.sumOf { it.amount } }
    val cashBal = remember(transactions) {
        transactions.filter { it.accountMode == "Cash" }.sumOf { if (it.type == "INCOME" || it.type == "CREDIT") it.amount else -it.amount }
    }
    val bankBal = remember(transactions) {
        transactions.filter { it.accountMode == "Bank" || it.accountMode == "UPI" }.sumOf { if (it.type == "INCOME" || it.type == "CREDIT") it.amount else -it.amount }
    }

    ToolScreenScaffold(
        title = "Personal Finance (124–140)",
        subtitle = "Manual Ledger • Offline Budgets • CSV & PDF Reports",
        isFavorite = isFavorite,
        onToggleFavorite = onToggleFavorite,
        onBack = onBack
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ResultHighlightRow("Total Income / Credit", MathExpressionParser.formatNumber(totalIncome))
                    ResultHighlightRow("Total Expense / Debit", MathExpressionParser.formatNumber(totalExpense))
                    ResultHighlightRow("Net Balance", MathExpressionParser.formatNumber(totalIncome - totalExpense))
                    Text(
                        "Cash: ${MathExpressionParser.formatNumber(cashBal)} • Manual Bank/UPI: ${MathExpressionParser.formatNumber(bankBal)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText
                    )
                    Text(
                        "Offline manual ledger (no live bank connection)",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accent.copy(alpha = 0.8f)
                    )
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(subTabs.indices.toList()) { idx ->
                    FilterChip(selected = activeTab == idx, onClick = { activeTab = idx }, label = { Text(subTabs[idx]) })
                }
            }

            when (activeTab) {
                0, 1 -> {
                    val types = if (activeTab == 0) listOf("INCOME", "EXPENSE", "CREDIT", "DEBIT") else listOf("DEBT", "LENDING", "BORROWING")
                    if (txType !in types) txType = types.first()

                    LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(types) { t -> FilterChip(selected = txType == t, onClick = { txType = t }, label = { Text(t) }) }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = txTitle, onValueChange = { txTitle = it }, label = { Text("Description") }, singleLine = true, modifier = Modifier.weight(1.4f))
                                OutlinedTextField(
                                    value = txAmount,
                                    onValueChange = { txAmount = it },
                                    label = { Text("Amount") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (activeTab == 0) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("Cash", "Bank", "UPI", "Card").forEach { m ->
                                        FilterChip(selected = txMode == m, onClick = { txMode = m }, label = { Text(m) })
                                    }
                                }
                            } else {
                                OutlinedTextField(value = txCounterparty, onValueChange = { txCounterparty = it }, label = { Text("Person / Institution") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            }
                            Button(
                                onClick = {
                                    val amt = txAmount.toDoubleOrNull() ?: 0.0
                                    if (txTitle.isNotBlank() && amt > 0) {
                                        viewModel.saveTransaction(
                                            FinanceTransactionEntity(
                                                title = txTitle.trim(),
                                                amount = amt,
                                                type = txType,
                                                accountMode = txMode,
                                                category = txCategory,
                                                counterparty = txCounterparty.trim()
                                            )
                                        )
                                        txTitle = ""; txAmount = ""; txCounterparty = ""
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Record $txType", color = colors.background, fontWeight = FontWeight.Bold) }
                        }
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        label = { Text("Search transactions...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    val filteredTx = transactions.filter {
                        val matchesTab = if (activeTab == 0) it.type in listOf("INCOME", "EXPENSE", "CREDIT", "DEBIT") else it.type in listOf("DEBT", "LENDING", "BORROWING")
                        val q = searchQuery.trim().lowercase()
                        matchesTab && (q.isEmpty() || it.title.lowercase().contains(q) || it.counterparty.lowercase().contains(q))
                    }
                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(filteredTx, key = { it.id }) { tx ->
                            LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(tx.title, color = colors.primaryText, fontWeight = FontWeight.Bold)
                                        Text(
                                            "${tx.type} • ${tx.accountMode}${if (tx.counterparty.isNotBlank()) " • ${tx.counterparty}" else ""}",
                                            color = colors.secondaryText,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    Text(
                                        MathExpressionParser.formatNumber(tx.amount),
                                        color = if (tx.type == "INCOME" || tx.type == "CREDIT") SuccessGreen else ErrorRed,
                                        fontWeight = FontWeight.Bold
                                    )
                                    IconButton(onClick = { viewModel.deleteTransaction(tx.id) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = colors.secondaryText)
                                    }
                                }
                            }
                        }
                    }
                }
                2 -> {
                    // Budgets & Savings Goals
                    var bName by remember { mutableStateOf("") }
                    var bLimit by remember { mutableStateOf("") }
                    var isGoal by remember { mutableStateOf(false) }
                    LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(if (isGoal) "New Savings Goal" else "New Category / Monthly Budget", color = colors.accent, fontWeight = FontWeight.Bold)
                                Switch(checked = isGoal, onCheckedChange = { isGoal = it })
                            }
                            OutlinedTextField(value = bName, onValueChange = { bName = it }, label = { Text("Budget / Goal Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = bLimit, onValueChange = { bLimit = it }, label = { Text("Target / Limit Amount") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                            Button(onClick = {
                                val amt = bLimit.toDoubleOrNull() ?: 0.0
                                if (bName.isNotBlank() && amt > 0) {
                                    viewModel.saveBudget(BudgetEntity(name = bName.trim(), category = bName.trim(), limitAmount = amt, isSavingsGoal = isGoal))
                                    bName = ""; bLimit = ""
                                }
                            }, colors = ButtonDefaults.buttonColors(containerColor = colors.accent), modifier = Modifier.fillMaxWidth()) {
                                Text("Save", color = colors.background)
                            }
                        }
                    }
                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(budgets, key = { it.id }) { b ->
                            LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("${b.name} (${if (b.isSavingsGoal) "Goal" else "Budget"})", color = colors.primaryText, fontWeight = FontWeight.Bold)
                                        IconButton(onClick = { viewModel.deleteBudget(b.id) }) { Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = ErrorRed) }
                                    }
                                    val progress = if (b.limitAmount > 0) (b.savedOrGoalAmount / b.limitAmount).toFloat().coerceIn(0f, 1f) else 0f
                                    LinearProgressIndicator(progress = { progress }, color = colors.accent, modifier = Modifier.fillMaxWidth())
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${MathExpressionParser.formatNumber(b.savedOrGoalAmount)} / ${MathExpressionParser.formatNumber(b.limitAmount)}", color = colors.secondaryText)
                                        TextButton(onClick = {
                                            viewModel.saveBudget(b.copy(savedOrGoalAmount = b.savedOrGoalAmount + (b.limitAmount * 0.1)))
                                        }) { Text("+10%") }
                                    }
                                }
                            }
                        }
                    }
                }
                3 -> {
                    // Financial Reports Chart + CSV & PDF Export
                    LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Income vs Expense Chart", color = colors.accent, fontWeight = FontWeight.Bold)
                            val maxVal = maxOf(totalIncome, totalExpense, 1.0)
                            Canvas(modifier = Modifier.fillMaxWidth().height(120.dp)) {
                                val incW = ((totalIncome / maxVal) * size.width * 0.85f).toFloat()
                                val expW = ((totalExpense / maxVal) * size.width * 0.85f).toFloat()
                                drawRect(color = SuccessGreen, topLeft = Offset(0f, 16f), size = Size(incW, 34f))
                                drawRect(color = ErrorRed, topLeft = Offset(0f, 68f), size = Size(expW, 34f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = {
                                        val csvFile = File(context.cacheDir, "life_companion_finance.csv")
                                        val csv = buildString {
                                            appendLine("ID,Title,Type,Amount,Mode,Counterparty,Date")
                                            transactions.forEach { tx ->
                                                appendLine("\"${tx.id}\",\"${tx.title}\",${tx.type},${tx.amount},${tx.accountMode},\"${tx.counterparty}\",${Date(tx.timestamp)}")
                                            }
                                        }
                                        csvFile.writeText(csv)
                                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", csvFile)
                                        val share = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/csv"
                                            putExtra(Intent.EXTRA_STREAM, uri)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(Intent.createChooser(share, "Export Finance CSV"))
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                                    modifier = Modifier.weight(1f)
                                ) { Text("Export CSV", color = colors.background) }

                                OutlinedButton(
                                    onClick = {
                                        val pdfFile = generateFinancePdfReport(context, transactions, totalIncome, totalExpense)
                                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pdfFile)
                                        val share = Intent(Intent.ACTION_SEND).apply {
                                            type = "application/pdf"
                                            putExtra(Intent.EXTRA_STREAM, uri)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(Intent.createChooser(share, "Share PDF Statement"))
                                    },
                                    modifier = Modifier.weight(1f)
                                ) { Text("Export PDF") }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun generateFinancePdfReport(
    context: android.content.Context,
    list: List<FinanceTransactionEntity>,
    income: Double,
    expense: Double
): File {
    val doc = PdfDocument()
    val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
    val page = doc.startPage(pageInfo)
    val canvas = page.canvas
    val paint = Paint().apply { textSize = 14f; isAntiAlias = true }
    var y = 48f
    paint.isFakeBoldText = true
    canvas.drawText("LIFE COMPANION - ANTONY DANIEL FINANCE REPORT", 36f, y, paint)
    y += 24f
    paint.isFakeBoldText = false
    canvas.drawText("Total Income: ${MathExpressionParser.formatNumber(income)}  |  Total Expense: ${MathExpressionParser.formatNumber(expense)}", 36f, y, paint)
    y += 28f
    val sdf = SimpleDateFormat("dd MMM yyyy", Locale.US)
    list.take(30).forEach { tx ->
        canvas.drawText("${sdf.format(Date(tx.timestamp))} | ${tx.type} | ${tx.title} | ${MathExpressionParser.formatNumber(tx.amount)}", 36f, y, paint)
        y += 20f
    }
    doc.finishPage(page)
    val outFile = File(context.cacheDir, "life_companion_finance_report.pdf")
    FileOutputStream(outFile).use { doc.writeTo(it) }
    doc.close()
    return outFile
}
