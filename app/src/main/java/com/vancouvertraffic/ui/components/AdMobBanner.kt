package com.vancouvertraffic.ui.components

import android.util.Log
import android.view.ViewGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.vancouvertraffic.BuildConfig
import com.vancouvertraffic.VancouverTrafficApp

@Composable
fun AdMobBanner(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val app = context.applicationContext as? VancouverTrafficApp
    val isAdsInitialized by (app?.isMobileAdsInitialized?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(true) })

    var isAdLoaded by remember { mutableStateOf(false) }

    val adView = remember(context) {
        AdView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            setAdSize(AdSize.BANNER)
            adUnitId = BuildConfig.ADMOB_BANNER_UNIT_ID
            adListener = object : AdListener() {
                override fun onAdLoaded() {
                    Log.d("AdMobBanner", "Banner ad loaded successfully")
                    isAdLoaded = true
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    Log.w(
                        "AdMobBanner",
                        "Banner ad failed to load: code=${error.code}, domain=${error.domain}, message=${error.message}"
                    )
                    isAdLoaded = false
                }
            }
        }
    }

    LaunchedEffect(isAdsInitialized, adView) {
        if (isAdsInitialized) {
            Log.d("AdMobBanner", "Requesting banner ad for unit=${BuildConfig.ADMOB_BANNER_UNIT_ID}")
            adView.loadAd(AdRequest.Builder().build())
        }
    }

    DisposableEffect(adView) {
        onDispose {
            adView.destroy()
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(if (isAdLoaded) Modifier else Modifier.height(0.dp)),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = if (isAdLoaded) 3.dp else 0.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (isAdLoaded) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (isAdLoaded) {
                            Modifier
                                .navigationBarsPadding()
                                .padding(vertical = 4.dp)
                        } else {
                            Modifier
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                AndroidView(
                    factory = { adView },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
