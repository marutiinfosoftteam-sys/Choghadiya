package com.example.choghadiya

import android.app.Application
import com.example.choghadiya.tracking.Attribution
import com.example.choghadiya.tracking.Tracker
import com.google.firebase.messaging.FirebaseMessaging

class ChoghadiyaApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        // Firebase (Analytics / Crashlytics / Performance) starts automatically via its provider.
        Tracker.init(this)
        Attribution.init(this)
        if (Attribution.isEnabled) {
            // FCM registration for AppsFlyer uninstall measurement; the token arrives in
            // UninstallTrackingService.onRegistered. FCM stays off while AppsFlyer is off.
            runCatching {
                val messaging = FirebaseMessaging.getInstance()
                messaging.isAutoInitEnabled = true
                messaging.register()
            }
        }
    }
}
