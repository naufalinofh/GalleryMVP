package com.gallerymvp.android.media

import java.io.File
import java.io.RandomAccessFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Detects and extracts video from motion photos
 * Supports Google Motion Photos (MVIMG) and Samsung Motion Photos
 */
object MotionPhotoDetector {
    
    /**
     * Check if file is a motion photo and extract video path
     * Returns video file path if motion photo, null otherwise
     */
    suspend fun extractMotionPhotoVideo(imagePath: String): String? = withContext(Dispatchers.IO) {
        val file = File(imagePath)
        if (!file.exists() || !file.name.lowercase().endsWith(".jpg")) {
            return@withContext null
        }
        
        try {
            // Check for Google Motion Photo
            val googleVideo = extractGoogleMotionPhoto(file)
            if (googleVideo != null) return@withContext googleVideo
            
            // Check for Samsung Motion Photo
            val samsungVideo = extractSamsungMotionPhoto(file)
            if (samsungVideo != null) return@withContext samsungVideo
            
        } catch (e: Exception) {
            e.printStackTrace()
        }
        
        null
    }
    
    /**
     * Extract video from Google Motion Photo (MVIMG)
     * Google embeds MP4 after JPEG data with specific markers
     */
    private fun extractGoogleMotionPhoto(file: File): String? {
        RandomAccessFile(file, "r").use { raf ->
            // Look for MP4 signature (ftyp) after JPEG end marker (FFD9)
            val buffer = ByteArray(4)
            var foundJpegEnd = false
            var mp4StartOffset = -1L
            
            while (raf.filePointer < raf.length()) {
                val byte = raf.read()
                if (byte == -1) break
                
                // Look for JPEG end marker (0xFF 0xD9)
                if (!foundJpegEnd && byte == 0xFF) {
                    val next = raf.read()
                    if (next == 0xD9) {
                        foundJpegEnd = true
                        // Check for MP4 signature after JPEG
                        val pos = raf.filePointer
                        raf.read(buffer)
                        
                        // Look for "ftyp" (MP4 signature)
                        if (buffer.contentEquals(byteArrayOf(0x66, 0x74, 0x79, 0x70))) {
                            mp4StartOffset = pos - 4 // Account for size bytes before ftyp
                            break
                        }
                        raf.seek(pos)
                    }
                }
            }
            
            if (mp4StartOffset > 0) {
                // Extract MP4 to temp file
                return extractVideoToTempFile(file, mp4StartOffset, raf.length() - mp4StartOffset)
            }
        }
        
        return null
    }
    
    /**
     * Extract video from Samsung Motion Photo
     * Samsung uses a trailer with offset information or a marker
     */
    private fun extractSamsungMotionPhoto(file: File): String? {
        RandomAccessFile(file, "r").use { raf ->
            val length = raf.length()
            if (length < 32) return null
            
            // Try offset method (last 4 bytes)
            raf.seek(length - 4)
            val offsetBytes = ByteArray(4)
            raf.read(offsetBytes)
            
            val offset = ((offsetBytes[0].toInt() and 0xFF) shl 24) or
                        ((offsetBytes[1].toInt() and 0xFF) shl 16) or
                        ((offsetBytes[2].toInt() and 0xFF) shl 8) or
                        (offsetBytes[3].toInt() and 0xFF)
            
            if (offset > 0 && offset < length) {
                raf.seek(offset.toLong())
                val buffer = ByteArray(4)
                raf.read(buffer)
                if (buffer.contentEquals(byteArrayOf(0x66, 0x74, 0x79, 0x70))) {
                    return extractVideoToTempFile(file, offset.toLong(), length - offset - 4)
                }
            }
            
            // Try searching for "MotionPhoto_Data" marker (common in newer Samsung)
            // We search from the end for efficiency
            val searchRange = 512 * 1024 // Look in last 512KB
            val startSearch = maxOf(0L, length - searchRange)
            raf.seek(startSearch)
            val marker = "MotionPhoto_Data".toByteArray()
            val buffer = ByteArray(1024 * 64) // 64KB chunks
            
            var pos = startSearch
            while (pos < length) {
                val read = raf.read(buffer)
                if (read == -1) break
                
                val content = String(buffer, 0, read)
                val markerPos = content.indexOf("MotionPhoto_Data")
                if (markerPos != -1) {
                    // MP4 usually follows after some padding or offset
                    // In SEF, it's often a bit more complex, but this is a start
                    // Let's look for "ftyp" after the marker
                    val globalMarkerPos = pos + markerPos
                    raf.seek(globalMarkerPos)
                    
                    // Skip marker and search for next ftyp
                    val searchAfterMarker = ByteArray(4096)
                    val readAfter = raf.read(searchAfterMarker)
                    val contentAfter = String(searchAfterMarker, 0, readAfter)
                    val mp4Index = contentAfter.indexOf("ftyp")
                    if (mp4Index != -1) {
                        val mp4Start = globalMarkerPos + mp4Index - 4 // ftyp is at offset 4 of Atom
                        return extractVideoToTempFile(file, mp4Start, length - mp4Start)
                    }
                }
                pos += read - marker.size // Overlap to catch split markers
                raf.seek(pos)
            }
        }
        
        return null
    }
    
    /**
     * Extract video portion to temporary file
     */
    private fun extractVideoToTempFile(sourceFile: File, offset: Long, size: Long): String {
        val tempDir = File(sourceFile.parent, ".motion_cache")
        if (!tempDir.exists()) {
            tempDir.mkdirs()
        }
        
        val videoFile = File(tempDir, "${sourceFile.nameWithoutExtension}_video.mp4")
        
        // Only extract if not already cached
        if (!videoFile.exists() || videoFile.length() != size) {
            RandomAccessFile(sourceFile, "r").use { input ->
                input.seek(offset)
                videoFile.outputStream().use { output ->
                    val buffer = ByteArray(8192)
                    var remaining = size
                    
                    while (remaining > 0) {
                        val toRead = minOf(buffer.size.toLong(), remaining).toInt()
                        val read = input.read(buffer, 0, toRead)
                        if (read == -1) break
                        
                        output.write(buffer, 0, read)
                        remaining -= read
                    }
                }
            }
        }
        
        return videoFile.absolutePath
    }
}
