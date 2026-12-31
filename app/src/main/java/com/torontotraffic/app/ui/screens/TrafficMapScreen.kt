package com.torontotraffic.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Traffic
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil3.compose.AsyncImage
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.clustering.ClusterItem
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.MapsComposeExperimentalApi
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.clustering.Clustering
import com.google.maps.android.compose.rememberCameraPositionState
import com.torontotraffic.app.BuildConfig
import com.torontotraffic.app.data.CameraSource
import com.torontotraffic.app.data.TrafficCamera
import com.torontotraffic.app.ui.components.MapMarkerIcons
import com.torontotraffic.app.ui.theme.BrandColors
import kotlinx.coroutines.launch

private val TORONTO_CENTER = LatLng(43.6532, -79.3832)

private data class CameraClusterItem(
    val camera: TrafficCamera,
    val isFavorite: Boolean,
) : ClusterItem {
    override fun getPosition(): LatLng = LatLng(camera.latitude, camera.longitude)
    override fun getTitle(): String = camera.name
    override fun getSnippet(): String = camera.corridor
    override fun getZIndex(): Float = if (isFavorite) 2f else 1f
}

@OptIn(MapsComposeExperimentalApi::class)
@Composable
fun TrafficMapScreen(
    cameras: List<TrafficCamera>,
    corridors: List<Pair<String, Int>>,
    selectedCorridor: String,
    favoriteIds: Set<String>,
    focusedCameraId: String?,
    refreshEpochMillis: Long,
    onSelectCorridor: (String) -> Unit,
    onOpenCamera: (TrafficCamera) -> Unit,
    onToggleFavorite: (String) -> Unit,
) {
    if (BuildConfig.MAPS_API_KEY.isBlank()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Card(shape = RoundedCornerShape(18.dp)) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Google Maps API Key Required",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = "Add MAPS_API_KEY=your_key to local.properties and rebuild to display the interactive Toronto traffic map.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        return
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION,
            ) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                ) == PackageManager.PERMISSION_GRANTED,
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        hasLocationPermission = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
    }

    var trafficEnabled by remember { mutableStateOf(true) }
    var selectedCamera by remember(focusedCameraId, cameras) {
        mutableStateOf(cameras.firstOrNull { it.id == focusedCameraId })
    }

    val clusterItems = remember(cameras, favoriteIds) {
        cameras.map { cam ->
            CameraClusterItem(camera = cam, isFavorite = cam.id in favoriteIds)
        }
    }

    val initialTarget = selectedCamera?.let { LatLng(it.latitude, it.longitude) } ?: TORONTO_CENTER
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(
            initialTarget,
            if (selectedCamera != null) 14f else 11.2f,
        )
    }

    LaunchedEffect(focusedCameraId) {
        val target = cameras.firstOrNull { it.id == focusedCameraId } ?: return@LaunchedEffect
        selectedCamera = target
        cameraPositionState.animate(
            CameraUpdateFactory.newLatLngZoom(LatLng(target.latitude, target.longitude), 14.5f),
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState,
            properties = MapProperties(
                isTrafficEnabled = trafficEnabled,
                isMyLocationEnabled = hasLocationPermission,
            ),
            uiSettings = MapUiSettings(
                zoomControlsEnabled = false,
                myLocationButtonEnabled = false,
                compassEnabled = false,
            ),
            onMapClick = { selectedCamera = null },
        ) {
            Clustering(
                items = clusterItems,
                onClusterClick = { cluster ->
                    val nextZoom = (cameraPositionState.position.zoom + 2.2f).coerceAtMost(16f)
                    scope.launch {
                        cameraPositionState.animate(
                            CameraUpdateFactory.newLatLngZoom(cluster.position, nextZoom),
                        )
                    }
                    true
                },
                onClusterItemClick = { item ->
                    selectedCamera = item.camera
                    scope.launch {
                        cameraPositionState.animate(
                            CameraUpdateFactory.newLatLng(item.position),
                        )
                    }
                    true
                },
                clusterContent = { cluster ->
                    val count = cluster.size
                    val badgeSize = when {
                        count >= 100 -> 46.dp
                        count >= 25 -> 40.dp
                        else -> 35.dp
                    }
                    val bgColor = when {
                        count >= 50 -> BrandColors.Slate900
                        else -> BrandColors.Cobalt
                    }
                    Box(
                        modifier = Modifier
                            .size(badgeSize)
                            .clip(CircleShape)
                            .background(bgColor.copy(alpha = 0.94f))
                            .border(2.5.dp, Color.White, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = count.toString(),
                            color = Color.White,
                            fontSize = if (count >= 100) 12.sp else 13.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                },
                clusterItemContent = { item ->
                    val bg = when {
                        item.isFavorite -> BrandColors.FavoriteGold
                        item.camera.source == CameraSource.ONTARIO_511 -> BrandColors.Cobalt
                        else -> BrandColors.Slate900
                    }
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(bg)
                            .border(2.dp, Color.White, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Videocam,
                            contentDescription = item.camera.name,
                            tint = Color.White,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                },
            )

            // Highlighted emerald marker on top for whichever camera is currently selected
            selectedCamera?.let { active ->
                Marker(
                    state = MarkerState(position = LatLng(active.latitude, active.longitude)),
                    icon = MapMarkerIcons.get(context, MapMarkerIcons.MarkerStyle.SELECTED),
                    zIndex = 10f,
                    onClick = { true },
                )
            }
        }

        // Floating corridor filter bar over the map
        CorridorFilterRow(
            corridors = corridors,
            selectedCorridor = selectedCorridor,
            onSelectCorridor = onSelectCorridor,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 8.dp),
        )

        // Floating map controls on the right, cleanly below the filter bar
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 60.dp, end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.End,
        ) {
            Surface(
                onClick = { trafficEnabled = !trafficEnabled },
                shape = RoundedCornerShape(50),
                color = if (trafficEnabled) {
                    BrandColors.Slate900
                } else {
                    MaterialTheme.colorScheme.surface
                },
                shadowElevation = 4.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(
                                if (trafficEnabled) BrandColors.LiveGreen else BrandColors.Slate400,
                            ),
                    )
                    Icon(
                        imageVector = Icons.Default.Traffic,
                        contentDescription = "Toggle traffic layer",
                        tint = if (trafficEnabled) Color.White else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(17.dp),
                    )
                    Text(
                        text = if (trafficEnabled) "Traffic" else "Traffic Off",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (trafficEnabled) Color.White else MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            Surface(
                onClick = {
                    if (!hasLocationPermission) {
                        permissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_COARSE_LOCATION,
                                Manifest.permission.ACCESS_FINE_LOCATION,
                            ),
                        )
                    } else {
                        scope.launch {
                            cameraPositionState.animate(
                                CameraUpdateFactory.newLatLngZoom(TORONTO_CENTER, 11.5f),
                            )
                        }
                    }
                },
                modifier = Modifier.size(44.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 4.dp,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.MyLocation,
                        contentDescription = "Center map",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        // Subtle compact legend when no camera preview card is open
        if (selectedCamera == null) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 12.dp, bottom = 14.dp),
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                shadowElevation = 3.dp,
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LegendDot(color = BrandColors.Cobalt, label = "Highway")
                    LegendDot(color = BrandColors.Slate900, label = "City")
                    LegendDot(color = BrandColors.FavoriteGold, label = "Saved")
                }
            }
        }

        selectedCamera?.let { cam ->
            val isFavorite = cam.id in favoriteIds
            Card(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(12.dp)
                    .clickable { onOpenCamera(cam) },
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AsyncImage(
                            model = cam.imageUrlWithCacheBust(refreshEpochMillis),
                            contentDescription = cam.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(width = 122.dp, height = 80.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = cam.corridor,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = cam.name,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = cam.source.displayName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            IconButton(
                                onClick = { selectedCamera = null },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Dismiss",
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            IconButton(
                                onClick = { onToggleFavorite(cam.id) },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                    contentDescription = "Toggle favorite",
                                    tint = if (isFavorite) {
                                        BrandColors.FavoriteGold
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { onOpenCamera(cam) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text("Open Live Feed & Views")
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
