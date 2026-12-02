package com.example.ui.tools

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.tools.MathExpressionParser
import com.example.tools.ToolRegistry
import com.example.ui.theme.LocalAppColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.pow

@Composable
fun FinancialCalculatorsScreen(
    initialToolId: Int,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalAppColors.current
    val finTools = remember { ToolRegistry.allTools.filter { it.id in 1..25 } }
    var selectedToolId by remember { mutableIntStateOf(if (initialToolId in 1..25) initialToolId else 1) }

    var inputA by remember { mutableStateOf("1000") }
    var inputB by remember { mutableStateOf("10") }
    var inputC by remember { mutableStateOf("12") }

    // Currency Converter (Tool 25) state
    val fallbackRates = remember {
        mapOf(
            "USD" to 1.0,
            "INR" to 84.50,
            "EUR" to 0.92,
            "GBP" to 0.79,
            "AED" to 3.67,
            "SGD" to 1.34,
            "AUD" to 1.53,
            "CAD" to 1.39,
            "JPY" to 154.0,
            "MYR" to 4.42
        )
    }
    var ratesMap by remember { mutableStateOf(fallbackRates) }
    var ratesStatus by remember { mutableStateOf("Offline cached rates ready") }
    var fromCurrency by remember { mutableStateOf("USD") }
    var toCurrency by remember { mutableStateOf("INR") }
    val scope = rememberCoroutineScope()

    LaunchedEffect(selectedToolId) {
        if (selectedToolId == 25) {
            withContext(Dispatchers.IO) {
                try {
                    val client = OkHttpClient()
                    val req = Request.Builder().url("https://open.er-api.com/v6/latest/USD").build()
                    val resp = client.newCall(req).execute()
                    val body = resp.body?.string()
                    if (resp.isSuccessful && body != null) {
                        val json = JSONObject(body)
                        val rObj = json.optJSONObject("rates")
                        if (rObj != null) {
                            val updated = mutableMapOf<String, Double>()
                            fallbackRates.keys.forEach { code ->
                                if (rObj.has(code)) updated[code] = rObj.getDouble(code)
                            }
                            if (updated.isNotEmpty()) {
                                ratesMap = updated
                                ratesStatus = "Live rates synced from open.er-api.com"
                            }
                        }
                    }
                } catch (_: Exception) {
                    ratesStatus = "Offline mode: using cached reference rates"
                }
            }
        }
    }

    val currentTool = finTools.find { it.id == selectedToolId } ?: finTools.first()

    ToolScreenScaffold(
        title = "${currentTool.id}. ${currentTool.title}",
        subtitle = "25 Financial & Tax Calculators",
        isFavorite = isFavorite,
        onToggleFavorite = onToggleFavorite,
        onBack = onBack
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(finTools, key = { it.id }) { tool ->
                    FilterChip(
                        selected = selectedToolId == tool.id,
                        onClick = { selectedToolId = tool.id },
                        label = { Text("${tool.id}. ${tool.title}") }
                    )
                }
            }

            if (selectedToolId == 25) {
                // Currency Converter
                LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(ratesStatus, style = MaterialTheme.typography.labelSmall, color = colors.accent)
                        OutlinedTextField(
                            value = inputA,
                            onValueChange = { inputA = it },
                            label = { Text("Amount ($fromCurrency)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text("From Currency", style = MaterialTheme.typography.labelMedium, color = colors.secondaryText)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(ratesMap.keys.toList()) { code ->
                                FilterChip(selected = fromCurrency == code, onClick = { fromCurrency = code }, label = { Text(code) })
                            }
                        }
                        Text("To Currency", style = MaterialTheme.typography.labelMedium, color = colors.secondaryText)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(ratesMap.keys.toList()) { code ->
                                FilterChip(selected = toCurrency == code, onClick = { toCurrency = code }, label = { Text(code) })
                            }
                        }
                        val amt = inputA.toDoubleOrNull() ?: 0.0
                        val rFrom = ratesMap[fromCurrency] ?: 1.0
                        val rTo = ratesMap[toCurrency] ?: 1.0
                        val converted = if (rFrom > 0) amt * (rTo / rFrom) else 0.0
                        HorizontalDivider(color = colors.border)
                        ResultHighlightRow("Converted ($toCurrency)", MathExpressionParser.formatNumber(converted))
                        ResultHighlightRow("1 $fromCurrency =", "${MathExpressionParser.formatNumber(rTo / rFrom)} $toCurrency")
                        Button(
                            onClick = {
                                scope.launch(Dispatchers.IO) {
                                    try {
                                        val client = OkHttpClient()
                                        val req = Request.Builder().url("https://open.er-api.com/v6/latest/USD").build()
                                        val resp = client.newCall(req).execute()
                                        val body = resp.body?.string()
                                        if (resp.isSuccessful && body != null) {
                                            val rObj = JSONObject(body).optJSONObject("rates")
                                            if (rObj != null) {
                                                val updated = mutableMapOf<String, Double>()
                                                fallbackRates.keys.forEach { code -> if (rObj.has(code)) updated[code] = rObj.getDouble(code) }
                                                if (updated.isNotEmpty()) {
                                                    ratesMap = updated
                                                    ratesStatus = "Live rates refreshed"
                                                }
                                            }
                                        }
                                    } catch (_: Exception) {
                                        ratesStatus = "Offline: cached rates active"
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Refresh Live Rates", color = colors.background, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                val labels = labelsForFinancialTool(selectedToolId)
                val a = inputA.toDoubleOrNull() ?: 0.0
                val b = inputB.toDoubleOrNull() ?: 0.0
                val c = inputC.toDoubleOrNull() ?: 0.0

                LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = inputA,
                            onValueChange = { inputA = it },
                            label = { Text(labels.first) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = inputB,
                            onValueChange = { inputB = it },
                            label = { Text(labels.second) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (labels.third != null) {
                            OutlinedTextField(
                                value = inputC,
                                onValueChange = { inputC = it },
                                label = { Text(labels.third!!) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                val results = computeFinancialTool(selectedToolId, a, b, c)
                LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Calculation Breakdown", style = MaterialTheme.typography.titleMedium, color = colors.accent)
                        HorizontalDivider(color = colors.border)
                        results.forEach { (k, v) -> ResultHighlightRow(k, v) }
                    }
                }
            }
        }
    }
}

private fun labelsForFinancialTool(id: Int): Triple<String, String, String?> = when (id) {
    1 -> Triple("Base Amount", "Percentage (%)", null)
    2, 3 -> Triple("Original Value", "Percentage (%)", null)
    4 -> Triple("First Value", "Second Value", null)
    5 -> Triple("Final Amount (after %)", "Percentage Applied (%)", null)
    6 -> Triple("Original Price", "Discount (%)", null)
    7, 8, 9 -> Triple("Amount", "GST Rate (%)", null)
    10, 11 -> Triple("Cost Price", "Selling Price", null)
    12, 13 -> Triple("Cost Price", "Selling Price", null)
    14 -> Triple("Principal", "Annual Rate (%)", "Time (Years)")
    15 -> Triple("Principal", "Annual Rate (%)", "Years (Compounded Yearly)")
    16, 17 -> Triple("Loan Principal", "Annual Interest Rate (%)", "Tenure (Months)")
    18 -> Triple("Monthly Deposit", "Annual Return (%)", "Months")
    19 -> Triple("Annual Deposit", "Annual Return (%)", "Years")
    20 -> Triple("Initial Investment", "Final Value", "Years")
    21 -> Triple("Total Sales Amount", "Commission Rate (%)", null)
    22 -> Triple("Annual CTC / Gross Salary", "Deduction / Tax (%)", null)
    23 -> Triple("Annual Taxable Income", "Effective Tax Slab (%)", "Deductions")
    24 -> Triple("Total Bill Amount", "Number of People", "Tip (%)")
    else -> Triple("Value A", "Value B", null)
}

private fun fmt(v: Double): String = MathExpressionParser.formatNumber(v)

private fun computeFinancialTool(id: Int, a: Double, b: Double, c: Double): List<Pair<String, String>> {
    return when (id) {
        1 -> {
            val part = a * b / 100.0
            listOf("Percentage Value" to fmt(part), "Added (+)" to fmt(a + part), "Subtracted (-)" to fmt(a - part))
        }
        2 -> {
            val inc = a * b / 100.0
            listOf("Increase Amount" to fmt(inc), "New Total" to fmt(a + inc))
        }
        3 -> {
            val dec = a * b / 100.0
            listOf("Decrease Amount" to fmt(dec), "New Total" to fmt(a - dec))
        }
        4 -> {
            val diff = abs(a - b)
            val avg = (a + b) / 2.0
            val pctDiff = if (avg == 0.0) 0.0 else (diff / avg) * 100.0
            val pctChange = if (a == 0.0) 0.0 else ((b - a) / a) * 100.0
            listOf("Absolute Difference" to fmt(diff), "Percentage Difference" to "${fmt(pctDiff)}%", "Change from A to B" to "${fmt(pctChange)}%")
        }
        5 -> {
            val origPlus = if (1.0 + b / 100.0 == 0.0) 0.0 else a / (1.0 + b / 100.0)
            val origMinus = if (1.0 - b / 100.0 == 0.0) 0.0 else a / (1.0 - b / 100.0)
            listOf("Original (if +$b% added)" to fmt(origPlus), "Original (if -$b% discounted)" to fmt(origMinus))
        }
        6 -> {
            val save = a * b / 100.0
            listOf("You Save" to fmt(save), "Final Payable Price" to fmt(a - save))
        }
        7 -> {
            val gst = a * b / 100.0
            listOf("GST Amount" to fmt(gst), "CGST (${fmt(b / 2)}%)" to fmt(gst / 2.0), "SGST (${fmt(b / 2)}%)" to fmt(gst / 2.0), "Total with GST" to fmt(a + gst))
        }
        8 -> {
            val base = a / (1.0 + b / 100.0)
            val gst = a - base
            listOf("Pre-Tax Base Amount" to fmt(base), "Included GST" to fmt(gst), "CGST / SGST Each" to fmt(gst / 2.0))
        }
        9 -> {
            val gst = a * b / 100.0
            listOf("Base Amount" to fmt(a), "Added GST" to fmt(gst), "Final Invoice Total" to fmt(a + gst))
        }
        10 -> {
            val profit = b - a
            val pct = if (a == 0.0) 0.0 else (profit / a) * 100.0
            listOf("Profit Amount" to fmt(profit), "Profit %" to "${fmt(pct)}%")
        }
        11 -> {
            val loss = a - b
            val pct = if (a == 0.0) 0.0 else (loss / a) * 100.0
            listOf("Loss Amount" to fmt(loss), "Loss %" to "${fmt(pct)}%")
        }
        12 -> {
            val profit = b - a
            val margin = if (b == 0.0) 0.0 else (profit / b) * 100.0
            listOf("Net Profit" to fmt(profit), "Profit Margin %" to "${fmt(margin)}%")
        }
        13 -> {
            val profit = b - a
            val markup = if (a == 0.0) 0.0 else (profit / a) * 100.0
            listOf("Markup Amount" to fmt(profit), "Markup %" to "${fmt(markup)}%")
        }
        14 -> {
            val si = a * b * c / 100.0
            listOf("Simple Interest" to fmt(si), "Total Maturity" to fmt(a + si))
        }
        15 -> {
            val amount = a * (1.0 + b / 100.0).pow(c)
            listOf("Compound Interest" to fmt(amount - a), "Total Maturity" to fmt(amount))
        }
        16, 17 -> {
            val n = c.coerceAtLeast(1.0)
            val r = (b / 12.0) / 100.0
            val emi = if (r == 0.0) a / n else (a * r * (1 + r).pow(n)) / ((1 + r).pow(n) - 1.0)
            val total = emi * n
            listOf("Monthly EMI" to fmt(emi), "Total Interest" to fmt(total - a), "Total Payment" to fmt(total))
        }
        18 -> {
            val n = c.coerceAtLeast(1.0)
            val r = (b / 12.0) / 100.0
            val fv = if (r == 0.0) a * n else a * (((1 + r).pow(n) - 1.0) / r) * (1 + r)
            listOf("Total Deposited" to fmt(a * n), "Interest Earned" to fmt(fv - a * n), "Maturity Value" to fmt(fv))
        }
        19 -> {
            val n = c.coerceAtLeast(1.0)
            val r = b / 100.0
            val fv = if (r == 0.0) a * n else a * (((1 + r).pow(n) - 1.0) / r) * (1 + r)
            listOf("Total Deposited" to fmt(a * n), "Interest Earned" to fmt(fv - a * n), "Maturity Value" to fmt(fv))
        }
        20 -> {
            val gain = b - a
            val roi = if (a == 0.0) 0.0 else (gain / a) * 100.0
            val cagr = if (a <= 0.0 || b <= 0.0 || c <= 0.0) 0.0 else ((b / a).pow(1.0 / c) - 1.0) * 100.0
            listOf("Net Gain" to fmt(gain), "Total ROI" to "${fmt(roi)}%", "Annualized CAGR" to "${fmt(cagr)}%")
        }
        21 -> {
            val comm = a * b / 100.0
            listOf("Commission Earned" to fmt(comm), "Net Retained" to fmt(a - comm))
        }
        22 -> {
            val netAnnual = a * (1.0 - b / 100.0)
            listOf("Gross Monthly" to fmt(a / 12.0), "Net Annual" to fmt(netAnnual), "Net Monthly Take-Home" to fmt(netAnnual / 12.0))
        }
        23 -> {
            val taxable = (a - c).coerceAtLeast(0.0)
            val tax = taxable * b / 100.0
            listOf("Taxable Income" to fmt(taxable), "Estimated Tax" to fmt(tax), "Net Post-Tax Income" to fmt(a - tax))
        }
        24 -> {
            val people = b.coerceAtLeast(1.0)
            val tip = a * c / 100.0
            val total = a + tip
            listOf("Tip Amount" to fmt(tip), "Grand Total" to fmt(total), "Per Person" to fmt(total / people))
        }
        else -> emptyList()
    }
}
