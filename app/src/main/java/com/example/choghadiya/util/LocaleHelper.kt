package com.example.choghadiya.util

import android.app.LocaleManager
import android.content.Context
import android.content.ContextWrapper
import android.content.res.AssetManager
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import android.text.TextUtils
import androidx.core.content.edit
import com.example.choghadiya.data.UserPreferencesRepository
import java.util.Locale

/** A language the app is translated into. [nativeName] is always shown in its own script. */
data class AppLanguage(val tag: String, val nativeName: String, val englishName: String)

object LocaleHelper {

    /** English plus the 22 languages of the Eighth Schedule of the Constitution of India. */
    val SUPPORTED: List<AppLanguage> = listOf(
        AppLanguage("en", "English", "English"),
        AppLanguage("as", "অসমীয়া", "Assamese"),
        AppLanguage("bn", "বাংলা", "Bengali"),
        AppLanguage("brx", "बड़ो", "Bodo"),
        AppLanguage("doi", "डोगरी", "Dogri"),
        AppLanguage("gu", "ગુજરાતી", "Gujarati"),
        AppLanguage("hi", "हिन्दी", "Hindi"),
        AppLanguage("kn", "ಕನ್ನಡ", "Kannada"),
        AppLanguage("ks", "کٲشُر", "Kashmiri"),
        AppLanguage("kok", "कोंकणी", "Konkani"),
        AppLanguage("mai", "मैथिली", "Maithili"),
        AppLanguage("ml", "മലയാളം", "Malayalam"),
        AppLanguage("mni", "ꯃꯩꯇꯩꯂꯣꯟ", "Manipuri"),
        AppLanguage("mr", "मराठी", "Marathi"),
        AppLanguage("ne", "नेपाली", "Nepali"),
        AppLanguage("or", "ଓଡ଼ିଆ", "Odia"),
        AppLanguage("pa", "ਪੰਜਾਬੀ", "Punjabi"),
        AppLanguage("sa", "संस्कृतम्", "Sanskrit"),
        AppLanguage("sat", "ᱥᱟᱱᱛᱟᱲᱤ", "Santali"),
        AppLanguage("sd", "سنڌي", "Sindhi"),
        AppLanguage("ta", "தமிழ்", "Tamil"),
        AppLanguage("te", "తెలుగు", "Telugu"),
        AppLanguage("ur", "اردو", "Urdu")
    )

    /** Language of a new installation, until the user picks another one. */
    const val DEFAULT_TAG = "en"

    /**
     * Decides the language to apply on start-up, or null to keep the current one.
     * A choice made earlier in the app (including "Device language") or in Android's
     * per-app language settings is always kept; only a first start gets [DEFAULT_TAG].
     */
    fun initialTag(hasSavedChoice: Boolean, systemAppLocales: String): String? = when {
        hasSavedChoice -> null
        systemAppLocales.isNotBlank() -> null
        else -> DEFAULT_TAG
    }

    /** Applies [DEFAULT_TAG] on the very first start; remembers an existing system choice. */
    fun applyDefaultIfUnset(context: Context) {
        runCatching {
            val prefs = prefs(context)
            val hasSaved = prefs.contains(UserPreferencesRepository.KEY_LANGUAGE)
            val system = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.getSystemService(LocaleManager::class.java)?.applicationLocales?.toLanguageTags().orEmpty()
            } else ""
            val tag = initialTag(hasSaved, system)
            when {
                tag != null -> setLanguage(context, tag)
                !hasSaved && system.isNotBlank() -> prefs.edit(commit = true) {
                    putString(UserPreferencesRepository.KEY_LANGUAGE, currentTag(context))
                }
            }
        }
    }

    /** Selected language tag, or "" when the app follows the device language. */
    fun currentTag(context: Context): String {
        val raw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.getSystemService(LocaleManager::class.java)?.applicationLocales?.toLanguageTags().orEmpty()
        } else {
            prefs(context).getString(UserPreferencesRepository.KEY_LANGUAGE, "").orEmpty()
        }
        val language = raw.substringBefore(',').substringBefore('-')
        return SUPPORTED.firstOrNull { it.tag == language }?.tag ?: ""
    }

    /**
     * Persists [tag] ("" = device language) without forcing Activity teardown/recreation.
     * Compose applies the new locale immediately in-place via [localizedContext].
     */
    fun setLanguage(context: Context, tag: String) {
        prefs(context).edit(commit = true) { putString(UserPreferencesRepository.KEY_LANGUAGE, tag) }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.getSystemService(LocaleManager::class.java)?.applicationLocales =
                if (tag.isEmpty()) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(tag)
        }
    }

    /** Returns a Context configured with [tag] (or the system default locale when [tag] is empty). */
    fun localizedContext(base: Context, tag: String): Context {
        val locale = targetLocale(tag)
        Locale.setDefault(locale)
        val currentLocales = base.resources.configuration.locales
        val currentLocale = if (!currentLocales.isEmpty) currentLocales[0] else null
        if (currentLocale != null &&
            currentLocale.language == locale.language &&
            TextUtils.getLayoutDirectionFromLocale(currentLocale) == TextUtils.getLayoutDirectionFromLocale(locale) &&
            (tag.isEmpty() || currentLocale == locale)
        ) {
            return base
        }
        val config = Configuration(base.resources.configuration).apply {
            setLocale(locale)
            setLayoutDirection(locale)
        }
        val localizedResources = base.createConfigurationContext(config).resources
        // Wrap `base` via ContextWrapper so Activity / ActivityResultRegistryOwner lookups keep working.
        return object : ContextWrapper(base) {
            override fun getResources(): Resources = localizedResources
            override fun getAssets(): AssetManager = localizedResources.assets
        }
    }

    /**
     * Returns a display-only Context pinned to [tag] without mutating [Locale.getDefault],
     * so specific onboarding steps stay in English regardless of the selected app language.
     */
    fun fixedLanguageContext(base: Context, tag: String): Context {
        val locale = Locale.forLanguageTag(tag)
        val config = Configuration(base.resources.configuration).apply {
            setLocale(locale)
            setLayoutDirection(locale)
        }
        val localizedResources = base.createConfigurationContext(config).resources
        return object : ContextWrapper(base) {
            override fun getResources(): Resources = localizedResources
            override fun getAssets(): AssetManager = localizedResources.assets
        }
    }

    private fun targetLocale(tag: String): Locale {
        if (tag.isNotEmpty()) return Locale.forLanguageTag(tag)
        val systemLocales = Resources.getSystem().configuration.locales
        return if (!systemLocales.isEmpty) systemLocales[0] else Locale.getDefault()
    }

    /** Android 12 and lower have no per-app language API, so wrap the base context on cold start. */
    fun wrap(base: Context): Context {
        applyDefaultIfUnset(base)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return base
        val tag = runCatching { prefs(base).getString(UserPreferencesRepository.KEY_LANGUAGE, "").orEmpty() }
            .getOrDefault("")
        if (tag.isEmpty()) return base
        val locale = Locale.forLanguageTag(tag)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration).apply {
            setLocale(locale)
            setLayoutDirection(locale)
        }
        return base.createConfigurationContext(config)
    }

    private fun prefs(context: Context) =
        (context.applicationContext ?: context).getSharedPreferences(UserPreferencesRepository.PREFS_NAME, Context.MODE_PRIVATE)
}
