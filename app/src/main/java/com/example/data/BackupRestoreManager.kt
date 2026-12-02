package com.example.data

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.example.security.CryptoManager
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class BackupSummary(
    val contactsCount: Int,
    val notesCount: Int,
    val tasksCount: Int,
    val remindersCount: Int,
    val financeCount: Int,
    val vaultFilesCount: Int
)

object BackupRestoreManager {

    suspend fun exportEncryptedBackup(
        context: Context,
        db: AppDatabase,
        destinationUri: Uri,
        passphrase: String
    ): Result<BackupSummary> {
        return try {
            require(passphrase.length >= 4) { "Backup passphrase must be at least 4 characters." }
            val profile = db.userProfileDao().getProfileOnce()
            val contacts = db.contactDao().getAllOnce()
            val groups = db.contactDao().getGroupsOnce()
            val notes = db.noteDao().getAllOnce()
            val tasks = db.taskDao().getAllOnce()
            val reminders = db.reminderDao().getAllOnce()
            val transactions = db.financeDao().getAllTransactionsOnce()
            val budgets = db.financeDao().getAllBudgetsOnce()
            val calcHistory = db.calcHistoryDao().getAllOnce()
            val vaultItems = db.vaultDao().getAllOnce()

            val rootJson = JSONObject().apply {
                put("app", "LIFE COMPANION - ANTONY DANIEL")
                put("version", 2)
                put("exportedAt", System.currentTimeMillis())
                profile?.let { p ->
                    put("profile", JSONObject().apply {
                        put("fullName", p.fullName)
                        put("email", p.email)
                        put("phone", p.phone)
                        put("bloodGroup", p.bloodGroup)
                        put("medicalInfo", p.medicalInfo)
                        put("emergencyInstructions", p.emergencyInstructions)
                        put("familyInfo", p.familyInfo)
                        put("address", p.address)
                        put("bio", p.bio)
                    })
                }
                put("groups", JSONArray().apply {
                    groups.forEach { g ->
                        put(JSONObject().apply {
                            put("id", g.id)
                            put("name", g.name)
                            put("colorHex", g.colorHex)
                        })
                    }
                })
                put("contacts", JSONArray().apply {
                    contacts.forEach { c ->
                        put(JSONObject().apply {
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
                        })
                    }
                })
                put("notes", JSONArray().apply {
                    notes.forEach { n ->
                        put(JSONObject().apply {
                            put("id", n.id)
                            put("title", n.title)
                            put("content", n.content)
                            put("category", n.category)
                            put("isEncrypted", n.isEncrypted)
                            put("isPinned", n.isPinned)
                            put("createdAt", n.createdAt)
                            put("updatedAt", n.updatedAt)
                        })
                    }
                })
                put("tasks", JSONArray().apply {
                    tasks.forEach { t ->
                        put(JSONObject().apply {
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
                        })
                    }
                })
                put("reminders", JSONArray().apply {
                    reminders.forEach { r ->
                        put(JSONObject().apply {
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
                        })
                    }
                })
                put("transactions", JSONArray().apply {
                    transactions.forEach { f ->
                        put(JSONObject().apply {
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
                        })
                    }
                })
                put("budgets", JSONArray().apply {
                    budgets.forEach { b ->
                        put(JSONObject().apply {
                            put("id", b.id)
                            put("name", b.name)
                            put("category", b.category)
                            put("limitAmount", b.limitAmount)
                            put("savedOrGoalAmount", b.savedOrGoalAmount)
                            put("isSavingsGoal", b.isSavingsGoal)
                            put("monthKey", b.monthKey)
                            put("updatedAt", b.updatedAt)
                        })
                    }
                })
                put("calcHistory", JSONArray().apply {
                    calcHistory.forEach { h ->
                        put(JSONObject().apply {
                            put("id", h.id)
                            put("expression", h.expression)
                            put("result", h.result)
                            put("createdAt", h.createdAt)
                        })
                    }
                })
            }

            val salt = CryptoManager.generateSaltBase64()
            val key = CryptoManager.deriveAesKeyFromPassphrase(passphrase, salt)
            val encrypted = CryptoManager.encryptForE2ee(rootJson.toString(), key, "LC_BACKUP_V2")

            val envelope = JSONObject().apply {
                put("format", "LC_ENCRYPTED_BACKUP_V2")
                put("salt", salt)
                put("iv", encrypted.ivBase64)
                put("checksum", encrypted.checksumSha256)
                put("payload", encrypted.ciphertextBase64)
            }

            val baos = ByteArrayOutputStream()
            ZipOutputStream(baos).use { zip ->
                zip.putNextEntry(ZipEntry("backup_data.enc"))
                zip.write(envelope.toString().toByteArray(Charsets.UTF_8))
                zip.closeEntry()

                // Export decrypted vault files re-encrypted under backup passphrase
                val vaultManifest = JSONArray()
                vaultItems.forEach { item ->
                    val file = java.io.File(item.encryptedFilePath)
                    if (file.exists()) {
                        val plainBytes = CryptoManager.decryptBytesWithKeystore(file.readBytes())
                        val b64Plain = android.util.Base64.encodeToString(plainBytes, android.util.Base64.NO_WRAP)
                        val encVault = CryptoManager.encryptForE2ee(b64Plain, key, item.id)
                        val entryName = "vault/${item.id}.enc"
                        zip.putNextEntry(ZipEntry(entryName))
                        zip.write(JSONObject().apply {
                            put("iv", encVault.ivBase64)
                            put("cipher", encVault.ciphertextBase64)
                            put("checksum", encVault.checksumSha256)
                        }.toString().toByteArray(Charsets.UTF_8))
                        zip.closeEntry()

                        vaultManifest.put(JSONObject().apply {
                            put("id", item.id)
                            put("vaultType", item.vaultType)
                            put("displayName", item.displayName)
                            put("folderName", item.folderName)
                            put("mimeType", item.mimeType)
                            put("originalSizeBytes", item.originalSizeBytes)
                            put("checksumSha256", item.checksumSha256)
                            put("createdAt", item.createdAt)
                            put("entryName", entryName)
                        })
                    }
                }
                zip.putNextEntry(ZipEntry("vault_manifest.json"))
                zip.write(vaultManifest.toString().toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }

            context.contentResolver.openOutputStream(destinationUri)?.use { out ->
                out.write(baos.toByteArray())
                out.flush()
            } ?: error("Cannot open destination URI for writing")

            Result.success(
                BackupSummary(
                    contactsCount = contacts.size,
                    notesCount = notes.size,
                    tasksCount = tasks.size,
                    remindersCount = reminders.size,
                    financeCount = transactions.size,
                    vaultFilesCount = vaultItems.size
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun importEncryptedBackup(
        context: Context,
        db: AppDatabase,
        sourceUri: Uri,
        passphrase: String
    ): Result<BackupSummary> {
        return try {
            var backupEnvelopeStr: String? = null
            var vaultManifestStr: String? = null
            val vaultEntries = mutableMapOf<String, String>()

            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                ZipInputStream(input).use { zip ->
                    var entry = zip.nextEntry
                    while (entry != null) {
                        val content = zip.readBytes().toString(Charsets.UTF_8)
                        when {
                            entry.name == "backup_data.enc" -> backupEnvelopeStr = content
                            entry.name == "vault_manifest.json" -> vaultManifestStr = content
                            entry.name.startsWith("vault/") -> vaultEntries[entry.name] = content
                        }
                        zip.closeEntry()
                        entry = zip.nextEntry
                    }
                }
            } ?: error("Unable to open backup file.")

            val envJson = JSONObject(backupEnvelopeStr ?: error("Invalid backup archive: missing backup_data.enc"))
            val salt = envJson.getString("salt")
            val iv = envJson.getString("iv")
            val checksum = envJson.getString("checksum")
            val payload = envJson.getString("payload")

            val key = CryptoManager.deriveAesKeyFromPassphrase(passphrase, salt)
            val decryptedJsonStr = CryptoManager.decryptForE2ee(
                ivBase64 = iv,
                ciphertextBase64 = payload,
                key = key,
                associatedData = "LC_BACKUP_V2",
                expectedChecksumSha256 = checksum
            )
            val root = JSONObject(decryptedJsonStr)

            var cCount = 0
            var nCount = 0
            var tCount = 0
            var rCount = 0
            var fCount = 0
            var vCount = 0

            db.withTransaction {
                root.optJSONObject("profile")?.let { p ->
                    db.userProfileDao().upsert(
                        UserProfileEntity(
                            id = 1,
                            fullName = p.optString("fullName", "Antony Daniel"),
                            email = p.optString("email", ""),
                            phone = p.optString("phone", ""),
                            bloodGroup = p.optString("bloodGroup", ""),
                            medicalInfo = p.optString("medicalInfo", ""),
                            emergencyInstructions = p.optString("emergencyInstructions", ""),
                            familyInfo = p.optString("familyInfo", ""),
                            address = p.optString("address", ""),
                            bio = p.optString("bio", "")
                        )
                    )
                }

                root.optJSONArray("groups")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        db.contactDao().upsertGroup(
                            ContactGroupEntity(
                                id = o.getString("id"),
                                name = o.getString("name"),
                                colorHex = o.optString("colorHex", "#D4AF37")
                            )
                        )
                    }
                }

                root.optJSONArray("contacts")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        db.contactDao().upsertContact(
                            ContactEntity(
                                id = o.getString("id"),
                                name = o.getString("name"),
                                phone = o.getString("phone"),
                                email = o.optString("email", ""),
                                groupName = o.optString("groupName", "General"),
                                notes = o.optString("notes", ""),
                                isFavorite = o.optBoolean("isFavorite", false),
                                isEmergency = o.optBoolean("isEmergency", false),
                                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                                updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                            )
                        )
                        cCount++
                    }
                }

                root.optJSONArray("notes")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        db.noteDao().upsert(
                            NoteEntity(
                                id = o.getString("id"),
                                title = o.getString("title"),
                                content = o.getString("content"),
                                category = o.optString("category", "NOTE"),
                                isEncrypted = o.optBoolean("isEncrypted", false),
                                isPinned = o.optBoolean("isPinned", false),
                                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                                updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                            )
                        )
                        nCount++
                    }
                }

                root.optJSONArray("tasks")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        val comp = o.optLong("completedAt", -1L)
                        db.taskDao().upsert(
                            TaskEntity(
                                id = o.getString("id"),
                                title = o.getString("title"),
                                description = o.optString("description", ""),
                                category = o.optString("category", "TODO"),
                                priority = o.optInt("priority", 1),
                                isCompleted = o.optBoolean("isCompleted", false),
                                isRecurring = o.optBoolean("isRecurring", false),
                                recurrenceRule = o.optString("recurrenceRule", ""),
                                streakCount = o.optInt("streakCount", 0),
                                targetProgress = o.optInt("targetProgress", 100),
                                currentProgress = o.optInt("currentProgress", 0),
                                dueAt = o.optLong("dueAt", System.currentTimeMillis()),
                                completedAt = if (comp > 0) comp else null,
                                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                                updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                            )
                        )
                        tCount++
                    }
                }

                root.optJSONArray("reminders")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        db.reminderDao().upsert(
                            ReminderEntity(
                                id = o.getString("id"),
                                title = o.getString("title"),
                                notes = o.optString("notes", ""),
                                category = o.optString("category", "CUSTOM"),
                                triggerAtMillis = o.getLong("triggerAtMillis"),
                                isRecurring = o.optBoolean("isRecurring", false),
                                repeatIntervalDays = o.optInt("repeatIntervalDays", 0),
                                soundName = o.optString("soundName", "Default"),
                                isEnabled = o.optBoolean("isEnabled", true),
                                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                                updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                            )
                        )
                        rCount++
                    }
                }

                root.optJSONArray("transactions")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        db.financeDao().upsertTransaction(
                            FinanceTransactionEntity(
                                id = o.getString("id"),
                                title = o.getString("title"),
                                amount = o.getDouble("amount"),
                                type = o.getString("type"),
                                accountMode = o.optString("accountMode", "Cash"),
                                category = o.optString("category", "General"),
                                counterparty = o.optString("counterparty", ""),
                                notes = o.optString("notes", ""),
                                isSettled = o.optBoolean("isSettled", false),
                                timestamp = o.optLong("timestamp", System.currentTimeMillis()),
                                updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                            )
                        )
                        fCount++
                    }
                }

                root.optJSONArray("budgets")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        db.financeDao().upsertBudget(
                            BudgetEntity(
                                id = o.getString("id"),
                                name = o.getString("name"),
                                category = o.optString("category", "Monthly"),
                                limitAmount = o.getDouble("limitAmount"),
                                savedOrGoalAmount = o.optDouble("savedOrGoalAmount", 0.0),
                                isSavingsGoal = o.optBoolean("isSavingsGoal", false),
                                monthKey = o.optString("monthKey", ""),
                                updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                            )
                        )
                    }
                }

                root.optJSONArray("calcHistory")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        db.calcHistoryDao().insert(
                            CalcHistoryEntity(
                                id = o.getString("id"),
                                expression = o.getString("expression"),
                                result = o.getString("result"),
                                createdAt = o.optLong("createdAt", System.currentTimeMillis())
                            )
                        )
                    }
                }

                if (vaultManifestStr != null) {
                    val vArr = JSONArray(vaultManifestStr)
                    for (i in 0 until vArr.length()) {
                        val vo = vArr.getJSONObject(i)
                        val entryName = vo.getString("entryName")
                        val encVaultStr = vaultEntries[entryName] ?: continue
                        val encVaultObj = JSONObject(encVaultStr)
                        val vId = vo.getString("id")
                        val vType = vo.getString("vaultType")
                        val b64Plain = CryptoManager.decryptForE2ee(
                            ivBase64 = encVaultObj.getString("iv"),
                            ciphertextBase64 = encVaultObj.getString("cipher"),
                            key = key,
                            associatedData = vId,
                            expectedChecksumSha256 = encVaultObj.getString("checksum")
                        )
                        val plainBytes = android.util.Base64.decode(b64Plain, android.util.Base64.NO_WRAP)
                        val destDir = CryptoManager.getVaultDir(context, vType)
                        val destFile = java.io.File(destDir, "$vId.enc")
                        destFile.writeBytes(CryptoManager.encryptBytesWithKeystore(plainBytes))

                        db.vaultDao().upsert(
                            VaultItemEntity(
                                id = vId,
                                vaultType = vType,
                                displayName = vo.getString("displayName"),
                                encryptedFilePath = destFile.absolutePath,
                                folderName = vo.optString("folderName", "General"),
                                mimeType = vo.optString("mimeType", "application/octet-stream"),
                                originalSizeBytes = vo.optLong("originalSizeBytes", plainBytes.size.toLong()),
                                checksumSha256 = vo.optString("checksumSha256", ""),
                                createdAt = vo.optLong("createdAt", System.currentTimeMillis())
                            )
                        )
                        vCount++
                    }
                }
            }

            Result.success(BackupSummary(cCount, nCount, tCount, rCount, fCount, vCount))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
