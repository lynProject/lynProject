package com.example.lynproject.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/** SQL queries for practice sessions. */
@Dao
interface PracticeSessionDao {

    /**
     * Every song with its number of sessions and total minutes.
     * LEFT JOIN keeps songs that were never practiced (0 sessions, 0 minutes);
     * COALESCE turns the SUM of no rows (NULL) into 0.
     */
    @Query(
        """
        SELECT songs.*,
               COUNT(practice_sessions.id) AS sessionCount,
               COALESCE(SUM(practice_sessions.durationMinutes), 0) AS totalMinutes
        FROM songs
        LEFT JOIN practice_sessions ON songs.id = practice_sessions.songId
        GROUP BY songs.id
        ORDER BY songs.title COLLATE NOCASE ASC
        """
    )
    fun getSongsWithPractice(): Flow<List<SongWithPractice>>

    /** One song's sessions, newest first. */
    @Query("SELECT * FROM practice_sessions WHERE songId = :songId ORDER BY date DESC")
    fun getSessionsForSong(songId: Long): Flow<List<PracticeSession>>

    /** Used by the reminder: how many sessions were logged since a given time (e.g. midnight today). */
    @Query("SELECT COUNT(*) FROM practice_sessions WHERE date >= :since")
    suspend fun countSessionsSince(since: Long): Int

    @Insert
    suspend fun insert(session: PracticeSession): Long

    @Delete
    suspend fun delete(session: PracticeSession)
}
