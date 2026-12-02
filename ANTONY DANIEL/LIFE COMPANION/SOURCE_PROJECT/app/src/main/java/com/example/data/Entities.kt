package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: Int = 1,
    val fullName: String = "Antony Daniel",
    val email: String = "",
    val phone: String = "",
    val bloodGroup: String = "",
    val medicalInfo: String = "",
    val emergencyInstructions: String = "",
    val familyInfo: String = "",
    val address: String = "",
    val bio: String = "Faithful Life in Christ Ministries",
    val photoUri: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "contact_groups")
data class ContactGroupEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val colorHex: String = "#D4AF37",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "contacts")
data class ContactEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val phone: String,
    val email: String = "",
    val groupName: String = "General",
    val notes: String = "",
    val isFavorite: Boolean = false,
    val isEmergency: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val content: String,
    val category: String = "NOTE", // NOTE, DIARY, SECURE_TEXT, VOICE_NOTE
    val audioFilePath: String = "",
    val isEncrypted: Boolean = false,
    val isPinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val description: String = "",
    val category: String = "TODO", // TODO, DAILY, WEEKLY, MONTHLY, SHOPPING, GROCERY, HABIT, GOAL
    val priority: Int = 1, // 0=Low, 1=Normal, 2=High
    val isCompleted: Boolean = false,
    val isRecurring: Boolean = false,
    val recurrenceRule: String = "",
    val streakCount: Int = 0,
    val targetProgress: Int = 100,
    val currentProgress: Int = 0,
    val dueAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val notes: String = "",
    val category: String = "CUSTOM", // BIRTHDAY, ANNIVERSARY, MEDICATION, EVENT, CUSTOM, ALARM
    val triggerAtMillis: Long,
    val isRecurring: Boolean = false,
    val repeatIntervalDays: Int = 0,
    val soundName: String = "Default",
    val isEnabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "finance_transactions")
data class FinanceTransactionEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val amount: Double,
    val type: String, // INCOME, EXPENSE, CREDIT, DEBIT, LENDING, BORROWING, DEBT
    val accountMode: String = "Cash", // Cash, Bank, UPI, Card
    val category: String = "General",
    val counterparty: String = "",
    val notes: String = "",
    val isSettled: Boolean = false,
    val timestamp: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "budgets")
data class BudgetEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val category: String = "Monthly",
    val limitAmount: Double,
    val savedOrGoalAmount: Double = 0.0,
    val isSavingsGoal: Boolean = false,
    val monthKey: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "app_files")
data class AppFileEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val path: String,
    val folderPath: String = "root",
    val isFolder: Boolean = false,
    val mimeType: String = "*/*",
    val sizeBytes: Long = 0L,
    val isFavorite: Boolean = false,
    val isPrivate: Boolean = false,
    val lastOpenedAt: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "vault_items")
data class VaultItemEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val vaultType: String, // FILE, VIDEO, DOCUMENT, AUDIO, IMAGE
    val displayName: String,
    val encryptedFilePath: String,
    val folderName: String = "General",
    val mimeType: String = "application/octet-stream",
    val originalSizeBytes: Long = 0L,
    val checksumSha256: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "calc_history")
data class CalcHistoryEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val expression: String,
    val result: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "favorite_tools")
data class FavoriteToolEntity(
    @PrimaryKey val toolId: Int,
    val pinnedOrder: Int = 0,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "activity_logs")
data class ActivityLogEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val category: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "notification_logs")
data class NotificationLogEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val body: String,
    val isRead: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "ebooks")
data class EBookEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val author: String = "Antony Daniel",
    val category: String = "Spiritual",
    val description: String = "",
    val visibility: String = "PRIVATE", // "PRIVATE" or "PUBLIC"
    val mimeType: String = "text/plain", // "application/pdf", "text/plain", "application/epub+zip"
    val localFilePath: String = "",
    val textContent: String = "",
    val fileSizeBytes: Long = 0L,
    val isSyncedToCloud: Boolean = false,
    val ownerUid: String = "",
    val ownerName: String = "Antony Daniel",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

