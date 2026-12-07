package io.github.retusr43oss.widgets.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.retusr43oss.widgets.ui.theme.Palette
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SettingsRepository(application)

    val state: StateFlow<SettingsState> = repository.settings
        .map<AppSettings, SettingsState> { SettingsState.Ready(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, SettingsState.Loading)

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun setPalette(palette: Palette) {
        viewModelScope.launch { repository.setPalette(palette) }
    }
}
