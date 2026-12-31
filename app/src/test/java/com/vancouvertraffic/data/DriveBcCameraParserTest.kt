package com.vancouvertraffic.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DriveBcCameraParserTest {

    @Test
    fun parseLowerMainlandCameras_groupsAnglesAndFiltersOutsideRegion() {
        val sampleJson = """
            [
              {
                "id": 1128,
                "name": "Hwy 1 at 200 Street - E",
                "orientation": "E",
                "group": 1126,
                "highway": "1",
                "highway_description": "Fraser Valley",
                "is_on": true,
                "should_appear": true,
                "location": { "coordinates": [-122.668847, 49.164026] },
                "links": { "imageDisplay": "/images/1128.jpg?t=12345" }
              },
              {
                "id": 1129,
                "name": "Hwy 1 at 200 Street - W",
                "orientation": "W",
                "group": 1126,
                "highway": "1",
                "highway_description": "Fraser Valley",
                "is_on": true,
                "should_appear": true,
                "location": { "coordinates": [-122.668847, 49.164026] },
                "links": { "imageDisplay": "/images/1129.jpg?t=12345" }
              },
              {
                "id": 9999,
                "name": "Kamloops Hwy 1 - E",
                "orientation": "E",
                "group": 9999,
                "highway": "1",
                "is_on": true,
                "should_appear": true,
                "location": { "coordinates": [-120.3273, 50.6745] }
              },
              {
                "id": 7777,
                "name": "Offline Burnaby Cam",
                "orientation": "N",
                "group": 7777,
                "is_on": false,
                "should_appear": true,
                "location": { "coordinates": [-122.98, 49.25] }
              }
            ]
        """.trimIndent()

        val cameras = DriveBcCameraParser.parseLowerMainlandCameras(sampleJson)

        assertEquals(1, cameras.size)
        val cam = cameras.first()
        assertEquals("DBC_1126", cam.id)
        assertEquals("Hwy 1 at 200 Street", cam.name)
        assertEquals(CameraSource.DRIVEBC, cam.source)
        assertTrue(cam.area?.contains("Surrey / Langley") == true)
        assertEquals(2, cam.angles.size)
        assertEquals("East", cam.angles[0].label)
        assertEquals("https://www.drivebc.ca/images/1128.jpg", cam.angles[0].imageUrl)
        assertEquals("West", cam.angles[1].label)
        assertEquals("https://www.drivebc.ca/images/1129.jpg", cam.angles[1].imageUrl)
    }
}
