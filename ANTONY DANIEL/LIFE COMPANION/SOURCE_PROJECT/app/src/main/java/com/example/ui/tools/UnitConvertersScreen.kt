package com.example.ui.tools

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.tools.MathExpressionParser
import com.example.ui.theme.LocalAppColors
import java.util.Locale

private data class UnitDef(val name: String, val toBase: (Double) -> Double, val fromBase: (Double) -> Double)

private data class UnitCategorySpec(val toolId: Int, val title: String, val units: List<UnitDef>)

private val unitSpecs = listOf(
    UnitCategorySpec(26, "Length", listOf(
        UnitDef("Meter (m)", { it }, { it }),
        UnitDef("Kilometer (km)", { it * 1000.0 }, { it / 1000.0 }),
        UnitDef("Centimeter (cm)", { it / 100.0 }, { it * 100.0 }),
        UnitDef("Millimeter (mm)", { it / 1000.0 }, { it * 1000.0 }),
        UnitDef("Inch (in)", { it * 0.0254 }, { it / 0.0254 }),
        UnitDef("Foot (ft)", { it * 0.3048 }, { it / 0.3048 }),
        UnitDef("Yard (yd)", { it * 0.9144 }, { it / 0.9144 }),
        UnitDef("Mile (mi)", { it * 1609.344 }, { it / 1609.344 })
    )),
    UnitCategorySpec(27, "Weight", listOf(
        UnitDef("Kilogram (kg)", { it }, { it }),
        UnitDef("Gram (g)", { it / 1000.0 }, { it * 1000.0 }),
        UnitDef("Milligram (mg)", { it / 1_000_000.0 }, { it * 1_000_000.0 }),
        UnitDef("Pound (lb)", { it * 0.45359237 }, { it / 0.45359237 }),
        UnitDef("Ounce (oz)", { it * 0.0283495231 }, { it / 0.0283495231 }),
        UnitDef("Metric Ton (t)", { it * 1000.0 }, { it / 1000.0 })
    )),
    UnitCategorySpec(28, "Temperature", listOf(
        UnitDef("Celsius (°C)", { it }, { it }),
        UnitDef("Fahrenheit (°F)", { (it - 32.0) * 5.0 / 9.0 }, { it * 9.0 / 5.0 + 32.0 }),
        UnitDef("Kelvin (K)", { it - 273.15 }, { it + 273.15 })
    )),
    UnitCategorySpec(29, "Area", listOf(
        UnitDef("Sq Meter (m²)", { it }, { it }),
        UnitDef("Sq Foot (ft²)", { it * 0.092903 }, { it / 0.092903 }),
        UnitDef("Sq Yard (yd²)", { it * 0.836127 }, { it / 0.836127 }),
        UnitDef("Acre", { it * 4046.8564 }, { it / 4046.8564 }),
        UnitDef("Hectare", { it * 10000.0 }, { it / 10000.0 }),
        UnitDef("Cent (India)", { it * 40.468564 }, { it / 40.468564 })
    )),
    UnitCategorySpec(30, "Volume", listOf(
        UnitDef("Liter (L)", { it }, { it }),
        UnitDef("Milliliter (mL)", { it / 1000.0 }, { it * 1000.0 }),
        UnitDef("Cubic Meter (m³)", { it * 1000.0 }, { it / 1000.0 }),
        UnitDef("Gallon (US)", { it * 3.78541178 }, { it / 3.78541178 }),
        UnitDef("Cup (US)", { it * 0.236588 }, { it / 0.236588 })
    )),
    UnitCategorySpec(31, "Speed", listOf(
        UnitDef("km/h", { it / 3.6 }, { it * 3.6 }),
        UnitDef("m/s", { it }, { it }),
        UnitDef("mph", { it * 0.44704 }, { it / 0.44704 }),
        UnitDef("Knot", { it * 0.514444 }, { it / 0.514444 })
    )),
    UnitCategorySpec(32, "Time", listOf(
        UnitDef("Second", { it }, { it }),
        UnitDef("Minute", { it * 60.0 }, { it / 60.0 }),
        UnitDef("Hour", { it * 3600.0 }, { it / 3600.0 }),
        UnitDef("Day", { it * 86400.0 }, { it / 86400.0 }),
        UnitDef("Week", { it * 604800.0 }, { it / 604800.0 }),
        UnitDef("Year (365d)", { it * 31536000.0 }, { it / 31536000.0 })
    )),
    UnitCategorySpec(33, "Data Storage", listOf(
        UnitDef("Byte (B)", { it }, { it }),
        UnitDef("Kilobyte (KB)", { it * 1024.0 }, { it / 1024.0 }),
        UnitDef("Megabyte (MB)", { it * 1048576.0 }, { it / 1048576.0 }),
        UnitDef("Gigabyte (GB)", { it * 1073741824.0 }, { it / 1073741824.0 }),
        UnitDef("Terabyte (TB)", { it * 1099511627776.0 }, { it / 1099511627776.0 }),
        UnitDef("Bit (b)", { it / 8.0 }, { it * 8.0 })
    )),
    UnitCategorySpec(34, "Distance", listOf(
        UnitDef("Kilometer (km)", { it * 1000.0 }, { it / 1000.0 }),
        UnitDef("Mile (mi)", { it * 1609.344 }, { it / 1609.344 }),
        UnitDef("Nautical Mile", { it * 1852.0 }, { it / 1852.0 }),
        UnitDef("Meter (m)", { it }, { it })
    )),
    UnitCategorySpec(35, "Fuel Efficiency", listOf(
        UnitDef("km/L", { it }, { it }),
        UnitDef("mpg (US)", { it * 0.425144 }, { it / 0.425144 }),
        UnitDef("mpg (UK)", { it * 0.354006 }, { it / 0.354006 }),
        UnitDef("L/100km", { if (it == 0.0) 0.0 else 100.0 / it }, { if (it == 0.0) 0.0 else 100.0 / it })
    )),
    UnitCategorySpec(36, "Pressure", listOf(
        UnitDef("Pascal (Pa)", { it }, { it }),
        UnitDef("Bar", { it * 100000.0 }, { it / 100000.0 }),
        UnitDef("PSI", { it * 6894.757 }, { it / 6894.757 }),
        UnitDef("Atmosphere (atm)", { it * 101325.0 }, { it / 101325.0 })
    )),
    UnitCategorySpec(37, "Energy", listOf(
        UnitDef("Joule (J)", { it }, { it }),
        UnitDef("Kilojoule (kJ)", { it * 1000.0 }, { it / 1000.0 }),
        UnitDef("Calorie (kcal)", { it * 4184.0 }, { it / 4184.0 }),
        UnitDef("kWh", { it * 3_600_000.0 }, { it / 3_600_000.0 })
    )),
    UnitCategorySpec(38, "Power", listOf(
        UnitDef("Watt (W)", { it }, { it }),
        UnitDef("Kilowatt (kW)", { it * 1000.0 }, { it / 1000.0 }),
        UnitDef("Horsepower (hp)", { it * 745.7 }, { it / 745.7 })
    )),
    UnitCategorySpec(39, "Angle", listOf(
        UnitDef("Degree (°)", { it }, { it }),
        UnitDef("Radian (rad)", { Math.toDegrees(it) }, { Math.toRadians(it) }),
        UnitDef("Gradian (grad)", { it * 0.9 }, { it / 0.9 })
    ))
)

@Composable
fun UnitConvertersScreen(
    initialToolId: Int,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalAppColors.current
    var selectedToolId by remember { mutableIntStateOf(if (initialToolId in 26..40) initialToolId else 26) }
    var inputStr by remember { mutableStateOf("1") }
    var fromIndex by remember { mutableIntStateOf(0) }

    // Number systems state (tool 40)
    var numSysBase by remember { mutableIntStateOf(10) }
    var numSysInput by remember { mutableStateOf("255") }

    ToolScreenScaffold(
        title = if (selectedToolId == 40) "Number Systems" else unitSpecs.find { it.toolId == selectedToolId }?.title ?: "Unit Converters",
        subtitle = "Tools 26–40 • Precision Conversions",
        isFavorite = isFavorite,
        onToggleFavorite = onToggleFavorite,
        onBack = onBack
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(unitSpecs, key = { it.toolId }) { spec ->
                    FilterChip(
                        selected = selectedToolId == spec.toolId,
                        onClick = { selectedToolId = spec.toolId; fromIndex = 0 },
                        label = { Text("${spec.toolId}. ${spec.title}") }
                    )
                }
                item {
                    FilterChip(
                        selected = selectedToolId == 40,
                        onClick = { selectedToolId = 40 },
                        label = { Text("40. Number Systems") }
                    )
                }
            }

            if (selectedToolId == 40) {
                LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Input Radix", style = MaterialTheme.typography.titleSmall, color = colors.accent)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(2 to "BIN", 8 to "OCT", 10 to "DEC", 16 to "HEX").forEach { (base, label) ->
                                FilterChip(
                                    selected = numSysBase == base,
                                    onClick = { numSysBase = base },
                                    label = { Text(label) }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = numSysInput,
                            onValueChange = { numSysInput = it.trim().uppercase() },
                            label = { Text("Value (Base $numSysBase)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        val parsed = numSysInput.toLongOrNull(numSysBase)
                        if (parsed != null) {
                            ResultHighlightRow("Decimal (10)", parsed.toString(10))
                            ResultHighlightRow("Binary (2)", parsed.toString(2))
                            ResultHighlightRow("Octal (8)", parsed.toString(8))
                            ResultHighlightRow("Hexadecimal (16)", parsed.toString(16).uppercase(Locale.US))
                        } else {
                            Text("Invalid digits for base $numSysBase", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            } else {
                val spec = unitSpecs.find { it.toolId == selectedToolId } ?: unitSpecs.first()
                val safeIndex = fromIndex.coerceIn(0, spec.units.lastIndex)
                val fromUnit = spec.units[safeIndex]
                val numeric = inputStr.toDoubleOrNull() ?: 0.0
                val baseVal = fromUnit.toBase(numeric)

                LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = inputStr,
                            onValueChange = { inputStr = it },
                            label = { Text("Value in ${fromUnit.name}") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(spec.units.indices.toList()) { idx ->
                                FilterChip(
                                    selected = safeIndex == idx,
                                    onClick = { fromIndex = idx },
                                    label = { Text(spec.units[idx].name) }
                                )
                            }
                        }
                    }
                }

                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(spec.units) { target ->
                        val converted = target.fromBase(baseVal)
                        LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(target.name, color = colors.secondaryText)
                                Text(
                                    MathExpressionParser.formatNumber(converted),
                                    color = colors.accent,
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
