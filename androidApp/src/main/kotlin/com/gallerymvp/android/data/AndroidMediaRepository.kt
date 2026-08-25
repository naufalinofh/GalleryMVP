package com.gallerymvp.android.data

import android.content.ContentUris
import android.content.Context
import android.provider.MediaStore
import com.gallerymvp.domain.models.Folder
import com.gallerymvp.domain.models.MediaAsset
import com.gallerymvp.domain.models.MediaType
import com.gallerymvp.domain.repository.MediaRepository
import com.gallerymvp.android.media.MotionPhotoDetector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Android implementation of MediaRepository using MediaStore API
 */
class AndroidMediaRepository(private val context: Context) : MediaRepository {
    
    override suspend fun getFolders(hiddenPaths: Set<String>): List<Folder> = withContext(Dispatchers.IO) {
        val folders = mutableMapOf<String, FolderBuilder>()
        
        // Query images
        queryImages(folders)
        
        // Query videos
        queryVideos(folders)
        
        // Convert to Folder objects and filter hidden
        folders.values
            .filter { it.path !in hiddenPaths }
            .map { builder ->
                Folder(
                    name = builder.name,
                    path = builder.path,
                    coverImagePath = builder.coverImagePath,
                    mediaCount = builder.mediaCount,
                    dateModified = builder.dateModified,
                    isHidden = false
                )
            }
    }
    
    override suspend fun getMediaInFolder(
        folderPath: String,
        limit: Int,
        offset: Int
    ): List<MediaAsset> = withContext(Dispatchers.IO) {
        val assets = mutableListOf<MediaAsset>()
        
        // Fetch all relevant entries in the folder, 
        // sort them, and then perform the pagination slicing.
        
        // Query images in folder
        assets.addAll(queryImagesInFolder(folderPath))
        
        // Query videos in folder
        assets.addAll(queryVideosInFolder(folderPath))
        
        // Sort by timestamp (newest first)
        val sorted = assets.sortedByDescending { if (it.timestamp > 0) it.timestamp else -1L }
        
        // Apply pagination
        if (limit > 0) {
            val start = offset.coerceIn(0, sorted.size)
            val end = (start + limit).coerceAtMost(sorted.size)
            if (start >= sorted.size) return@withContext emptyList()
            return@withContext sorted.subList(start, end)
        }
        
        return@withContext sorted
    }
    
    override suspend fun extractMotionPhotoVideo(assetPath: String): String? = withContext(Dispatchers.IO) {
        MotionPhotoDetector.extractMotionPhotoVideo(assetPath)
    }
    
    private fun queryImages(folders: MutableMap<String, FolderBuilder>) {
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.DATA,
            MediaStore.Images.Media.BUCKET_DISPLAY_NAME,
            MediaStore.Images.Media.DATE_TAKEN
        )
        
        val sortOrder = "${MediaStore.Images.Media.DATE_TAKEN} DESC"
        
        context.contentResolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            projection,
            null,
            null,
            sortOrder
        )?.use { cursor ->
            val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val dataColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATA)
            val bucketColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)
            
            while (cursor.moveToNext()) {
                val path = cursor.getString(dataColumn)
                val bucketName = cursor.getString(bucketColumn) ?: "Unknown"
                val folderPath = File(path).parent ?: continue
                
                val folder = folders.getOrPut(folderPath) {
                    FolderBuilder(bucketName, folderPath)
                }
                
                if (folder.coverImagePath == null) {
                    folder.coverImagePath = path
                }
                folder.mediaCount++
                
                val dateAddedColumn = cursor.getColumnIndex(MediaStore.Images.Media.DATE_TAKEN)
                if (dateAddedColumn != -1) {
                    val dateAdded = cursor.getLong(dateAddedColumn)
                    if (dateAdded > folder.dateModified) {
                        folder.dateModified = dateAdded
                    }
                }
            }
        }
    }
    
    private fun queryVideos(folders: MutableMap<String, FolderBuilder>) {
        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.DATA,
            MediaStore.Video.Media.BUCKET_DISPLAY_NAME,
            MediaStore.Video.Media.DATE_ADDED
        )
        
        val sortOrder = "${MediaStore.Video.Media.DATE_ADDED} DESC"
        
        context.contentResolver.query(
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
            projection,
            null,
            null,
            sortOrder
        )?.use { cursor ->
            val dataColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATA)
            val bucketColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
            val dateAddedColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
            
            while (cursor.moveToNext()) {
                val path = cursor.getString(dataColumn)
                val bucketName = cursor.getString(bucketColumn) ?: "Unknown"
                val folderPath = File(path).parent ?: continue
                
                val folder = folders.getOrPut(folderPath) {
                    FolderBuilder(bucketName, folderPath)
                }
                
                if (folder.coverImagePath == null) {
                    val id = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID))
                    val videoUri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id)
                    folder.coverImagePath = videoUri.toString()
                }
                folder.mediaCount++
                
                val dateAdded = cursor.getLong(dateAddedColumn) * 1000
                if (dateAdded > folder.dateModified) {
                    folder.dateModified = dateAdded
                }
            }
        }
    }
    
    private fun queryImagesInFolder(folderPath: String): List<MediaAsset> {
        val assets = mutableListOf<MediaAsset>()
        
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.DATA,
            MediaStore.Images.Media.DATE_TAKEN
        )
        
        val selection = "${MediaStore.Images.Media.DATA} LIKE ?"
        val selectionArgs = arrayOf("$folderPath/%")
        val sortOrder = "${MediaStore.Images.Media.DATE_ADDED} DESC"
        
        context.contentResolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            projection,
            selection,
            selectionArgs,
            sortOrder
        )?.use { cursor ->
            val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val nameColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
            val dataColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATA)
            val dateColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_TAKEN)
            
            while (cursor.moveToNext()) {
                val id = cursor.getLong(idColumn)
                val name = cursor.getString(nameColumn)
                val path = cursor.getString(dataColumn)
                var timestamp = cursor.getLong(dateColumn) // DATE_TAKEN is in ms
                
                if (timestamp == 0L) {
                    // Fallback to DATE_ADDED if DATE_TAKEN is missing
                    val dateAddedColumn = cursor.getColumnIndex(MediaStore.Images.Media.DATE_ADDED)
                    if (dateAddedColumn != -1) {
                        timestamp = cursor.getLong(dateAddedColumn) * 1000
                    }
                }
                
                // Skip if not directly in this folder
                if (File(path).parent != folderPath) continue
                
                // Detect if it's a motion photo
                // Look for common patterns or check suffix/prefix
                val isMotionPhoto = path.lowercase().endsWith(".jpg") && 
                    (path.contains("MVIMG") || path.contains("MP") || path.contains("PANO") || File(path).length() > 2 * 1024 * 1024) 
                // Note: File size check is a weak heuristic, but we'll complement with deeper check in extractMotionPhotoVideo
                
                assets.add(
                    MediaAsset(
                        id = id.toString(),
                        path = path,
                        type = if (isMotionPhoto) MediaType.MotionPhoto else MediaType.Image,
                        duration = null,
                        thumbnailPath = path,
                        timestamp = timestamp,
                        displayName = name
                    )
                )
            }
        }
        
        return assets
    }
    
    private fun queryVideosInFolder(folderPath: String): List<MediaAsset> {
        val assets = mutableListOf<MediaAsset>()
        
        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.DATA,
            MediaStore.Video.Media.DATE_ADDED,
            "datetaken", // Using literal string since older SDKs might not have the constant, but API 29+ has it
            MediaStore.Video.Media.DURATION
        )
        
        val selection = "${MediaStore.Video.Media.DATA} LIKE ?"
        val selectionArgs = arrayOf("$folderPath/%")
        val sortOrder = "${MediaStore.Video.Media.DATE_ADDED} DESC"
        
        context.contentResolver.query(
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
            projection,
            selection,
            selectionArgs,
            sortOrder
        )?.use { cursor ->
            val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
            val nameColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
            val dataColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATA)
            val dateAddedColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
            val dateTakenColumn = cursor.getColumnIndex("datetaken")
            val durationColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
            
            while (cursor.moveToNext()) {
                val id = cursor.getLong(idColumn)
                val name = cursor.getString(nameColumn)
                val path = cursor.getString(dataColumn)
                
                var timestamp = if (dateTakenColumn != -1) cursor.getLong(dateTakenColumn) else 0L
                if (timestamp == 0L) {
                    timestamp = cursor.getLong(dateAddedColumn) * 1000
                }
                
                val duration = cursor.getLong(durationColumn)
                
                // Skip if not directly in this folder
                if (File(path).parent != folderPath) continue
                
                val videoUri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id)
                
                assets.add(
                    MediaAsset(
                        id = id.toString(),
                        path = path,
                        type = MediaType.Video,
                        duration = duration,
                        thumbnailPath = videoUri.toString(),
                        timestamp = timestamp,
                        displayName = name
                    )
                )
            }
        }
        
        return assets
    }
    
    private data class FolderBuilder(
        val name: String,
        val path: String,
        var coverImagePath: String? = null,
        var mediaCount: Int = 0,
        var dateModified: Long = 0L
    )
}
