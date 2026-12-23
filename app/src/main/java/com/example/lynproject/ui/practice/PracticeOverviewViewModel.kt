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
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class PracticeOverviewUiState(
    val songs: List<SongWithPractice> = emptyList(),
    val reminderEnabled: Boolean = false,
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
    private val reminderScheduler: PracticeReminderScheduler
) : ViewModel() {

    val uiState: StateFlow<PracticeOverviewUiState> =
        combine(practiceRepository.songsWithPractice, reminderScheduler.isEnabled) { songs, enabled ->
            PracticeOverviewUiState(songs = songs, reminderEnabled = enabled, isLoading = false)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = PracticeOverviewUiState()
        )

    /** Called only after the notification permission is granted (the screen checks it first). */
    fun setReminderEnabled(enabled: Boolean) {
        if (enabled) reminderScheduler.enableDailyReminder() else reminderScheduler.disableDailyReminder()
    }

    fun sendTestReminder() = reminderScheduler.sendTestReminder()

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as LynApplication
                PracticeOverviewViewModel(app.practiceRepository, app.practiceReminderScheduler)
            }
        }
    }
}
