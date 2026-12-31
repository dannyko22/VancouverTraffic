package com.vancouvertraffic.ui.components

import com.vancouvertraffic.data.TrafficCamera
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CameraClustererTest {

    private val nearbyCameras = listOf(
        TrafficCamera(
            id = "TCM001",
            name = "Burrard & Pacific",
            latitude = 49.27698,
            longitude = -123.13241,
            pageUrl = "https://trafficcams.vancouver.ca/BurrardPacific4.htm"
        ),
        TrafficCamera(
            id = "TCM002",
            name = "Burrard & Davie",
            latitude = 49.27820,
            longitude = -123.13090,
            pageUrl = "https://trafficcams.vancouver.ca/BurrardDavie.htm"
        ),
        TrafficCamera(
            id = "TCM003",
            name = "Granville & Robson",
            latitude = 49.28200,
            longitude = -123.11900,
            pageUrl = "https://trafficcams.vancouver.ca/GranvilleRobson.htm"
        )
    )

    @Test
    fun cluster_groupsNearbyCamerasWhenZoomedOut() {
        val items = CameraClusterer.cluster(nearbyCameras, zoom = 11f)
        assertTrue(items.any { it is MapClusterItem.Cluster })
        val totalCount = items.sumOf {
            when (it) {
                is MapClusterItem.Cluster -> it.count
                is MapClusterItem.Single -> 1
            }
        }
        assertEquals(3, totalCount)
    }

    @Test
    fun cluster_unclustersAllWhenZoomedIn() {
        val items = CameraClusterer.cluster(nearbyCameras, zoom = 16f)
        assertEquals(3, items.size)
        assertTrue(items.all { it is MapClusterItem.Single })
    }

    @Test
    fun cluster_keepsSelectedCameraUnclustered() {
        val items = CameraClusterer.cluster(nearbyCameras, zoom = 10f, selectedCameraId = "TCM001")
        assertTrue(items.any { it is MapClusterItem.Single && it.camera.id == "TCM001" })
    }
}
