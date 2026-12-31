package com.vancouvertraffic.data

import kotlinx.serialization.json.Json
import java.net.URI

object VancouverCameraParser {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    // Matches <div class="camera"> ... <strong>Direction</strong> ... <img src="cameraimages/..." alt="...">
    private val cameraBlockRegex = Regex(
        pattern = """<div\s+class=["']camera["'][^>]*>(.*?)</div>""",
        options = setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )

    private val strongLabelRegex = Regex(
        pattern = """<strong[^>]*>(.*?)</strong>""",
        options = setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )

    private val imgTagRegex = Regex(
        pattern = """<img\b[^>]*>""",
        options = setOf(RegexOption.IGNORE_CASE)
    )

    private val srcAttrRegex = Regex(
        pattern = """\bsrc\s*=\s*["']([^"']+)["']""",
        options = setOf(RegexOption.IGNORE_CASE)
    )

    private val altAttrRegex = Regex(
        pattern = """\balt\s*=\s*["']([^"']+)["']""",
        options = setOf(RegexOption.IGNORE_CASE)
    )

    private val htmlTagRegex = Regex("<[^>]+>")

    fun parseOpenDataCameras(rawJson: String): List<TrafficCamera> {
        val records = json.decodeFromString<List<OpenDataCameraRecord>>(rawJson)
        return records.mapNotNull { record ->
            val id = record.mapId?.trim().takeUnless { it.isNullOrEmpty() } ?: return@mapNotNull null
            val name = record.name?.trim().takeUnless { it.isNullOrEmpty() } ?: return@mapNotNull null
            val point = record.geoPoint2d ?: return@mapNotNull null
            val rawUrl = record.url?.trim().takeUnless { it.isNullOrEmpty() } ?: return@mapNotNull null
            val httpsUrl = if (rawUrl.startsWith("http://")) {
                "https://" + rawUrl.removePrefix("http://")
            } else {
                rawUrl
            }
            TrafficCamera(
                id = id,
                name = name,
                area = record.geoLocalArea?.trim()?.takeIf { it.isNotEmpty() },
                latitude = point.lat,
                longitude = point.lon,
                pageUrl = httpsUrl
            )
        }.sortedBy { it.name }
    }

    fun parseCameraAngles(html: String, basePageUrl: String): List<CameraAngle> {
        val results = LinkedHashMap<String, CameraAngle>()

        for (blockMatch in cameraBlockRegex.findAll(html)) {
            val block = blockMatch.groupValues[1]
            val imgTag = imgTagRegex.find(block)?.value ?: continue
            val src = srcAttrRegex.find(imgTag)?.groupValues?.get(1)?.trim() ?: continue
            if (!src.contains("cameraimages", ignoreCase = true) && !src.endsWith(".jpg", ignoreCase = true)) {
                continue
            }
            val resolvedUrl = resolveUrl(basePageUrl, src)
            val rawLabel = strongLabelRegex.find(block)?.groupValues?.get(1)
                ?.replace(htmlTagRegex, "")
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?: extractLabelFromAlt(imgTag)
                ?: inferDirectionFromFilename(src)

            results.putIfAbsent(resolvedUrl, CameraAngle(label = rawLabel, imageUrl = resolvedUrl))
        }

        // Fallback: scan all <img> tags pointing to cameraimages/ if no <div class="camera"> matched
        if (results.isEmpty()) {
            for (imgMatch in imgTagRegex.findAll(html)) {
                val imgTag = imgMatch.value
                val src = srcAttrRegex.find(imgTag)?.groupValues?.get(1)?.trim() ?: continue
                if (!src.contains("cameraimages", ignoreCase = true)) continue
                val resolvedUrl = resolveUrl(basePageUrl, src)
                val label = extractLabelFromAlt(imgTag) ?: inferDirectionFromFilename(src)
                results.putIfAbsent(resolvedUrl, CameraAngle(label = label, imageUrl = resolvedUrl))
            }
        }

        return results.values.toList()
    }

    private fun extractLabelFromAlt(imgTag: String): String? {
        val alt = altAttrRegex.find(imgTag)?.groupValues?.get(1)?.trim() ?: return null
        if (alt.isEmpty()) return null
        val dashIdx = alt.lastIndexOf(" - ")
        return if (dashIdx >= 0 && dashIdx + 3 < alt.length) {
            alt.substring(dashIdx + 3).trim()
        } else {
            alt
        }
    }

    private fun inferDirectionFromFilename(src: String): String {
        val lower = src.lowercase()
        return when {
            "north" in lower -> "North"
            "south" in lower -> "South"
            "east" in lower -> "East"
            "west" in lower -> "West"
            else -> "View"
        }
    }

    private fun resolveUrl(basePageUrl: String, relativeOrAbsolute: String): String {
        val resolved = runCatching {
            URI(basePageUrl).resolve(relativeOrAbsolute).toString()
        }.getOrElse { relativeOrAbsolute }
        return if (resolved.startsWith("http://")) {
            "https://" + resolved.removePrefix("http://")
        } else {
            resolved
        }
    }
}
