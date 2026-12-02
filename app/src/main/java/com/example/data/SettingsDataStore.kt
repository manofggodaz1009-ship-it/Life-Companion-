package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.localization.AppLanguage
import com.example.security.CryptoManager
import com.example.ui.theme.AppColorTheme
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "life_companion_settings")

data class AppSettingsState(
    val language: AppLanguage = AppLanguage.ENGLISH,
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val colorTheme: AppColorTheme = AppColorTheme.ROYAL_GOLD,
    val textScale: Float = 1.0f,
    val appLockEnabled: Boolean = false,
    val useBiometric: Boolean = false,
    val lockMethod: String = "PIN", // PIN or PASSWORD
    val inactivityTimeoutSeconds: Int = 60,
    val lockedModules: Set<String> = emptySet(),
    val notificationsEnabled: Boolean = true,
    val notificationSound: String = "Default",
    val hiddenDashboardWidgets: Set<String> = emptySet(),
    val rulerCalibrationFactor: Float = 1.0f,
    val clipboardPrivacyMask: Boolean = true,
    val cloudSyncEnabled: Boolean = false,
    val lastCloudSyncTime: Long = 0L,
    val hasConfiguredPin: Boolean = false,
    val hasConfiguredPassword: Boolean = false,
    val hasConfiguredRecovery: Boolean = false,
    val recoveryQuestion: String = "",
    val failedAttempts: Int = 0,
    val lockoutUntilMillis: Long = 0L,
    val bookmarkedEBooks: Set<String> = emptySet(),
    val pomodoroSessions: Int = 0
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language_code")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val COLOR_THEME = stringPreferencesKey("color_theme")
        val TEXT_SCALE = floatPreferencesKey("text_scale")

        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val USE_BIOMETRIC = booleanPreferencesKey("use_biometric")
        val LOCK_METHOD = stringPreferencesKey("lock_method")
        val INACTIVITY_TIMEOUT = intPreferencesKey("inactivity_timeout")
        val LOCKED_MODULES = stringSetPreferencesKey("locked_modules")

        // Secure PBKDF2 hashes & salts (NEVER plaintext)
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val PASSWORD_HASH = stringPreferencesKey("password_hash")
        val PASSWORD_SALT = stringPreferencesKey("password_salt")
        val RECOVERY_QUESTION = stringPreferencesKey("recovery_question")
        val RECOVERY_HASH = stringPreferencesKey("recovery_hash")
        val RECOVERY_SALT = stringPreferencesKey("recovery_salt")
        val FAILED_ATTEMPTS = intPreferencesKey("failed_attempts")
        val LOCKOUT_UNTIL = longPreferencesKey("lockout_until")

        // E2EE Sync Key wrapped with Android Keystore AES-GCM
        val WRAPPED_SYNC_PASSPHRASE = stringPreferencesKey("wrapped_sync_passphrase")
        val SYNC_SALT = stringPreferencesKey("sync_salt")
        val CLOUD_SYNC_ENABLED = booleanPreferencesKey("cloud_sync_enabled")
        val LAST_CLOUD_SYNC = longPreferencesKey("last_cloud_sync")

        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val NOTIFICATION_SOUND = stringPreferencesKey("notification_sound")
        val HIDDEN_WIDGETS = stringSetPreferencesKey("hidden_dashboard_widgets")
        val RULER_CALIBRATION = floatPreferencesKey("ruler_calibration")
        val CLIPBOARD_MASK = booleanPreferencesKey("clipboard_privacy_mask")
        val BOOKMARKED_EBOOKS = stringSetPreferencesKey("bookmarked_ebooks")
        val POMODORO_SESSIONS = intPreferencesKey("pomodoro_sessions")
    }

    val settingsFlow: Flow<AppSettingsState> = context.dataStore.data.map { prefs ->
        AppSettingsState(
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE] ?: "en"),
            themeMode = AppThemeMode.fromId(prefs[Keys.THEME_MODE] ?: "dark"),
            colorTheme = AppColorTheme.fromId(prefs[Keys.COLOR_THEME] ?: "gold"),
            textScale = prefs[Keys.TEXT_SCALE] ?: 1.0f,
            appLockEnabled = prefs[Keys.APP_LOCK_ENABLED] ?: false,
            useBiometric = prefs[Keys.USE_BIOMETRIC] ?: false,
            lockMethod = prefs[Keys.LOCK_METHOD] ?: "PIN",
            inactivityTimeoutSeconds = prefs[Keys.INACTIVITY_TIMEOUT] ?: 60,
            lockedModules = prefs[Keys.LOCKED_MODULES] ?: emptySet(),
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            notificationSound = prefs[Keys.NOTIFICATION_SOUND] ?: "Default",
            hiddenDashboardWidgets = prefs[Keys.HIDDEN_WIDGETS] ?: emptySet(),
            rulerCalibrationFactor = prefs[Keys.RULER_CALIBRATION] ?: 1.0f,
            clipboardPrivacyMask = prefs[Keys.CLIPBOARD_MASK] ?: true,
            cloudSyncEnabled = prefs[Keys.CLOUD_SYNC_ENABLED] ?: false,
            lastCloudSyncTime = prefs[Keys.LAST_CLOUD_SYNC] ?: 0L,
            hasConfiguredPin = !prefs[Keys.PIN_HASH].isNullOrBlank(),
            hasConfiguredPassword = !prefs[Keys.PASSWORD_HASH].isNullOrBlank(),
            hasConfiguredRecovery = !prefs[Keys.RECOVERY_HASH].isNullOrBlank(),
            recoveryQuestion = prefs[Keys.RECOVERY_QUESTION] ?: "",
            failedAttempts = prefs[Keys.FAILED_ATTEMPTS] ?: 0,
            lockoutUntilMillis = prefs[Keys.LOCKOUT_UNTIL] ?: 0L,
            bookmarkedEBooks = prefs[Keys.BOOKMARKED_EBOOKS] ?: emptySet(),
            pomodoroSessions = prefs[Keys.POMODORO_SESSIONS] ?: 0
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.id }
    }

    suspend fun setColorTheme(theme: AppColorTheme) {
        context.dataStore.edit { it[Keys.COLOR_THEME] = theme.id }
    }

    suspend fun setTextScale(scale: Float) {
        context.dataStore.edit { it[Keys.TEXT_SCALE] = scale.coerceIn(0.85f, 1.35f) }
    }

    suspend fun setPin(pin: String) {
        val salt = CryptoManager.generateSaltBase64()
        val hash = CryptoManager.hashSecret(pin, salt)
        context.dataStore.edit {
            it[Keys.PIN_SALT] = salt
            it[Keys.PIN_HASH] = hash
        }
    }

    suspend fun verifyPin(pin: String): Boolean {
        val prefs = context.dataStore.data.first()
        val salt = prefs[Keys.PIN_SALT] ?: return false
        val hash = prefs[Keys.PIN_HASH] ?: return false
        return CryptoManager.verifySecret(pin, salt, hash)
    }

    suspend fun setPassword(password: String) {
        val salt = CryptoManager.generateSaltBase64()
        val hash = CryptoManager.hashSecret(password, salt)
        context.dataStore.edit {
            it[Keys.PASSWORD_SALT] = salt
            it[Keys.PASSWORD_HASH] = hash
        }
    }

    suspend fun verifyPassword(password: String): Boolean {
        val prefs = context.dataStore.data.first()
        val salt = prefs[Keys.PASSWORD_SALT] ?: return false
        val hash = prefs[Keys.PASSWORD_HASH] ?: return false
        return CryptoManager.verifySecret(password, salt, hash)
    }

    suspend fun setRecovery(question: String, answer: String) {
        val salt = CryptoManager.generateSaltBase64()
        val hash = CryptoManager.hashSecret(answer.trim().lowercase(), salt)
        context.dataStore.edit {
            it[Keys.RECOVERY_QUESTION] = question.trim()
            it[Keys.RECOVERY_SALT] = salt
            it[Keys.RECOVERY_HASH] = hash
        }
    }

    suspend fun verifyRecovery(answer: String): Boolean {
        val prefs = context.dataStore.data.first()
        val salt = prefs[Keys.RECOVERY_SALT] ?: return false
        val hash = prefs[Keys.RECOVERY_HASH] ?: return false
        return CryptoManager.verifySecret(answer.trim().lowercase(), salt, hash)
    }

    suspend fun setAppLockEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.APP_LOCK_ENABLED] = enabled }
    }

    suspend fun setUseBiometric(enabled: Boolean) {
        context.dataStore.edit { it[Keys.USE_BIOMETRIC] = enabled }
    }

    suspend fun setLockMethod(method: String) {
        context.dataStore.edit { it[Keys.LOCK_METHOD] = method }
    }

    suspend fun setInactivityTimeout(seconds: Int) {
        context.dataStore.edit { it[Keys.INACTIVITY_TIMEOUT] = seconds }
    }

    suspend fun toggleModuleLock(moduleKey: String, locked: Boolean) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.LOCKED_MODULES]?.toMutableSet() ?: mutableSetOf()
            if (locked) current.add(moduleKey) else current.remove(moduleKey)
            prefs[Keys.LOCKED_MODULES] = current
        }
    }

    suspend fun recordFailedAttempt(): Long {
        var lockoutUntil = 0L
        context.dataStore.edit { prefs ->
            val attempts = (prefs[Keys.FAILED_ATTEMPTS] ?: 0) + 1
            prefs[Keys.FAILED_ATTEMPTS] = attempts
            if (attempts >= 5) {
                lockoutUntil = System.currentTimeMillis() + 30_000L
                prefs[Keys.LOCKOUT_UNTIL] = lockoutUntil
            }
        }
        return lockoutUntil
    }

    suspend fun resetFailedAttempts() {
        context.dataStore.edit {
            it[Keys.FAILED_ATTEMPTS] = 0
            it[Keys.LOCKOUT_UNTIL] = 0L
        }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setNotificationSound(sound: String) {
        context.dataStore.edit { it[Keys.NOTIFICATION_SOUND] = sound }
    }

    suspend fun toggleDashboardWidget(widgetKey: String, visible: Boolean) {
        context.dataStore.edit { prefs ->
            val hidden = prefs[Keys.HIDDEN_WIDGETS]?.toMutableSet() ?: mutableSetOf()
            if (visible) hidden.remove(widgetKey) else hidden.add(widgetKey)
            prefs[Keys.HIDDEN_WIDGETS] = hidden
        }
    }

    suspend fun setRulerCalibration(factor: Float) {
        context.dataStore.edit { it[Keys.RULER_CALIBRATION] = factor.coerceIn(0.5f, 2.0f) }
    }

    suspend fun setClipboardPrivacyMask(masked: Boolean) {
        context.dataStore.edit { it[Keys.CLIPBOARD_MASK] = masked }
    }

    suspend fun saveSyncCredentials(passphrase: String, saltBase64: String) {
        val wrapped = CryptoManager.encryptStringWithKeystore(passphrase)
        context.dataStore.edit {
            it[Keys.WRAPPED_SYNC_PASSPHRASE] = wrapped
            it[Keys.SYNC_SALT] = saltBase64
            it[Keys.CLOUD_SYNC_ENABLED] = true
        }
    }

    suspend fun getWrappedSyncPassphrase(): Pair<String, String>? {
        val prefs = context.dataStore.data.first()
        val wrapped = prefs[Keys.WRAPPED_SYNC_PASSPHRASE] ?: return null
        val salt = prefs[Keys.SYNC_SALT] ?: return null
        return try {
            CryptoManager.decryptStringWithKeystore(wrapped) to salt
        } catch (_: Exception) {
            null
        }
    }

    suspend fun clearSyncCredentials() {
        context.dataStore.edit {
            it.remove(Keys.WRAPPED_SYNC_PASSPHRASE)
            it.remove(Keys.SYNC_SALT)
            it[Keys.CLOUD_SYNC_ENABLED] = false
        }
    }

    suspend fun setLastCloudSyncTime(timeMillis: Long) {
        context.dataStore.edit { it[Keys.LAST_CLOUD_SYNC] = timeMillis }
    }

    suspend fun toggleEBookBookmark(ebookId: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.BOOKMARKED_EBOOKS]?.toMutableSet() ?: mutableSetOf()
            if (current.contains(ebookId)) current.remove(ebookId) else current.add(ebookId)
            prefs[Keys.BOOKMARKED_EBOOKS] = current
        }
    }

    suspend fun incrementPomodoroSessions() {
        context.dataStore.edit { prefs ->
            prefs[Keys.POMODORO_SESSIONS] = (prefs[Keys.POMODORO_SESSIONS] ?: 0) + 1
        }
    }
}
