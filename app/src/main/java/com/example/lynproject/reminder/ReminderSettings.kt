package com.example.lynproject.reminder

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** The time of day the daily reminder fires. */
data class ReminderTime(val hour: Int, val minute: Int) {
    val label: String get() = PracticeReminderTime.format(hour, minute)
}

/**
 * Saves the reminder time the user picked, so it survives app restarts and the reminder
 * is rescheduled at the same time. Uses Android's built-in SharedPreferences (no extra library);
 * it is a setting, so it does not belong in the Room database.
 */
class ReminderSettings(context: Context) {

    private val prefs = context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    private val _time = MutableStateFlow(
        ReminderTime(
            hour = prefs.getInt(KEY_HOUR, PracticeReminderTime.REMINDER_HOUR),
            minute = prefs.getInt(KEY_MINUTE, PracticeReminderTime.REMINDER_MINUTE)
        )
    )

    /** The current reminder time; the Practice tab redraws when it changes. */
    val time: StateFlow<ReminderTime> = _time.asStateFlow()

    fun setTime(time: ReminderTime) {
        prefs.edit().putInt(KEY_HOUR, time.hour).putInt(KEY_MINUTE, time.minute).apply()
        _time.value = time
    }

    private companion object {
        const val FILE_NAME = "settings"
        const val KEY_HOUR = "reminder_hour"
        const val KEY_MINUTE = "reminder_minute"
    }
}
