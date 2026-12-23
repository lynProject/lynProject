package com.example.lynproject.reminder

import java.time.Duration
import java.time.LocalDateTime

/**
 * Pure time logic for the daily reminder (no Android classes), so it can be unit tested.
 */
object PracticeReminderTime {

    /** Default reminder time, used until the user picks another one: 18:00. */
    const val REMINDER_HOUR = 18
    const val REMINDER_MINUTE = 0

    /**
     * How long to wait from [now] until the next [hour]:[minute].
     * If that time is still ahead today → later today. If it has passed (or is right now) → tomorrow.
     * [minute] defaults to 0, so delayUntilNext(18, now) still means "the next 18:00".
     */
    fun delayUntilNext(hour: Int, now: LocalDateTime, minute: Int = 0): Duration {
        var next = now.toLocalDate().atTime(hour, minute)
        if (!next.isAfter(now)) next = next.plusDays(1)
        return Duration.between(now, next)
    }

    /** 7, 5 -> "07:05" (24-hour clock, as shown in the app). */
    fun format(hour: Int, minute: Int): String = "%02d:%02d".format(hour, minute)
}
