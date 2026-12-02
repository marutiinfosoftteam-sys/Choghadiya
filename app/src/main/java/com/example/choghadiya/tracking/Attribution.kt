package com.example.choghadiya.tracking

import android.app.Application
import android.content.Context
import com.appsflyer.AppsFlyerLib
import com.appsflyer.share.AFAdRevenueData
import com.appsflyer.share.AdRevenueScheme
import com.appsflyer.share.AppsFlyerConsent
import com.appsflyer.share.AppsFlyerConversionListener
import com.appsflyer.share.MediationNetwork
import com.example.choghadiya.BuildConfig

/**
 * AppsFlyer: install attribution (Google Ads, Meta and other partners, organic), campaign /
 * ad set / creative data, uninstall measurement and impression-level ad revenue (ROAS / LTV).
 *
 * Disabled until `appsflyer.devKey` is set in local.properties. The SDK is initialised at
 * process start, but the first session is only sent once BOTH the SDK reports it is ready and
 * the user's consent has been gathered (Google UMP / TCF), as AppsFlyer SDK v7 requires.
 */
object Attribution {

    private val devKey: String get() = BuildConfig.APPSFLYER_DEV_KEY
    val isEnabled: Boolean get() = devKey.isNotBlank()

    @Volatile private var initialised = false
    @Volatile private var sdkReady = false
    @Volatile private var consentReady = false
    @Volatile private var started = false

    fun init(app: Application) {
        if (!isEnabled || initialised) return
        appContext = app.applicationContext
        runCatching {
            val af = AppsFlyerLib.getInstance()
            af.setDebugLog(BuildConfig.DEBUG)
            af.init(devKey, conversionListener, app)
            // Read the IAB TCF v2.2 consent string written by Google UMP (EEA / UK users).
            af.enableTCFDataCollection(true)
            af.registerSessionReadyListener {
                sdkReady = true
                maybeStart()
            }
            initialised = true
            // Cross-reference IDs so GA4 / BigQuery and AppsFlyer raw data can be joined per user.
            Tracker.userProperty(Tracker.UserProps.AF_ID, af.getAppsFlyerUID(app))
            Tracker.appInstanceId { id -> runCatching { af.setAdditionalData(mapOf("firebase_app_instance_id" to id)) } }
        }
    }

    /** Called once consent is known (or not required). Values follow the user's TCF choices. */
    fun onConsentResolved(gdprApplies: Boolean, dataUsage: Boolean, adsPersonalization: Boolean, adStorage: Boolean) {
        if (!initialised) return
        runCatching {
            AppsFlyerLib.getInstance().setConsentData(
                AppsFlyerConsent(gdprApplies, dataUsage, adsPersonalization, adStorage)
            )
        }
        consentReady = true
        maybeStart()
    }

    @Synchronized
    private fun maybeStart() {
        if (started || !sdkReady || !consentReady) return
        started = true
        runCatching { AppsFlyerLib.getInstance().start() }
    }

    fun logEvent(name: String, values: Map<String, Any>) {
        if (!initialised) return
        val app = appContext ?: return
        runCatching { AppsFlyerLib.getInstance().logEvent(app, name, values) }
    }

    fun logAdRevenue(
        revenue: Double,
        currency: String,
        adUnitId: String,
        format: String,
        placement: String,
        adSource: String?,
        precision: Int
    ) {
        if (!initialised) return
        runCatching {
            val data = AFAdRevenueData(
                adSource?.takeIf { it.isNotBlank() } ?: "googleadmob",
                MediationNetwork.GOOGLE_ADMOB,
                currency,
                revenue
            )
            AppsFlyerLib.getInstance().logAdRevenue(
                data,
                mapOf(
                    AdRevenueScheme.AD_UNIT to adUnitId,
                    AdRevenueScheme.AD_TYPE to format,
                    AdRevenueScheme.PLACEMENT to placement,
                    "precision_type" to precision
                )
            )
        }
    }

    /** FCM token for AppsFlyer uninstall measurement (silent push). */
    fun updateUninstallToken(context: Context, token: String) {
        if (!initialised) return
        runCatching { AppsFlyerLib.getInstance().updateServerUninstallToken(context, token) }
    }

    @Volatile private var appContext: Context? = null

    /**
     * Writes the acquisition source to GA4 user properties so every GA4 report (retention,
     * engagement, ad revenue / ARPU / LTV) can be split by paid vs organic and by campaign.
     */
    private val conversionListener = object : AppsFlyerConversionListener {
        override fun onConversionDataSuccess(conversionData: MutableMap<String, Any>?) {
            val data = conversionData ?: return
            val status = data["af_status"]?.toString()
            val organic = status.equals("Organic", ignoreCase = true)
            Tracker.userProperty(Tracker.UserProps.ACQ_STATUS, if (organic) "organic" else if (status != null) "non_organic" else null)
            Tracker.userProperty(Tracker.UserProps.ACQ_SOURCE, if (organic) "organic" else data["media_source"]?.toString())
            Tracker.userProperty(Tracker.UserProps.ACQ_CAMPAIGN, if (organic) null else data["campaign"]?.toString())
        }

        override fun onConversionDataFail(errorMessage: String?) = Unit
    }
}
