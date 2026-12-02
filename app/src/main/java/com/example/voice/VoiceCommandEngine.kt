package com.example.voice

import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.example.tools.MathExpressionParser
import java.util.Calendar
import java.util.Locale

sealed class VoiceActionResult {
    data class OpenTool(val toolId: Int, val spokenFeedback: String) : VoiceActionResult()
    data class SwitchTab(val tabIndex: Int, val spokenFeedback: String) : VoiceActionResult()
    data class CreateReminder(val title: String, val triggerAtMillis: Long, val feedback: String) : VoiceActionResult()
    data class CreateTask(val title: String, val feedback: String) : VoiceActionResult()
    data class CreateNote(val title: String, val content: String, val feedback: String) : VoiceActionResult()
    data class LogFinance(val title: String, val amount: Double, val type: String, val feedback: String) : VoiceActionResult()
    data class ToggleFlashlight(val enabled: Boolean, val feedback: String) : VoiceActionResult()
    data class ShowCalculation(val expression: String, val result: String) : VoiceActionResult()
    data class Unknown(val rawText: String, val suggestion: String) : VoiceActionResult()
}

object VoiceCommandParser {

    fun parse(rawCommand: String, toolMatchFn: (String) -> Int?): VoiceActionResult {
        val text = rawCommand.trim()
        val lower = text.lowercase(Locale.getDefault())

        // 1. Flashlight control
        if (lower.contains("flashlight") || lower.contains("torch")) {
            val turnOff = lower.contains("off") || lower.contains("disable") || lower.contains("stop")
            return VoiceActionResult.ToggleFlashlight(
                enabled = !turnOff,
                feedback = if (turnOff) "Flashlight turned off" else "Flashlight turned on"
            )
        }

        // 2. Navigation tabs
        if (lower.startsWith("go to ") || lower.startsWith("switch to ") || lower.startsWith("show ")) {
            when {
                lower.contains("home") -> return VoiceActionResult.SwitchTab(0, "Navigated to Home")
                lower.contains("tool") -> return VoiceActionResult.SwitchTab(1, "Navigated to Tools")
                lower.contains("profile") || lower.contains("settings") ->
                    return VoiceActionResult.SwitchTab(2, "Navigated to Profile")
            }
        }

        // 3. Reminder parsing: e.g. "Set a reminder for 5 PM", "Remind me to pray at 6:30 AM"
        if (lower.contains("remind") || lower.contains("alarm")) {
            val triggerMillis = parseTimeFromText(lower)
            val title = extractReminderTitle(text)
            val cal = Calendar.getInstance().apply { timeInMillis = triggerMillis }
            val formattedTime = String.format(
                Locale.getDefault(),
                "%02d:%02d",
                cal.get(Calendar.HOUR_OF_DAY),
                cal.get(Calendar.MINUTE)
            )
            return VoiceActionResult.CreateReminder(
                title = title,
                triggerAtMillis = triggerMillis,
                feedback = "Reminder '$title' scheduled for $formattedTime"
            )
        }

        // 4. Add Task / Todo / Shopping
        if (lower.startsWith("add task ") || lower.startsWith("create task ") || lower.startsWith("add todo ")) {
            val taskTitle = text.replaceFirst(Regex("(?i)^(add|create)\\s+(task|todo)\\s+"), "").trim()
            if (taskTitle.isNotEmpty()) {
                return VoiceActionResult.CreateTask(taskTitle, "Added task: $taskTitle")
            }
        }

        // 5. Add Note
        if (lower.startsWith("add note ") || lower.startsWith("take a note ") || lower.startsWith("create note ")) {
            val body = text.replaceFirst(Regex("(?i)^(add|create|take a)\\s+note\\s+"), "").trim()
            if (body.isNotEmpty()) {
                return VoiceActionResult.CreateNote("Voice Note", body, "Saved note: $body")
            }
        }

        // 6. Log Expense / Income
        val financeMatch = Regex("(?i)(add|log|record)\\s+(expense|income)\\s+(\\d+(?:\\.\\d+)?)\\s*(.*)").find(text)
        if (financeMatch != null) {
            val kind = financeMatch.groupValues[2].uppercase()
            val amount = financeMatch.groupValues[3].toDoubleOrNull() ?: 0.0
            val title = financeMatch.groupValues[4].replaceFirst(Regex("(?i)^(for|on)\\s+"), "").trim()
                .ifBlank { if (kind == "INCOME") "Voice Income" else "Voice Expense" }
            if (amount > 0) {
                return VoiceActionResult.LogFinance(title, amount, kind, "Recorded $kind of $amount for $title")
            }
        }

        // 7. Quick Math calculation
        if (lower.startsWith("calculate ") || lower.startsWith("what is ")) {
            val expr = text.replaceFirst(Regex("(?i)^(calculate|what is)\\s+"), "")
                .replace("plus", "+", ignoreCase = true)
                .replace("minus", "-", ignoreCase = true)
                .replace("times", "*", ignoreCase = true)
                .replace("multiplied by", "*", ignoreCase = true)
                .replace("divided by", "/", ignoreCase = true)
                .replace("percent", "%", ignoreCase = true)
            when (val res = MathExpressionParser.evaluate(expr)) {
                is com.example.tools.CalcResult.Success ->
                    return VoiceActionResult.ShowCalculation(expr, res.formatted)
                else -> Unit
            }
        }

        // 8. Open specific tool by name ("Open the currency converter", "Open EMI calculator", etc.)
        val query = text.replaceFirst(Regex("(?i)^(open|launch|start|show|go to)\\s+(the\\s+)?"), "").trim()
        val matchedId = toolMatchFn(query)
        if (matchedId != null) {
            return VoiceActionResult.OpenTool(matchedId, "Opening $query")
        }

        return VoiceActionResult.Unknown(
            rawText = text,
            suggestion = "Try 'Set a reminder for 5 PM', 'Open the currency converter', or 'Add task buy groceries'."
        )
    }

    private fun parseTimeFromText(lower: String): Long {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance()

        val timeRegex = Regex("(\\d{1,2})(?::(\\d{2}))?\\s*(am|pm|a\\.m\\.|p\\.m\\.)?")
        val match = timeRegex.find(lower)
        if (match != null) {
            var hour = match.groupValues[1].toIntOrNull() ?: 9
            val minute = match.groupValues[2].toIntOrNull() ?: 0
            val amPm = match.groupValues[3]
            if (amPm.startsWith("p") && hour in 1..11) hour += 12
            if (amPm.startsWith("a") && hour == 12) hour = 0
            target.set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            target.set(Calendar.MINUTE, minute.coerceIn(0, 59))
            target.set(Calendar.SECOND, 0)
            if (target.timeInMillis <= now.timeInMillis) {
                target.add(Calendar.DAY_OF_YEAR, 1)
            }
            return target.timeInMillis
        }

        // Default: 1 hour from now
        return System.currentTimeMillis() + 3600_000L
    }

    private fun extractReminderTitle(raw: String): String {
        val cleaned = raw
            .replace(Regex("(?i)^(set a reminder|remind me|set reminder|add reminder|create reminder|set alarm)\\s*"), "")
            .replace(Regex("(?i)(for|at)\\s+\\d{1,2}(:\\d{2})?\\s*(am|pm|a\\.m\\.|p\\.m\\.)?"), "")
            .replaceFirst(Regex("(?i)^to\\s+"), "")
            .trim()
        return cleaned.ifBlank { "Scheduled Reminder" }
    }
}

class NativeVoiceRecognizer(private val context: Context) {
    private var speechRecognizer: SpeechRecognizer? = null

    fun isAvailable(): Boolean = SpeechRecognizer.isRecognitionAvailable(context)

    fun startListening(
        languageTag: String = "en-US",
        onRmsChanged: (Float) -> Unit,
        onPartialResult: (String) -> Unit,
        onFinalResult: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        if (!isAvailable()) {
            onError("Speech recognition service not available on this device. Use text command below.")
            return
        }
        stop()
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {}
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) { onRmsChanged(rmsdB) }
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onError(error: Int) {
                    val msg = when (error) {
                        SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required"
                        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Speech network error"
                        SpeechRecognizer.ERROR_NO_MATCH -> "No speech recognized. Please try again."
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected."
                        else -> "Speech recognition error ($error)"
                    }
                    onError(msg)
                }

                override fun onResults(results: Bundle?) {
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val best = matches?.firstOrNull()
                    if (!best.isNullOrBlank()) onFinalResult(best)
                    else onError("No speech detected.")
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    matches?.firstOrNull()?.let { onPartialResult(it) }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }
        speechRecognizer?.startListening(intent)
    }

    fun stop() {
        try {
            speechRecognizer?.stopListening()
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        } finally {
            speechRecognizer = null
        }
    }

    companion object {
        fun setTorchEnabled(context: Context, enabled: Boolean): Boolean {
            return try {
                val camManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
                val cameraId = camManager.cameraIdList.firstOrNull() ?: return false
                camManager.setTorchMode(cameraId, enabled)
                true
            } catch (_: Exception) {
                false
            }
        }
    }
}
