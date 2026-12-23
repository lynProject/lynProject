package com.example.lynproject.ui.practice

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.lynproject.LynApplication
import com.example.lynproject.data.PracticeRepository
import com.example.lynproject.data.SongWithPractice
import com.example.lynproject.reminder.PracticeReminderScheduler
import com.example.lynproject.reminder.PracticeReminderTime
import com.example.lynproject.reminder.ReminderSettings
import com.example.lynproject.reminder.ReminderTime
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class PracticeOverviewUiState(
    val songs: List<SongWithPractice> = emptyList(),
    val reminderEnabled: Boolean = false,
    val reminderTime: ReminderTime = ReminderTime(PracticeReminderTime.REMINDER_HOUR, PracticeReminderTime.REMINDER_MINUTE),
    val isLoading: Boolean = true
)

/**
 * The Practice tab (Rym, final): every song with its practice totals + the daily reminder switch.
 *
 * Data flow: Room (songs + practice_sessions) and WorkManager (is the reminder scheduled?)
 * → combine → StateFlow → PracticeOverviewScreen.
 */
class PracticeOverviewViewModel(
    practiceRepository: PracticeRepository,
    private val reminderScheduler: PracticeReminderScheduler,
    private val reminderSettings: ReminderSettings
) : ViewModel() {

    val uiState: StateFlow<PracticeOverviewUiState> =
        combine(
            practiceRepository.songsWithPractice,
            reminderScheduler.isEnabled,
            reminderSettings.time
        ) { songs, enabled, time ->
            PracticeOverviewUiState(songs = songs, reminderEnabled = enabled, reminderTime = time, isLoading = false)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = PracticeOverviewUiState()
        )

    /** Called only after the notification permission is granted (the screen checks it first). */
    fun setReminderEnabled(enabled: Boolean) {
        if (enabled) reminderScheduler.enableDailyReminder(reminderSettings.time.value)
        else reminderScheduler.disableDailyReminder()
    }

    /**
     * Saves the time picked in the time picker. If the reminder is already on, it is rescheduled
     * straight away for the new time; if it is off, the time is used the next time it is turned on.
     */
    fun setReminderTime(hour: Int, minute: Int) {
        val time = ReminderTime(hour, minute)
        reminderSettings.setTime(time)
        if (uiState.value.reminderEnabled) reminderScheduler.enableDailyReminder(time)
    }

    fun sendTestReminder() = reminderScheduler.sendTestReminder()

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as LynApplication
                PracticeOverviewViewModel(app.practiceRepository, app.practiceReminderScheduler, app.reminderSettings)
            }
        }
    }
}
