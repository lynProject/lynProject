package com.example.lynproject.data

import com.example.lynproject.reminder.PracticeReminderTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Duration
import java.time.LocalDateTime

/**
 * Tests the two pure rules of the practice feature (Rym, final):
 * when the next daily reminder fires, and which "minutes" inputs are accepted.
 * No emulator or Android classes needed.
 */
class PracticeRulesTest {

    // ---------- Reminder timing ----------

    @Test
    fun beforeSixPm_reminderIsLaterToday() {
        val now = LocalDateTime.of(2026, 12, 11, 15, 30)
        assertEquals(Duration.ofMinutes(150), PracticeReminderTime.delayUntilNext(18, now))
    }

    @Test
    fun afterSixPm_reminderIsTomorrow() {
        val now = LocalDateTime.of(2026, 12, 11, 20, 0)
        assertEquals(Duration.ofHours(22), PracticeReminderTime.delayUntilNext(18, now))
    }

    @Test
    fun exactlySixPm_reminderIsTomorrow_notNow() {
        val now = LocalDateTime.of(2026, 12, 11, 18, 0)
        assertEquals(Duration.ofHours(24), PracticeReminderTime.delayUntilNext(18, now))
    }

    @Test
    fun lastDayOfYear_rollsOverToNextYear() {
        val now = LocalDateTime.of(2026, 12, 31, 23, 0)
        assertEquals(Duration.ofHours(19), PracticeReminderTime.delayUntilNext(18, now))
    }

    @Test
    fun chosenTimeWithMinutes_isUsed() {
        // The user picked 07:30 in the time picker
        val now = LocalDateTime.of(2026, 12, 11, 7, 0)
        assertEquals(Duration.ofMinutes(30), PracticeReminderTime.delayUntilNext(7, now, minute = 30))
        assertEquals("07:30", PracticeReminderTime.format(7, 30))
    }

    // ---------- Minutes input ----------

    @Test
    fun validMinutes_areAccepted() {
        assertEquals(30, parsePracticeMinutes("30"))
        assertEquals(45, parsePracticeMinutes(" 45 "))
        assertEquals(1, parsePracticeMinutes("1"))
        assertEquals(600, parsePracticeMinutes("600"))
    }

    @Test
    fun invalidMinutes_areRejected() {
        assertNull(parsePracticeMinutes(""))
        assertNull(parsePracticeMinutes("0"))
        assertNull(parsePracticeMinutes("601"))
        assertNull(parsePracticeMinutes("-5"))
        assertNull(parsePracticeMinutes("abc"))
        assertNull(parsePracticeMinutes("12.5"))
    }
}
