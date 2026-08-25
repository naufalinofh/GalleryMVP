package com.gallerymvp.android.ui.assetlist

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.gallerymvp.android.media.VideoPlayerManager
import com.gallerymvp.domain.models.MediaAsset
import com.gallerymvp.domain.models.MediaType

/**
 * Asset thumbnail with video autoplay support
 */
@Composable
fun AssetThumbnailWithAutoplay(
    asset: MediaAsset,
    shouldAutoplay: Boolean,
    isMotionPhotoEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clickable(onClick = onClick)
    ) {
        when {
            asset.type is MediaType.Video && shouldAutoplay -> {
                // Autoplay video
                VideoThumbnailAutoplay(
                    videoPath = asset.path,
                    thumbnailPath = asset.thumbnailPath ?: asset.path,
                    modifier = Modifier.fillMaxSize()
                )
            }
            asset.type is MediaType.Video -> {
                // Video thumbnail with play icon
                AsyncImage(
                    model = asset.thumbnailPath ?: asset.path,
                    contentDescription = asset.displayName,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Video",
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(32.dp),
                    tint = Color.White
                )
            }
            else -> {
                // Image thumbnail (including motion photo)
                AsyncImage(
                    model = asset.thumbnailPath ?: asset.path,
                    contentDescription = asset.displayName,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                
                if (isMotionPhotoEnabled && asset.type is MediaType.MotionPhoto) {
                    // Motion badge
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                            .background(Color.Black.copy(alpha = 0.6f), androidx.compose.foundation.shape.RoundedCornerShape(4.dp))
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        androidx.compose.material3.Text(
                            text = "MOTION",
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoThumbnailAutoplay(
    videoPath: String,
    thumbnailPath: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val playerManager = remember { VideoPlayerManager(context) }
    val isReady by playerManager.isReady.collectAsState()
    
    LaunchedEffect(videoPath) {
        playerManager.setVideoSource(videoPath)
        playerManager.setMuted(true) // Always muted in thumbnail
        playerManager.play()
    }
    
    DisposableEffect(Unit) {
        onDispose {
            playerManager.release()
        }
    }
    
    Box(
        modifier = modifier.background(Color.Black)
    ) {
        // Show thumbnail as background to avoid black box before video starts
        AsyncImage(
            model = thumbnailPath,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        
        // Fading in the video player only when truly ready to avoid any black box flash
        androidx.compose.animation.AnimatedVisibility(
            visible = isReady,
            enter = androidx.compose.animation.fadeIn(),
            exit = androidx.compose.animation.fadeOut()
        ) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        player = playerManager.player
                        useController = false
                        setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
