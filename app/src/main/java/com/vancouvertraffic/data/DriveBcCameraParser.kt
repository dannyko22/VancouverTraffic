package com.vancouvertraffic.data

import kotlinx.serialization.json.Json

object DriveBcCameraParser {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val trailingDirectionRegex = Regex(
        pattern = """\s*[-–]\s*(N|S|E|W|NE|NW|SE|SW|North|South|East|West|NB|SB|EB|WB)\s*$""",
        option = RegexOption.IGNORE_CASE
    )

    private const val MIN_LAT = 49.0
    private const val MAX_LAT = 49.42
    private const val MIN_LON = -123.35
    private const val MAX_LON = -122.55

    fun parseLowerMainlandCameras(rawJson: String): List<TrafficCamera> {
        val records = json.decodeFromString<List<DriveBcCameraRecord>>(rawJson)
        val filtered = records.filter { rec ->
            if (!rec.isOn || !rec.shouldAppear) return@filter false
            val coords = rec.location?.coordinates ?: return@filter false
            if (coords.size < 2) return@filter false
            val lon = coords[0]
            val lat = coords[1]
            lat in MIN_LAT..MAX_LAT && lon in MIN_LON..MAX_LON
        }

        return filtered
            .groupBy { it.group ?: it.id }
            .mapNotNull { (groupId, groupRecords) ->
                val primary = groupRecords.firstOrNull() ?: return@mapNotNull null
                val coords = primary.location?.coordinates ?: return@mapNotNull null
                val lon = coords[0]
                val lat = coords[1]

                val rawName = primary.name?.trim().orEmpty()
                if (rawName.isEmpty()) return@mapNotNull null

                val cleanName = if (groupRecords.size > 1) {
                    rawName.replace(trailingDirectionRegex, "").trim().ifEmpty { rawName }
                } else {
                    rawName
                }

                val angles = groupRecords.mapIndexed { idx, rec ->
                    val label = formatOrientation(rec.orientation, rec.name, idx, groupRecords.size)
                    val imageUrl = buildImageUrl(rec)
                    CameraAngle(label = label, imageUrl = imageUrl)
                }.distinctBy { it.imageUrl }

                val area = buildAreaLabel(primary, lat, lon)

                TrafficCamera(
                    id = "DBC_$groupId",
                    name = cleanName,
                    area = area,
                    latitude = lat,
                    longitude = lon,
                    pageUrl = "https://www.drivebc.ca/cameras/${primary.id}",
                    angles = angles,
                    source = CameraSource.DRIVEBC
                )
            }
            .sortedBy { it.name }
    }

    private fun buildImageUrl(record: DriveBcCameraRecord): String {
        val display = record.links?.imageDisplay?.trim()
        if (!display.isNullOrEmpty()) {
            val basePath = display.substringBefore('?')
            if (basePath.startsWith("http://") || basePath.startsWith("https://")) {
                return basePath.replaceFirst("http://", "https://")
            }
            if (basePath.startsWith("/")) {
                return "https://www.drivebc.ca$basePath"
            }
        }
        return "https://www.drivebc.ca/images/${record.id}.jpg"
    }

    private fun formatOrientation(
        orientation: String?,
        name: String?,
        index: Int,
        total: Int
    ): String {
        val normalized = orientation?.trim()?.uppercase().orEmpty()
        return when (normalized) {
            "N" -> "North"
            "S" -> "South"
            "E" -> "East"
            "W" -> "West"
            "NE" -> "Northeast"
            "NW" -> "Northwest"
            "SE" -> "Southeast"
            "SW" -> "Southwest"
            else -> {
                val match = name?.let { trailingDirectionRegex.find(it)?.groupValues?.get(1)?.uppercase() }
                when (match) {
                    "N", "NB", "NORTH" -> "North"
                    "S", "SB", "SOUTH" -> "South"
                    "E", "EB", "EAST" -> "East"
                    "W", "WB", "WEST" -> "West"
                    "NE" -> "Northeast"
                    "NW" -> "Northwest"
                    "SE" -> "Southeast"
                    "SW" -> "Southwest"
                    else -> if (total == 1) "Live View" else "View ${index + 1}"
                }
            }
        }
    }

    private fun buildAreaLabel(record: DriveBcCameraRecord, lat: Double, lon: Double): String {
        val desc = record.highwayDescription?.trim().orEmpty()
        val hwy = record.highway?.trim().orEmpty()
        val regionTag = inferMunicipalityTag(lat, lon)
        return when {
            desc.isNotEmpty() -> "$regionTag • $desc"
            hwy.isNotEmpty() -> "$regionTag • Hwy $hwy"
            else -> regionTag
        }
    }

    private fun inferMunicipalityTag(lat: Double, lon: Double): String {
        return when {
            lat >= 49.305 -> "North Shore"
            lat < 49.205 && lon < -123.02 -> "Richmond / Delta"
            lat < 49.22 && lon >= -123.02 -> "Surrey / Langley"
            lon >= -122.90 -> "Coquitlam / Tri-Cities"
            lon >= -123.025 -> "Burnaby / New West"
            else -> "Metro Vancouver Hwy"
        }
    }
}
