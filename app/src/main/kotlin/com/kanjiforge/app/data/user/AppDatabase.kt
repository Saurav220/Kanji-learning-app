package com.kanjiforge.app.data.user

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        FavoriteEntity::class,
        StudySetEntity::class,
        StudySetItemEntity::class,
        ReviewEntity::class,
        SessionEntity::class,
        UserNoteEntity::class,
        CardStateEntity::class,
        ConfusionPairEntity::class,
    ],
    version = 5,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun studyDao(): StudyDao

    companion object {
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE reviews ADD COLUMN stability REAL")
                db.execSQL("ALTER TABLE reviews ADD COLUMN difficulty REAL")
                db.execSQL("ALTER TABLE reviews ADD COLUMN lapses INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS user_notes (" +
                        "type TEXT NOT NULL, " +
                        "itemId TEXT NOT NULL, " +
                        "text TEXT NOT NULL, " +
                        "updatedAt INTEGER NOT NULL, " +
                        "PRIMARY KEY(type, itemId)" +
                        ")",
                )
            }
        }

        val MIGRATION_3_4: Migration = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS card_states (" +
                        "type TEXT NOT NULL, " +
                        "itemId TEXT NOT NULL, " +
                        "suspended INTEGER NOT NULL DEFAULT 0, " +
                        "buriedUntil INTEGER NOT NULL DEFAULT 0, " +
                        "updatedAt INTEGER NOT NULL DEFAULT 0, " +
                        "PRIMARY KEY(type, itemId)" +
                        ")",
                )
            }
        }

        val MIGRATION_4_5: Migration = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS confusion_pairs (" +
                        "targetChar TEXT NOT NULL, " +
                        "confusedChar TEXT NOT NULL, " +
                        "count INTEGER NOT NULL DEFAULT 1, " +
                        "lastConfusedAt INTEGER NOT NULL DEFAULT 0, " +
                        "PRIMARY KEY(targetChar, confusedChar)" +
                        ")",
                )
            }
        }

        @Volatile private var instance: AppDatabase? = null
        fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "kanjiforge-user.db")
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                .build().also { instance = it }
        }
    }
}
