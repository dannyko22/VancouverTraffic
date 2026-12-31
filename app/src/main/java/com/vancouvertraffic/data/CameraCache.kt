package com.vancouvertraffic.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File

class CameraCache(private val context: Context) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val cacheFile: File
        get() = File(context.filesDir, CACHE_FILE_NAME)

    private val prefs by lazy {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    suspend fun readCachedCameras(): List<TrafficCamera> = withContext(Dispatchers.IO) {
        if (cacheFile.exists()) {
            runCatching {
                json.decodeFromString<List<TrafficCamera>>(cacheFile.readText())
            }.getOrNull()?.takeIf { it.isNotEmpty() }?.let { return@withContext it }
        }

        // Fallback to bundled offline seeds (City of Vancouver + DriveBC Lower Mainland)
        val vancouverSeed = runCatching {
            context.assets.open(VANCOUVER_SEED_ASSET).bufferedReader().use { it.readText() }
        }.mapCatching { VancouverCameraParser.parseOpenDataCameras(it) }
            .getOrDefault(emptyList())

        val driveBcSeed = runCatching {
            context.assets.open(DRIVEBC_SEED_ASSET).bufferedReader().use { it.readText() }
        }.mapCatching { DriveBcCameraParser.parseLowerMainlandCameras(it) }
            .getOrDefault(emptyList())

        (vancouverSeed + driveBcSeed).sortedBy { it.name }
    }

    suspend fun writeCachedCameras(cameras: List<TrafficCamera>) = withContext(Dispatchers.IO) {
        runCatching {
            cacheFile.writeText(json.encodeToString(cameras))
        }
    }

    fun readFavorites(): Set<String> {
        return prefs.getStringSet(KEY_FAVORITES, emptySet())?.toSet().orEmpty()
    }

    fun writeFavorites(ids: Set<String>) {
        prefs.edit().putStringSet(KEY_FAVORITES, ids).apply()
    }

    companion object {
        private const val CACHE_FILE_NAME = "cameras_cache_v2.json"
        private const val VANCOUVER_SEED_ASSET = "cameras_seed.json"
        private const val DRIVEBC_SEED_ASSET = "drivebc_seed.json"
        private const val PREFS_NAME = "vancouver_traffic_prefs"
        private const val KEY_FAVORITES = "favorite_camera_ids"
    }
}
