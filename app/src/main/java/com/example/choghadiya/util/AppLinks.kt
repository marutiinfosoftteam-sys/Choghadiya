package com.example.choghadiya.util

import com.example.choghadiya.tracking.Tracker
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.net.toUri
import android.widget.Toast
import com.example.choghadiya.R

/** Publisher details shown in the app. Keep these in sync with the Google Play listing. */
object AppInfo {
    const val PUBLISHER_NAME = "Maruti Infosoft"
    const val SUPPORT_EMAIL = "marutiinfosoftteam@gmail.com"

    fun versionName(context: Context): String = runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName
    }.getOrNull() ?: "1.0.0"

    fun versionCode(context: Context): Long = runCatching {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.longVersionCode else @Suppress("DEPRECATION") info.versionCode.toLong()
    }.getOrDefault(1L)
}

object AppLinks {

    fun playStoreWebUrl(context: Context) =
        "https://play.google.com/store/apps/details?id=${context.packageName}"

    /** Opens this app's Play Store page (Play Store app first, browser as fallback). */
    fun openPlayStoreListing(context: Context) {
        Tracker.rateApp()
        openMarketOrWeb(
            context,
            market = "market://details?id=${context.packageName}",
            web = playStoreWebUrl(context)
        )
    }

    /** Opens the list of apps by our publisher on Google Play. */
    fun openPublisherApps(context: Context) {
        Tracker.moreApps()
        val publisher = Uri.encode(AppInfo.PUBLISHER_NAME)
        openMarketOrWeb(
            context,
            market = "market://search?q=pub:$publisher",
            web = "https://play.google.com/store/apps/developer?id=$publisher"
        )
    }

    fun shareApp(context: Context) {
        Tracker.shareApp()
        val text = context.getString(
            R.string.share_message,
            context.getString(R.string.app_name),
            playStoreWebUrl(context)
        )
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.app_name))
            putExtra(Intent.EXTRA_TEXT, text)
        }
        startSafely(context, Intent.createChooser(send, context.getString(R.string.share_chooser_title)))
    }

    fun sendFeedback(context: Context) {
        Tracker.feedback()
        val subject = context.getString(
            R.string.feedback_subject,
            context.getString(R.string.app_name),
            AppInfo.versionName(context)
        )
        val body = context.getString(
            R.string.feedback_body,
            "${Build.MANUFACTURER} ${Build.MODEL}",
            Build.VERSION.RELEASE
        )
        val email = Intent(Intent.ACTION_SENDTO).apply {
            data = "mailto:".toUri()
            putExtra(Intent.EXTRA_EMAIL, arrayOf(AppInfo.SUPPORT_EMAIL))
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        startSafely(context, email)
    }

    private fun openMarketOrWeb(context: Context, market: String, web: String) {
        val marketIntent = Intent(Intent.ACTION_VIEW, market.toUri()).apply {
            addFlags(Intent.FLAG_ACTIVITY_NO_HISTORY or Intent.FLAG_ACTIVITY_NEW_DOCUMENT or Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
        }
        try {
            context.startActivity(marketIntent)
        } catch (_: ActivityNotFoundException) {
            startSafely(context, Intent(Intent.ACTION_VIEW, web.toUri()))
        }
    }

    private fun startSafely(context: Context, intent: Intent) {
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, R.string.error_no_app_to_handle, Toast.LENGTH_SHORT).show()
        }
    }
}
