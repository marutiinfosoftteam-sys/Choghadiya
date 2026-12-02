package com.example.choghadiya.tracking

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.MobileAds
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Google User Messaging Platform (UMP): shows the GDPR / UK consent form where it is legally
 * required (an IAB TCF v2.2 certified CMP), then
 *  - initialises the Mobile Ads SDK only when ads may be requested,
 *  - maps the user's TCF purposes to Google consent mode v2 (Firebase / GA4),
 *  - passes the same choices to AppsFlyer and releases its first session.
 * Outside the EEA / UK no form is shown and everything is granted.
 */
object ConsentManager {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val requested = AtomicBoolean(false)
    private val adsInitStarted = AtomicBoolean(false)

    private val _adsReady = MutableStateFlow(false)
    /** True once consent allows ad requests and the Mobile Ads SDK is initialised. */
    val adsReady: StateFlow<Boolean> = _adsReady.asStateFlow()

    private val _privacyOptionsRequired = MutableStateFlow(false)
    /** True for users who must be able to change their consent (EEA / UK): show the Settings entry. */
    val privacyOptionsRequired: StateFlow<Boolean> = _privacyOptionsRequired.asStateFlow()

    /** Call from the launcher Activity's onCreate; runs once per process. */
    fun gather(activity: Activity) {
        if (!requested.compareAndSet(false, true)) return
        val info = runCatching { UserMessagingPlatform.getConsentInformation(activity) }.getOrElse {
            resolve(activity.applicationContext, null)
            return
        }
        val params = ConsentRequestParameters.Builder().build()
        runCatching {
            info.requestConsentInfoUpdate(
                activity,
                params,
                {
                    UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) {
                        resolve(activity.applicationContext, info)
                    }
                },
                {
                    // Offline or misconfigured: fall back to the previous session's choices.
                    resolve(activity.applicationContext, info)
                }
            )
        }.onFailure { resolve(activity.applicationContext, info) }
        // Consent from an earlier session lets ads start right away while the update runs.
        if (runCatching { info.canRequestAds() }.getOrDefault(false)) initAds(activity.applicationContext)
    }

    fun showPrivacyOptions(activity: Activity) {
        Tracker.privacyOptionsOpened()
        runCatching {
            UserMessagingPlatform.showPrivacyOptionsForm(activity) {
                val info = UserMessagingPlatform.getConsentInformation(activity)
                applyConsent(activity.applicationContext)
                if (info.canRequestAds()) initAds(activity.applicationContext)
            }
        }
    }

    private fun resolve(context: Context, info: ConsentInformation?) {
        _privacyOptionsRequired.value = info?.privacyOptionsRequirementStatus ==
            ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
        applyConsent(context)
        if (info != null && runCatching { info.canRequestAds() }.getOrDefault(false)) initAds(context)
    }

    private fun applyConsent(context: Context) {
        val c = TcfConsent.read(context)
        Tracker.setConsent(
            analyticsStorage = c.storage,
            adStorage = c.storage,
            adUserData = c.storage && c.measurement,
            adPersonalization = c.personalisedAds
        )
        Attribution.onConsentResolved(
            gdprApplies = c.gdprApplies,
            dataUsage = c.storage && c.measurement,
            adsPersonalization = c.personalisedAds,
            adStorage = c.storage
        )
    }

    private fun initAds(context: Context) {
        if (!adsInitStarted.compareAndSet(false, true)) return
        // Google recommends initialising on a background thread.
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                MobileAds.initialize(context) { scope.launch { _adsReady.value = true } }
            }.onFailure { adsInitStarted.set(false) }
        }
    }
}

/**
 * The IAB TCF v2.2 values a certified CMP (Google UMP) stores in the default SharedPreferences,
 * mapped the same way Google maps TCF purposes to consent mode:
 * storage = purpose 1, personalised ads = purposes 3 + 4, measurement = purpose 7.
 */
internal data class TcfConsent(
    val gdprApplies: Boolean,
    val storage: Boolean,
    val personalisedAds: Boolean,
    val measurement: Boolean
) {
    companion object {
        fun read(context: Context): TcfConsent {
            val prefs = context.getSharedPreferences(context.packageName + "_preferences", Context.MODE_PRIVATE)
            val gdpr = runCatching { prefs.getInt("IABTCF_gdprApplies", 0) }.getOrDefault(0) == 1
            if (!gdpr) return TcfConsent(gdprApplies = false, storage = true, personalisedAds = true, measurement = true)
            return fromPurposeString(runCatching { prefs.getString("IABTCF_PurposeConsents", "") }.getOrNull().orEmpty())
        }

        /** [purposes] is the TCF bit string, position 1 = purpose 1. */
        fun fromPurposeString(purposes: String): TcfConsent {
            fun p(n: Int) = purposes.getOrNull(n - 1) == '1'
            return TcfConsent(gdprApplies = true, storage = p(1), personalisedAds = p(3) && p(4), measurement = p(7))
        }
    }
}
