package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface UserProfileDao {
    @Query("SELECT * FROM user_profile WHERE id = 1")
    fun observeProfile(): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profile WHERE id = 1")
    suspend fun getProfileOnce(): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: UserProfileEntity)
}

@Dao
interface ContactDao {
    @Query("SELECT * FROM contacts ORDER BY isFavorite DESC, name ASC")
    fun observeContacts(): Flow<List<ContactEntity>>

    @Query("SELECT * FROM contacts")
    suspend fun getAllOnce(): List<ContactEntity>

    @Query("SELECT * FROM contact_groups ORDER BY name ASC")
    fun observeGroups(): Flow<List<ContactGroupEntity>>

    @Query("SELECT * FROM contact_groups")
    suspend fun getGroupsOnce(): List<ContactGroupEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertContact(contact: ContactEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGroup(group: ContactGroupEntity)

    @Query("DELETE FROM contacts WHERE id = :id")
    suspend fun deleteContact(id: String)

    @Query("DELETE FROM contact_groups WHERE id = :id")
    suspend fun deleteGroup(id: String)
}

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes ORDER BY isPinned DESC, updatedAt DESC")
    fun observeNotes(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes")
    suspend fun getAllOnce(): List<NoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(note: NoteEntity)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun delete(id: String)
}

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY isCompleted ASC, priority DESC, dueAt ASC")
    fun observeTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks")
    suspend fun getAllOnce(): List<TaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(task: TaskEntity)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun delete(id: String)
}

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders ORDER BY triggerAtMillis ASC")
    fun observeReminders(): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminders")
    suspend fun getAllOnce(): List<ReminderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(reminder: ReminderEntity)

    @Query("DELETE FROM reminders WHERE id = :id")
    suspend fun delete(id: String)
}

@Dao
interface FinanceDao {
    @Query("SELECT * FROM finance_transactions ORDER BY timestamp DESC")
    fun observeTransactions(): Flow<List<FinanceTransactionEntity>>

    @Query("SELECT * FROM finance_transactions")
    suspend fun getAllTransactionsOnce(): List<FinanceTransactionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTransaction(tx: FinanceTransactionEntity)

    @Query("DELETE FROM finance_transactions WHERE id = :id")
    suspend fun deleteTransaction(id: String)

    @Query("SELECT * FROM budgets ORDER BY updatedAt DESC")
    fun observeBudgets(): Flow<List<BudgetEntity>>

    @Query("SELECT * FROM budgets")
    suspend fun getAllBudgetsOnce(): List<BudgetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBudget(budget: BudgetEntity)

    @Query("DELETE FROM budgets WHERE id = :id")
    suspend fun deleteBudget(id: String)
}

@Dao
interface AppFileDao {
    @Query("SELECT * FROM app_files ORDER BY isFolder DESC, name ASC")
    fun observeFiles(): Flow<List<AppFileEntity>>

    @Query("SELECT * FROM app_files")
    suspend fun getAllOnce(): List<AppFileEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(file: AppFileEntity)

    @Query("DELETE FROM app_files WHERE id = :id")
    suspend fun delete(id: String)
}

@Dao
interface VaultDao {
    @Query("SELECT * FROM vault_items WHERE vaultType = :vaultType ORDER BY createdAt DESC")
    fun observeVaultItems(vaultType: String): Flow<List<VaultItemEntity>>

    @Query("SELECT * FROM vault_items ORDER BY createdAt DESC")
    fun observeAllVaultItems(): Flow<List<VaultItemEntity>>

    @Query("SELECT * FROM vault_items")
    suspend fun getAllOnce(): List<VaultItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: VaultItemEntity)

    @Query("DELETE FROM vault_items WHERE id = :id")
    suspend fun delete(id: String)
}

@Dao
interface CalcHistoryDao {
    @Query("SELECT * FROM calc_history ORDER BY createdAt DESC LIMIT 100")
    fun observeHistory(): Flow<List<CalcHistoryEntity>>

    @Query("SELECT * FROM calc_history ORDER BY createdAt DESC")
    suspend fun getAllOnce(): List<CalcHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: CalcHistoryEntity)

    @Query("DELETE FROM calc_history")
    suspend fun clearAll()
}

@Dao
interface UtilityDao {
    @Query("SELECT * FROM favorite_tools ORDER BY pinnedOrder ASC")
    fun observeFavoriteTools(): Flow<List<FavoriteToolEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun pinTool(fav: FavoriteToolEntity)

    @Query("DELETE FROM favorite_tools WHERE toolId = :toolId")
    suspend fun unpinTool(toolId: Int)

    @Query("SELECT * FROM activity_logs ORDER BY timestamp DESC LIMIT 50")
    fun observeActivities(): Flow<List<ActivityLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun logActivity(activity: ActivityLogEntity)

    @Query("SELECT * FROM notification_logs ORDER BY timestamp DESC LIMIT 50")
    fun observeNotifications(): Flow<List<NotificationLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: NotificationLogEntity)

    @Query("UPDATE notification_logs SET isRead = 1")
    suspend fun markAllNotificationsRead()
}

@Dao
interface EBookDao {
    @Query("SELECT * FROM ebooks ORDER BY updatedAt DESC")
    fun observeEBooks(): Flow<List<EBookEntity>>

    @Query("SELECT * FROM ebooks")
    suspend fun getAllOnce(): List<EBookEntity>

    @Query("SELECT * FROM ebooks WHERE id = :id")
    suspend fun getById(id: String): EBookEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(ebook: EBookEntity)

    @Query("DELETE FROM ebooks WHERE id = :id")
    suspend fun delete(id: String)
}

