package com.gallerymvp.android.ui.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.ScreenLockRotation
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.gallerymvp.android.ui.components.MathQuestionDialog
import com.gallerymvp.domain.models.AppSettings
import com.gallerymvp.domain.models.Folder
import com.gallerymvp.presentation.settings.SettingsViewModel
import com.gallerymvp.utils.MathQuestionGenerator
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class SettingsMode {
    Discovery,
    AssetList,
    Display
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsDialog(
    mode: SettingsMode,
    viewModel: SettingsViewModel,
    folders: List<Folder>,
    onDismiss: () -> Unit,
    onExitApp: () -> Unit,
    onStartReordering: (() -> Unit)? = null,
    onShuffle: (() -> Unit)? = null,
    onManageAlbums: (() -> Unit)? = null,
    snackbarHostState: SnackbarHostState? = null,
    modifier: Modifier = Modifier
) {
    val settings by viewModel.settings.collectAsState()
    val scope = rememberCoroutineScope()
    
    // settings are reactive, no need for manual loadSettings in LaunchedEffect
    
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                
                // Volume Control Section
                // Saved on release only: the ceiling applies immediately, so saving while dragging
                // would pull the device volume down to the lowest point the slider passed.
                var maxVolume by remember(settings.maxVolume) { mutableFloatStateOf(settings.maxVolume) }
                SettingsSectionTitle(
                    title = "Max volume: ${(maxVolume * 100).roundToInt()}%",
                    icon = Icons.Default.VolumeUp
                )
                Slider(
                    value = maxVolume,
                    onValueChange = { maxVolume = it },
                    onValueChangeFinished = {
                        scope.launch {
                            viewModel.updateMaxVolume(maxVolume)
                        }
                    },
                    valueRange = 0f..1f
                )
                
                // Orientation Lock / Landscape Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.ScreenLockRotation, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "Landscape mode")
                    }
                    Switch(
                        checked = settings.isOrientationLocked,
                        onCheckedChange = {
                            scope.launch {
                                viewModel.toggleOrientationLock()
                            }
                        }
                    )
                }
                
                // Motion Photos Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.VolumeUp, contentDescription = null) // Using VolumeUp as placeholder icon if no Motion icon
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "Show Motion Pictures")
                    }
                    Switch(
                        checked = settings.isMotionPhotoEnabled,
                        onCheckedChange = {
                            scope.launch {
                                viewModel.updateSettings(settings.copy(isMotionPhotoEnabled = it))
                            }
                        }
                    )
                }
                
                if (mode == SettingsMode.Discovery) {
                    Divider()
                    
                    // Reorder Album Option
                    TextButton(
                        onClick = {
                            onStartReordering?.invoke()
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Start
                        ) {
                            Icon(Icons.Default.Sort, contentDescription = null, tint = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Reorder Album", color = Color.White)
                        }
                    }
                }

                if (mode == SettingsMode.Discovery) {
                    Divider()
                    
                    // Shuffle Album Option
                    TextButton(
                        onClick = {
                            onShuffle?.invoke()
                            onDismiss()
                        },
                        enabled = folders.size > 1,
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Start
                        ) {
                            Icon(Icons.Default.Shuffle, contentDescription = null, tint = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Shuffle Album", color = Color.White)
                        }
                    }
                }

                if (mode == SettingsMode.Discovery) {
                    Divider()
                    
                    // Hide Album Option
                    TextButton(
                        onClick = {
                            onManageAlbums?.invoke()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Start
                        ) {
                            Icon(Icons.Default.Block, contentDescription = null, tint = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Hide Album", color = Color.White)
                        }
                    }
                }
                
                Divider()
                
                // Exit App
                TextButton(
                    onClick = { onExitApp() },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Icon(Icons.Default.ExitToApp, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Close App")
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionTitle(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = Color.White)
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = Color.White)
    }
}
