package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

private val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `saved_music` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `title` TEXT NOT NULL,
                `artist` TEXT NOT NULL,
                `moodTag` TEXT NOT NULL,
                `note` TEXT NOT NULL,
                `youtubeUrl` TEXT NOT NULL,
                `isSuggested` INTEGER NOT NULL,
                `createdAt` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `book_items` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `title` TEXT NOT NULL,
                `author` TEXT NOT NULL,
                `reason` TEXT NOT NULL,
                `status` TEXT NOT NULL,
                `personalNote` TEXT NOT NULL,
                `isPublicDomain` INTEGER NOT NULL,
                `createdAt` INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }
}

private val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `daily_entries` ADD COLUMN `moodQuadrant` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `daily_entries` ADD COLUMN `wakeTime` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `daily_entries` ADD COLUMN `sunlightDone` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `daily_entries` ADD COLUMN `melatoninNote` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `chat_messages` ADD COLUMN `inlineCardType` TEXT NOT NULL DEFAULT ''")
    }
}

@Database(
    entities = [
        DailyEntry::class,
        ChatMessage::class,
        ThoughtRecord::class,
        MicroGoal::class,
        ScreeningResult::class,
        SavedMusicItem::class,
        BookItem::class
    ],
    version = 3,
    exportSchema = false
)
abstract class RemansoDatabase : RoomDatabase() {
    abstract fun dao(): RemansoDao

    companion object {
        @Volatile
        private var instance: RemansoDatabase? = null

        fun getInstance(context: Context): RemansoDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    RemansoDatabase::class.java,
                    "remanso_local.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
