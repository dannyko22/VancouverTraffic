package com.vancouvertraffic

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import com.google.android.gms.ads.MobileAds
import com.vancouvertraffic.data.CameraCache
import com.vancouvertraffic.data.CameraRepository
import com.vancouvertraffic.data.VancouverCameraApi

class VancouverTrafficApp : Application(), SingletonImageLoader.Factory {

    val cameraApi: VancouverCameraApi by lazy { VancouverCameraApi() }

    val cameraRepository: CameraRepository by lazy {
        CameraRepository(
            api = cameraApi,
            cache = CameraCache(applicationContext)
        )
    }

    override fun onCreate() {
        super.onCreate()
        MobileAds.initialize(this)
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader {
        return ImageLoader.Builder(context)
            .components {
                add(OkHttpNetworkFetcherFactory(callFactory = { cameraApi.httpClient }))
            }
            .build()
    }
}
