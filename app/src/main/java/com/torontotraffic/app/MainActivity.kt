package com.torontotraffic.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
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
import com.torontotraffic.app.ui.theme.BrandColors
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
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    CAMERAS("cameras", "Cameras", Icons.Filled.Videocam, Icons.Outlined.Videocam),
    MAP("map", "Traffic Map", Icons.Filled.Map, Icons.Outlined.Map),
    FAVORITES("favorites", "Favorites", Icons.Filled.Star, Icons.Outlined.StarBorder),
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
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            if (showMainChrome) {
                val title = when (currentRoute) {
                    TopLevelTab.MAP.route -> "Traffic Map"
                    TopLevelTab.FAVORITES.route -> "Favorites"
                    else -> "Toronto Traffic"
                }
                Column {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                        ),
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Surface(
                                    modifier = Modifier.size(32.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    color = BrandColors.Cobalt,
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Videocam,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleLarge,
                                )
                                if (uiState.cameras.isNotEmpty() && currentRoute == TopLevelTab.CAMERAS.route) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = BrandColors.LiveGreen.copy(alpha = 0.14f),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(6.dp)
                                                    .clip(CircleShape)
                                                    .background(BrandColors.LiveGreen),
                                            )
                                            Text(
                                                text = "${uiState.cameras.size} LIVE",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = BrandColors.LiveGreen,
                                            )
                                        }
                                    }
                                }
                            }
                        },
                        actions = {
                            IconButton(onClick = { viewModel.refreshImages() }) {
                                Icon(
                                    Icons.Default.Refresh,
                                    contentDescription = "Refresh camera feeds",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = { navController.navigate("about") }) {
                                Icon(
                                    Icons.Outlined.Info,
                                    contentDescription = "About",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        },
                    )
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                    )
                }
            }
        },
        bottomBar = {
            if (showMainChrome) {
                Column {
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                    )
                    AdMobBanner()
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                    )
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp,
                    ) {
                        TopLevelTab.entries.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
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
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                ),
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
                    corridors = uiState.corridors,
                    selectedCorridor = uiState.selectedCorridor,
                    favoriteIds = uiState.favoriteIds,
                    focusedCameraId = focusedMapCameraId,
                    refreshEpochMillis = uiState.refreshEpochMillis,
                    onSelectCorridor = viewModel::selectCorridor,
                    onOpenCamera = { cam -> navController.navigate("camera/${cam.id}") },
                    onToggleFavorite = viewModel::toggleFavorite,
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
