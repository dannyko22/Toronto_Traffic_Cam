package com.torontotraffic.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.torontotraffic.app.data.CameraRepository
import com.torontotraffic.app.data.FavoritesStore
import com.torontotraffic.app.data.TrafficCamera
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TrafficUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val cameras: List<TrafficCamera> = emptyList(),
    val favoriteIds: Set<String> = emptySet(),
    val selectedCorridor: String = ALL_CORRIDORS,
    val searchQuery: String = "",
    val isOfflineFallback: Boolean = false,
    val hasProvincialHighways: Boolean = false,
    val warningMessage: String? = null,
    val refreshEpochMillis: Long = System.currentTimeMillis(),
) {
    val corridors: List<Pair<String, Int>>
        get() {
            val counts = linkedMapOf<String, Int>()
            counts[ALL_CORRIDORS] = cameras.size
            cameras.forEach { cam ->
                counts[cam.corridor] = (counts[cam.corridor] ?: 0) + 1
            }
            return counts.entries.map { it.key to it.value }
        }

    val filteredCameras: List<TrafficCamera>
        get() {
            val q = searchQuery.trim().lowercase()
            return cameras.filter { cam ->
                val matchesCorridor = selectedCorridor == ALL_CORRIDORS || cam.corridor == selectedCorridor
                val matchesQuery = q.isEmpty() ||
                    cam.name.lowercase().contains(q) ||
                    cam.corridor.lowercase().contains(q) ||
                    cam.number.lowercase().contains(q)
                matchesCorridor && matchesQuery
            }
        }

    val favoriteCameras: List<TrafficCamera>
        get() = cameras.filter { it.id in favoriteIds }

    companion object {
        const val ALL_CORRIDORS = "All"
    }
}

class TrafficViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = CameraRepository(application.applicationContext)
    private val favoritesStore = FavoritesStore(application.applicationContext)

    private val _uiState = MutableStateFlow(TrafficUiState())
    val uiState: StateFlow<TrafficUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            favoritesStore.favoriteIds.collect { ids ->
                _uiState.update { it.copy(favoriteIds = ids) }
            }
        }
        loadCameras(initial = true)
    }

    fun refreshCatalog() {
        loadCameras(initial = false)
    }

    fun refreshImages() {
        _uiState.update { it.copy(refreshEpochMillis = System.currentTimeMillis()) }
    }

    fun selectCorridor(corridor: String) {
        _uiState.update { it.copy(selectedCorridor = corridor) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun toggleFavorite(cameraId: String) {
        viewModelScope.launch {
            favoritesStore.toggleFavorite(cameraId)
        }
    }

    fun findCamera(cameraId: String): TrafficCamera? =
        _uiState.value.cameras.firstOrNull { it.id == cameraId }

    private fun loadCameras(initial: Boolean) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = initial && it.cameras.isEmpty(),
                    isRefreshing = !initial,
                )
            }
            val result = repository.loadCameras()
            _uiState.update {
                it.copy(
                    isLoading = false,
                    isRefreshing = false,
                    cameras = result.cameras,
                    isOfflineFallback = result.isOfflineFallback,
                    hasProvincialHighways = result.hasProvincialHighways,
                    warningMessage = result.warningMessage,
                    refreshEpochMillis = System.currentTimeMillis(),
                )
            }
        }
    }
}
