package com.gallerymvp.android.media

import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Manages ExoPlayer instance with custom volume control
 */
class VideoPlayerManager(context: Context) {
    
    private val _player: ExoPlayer = ExoPlayer.Builder(context).build()
    val player: ExoPlayer get() = _player
    
    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()
    
    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()
    
    private val _isEnded = MutableStateFlow(false)
    val isEnded: StateFlow<Boolean> = _isEnded.asStateFlow()
    
    private val _currentPosition = MutableStateFlow(0L)
    val currentPosition: StateFlow<Long> = _currentPosition.asStateFlow()
    
    private val _duration = MutableStateFlow(0L)
    val duration: StateFlow<Long> = _duration.asStateFlow()
    
    private var customVolume: Float = 0.5f
    private var isMuted: Boolean = true
    
    private val _playbackError = MutableStateFlow<String?>(null)
    val playbackError: StateFlow<String?> = _playbackError.asStateFlow()
    
    init {
        _player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _isPlaying.value = isPlaying
            }
            
            override fun onPlaybackStateChanged(playbackState: Int) {
                _isReady.value = playbackState == Player.STATE_READY
                _isEnded.value = playbackState == Player.STATE_ENDED
                if (playbackState == Player.STATE_READY) {
                    _duration.value = _player.duration
                    _playbackError.value = null
                }
            }

            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                _playbackError.value = "Playback error: ${error.message} (ErrorCode: ${error.errorCode})"
                android.util.Log.e("VideoPlayerManager", "ExoPlayer Error", error)
            }
        })
        
        // Set initial volume
        updateVolume()
    }
    
    fun setVideoSource(path: String) {
        _playbackError.value = null
        val uri = if (path.startsWith("content://")) {
            android.net.Uri.parse(path)
        } else {
            // For local paths, use fromFile to ensure proper scheme mapping
            android.net.Uri.fromFile(java.io.File(path))
        }
        val mediaItem = MediaItem.fromUri(uri)
        _player.setMediaItem(mediaItem)
        _player.prepare()
    }
    
    fun play() {
        _player.play()
    }
    
    fun pause() {
        _player.pause()
    }
    
    fun togglePlayPause() {
        if (_player.isPlaying) {
            pause()
        } else {
            play()
        }
    }
    
    fun seekTo(positionMs: Long) {
        _player.seekTo(positionMs)
    }
    
    fun setVolume(volume: Float) {
        customVolume = volume.coerceIn(0f, 1f)
        updateVolume()
    }
    
    fun setMuted(muted: Boolean) {
        isMuted = muted
        updateVolume()
    }
    
    private fun updateVolume() {
        val actualVolume = if (isMuted) 0f else customVolume
        _player.volume = actualVolume
    }
    
    fun getCurrentPosition(): Long = _player.currentPosition
    
    fun getDuration(): Long = _player.duration
    
    fun release() {
        _player.release()
    }
    
    fun updatePosition() {
        _currentPosition.value = _player.currentPosition
    }
}
