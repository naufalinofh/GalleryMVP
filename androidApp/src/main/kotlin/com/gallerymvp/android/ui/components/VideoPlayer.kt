package com.gallerymvp.android.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.ui.PlayerView
import com.gallerymvp.android.media.VideoPlayerManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

/**
 * Video player component with custom controls
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoPlayer(
    videoPath: String,
    isMuted: Boolean,
    volume: Float,
    onMuteToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val playerManager = remember { VideoPlayerManager(context) }
    var showControls by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(true) }
    var currentPosition by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    val isEnded by playerManager.isEnded.collectAsState()
    
    val scope = rememberCoroutineScope()
    // Initialize video
    LaunchedEffect(videoPath) {
        playerManager.setVideoSource(videoPath)
        playerManager.setMuted(isMuted)
        playerManager.setVolume(volume)
        playerManager.play()
    }
    
    // Update mute state
    LaunchedEffect(isMuted) {
        playerManager.setMuted(isMuted)
    }
    
    // Update volume
    LaunchedEffect(volume) {
        playerManager.setVolume(volume)
    }
    
    // Update position periodically
    LaunchedEffect(Unit) {
        while (isActive) {
            currentPosition = playerManager.getCurrentPosition()
            duration = playerManager.getDuration()
            delay(100)
        }
    }
    
    // Auto-hide controls
    LaunchedEffect(showControls) {
        if (showControls && isPlaying) {
            delay(3000)
            showControls = false
        }
    }
    
    // Cleanup
    DisposableEffect(Unit) {
        onDispose {
            playerManager.release()
        }
    }
    
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) {
                detectTapGestures {
                    if (showControls) {
                        // Tap when controls visible = toggle play/pause
                        isPlaying = !isPlaying
                        if (isPlaying) {
                            playerManager.play()
                        } else {
                            playerManager.pause()
                        }
                    } else {
                        // Tap when controls hidden = show controls
                        showControls = true
                    }
                }
            }
    ) {
        // ExoPlayer view
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = playerManager.player
                    useController = false // Use custom controls
                    setShowBuffering(PlayerView.SHOW_BUFFERING_ALWAYS)
                }
            },
            modifier = Modifier.fillMaxSize()
        )
        
        // Play/Pause overlay
        AnimatedVisibility(
            visible = (!isPlaying || isEnded) && showControls,
            modifier = Modifier.align(Alignment.Center),
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            if (isEnded) {
                // Replay button in the middle
                Box(
                    modifier = Modifier
                        .size(100.dp)
                        .background(Color.Black.copy(alpha = 0.4f), androidx.compose.foundation.shape.CircleShape)
                        .clickable {
                            playerManager.seekTo(0)
                            playerManager.play()
                            isPlaying = true
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Replay,
                        contentDescription = "Replay",
                        modifier = Modifier.size(60.dp),
                        tint = Color.White
                    )
                }
            } else {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Play",
                    modifier = Modifier.size(80.dp),
                    tint = Color.White.copy(alpha = 0.8f)
                )
            }
        }
        
        // Bottom controls (Timeline and Mute)
        AnimatedVisibility(
            visible = showControls,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Row(
                modifier = Modifier
                    .background(Color.Black.copy(alpha = 0.5f))
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .navigationBarsPadding(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = formatTime(currentPosition),
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall
                )
                
                Slider(
                    value = if (duration > 0) currentPosition.toFloat() else 0f,
                    onValueChange = { newPosition ->
                        playerManager.seekTo(newPosition.toLong())
                    },
                    valueRange = 0f..duration.toFloat().coerceAtLeast(1f),
                    modifier = Modifier.weight(1f),
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = Color.White,
                        inactiveTrackColor = Color.White.copy(alpha = 0.3f)
                    ),
                    // Use a smaller thumb to match progress bar better
                    thumb = {
                        SliderDefaults.Thumb(
                            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                            thumbSize = androidx.compose.ui.unit.DpSize(12.dp, 12.dp),
                            colors = SliderDefaults.colors(thumbColor = Color.White)
                        )
                    }
                )
                
                Text(
                    text = formatTime(duration),
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall
                )

                // Mute button integrated into controls to prevent overlap
                IconButton(
                    onClick = onMuteToggle,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = if (isMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                        contentDescription = if (isMuted) "Unmute" else "Mute",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

/**
 * Format milliseconds to MM:SS
 */
private fun formatTime(timeMs: Long): String {
    val totalSeconds = (timeMs / 1000).toInt()
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format("%02d:%02d", minutes, seconds)
}
