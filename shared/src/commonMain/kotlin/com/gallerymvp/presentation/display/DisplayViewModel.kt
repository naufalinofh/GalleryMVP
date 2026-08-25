package com.gallerymvp.presentation.display

import com.gallerymvp.domain.models.AppSettings
import com.gallerymvp.domain.repository.MediaRepository
import com.gallerymvp.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * ViewModel for full-screen display
 */
class DisplayViewModel(
    private val settingsRepository: SettingsRepository,
    private val mediaRepository: MediaRepository
) {
    private val _currentIndex = MutableStateFlow(0)
    val currentIndex: StateFlow<Int> = _currentIndex.asStateFlow()
    
    private val _isPlaying = MutableStateFlow(true)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()
    
    private val _isMuted = MutableStateFlow(true)
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()
    
    private val _currentPosition = MutableStateFlow(0L)
    val currentPosition: StateFlow<Long> = _currentPosition.asStateFlow()
    
    private val _controlsVisible = MutableStateFlow(false)
    val controlsVisible: StateFlow<Boolean> = _controlsVisible.asStateFlow()
    
    suspend fun initialize() {
        val settings: AppSettings = settingsRepository.getSettings()
        _isMuted.value = settings.isMuted
    }
    
    fun setCurrentIndex(index: Int) {
        _currentIndex.value = index
        _isPlaying.value = true // Auto-play when switching assets
    }
    
    fun togglePlayPause() {
        _isPlaying.value = !_isPlaying.value
        _controlsVisible.value = !_isPlaying.value // Show controls when paused
    }
    
    suspend fun toggleMute() {
        val newMuteState = !_isMuted.value
        _isMuted.value = newMuteState
        settingsRepository.updateMuteState(newMuteState)
    }
    
    fun updatePosition(position: Long) {
        _currentPosition.value = position
    }
    
    fun seekTo(position: Long) {
        _currentPosition.value = position
    }
    
    fun showControls() {
        _controlsVisible.value = true
    }
    
    fun hideControls() {
        _controlsVisible.value = false
    }
    
    suspend fun extractMotionVideo(assetPath: String): String? {
        return mediaRepository.extractMotionPhotoVideo(assetPath)
    }
}
