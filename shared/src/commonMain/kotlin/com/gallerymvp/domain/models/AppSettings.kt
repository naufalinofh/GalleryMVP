package com.gallerymvp.domain.models

import kotlinx.serialization.Serializable

/**
 * Application settings
 */
@Serializable
data class AppSettings(
    val maxVolume: Float = 0.5f, // Volume ceiling, 0.0 to 1.0 of the device media volume
    val isMuted: Boolean = true, // Default muted for toddler safety
    val hiddenFolderPaths: Set<String> = emptySet(),
    val isOrientationLocked: Boolean = false,
    val orderedFolderPaths: List<String> = emptyList(),
    val isMotionPhotoEnabled: Boolean = false
)
