package com.vancouvertraffic.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.vancouvertraffic.data.CameraAngle
import com.vancouvertraffic.data.CameraRepository
import com.vancouvertraffic.data.CameraSource
import com.vancouvertraffic.data.TrafficCamera
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SourceFilter {
    ALL,
    DRIVEBC,
    VANCOUVER
}

data class TrafficUiState(
    val allCameras: List<TrafficCamera> = emptyList(),
    val visibleCameras: List<TrafficCamera> = emptyList(),
    val availableAreas: List<String> = emptyList(),
    val selectedArea: String? = null,
    val sourceFilter: SourceFilter = SourceFilter.ALL,
    val favorites: Set<String> = emptySet(),
    val searchQuery: String = "",
    val showFavoritesOnly: Boolean = false,
    val showTrafficLayer: Boolean = true,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
    val selectedCamera: TrafficCamera? = null,
    val selectedAngles: List<CameraAngle> = emptyList(),
    val selectedAngleIndex: Int = 0,
    val isLoadingAngles: Boolean = false,
    val anglesError: String? = null,
    val imageRefreshNonce: Long = 0L
)

private data class LocalUiControls(
    val searchQuery: String = "",
    val selectedArea: String? = null,
    val sourceFilter: SourceFilter = SourceFilter.ALL,
    val showFavoritesOnly: Boolean = false,
    val showTrafficLayer: Boolean = true,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
    val selectedCameraId: String? = null,
    val selectedAngles: List<CameraAngle> = emptyList(),
    val selectedAngleIndex: Int = 0,
    val isLoadingAngles: Boolean = false,
    val anglesError: String? = null,
    val imageRefreshNonce: Long = 0L
)

class TrafficViewModel(
    private val repository: CameraRepository
) : ViewModel() {

    private val controls = MutableStateFlow(LocalUiControls())
    private var angleLoadJob: Job? = null

    val uiState: StateFlow<TrafficUiState> = combine(
        repository.cameras,
        repository.favorites,
        controls
    ) { cameras, favorites, ctrl ->
        val query = ctrl.searchQuery.trim()
        val metroRegions = listOf(
            "North Shore",
            "Burnaby / New West",
            "Richmond / Delta",
            "Surrey / Langley",
            "Coquitlam / Tri-Cities"
        ).filter { region ->
            cameras.any { it.area?.startsWith(region, ignoreCase = true) == true }
        }
        val topVanAreas = cameras
            .filter { it.source == CameraSource.VANCOUVER }
            .mapNotNull { it.area }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(5)
            .map { it.key }
        val topAreas = metroRegions + topVanAreas

        val filtered = cameras.filter { cam ->
            val matchesFav = !ctrl.showFavoritesOnly || cam.id in favorites
            val matchesSource = when (ctrl.sourceFilter) {
                SourceFilter.ALL -> true
                SourceFilter.DRIVEBC -> cam.source == CameraSource.DRIVEBC
                SourceFilter.VANCOUVER -> cam.source == CameraSource.VANCOUVER
            }
            val matchesArea = ctrl.selectedArea == null ||
                cam.area.equals(ctrl.selectedArea, ignoreCase = true) ||
                (cam.area?.startsWith(ctrl.selectedArea, ignoreCase = true) == true)
            val matchesQuery = query.isEmpty() ||
                cam.name.contains(query, ignoreCase = true) ||
                (cam.area?.contains(query, ignoreCase = true) == true)
            matchesFav && matchesSource && matchesArea && matchesQuery
        }

        val selectedCamera = ctrl.selectedCameraId?.let { id ->
            cameras.firstOrNull { it.id == id }
        }

        TrafficUiState(
            allCameras = cameras,
            visibleCameras = filtered,
            availableAreas = topAreas,
            selectedArea = ctrl.selectedArea,
            sourceFilter = ctrl.sourceFilter,
            favorites = favorites,
            searchQuery = ctrl.searchQuery,
            showFavoritesOnly = ctrl.showFavoritesOnly,
            showTrafficLayer = ctrl.showTrafficLayer,
            isRefreshing = ctrl.isRefreshing,
            errorMessage = ctrl.errorMessage,
            selectedCamera = selectedCamera,
            selectedAngles = ctrl.selectedAngles,
            selectedAngleIndex = ctrl.selectedAngleIndex,
            isLoadingAngles = ctrl.isLoadingAngles,
            anglesError = ctrl.anglesError,
            imageRefreshNonce = ctrl.imageRefreshNonce
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TrafficUiState(isRefreshing = true)
    )

    init {
        refreshCameras()
    }

    fun refreshCameras() {
        viewModelScope.launch {
            controls.update { it.copy(isRefreshing = true, errorMessage = null) }
            val result = repository.loadInitialAndRefresh()
            controls.update { current ->
                current.copy(
                    isRefreshing = false,
                    errorMessage = result.exceptionOrNull()?.message
                )
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        controls.update { it.copy(searchQuery = query) }
    }

    fun selectSourceFilter(filter: SourceFilter) {
        controls.update { current ->
            val next = if (current.sourceFilter == filter && filter != SourceFilter.ALL) SourceFilter.ALL else filter
            current.copy(
                sourceFilter = next,
                selectedArea = null,
                showFavoritesOnly = false
            )
        }
    }

    fun selectArea(area: String?) {
        controls.update { current ->
            val next = if (current.selectedArea == area) null else area
            current.copy(
                selectedArea = next,
                sourceFilter = SourceFilter.ALL,
                showFavoritesOnly = false
            )
        }
    }

    fun toggleFavoritesFilter() {
        controls.update { current ->
            val nextFav = !current.showFavoritesOnly
            current.copy(
                showFavoritesOnly = nextFav,
                sourceFilter = if (nextFav) SourceFilter.ALL else current.sourceFilter,
                selectedArea = if (nextFav) null else current.selectedArea
            )
        }
    }

    fun toggleTrafficLayer() {
        controls.update { it.copy(showTrafficLayer = !it.showTrafficLayer) }
    }

    fun toggleFavorite(cameraId: String) {
        repository.toggleFavorite(cameraId)
    }

    fun selectCamera(camera: TrafficCamera) {
        angleLoadJob?.cancel()
        controls.update {
            it.copy(
                selectedCameraId = camera.id,
                selectedAngles = camera.angles,
                selectedAngleIndex = 0,
                isLoadingAngles = camera.angles.isEmpty(),
                anglesError = null,
                imageRefreshNonce = System.currentTimeMillis()
            )
        }
        loadAngles(camera, forceRefresh = false)
    }

    fun refreshSelectedCamera() {
        val camera = uiState.value.selectedCamera ?: return
        controls.update { it.copy(imageRefreshNonce = System.currentTimeMillis(), anglesError = null) }
        if (uiState.value.selectedAngles.isEmpty()) {
            loadAngles(camera, forceRefresh = true)
        }
    }

    fun selectAngle(index: Int) {
        controls.update {
            it.copy(
                selectedAngleIndex = index.coerceIn(0, (it.selectedAngles.size - 1).coerceAtLeast(0)),
                imageRefreshNonce = System.currentTimeMillis()
            )
        }
    }

    fun dismissCamera() {
        angleLoadJob?.cancel()
        controls.update {
            it.copy(
                selectedCameraId = null,
                selectedAngles = emptyList(),
                selectedAngleIndex = 0,
                isLoadingAngles = false,
                anglesError = null
            )
        }
    }

    fun dismissError() {
        controls.update { it.copy(errorMessage = null) }
    }

    private fun loadAngles(camera: TrafficCamera, forceRefresh: Boolean) {
        angleLoadJob = viewModelScope.launch {
            controls.update { it.copy(isLoadingAngles = true, anglesError = null) }
            val result = repository.loadAnglesForCamera(camera, forceRefresh = forceRefresh)
            controls.update { current ->
                if (current.selectedCameraId != camera.id) return@update current
                result.fold(
                    onSuccess = { angles ->
                        current.copy(
                            selectedAngles = angles,
                            selectedAngleIndex = 0,
                            isLoadingAngles = false,
                            anglesError = if (angles.isEmpty()) "No camera images found for this intersection." else null
                        )
                    },
                    onFailure = { error ->
                        current.copy(
                            isLoadingAngles = false,
                            anglesError = error.message ?: "Unable to load camera views."
                        )
                    }
                )
            }
        }
    }

    class Factory(private val repository: CameraRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TrafficViewModel(repository) as T
        }
    }
}
