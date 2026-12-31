package com.vancouvertraffic.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

class VancouverCameraApi(
    val httpClient: OkHttpClient = createDefaultHttpClient()
) {
    suspend fun fetchCameras(): List<TrafficCamera> = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(OPEN_DATA_EXPORT_URL)
            .get()
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("Failed to fetch Vancouver cameras: HTTP ${response.code}")
            }
            val body = response.body?.string()
                ?: throw IOException("Empty response from Vancouver Open Data API")
            VancouverCameraParser.parseOpenDataCameras(body)
        }
    }

    suspend fun fetchDriveBcCameras(): List<TrafficCamera> = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(DRIVEBC_WEBCAMS_URL)
            .get()
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("Failed to fetch DriveBC cameras: HTTP ${response.code}")
            }
            val body = response.body?.string()
                ?: throw IOException("Empty response from DriveBC API")
            DriveBcCameraParser.parseLowerMainlandCameras(body)
        }
    }

    suspend fun fetchCameraAngles(pageUrl: String): List<CameraAngle> = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(pageUrl)
            .get()
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("Failed to load camera page: HTTP ${response.code}")
            }
            val html = response.body?.string()
                ?: throw IOException("Empty camera page response")
            VancouverCameraParser.parseCameraAngles(html, pageUrl)
        }
    }

    companion object {
        const val OPEN_DATA_EXPORT_URL =
            "https://opendata.vancouver.ca/api/explore/v2.1/catalog/datasets/web-cam-url-links/exports/json"

        const val DRIVEBC_WEBCAMS_URL =
            "https://www.drivebc.ca/api/webcams/"

        const val BROWSER_USER_AGENT =
            "Mozilla/5.0 (Linux; Android 15) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

        fun createDefaultHttpClient(): OkHttpClient {
            return OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(25, TimeUnit.SECONDS)
                .addInterceptor { chain ->
                    val request = chain.request().newBuilder()
                        .header("User-Agent", BROWSER_USER_AGENT)
                        .build()
                    chain.proceed(request)
                }
                .build()
        }
    }
}
