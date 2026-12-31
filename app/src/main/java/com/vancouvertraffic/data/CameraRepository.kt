package com.vancouvertraffic.data

import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class CameraRepository(
    private val api: VancouverCameraApi,
    private val cache: CameraCache
) {
    private val writeMutex = Mutex()

    private val _cameras = MutableStateFlow<List<TrafficCamera>>(emptyList())
    val cameras: StateFlow<List<TrafficCamera>> = _cameras.asStateFlow()

    private val _favorites = MutableStateFlow<Set<String>>(cache.readFavorites())
    val favorites: StateFlow<Set<String>> = _favorites.asStateFlow()

    suspend fun loadInitialAndRefresh(): Result<List<TrafficCamera>> {
        val cached = cache.readCachedCameras()
        if (cached.isNotEmpty() && _cameras.value.isEmpty()) {
            _cameras.value = cached
        }

        val (vanResult, driveBcResult) = coroutineScope {
            val vanDeferred = async { runCatching { api.fetchCameras() } }
            val driveBcDeferred = async { runCatching { api.fetchDriveBcCameras() } }
            vanDeferred.await() to driveBcDeferred.await()
        }

        if (vanResult.isFailure && driveBcResult.isFailure) {
            return if (_cameras.value.isNotEmpty()) {
                Result.success(_cameras.value)
            } else {
                Result.failure(
                    vanResult.exceptionOrNull()
                        ?: driveBcResult.exceptionOrNull()
                        ?: Exception("Unable to load cameras")
                )
            }
        }

        val cachedAnglesById = cached.associate { it.id to it.angles }
        val vancouverCameras = vanResult.getOrElse {
            cached.filter { it.source == CameraSource.VANCOUVER }
        }.map { cam ->
            val savedAngles = cachedAnglesById[cam.id].orEmpty()
            if (cam.angles.isEmpty() && savedAngles.isNotEmpty()) cam.copy(angles = savedAngles) else cam
        }

        val driveBcCameras = driveBcResult.getOrElse {
            cached.filter { it.source == CameraSource.DRIVEBC }
        }

        val merged = (vancouverCameras + driveBcCameras).sortedBy { it.name }
        writeMutex.withLock {
            _cameras.value = merged
            cache.writeCachedCameras(merged)
        }
        return Result.success(merged)
    }

    suspend fun loadAnglesForCamera(camera: TrafficCamera, forceRefresh: Boolean = false): Result<List<CameraAngle>> {
        // DriveBC cameras already include direct image URLs in their angles list
        if (camera.source == CameraSource.DRIVEBC || (!forceRefresh && camera.angles.isNotEmpty())) {
            return Result.success(camera.angles)
        }

        return runCatching {
            val angles = api.fetchCameraAngles(camera.pageUrl)
            if (angles.isNotEmpty()) {
                writeMutex.withLock {
                    val updated = _cameras.value.map { item ->
                        if (item.id == camera.id) item.copy(angles = angles) else item
                    }
                    _cameras.value = updated
                    cache.writeCachedCameras(updated)
                }
            }
            angles
        }
    }

    fun toggleFavorite(cameraId: String) {
        val current = _favorites.value
        val updated = if (cameraId in current) current - cameraId else current + cameraId
        _favorites.value = updated
        cache.writeFavorites(updated)
    }
}
