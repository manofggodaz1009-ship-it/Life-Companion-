package com.example.ui.tools

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ReminderEntity
import com.example.notifications.NotificationHelper
import com.example.tools.ToolRegistry
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalAppColors
import com.example.viewmodel.MainViewModel
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.abs

@Composable
fun DateTimeToolsScreen(
    initialToolId: Int,
    viewModel: MainViewModel,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalAppColors.current
    val context = LocalContext.current
    val dtTools = remember { ToolRegistry.allTools.filter { it.id in 41..54 } }
    var selectedToolId by remember { mutableIntStateOf(if (initialToolId in 41..54) initialToolId else 41) }
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()

    // Date inputs (YYYY-MM-DD)
    var date1Str by remember { mutableStateOf("1995-05-15") }
    var date2Str by remember {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        mutableStateOf(sdf.format(Date()))
    }
    var time1Str by remember { mutableStateOf("09:00") }
    var time2Str by remember { mutableStateOf("17:30") }

    // Stopwatch
    var swRunning by remember { mutableStateOf(false) }
    var swElapsedMs by remember { mutableLongStateOf(0L) }
    var swLaps by remember { mutableStateOf(listOf<Long>()) }
    LaunchedEffect(swRunning) {
        var last = System.currentTimeMillis()
        while (swRunning) {
            delay(50)
            val now = System.currentTimeMillis()
            swElapsedMs += (now - last)
            last = now
        }
    }

    // Countdown Timer
    var timerInputSec by remember { mutableStateOf("60") }
    var timerRemainingSec by remember { mutableIntStateOf(60) }
    var timerRunning by remember { mutableStateOf(false) }
    LaunchedEffect(timerRunning) {
        while (timerRunning && timerRemainingSec > 0) {
            delay(1000)
            timerRemainingSec--
            if (timerRemainingSec == 0) {
                timerRunning = false
                NotificationHelper.showImmediateNotification(
                    context,
                    "Timer Complete",
                    "Your Life Companion countdown timer finished!",
                    isAlarm = true
                )
            }
        }
    }

    // Time Zone Converter
    val zones = remember {
        listOf("Asia/Kolkata", "UTC", "America/New_York", "Europe/London", "Asia/Dubai", "Asia/Singapore", "Asia/Tokyo", "Australia/Sydney")
    }
    var srcZone by remember { mutableStateOf("Asia/Kolkata") }
    var dstZone by remember { mutableStateOf("America/New_York") }

    // Live World Clock tick
    var nowTick by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            nowTick = System.currentTimeMillis()
        }
    }

    // Calendar month offset
    var monthOffset by remember { mutableIntStateOf(0) }

    val activeTool = dtTools.find { it.id == selectedToolId } ?: dtTools.first()

    ToolScreenScaffold(
        title = "${activeTool.id}. ${activeTool.title}",
        subtitle = "14 Date, Time, Clock & Reminder Tools",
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
                items(dtTools, key = { it.id }) { tool ->
                    FilterChip(
                        selected = selectedToolId == tool.id,
                        onClick = { selectedToolId = tool.id },
                        label = { Text("${tool.id}. ${tool.title}") }
                    )
                }
            }

            when (selectedToolId) {
                41, 42, 43, 44, 45, 46 -> {
                    val d1 = parseIsoDate(date1Str)
                    val d2 = parseIsoDate(date2Str)
                    LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = date1Str,
                                onValueChange = { date1Str = it },
                                label = {
                                    Text(
                                        when (selectedToolId) {
                                            41 -> "Birth Date (YYYY-MM-DD)"
                                            45 -> "Birthday (YYYY-MM-DD)"
                                            46 -> "Target Event Date (YYYY-MM-DD)"
                                            else -> "Start Date (YYYY-MM-DD)"
                                        }
                                    )
                                },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (selectedToolId in listOf(42, 43, 44)) {
                                OutlinedTextField(
                                    value = date2Str,
                                    onValueChange = { date2Str = it },
                                    label = { Text("End Date (YYYY-MM-DD)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            if (d1 != null && (selectedToolId !in listOf(42, 43, 44) || d2 != null)) {
                                val refEnd = if (selectedToolId in listOf(42, 43, 44)) d2!! else Calendar.getInstance()
                                HorizontalDivider(color = colors.border)
                                when (selectedToolId) {
                                    41 -> {
                                        val (y, m, d, totalDays) = computeYMD(d1, refEnd)
                                        ResultHighlightRow("Age", "$y yrs, $m mos, $d days")
                                        ResultHighlightRow("Total Days Lived", "$totalDays days")
                                        ResultHighlightRow("Total Weeks", "${totalDays / 7} weeks")
                                    }
                                    42, 43 -> {
                                        val (y, m, d, totalDays) = computeYMD(d1, refEnd)
                                        ResultHighlightRow("Difference", "$y yrs, $m mos, $d days")
                                        ResultHighlightRow("Exact Days", "$totalDays days")
                                        ResultHighlightRow("Hours", "${totalDays * 24} hrs")
                                    }
                                    44 -> {
                                        val working = countWorkingDays(d1, refEnd)
                                        val totalDays = abs((refEnd.timeInMillis - d1.timeInMillis) / 86_400_000L)
                                        ResultHighlightRow("Working Days (Mon–Fri)", "$working days")
                                        ResultHighlightRow("Weekend Days", "${(totalDays + 1 - working).coerceAtLeast(0)} days")
                                    }
                                    45 -> {
                                        val nextBday = Calendar.getInstance().apply {
                                            set(Calendar.MONTH, d1.get(Calendar.MONTH))
                                            set(Calendar.DAY_OF_MONTH, d1.get(Calendar.DAY_OF_MONTH))
                                            if (timeInMillis < System.currentTimeMillis()) add(Calendar.YEAR, 1)
                                        }
                                        val daysLeft = ((nextBday.timeInMillis - System.currentTimeMillis()) / 86_400_000L).coerceAtLeast(0)
                                        ResultHighlightRow("Days Until Birthday", "$daysLeft days")
                                        ResultHighlightRow("Next Birthday", SimpleDateFormat("EEE, dd MMM yyyy", Locale.US).format(nextBday.time))
                                    }
                                    46 -> {
                                        val daysLeft = ((d1.timeInMillis - System.currentTimeMillis()) / 86_400_000L)
                                        ResultHighlightRow("Countdown", if (daysLeft >= 0) "$daysLeft days remaining" else "${abs(daysLeft)} days ago")
                                    }
                                }
                            } else {
                                Text("Enter valid date as YYYY-MM-DD", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
                47 -> {
                    LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(value = time1Str, onValueChange = { time1Str = it }, label = { Text("Start Time (HH:MM)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = time2Str, onValueChange = { time2Str = it }, label = { Text("End Time (HH:MM)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            val m1 = parseMinutes(time1Str)
                            val m2 = parseMinutes(time2Str)
                            if (m1 != null && m2 != null) {
                                val diff = if (m2 >= m1) m2 - m1 else (24 * 60 - m1) + m2
                                ResultHighlightRow("Duration", "${diff / 60} hrs ${diff % 60} mins")
                                ResultHighlightRow("Total Minutes", "$diff mins")
                            }
                        }
                    }
                }
                48 -> {
                    LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Source Zone", color = colors.secondaryText, style = MaterialTheme.typography.labelMedium)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(zones) { z -> FilterChip(selected = srcZone == z, onClick = { srcZone = z }, label = { Text(z.substringAfter("/")) }) }
                            }
                            Text("Target Zone", color = colors.secondaryText, style = MaterialTheme.typography.labelMedium)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(zones) { z -> FilterChip(selected = dstZone == z, onClick = { dstZone = z }, label = { Text(z.substringAfter("/")) }) }
                            }
                            val sdfSrc = SimpleDateFormat("hh:mm:ss a • dd MMM", Locale.US).apply { timeZone = TimeZone.getTimeZone(srcZone) }
                            val sdfDst = SimpleDateFormat("hh:mm:ss a • dd MMM", Locale.US).apply { timeZone = TimeZone.getTimeZone(dstZone) }
                            HorizontalDivider(color = colors.border)
                            ResultHighlightRow(srcZone.substringAfter("/"), sdfSrc.format(Date(nowTick)))
                            ResultHighlightRow(dstZone.substringAfter("/"), sdfDst.format(Date(nowTick)))
                        }
                    }
                }
                49 -> {
                    val cal = Calendar.getInstance().apply { add(Calendar.MONTH, monthOffset); set(Calendar.DAY_OF_MONTH, 1) }
                    val monthTitle = SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(cal.time)
                    val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK) - 1
                    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                    val todayCal = Calendar.getInstance()
                    val isCurrentMonth = cal.get(Calendar.YEAR) == todayCal.get(Calendar.YEAR) && cal.get(Calendar.MONTH) == todayCal.get(Calendar.MONTH)

                    LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                OutlinedButton(onClick = { monthOffset-- }) { Text("<") }
                                Text(monthTitle, style = MaterialTheme.typography.titleMedium, color = colors.accent)
                                OutlinedButton(onClick = { monthOffset++ }) { Text(">") }
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                listOf("S", "M", "T", "W", "T", "F", "S").forEach {
                                    Text(it, color = colors.secondaryText, modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold)
                                }
                            }
                            val cells = List(firstDayOfWeek) { 0 } + (1..daysInMonth).toList()
                            cells.chunked(7).forEach { week ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                    for (i in 0 until 7) {
                                        val day = week.getOrElse(i) { 0 }
                                        val isToday = isCurrentMonth && day == todayCal.get(Calendar.DAY_OF_MONTH)
                                        Box(
                                            modifier = Modifier.weight(1f).padding(vertical = 6.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (day > 0) {
                                                Text(
                                                    text = day.toString(),
                                                    color = if (isToday) colors.accent else colors.primaryText,
                                                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                50 -> {
                    zones.forEach { z ->
                        val sdf = SimpleDateFormat("hh:mm:ss a • EEE, dd MMM", Locale.US).apply { timeZone = TimeZone.getTimeZone(z) }
                        LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(z.replace("_", " "), color = colors.primaryText, fontWeight = FontWeight.SemiBold)
                                Text(sdf.format(Date(nowTick)), color = colors.accent, fontFamily = JetBrainsMonoFontFamily)
                            }
                        }
                    }
                }
                51 -> {
                    val mins = (swElapsedMs / 60000)
                    val secs = (swElapsedMs / 1000) % 60
                    val cs = (swElapsedMs % 1000) / 10
                    LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = String.format(Locale.US, "%02d:%02d.%02d", mins, secs, cs),
                                style = MaterialTheme.typography.displayMedium,
                                color = colors.accent,
                                fontFamily = JetBrainsMonoFontFamily
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(onClick = { swRunning = !swRunning }, colors = ButtonDefaults.buttonColors(containerColor = colors.accent)) {
                                    Text(if (swRunning) "Pause" else "Start", color = colors.background)
                                }
                                OutlinedButton(onClick = { if (swRunning) swLaps = listOf(swElapsedMs) + swLaps }) { Text("Lap") }
                                OutlinedButton(onClick = { swRunning = false; swElapsedMs = 0L; swLaps = emptyList() }) { Text("Reset") }
                            }
                            swLaps.forEachIndexed { i, lap ->
                                ResultHighlightRow("Lap ${swLaps.size - i}", String.format(Locale.US, "%02d:%02d.%02d", lap / 60000, (lap / 1000) % 60, (lap % 1000) / 10))
                            }
                        }
                    }
                }
                52 -> {
                    LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedTextField(
                                value = timerInputSec,
                                onValueChange = {
                                    timerInputSec = it
                                    if (!timerRunning) timerRemainingSec = it.toIntOrNull()?.coerceAtLeast(1) ?: 60
                                },
                                label = { Text("Seconds") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true
                            )
                            Text(
                                text = String.format(Locale.US, "%02d:%02d", timerRemainingSec / 60, timerRemainingSec % 60),
                                style = MaterialTheme.typography.displayMedium,
                                color = colors.accent,
                                fontFamily = JetBrainsMonoFontFamily
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = { timerRunning = !timerRunning },
                                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                                ) {
                                    Text(if (timerRunning) "Pause" else "Start Timer", color = colors.background)
                                }
                                OutlinedButton(onClick = {
                                    timerRunning = false
                                    timerRemainingSec = timerInputSec.toIntOrNull()?.coerceAtLeast(1) ?: 60
                                }) { Text("Reset") }
                            }
                        }
                    }
                }
                53, 54 -> {
                    var title by remember { mutableStateOf("") }
                    var minsAhead by remember { mutableStateOf("10") }
                    var isRecurring by remember { mutableStateOf(selectedToolId == 54) }
                    LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(if (selectedToolId == 53) "Alarm Label" else "Reminder Title") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(
                                value = minsAhead,
                                onValueChange = { minsAhead = it },
                                label = { Text("Trigger in (minutes)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text("Daily Recurring", color = colors.primaryText)
                                Switch(checked = isRecurring, onCheckedChange = { isRecurring = it })
                            }
                            Button(
                                onClick = {
                                    if (title.isNotBlank()) {
                                        val mins = minsAhead.toLongOrNull()?.coerceAtLeast(1) ?: 5L
                                        viewModel.saveReminder(
                                            ReminderEntity(
                                                title = title.trim(),
                                                category = if (selectedToolId == 53) "ALARM" else "CUSTOM",
                                                triggerAtMillis = System.currentTimeMillis() + mins * 60_000L,
                                                isRecurring = isRecurring,
                                                repeatIntervalDays = if (isRecurring) 1 else 0
                                            )
                                        )
                                        title = ""
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, tint = colors.background)
                                Spacer(Modifier.width(6.dp))
                                Text("Schedule Notification", color = colors.background, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    reminders.forEach { rem ->
                        LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(rem.title, color = colors.primaryText, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "${rem.category} • ${SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(rem.triggerAtMillis))}",
                                        color = colors.secondaryText,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                IconButton(onClick = { viewModel.deleteReminder(rem.id) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = colors.secondaryText)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun parseIsoDate(str: String): Calendar? {
    return try {
        val parts = str.trim().split("-")
        if (parts.size != 3) return null
        Calendar.getInstance().apply {
            isLenient = false
            set(parts[0].toInt(), parts[1].toInt() - 1, parts[2].toInt(), 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
    } catch (_: Exception) { null }
}

private fun parseMinutes(str: String): Int? {
    return try {
        val p = str.trim().split(":")
        p[0].toInt() * 60 + p[1].toInt()
    } catch (_: Exception) { null }
}

private data class YmdResult(val years: Int, val months: Int, val days: Int, val totalDays: Long)

private fun computeYMD(c1: Calendar, c2: Calendar): YmdResult {
    val start = if (c1.timeInMillis <= c2.timeInMillis) c1 else c2
    val end = if (c1.timeInMillis <= c2.timeInMillis) c2 else c1
    var years = end.get(Calendar.YEAR) - start.get(Calendar.YEAR)
    var months = end.get(Calendar.MONTH) - start.get(Calendar.MONTH)
    var days = end.get(Calendar.DAY_OF_MONTH) - start.get(Calendar.DAY_OF_MONTH)
    if (days < 0) {
        months--
        val prev = (end.clone() as Calendar).apply { add(Calendar.MONTH, -1) }
        days += prev.getActualMaximum(Calendar.DAY_OF_MONTH)
    }
    if (months < 0) {
        years--
        months += 12
    }
    val totalDays = abs((end.timeInMillis - start.timeInMillis) / 86_400_000L)
    return YmdResult(years, months, days, totalDays)
}

private fun countWorkingDays(c1: Calendar, c2: Calendar): Long {
    val start = (if (c1.timeInMillis <= c2.timeInMillis) c1 else c2).clone() as Calendar
    val end = if (c1.timeInMillis <= c2.timeInMillis) c2 else c1
    var count = 0L
    while (start.timeInMillis <= end.timeInMillis && count < 100_000) {
        val dow = start.get(Calendar.DAY_OF_WEEK)
        if (dow != Calendar.SATURDAY && dow != Calendar.SUNDAY) count++
        start.add(Calendar.DAY_OF_MONTH, 1)
    }
    return count
}
