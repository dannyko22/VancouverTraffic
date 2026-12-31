package com.vancouvertraffic.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class CameraSource {
    VANCOUVER,
    DRIVEBC
}

@Serializable
data class CameraAngle(
    val label: String,
    val imageUrl: String
)

@Serializable
data class TrafficCamera(
    val id: String,
    val name: String,
    val area: String? = null,
    val latitude: Double,
    val longitude: Double,
    val pageUrl: String,
    val angles: List<CameraAngle> = emptyList(),
    val source: CameraSource = CameraSource.VANCOUVER
)

@Serializable
internal data class OpenDataCameraRecord(
    @SerialName("mapid") val mapId: String? = null,
    @SerialName("name") val name: String? = null,
    @SerialName("url") val url: String? = null,
    @SerialName("geo_local_area") val geoLocalArea: String? = null,
    @SerialName("geo_point_2d") val geoPoint2d: GeoPoint2d? = null
)

@Serializable
internal data class GeoPoint2d(
    @SerialName("lat") val lat: Double,
    @SerialName("lon") val lon: Double
)

@Serializable
internal data class DriveBcCameraRecord(
    @SerialName("id") val id: Int,
    @SerialName("name") val name: String? = null,
    @SerialName("caption") val caption: String? = null,
    @SerialName("orientation") val orientation: String? = null,
    @SerialName("group") val group: Int? = null,
    @SerialName("highway") val highway: String? = null,
    @SerialName("highway_description") val highwayDescription: String? = null,
    @SerialName("region_name") val regionName: String? = null,
    @SerialName("is_on") val isOn: Boolean = true,
    @SerialName("should_appear") val shouldAppear: Boolean = true,
    @SerialName("location") val location: DriveBcLocation? = null,
    @SerialName("links") val links: DriveBcLinks? = null
)

@Serializable
internal data class DriveBcLocation(
    @SerialName("coordinates") val coordinates: List<Double> = emptyList()
)

@Serializable
internal data class DriveBcLinks(
    @SerialName("imageDisplay") val imageDisplay: String? = null
)
