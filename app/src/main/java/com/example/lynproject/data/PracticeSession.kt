package com.example.lynproject.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * One practice session for one song: when, how long, and what was worked on.
 * One row in the "practice_sessions" table (added in database version 4).
 *
 * - Foreign key to songs.id with CASCADE: deleting a song deletes its practice history.
 * - Index on songId: makes "all sessions of this song" fast (Room warns without it).
 */
@Entity(
    tableName = "practice_sessions",
    foreignKeys = [
        ForeignKey(
            entity = Song::class,
            parentColumns = ["id"],
            childColumns = ["songId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("songId")]
)
data class PracticeSession(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val songId: Long,
    /** When the session was logged, in milliseconds since 1970 (System.currentTimeMillis()). */
    val date: Long,
    val durationMinutes: Int,
    val notes: String
)

/** A song plus its practice totals, for the Practice tab. */
data class SongWithPractice(
    @Embedded val song: Song,
    val sessionCount: Int,
    val totalMinutes: Int
)
