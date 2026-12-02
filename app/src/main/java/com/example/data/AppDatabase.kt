package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        UserProfileEntity::class,
        ContactGroupEntity::class,
        ContactEntity::class,
        NoteEntity::class,
        TaskEntity::class,
        ReminderEntity::class,
        FinanceTransactionEntity::class,
        BudgetEntity::class,
        AppFileEntity::class,
        VaultItemEntity::class,
        CalcHistoryEntity::class,
        FavoriteToolEntity::class,
        ActivityLogEntity::class,
        NotificationLogEntity::class,
        EBookEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userProfileDao(): UserProfileDao
    abstract fun contactDao(): ContactDao
    abstract fun noteDao(): NoteDao
    abstract fun taskDao(): TaskDao
    abstract fun reminderDao(): ReminderDao
    abstract fun financeDao(): FinanceDao
    abstract fun appFileDao(): AppFileDao
    abstract fun vaultDao(): VaultDao
    abstract fun calcHistoryDao(): CalcHistoryDao
    abstract fun utilityDao(): UtilityDao
    abstract fun eBookDao(): EBookDao

    suspend fun ensureDefaultUserProfile() {
        if (userProfileDao().getProfileOnce() == null) {
            userProfileDao().upsert(UserProfileEntity())
        }
        if (contactDao().getGroupsOnce().isEmpty()) {
            contactDao().upsertGroup(ContactGroupEntity(id = "grp_family", name = "Family"))
            contactDao().upsertGroup(ContactGroupEntity(id = "grp_ministry", name = "Ministry"))
            contactDao().upsertGroup(ContactGroupEntity(id = "grp_work", name = "Work"))
            contactDao().upsertGroup(ContactGroupEntity(id = "grp_emergency", name = "Emergency"))
        }
    }

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE vault_items ADD COLUMN checksumSha256 TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS ebooks (
                        id TEXT NOT NULL PRIMARY KEY,
                        title TEXT NOT NULL,
                        author TEXT NOT NULL DEFAULT 'Antony Daniel',
                        category TEXT NOT NULL DEFAULT 'Spiritual',
                        description TEXT NOT NULL DEFAULT '',
                        visibility TEXT NOT NULL DEFAULT 'PRIVATE',
                        mimeType TEXT NOT NULL DEFAULT 'text/plain',
                        localFilePath TEXT NOT NULL DEFAULT '',
                        textContent TEXT NOT NULL DEFAULT '',
                        fileSizeBytes INTEGER NOT NULL DEFAULT 0,
                        isSyncedToCloud INTEGER NOT NULL DEFAULT 0,
                        ownerUid TEXT NOT NULL DEFAULT '',
                        ownerName TEXT NOT NULL DEFAULT 'Antony Daniel',
                        createdAt INTEGER NOT NULL DEFAULT 0,
                        updatedAt INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "life_companion_antony_daniel.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .fallbackToDestructiveMigration(false)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
