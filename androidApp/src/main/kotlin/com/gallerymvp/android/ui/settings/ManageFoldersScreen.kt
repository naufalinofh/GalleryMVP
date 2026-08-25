package com.gallerymvp.android.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Block
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.gallerymvp.android.ui.components.LoadingAnimation
import com.gallerymvp.domain.models.Folder
import com.gallerymvp.presentation.discovery.DiscoveryViewModel
import com.gallerymvp.presentation.settings.SettingsViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManageFoldersScreen(
    discoveryViewModel: DiscoveryViewModel,
    settingsViewModel: SettingsViewModel,
    onBack: () -> Unit
) {
    val folders by discoveryViewModel.allFolders.collectAsState()
    val settings by settingsViewModel.settings.collectAsState()
    val isLoading by discoveryViewModel.isLoading.collectAsState()
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Hide Album") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (isLoading && folders.isEmpty()) {
                LoadingAnimation()
            } else {
                val listState = rememberLazyListState()
                var draggingPath by remember { mutableStateOf<String?>(null) }
                var dragOffset by remember { mutableStateOf(Offset.Zero) }
                
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(folders.size, key = { index -> folders[index].path }) { index ->
                        val folder = folders[index]
                        val isHidden = settings.hiddenFolderPaths.contains(folder.path)
                        val isDragging = draggingPath == folder.path
                        
                        Box(
                            modifier = Modifier
                                .graphicsLayer {
                                    if (isDragging) {
                                        translationY = dragOffset.y
                                        scaleX = 1.05f
                                        scaleY = 1.05f
                                        alpha = 0.9f
                                        shadowElevation = 8.dp.toPx()
                                    }
                                }
                                .zIndex(if (isDragging) 10f else 0f)
                                .pointerInput(folder.path) {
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
                                            
                                            val layoutInfo = listState.layoutInfo
                                            val visibleItems = layoutInfo.visibleItemsInfo
                                            val draggedItem = visibleItems.find { it.index == currentIndex }
                                            
                                            if (draggedItem != null) {
                                                val centerY = draggedItem.offset + draggedItem.size / 2 + dragOffset.y
                                                
                                                val targetItem = visibleItems.find { item ->
                                                    centerY > item.offset && centerY < item.offset + item.size
                                                }
                                                
                                                if (targetItem != null && targetItem.index != currentIndex) {
                                                    discoveryViewModel.swapFolders(currentIndex, targetItem.index)
                                                    dragOffset = Offset(
                                                        x = 0f,
                                                        y = dragOffset.y + (draggedItem.offset - targetItem.offset)
                                                    )
                                                }
                                            }
                                        },
                                        onDragEnd = {
                                            if (draggingPath != null) {
                                                scope.launch {
                                                    discoveryViewModel.reorderFolders(folders.map { it.path })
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
                            FolderManageItem(
                                folder = folder,
                                isVisible = !isHidden,
                                onToggle = {
                                    scope.launch {
                                        discoveryViewModel.toggleFolderVisibility(folder.path, isHidden)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FolderManageItem(
    folder: Folder,
    isVisible: Boolean,
    onToggle: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isVisible) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f) 
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)
        )
    ) {
        Row(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Album Preview
            AsyncImage(
                model = folder.coverImagePath,
                contentDescription = null,
                modifier = Modifier
                    .size(80.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Gray.copy(alpha = 0.2f)),
                contentScale = ContentScale.Crop
            )
            
            Spacer(modifier = Modifier.width(16.dp))
            
            // Name and Details
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = folder.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isVisible) Color.Unspecified else Color.Gray
                )
                Text(
                    text = "${folder.mediaCount} items",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray
                )
                if (!isVisible) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Block, 
                            contentDescription = null, 
                            modifier = Modifier.size(12.dp),
                            tint = Color.Gray
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Hidden",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.Gray
                        )
                    }
                }
            }
            
            // Toggle
            Switch(
                checked = isVisible,
                onCheckedChange = { onToggle() },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.primary,
                    checkedTrackColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        }
    }
}
