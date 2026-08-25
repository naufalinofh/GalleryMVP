package com.gallerymvp.domain.models

import kotlinx.serialization.Serializable

/**
 * Represents a media asset (image, video, or motion photo)
 */
@Serializable
data class MediaAsset(
    val id: String,
    val path: String,
    val type: MediaType,
    val duration: Long? = null, // Duration in milliseconds for videos
    val thumbnailPath: String? = null,
    val timestamp: Long, // Creation timestamp
    val displayName: String
)

@Serializable
sealed class MediaType {
    @Serializable
    data object Image : MediaType()
    
    @Serializable
    data object Video : MediaType()
    
    @Serializable
    data object MotionPhoto : MediaType()
}
