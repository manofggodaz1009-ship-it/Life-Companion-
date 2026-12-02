package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.data.FinanceTransactionEntity
import com.example.data.NoteEntity
import com.example.localization.BrandingConstants
import com.example.localization.LocalStrings
import com.example.notifications.NotificationHelper
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.LocalAppColors
import com.example.ui.theme.SuccessGreen
import com.example.ui.tools.LuxuryCard
import com.example.ui.tools.ResultHighlightRow
import com.example.ui.tools.ToolScreenScaffold
import com.example.viewmodel.MainViewModel
import kotlinx.coroutines.delay
import java.io.File
import java.text.DateFormat
import java.util.Date
import kotlin.math.pow

@Composable
fun ExtraFeaturesRouteHost(
    toolId: Int,
    viewModel: MainViewModel,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit
) {
    when (toolId) {
        179 -> DailyFaithJournalScreen(
            viewModel = viewModel,
            isFavorite = isFavorite,
            onToggleFavorite = onToggleFavorite,
            onBack = onBack
        )
        180 -> PomodoroFocusScreen(
            viewModel = viewModel,
            isFavorite = isFavorite,
            onToggleFavorite = onToggleFavorite,
            onBack = onBack
        )
        181 -> VoiceMemoStudioScreen(
            viewModel = viewModel,
            isFavorite = isFavorite,
            onToggleFavorite = onToggleFavorite,
            onBack = onBack
        )
        182 -> TitheAndLoanComparatorScreen(
            viewModel = viewModel,
            isFavorite = isFavorite,
            onToggleFavorite = onToggleFavorite,
            onBack = onBack
        )
        183 -> LifeAnalyticsInsightsScreen(
            viewModel = viewModel,
            isFavorite = isFavorite,
            onToggleFavorite = onToggleFavorite,
            onBack = onBack
        )
        else -> HardwareSecurityCenterScreen(
            viewModel = viewModel,
            isFavorite = isFavorite,
            onToggleFavorite = onToggleFavorite,
            onBack = onBack
        )
    }
}

private data class DailyVerseItem(
    val ref: String,
    val tamil: String,
    val english: String,
    val theme: String
)

private val curatedVerses = listOf(
    DailyVerseItem(
        ref = "Philippians 4:13 / பிலிப்பியர் 4:13",
        tamil = "என்னைப் பெலப்படுத்துகிற கிறிஸ்துவினாலே எல்லாவற்றையும் செய்ய எனக்குப் பெலனுண்டு.",
        english = "I can do all things through Christ who strengthens me.",
        theme = "Strength"
    ),
    DailyVerseItem(
        ref = "Jeremiah 29:11 / எரேமியா 29:11",
        tamil = "நீங்கள் எதிர்பார்த்திருக்கும் முடிவை உங்களுக்குக் கொடுக்கும்படிக்கு நான் உங்கள்மேல் நினைத்திருக்கிற நினைவுகளை அறிவேன் என்று கர்த்தர் சொல்லுகிறார்; அவைகள் தீமைக்கல்ல, சமாதானத்துக்கேதுவான நினைவுகளே.",
        english = "For I know the plans I have for you, declares the Lord, plans to prosper you and not to harm you, plans to give you hope and a future.",
        theme = "Hope"
    ),
    DailyVerseItem(
        ref = "Psalm 23:1 / சங்கீதம் 23:1",
        tamil = "கர்த்தர் என் மேய்ப்பராயிருக்கிறார்; நான் தாழ்ச்சியடையேன்.",
        english = "The Lord is my shepherd; I shall not want.",
        theme = "Provision"
    ),
    DailyVerseItem(
        ref = "Proverbs 3:5-6 / நீதிமொழிகள் 3:5-6",
        tamil = "உன் சுயபுத்தியின்மேல் சாயாமல், உன் முழு இருதயத்தோடும் கர்த்தரில் நம்பிக்கையாயிருந்து, உன் வழிகளிலெல்லாம் அவரை நினைத்துக்கொள்; அப்பொழுது அவர் உன் பாதைகளைச் செவ்வைப்படுத்துவார்.",
        english = "Trust in the Lord with all your heart and lean not on your own understanding; in all your ways submit to him, and he will make your paths straight.",
        theme = "Guidance"
    ),
    DailyVerseItem(
        ref = "Isaiah 41:10 / ஏசாயா 41:10",
        tamil = "நீ பயப்படாதே, நான் உன்னுடனே இருக்கிறேன்; திகையாதே, நான் உன் தேவன்; நான் உன்னைப் பலப்படுத்தி உனக்குச் சகாயம்பண்ணுவேன்.",
        english = "Do not fear, for I am with you; do not be dismayed, for I am your God. I will strengthen you and help you.",
        theme = "Peace"
    )
)

@Composable
fun DailyFaithJournalScreen(
    viewModel: MainViewModel,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalAppColors.current
    val strings = LocalStrings.current
    val context = LocalContext.current
    val notes by viewModel.notes.collectAsState()

    var verseIdx by remember { mutableIntStateOf(0) }
    val currentVerse = curatedVerses[verseIdx % curatedVerses.size]

    var prayerTitle by remember { mutableStateOf("") }
    var prayerDetails by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf("ALL") } // ALL, PRAYER, PRAISE

    val prayerNotes = remember(notes, filterMode) {
        notes.filter {
            (it.category == "PRAYER" || it.category == "PRAISE") &&
                (filterMode == "ALL" || it.category == filterMode)
        }
    }

    ToolScreenScaffold(
        title = "Daily Faith & Prayer Journal",
        subtitle = BrandingConstants.MINISTRY_TAMIL,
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
            item {
                LuxuryCard {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Today's Scripture (${currentVerse.theme})", style = MaterialTheme.typography.titleMedium, color = colors.accent, fontWeight = FontWeight.Bold)
                            Text(currentVerse.ref, style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
                        }
                        Text(currentVerse.tamil, style = MaterialTheme.typography.bodyLarge, color = colors.primaryText, fontWeight = FontWeight.Medium)
                        Text(currentVerse.english, style = MaterialTheme.typography.bodyMedium, color = colors.secondaryText)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { verseIdx = (verseIdx + 1) % curatedVerses.size },
                                modifier = Modifier.weight(1f)
                            ) { Text("Next Verse") }
                            Button(
                                onClick = {
                                    val shareText = "${currentVerse.ref}\n\n${currentVerse.tamil}\n\n${currentVerse.english}\n\n— ${BrandingConstants.MINISTRY_TAMIL}"
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, shareText)
                                    }
                                    context.startActivity(Intent.createChooser(intent, strings.share))
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = null, tint = colors.background, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.share, color = colors.background, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            item {
                LuxuryCard {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Add Prayer Request", style = MaterialTheme.typography.titleMedium, color = colors.accent, fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = prayerTitle,
                            onValueChange = { prayerTitle = it },
                            label = { Text("Prayer Title") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("prayer_title_input")
                        )
                        OutlinedTextField(
                            value = prayerDetails,
                            onValueChange = { prayerDetails = it },
                            label = { Text("Notes / Faith Promise") },
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            enabled = prayerTitle.isNotBlank(),
                            onClick = {
                                viewModel.saveNote(
                                    NoteEntity(
                                        title = prayerTitle.trim(),
                                        content = prayerDetails.trim(),
                                        category = "PRAYER"
                                    )
                                )
                                prayerTitle = ""
                                prayerDetails = ""
                                viewModel.postStatusMessage("Prayer request saved")
                            },
                            modifier = Modifier.fillMaxWidth().testTag("save_prayer_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                        ) {
                            Text("Save Prayer", color = colors.background, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("ALL" to "All (${notes.count { it.category == "PRAYER" || it.category == "PRAISE" }})", "PRAYER" to "Prayers", "PRAISE" to "Answered / Praise").forEach { (key, lbl) ->
                        FilterChip(
                            selected = filterMode == key,
                            onClick = { filterMode = key },
                            label = { Text(lbl) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.accent,
                                selectedLabelColor = colors.background
                            )
                        )
                    }
                }
            }

            items(prayerNotes, key = { it.id }) { item ->
                val isAnswered = item.category == "PRAISE"
                LuxuryCard {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(item.title, style = MaterialTheme.typography.titleSmall, color = colors.primaryText, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            Surface(
                                color = if (isAnswered) SuccessGreen.copy(alpha = 0.2f) else colors.accent.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    if (isAnswered) "ANSWERED PRAISE" else "PRAYING",
                                    color = if (isAnswered) SuccessGreen else colors.accent,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        if (item.content.isNotBlank()) {
                            Text(item.content, style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    viewModel.saveNote(item.copy(category = if (isAnswered) "PRAYER" else "PRAISE"))
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(if (isAnswered) "Move to Prayer" else "Mark Answered")
                            }
                            IconButton(onClick = { viewModel.deleteNote(item.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = strings.delete, tint = ErrorRed)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PomodoroFocusScreen(
    viewModel: MainViewModel,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalAppColors.current
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsState()

    var totalSeconds by remember { mutableIntStateOf(25 * 60) }
    var remainingSeconds by remember { mutableIntStateOf(25 * 60) }
    var isRunning by remember { mutableStateOf(false) }
    var activePreset by remember { mutableStateOf("Focus 25m") }

    LaunchedEffect(isRunning) {
        while (isRunning && remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds--
            if (remainingSeconds == 0) {
                isRunning = false
                viewModel.incrementPomodoroSessions()
                viewModel.postStatusMessage("Pomodoro session complete!")
                if (settings.notificationsEnabled) {
                    NotificationHelper.showImmediateNotification(
                        context,
                        "Focus Timer Complete",
                        "$activePreset finished! Total sessions: ${settings.pomodoroSessions + 1}"
                    )
                }
                vibrateShort(context)
            }
        }
    }

    val progress = if (totalSeconds > 0) remainingSeconds.toFloat() / totalSeconds.toFloat() else 0f
    val mins = remainingSeconds / 60
    val secs = remainingSeconds % 60

    ToolScreenScaffold(
        title = "Pomodoro Focus Studio",
        subtitle = "Deep Work, Study & Reading Timer",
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
            item {
                LuxuryCard {
                    Column(
                        Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(activePreset, style = MaterialTheme.typography.titleMedium, color = colors.accent, fontWeight = FontWeight.Bold)
                        Box(modifier = Modifier.size(210.dp), contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val stroke = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round)
                                drawArc(
                                    color = colors.border,
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = stroke
                                )
                                drawArc(
                                    color = colors.accent,
                                    startAngle = -90f,
                                    sweepAngle = 360f * progress,
                                    useCenter = false,
                                    style = stroke
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    String.format("%02d:%02d", mins, secs),
                                    style = MaterialTheme.typography.displayMedium,
                                    color = colors.primaryText,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "Sessions: ${settings.pomodoroSessions}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.secondaryText
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    if (remainingSeconds == 0) remainingSeconds = totalSeconds
                                    isRunning = !isRunning
                                },
                                modifier = Modifier.weight(1f).height(50.dp).testTag("pomodoro_play_pause_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = if (isRunning) ErrorRed else colors.accent)
                            ) {
                                Icon(if (isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = null, tint = colors.background)
                                Spacer(Modifier.width(6.dp))
                                Text(if (isRunning) "Pause" else "Start", color = colors.background, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    isRunning = false
                                    remainingSeconds = totalSeconds
                                },
                                modifier = Modifier.weight(1f).height(50.dp)
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, tint = colors.accent)
                                Spacer(Modifier.width(6.dp))
                                Text("Reset", color = colors.accent)
                            }
                        }
                    }
                }
            }

            item {
                LuxuryCard {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Timer Presets", style = MaterialTheme.typography.titleSmall, color = colors.accent, fontWeight = FontWeight.Bold)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val presets = listOf(
                                "Focus 25m" to 25 * 60,
                                "Short Break 5m" to 5 * 60,
                                "Long Break 15m" to 15 * 60,
                                "Deep Study 50m" to 50 * 60
                            )
                            items(presets) { (lbl, sec) ->
                                FilterChip(
                                    selected = activePreset == lbl,
                                    onClick = {
                                        isRunning = false
                                        activePreset = lbl
                                        totalSeconds = sec
                                        remainingSeconds = sec
                                    },
                                    label = { Text(lbl) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = colors.accent,
                                        selectedLabelColor = colors.background
                                    )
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
fun VoiceMemoStudioScreen(
    viewModel: MainViewModel,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalAppColors.current
    val strings = LocalStrings.current
    val context = LocalContext.current

    val memoDir = remember { File(context.filesDir, "voice_memos").apply { mkdirs() } }
    var memoFiles by remember { mutableStateOf(memoDir.listFiles()?.sortedByDescending { it.lastModified() } ?: emptyList()) }
    var isRecording by remember { mutableStateOf(false) }
    var recordingSeconds by remember { mutableIntStateOf(0) }
    var playingFilePath by remember { mutableStateOf<String?>(null) }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    fun refreshMemos() {
        memoFiles = memoDir.listFiles()?.sortedByDescending { it.lastModified() } ?: emptyList()
    }

    DisposableEffect(Unit) {
        onDispose {
            try { recorder?.stop() } catch (_: Exception) {}
            try { recorder?.release() } catch (_: Exception) {}
            try { player?.release() } catch (_: Exception) {}
        }
    }

    LaunchedEffect(isRecording) {
        if (isRecording) {
            recordingSeconds = 0
            while (isRecording) {
                delay(1000L)
                recordingSeconds++
            }
        }
    }

    fun startRecording() {
        try {
            val outFile = File(memoDir, "Memo_${System.currentTimeMillis()}.m4a")
            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mr.setAudioSource(MediaRecorder.AudioSource.MIC)
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mr.setOutputFile(outFile.absolutePath)
            mr.prepare()
            mr.start()
            recorder = mr
            isRecording = true
            errorMsg = null
        } catch (e: Exception) {
            errorMsg = e.localizedMessage ?: "Recording unavailable"
            isRecording = false
        }
    }

    fun stopRecording() {
        try {
            recorder?.stop()
        } catch (_: Exception) {
        } finally {
            try { recorder?.release() } catch (_: Exception) {}
            recorder = null
            isRecording = false
            refreshMemos()
            viewModel.refreshStorageStats()
            viewModel.logActivity("Recorded voice memo", "Audio")
        }
    }

    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startRecording()
        else errorMsg = strings.errorPermissionDenied
    }

    ToolScreenScaffold(
        title = "Voice Memo Audio Studio",
        subtitle = "Record, Play & Share Voice Memos",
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
            item {
                LuxuryCard {
                    Column(
                        Modifier.fillMaxWidth().padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            if (isRecording) String.format("Recording %02d:%02d", recordingSeconds / 60, recordingSeconds % 60) else "Ready to Record",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isRecording) ErrorRed else colors.accent,
                            fontWeight = FontWeight.Bold
                        )
                        errorMsg?.let { Text(it, color = ErrorRed, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center) }
                        Button(
                            onClick = {
                                if (isRecording) {
                                    stopRecording()
                                } else {
                                    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                    if (granted) startRecording() else micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(54.dp).testTag("voice_memo_record_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = if (isRecording) ErrorRed else colors.accent)
                        ) {
                            Icon(if (isRecording) Icons.Filled.Stop else Icons.Filled.Mic, contentDescription = null, tint = colors.background)
                            Spacer(Modifier.width(8.dp))
                            Text(if (isRecording) "Stop & Save Memo" else "Start Recording", color = colors.background, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (memoFiles.isEmpty()) {
                item {
                    LuxuryCard {
                        Text("No voice memos recorded yet.", Modifier.padding(16.dp), color = colors.secondaryText)
                    }
                }
            } else {
                items(memoFiles, key = { it.absolutePath }) { file ->
                    val isPlaying = playingFilePath == file.absolutePath
                    LuxuryCard {
                        Row(
                            Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    if (isPlaying) {
                                        try { player?.stop(); player?.release() } catch (_: Exception) {}
                                        player = null
                                        playingFilePath = null
                                    } else {
                                        try {
                                            player?.release()
                                            player = MediaPlayer().apply {
                                                setDataSource(file.absolutePath)
                                                prepare()
                                                setOnCompletionListener {
                                                    playingFilePath = null
                                                }
                                                start()
                                            }
                                            playingFilePath = file.absolutePath
                                        } catch (e: Exception) {
                                            errorMsg = e.localizedMessage
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    if (isPlaying) Icons.Filled.StopCircle else Icons.Filled.PlayCircle,
                                    contentDescription = "Play Memo",
                                    tint = colors.accent,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                            Column(Modifier.weight(1f)) {
                                Text(file.name, style = MaterialTheme.typography.titleSmall, color = colors.primaryText, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "${file.length() / 1024} KB • ${DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(file.lastModified()))}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.secondaryText
                                )
                            }
                            IconButton(onClick = {
                                try {
                                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "audio/*"
                                        putExtra(Intent.EXTRA_STREAM, uri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(intent, strings.share))
                                } catch (e: Exception) {
                                    errorMsg = e.localizedMessage
                                }
                            }) {
                                Icon(Icons.Filled.Share, contentDescription = strings.share, tint = colors.accent)
                            }
                            IconButton(onClick = {
                                if (isPlaying) {
                                    try { player?.release() } catch (_: Exception) {}
                                    player = null
                                    playingFilePath = null
                                }
                                file.delete()
                                refreshMemos()
                            }) {
                                Icon(Icons.Filled.Delete, contentDescription = strings.delete, tint = ErrorRed)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TitheAndLoanComparatorScreen(
    viewModel: MainViewModel,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalAppColors.current
    var tab by remember { mutableIntStateOf(0) }

    // Tithe & Giving State
    var incomeInput by remember { mutableStateOf("50000") }
    var tithePctInput by remember { mutableStateOf("10") }
    var offeringPctInput by remember { mutableStateOf("5") }
    var savingsPctInput by remember { mutableStateOf("20") }

    // Loan Comparator State
    var loanAmount by remember { mutableStateOf("1000000") }
    var rateA by remember { mutableStateOf("8.5") }
    var monthsA by remember { mutableStateOf("60") }
    var rateB by remember { mutableStateOf("9.5") }
    var monthsB by remember { mutableStateOf("48") }

    ToolScreenScaffold(
        title = "Tithe Planner & Loan Comparator",
        subtitle = "Giving Allocation + Side-by-Side Loan Check",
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
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = tab == 0,
                        onClick = { tab = 0 },
                        label = { Text("Tithe & Budget") },
                        modifier = Modifier.weight(1f),
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = colors.accent, selectedLabelColor = colors.background)
                    )
                    FilterChip(
                        selected = tab == 1,
                        onClick = { tab = 1 },
                        label = { Text("Loan A vs Loan B") },
                        modifier = Modifier.weight(1f),
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = colors.accent, selectedLabelColor = colors.background)
                    )
                }
            }

            if (tab == 0) {
                item {
                    val inc = incomeInput.toDoubleOrNull() ?: 0.0
                    val tPct = tithePctInput.toDoubleOrNull() ?: 10.0
                    val oPct = offeringPctInput.toDoubleOrNull() ?: 0.0
                    val sPct = savingsPctInput.toDoubleOrNull() ?: 0.0
                    val titheAmt = inc * (tPct / 100.0)
                    val offeringAmt = inc * (oPct / 100.0)
                    val savingsAmt = inc * (sPct / 100.0)
                    val livingAmt = (inc - titheAmt - offeringAmt - savingsAmt).coerceAtLeast(0.0)

                    LuxuryCard {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = incomeInput,
                                onValueChange = { incomeInput = it },
                                label = { Text("Monthly Income") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = tithePctInput, onValueChange = { tithePctInput = it }, label = { Text("Tithe %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                                OutlinedTextField(value = offeringPctInput, onValueChange = { offeringPctInput = it }, label = { Text("Offering %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                                OutlinedTextField(value = savingsPctInput, onValueChange = { savingsPctInput = it }, label = { Text("Savings %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                            }
                            HorizontalDivider(color = colors.border)
                            ResultHighlightRow("Tithe Allocation", String.format("%.2f", titheAmt))
                            ResultHighlightRow("Ministry Offering", String.format("%.2f", offeringAmt))
                            ResultHighlightRow("Savings Reserve", String.format("%.2f", savingsAmt))
                            ResultHighlightRow("Living Expenses Balance", String.format("%.2f", livingAmt))
                            Button(
                                enabled = titheAmt + offeringAmt > 0.0,
                                onClick = {
                                    viewModel.saveTransaction(
                                        FinanceTransactionEntity(
                                            title = "Tithe & Ministry Giving",
                                            amount = titheAmt + offeringAmt,
                                            type = "EXPENSE",
                                            accountMode = "Bank",
                                            category = "Giving"
                                        )
                                    )
                                    viewModel.postStatusMessage("Recorded Giving in Personal Finance")
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                            ) {
                                Text("Log Tithe & Offering to Finance", color = colors.background, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                item {
                    val p = loanAmount.toDoubleOrNull() ?: 0.0
                    val rA = (rateA.toDoubleOrNull() ?: 0.0) / 12.0 / 100.0
                    val nA = (monthsA.toIntOrNull() ?: 1).coerceAtLeast(1)
                    val rB = (rateB.toDoubleOrNull() ?: 0.0) / 12.0 / 100.0
                    val nB = (monthsB.toIntOrNull() ?: 1).coerceAtLeast(1)

                    fun calcEmi(principal: Double, monthlyRate: Double, months: Int): Double {
                        if (principal <= 0) return 0.0
                        if (monthlyRate <= 0) return principal / months
                        val f = (1 + monthlyRate).pow(months.toDouble())
                        return principal * monthlyRate * f / (f - 1)
                    }

                    val emiA = calcEmi(p, rA, nA)
                    val totalA = emiA * nA
                    val intA = (totalA - p).coerceAtLeast(0.0)

                    val emiB = calcEmi(p, rB, nB)
                    val totalB = emiB * nB
                    val intB = (totalB - p).coerceAtLeast(0.0)

                    val betterLabel = when {
                        totalA < totalB -> "Loan A saves ${String.format("%.2f", totalB - totalA)} total"
                        totalB < totalA -> "Loan B saves ${String.format("%.2f", totalA - totalB)} total"
                        else -> "Both loans cost the same"
                    }

                    LuxuryCard {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(value = loanAmount, onValueChange = { loanAmount = it }, label = { Text("Loan Principal Amount") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = rateA, onValueChange = { rateA = it }, label = { Text("Loan A Rate %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                                OutlinedTextField(value = monthsA, onValueChange = { monthsA = it }, label = { Text("Loan A Months") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = rateB, onValueChange = { rateB = it }, label = { Text("Loan B Rate %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                                OutlinedTextField(value = monthsB, onValueChange = { monthsB = it }, label = { Text("Loan B Months") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                            }
                            HorizontalDivider(color = colors.border)
                            ResultHighlightRow("Loan A EMI / Interest", "${String.format("%.2f", emiA)} / ${String.format("%.0f", intA)}")
                            ResultHighlightRow("Loan B EMI / Interest", "${String.format("%.2f", emiB)} / ${String.format("%.0f", intB)}")
                            Surface(color = SuccessGreen.copy(alpha = 0.16f), shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.4f))) {
                                Text(betterLabel, color = SuccessGreen, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth().padding(12.dp), textAlign = TextAlign.Center)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun vibrateShort(context: Context) {
    try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator?.vibrate(VibrationEffect.createOneShot(450, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            val v = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v?.vibrate(VibrationEffect.createOneShot(450, VibrationEffect.DEFAULT_AMPLITUDE))
            }
        }
    } catch (_: Exception) {
    }
}
