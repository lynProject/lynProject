package com.example.lynproject.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * The app's single Room database (file name: "music_companion.db").
 *
 * Tables: songs (Lyn), setlists + setlist_songs (Rym).
 *
 * Versions: 1 = songs (Lyn) · 2 = setlists (Rym) · 3 = songs.artist (Lyn, online search).
 * Room uses a Migration when one exists for the version step (MIGRATION_2_3 keeps the data).
 * fallbackToDestructiveMigration() is only the safety net for steps with no migration
 * (for example from version 1, which only existed on our test phones).
 */
@Database(
    entities = [Song::class, Setlist::class, SetlistSong::class],
    version = 3, // v3: Lyn added songs.artist (see MIGRATION_2_3)
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun songDao(): SongDao

    abstract fun setlistDao(): SetlistDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        /** Returns the one shared database instance (creates it the first time). */
        fun getInstance(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "music_companion.db"
                )
                    .addMigrations(MIGRATION_2_3)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
