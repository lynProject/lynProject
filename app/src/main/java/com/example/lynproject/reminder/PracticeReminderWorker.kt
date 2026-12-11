package com.example.lynproject.reminder

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.lynproject.LynApplication
import java.time.LocalDate
import java.time.ZoneId

/**
 * The background job that WorkManager runs once a day (and once for the "test" button).
 * WorkManager keeps the schedule even if the app is closed or the phone restarts.
 *
 * Logic: if the user already logged practice today, do nothing; otherwise show the reminder.
 */
class PracticeReminderWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val forceShow = inputData.getBoolean(KEY_FORCE_SHOW, false)

        if (!forceShow) {
            val app = applicationContext as LynApplication
            val startOfToday = LocalDate.now()
                .atStartOfDay(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()
            if (app.practiceRepository.hasPracticedSince(startOfToday)) {
                return Result.success() // already practiced today: no reminder needed
            }
        }

        PracticeNotifications.showPracticeReminder(applicationContext)
        return Result.success()
    }

    companion object {
        /** Set by the "Send test reminder now" button so the demo always shows a notification. */
        const val KEY_FORCE_SHOW = "force_show"
    }
}
