package com.gallerymvp.android.ui.discovery

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.zIndex
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import com.gallerymvp.android.ui.discovery.FolderCard
import com.gallerymvp.android.ui.components.LoadingAnimation
import com.gallerymvp.android.ui.components.MathQuestionDialog
import com.gallerymvp.domain.models.Folder
import com.gallerymvp.presentation.discovery.DiscoveryViewModel
import com.gallerymvp.presentation.settings.SettingsViewModel
import com.gallerymvp.utils.MathQuestionGenerator
import kotlinx.coroutines.launch

/**
 * Discovery screen showing folders containing media
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiscoveryScreen(
    viewModel: DiscoveryViewModel,
    settingsViewModel: SettingsViewModel,
    onFolderClick: (Folder) -> Unit,
    onSettingsClick: () -> Unit,
    onManageAlbumsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val folders by viewModel.folders.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val view = LocalView.current
    
    var showExitDialog by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showMathQuestionForSettings by remember { mutableStateOf(false) }
    var isReorderMode by remember { mutableStateOf(false) }
    var scrollToTopPending by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    
    val settings by settingsViewModel.settings.collectAsState()
    
    // Load folders on first composition
    LaunchedEffect(Unit) {
        viewModel.loadFolders()
        settingsViewModel.loadSettings()
    }
    
    // Support for orientation lock
    val activity = context as? Activity
    LaunchedEffect(settings.isOrientationLocked) {
        if (settings.isOrientationLocked) {
            activity?.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        } else {
            activity?.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }
    
    // Handle back press
    BackHandler {
        if (isReorderMode) {
            isReorderMode = false
        } else {
            showExitDialog = true
        }
    }
    
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { 
                    Text(if (isReorderMode) "Reorder Folders" else "GalleryMVP")
                },
                actions = {
                    if (isReorderMode) {
                        TextButton(onClick = { isReorderMode = false }) {
                            Text("DONE", color = MaterialTheme.colorScheme.primary)
                        }
                    } else {
                        IconButton(onClick = { showMathQuestionForSettings = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Settings")
                        }
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (isLoading) {
                LoadingAnimation()
            } else {
                val gridState = rememberLazyGridState()
                var draggingPath by remember { mutableStateOf<String?>(null) }
                var dragOffset by remember { mutableStateOf(Offset.Zero) }
                
                // The grid follows the first visible folder to its new position, so after a
                // shuffle it has to be sent back to the top once the new order is in place.
                LaunchedEffect(folders) {
                    if (scrollToTopPending) {
                        scrollToTopPending = false
                        gridState.scrollToItem(0)
                    }
                }
                
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(folders.size, key = { index -> folders[index].path }) { index ->
                        val folder = folders[index]
                        val isDragging = draggingPath == folder.path
                        
                        Box(
                            modifier = Modifier
                                .graphicsLayer {
                                    if (isDragging) {
                                        translationX = dragOffset.x
                                        translationY = dragOffset.y
                                        scaleX = 1.1f
                                        scaleY = 1.1f
                                        alpha = 0.9f
                                        shadowElevation = 8.dp.toPx()
                                    }
                                }
                                .zIndex(if (isDragging) 10f else 0f)
                                .pointerInput(isReorderMode, folder.path) {
                                    if (!isReorderMode) return@pointerInput
                                    
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = { 
                                            draggingPath = folder.path
                                            view.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
                                        },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            dragOffset += dragAmount
                                            
                                            val currentPath = draggingPath ?: return@detectDragGesturesAfterLongPress
                                            val currentIndex = folders.indexOfFirst { it.path == currentPath }
                                            if (currentIndex == -1) return@detectDragGesturesAfterLongPress
                                            
                                            val layoutInfo = gridState.layoutInfo
                                            val visibleItems = layoutInfo.visibleItemsInfo
                                            val draggedItem = visibleItems.find { it.index == currentIndex }
                                            
                                            if (draggedItem != null) {
                                                val centerX = draggedItem.offset.x + draggedItem.size.width / 2 + dragOffset.x
                                                val centerY = draggedItem.offset.y + draggedItem.size.height / 2 + dragOffset.y
                                                
                                                val targetItem = visibleItems.find { item ->
                                                    centerX > item.offset.x && centerX < item.offset.x + item.size.width &&
                                                    centerY > item.offset.y && centerY < item.offset.y + item.size.height
                                                }
                                                
                                                if (targetItem != null && targetItem.index != currentIndex) {
                                                    viewModel.swapFolders(currentIndex, targetItem.index)
                                                    dragOffset = Offset(
                                                        x = dragOffset.x + (draggedItem.offset.x - targetItem.offset.x),
                                                        y = dragOffset.y + (draggedItem.offset.y - targetItem.offset.y)
                                                    )
                                                }
                                            }
                                        },
                                        onDragEnd = {
                                            if (draggingPath != null) {
                                                scope.launch {
                                                    viewModel.reorderFolders(folders.map { it.path })
                                                }
                                            }
                                            draggingPath = null
                                            dragOffset = Offset.Zero
                                        },
                                        onDragCancel = {
                                            draggingPath = null
                                            dragOffset = Offset.Zero
                                        }
                                    )
                                }
                        ) {
                            FolderCard(
                                folder = folder,
                                onClick = {
                                    if (!isReorderMode) {
                                        view.performHapticFeedback(android.view.HapticFeedbackConstants.CONTEXT_CLICK)
                                        onFolderClick(folder)
                                    }
                                }
                            )
                            
                            if (isReorderMode && !isDragging) {
                                // Hint for reorder mode
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .background(Color.Black.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    
    if (showMathQuestionForSettings) {
        val mathQuestion = remember { MathQuestionGenerator.generate() }
        MathQuestionDialog(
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
        com.gallerymvp.android.ui.settings.SettingsDialog(
            mode = com.gallerymvp.android.ui.settings.SettingsMode.Discovery,
            viewModel = settingsViewModel,
            folders = folders,
            onDismiss = { showSettings = false },
            onStartReordering = {
                isReorderMode = true
                // Reorder the saved order, not a temporary shuffle
                scope.launch { viewModel.resetShuffle() }
            },
            onShuffle = {
                scrollToTopPending = true
                viewModel.shuffleFolders()
            },
            onManageAlbums = {
                showSettings = false
                onManageAlbumsClick()
            },
            onExitApp = {
                (context as? Activity)?.finish()
            },
            snackbarHostState = snackbarHostState
        )
    }
    
    // Exit confirmation with math question
    if (showExitDialog) {
        val mathQuestion = remember { MathQuestionGenerator.generate() }
        
        MathQuestionDialog(
            question = mathQuestion,
            onCorrect = {
                scope.launch {
                    snackbarHostState.showSnackbar("✅ Correct!")
                    (context as? Activity)?.finish()
                }
            },
            onWrong = {
                scope.launch {
                    snackbarHostState.showSnackbar("❌ Wrong answer")
                }
            },
            onDismiss = {
                showExitDialog = false
            }
        )
    }
}
