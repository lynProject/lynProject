package com.example.lynproject.data

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Version 2 → 3: adds the "artist" column to the songs table.
 *
 * Why a migration instead of wiping the database:
 * users who update the app keep all their songs and setlists.
 * Existing songs simply get an empty artist ('').
 */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE songs ADD COLUMN artist TEXT NOT NULL DEFAULT ''")
    }
}

/**
 * Version 3 → 4 (Rym, final): adds the practice_sessions table.
 * The SQL must match exactly what Room expects from the PracticeSession entity
 * (columns, foreign key and index name), or Room rejects the migration at startup.
 */
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `practice_sessions` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`songId` INTEGER NOT NULL, " +
                "`date` INTEGER NOT NULL, " +
                "`durationMinutes` INTEGER NOT NULL, " +
                "`notes` TEXT NOT NULL, " +
                "FOREIGN KEY(`songId`) REFERENCES `songs`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_practice_sessions_songId` ON `practice_sessions` (`songId`)"
        )
    }
}
