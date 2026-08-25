package com.gallerymvp.android

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import com.gallerymvp.android.navigation.AppNavigation
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Sync app volume with device volume on startup
        syncVolume()
        
        setContent {
            GalleryMVPTheme {
                RequestPermissionsAndShowApp()
            }
        }
    }
    
    private fun syncVolume() {
        val audioManager = getSystemService(android.content.Context.AUDIO_SERVICE) as android.media.AudioManager
        val currentVolume = audioManager.getStreamVolume(android.media.AudioManager.STREAM_MUSIC).toFloat()
        val maxVolume = audioManager.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC).toFloat()
        val volumePercent = currentVolume / maxVolume
        
        // We need to update the settings repository. Since we don't have easy access to it here,
        // we'll rely on the ViewModel to do it when it loads, OR we can do it here if we had DI.
        // For now, let's just make sure we capture it in the next few steps.
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode == KeyEvent.KEYCODE_VOLUME_UP || event.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
            // Block volume buttons completely as requested
            return true
        }
        return super.dispatchKeyEvent(event)
    }
}

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun RequestPermissionsAndShowApp() {
    val permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        listOf(
            Manifest.permission.READ_MEDIA_IMAGES,
            Manifest.permission.READ_MEDIA_VIDEO
        )
    } else {
        listOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    }
    
    val permissionsState = rememberMultiplePermissionsState(permissions)
    
    if (permissionsState.allPermissionsGranted) {
        AppNavigation()
    } else {
        // Request permissions
        androidx.compose.runtime.LaunchedEffect(Unit) {
            permissionsState.launchMultiplePermissionRequest()
        }
        
        // Show permission rationale
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Storage permissions are required to view photos and videos",
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}

@Composable
fun GalleryMVPTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) {
        darkColorScheme()
    } else {
        lightColorScheme()
    }
    
    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
