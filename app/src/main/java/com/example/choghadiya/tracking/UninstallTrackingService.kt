package com.example.choghadiya.tracking

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

/**
 * AppsFlyer uninstall measurement: AppsFlyer sends silent FCM pushes and counts an uninstall
 * when delivery fails. The app never shows notifications; the pushes are simply ignored.
 */
class UninstallTrackingService : FirebaseMessagingService() {

    /** FCM 26+: called with the registration token after [com.google.firebase.messaging.FirebaseMessaging.register]. */
    override fun onRegistered(token: String) {
        Attribution.updateUninstallToken(applicationContext, token)
    }

    /** Older FCM token-refresh callback, kept so token changes are never missed. */
    @Deprecated("Superseded by onRegistered in FCM 26")
    override fun onNewToken(token: String) {
        Attribution.updateUninstallToken(applicationContext, token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        // "af-uinstall-tracking" (sic) silent pushes and anything else: nothing to show.
    }
}
