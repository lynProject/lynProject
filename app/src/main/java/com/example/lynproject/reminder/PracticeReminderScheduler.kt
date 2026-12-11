package com.example.lynproject.reminder

import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

/**
 * Turns the daily reminder on and off with WorkManager.
 *
 * The on/off state is not stored separately: it is read from WorkManager itself
 * ("is the unique work scheduled?"), so it can never disagree with what is really scheduled.
 */
class PracticeReminderScheduler(private val workManager: WorkManager) {

    /** true while the daily reminder is scheduled. Updates by itself (Flow). */
    val isEnabled: Flow<Boolean> =
        workManager.getWorkInfosForUniqueWorkFlow(DAILY_WORK_NAME)
            .map { works -> works.any { !it.state.isFinished } }

    /** Schedules a reminder every 24 hours, the first one at the next 18:00. */
    fun enableDailyReminder() {
        val request = PeriodicWorkRequestBuilder<PracticeReminderWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(
                PracticeReminderTime.delayUntilNext(PracticeReminderTime.REMINDER_HOUR, LocalDateTime.now())
            )
            .build()
        // Unique work: turning it on twice keeps ONE schedule, never two.
        workManager.enqueueUniquePeriodicWork(DAILY_WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    fun disableDailyReminder() {
        workManager.cancelUniqueWork(DAILY_WORK_NAME)
    }

    /** Runs the worker once, right now, and always shows the notification (for testing and the demo). */
    fun sendTestReminder() {
        val request = OneTimeWorkRequestBuilder<PracticeReminderWorker>()
            .setInputData(workDataOf(PracticeReminderWorker.KEY_FORCE_SHOW to true))
            .build()
        workManager.enqueue(request)
    }

    companion object {
        const val DAILY_WORK_NAME = "daily_practice_reminder"
    }
}
