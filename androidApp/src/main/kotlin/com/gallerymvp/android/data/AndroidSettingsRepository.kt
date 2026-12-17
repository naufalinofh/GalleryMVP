package com.gallerymvp.android.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.gallerymvp.domain.models.AppSettings
import com.gallerymvp.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/**
 * Android implementation of SettingsRepository using DataStore
 */
class AndroidSettingsRepository(private val context: Context) : SettingsRepository {
    
    private object Keys {
        val MAX_VOLUME = floatPreferencesKey("max_volume")
        val IS_MUTED = booleanPreferencesKey("is_muted")
        val HIDDEN_FOLDERS = stringSetPreferencesKey("hidden_folders")
        val ORIENTATION_LOCKED = booleanPreferencesKey("orientation_locked")
        val ORDERED_FOLDERS_STRING = stringPreferencesKey("ordered_folders_csv")
        val MOTION_PHOTO_ENABLED = booleanPreferencesKey("motion_photo_enabled")
    }
    
    override val settings: Flow<AppSettings> = context.dataStore.data.map { preferences ->
        val orderedFoldersString = preferences[Keys.ORDERED_FOLDERS_STRING] ?: ""
        val orderedFolders = if (orderedFoldersString.isEmpty()) emptyList() else orderedFoldersString.split("|")
        
        AppSettings(
            maxVolume = preferences[Keys.MAX_VOLUME] ?: 0.5f,
            isMuted = preferences[Keys.IS_MUTED] ?: true,
            hiddenFolderPaths = preferences[Keys.HIDDEN_FOLDERS] ?: emptySet(),
            isOrientationLocked = preferences[Keys.ORIENTATION_LOCKED] ?: false,
            orderedFolderPaths = orderedFolders,
            isMotionPhotoEnabled = preferences[Keys.MOTION_PHOTO_ENABLED] ?: false
        )
    }
    
    override suspend fun getSettings(): AppSettings {
        return settings.first()
    }
    
    override suspend fun updateSettings(settings: AppSettings) {
        context.dataStore.edit { preferences ->
            preferences[Keys.MAX_VOLUME] = settings.maxVolume
            preferences[Keys.IS_MUTED] = settings.isMuted
            preferences[Keys.HIDDEN_FOLDERS] = settings.hiddenFolderPaths
            preferences[Keys.ORIENTATION_LOCKED] = settings.isOrientationLocked
            preferences[Keys.ORDERED_FOLDERS_STRING] = settings.orderedFolderPaths.joinToString("|")
            preferences[Keys.MOTION_PHOTO_ENABLED] = settings.isMotionPhotoEnabled
        }
    }
    
    override suspend fun hideFolder(folderPath: String) {
        context.dataStore.edit { preferences ->
            val current = preferences[Keys.HIDDEN_FOLDERS] ?: emptySet()
            preferences[Keys.HIDDEN_FOLDERS] = current + folderPath
        }
    }
    
    override suspend fun unhideFolder(folderPath: String) {
        context.dataStore.edit { preferences ->
            val current = preferences[Keys.HIDDEN_FOLDERS] ?: emptySet()
            preferences[Keys.HIDDEN_FOLDERS] = current - folderPath
        }
    }
    
    override suspend fun updateMaxVolume(maxVolume: Float) {
        context.dataStore.edit { preferences ->
            preferences[Keys.MAX_VOLUME] = maxVolume.coerceIn(0f, 1f)
        }
    }
    
    override suspend fun updateMuteState(isMuted: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[Keys.IS_MUTED] = isMuted
        }
    }
    
    override suspend fun toggleOrientationLock() {
        context.dataStore.edit { preferences ->
            val current = preferences[Keys.ORIENTATION_LOCKED] ?: false
            preferences[Keys.ORIENTATION_LOCKED] = !current
        }
    }
}
