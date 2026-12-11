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
