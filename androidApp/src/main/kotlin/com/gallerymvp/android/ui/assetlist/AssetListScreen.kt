package com.gallerymvp.android.ui.assetlist

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.gallerymvp.android.ui.components.LoadingAnimation
import com.gallerymvp.android.ui.settings.SettingsDialog
import com.gallerymvp.android.ui.settings.SettingsMode
import com.gallerymvp.domain.models.MediaAsset
import com.gallerymvp.presentation.assetlist.AssetListViewModel
import kotlinx.coroutines.launch

/**
 * Asset list screen showing media in a folder
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssetListScreen(
    viewModel: AssetListViewModel,
    settingsViewModel: com.gallerymvp.presentation.settings.SettingsViewModel,
    discoveryViewModel: com.gallerymvp.presentation.discovery.DiscoveryViewModel,
    folderPath: String,
    folderName: String,
    onAssetClick: (Int) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val assets by viewModel.assets.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isEndReached by viewModel.isEndReached.collectAsState()
    val folders by discoveryViewModel.folders.collectAsState()
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    
    val gridState = rememberLazyGridState()
    
    var showSettings by remember { mutableStateOf(false) }
    var showMathQuestionForSettings by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    
    // Load assets on first composition
    LaunchedEffect(folderPath) {
        viewModel.loadAssets(folderPath)
    }
    
    // Automatic pagination trigger
    // Trigger when user is near the end of the current list (e.g., 7 items from end)
    LaunchedEffect(gridState, assets.size) {
        snapshotFlow { 
            val visibleItems = gridState.layoutInfo.visibleItemsInfo
            visibleItems.lastOrNull()?.index 
        }.collect { lastVisibleIndex: Int? ->
            if (lastVisibleIndex != null) {
                val threshold = (assets.size - 7).coerceAtLeast(0)
                if (lastVisibleIndex >= threshold && !isLoading && !isEndReached) {
                    viewModel.loadMoreAssets()
                }
            }
        }
    }
    
    BackHandler {
        onBack()
    }
    
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(folderName) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showMathQuestionForSettings = true }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Settings"
                        )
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
            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(assets.size) { index ->
                    val asset = assets[index]
                    val settings by settingsViewModel.settings.collectAsState()
                    AssetThumbnailWithAutoplay(
                        asset = asset,
                        shouldAutoplay = false,
                        isMotionPhotoEnabled = settings.isMotionPhotoEnabled,
                        onClick = {
                            view.performHapticFeedback(android.view.HapticFeedbackConstants.CONTEXT_CLICK)
                            onAssetClick(index)
                        }
                    )
                }
                
                if (isLoading && assets.isNotEmpty()) {
                    item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp))
                        }
                    }
                }
            }
            
            if (isLoading && assets.isEmpty()) {
                LoadingAnimation()
            }
        }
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
            mode = SettingsMode.AssetList,
            viewModel = settingsViewModel,
            folders = folders,
            onDismiss = { showSettings = false },
            onExitApp = {
                // Not usually handled here, but available
            },
            snackbarHostState = snackbarHostState
        )
    }
}
