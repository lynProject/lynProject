package com.example.lynproject.reminder

import java.time.Duration
import java.time.LocalDateTime

/**
 * Pure time logic for the daily reminder (no Android classes), so it can be unit tested.
 */
object PracticeReminderTime {

    /** The reminder fires every day at 18:00. */
    const val REMINDER_HOUR = 18

    /**
     * How long to wait from [now] until the next [hour]:00.
     * Before 18:00 → later today. At or after 18:00 → tomorrow.
     */
    fun delayUntilNext(hour: Int, now: LocalDateTime): Duration {
        var next = now.toLocalDate().atTime(hour, 0)
        if (!next.isAfter(now)) next = next.plusDays(1)
        return Duration.between(now, next)
    }
}
