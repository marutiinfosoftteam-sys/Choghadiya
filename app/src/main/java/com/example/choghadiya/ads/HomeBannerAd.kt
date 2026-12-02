package com.example.choghadiya.ads

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.choghadiya.BuildConfig
import com.example.choghadiya.tracking.ConsentManager
import com.example.choghadiya.tracking.Tracker
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.OnPaidEventListener

private const val PLACEMENT = "home_banner"
private const val FORMAT = "banner"

/**
 * Anchored adaptive AdMob banner for the bottom of Home. Takes no space until an ad has
 * loaded (offline, no fill, or no consent → nothing shown), so the screen looks exactly as
 * before in those cases. Impression-level revenue goes to AppsFlyer; GA4 gets it via AdMob.
 */
@Composable
fun HomeBannerAd(modifier: Modifier = Modifier) {
    val adsReady by ConsentManager.adsReady.collectAsState()
    val activity = LocalActivity.current
    if (!adsReady || activity == null) return

    BoxWithConstraints(modifier.fillMaxWidth()) {
        val widthDp = maxWidth.value.toInt().coerceAtLeast(1)
        var loaded by remember(widthDp) { mutableStateOf(false) }
        val adSize = remember(widthDp) { AdSize.getLargeAnchoredAdaptiveBannerAdSize(activity, widthDp) }
        val adView = remember(widthDp) {
            AdView(activity).apply {
                adUnitId = BuildConfig.ADMOB_BANNER_HOME
                setAdSize(adSize)
                adListener = object : AdListener() {
                    override fun onAdLoaded() {
                        loaded = true
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        Tracker.adLoadFailed(PLACEMENT, FORMAT, error.code)
                    }
                }
                onPaidEventListener = OnPaidEventListener { value ->
                    Tracker.adRevenue(PLACEMENT, FORMAT, adUnitId, value, responseInfo)
                }
                loadAd(AdRequest.Builder().build())
            }
        }

        val lifecycle = LocalLifecycleOwner.current.lifecycle
        DisposableEffect(adView, lifecycle) {
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> adView.resume()
                    Lifecycle.Event.ON_PAUSE -> adView.pause()
                    else -> Unit
                }
            }
            lifecycle.addObserver(observer)
            onDispose {
                lifecycle.removeObserver(observer)
                adView.destroy()
            }
        }

        AndroidView(
            factory = { adView },
            modifier = Modifier
                .fillMaxWidth()
                .height(if (loaded) adSize.height.dp else 0.dp)
        )
    }
}
