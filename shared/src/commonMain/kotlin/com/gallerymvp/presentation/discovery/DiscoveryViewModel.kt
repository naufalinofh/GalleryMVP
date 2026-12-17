package com.gallerymvp.presentation.discovery

import com.gallerymvp.domain.models.AppSettings
import com.gallerymvp.domain.models.Folder
import com.gallerymvp.domain.repository.MediaRepository
import com.gallerymvp.domain.repository.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * ViewModel for folder discovery screen
 */
class DiscoveryViewModel(
    private val mediaRepository: MediaRepository,
    private val settingsRepository: SettingsRepository
) {
    private val viewModelScope = CoroutineScope(Dispatchers.Main)
    private val _folders = MutableStateFlow<List<Folder>>(emptyList())
    val folders: StateFlow<List<Folder>> = _folders.asStateFlow()
    
    private val _allFolders = MutableStateFlow<List<Folder>>(emptyList())
    val allFolders: StateFlow<List<Folder>> = _allFolders.asStateFlow()
    
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    
    // Random order from the shuffle button. Kept in memory only, so the saved order survives.
    private var shuffledPaths: List<String>? = null
    
    init {
        viewModelScope.launch {
            settingsRepository.settings.collectLatest { settings: AppSettings ->
                applyCurrentSettingsToFolders()
            }
        }
    }
    
    suspend fun loadFolders(forceRefresh: Boolean = false) {
        if (!forceRefresh && _allFolders.value.isNotEmpty()) {
            applyCurrentSettingsToFolders()
            return
        }
        
        _isLoading.value = true
        try {
            val settings = settingsRepository.getSettings()
            val allDiscovered = mediaRepository.getFolders(emptySet()) // Get everything initially
            _allFolders.value = allDiscovered
            
            applyCurrentSettingsToFolders()
        } finally {
            _isLoading.value = false
        }
    }
    
    private suspend fun applyCurrentSettingsToFolders() {
        val settings = settingsRepository.getSettings()
        val allDiscovered = _allFolders.value
        val hiddenPaths = settings.hiddenFolderPaths
        val visibleFolders = allDiscovered.filter { it.path !in hiddenPaths }
        
        val customOrder = shuffledPaths ?: settings.orderedFolderPaths
        _folders.value = visibleFolders.sortedWith { f1, f2 ->
            val index1 = customOrder.indexOf(f1.path)
            val index2 = customOrder.indexOf(f2.path)
            
            when {
                index1 != -1 && index2 != -1 -> index1.compareTo(index2)
                index1 != -1 -> -1
                index2 != -1 -> 1
                else -> {
                    val dateCompare = f2.dateModified.compareTo(f1.dateModified)
                    if (dateCompare != 0) dateCompare else f1.name.compareTo(f2.name)
                }
            }
        }
    }
    
    /**
     * Show the visible folders in a random order until [resetShuffle] or an app restart
     */
    fun shuffleFolders() {
        val current = _folders.value
        if (current.size < 2) return
        
        var shuffled = current.shuffled()
        while (shuffled == current) shuffled = current.shuffled() // A tap must always change something
        shuffledPaths = shuffled.map { it.path }
        _folders.value = shuffled
    }
    
    /**
     * Go back to the saved order
     */
    suspend fun resetShuffle() {
        shuffledPaths = null
        applyCurrentSettingsToFolders()
    }
    
    fun swapFolders(fromIndex: Int, toIndex: Int) {
        val currentList = _folders.value.toMutableList()
        if (fromIndex in currentList.indices && toIndex in currentList.indices) {
            val item = currentList.removeAt(fromIndex)
            currentList.add(toIndex, item)
            _folders.value = currentList
        }
    }
    
    suspend fun reorderFolders(orderedPaths: List<String>) {
        shuffledPaths = null
        val settings = settingsRepository.getSettings()
        settingsRepository.updateSettings(settings.copy(orderedFolderPaths = orderedPaths))
        loadFolders() // Refresh with new order
    }
    
    suspend fun hideFolder(folderPath: String) {
        settingsRepository.hideFolder(folderPath)
        applyCurrentSettingsToFolders() // Fast local update
    }
    
    suspend fun unhideFolder(folderPath: String) {
        settingsRepository.unhideFolder(folderPath)
        applyCurrentSettingsToFolders() // Fast local update
    }
    
    suspend fun toggleFolderVisibility(folderPath: String, currentlyHidden: Boolean) {
        if (currentlyHidden) {
            unhideFolder(folderPath)
        } else {
            hideFolder(folderPath)
        }
    }
}
