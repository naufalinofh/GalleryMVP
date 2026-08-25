package com.gallerymvp.domain.models

import kotlinx.serialization.Serializable

/**
 * Represents a folder containing media assets
 */
@Serializable
data class Folder(
    val name: String,
    val path: String,
    val coverImagePath: String?, // Path to representative image for folder
    val mediaCount: Int,
    val dateModified: Long = 0L,
    val isHidden: Boolean = false
)
