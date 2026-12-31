package com.vancouvertraffic.ui.components

import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.vancouvertraffic.data.TrafficCamera
import kotlin.math.PI
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin

sealed interface MapClusterItem {
    val id: String
    val position: LatLng

    data class Single(val camera: TrafficCamera) : MapClusterItem {
        override val id: String = "cam_${camera.id}"
        override val position: LatLng = LatLng(camera.latitude, camera.longitude)
    }

    data class Cluster(
        override val id: String,
        override val position: LatLng,
        val cameras: List<TrafficCamera>,
        val bounds: LatLngBounds
    ) : MapClusterItem {
        val count: Int get() = cameras.size
    }
}

object CameraClusterer {
    // Above this zoom level, always show individual camera pins
    private const val MAX_CLUSTER_ZOOM = 15.2f

    /**
     * Groups nearby cameras using a fast Web Mercator screen-space grid so markers
     * automatically merge into clean count badges when zoomed out and split smoothly
     * as the user zooms in.
     */
    fun cluster(
        cameras: List<TrafficCamera>,
        zoom: Float,
        selectedCameraId: String? = null,
        gridSizeDp: Float = 54f
    ): List<MapClusterItem> {
        if (cameras.isEmpty()) return emptyList()
        if (zoom >= MAX_CLUSTER_ZOOM) {
            return cameras.map { MapClusterItem.Single(it) }
        }

        val worldSize = 256.0 * 2.0.pow(zoom.toDouble().coerceIn(2.0, 20.0))
        val cellSize = gridSizeDp.toDouble()

        val result = ArrayList<MapClusterItem>()
        val buckets = LinkedHashMap<Pair<Long, Long>, MutableList<TrafficCamera>>()

        for (camera in cameras) {
            // Keep the currently selected camera unclustered so its active pin stays visible
            if (camera.id == selectedCameraId) {
                result.add(MapClusterItem.Single(camera))
                continue
            }
            val px = lonToWorldX(camera.longitude, worldSize)
            val py = latToWorldY(camera.latitude, worldSize)
            val key = (px / cellSize).toLong() to (py / cellSize).toLong()
            buckets.getOrPut(key) { ArrayList() }.add(camera)
        }

        for ((key, group) in buckets) {
            if (group.size == 1) {
                result.add(MapClusterItem.Single(group[0]))
            } else {
                var sumLat = 0.0
                var sumLon = 0.0
                val boundsBuilder = LatLngBounds.Builder()
                for (cam in group) {
                    sumLat += cam.latitude
                    sumLon += cam.longitude
                    boundsBuilder.include(LatLng(cam.latitude, cam.longitude))
                }
                val center = LatLng(sumLat / group.size, sumLon / group.size)
                result.add(
                    MapClusterItem.Cluster(
                        id = "cluster_${key.first}_${key.second}_${group.size}",
                        position = center,
                        cameras = group,
                        bounds = boundsBuilder.build()
                    )
                )
            }
        }

        return result
    }

    private fun lonToWorldX(lon: Double, worldSize: Double): Double {
        return (lon + 180.0) / 360.0 * worldSize
    }

    private fun latToWorldY(lat: Double, worldSize: Double): Double {
        val clamped = lat.coerceIn(-85.05112878, 85.05112878)
        val sinLat = sin(clamped * PI / 180.0)
        val y = 0.5 - ln((1.0 + sinLat) / (1.0 - sinLat)) / (4.0 * PI)
        return y * worldSize
    }
}
