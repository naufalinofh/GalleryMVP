package com.gallerymvp.presentation.settings

import com.gallerymvp.domain.models.AppSettings
import com.gallerymvp.domain.repository.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ViewModel for app settings
 */
class SettingsViewModel(
    private val settingsRepository: SettingsRepository
) {
    val settings: StateFlow<AppSettings> = settingsRepository.settings
        .stateIn(
            scope = CoroutineScope(Dispatchers.Main),
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = AppSettings()
        )
    
    fun loadSettings() {
        // Now reactive, but keep for compatibility if needed or remove
    }
    
    suspend fun updateMaxVolume(maxVolume: Float) {
        settingsRepository.updateMaxVolume(maxVolume)
    }
    
    suspend fun toggleOrientationLock() {
        settingsRepository.toggleOrientationLock()
    }
    
    suspend fun hideFolder(folderPath: String) {
        settingsRepository.hideFolder(folderPath)
    }
    
    suspend fun unhideFolder(folderPath: String) {
        settingsRepository.unhideFolder(folderPath)
    }
    
    suspend fun updateSettings(settings: AppSettings) {
        settingsRepository.updateSettings(settings)
    }
}
