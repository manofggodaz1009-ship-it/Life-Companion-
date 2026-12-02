package com.example.cloud

import android.content.Context
import androidx.room.withTransaction
import com.example.R
import com.example.data.AppDatabase
import com.example.data.AppFileEntity
import com.example.data.BudgetEntity
import com.example.data.CalcHistoryEntity
import com.example.data.ContactEntity
import com.example.data.FinanceTransactionEntity
import com.example.data.NoteEntity
import com.example.data.ReminderEntity
import com.example.data.SettingsDataStore
import com.example.data.TaskEntity
import com.example.data.UserProfileEntity
import com.example.data.VaultItemEntity
import com.example.security.CryptoManager
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONObject
import javax.crypto.SecretKey

data class CloudSyncReport(
    val uploadedCount: Int,
    val downloadedCount: Int,
    val timestampMillis: Long
)

class CloudSyncRepository(
    private val db: FirebaseFirestore,
    private val localDb: AppDatabase,
    private val settingsStore: SettingsDataStore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(
        context: Context,
        localDb: AppDatabase,
        settingsStore: SettingsDataStore
    ) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        localDb,
        settingsStore
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Cloud Sync.")
    }

    fun observeSyncAccount(userId: String): Flow<UserSyncAccount?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed." }
        val docRef = db.collection("users").document(userId)
        emitAllCompat(
            docRef.snapshots().map { snap ->
                if (snap.exists()) {
                    snap.toObject(UserSyncAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else {
                    null
                }
            }.catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val ex = firestoreError ?: (error as? Exception)
                if (ex != null && auth.currentUser?.uid == uid) {
                    handleFirestoreError(ex, OperationType.GET, docRef.path)
                }
                throw error
            }
        )
    }

    fun observeEncryptedRecordCount(userId: String): Flow<Int> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed." }
        val colRef = db.collection("users").document(userId).collection("encrypted_records")
        emitAllCompat(
            colRef.snapshots().map { snapshot ->
                snapshot.size()
            }.catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val ex = firestoreError ?: (error as? Exception)
                if (ex != null && auth.currentUser?.uid == uid) {
                    handleFirestoreError(ex, OperationType.LIST, colRef.path)
                }
                throw error
            }
        )
    }

    private suspend fun <T> kotlinx.coroutines.flow.FlowCollector<T>.emitAllCompat(flow: Flow<T>) {
        flow.collect { emit(it) }
    }

    suspend fun initializeOrUnlockE2ee(
        userId: String,
        displayName: String,
        passphrase: String
    ): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed." }
            require(passphrase.length >= 6) { "Sync passphrase must be at least 6 characters." }
            val safeName = displayName.ifBlank { "Antony Daniel" }.take(120)

            val docRef = db.collection("users").document(uid)
            val existingSnap = docRef.get().await()

            if (existingSnap.exists()) {
                val account = existingSnap.toObject(
                    UserSyncAccount::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: error("Invalid cloud sync header")
                val derivedKey = CryptoManager.deriveAesKeyFromPassphrase(passphrase, account.keySaltBase64)
                val valid = CryptoManager.verifySyncKey(
                    derivedKey,
                    account.keyVerifierIvBase64,
                    account.keyVerifierCipherBase64
                )
                require(valid) { "Incorrect E2EE Sync Passphrase for this cloud account." }
                settingsStore.saveSyncCredentials(passphrase, account.keySaltBase64)
            } else {
                val salt = CryptoManager.generateSaltBase64()
                val key = CryptoManager.deriveAesKeyFromPassphrase(passphrase, salt)
                val (verifierIv, verifierCipher) = CryptoManager.createSyncKeyVerifier(key)

                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "syncEnabled" to true,
                    "keySaltBase64" to salt,
                    "keyVerifierCipherBase64" to verifierCipher,
                    "keyVerifierIvBase64" to verifierIv,
                    "lastSyncSummary" to "Initialized E2EE Vault",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                settingsStore.saveSyncCredentials(passphrase, salt)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncAllEncrypted(userId: String): Result<CloudSyncReport> {
        val basePath = "users/$userId/encrypted_records"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed." }
            val (passphrase, salt) = settingsStore.getWrappedSyncPassphrase()
                ?: error("Please configure or unlock your E2EE Sync Passphrase first.")
            val syncKey = CryptoManager.deriveAesKeyFromPassphrase(passphrase, salt)

            // Verify key against header
            val headerRef = db.collection("users").document(uid)
            val headerSnap = headerRef.get().await()
            if (!headerSnap.exists()) {
                error("Cloud sync header missing. Re-initialize E2EE passphrase.")
            }
            val header = headerSnap.toObject(
                UserSyncAccount::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: error("Invalid cloud sync header")
            require(
                CryptoManager.verifySyncKey(
                    syncKey,
                    header.keyVerifierIvBase64,
                    header.keyVerifierCipherBase64
                )
            ) { "Local sync key does not match cloud E2EE verifier." }

            val colRef = headerRef.collection("encrypted_records")
            val remoteSnapshot = colRef.get().await()
            val remoteMap = remoteSnapshot.documents.associate { doc ->
                doc.id to doc.toObject(
                    EncryptedSyncRecord::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }

            // 1. Collect all local records to encrypt & push
            val localPayloads = collectLocalRecordsForSync()
            var uploaded = 0

            for ((docId, item) in localPayloads) {
                val (type, updatedAtMillis, jsonString) = item
                val remote = remoteMap[docId]
                if (remote == null || updatedAtMillis > remote.clientUpdatedAtMillis) {
                    val encrypted = CryptoManager.encryptForE2ee(
                        plaintext = jsonString,
                        key = syncKey,
                        associatedData = "$uid:${type.wireName}:$docId"
                    )
                    if (encrypted.ciphertextBase64.length > 740_000) continue
                    val docRef = colRef.document(docId)
                    if (remote == null) {
                        val createMap = mapOf(
                            "userId" to uid,
                            "recordType" to type.wireName,
                            "ivBase64" to encrypted.ivBase64,
                            "ciphertextBase64" to encrypted.ciphertextBase64,
                            "checksumSha256" to encrypted.checksumSha256,
                            "clientUpdatedAtMillis" to updatedAtMillis,
                            "deletedFlag" to false,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                        docRef.set(createMap).await()
                    } else {
                        val updateMap = mapOf(
                            "ivBase64" to encrypted.ivBase64,
                            "ciphertextBase64" to encrypted.ciphertextBase64,
                            "checksumSha256" to encrypted.checksumSha256,
                            "clientUpdatedAtMillis" to updatedAtMillis,
                            "deletedFlag" to false,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                        docRef.update(updateMap).await()
                    }
                    uploaded++
                }
            }

            // 2. Pull & decrypt newer remote records into Room inside a transaction
            var downloaded = 0
            localDb.withTransaction {
                for ((docId, remote) in remoteMap) {
                    if (remote == null || remote.deletedFlag) continue
                    val localMeta = localPayloads[docId]
                    if (localMeta == null || remote.clientUpdatedAtMillis > localMeta.second) {
                        val recordType = SyncRecordType.safeFrom(remote.recordType)
                        val jsonStr = CryptoManager.decryptForE2ee(
                            ivBase64 = remote.ivBase64,
                            ciphertextBase64 = remote.ciphertextBase64,
                            key = syncKey,
                            associatedData = "$uid:${recordType.wireName}:$docId",
                            expectedChecksumSha256 = remote.checksumSha256
                        )
                        applyDecryptedRecordToLocalDb(recordType, jsonStr)
                        downloaded++
                    }
                }
            }

            val now = System.currentTimeMillis()
            settingsStore.setLastCloudSyncTime(now)
            headerRef.update(
                mapOf(
                    "lastSyncSummary" to "Up: $uploaded | Down: $downloaded (AES-256-GCM)",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(CloudSyncReport(uploaded, downloaded, now))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, basePath)
            Result.failure(e)
        }
    }

    private fun sanitizeDocId(raw: String): String {
        return raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
    }

    private suspend fun collectLocalRecordsForSync(): Map<String, Triple<SyncRecordType, Long, String>> {
        val result = mutableMapOf<String, Triple<SyncRecordType, Long, String>>()

        localDb.userProfileDao().getProfileOnce()?.let { p ->
            val json = JSONObject().apply {
                put("id", p.id)
                put("fullName", p.fullName)
                put("email", p.email)
                put("phone", p.phone)
                put("bloodGroup", p.bloodGroup)
                put("medicalInfo", p.medicalInfo)
                put("emergencyInstructions", p.emergencyInstructions)
                put("familyInfo", p.familyInfo)
                put("address", p.address)
                put("bio", p.bio)
                put("updatedAt", p.updatedAt)
            }.toString()
            result["PROFILE_1"] = Triple(SyncRecordType.PROFILE, p.updatedAt, json)
        }

        localDb.contactDao().getAllOnce().forEach { c ->
            val docId = sanitizeDocId("CONTACT_${c.id}")
            val json = JSONObject().apply {
                put("id", c.id)
                put("name", c.name)
                put("phone", c.phone)
                put("email", c.email)
                put("groupName", c.groupName)
                put("notes", c.notes)
                put("isFavorite", c.isFavorite)
                put("isEmergency", c.isEmergency)
                put("createdAt", c.createdAt)
                put("updatedAt", c.updatedAt)
            }.toString()
            result[docId] = Triple(SyncRecordType.CONTACT, c.updatedAt, json)
        }

        localDb.noteDao().getAllOnce().forEach { n ->
            val docId = sanitizeDocId("NOTE_${n.id}")
            val json = JSONObject().apply {
                put("id", n.id)
                put("title", n.title)
                put("content", n.content)
                put("category", n.category)
                put("isEncrypted", n.isEncrypted)
                put("isPinned", n.isPinned)
                put("createdAt", n.createdAt)
                put("updatedAt", n.updatedAt)
            }.toString()
            result[docId] = Triple(SyncRecordType.NOTE, n.updatedAt, json)
        }

        localDb.taskDao().getAllOnce().forEach { t ->
            val docId = sanitizeDocId("TASK_${t.id}")
            val json = JSONObject().apply {
                put("id", t.id)
                put("title", t.title)
                put("description", t.description)
                put("category", t.category)
                put("priority", t.priority)
                put("isCompleted", t.isCompleted)
                put("isRecurring", t.isRecurring)
                put("recurrenceRule", t.recurrenceRule)
                put("streakCount", t.streakCount)
                put("targetProgress", t.targetProgress)
                put("currentProgress", t.currentProgress)
                put("dueAt", t.dueAt)
                put("completedAt", t.completedAt ?: -1L)
                put("createdAt", t.createdAt)
                put("updatedAt", t.updatedAt)
            }.toString()
            result[docId] = Triple(SyncRecordType.TASK, t.updatedAt, json)
        }

        localDb.reminderDao().getAllOnce().forEach { r ->
            val docId = sanitizeDocId("REMINDER_${r.id}")
            val json = JSONObject().apply {
                put("id", r.id)
                put("title", r.title)
                put("notes", r.notes)
                put("category", r.category)
                put("triggerAtMillis", r.triggerAtMillis)
                put("isRecurring", r.isRecurring)
                put("repeatIntervalDays", r.repeatIntervalDays)
                put("soundName", r.soundName)
                put("isEnabled", r.isEnabled)
                put("createdAt", r.createdAt)
                put("updatedAt", r.updatedAt)
            }.toString()
            result[docId] = Triple(SyncRecordType.REMINDER, r.updatedAt, json)
        }

        localDb.financeDao().getAllTransactionsOnce().forEach { f ->
            val docId = sanitizeDocId("FINANCE_${f.id}")
            val json = JSONObject().apply {
                put("id", f.id)
                put("title", f.title)
                put("amount", f.amount)
                put("type", f.type)
                put("accountMode", f.accountMode)
                put("category", f.category)
                put("counterparty", f.counterparty)
                put("notes", f.notes)
                put("isSettled", f.isSettled)
                put("timestamp", f.timestamp)
                put("updatedAt", f.updatedAt)
            }.toString()
            result[docId] = Triple(SyncRecordType.FINANCE, f.updatedAt, json)
        }

        localDb.financeDao().getAllBudgetsOnce().forEach { b ->
            val docId = sanitizeDocId("BUDGET_${b.id}")
            val json = JSONObject().apply {
                put("id", b.id)
                put("name", b.name)
                put("category", b.category)
                put("limitAmount", b.limitAmount)
                put("savedOrGoalAmount", b.savedOrGoalAmount)
                put("isSavingsGoal", b.isSavingsGoal)
                put("monthKey", b.monthKey)
                put("updatedAt", b.updatedAt)
            }.toString()
            result[docId] = Triple(SyncRecordType.BUDGET, b.updatedAt, json)
        }

        localDb.vaultDao().getAllOnce().forEach { v ->
            val docId = sanitizeDocId("VAULT_${v.id}")
            val json = JSONObject().apply {
                put("id", v.id)
                put("vaultType", v.vaultType)
                put("displayName", v.displayName)
                put("folderName", v.folderName)
                put("mimeType", v.mimeType)
                put("originalSizeBytes", v.originalSizeBytes)
                put("checksumSha256", v.checksumSha256)
                put("createdAt", v.createdAt)
                put("updatedAt", v.updatedAt)
            }.toString()
            result[docId] = Triple(SyncRecordType.VAULT_META, v.updatedAt, json)
        }

        localDb.calcHistoryDao().getAllOnce().take(30).forEach { h ->
            val docId = sanitizeDocId("CALC_${h.id}")
            val json = JSONObject().apply {
                put("id", h.id)
                put("expression", h.expression)
                put("result", h.result)
                put("createdAt", h.createdAt)
            }.toString()
            result[docId] = Triple(SyncRecordType.CALC_HISTORY, h.createdAt, json)
        }

        return result
    }

    private suspend fun applyDecryptedRecordToLocalDb(type: SyncRecordType, jsonStr: String) {
        val obj = JSONObject(jsonStr)
        when (type) {
            SyncRecordType.PROFILE -> {
                localDb.userProfileDao().upsert(
                    UserProfileEntity(
                        id = 1,
                        fullName = obj.optString("fullName", "Antony Daniel"),
                        email = obj.optString("email", ""),
                        phone = obj.optString("phone", ""),
                        bloodGroup = obj.optString("bloodGroup", ""),
                        medicalInfo = obj.optString("medicalInfo", ""),
                        emergencyInstructions = obj.optString("emergencyInstructions", ""),
                        familyInfo = obj.optString("familyInfo", ""),
                        address = obj.optString("address", ""),
                        bio = obj.optString("bio", ""),
                        updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
            }
            SyncRecordType.CONTACT -> {
                localDb.contactDao().upsertContact(
                    ContactEntity(
                        id = obj.getString("id"),
                        name = obj.getString("name"),
                        phone = obj.getString("phone"),
                        email = obj.optString("email", ""),
                        groupName = obj.optString("groupName", "General"),
                        notes = obj.optString("notes", ""),
                        isFavorite = obj.optBoolean("isFavorite", false),
                        isEmergency = obj.optBoolean("isEmergency", false),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                        updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
            }
            SyncRecordType.NOTE -> {
                localDb.noteDao().upsert(
                    NoteEntity(
                        id = obj.getString("id"),
                        title = obj.getString("title"),
                        content = obj.getString("content"),
                        category = obj.optString("category", "NOTE"),
                        isEncrypted = obj.optBoolean("isEncrypted", false),
                        isPinned = obj.optBoolean("isPinned", false),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                        updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
            }
            SyncRecordType.TASK -> {
                val compAt = obj.optLong("completedAt", -1L)
                localDb.taskDao().upsert(
                    TaskEntity(
                        id = obj.getString("id"),
                        title = obj.getString("title"),
                        description = obj.optString("description", ""),
                        category = obj.optString("category", "TODO"),
                        priority = obj.optInt("priority", 1),
                        isCompleted = obj.optBoolean("isCompleted", false),
                        isRecurring = obj.optBoolean("isRecurring", false),
                        recurrenceRule = obj.optString("recurrenceRule", ""),
                        streakCount = obj.optInt("streakCount", 0),
                        targetProgress = obj.optInt("targetProgress", 100),
                        currentProgress = obj.optInt("currentProgress", 0),
                        dueAt = obj.optLong("dueAt", System.currentTimeMillis()),
                        completedAt = if (compAt > 0) compAt else null,
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                        updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
            }
            SyncRecordType.REMINDER -> {
                localDb.reminderDao().upsert(
                    ReminderEntity(
                        id = obj.getString("id"),
                        title = obj.getString("title"),
                        notes = obj.optString("notes", ""),
                        category = obj.optString("category", "CUSTOM"),
                        triggerAtMillis = obj.getLong("triggerAtMillis"),
                        isRecurring = obj.optBoolean("isRecurring", false),
                        repeatIntervalDays = obj.optInt("repeatIntervalDays", 0),
                        soundName = obj.optString("soundName", "Default"),
                        isEnabled = obj.optBoolean("isEnabled", true),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                        updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
            }
            SyncRecordType.FINANCE -> {
                localDb.financeDao().upsertTransaction(
                    FinanceTransactionEntity(
                        id = obj.getString("id"),
                        title = obj.getString("title"),
                        amount = obj.getDouble("amount"),
                        type = obj.getString("type"),
                        accountMode = obj.optString("accountMode", "Cash"),
                        category = obj.optString("category", "General"),
                        counterparty = obj.optString("counterparty", ""),
                        notes = obj.optString("notes", ""),
                        isSettled = obj.optBoolean("isSettled", false),
                        timestamp = obj.optLong("timestamp", System.currentTimeMillis()),
                        updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
            }
            SyncRecordType.BUDGET -> {
                localDb.financeDao().upsertBudget(
                    BudgetEntity(
                        id = obj.getString("id"),
                        name = obj.getString("name"),
                        category = obj.optString("category", "Monthly"),
                        limitAmount = obj.getDouble("limitAmount"),
                        savedOrGoalAmount = obj.optDouble("savedOrGoalAmount", 0.0),
                        isSavingsGoal = obj.optBoolean("isSavingsGoal", false),
                        monthKey = obj.optString("monthKey", ""),
                        updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
            }
            SyncRecordType.CALC_HISTORY -> {
                localDb.calcHistoryDao().insert(
                    CalcHistoryEntity(
                        id = obj.getString("id"),
                        expression = obj.getString("expression"),
                        result = obj.getString("result"),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
            SyncRecordType.FILE_META, SyncRecordType.VAULT_META -> {
                // Metadata only; binary vault files remain local-only encrypted with Android Keystore
            }
        }
    }
}
