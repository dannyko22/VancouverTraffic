package com.vancouvertraffic.data

import org.junit.Assert.assertEquals
import org.junit.Test

class VancouverCameraParserTest {

    @Test
    fun parseOpenDataCameras_parsesValidRecordsAndUpgradesHttpToHttps() {
        val sampleJson = """
            [
              {
                "mapid": "TCM005",
                "name": "Cambie Bridge",
                "url": "http://trafficcams.vancouver.ca/cambiebridge.htm",
                "geo_local_area": "Fairview",
                "geo_point_2d": { "lat": 49.270967, "lon": -123.114909 }
              },
              {
                "mapid": "TCM012",
                "name": "Burrard St and Pacific St",
                "url": "https://trafficcams.vancouver.ca/BurrardPacific4.htm",
                "geo_local_area": "West End",
                "geo_point_2d": { "lat": 49.276975, "lon": -123.132359 }
              },
              {
                "mapid": "TCM999",
                "name": "Missing Coords",
                "url": "https://trafficcams.vancouver.ca/missing.htm"
              }
            ]
        """.trimIndent()

        val cameras = VancouverCameraParser.parseOpenDataCameras(sampleJson)

        assertEquals(2, cameras.size)
        // Sorted alphabetically by name
        assertEquals("Burrard St and Pacific St", cameras[0].name)
        assertEquals("West End", cameras[0].area)
        assertEquals("https://trafficcams.vancouver.ca/BurrardPacific4.htm", cameras[0].pageUrl)

        assertEquals("Cambie Bridge", cameras[1].name)
        assertEquals("https://trafficcams.vancouver.ca/cambiebridge.htm", cameras[1].pageUrl)
    }

    @Test
    fun parseCameraAngles_extractsDirectionsAndResolvesRelativeUrls() {
        val html = """
            <div class="section--container">
              <div class="camera">
                <p><strong>North</strong></p>
                <img src="cameraimages/GrandviewRupertnorth.jpg" alt="Grandview Hwy and Rupert St - North" />
              </div>
              <div class="camera">
                <p><strong>East</strong></p>
                <img src="cameraimages/GrandviewRuperteast.jpg" alt="Grandview Hwy and Rupert St - East" />
              </div>
            </div>
        """.trimIndent()

        val angles = VancouverCameraParser.parseCameraAngles(
            html = html,
            basePageUrl = "https://trafficcams.vancouver.ca/grandview4.htm"
        )

        assertEquals(2, angles.size)
        assertEquals("North", angles[0].label)
        assertEquals("https://trafficcams.vancouver.ca/cameraimages/GrandviewRupertnorth.jpg", angles[0].imageUrl)
        assertEquals("East", angles[1].label)
        assertEquals("https://trafficcams.vancouver.ca/cameraimages/GrandviewRuperteast.jpg", angles[1].imageUrl)
    }

    @Test
    fun parseCameraAngles_fallsBackToImgTagsAndDeduplicates() {
        val html = """
            <html><body>
              <img src="cameraimages/BurrardPacificWest.jpg" alt="Burrard and Pacific - West" />
              <img src="cameraimages/BurrardPacificWest.jpg" alt="Burrard and Pacific - West" />
              <img src="images/logo.png" alt="Logo" />
            </body></html>
        """.trimIndent()

        val angles = VancouverCameraParser.parseCameraAngles(
            html = html,
            basePageUrl = "https://trafficcams.vancouver.ca/BurrardPacific4.htm"
        )

        assertEquals(1, angles.size)
        assertEquals("West", angles[0].label)
        assertEquals("https://trafficcams.vancouver.ca/cameraimages/BurrardPacificWest.jpg", angles[0].imageUrl)
    }
}
