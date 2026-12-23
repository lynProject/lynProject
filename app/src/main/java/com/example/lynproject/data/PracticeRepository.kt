package com.example.lynproject.data

import kotlinx.coroutines.flow.Flow

/** The single door to practice data. ViewModels and the reminder worker use this, never the DAO. */
class PracticeRepository(private val practiceSessionDao: PracticeSessionDao) {

    val songsWithPractice: Flow<List<SongWithPractice>> = practiceSessionDao.getSongsWithPractice()

    fun sessionsForSong(songId: Long): Flow<List<PracticeSession>> =
        practiceSessionDao.getSessionsForSong(songId)

    suspend fun logSession(
        songId: Long,
        minutes: Int,
        notes: String,
        date: Long = System.currentTimeMillis()
    ): Long = practiceSessionDao.insert(
        PracticeSession(songId = songId, date = date, durationMinutes = minutes, notes = notes.trim())
    )

    suspend fun deleteSession(session: PracticeSession) = practiceSessionDao.delete(session)

    suspend fun hasPracticedSince(since: Long): Boolean = practiceSessionDao.countSessionsSince(since) > 0
}

/** The longest session we accept (10 hours). */
const val MAX_PRACTICE_MINUTES = 600

/**
 * Checks what the user typed in the "Minutes" field.
 * Returns the number of minutes, or null if it is not a whole number between 1 and 600.
 */
fun parsePracticeMinutes(text: String): Int? =
    text.trim().toIntOrNull()?.takeIf { it in 1..MAX_PRACTICE_MINUTES }
