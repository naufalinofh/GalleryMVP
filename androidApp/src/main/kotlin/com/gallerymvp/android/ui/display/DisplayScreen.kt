package com.gallerymvp.android.ui.display

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.gallerymvp.android.ui.components.VideoPlayer
import com.gallerymvp.android.ui.settings.SettingsDialog
import com.gallerymvp.domain.models.Folder
import com.gallerymvp.domain.models.MediaAsset
import com.gallerymvp.domain.models.MediaType
import com.gallerymvp.presentation.display.DisplayViewModel
import com.gallerymvp.presentation.settings.SettingsViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Full-screen display for images and videos
 */
@Composable
fun DisplayScreen(
    viewModel: DisplayViewModel,
    settingsViewModel: SettingsViewModel,
    assets: List<MediaAsset>,
    allFolders: List<Folder>,
    initialIndex: Int,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pagerState = rememberPagerState(
        initialPage = initialIndex,
        pageCount = { assets.size }
    )
    val scope = rememberCoroutineScope()
    val isMuted by viewModel.isMuted.collectAsState()
    val settings by settingsViewModel.settings.collectAsState()
    
    var showSettings by remember { mutableStateOf(false) }
    var showMathQuestionForSettings by remember { mutableStateOf(false) }
    var topBarVisible by remember { mutableStateOf(true) }
    var motionVideoPath by remember { mutableStateOf<String?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    
    val context = androidx.compose.ui.platform.LocalContext.current
    val activity = context as? android.app.Activity
    
    // Initialize viewModel
    LaunchedEffect(Unit) {
        scope.launch {
            viewModel.initialize()
            settingsViewModel.loadSettings()
        }
    }
    
    // Support for Landscape Mode toggle in Display screen
    LaunchedEffect(settings.isOrientationLocked) {
        if (settings.isOrientationLocked) {
            activity?.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        } else {
            activity?.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }
    
    // Auto-hide top bar
    LaunchedEffect(topBarVisible) {
        if (topBarVisible) {
            delay(3000)
            topBarVisible = false
        }
    }
    
    // Update viewModel when page changes
    LaunchedEffect(pagerState.currentPage) {
        viewModel.setCurrentIndex(pagerState.currentPage)
        motionVideoPath = null // Stop motion when swiping
    }
    
    BackHandler {
        // Reset orientation when leaving display screen
        activity?.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        onBack()
    }
    
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = {
                        topBarVisible = !topBarVisible
                    }
                )
            }
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val asset = assets[page]
            
            when (asset.type) {
                is MediaType.Image, is MediaType.MotionPhoto -> {
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (motionVideoPath != null && pagerState.currentPage == page) {
                            // Play motion video as overlay
                            VideoPlayer(
                                videoPath = motionVideoPath!!,
                                isCurrentPage = true, // Only composed for the current page
                                isMuted = true, // Usually motion photos are played muted by default or with app volume
                                onMuteToggle = {
                                    scope.launch {
                                        viewModel.toggleMute()
                                    }
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                            
                            IconButton(
                                onClick = { motionVideoPath = null },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(16.dp)
                                    .background(Color.Black.copy(alpha = 0.4f), androidx.compose.foundation.shape.CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close Motion",
                                    tint = Color.White
                                )
                            }
                        } else {
                            // Display image
                            AsyncImage(
                                model = asset.path,
                                contentDescription = asset.displayName,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Fit
                            )
                            
                            if (settings.isMotionPhotoEnabled && asset.type is MediaType.MotionPhoto) {
                                // View motion photo button at bottom
                                Button(
                                    onClick = {
                                        scope.launch {
                                            motionVideoPath = viewModel.extractMotionVideo(asset.path)
                                        }
                                    },
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(bottom = 80.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color.Black.copy(alpha = 0.6f)
                                    ),
                                    shape = androidx.compose.foundation.shape.RoundedCornerShape(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("View motion photo")
                                }
                            }
                        }
                    }
                }
                is MediaType.Video -> {
                    // Video player with full controls
                    VideoPlayer(
                        videoPath = asset.path,
                        isCurrentPage = pagerState.currentPage == page,
                        isMuted = isMuted,
                        onMuteToggle = {
                            scope.launch {
                                viewModel.toggleMute()
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
        // Top Bar
        AnimatedVisibility(
            visible = topBarVisible,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.4f))
                    .padding(8.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.align(Alignment.CenterStart)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = Color.White
                    )
                }
                
                IconButton(
                    onClick = { showMathQuestionForSettings = true },
                    modifier = Modifier.align(Alignment.CenterEnd)
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Settings",
                        tint = Color.White
                    )
                }
            }
        }

        // Error handling for video
        val context = androidx.compose.ui.platform.LocalContext.current
        // This is a bit tricky as VideoPlayer is inside the pager. 
        // We'll rely on the SnackbarHost to show errors if we can pipe them.

        // Feedback Snackbar at bottom
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 16.dp)
        )
    }
    
    if (showMathQuestionForSettings) {
        val mathQuestion = remember { com.gallerymvp.utils.MathQuestionGenerator.generate() }
        com.gallerymvp.android.ui.components.MathQuestionDialog(
            question = mathQuestion,
            onCorrect = {
                showMathQuestionForSettings = false
                showSettings = true
                scope.launch {
                    snackbarHostState.showSnackbar("✅ Correct!")
                }
            },
            onWrong = {
                showMathQuestionForSettings = false
                scope.launch {
                    snackbarHostState.showSnackbar("❌ Wrong answer")
                }
            },
            onDismiss = { showMathQuestionForSettings = false }
        )
    }

    if (showSettings) {
        SettingsDialog(
            mode = com.gallerymvp.android.ui.settings.SettingsMode.Display,
            viewModel = settingsViewModel,
            folders = allFolders,
            onDismiss = { showSettings = false },
            onExitApp = { 
                activity?.finish()
            },
            snackbarHostState = snackbarHostState
        )
    }
}
