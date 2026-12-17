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
import androidx.lifecycle.lifecycleScope
import com.gallerymvp.android.data.AndroidSettingsRepository
import com.gallerymvp.android.media.VolumeLimiter
import com.gallerymvp.android.navigation.AppNavigation
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private lateinit var volumeLimiter: VolumeLimiter
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        volumeLimiter = VolumeLimiter(this)
        val settingsRepository = AndroidSettingsRepository(this)
        lifecycleScope.launch {
            settingsRepository.settings
                .map { it.maxVolume }
                .distinctUntilChanged()
                .collect { volumeLimiter.maxVolume = it }
        }
        
        setContent {
            GalleryMVPTheme {
                RequestPermissionsAndShowApp()
            }
        }
    }
    
    override fun onStart() {
        super.onStart()
        volumeLimiter.start()
    }
    
    override fun onStop() {
        volumeLimiter.stop()
        super.onStop()
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val isDown = event.action == KeyEvent.ACTION_DOWN
        return when (event.keyCode) {
            KeyEvent.KEYCODE_VOLUME_UP -> {
                if (isDown) volumeLimiter.raise()
                true
            }
            KeyEvent.KEYCODE_VOLUME_DOWN -> {
                if (isDown) volumeLimiter.lower()
                true
            }
            else -> super.dispatchKeyEvent(event)
        }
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
