package com.example.choghadiya.tracking

import android.app.Application
import android.os.Bundle
import com.google.android.gms.ads.AdValue
import com.google.android.gms.ads.ResponseInfo
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.firebase.perf.FirebasePerformance

/**
 * Single entry point for all measurement. Every in-app event is defined here once and
 * fanned out to the right platforms, so event names stay identical everywhere:
 *
 * | Event (Firebase / GA4)  | Params                               | AppsFlyer event          |
 * |-------------------------|--------------------------------------|--------------------------|
 * | screen_view             | screen_name, screen_class            | –                        |
 * | tutorial_begin          | –                                    | –                        |
 * | tutorial_complete       | –                                    | af_tutorial_completion   |
 * | select_city             | method, city_name, time_zone         | city_selected            |
 * | custom_city_delete      | –                                    | –                        |
 * | date_change             | method, days_from_today              | –                        |
 * | language_change         | language                             | –                        |
 * | setting_change          | setting, value                       | –                        |
 * | share                   | method, content_type                 | af_share                 |
 * | rate_app                | –                                    | af_rate                  |
 * | more_apps / feedback    | –                                    | –                        |
 * | privacy_options_open    | –                                    | –                        |
 * | ad_load_failed          | ad_placement, ad_format, error_code  | –                        |
 * | (ad revenue, per impr.) | AdMob → GA4 automatically when linked | af_ad_revenue (logAdRevenue) |
 *
 * Automatic in GA4: first_open, session_start, user_engagement (session length), app_remove
 * (uninstalls), app_update, os_update, ad_impression / ad_click (AdMob linked), demographics,
 * country / city (from IP) and device data. DAU / MAU / retention are built from these.
 *
 * All calls are no-ops until [init] runs (e.g. in JVM unit tests) and never throw.
 */
object Tracker {

    private var analytics: FirebaseAnalytics? = null

    fun init(app: Application) {
        analytics = runCatching { FirebaseAnalytics.getInstance(app) }.getOrNull()
    }

    // ---- Screens -------------------------------------------------------------------------

    fun screen(name: String) {
        log(FirebaseAnalytics.Event.SCREEN_VIEW) {
            putString(FirebaseAnalytics.Param.SCREEN_NAME, name)
            putString(FirebaseAnalytics.Param.SCREEN_CLASS, "MainActivity")
        }
        crash { setCustomKey("screen", name) }
    }

    // ---- Onboarding ----------------------------------------------------------------------

    fun tutorialBegin() = log(FirebaseAnalytics.Event.TUTORIAL_BEGIN)

    fun tutorialComplete() {
        log(FirebaseAnalytics.Event.TUTORIAL_COMPLETE)
        Attribution.logEvent("af_tutorial_completion", mapOf("af_success" to true))
    }

    // ---- Feature usage -------------------------------------------------------------------

    /** @param method onboarding | search | manual_details | manual_edited | gps | custom_add */
    fun citySelected(method: String, cityName: String, timeZoneId: String) {
        log("select_city") {
            putString(FirebaseAnalytics.Param.METHOD, method)
            putString("city_name", cityName.take(100))
            putString("time_zone", timeZoneId.take(100))
        }
        Attribution.logEvent("city_selected", mapOf("method" to method, "time_zone" to timeZoneId))
    }

    fun customCityDeleted() = log("custom_city_delete")

    /**
     * @param method arrow_prev | arrow_next | swipe_prev | swipe_next | weekday_tab |
     *               date_picker | today_menu | today_drawer
     */
    fun dateChanged(method: String, daysFromToday: Long) = log("date_change") {
        putString(FirebaseAnalytics.Param.METHOD, method)
        putLong("days_from_today", daysFromToday)
    }

    fun languageChanged(tag: String) {
        log("language_change") { putString("language", tag) }
        userProperty(UserProps.LANGUAGE, tag)
    }

    fun settingChanged(setting: String, value: String) {
        log("setting_change") {
            putString("setting", setting)
            putString("value", value)
        }
        userProperty("set_$setting", value)
    }

    fun shareApp() {
        log(FirebaseAnalytics.Event.SHARE) {
            putString(FirebaseAnalytics.Param.METHOD, "system_share_sheet")
            putString(FirebaseAnalytics.Param.CONTENT_TYPE, "app")
        }
        Attribution.logEvent("af_share", mapOf("af_content_type" to "app"))
    }

    fun rateApp() {
        log("rate_app")
        Attribution.logEvent("af_rate", emptyMap())
    }

    fun moreApps() = log("more_apps")

    fun feedback() = log("feedback")

    fun privacyOptionsOpened() = log("privacy_options_open")

    // ---- Ads -----------------------------------------------------------------------------

    fun adLoadFailed(placement: String, format: String, errorCode: Int) = log("ad_load_failed") {
        putString("ad_placement", placement)
        putString("ad_format", format)
        putLong("error_code", errorCode.toLong())
    }

    /**
     * Impression-level ad revenue (AdMob OnPaidEventListener). GA4 receives the same revenue
     * automatically as ad_impression once the AdMob app is linked to Firebase, so it is NOT
     * logged to Firebase here (that would double count ARPU / LTV).
     */
    fun adRevenue(placement: String, format: String, adUnitId: String, value: AdValue, info: ResponseInfo?) {
        Attribution.logAdRevenue(
            revenue = value.valueMicros / 1_000_000.0,
            currency = value.currencyCode,
            adUnitId = adUnitId,
            format = format,
            placement = placement,
            adSource = info?.loadedAdapterResponseInfo?.adSourceName,
            precision = value.precisionType
        )
    }

    // ---- Users / attribution -------------------------------------------------------------

    object UserProps {
        const val LANGUAGE = "app_language"
        const val ACQ_STATUS = "acq_status"     // organic | non_organic
        const val ACQ_SOURCE = "acq_source"     // AppsFlyer media_source (googleadwords_int, Facebook Ads, …)
        const val ACQ_CAMPAIGN = "acq_campaign"
        const val AF_ID = "af_id"               // joins GA4 / BigQuery rows with AppsFlyer raw data
    }

    /** GA4 user property: name ≤ 24 chars, value ≤ 36 chars. */
    fun userProperty(name: String, value: String?) {
        runCatching { analytics?.setUserProperty(name.take(24), value?.take(36)) }
        crash { setCustomKey(name, value ?: "") }
    }

    fun setConsent(analyticsStorage: Boolean, adStorage: Boolean, adUserData: Boolean, adPersonalization: Boolean) {
        val a = analytics ?: return
        fun s(granted: Boolean) =
            if (granted) FirebaseAnalytics.ConsentStatus.GRANTED else FirebaseAnalytics.ConsentStatus.DENIED
        runCatching {
            a.setConsent(
                mapOf(
                    FirebaseAnalytics.ConsentType.ANALYTICS_STORAGE to s(analyticsStorage),
                    FirebaseAnalytics.ConsentType.AD_STORAGE to s(adStorage),
                    FirebaseAnalytics.ConsentType.AD_USER_DATA to s(adUserData),
                    FirebaseAnalytics.ConsentType.AD_PERSONALIZATION to s(adPersonalization)
                )
            )
        }
    }

    fun appInstanceId(onResult: (String) -> Unit) {
        runCatching { analytics?.appInstanceId?.addOnSuccessListener { id -> if (id != null) onResult(id) } }
    }

    // ---- Performance ---------------------------------------------------------------------

    /** Custom Firebase Performance trace around [block]; still runs [block] if Perf is unavailable. */
    inline fun <T> trace(name: String, block: () -> T): T {
        val trace = if (analyticsReady) runCatching { FirebasePerformance.getInstance().newTrace(name).also { it.start() } }.getOrNull() else null
        try {
            return block()
        } finally {
            runCatching { trace?.stop() }
        }
    }

    @PublishedApi internal val analyticsReady: Boolean get() = analytics != null

    // ---- Internals -----------------------------------------------------------------------

    private inline fun log(name: String, params: Bundle.() -> Unit = {}) {
        val a = analytics ?: return
        runCatching { a.logEvent(name, Bundle().apply(params)) }
    }

    private inline fun crash(block: FirebaseCrashlytics.() -> Unit) {
        if (analytics == null) return
        runCatching { FirebaseCrashlytics.getInstance().block() }
    }
}
