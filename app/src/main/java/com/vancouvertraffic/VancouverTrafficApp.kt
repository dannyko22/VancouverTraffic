package com.vancouvertraffic

import android.app.Application
import android.util.Log
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import com.google.android.gms.ads.MobileAds
import com.vancouvertraffic.data.CameraCache
import com.vancouvertraffic.data.CameraRepository
import com.vancouvertraffic.data.VancouverCameraApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class VancouverTrafficApp : Application(), SingletonImageLoader.Factory {

    val cameraApi: VancouverCameraApi by lazy { VancouverCameraApi() }

    val cameraRepository: CameraRepository by lazy {
        CameraRepository(
            api = cameraApi,
            cache = CameraCache(applicationContext)
        )
    }

    private val _isMobileAdsInitialized = MutableStateFlow(false)
    val isMobileAdsInitialized: StateFlow<Boolean> = _isMobileAdsInitialized.asStateFlow()

    override fun onCreate() {
        super.onCreate()
        MobileAds.initialize(this) { status ->
            Log.d("AdMobBanner", "MobileAds initialized: ${status.adapterStatusMap.keys}")
            _isMobileAdsInitialized.value = true
        }
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader {
        return ImageLoader.Builder(context)
            .components {
                add(OkHttpNetworkFetcherFactory(callFactory = { cameraApi.httpClient }))
            }
            .build()
    }
}
