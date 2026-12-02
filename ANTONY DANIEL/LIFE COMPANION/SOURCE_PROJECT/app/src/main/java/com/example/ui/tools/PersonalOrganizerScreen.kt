package com.example.ui.tools

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.NoteEntity
import com.example.data.ReminderEntity
import com.example.data.TaskEntity
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.LocalAppColors
import com.example.ui.theme.SuccessGreen
import com.example.viewmodel.MainViewModel
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun PersonalOrganizerScreen(
    initialToolId: Int,
    viewModel: MainViewModel,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalAppColors.current
    val context = LocalContext.current
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()

    val tabs = listOf(
        "Tasks & Lists",
        "Planner",
        "Diary & Notes",
        "Voice Notes",
        "Habits & Goals",
        "Reminders"
    )
    var activeTab by remember {
        mutableIntStateOf(
            when (initialToolId) {
                107, 108, 109 -> 1
                110, 111 -> 2
                112 -> 3
                115, 116 -> 4
                117, 118, 119, 120 -> 5
                else -> 0
            }
        )
    }

    // Audio Voice Notes recording state
    var isRecording by remember { mutableStateOf(false) }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var currentRecordingFile by remember { mutableStateOf<File?>(null) }
    var hasMicPerm by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
    }
    val micPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { hasMicPerm = it }

    DisposableEffect(Unit) {
        onDispose {
            try { recorder?.release() } catch (_: Exception) {}
        }
    }

    ToolScreenScaffold(
        title = "Personal Organizer (106–123)",
        subtitle = "Tasks • Planners • Diary • Voice Notes • Habits • Reminders",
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
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(tabs.indices.toList()) { idx ->
                    FilterChip(
                        selected = activeTab == idx,
                        onClick = { activeTab = idx },
                        label = { Text(tabs[idx]) }
                    )
                }
            }

            when (activeTab) {
                0 -> {
                    // To-do, Shopping, Grocery, Priority, Recurring, Completed History
                    var taskCat by remember { mutableStateOf("TODO") }
                    var newTitle by remember { mutableStateOf("") }
                    var priority by remember { mutableIntStateOf(1) }
                    var isRecurring by remember { mutableStateOf(false) }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("TODO", "SHOPPING", "GROCERY", "COMPLETED").forEach { c ->
                            item { FilterChip(selected = taskCat == c, onClick = { taskCat = c }, label = { Text(c) }) }
                        }
                    }

                    if (taskCat != "COMPLETED") {
                        LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = newTitle, onValueChange = { newTitle = it }, label = { Text("Add $taskCat item") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        FilterChip(selected = priority == 2, onClick = { priority = if (priority == 2) 1 else 2 }, label = { Text("High Priority") })
                                        FilterChip(selected = isRecurring, onClick = { isRecurring = !isRecurring }, label = { Text("Recurring") })
                                    }
                                    Button(
                                        onClick = {
                                            if (newTitle.isNotBlank()) {
                                                viewModel.saveTask(TaskEntity(title = newTitle.trim(), category = taskCat, priority = priority, isRecurring = isRecurring))
                                                newTitle = ""
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                                    ) { Text("Add", color = colors.background) }
                                }
                            }
                        }
                    }

                    val list = tasks.filter {
                        if (taskCat == "COMPLETED") it.isCompleted
                        else it.category == taskCat && !it.isCompleted
                    }
                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(list, key = { it.id }) { task ->
                            LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                                Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(checked = task.isCompleted, onCheckedChange = { viewModel.toggleTaskCompleted(task) })
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            task.title,
                                            color = colors.primaryText,
                                            textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            "${if (task.priority == 2) "HIGH • " else ""}${if (task.isRecurring) "Recurring • " else ""}${task.category}",
                                            color = colors.secondaryText,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                    IconButton(onClick = { viewModel.deleteTask(task.id) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = ErrorRed)
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    // Daily, Weekly, Monthly Planner
                    var planPeriod by remember { mutableStateOf("DAILY") }
                    var planTitle by remember { mutableStateOf("") }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("DAILY", "WEEKLY", "MONTHLY").forEach { p ->
                            FilterChip(selected = planPeriod == p, onClick = { planPeriod = p }, label = { Text(p) })
                        }
                    }
                    LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = planTitle, onValueChange = { planTitle = it }, label = { Text("$planPeriod plan item") }, singleLine = true, modifier = Modifier.weight(1f))
                            Button(onClick = {
                                if (planTitle.isNotBlank()) {
                                    viewModel.saveTask(TaskEntity(title = planTitle.trim(), category = planPeriod))
                                    planTitle = ""
                                }
                            }, colors = ButtonDefaults.buttonColors(containerColor = colors.accent)) { Text("Save", color = colors.background) }
                        }
                    }
                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(tasks.filter { it.category == planPeriod }, key = { it.id }) { t ->
                            LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                                Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(checked = t.isCompleted, onCheckedChange = { viewModel.toggleTaskCompleted(t) })
                                    Text(t.title, color = colors.primaryText, modifier = Modifier.weight(1f))
                                    IconButton(onClick = { viewModel.deleteTask(t.id) }) { Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = ErrorRed) }
                                }
                            }
                        }
                    }
                }
                2 -> {
                    // Personal Diary & Notes Manager
                    var noteType by remember { mutableStateOf("NOTE") }
                    var nTitle by remember { mutableStateOf("") }
                    var nBody by remember { mutableStateOf("") }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = noteType == "NOTE", onClick = { noteType = "NOTE" }, label = { Text("Notes Manager") })
                        FilterChip(selected = noteType == "DIARY", onClick = { noteType = "DIARY" }, label = { Text("Personal Diary") })
                    }
                    LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = nTitle, onValueChange = { nTitle = it }, label = { Text(if (noteType == "DIARY") "Diary Entry Title" else "Note Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = nBody, onValueChange = { nBody = it }, label = { Text("Write here...") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                            Button(onClick = {
                                if (nTitle.isNotBlank() && nBody.isNotBlank()) {
                                    viewModel.saveNote(NoteEntity(title = nTitle.trim(), content = nBody.trim(), category = noteType))
                                    nTitle = ""; nBody = ""
                                }
                            }, colors = ButtonDefaults.buttonColors(containerColor = colors.accent), modifier = Modifier.fillMaxWidth()) {
                                Text("Save $noteType", color = colors.background)
                            }
                        }
                    }
                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(notes.filter { it.category == noteType }, key = { it.id }) { n ->
                            LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(12.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(n.title, color = colors.accent, fontWeight = FontWeight.Bold)
                                        IconButton(onClick = { viewModel.deleteNote(n.id) }) { Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = ErrorRed) }
                                    }
                                    Text(n.content, color = colors.primaryText)
                                    Text(SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(Date(n.updatedAt)), color = colors.secondaryText, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
                3 -> {
                    // Voice Notes (Real MediaRecorder + MediaPlayer)
                    LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (!hasMicPerm) {
                                Button(onClick = { micPermLauncher.launch(Manifest.permission.RECORD_AUDIO) }) {
                                    Text("Grant Microphone Permission")
                                }
                            } else {
                                Button(
                                    onClick = {
                                        if (!isRecording) {
                                            val dir = File(context.filesDir, "voice_notes").apply { mkdirs() }
                                            val outFile = File(dir, "voice_${System.currentTimeMillis()}.m4a")
                                            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context) else @Suppress("DEPRECATION") MediaRecorder()
                                            mr.apply {
                                                setAudioSource(MediaRecorder.AudioSource.MIC)
                                                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                                                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                                                setOutputFile(outFile.absolutePath)
                                                prepare()
                                                start()
                                            }
                                            recorder = mr
                                            currentRecordingFile = outFile
                                            isRecording = true
                                        } else {
                                            try {
                                                recorder?.stop()
                                                recorder?.release()
                                            } catch (_: Exception) {}
                                            recorder = null
                                            isRecording = false
                                            currentRecordingFile?.let { f ->
                                                viewModel.saveNote(
                                                    NoteEntity(
                                                        title = "Voice Memo ${SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())}",
                                                        content = "Audio recording (${f.length() / 1024} KB)",
                                                        category = "VOICE_NOTE",
                                                        audioFilePath = f.absolutePath
                                                    )
                                                )
                                            }
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = if (isRecording) ErrorRed else colors.accent),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(if (isRecording) Icons.Filled.Stop else Icons.Filled.Mic, contentDescription = null, tint = colors.background)
                                    Spacer(Modifier.width(8.dp))
                                    Text(if (isRecording) "Stop & Save Recording" else "Record New Voice Note", color = colors.background, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(notes.filter { it.category == "VOICE_NOTE" }, key = { it.id }) { vn ->
                            LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(vn.title, color = colors.primaryText, fontWeight = FontWeight.Bold)
                                        Text(vn.content, color = colors.secondaryText, style = MaterialTheme.typography.bodySmall)
                                    }
                                    IconButton(onClick = {
                                        if (vn.audioFilePath.isNotBlank() && File(vn.audioFilePath).exists()) {
                                            try {
                                                MediaPlayer().apply {
                                                    setDataSource(vn.audioFilePath)
                                                    prepare()
                                                    setOnCompletionListener { release() }
                                                    start()
                                                }
                                            } catch (_: Exception) {}
                                        }
                                    }) {
                                        Icon(Icons.Filled.PlayArrow, contentDescription = "Play", tint = colors.accent)
                                    }
                                    IconButton(onClick = {
                                        if (vn.audioFilePath.isNotBlank()) File(vn.audioFilePath).delete()
                                        viewModel.deleteNote(vn.id)
                                    }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = ErrorRed)
                                    }
                                }
                            }
                        }
                    }
                }
                4 -> {
                    // Habit Tracker & Goal Tracker
                    var mode by remember { mutableStateOf("HABIT") }
                    var title by remember { mutableStateOf("") }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = mode == "HABIT", onClick = { mode = "HABIT" }, label = { Text("Habit Tracker") })
                        FilterChip(selected = mode == "GOAL", onClick = { mode = "GOAL" }, label = { Text("Goal Tracker") })
                    }
                    LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("New $mode") }, singleLine = true, modifier = Modifier.weight(1f))
                            Button(onClick = {
                                if (title.isNotBlank()) {
                                    viewModel.saveTask(TaskEntity(title = title.trim(), category = mode))
                                    title = ""
                                }
                            }, colors = ButtonDefaults.buttonColors(containerColor = colors.accent)) { Text("Add", color = colors.background) }
                        }
                    }
                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(tasks.filter { it.category == mode }, key = { it.id }) { item ->
                            LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(item.title, color = colors.primaryText, fontWeight = FontWeight.Bold)
                                        if (mode == "HABIT") {
                                            Button(onClick = {
                                                viewModel.saveTask(item.copy(streakCount = item.streakCount + 1))
                                            }) { Text("Check-in (${item.streakCount}🔥)") }
                                        } else {
                                            Button(onClick = {
                                                val next = (item.currentProgress + 20).coerceAtMost(item.targetProgress)
                                                viewModel.saveTask(item.copy(currentProgress = next, isCompleted = next >= item.targetProgress))
                                            }) { Text("+20% (${item.currentProgress}%)") }
                                        }
                                    }
                                    if (mode == "GOAL") {
                                        LinearProgressIndicator(
                                            progress = { item.currentProgress / item.targetProgress.coerceAtLeast(1).toFloat() },
                                            color = colors.accent,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                5 -> {
                    // Birthday, Anniversary, Medication, Custom Reminders
                    var rCat by remember { mutableStateOf("BIRTHDAY") }
                    var rTitle by remember { mutableStateOf("") }
                    var rMins by remember { mutableStateOf("30") }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("BIRTHDAY", "ANNIVERSARY", "MEDICATION", "CUSTOM").forEach { c ->
                            item { FilterChip(selected = rCat == c, onClick = { rCat = c }, label = { Text(c) }) }
                        }
                    }
                    LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = rTitle, onValueChange = { rTitle = it }, label = { Text("$rCat Reminder Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = rMins, onValueChange = { rMins = it }, label = { Text("Remind after (minutes)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            Button(onClick = {
                                if (rTitle.isNotBlank()) {
                                    val mins = rMins.toLongOrNull()?.coerceAtLeast(1) ?: 10L
                                    viewModel.saveReminder(
                                        ReminderEntity(
                                            title = rTitle.trim(),
                                            category = rCat,
                                            triggerAtMillis = System.currentTimeMillis() + mins * 60_000L,
                                            isRecurring = rCat == "MEDICATION"
                                        )
                                    )
                                    rTitle = ""
                                }
                            }, colors = ButtonDefaults.buttonColors(containerColor = colors.accent), modifier = Modifier.fillMaxWidth()) {
                                Text("Save $rCat Reminder", color = colors.background, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(reminders, key = { it.id }) { rem ->
                            LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(rem.title, color = colors.primaryText, fontWeight = FontWeight.Bold)
                                        Text("${rem.category} • ${SimpleDateFormat("dd MMM, hh:mm a", Locale.US).format(Date(rem.triggerAtMillis))}", color = colors.secondaryText, style = MaterialTheme.typography.bodySmall)
                                    }
                                    IconButton(onClick = { viewModel.deleteReminder(rem.id) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = ErrorRed)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
