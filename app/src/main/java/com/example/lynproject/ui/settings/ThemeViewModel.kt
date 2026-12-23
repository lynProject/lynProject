package com.example.lynproject.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.lynproject.LynApplication
import com.example.lynproject.data.ThemeMode
import com.example.lynproject.data.ThemePreferences
import kotlinx.coroutines.flow.StateFlow

/**
 * Exposes the appearance choice to the UI.
 * Data flow: ThemePreferences (StateFlow) -> this ViewModel -> MainActivity (applies the theme)
 *            and the Appearance card on the Practice tab (shows and changes the choice).
 */
class ThemeViewModel(private val themePreferences: ThemePreferences) : ViewModel() {

    val themeMode: StateFlow<ThemeMode> = themePreferences.themeMode

    fun setThemeMode(mode: ThemeMode) = themePreferences.setThemeMode(mode)

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as LynApplication
                ThemeViewModel(app.themePreferences)
            }
        }
    }
}
