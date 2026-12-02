package com.example.choghadiya.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.example.choghadiya.model.CityLocation
import com.example.choghadiya.model.MuhuratIconStyle
import com.example.choghadiya.model.SunriseMode
import com.example.choghadiya.model.ThemeMode
import org.json.JSONArray
import org.json.JSONObject

class UserPreferencesRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var selectedCity: CityLocation
        get() {
            val d = CityDatabase.DEFAULT_CITY
            val name = prefs.getString(KEY_CITY_NAME, null) ?: return d
            val lat = prefs.getString(KEY_CITY_LAT, null)?.toDoubleOrNull()?.takeIf { it.isFinite() && it in -90.0..90.0 } ?: return d
            val lng = prefs.getString(KEY_CITY_LNG, null)?.toDoubleOrNull()?.takeIf { it.isFinite() && it in -180.0..180.0 } ?: return d
            val tz = prefs.getString(KEY_CITY_TZ, null)?.takeIf { it.isNotBlank() } ?: return d
            return CityLocation(name, lat, lng, tz)
        }
        set(value) = prefs.edit {
            putString(KEY_CITY_NAME, value.name)
            putString(KEY_CITY_LAT, value.latitude.toString())
            putString(KEY_CITY_LNG, value.longitude.toString())
            putString(KEY_CITY_TZ, value.timeZoneId)
        }

    var is24HourFormat: Boolean
        get() = prefs.getBoolean(KEY_24_HOUR, true)
        set(value) = prefs.edit { putBoolean(KEY_24_HOUR, value) }

    var showRahuKala: Boolean
        get() = prefs.getBoolean(KEY_SHOW_RAHU, true)
        set(value) = prefs.edit { putBoolean(KEY_SHOW_RAHU, value) }

    var themeMode: ThemeMode
        get() = enumOrDefault(prefs.getString(KEY_THEME, null), ThemeMode.LIGHT)
        set(value) = prefs.edit { putString(KEY_THEME, value.name) }

    var muhuratIconStyle: MuhuratIconStyle
        get() = enumOrDefault(prefs.getString(KEY_MUHURAT_ICON, null), MuhuratIconStyle.TRADITIONAL)
        set(value) = prefs.edit { putString(KEY_MUHURAT_ICON, value.name) }

    var sunriseMode: SunriseMode
        get() = enumOrDefault(prefs.getString(KEY_SUNRISE_MODE, null), SunriseMode.HINDU)
        set(value) = prefs.edit { putString(KEY_SUNRISE_MODE, value.name) }

    var onboardingCompleted: Boolean
        get() = prefs.getBoolean(KEY_ONBOARDING_COMPLETED, false)
        set(value) = prefs.edit { putBoolean(KEY_ONBOARDING_COMPLETED, value) }

    var customCities: List<CityLocation>
        get() = runCatching {
            val array = JSONArray(prefs.getString(KEY_CUSTOM_CITIES, "[]"))
            (0 until array.length()).mapNotNull { i ->
                val o = array.getJSONObject(i)
                val lat = o.getDouble("lat")
                val lng = o.getDouble("lng")
                if (lat.isFinite() && lat in -90.0..90.0 && lng.isFinite() && lng in -180.0..180.0) {
                    CityLocation(o.getString("name"), lat, lng, o.getString("tz"))
                } else null
            }
        }.getOrDefault(emptyList())
        set(value) {
            val array = JSONArray()
            value.forEach {
                array.put(JSONObject().put("name", it.name).put("lat", it.latitude).put("lng", it.longitude).put("tz", it.timeZoneId))
            }
            prefs.edit { putString(KEY_CUSTOM_CITIES, array.toString()) }
        }

    private inline fun <reified T : Enum<T>> enumOrDefault(name: String?, default: T): T =
        enumValues<T>().firstOrNull { it.name == name } ?: default

    companion object {
        const val PREFS_NAME = "choghadiya_prefs"
        /** Read directly by [com.example.choghadiya.util.LocaleHelper] before an Activity exists. */
        const val KEY_LANGUAGE = "language_tag"

        private const val KEY_CITY_NAME = "city_name_v2"
        private const val KEY_CITY_LAT = "city_lat_v2"
        private const val KEY_CITY_LNG = "city_lng_v2"
        private const val KEY_CITY_TZ = "city_tz_v2"
        private const val KEY_24_HOUR = "is_24_hour"
        private const val KEY_SHOW_RAHU = "show_rahu_kala"
        private const val KEY_THEME = "theme_mode"
        private const val KEY_MUHURAT_ICON = "muhurat_icon_style"
        private const val KEY_SUNRISE_MODE = "sunrise_mode_v2"
        private const val KEY_CUSTOM_CITIES = "custom_cities"
        private const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"
    }
}
