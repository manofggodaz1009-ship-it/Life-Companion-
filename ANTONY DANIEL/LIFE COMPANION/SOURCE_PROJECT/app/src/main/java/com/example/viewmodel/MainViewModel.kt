package com.example.viewmodel

import android.app.Application
import android.net.Uri
import android.os.StatFs
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.LifeCompanionApp
import com.example.cloud.CloudSyncReport
import com.example.cloud.CloudSyncRepository
import com.example.cloud.EBookRepository
import com.example.data.*
import com.example.localization.AppLanguage
import com.example.notifications.NotificationHelper
import com.example.security.CryptoManager
import com.example.tools.ToolRegistry
import com.example.ui.theme.AppColorTheme
import com.example.ui.theme.AppThemeMode
import com.example.voice.VoiceActionResult
import com.example.voice.VoiceCommandParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

data class StorageStats(
    val usedAppBytes: Long,
    val freeDeviceBytes: Long,
    val totalDeviceBytes: Long,
    val vaultBytes: Long
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as LifeCompanionApp
    val db: AppDatabase = app.database
    val settingsStore: SettingsDataStore = app.settingsStore

    val settings: StateFlow<AppSettingsState> = settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettingsState())

    val userProfile: StateFlow<UserProfileEntity> = db.userProfileDao().observeProfile()
        .map { it ?: UserProfileEntity() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserProfileEntity())

    val contacts: StateFlow<List<ContactEntity>> = db.contactDao().observeContacts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val contactGroups: StateFlow<List<ContactGroupEntity>> = db.contactDao().observeGroups()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notes: StateFlow<List<NoteEntity>> = db.noteDao().observeNotes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tasks: StateFlow<List<TaskEntity>> = db.taskDao().observeTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reminders: StateFlow<List<ReminderEntity>> = db.reminderDao().observeReminders()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val transactions: StateFlow<List<FinanceTransactionEntity>> = db.financeDao().observeTransactions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val budgets: StateFlow<List<BudgetEntity>> = db.financeDao().observeBudgets()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val appFiles: StateFlow<List<AppFileEntity>> = db.appFileDao().observeFiles()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allVaultItems: StateFlow<List<VaultItemEntity>> = db.vaultDao().observeAllVaultItems()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val calcHistory: StateFlow<List<CalcHistoryEntity>> = db.calcHistoryDao().observeHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteToolIds: StateFlow<List<Int>> = db.utilityDao().observeFavoriteTools()
        .map { list -> list.map { it.toolId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), listOf(0, 25, 49, 66, 106, 124, 150, 171))

    val activities: StateFlow<List<ActivityLogEntity>> = db.utilityDao().observeActivities()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notifications: StateFlow<List<NotificationLogEntity>> = db.utilityDao().observeNotifications()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val localEBooks: StateFlow<List<EBookEntity>> = db.eBookDao().observeEBooks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _storageStats = MutableStateFlow(StorageStats(0L, 1L, 1L, 0L))
    val storageStats: StateFlow<StorageStats> = _storageStats.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    init {
        refreshStorageStats()
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun postStatusMessage(msg: String) {
        _statusMessage.value = msg
    }

    fun refreshStorageStats() {
        viewModelScope.launch(Dispatchers.IO) {
            val filesDir = app.filesDir
            val appSize = dirSize(filesDir)
            val vaultSize = dirSize(File(filesDir, "vaults"))
            val stat = StatFs(filesDir.absolutePath)
            _storageStats.value = StorageStats(
                usedAppBytes = appSize,
                freeDeviceBytes = stat.availableBytes,
                totalDeviceBytes = stat.totalBytes,
                vaultBytes = vaultSize
            )
        }
    }

    private fun dirSize(dir: File): Long {
        if (!dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    fun logActivity(title: String, category: String) {
        viewModelScope.launch(Dispatchers.IO) {
            db.utilityDao().logActivity(ActivityLogEntity(title = title, category = category))
        }
    }

    // Settings
    fun setLanguage(lang: AppLanguage) = viewModelScope.launch { settingsStore.setLanguage(lang) }
    fun setThemeMode(mode: AppThemeMode) = viewModelScope.launch { settingsStore.setThemeMode(mode) }
    fun setColorTheme(theme: AppColorTheme) = viewModelScope.launch { settingsStore.setColorTheme(theme) }
    fun setTextScale(scale: Float) = viewModelScope.launch { settingsStore.setTextScale(scale) }
    fun toggleDashboardWidget(key: String, visible: Boolean) = viewModelScope.launch { settingsStore.toggleDashboardWidget(key, visible) }
    fun setRulerCalibration(factor: Float) = viewModelScope.launch { settingsStore.setRulerCalibration(factor) }
    fun setClipboardMask(masked: Boolean) = viewModelScope.launch { settingsStore.setClipboardPrivacyMask(masked) }
    fun setNotificationsEnabled(enabled: Boolean) = viewModelScope.launch { settingsStore.setNotificationsEnabled(enabled) }
    fun setNotificationSound(sound: String) = viewModelScope.launch { settingsStore.setNotificationSound(sound) }
    fun toggleEBookBookmark(ebookId: String) = viewModelScope.launch { settingsStore.toggleEBookBookmark(ebookId) }
    fun incrementPomodoroSessions() = viewModelScope.launch { settingsStore.incrementPomodoroSessions() }

    fun toggleFavoriteTool(toolId: Int) = viewModelScope.launch(Dispatchers.IO) {
        val current = favoriteToolIds.value
        if (current.contains(toolId)) db.utilityDao().unpinTool(toolId)
        else db.utilityDao().pinTool(FavoriteToolEntity(toolId = toolId, pinnedOrder = current.size))
    }

    // Profile
    fun saveProfile(profile: UserProfileEntity) = viewModelScope.launch(Dispatchers.IO) {
        db.userProfileDao().upsert(profile.copy(id = 1, updatedAt = System.currentTimeMillis()))
        logActivity("Updated profile information", "Profile")
        _statusMessage.value = "Profile saved"
    }

    // Calculator History
    fun saveCalcHistory(expression: String, result: String) = viewModelScope.launch(Dispatchers.IO) {
        db.calcHistoryDao().insert(CalcHistoryEntity(expression = expression, result = result))
    }

    fun clearCalcHistory() = viewModelScope.launch(Dispatchers.IO) {
        db.calcHistoryDao().clearAll()
    }

    // Contacts
    fun saveContact(contact: ContactEntity) = viewModelScope.launch(Dispatchers.IO) {
        db.contactDao().upsertContact(contact.copy(updatedAt = System.currentTimeMillis()))
        logActivity("Saved contact: ${contact.name}", "Contacts")
    }

    fun deleteContact(id: String) = viewModelScope.launch(Dispatchers.IO) {
        db.contactDao().deleteContact(id)
    }

    fun addContactGroup(name: String) = viewModelScope.launch(Dispatchers.IO) {
        if (name.isNotBlank()) db.contactDao().upsertGroup(ContactGroupEntity(name = name.trim()))
    }

    // Notes
    fun saveNote(note: NoteEntity) = viewModelScope.launch(Dispatchers.IO) {
        val stored = if (note.isEncrypted && !note.content.startsWith("ENC:")) {
            "ENC:" + CryptoManager.encryptStringWithKeystore(note.content)
        } else {
            note.content
        }
        db.noteDao().upsert(note.copy(content = stored, updatedAt = System.currentTimeMillis()))
        logActivity("Saved ${note.category.lowercase()}: ${note.title}", "Notes")
    }

    fun decryptNoteContent(note: NoteEntity): String {
        return if (note.isEncrypted && note.content.startsWith("ENC:")) {
            try {
                CryptoManager.decryptStringWithKeystore(note.content.removePrefix("ENC:"))
            } catch (_: Exception) {
                "[Unable to decrypt note]"
            }
        } else {
            note.content
        }
    }

    fun deleteNote(id: String) = viewModelScope.launch(Dispatchers.IO) {
        db.noteDao().delete(id)
    }

    // Tasks
    fun saveTask(task: TaskEntity) = viewModelScope.launch(Dispatchers.IO) {
        db.taskDao().upsert(task.copy(updatedAt = System.currentTimeMillis()))
        logActivity("Updated task: ${task.title}", "Organizer")
    }

    fun toggleTaskCompleted(task: TaskEntity) = viewModelScope.launch(Dispatchers.IO) {
        val completed = !task.isCompleted
        val nextStreak = if (completed && task.category == "HABIT") task.streakCount + 1 else task.streakCount
        db.taskDao().upsert(
            task.copy(
                isCompleted = completed,
                streakCount = nextStreak,
                completedAt = if (completed) System.currentTimeMillis() else null,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    fun deleteTask(id: String) = viewModelScope.launch(Dispatchers.IO) {
        db.taskDao().delete(id)
    }

    // Reminders
    fun saveReminder(reminder: ReminderEntity) = viewModelScope.launch(Dispatchers.IO) {
        db.reminderDao().upsert(reminder.copy(updatedAt = System.currentTimeMillis()))
        if (reminder.isEnabled && settings.value.notificationsEnabled) {
            NotificationHelper.scheduleReminder(
                context = app,
                requestId = reminder.id.hashCode(),
                triggerAtMillis = reminder.triggerAtMillis,
                title = reminder.title,
                body = reminder.notes.ifBlank { "${reminder.category} reminder" }
            )
            db.utilityDao().insertNotification(
                NotificationLogEntity(
                    title = "Scheduled: ${reminder.title}",
                    body = reminder.notes.ifBlank { reminder.category }
                )
            )
        }
        logActivity("Scheduled reminder: ${reminder.title}", "Reminders")
    }

    fun deleteReminder(id: String) = viewModelScope.launch(Dispatchers.IO) {
        db.reminderDao().delete(id)
    }

    fun sendTestNotification(title: String, body: String) = viewModelScope.launch(Dispatchers.IO) {
        NotificationHelper.showImmediateNotification(app, title, body)
        db.utilityDao().insertNotification(NotificationLogEntity(title = title, body = body))
        _statusMessage.value = "Notification dispatched"
    }

    // Finance
    fun saveTransaction(tx: FinanceTransactionEntity) = viewModelScope.launch(Dispatchers.IO) {
        db.financeDao().upsertTransaction(tx.copy(updatedAt = System.currentTimeMillis()))
        logActivity("${tx.type}: ${tx.title} (${tx.amount})", "Finance")
    }

    fun deleteTransaction(id: String) = viewModelScope.launch(Dispatchers.IO) {
        db.financeDao().deleteTransaction(id)
    }

    fun saveBudget(budget: BudgetEntity) = viewModelScope.launch(Dispatchers.IO) {
        db.financeDao().upsertBudget(budget.copy(updatedAt = System.currentTimeMillis()))
    }

    fun deleteBudget(id: String) = viewModelScope.launch(Dispatchers.IO) {
        db.financeDao().deleteBudget(id)
    }

    // App File Manager
    fun createFolder(name: String, parentFolder: String, isPrivate: Boolean = false) = viewModelScope.launch(Dispatchers.IO) {
        val clean = name.trim()
        if (clean.isEmpty()) return@launch
        val dir = File(app.filesDir, "app_files/${UUID.randomUUID()}").apply { mkdirs() }
        db.appFileDao().upsert(
            AppFileEntity(
                name = clean,
                path = dir.absolutePath,
                folderPath = parentFolder,
                isFolder = true,
                isPrivate = isPrivate
            )
        )
        refreshStorageStats()
    }

    fun importFileToManager(uri: Uri, displayName: String, mimeType: String, folderPath: String, isPrivate: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val baseDir = File(app.filesDir, "app_files").apply { mkdirs() }
                val id = UUID.randomUUID().toString()
                val dest = File(baseDir, "${id}_$displayName")
                app.contentResolver.openInputStream(uri)?.use { input ->
                    dest.outputStream().use { output -> input.copyTo(output) }
                }
                db.appFileDao().upsert(
                    AppFileEntity(
                        id = id,
                        name = displayName,
                        path = dest.absolutePath,
                        folderPath = folderPath,
                        isFolder = false,
                        mimeType = mimeType,
                        sizeBytes = dest.length(),
                        isPrivate = isPrivate
                    )
                )
                refreshStorageStats()
                _statusMessage.value = "Imported $displayName"
            } catch (e: Exception) {
                _statusMessage.value = "Import failed: ${e.localizedMessage}"
            }
        }
    }

    fun updateAppFile(file: AppFileEntity) = viewModelScope.launch(Dispatchers.IO) {
        db.appFileDao().upsert(file)
    }

    fun copyAppFile(file: AppFileEntity, targetFolder: String) = viewModelScope.launch(Dispatchers.IO) {
        if (file.isFolder) return@launch
        val src = File(file.path)
        if (!src.exists()) return@launch
        val newId = UUID.randomUUID().toString()
        val dest = File(File(app.filesDir, "app_files"), "${newId}_${file.name}")
        src.copyTo(dest, overwrite = true)
        db.appFileDao().upsert(
            file.copy(
                id = newId,
                name = "Copy of ${file.name}",
                path = dest.absolutePath,
                folderPath = targetFolder,
                createdAt = System.currentTimeMillis()
            )
        )
        refreshStorageStats()
    }

    fun deleteAppFile(file: AppFileEntity) = viewModelScope.launch(Dispatchers.IO) {
        File(file.path).deleteRecursively()
        db.appFileDao().delete(file.id)
        refreshStorageStats()
    }

    // Encrypted 5-Vault Personal Wallet
    fun importToVault(uri: Uri, vaultType: String, displayName: String, mimeType: String, folderName: String = "General") {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val plainBytes = app.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: error("Cannot read selected file")
                val checksum = CryptoManager.sha256Hex(plainBytes)
                val encryptedBytes = CryptoManager.encryptBytesWithKeystore(plainBytes)
                val id = UUID.randomUUID().toString()
                val destFile = File(CryptoManager.getVaultDir(app, vaultType), "$id.enc")
                destFile.writeBytes(encryptedBytes)

                db.vaultDao().upsert(
                    VaultItemEntity(
                        id = id,
                        vaultType = vaultType,
                        displayName = displayName,
                        encryptedFilePath = destFile.absolutePath,
                        folderName = folderName,
                        mimeType = mimeType,
                        originalSizeBytes = plainBytes.size.toLong(),
                        checksumSha256 = checksum
                    )
                )
                refreshStorageStats()
                logActivity("Encrypted into $vaultType Vault: $displayName", "Wallet")
                _statusMessage.value = "Encrypted & stored in $vaultType Vault"
            } catch (e: Exception) {
                _statusMessage.value = "Vault encryption error: ${e.localizedMessage}"
            }
        }
    }

    suspend fun decryptVaultItemBytes(item: VaultItemEntity): Result<ByteArray> = withContext(Dispatchers.IO) {
        try {
            val file = File(item.encryptedFilePath)
            val plain = CryptoManager.decryptBytesWithKeystore(file.readBytes())
            Result.success(plain)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun renameOrMoveVaultItem(item: VaultItemEntity, newName: String, newFolder: String) = viewModelScope.launch(Dispatchers.IO) {
        db.vaultDao().upsert(item.copy(displayName = newName.trim(), folderName = newFolder.trim(), updatedAt = System.currentTimeMillis()))
    }

    fun deleteVaultItem(item: VaultItemEntity) = viewModelScope.launch(Dispatchers.IO) {
        val f = File(item.encryptedFilePath)
        if (f.exists()) {
            // Overwrite with zeros before deleting
            try {
                f.writeBytes(ByteArray(minOf(f.length().toInt(), 4096)))
            } catch (_: Exception) {}
            f.delete()
        }
        db.vaultDao().delete(item.id)
        refreshStorageStats()
    }

    // Encrypted Local Backup & Restore
    fun exportBackup(uri: Uri, passphrase: String) = viewModelScope.launch(Dispatchers.IO) {
        val res = BackupRestoreManager.exportEncryptedBackup(app, db, uri, passphrase)
        _statusMessage.value = res.fold(
            onSuccess = { s ->
                logActivity("Exported encrypted backup (${s.vaultFilesCount} vault files)", "Backup")
                "Backup exported: ${s.contactsCount} contacts, ${s.notesCount} notes, ${s.tasksCount} tasks, ${s.vaultFilesCount} vault files"
            },
            onFailure = { "Backup failed: ${it.localizedMessage}" }
        )
    }

    fun restoreBackup(uri: Uri, passphrase: String) = viewModelScope.launch(Dispatchers.IO) {
        val res = BackupRestoreManager.importEncryptedBackup(app, db, uri, passphrase)
        refreshStorageStats()
        _statusMessage.value = res.fold(
            onSuccess = { s ->
                logActivity("Restored encrypted backup", "Restore")
                "Restored: ${s.contactsCount} contacts, ${s.notesCount} notes, ${s.tasksCount} tasks, ${s.vaultFilesCount} vault files"
            },
            onFailure = { "Restore failed: ${it.localizedMessage}" }
        )
    }

    // E2EE Cloud Sync (ONLY called when authenticated userId != null)
    fun initializeE2eeSync(userId: String, displayName: String, passphrase: String, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            _isSyncing.value = true
            val repo = CloudSyncRepository(app, db, settingsStore)
            val res = repo.initializeOrUnlockE2ee(userId, displayName, passphrase)
            _isSyncing.value = false
            res.onSuccess {
                _statusMessage.value = "E2EE Cloud Sync key verified & active"
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Failed to unlock E2EE Sync"
            }
            onDone(res)
        }
    }

    fun syncCloudNow(userId: String, onDone: (Result<CloudSyncReport>) -> Unit = {}) {
        viewModelScope.launch {
            _isSyncing.value = true
            val repo = CloudSyncRepository(app, db, settingsStore)
            val res = repo.syncAllEncrypted(userId)
            _isSyncing.value = false
            res.onSuccess { report ->
                logActivity("E2EE Cloud Sync: ↑${report.uploadedCount} ↓${report.downloadedCount}", "CloudSync")
                _statusMessage.value = "Synced securely (Uploaded ${report.uploadedCount}, Downloaded ${report.downloadedCount})"
            }.onFailure {
                _statusMessage.value = "Cloud Sync failed: ${it.localizedMessage}"
            }
            onDone(res)
        }
    }

    // Voice Command Execution
    fun executeVoiceCommand(
        rawCommand: String,
        onOpenTool: (Int) -> Unit,
        onSwitchTab: (Int) -> Unit
    ): VoiceActionResult {
        val parsed = VoiceCommandParser.parse(rawCommand) { query -> ToolRegistry.matchVoiceQuery(query) }
        when (parsed) {
            is VoiceActionResult.OpenTool -> onOpenTool(parsed.toolId)
            is VoiceActionResult.SwitchTab -> onSwitchTab(parsed.tabIndex)
            is VoiceActionResult.CreateReminder -> {
                saveReminder(
                    ReminderEntity(
                        title = parsed.title,
                        notes = "Created via Voice Command",
                        category = "CUSTOM",
                        triggerAtMillis = parsed.triggerAtMillis
                    )
                )
            }
            is VoiceActionResult.CreateTask -> {
                saveTask(TaskEntity(title = parsed.title, category = "TODO", priority = 1))
            }
            is VoiceActionResult.CreateNote -> {
                saveNote(NoteEntity(title = parsed.title, content = parsed.content, category = "NOTE"))
            }
            is VoiceActionResult.LogFinance -> {
                saveTransaction(
                    FinanceTransactionEntity(
                        title = parsed.title,
                        amount = parsed.amount,
                        type = parsed.type,
                        accountMode = "Cash"
                    )
                )
            }
            is VoiceActionResult.ToggleFlashlight -> {
                com.example.voice.NativeVoiceRecognizer.setTorchEnabled(app, parsed.enabled)
            }
            is VoiceActionResult.ShowCalculation -> {
                saveCalcHistory(parsed.expression, parsed.result)
            }
            is VoiceActionResult.Unknown -> Unit
        }
        return parsed
    }

    // E-Books Library (Local Room + Public/Private Cloud Firestore)
    fun importLocalEBook(
        uri: Uri,
        title: String,
        author: String,
        category: String,
        description: String,
        mimeType: String,
        visibility: String,
        ownerUid: String?,
        ownerName: String,
        publishToCloud: Boolean
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val baseDir = File(app.filesDir, "ebooks").apply { mkdirs() }
                val id = UUID.randomUUID().toString()
                val safeMime = when {
                    mimeType.contains("pdf", ignoreCase = true) -> "application/pdf"
                    mimeType.contains("epub", ignoreCase = true) -> "application/epub+zip"
                    else -> "text/plain"
                }
                val ext = when (safeMime) {
                    "application/pdf" -> "pdf"
                    "application/epub+zip" -> "epub"
                    else -> "txt"
                }
                val dest = File(baseDir, "$id.$ext")
                app.contentResolver.openInputStream(uri)?.use { input ->
                    dest.outputStream().use { output -> input.copyTo(output) }
                } ?: error("Unable to open selected e-book file")

                val textPreview = if (safeMime == "text/plain") {
                    dest.readText().take(200_000)
                } else ""

                val entity = EBookEntity(
                    id = id,
                    title = title.ifBlank { "Untitled E-Book" }.take(140),
                    author = author.ifBlank { "Antony Daniel" }.take(120),
                    category = category.ifBlank { "Spiritual" }.take(40),
                    description = description.take(500),
                    visibility = if (visibility == "PUBLIC") "PUBLIC" else "PRIVATE",
                    mimeType = safeMime,
                    localFilePath = dest.absolutePath,
                    textContent = textPreview,
                    fileSizeBytes = dest.length(),
                    isSyncedToCloud = false,
                    ownerUid = ownerUid ?: "",
                    ownerName = ownerName.ifBlank { "Antony Daniel" }.take(120)
                )
                db.eBookDao().upsert(entity)
                refreshStorageStats()
                logActivity("Added E-Book (${entity.visibility}): ${entity.title}", "E-Books")

                if (publishToCloud && !ownerUid.isNullOrBlank()) {
                    val res = EBookRepository(app).publishOrSaveCloudEBook(entity, ownerName)
                    res.onSuccess {
                        db.eBookDao().upsert(entity.copy(isSyncedToCloud = true, updatedAt = System.currentTimeMillis()))
                        _statusMessage.value = "E-Book uploaded & published (${entity.visibility})"
                    }.onFailure { err ->
                        _statusMessage.value = "Saved locally; cloud publish failed: ${err.localizedMessage}"
                    }
                } else {
                    _statusMessage.value = "E-Book saved to My Library (${entity.visibility})"
                }
            } catch (e: Exception) {
                _statusMessage.value = "E-Book upload failed: ${e.localizedMessage}"
            }
        }
    }

    fun createTextEBook(
        title: String,
        author: String,
        category: String,
        description: String,
        bodyText: String,
        visibility: String,
        ownerUid: String?,
        ownerName: String,
        publishToCloud: Boolean
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val baseDir = File(app.filesDir, "ebooks").apply { mkdirs() }
                val id = UUID.randomUUID().toString()
                val dest = File(baseDir, "$id.txt")
                dest.writeText(bodyText)

                val entity = EBookEntity(
                    id = id,
                    title = title.ifBlank { "Untitled E-Book" }.take(140),
                    author = author.ifBlank { "Antony Daniel" }.take(120),
                    category = category.ifBlank { "Spiritual" }.take(40),
                    description = description.take(500),
                    visibility = if (visibility == "PUBLIC") "PUBLIC" else "PRIVATE",
                    mimeType = "text/plain",
                    localFilePath = dest.absolutePath,
                    textContent = bodyText,
                    fileSizeBytes = dest.length(),
                    isSyncedToCloud = false,
                    ownerUid = ownerUid ?: "",
                    ownerName = ownerName.ifBlank { "Antony Daniel" }.take(120)
                )
                db.eBookDao().upsert(entity)
                refreshStorageStats()
                logActivity("Created E-Book (${entity.visibility}): ${entity.title}", "E-Books")

                if (publishToCloud && !ownerUid.isNullOrBlank()) {
                    val res = EBookRepository(app).publishOrSaveCloudEBook(entity, ownerName)
                    res.onSuccess {
                        db.eBookDao().upsert(entity.copy(isSyncedToCloud = true, updatedAt = System.currentTimeMillis()))
                        _statusMessage.value = "E-Book published (${entity.visibility})"
                    }.onFailure { err ->
                        _statusMessage.value = "Saved locally; cloud publish failed: ${err.localizedMessage}"
                    }
                } else {
                    _statusMessage.value = "E-Book saved (${entity.visibility})"
                }
            } catch (e: Exception) {
                _statusMessage.value = "Failed to save E-Book: ${e.localizedMessage}"
            }
        }
    }

    fun toggleLocalEBookVisibility(ebook: EBookEntity, ownerUid: String?, ownerName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val nextVis = if (ebook.visibility == "PUBLIC") "PRIVATE" else "PUBLIC"
            val updated = ebook.copy(visibility = nextVis, updatedAt = System.currentTimeMillis())
            db.eBookDao().upsert(updated)
            if (updated.isSyncedToCloud && !ownerUid.isNullOrBlank()) {
                val res = EBookRepository(app).updateVisibility(updated.id, nextVis)
                res.onSuccess {
                    _statusMessage.value = "Visibility changed to $nextVis (Local + Cloud)"
                }.onFailure {
                    _statusMessage.value = "Changed locally to $nextVis; cloud update failed: ${it.localizedMessage}"
                }
            } else if (nextVis == "PUBLIC" && !ownerUid.isNullOrBlank()) {
                val res = EBookRepository(app).publishOrSaveCloudEBook(updated, ownerName)
                res.onSuccess {
                    db.eBookDao().upsert(updated.copy(isSyncedToCloud = true, ownerUid = ownerUid))
                    _statusMessage.value = "Published to Public Library!"
                }.onFailure {
                    _statusMessage.value = "Visibility set to $nextVis locally"
                }
            } else {
                _statusMessage.value = "Visibility set to $nextVis"
            }
        }
    }

    fun publishLocalEBookToCloud(ebook: EBookEntity, ownerUid: String, ownerName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val updated = ebook.copy(ownerUid = ownerUid, ownerName = ownerName, updatedAt = System.currentTimeMillis())
            val res = EBookRepository(app).publishOrSaveCloudEBook(updated, ownerName)
            res.onSuccess {
                db.eBookDao().upsert(updated.copy(isSyncedToCloud = true))
                _statusMessage.value = "Synced E-Book to Cloud (${updated.visibility})"
            }.onFailure {
                _statusMessage.value = "Cloud sync failed: ${it.localizedMessage}"
            }
        }
    }

    fun toggleCloudEBookVisibility(ebookId: String, currentVisibility: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val nextVis = if (currentVisibility == "PUBLIC") "PRIVATE" else "PUBLIC"
            val res = EBookRepository(app).updateVisibility(ebookId, nextVis)
            res.onSuccess {
                db.eBookDao().getById(ebookId)?.let { local ->
                    db.eBookDao().upsert(local.copy(visibility = nextVis, updatedAt = System.currentTimeMillis()))
                }
                _statusMessage.value = "Cloud visibility updated to $nextVis"
            }.onFailure {
                _statusMessage.value = "Failed to update visibility: ${it.localizedMessage}"
            }
        }
    }

    fun deleteLocalEBook(ebook: EBookEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            if (ebook.localFilePath.isNotBlank()) {
                try { File(ebook.localFilePath).delete() } catch (_: Exception) {}
            }
            if (ebook.isSyncedToCloud) {
                EBookRepository(app).deleteCloudEBook(ebook.id)
            }
            db.eBookDao().delete(ebook.id)
            refreshStorageStats()
            _statusMessage.value = "E-Book deleted"
        }
    }

    fun deleteCloudEBook(ebookId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val res = EBookRepository(app).deleteCloudEBook(ebookId)
            res.onSuccess {
                db.eBookDao().getById(ebookId)?.let { local ->
                    db.eBookDao().upsert(local.copy(isSyncedToCloud = false))
                }
                _statusMessage.value = "Removed E-Book from Cloud"
            }.onFailure {
                _statusMessage.value = "Cloud delete failed: ${it.localizedMessage}"
            }
        }
    }
}
