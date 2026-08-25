package com.gallerymvp.domain.repository

import com.gallerymvp.domain.models.AppSettings
import kotlinx.coroutines.flow.Flow

/**
 * Repository interface for app settings persistence
 */
interface SettingsRepository {
    /**
     * Get reactive flow of app settings
     */
    val settings: Flow<AppSettings>
    
    /**
     * Get current app settings
     */
    suspend fun getSettings(): AppSettings
    
    /**
     * Update app settings
     */
    suspend fun updateSettings(settings: AppSettings)
    
    /**
     * Add a folder to hidden list
     */
    suspend fun hideFolder(folderPath: String)
    
    /**
     * Remove a folder from hidden list
     */
    suspend fun unhideFolder(folderPath: String)
    
    /**
     * Update volume setting
     */
    suspend fun updateVolume(volume: Float)
    
    /**
     * Update mute state
     */
    suspend fun updateMuteState(isMuted: Boolean)
    
    /**
     * Toggle orientation lock
     */
    suspend fun toggleOrientationLock()
    
    /**
     * Synchronize app volume with device volume
     */
    suspend fun syncVolumeWithDevice()
}
