package com.gallerymvp.android.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.gallerymvp.android.data.AndroidMediaRepository
import com.gallerymvp.android.data.AndroidSettingsRepository
import com.gallerymvp.android.ui.assetlist.AssetListScreen
import com.gallerymvp.android.ui.discovery.DiscoveryScreen
import com.gallerymvp.android.ui.display.DisplayScreen
import com.gallerymvp.android.ui.settings.ManageFoldersScreen
import com.gallerymvp.presentation.assetlist.AssetListViewModel
import com.gallerymvp.presentation.discovery.DiscoveryViewModel
import com.gallerymvp.presentation.display.DisplayViewModel
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

sealed class Screen(val route: String) {
    data object Discovery : Screen("discovery")
    data object ManageFolders : Screen("manageFolders")
    data object AssetList : Screen("assetList/{folderPath}/{folderName}") {
        fun createRoute(folderPath: String, folderName: String): String {
            val encodedPath = URLEncoder.encode(folderPath, StandardCharsets.UTF_8.toString())
            val encodedName = URLEncoder.encode(folderName, StandardCharsets.UTF_8.toString())
            return "assetList/$encodedPath/$encodedName"
        }
    }
    data object Display : Screen("display/{folderPath}/{initialIndex}") {
        fun createRoute(folderPath: String, initialIndex: Int): String {
            val encodedPath = URLEncoder.encode(folderPath, StandardCharsets.UTF_8.toString())
            return "display/$encodedPath/$initialIndex"
        }
    }
}

@Composable
fun AppNavigation(
    navController: NavHostController = rememberNavController()
) {
    val context = LocalContext.current
    
    // Create repositories
    val mediaRepository = remember { AndroidMediaRepository(context) }
    val settingsRepository = remember { AndroidSettingsRepository(context) }
    
    androidx.compose.runtime.LaunchedEffect(Unit) {
        settingsRepository.syncVolumeWithDevice()
    }
    
    // Create ViewModels
    val discoveryViewModel = remember { DiscoveryViewModel(mediaRepository, settingsRepository) }
    val assetListViewModel = remember { AssetListViewModel(mediaRepository) }
    val displayViewModel = remember { DisplayViewModel(settingsRepository, mediaRepository) }
    val settingsViewModel = remember { com.gallerymvp.presentation.settings.SettingsViewModel(settingsRepository) }
    
    NavHost(
        navController = navController,
        startDestination = Screen.Discovery.route
    ) {
        composable(Screen.Discovery.route) {
            DiscoveryScreen(
                viewModel = discoveryViewModel,
                settingsViewModel = settingsViewModel,
                onFolderClick = { folder ->
                    navController.navigate(
                        Screen.AssetList.createRoute(folder.path, folder.name)
                    )
                },
                onSettingsClick = {
                    // Settings dialog is now internal to DiscoveryScreen
                },
                onManageAlbumsClick = {
                    navController.navigate(Screen.ManageFolders.route)
                }
            )
        }

        composable(Screen.ManageFolders.route) {
            ManageFoldersScreen(
                discoveryViewModel = discoveryViewModel,
                settingsViewModel = settingsViewModel,
                onBack = { navController.popBackStack() }
            )
        }
        
        composable(
            route = Screen.AssetList.route,
            arguments = listOf(
                navArgument("folderPath") { type = NavType.StringType },
                navArgument("folderName") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val folderPath = URLDecoder.decode(
                backStackEntry.arguments?.getString("folderPath") ?: "",
                StandardCharsets.UTF_8.toString()
            )
            val folderName = URLDecoder.decode(
                backStackEntry.arguments?.getString("folderName") ?: "",
                StandardCharsets.UTF_8.toString()
            )
            
            AssetListScreen(
                viewModel = assetListViewModel,
                settingsViewModel = settingsViewModel,
                discoveryViewModel = discoveryViewModel,
                folderPath = folderPath,
                folderName = folderName,
                onAssetClick = { index ->
                    navController.navigate(
                        Screen.Display.createRoute(folderPath, index)
                    )
                },
                onBack = {
                    navController.popBackStack()
                }
            )
        }
        
        composable(
            route = Screen.Display.route,
            arguments = listOf(
                navArgument("folderPath") { type = NavType.StringType },
                navArgument("initialIndex") { type = NavType.IntType }
            )
        ) { backStackEntry ->
            val folderPath = URLDecoder.decode(
                backStackEntry.arguments?.getString("folderPath") ?: "",
                StandardCharsets.UTF_8.toString()
            )
            val initialIndex = backStackEntry.arguments?.getInt("initialIndex") ?: 0
            
            val assets = assetListViewModel.assets.value
            val allFolders = discoveryViewModel.folders.value
            
            if (assets.isNotEmpty()) {
                DisplayScreen(
                    viewModel = displayViewModel,
                    settingsViewModel = settingsViewModel,
                    assets = assets,
                    allFolders = allFolders,
                    initialIndex = initialIndex,
                    onBack = {
                        navController.popBackStack()
                    }
                )
            }
        }
    }
}
