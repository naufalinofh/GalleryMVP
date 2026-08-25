package com.gallerymvp.presentation.assetlist

import com.gallerymvp.domain.models.MediaAsset
import com.gallerymvp.domain.repository.MediaRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * ViewModel for asset list screen (media in a folder)
 */
class AssetListViewModel(
    private val mediaRepository: MediaRepository
) {
    private val _assets = MutableStateFlow<List<MediaAsset>>(emptyList())
    val assets: StateFlow<List<MediaAsset>> = _assets.asStateFlow()
    
    private val _isEndReached = MutableStateFlow(false)
    val isEndReached: StateFlow<Boolean> = _isEndReached.asStateFlow()
    
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    
    private val _currentAutoplayIndex = MutableStateFlow(-1)
    val currentAutoplayIndex: StateFlow<Int> = _currentAutoplayIndex.asStateFlow()
    
    private var currentOffset = 0
    private var currentFolderPath: String? = null
    private val pageSize = 30
    
    suspend fun loadAssets(folderPath: String, forceRefresh: Boolean = false) {
        if (!forceRefresh && folderPath == currentFolderPath && _assets.value.isNotEmpty()) {
            return // Already loaded
        }
        
        currentFolderPath = folderPath
        currentOffset = 0
        _isEndReached.value = false
        _isLoading.value = true
        
        try {
            val mediaList = mediaRepository.getMediaInFolder(folderPath, limit = pageSize, offset = 0)
            _assets.value = mediaList
            currentOffset = mediaList.size
            
            if (mediaList.size < pageSize) {
                _isEndReached.value = true
            }
            
            // Find first video for autoplay
            val firstVideoIndex = mediaList.indexOfFirst { 
                it.type is com.gallerymvp.domain.models.MediaType.Video 
            }
            if (firstVideoIndex >= 0) {
                _currentAutoplayIndex.value = firstVideoIndex
            }
        } finally {
            _isLoading.value = false
        }
    }
    
    suspend fun loadMoreAssets() {
        if (_isLoading.value || _isEndReached.value || currentFolderPath == null) return
        
        _isLoading.value = true
        try {
            val moreMedia = mediaRepository.getMediaInFolder(
                currentFolderPath!!, 
                limit = pageSize, 
                offset = currentOffset
            )
            
            if (moreMedia.isEmpty()) {
                _isEndReached.value = true
                return
            }
            
            val currentList = _assets.value.toMutableList()
            currentList.addAll(moreMedia)
            _assets.value = currentList
            currentOffset += moreMedia.size
            
            if (moreMedia.size < pageSize) {
                _isEndReached.value = true
            }
        } finally {
            _isLoading.value = false
        }
    }
    
    fun updateAutoplayIndex(index: Int) {
        _currentAutoplayIndex.value = index
    }
}
