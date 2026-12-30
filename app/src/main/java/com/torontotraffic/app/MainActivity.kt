package com.torontotraffic.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.torontotraffic.app.ui.TrafficViewModel
import com.torontotraffic.app.ui.components.AdMobBanner
import com.torontotraffic.app.ui.screens.AboutScreen
import com.torontotraffic.app.ui.screens.CameraDetailScreen
import com.torontotraffic.app.ui.screens.CamerasScreen
import com.torontotraffic.app.ui.screens.FavoritesScreen
import com.torontotraffic.app.ui.screens.TrafficMapScreen
import com.torontotraffic.app.ui.theme.TorontoTrafficTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TorontoTrafficTheme {
                TorontoTrafficRoot()
            }
        }
    }
}

private enum class TopLevelTab(
    val route: String,
    val label: String,
    val icon: ImageVector,
) {
    CAMERAS("cameras", "Cameras", Icons.Default.Videocam),
    MAP("map", "Traffic Map", Icons.Default.Map),
    FAVORITES("favorites", "Favorites", Icons.Default.Star),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TorontoTrafficRoot(
    viewModel: TrafficViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    var focusedMapCameraId by remember { mutableStateOf<String?>(null) }

    val topLevelRoutes = remember { TopLevelTab.entries.map { it.route }.toSet() }
    val showMainChrome = currentRoute in topLevelRoutes

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            if (showMainChrome) {
                val title = when (currentRoute) {
                    TopLevelTab.MAP.route -> "Traffic Map"
                    TopLevelTab.FAVORITES.route -> "Favorite Cameras"
                    else -> "Toronto Traffic"
                }
                TopAppBar(
                    title = { Text(title) },
                    actions = {
                        IconButton(onClick = { viewModel.refreshImages() }) {
                            Icon(Icons.Default.Refresh, contentDescription = "Refresh camera feeds")
                        }
                        IconButton(onClick = { navController.navigate("about") }) {
                            Icon(Icons.Default.Info, contentDescription = "About")
                        }
                    },
                )
            }
        },
        bottomBar = {
            if (showMainChrome) {
                Column {
                    AdMobBanner()
                    NavigationBar {
                        TopLevelTab.entries.forEach { tab ->
                            NavigationBarItem(
                                selected = currentRoute == tab.route,
                                onClick = {
                                    if (tab == TopLevelTab.MAP) {
                                        focusedMapCameraId = null
                                    }
                                    navController.navigate(tab.route) {
                                        popUpTo(TopLevelTab.CAMERAS.route) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                            )
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = TopLevelTab.CAMERAS.route,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(TopLevelTab.CAMERAS.route) {
                CamerasScreen(
                    uiState = uiState,
                    onSelectCorridor = viewModel::selectCorridor,
                    onSearchQueryChange = viewModel::updateSearchQuery,
                    onRefresh = viewModel::refreshCatalog,
                    onCameraClick = { cam -> navController.navigate("camera/${cam.id}") },
                    onToggleFavorite = viewModel::toggleFavorite,
                )
            }
            composable(TopLevelTab.MAP.route) {
                TrafficMapScreen(
                    cameras = uiState.filteredCameras,
                    focusedCameraId = focusedMapCameraId,
                    refreshEpochMillis = uiState.refreshEpochMillis,
                    onOpenCamera = { cam -> navController.navigate("camera/${cam.id}") },
                )
            }
            composable(TopLevelTab.FAVORITES.route) {
                FavoritesScreen(
                    favoriteCameras = uiState.favoriteCameras,
                    refreshEpochMillis = uiState.refreshEpochMillis,
                    onCameraClick = { cam -> navController.navigate("camera/${cam.id}") },
                    onToggleFavorite = viewModel::toggleFavorite,
                )
            }
            composable(
                route = "camera/{cameraId}",
                arguments = listOf(navArgument("cameraId") { type = NavType.StringType }),
            ) { entry ->
                val cameraId = entry.arguments?.getString("cameraId").orEmpty()
                val camera = viewModel.findCamera(cameraId)
                if (camera != null) {
                    CameraDetailScreen(
                        camera = camera,
                        isFavorite = camera.id in uiState.favoriteIds,
                        onBack = { navController.popBackStack() },
                        onToggleFavorite = { viewModel.toggleFavorite(camera.id) },
                        onViewOnMap = {
                            focusedMapCameraId = camera.id
                            navController.navigate(TopLevelTab.MAP.route) {
                                popUpTo(TopLevelTab.CAMERAS.route) { saveState = true }
                                launchSingleTop = true
                            }
                        },
                    )
                }
            }
            composable("about") {
                AboutScreen(onBack = { navController.popBackStack() })
            }
        }
    }
}
