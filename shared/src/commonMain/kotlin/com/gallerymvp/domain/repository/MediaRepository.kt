package com.gallerymvp.domain.repository

import com.gallerymvp.domain.models.Folder
import com.gallerymvp.domain.models.MediaAsset

/**
 * Repository interface for media operations
 * Platform-specific implementations:
 * - Android: MediaStore API
 * - iOS: PhotoKit API
 */
interface MediaRepository {
    /**
     * Get all folders containing media (images/videos)
     * Excludes hidden folders based on settings
     */
    suspend fun getFolders(hiddenPaths: Set<String>): List<Folder>
    
    /**
     * Get media assets in a specific folder with pagination support
     */
    suspend fun getMediaInFolder(
        folderPath: String, 
        limit: Int = -1, 
        offset: Int = 0
    ): List<MediaAsset>
    
    /**
     * Check if a file is a motion photo and extract video component
     * Returns null if not a motion photo
     */
    suspend fun extractMotionPhotoVideo(assetPath: String): String?
}
