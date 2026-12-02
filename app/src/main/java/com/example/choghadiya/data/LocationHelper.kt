package com.example.choghadiya.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.example.choghadiya.model.CityLocation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import java.util.TimeZone
import kotlin.coroutines.resume

/**
 * Device GPS lookup and Android Geocoder integration (with offline IndiaPlaces fallback).
 * Uses framework LocationManager + Geocoder so no proprietary API keys are required.
 */
object LocationHelper {

    data class GpsFix(
        val latitude: Double,
        val longitude: Double,
        val elevationMeters: Int
    )

    sealed interface GpsFetchResult {
        data class Success(val fix: GpsFix) : GpsFetchResult
        data object PermissionMissing : GpsFetchResult
        data object LocationDisabled : GpsFetchResult
        data object Unavailable : GpsFetchResult
    }

    data class ResolvedLocation(
        val city: String,
        val state: String,
        val country: String,
        val timeZoneId: String
    )

    private const val LOCATION_TIMEOUT_MS = 4_000L
    private const val GEOCODE_TIMEOUT_MS = 2_500L
    private const val FRESH_CACHE_MS = 2 * 60 * 1000L

    fun hasLocationPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    fun isLocationEnabled(context: Context): Boolean {
        val manager = context.getSystemService(LocationManager::class.java) ?: return false
        return LocationManagerCompat.isLocationEnabled(manager)
    }

    @SuppressLint("MissingPermission")
    fun getLastKnownFix(context: Context): GpsFix? {
        if (!hasLocationPermission(context)) return null
        val manager = context.getSystemService(LocationManager::class.java) ?: return null
        val providers = enabledProviders(manager)
        return providers
            .mapNotNull { provider -> runCatching { manager.getLastKnownLocation(provider) }.getOrNull() }
            .filter { isValidFix(it) }
            .maxByOrNull { it.time }
            ?.toGpsFix()
    }

    @SuppressLint("MissingPermission")
    suspend fun fetchCurrentLocation(context: Context): GpsFetchResult {
        if (!hasLocationPermission(context)) return GpsFetchResult.PermissionMissing
        val manager = context.getSystemService(LocationManager::class.java) ?: return GpsFetchResult.Unavailable
        if (!LocationManagerCompat.isLocationEnabled(manager)) return GpsFetchResult.LocationDisabled

        val providers = enabledProviders(manager)
        val cached = providers
            .mapNotNull { provider -> runCatching { manager.getLastKnownLocation(provider) }.getOrNull() }
            .filter { isValidFix(it) }
            .maxByOrNull { it.time }

        if (cached != null && System.currentTimeMillis() - cached.time <= FRESH_CACHE_MS) {
            return GpsFetchResult.Success(cached.toGpsFix())
        }

        val activeProviders = providers.filterNot { it == LocationManager.PASSIVE_PROVIDER }
        if (activeProviders.isNotEmpty()) {
            val fresh = withTimeoutOrNull(LOCATION_TIMEOUT_MS) {
                coroutineScope {
                    val channel = Channel<Location?>(activeProviders.size)
                    val jobs = activeProviders.map { provider ->
                        launch { channel.send(requestSingleFix(context, manager, provider)) }
                    }
                    var found: Location? = null
                    repeat(activeProviders.size) {
                        val candidate = channel.receive()
                        if (candidate != null && isValidFix(candidate)) {
                            found = candidate
                            return@repeat
                        }
                    }
                    jobs.forEach { it.cancel() }
                    found
                }
            }
            if (fresh != null) return GpsFetchResult.Success(fresh.toGpsFix())
        }

        return cached?.let { GpsFetchResult.Success(it.toGpsFix()) } ?: GpsFetchResult.Unavailable
    }

    private fun enabledProviders(manager: LocationManager): List<String> = buildList {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) add(LocationManager.FUSED_PROVIDER)
        add(LocationManager.GPS_PROVIDER)
        add(LocationManager.NETWORK_PROVIDER)
        add(LocationManager.PASSIVE_PROVIDER)
    }.filter { runCatching { manager.isProviderEnabled(it) }.getOrDefault(false) }

    @SuppressLint("MissingPermission")
    private suspend fun requestSingleFix(
        context: Context,
        manager: LocationManager,
        provider: String
    ): Location? = suspendCancellableCoroutine { cont ->
        val signal = CancellationSignal()
        cont.invokeOnCancellation { signal.cancel() }
        runCatching {
            LocationManagerCompat.getCurrentLocation(
                manager,
                provider,
                signal,
                ContextCompat.getMainExecutor(context)
            ) { location ->
                if (cont.isActive) cont.resume(location)
            }
        }.onFailure {
            if (cont.isActive) cont.resume(null)
        }
    }

    private fun isValidFix(location: Location): Boolean =
        !location.latitude.isNaN() && !location.longitude.isNaN() &&
            !CityInputValidator.isZeroPoint(location.latitude, location.longitude)

    private fun Location.toGpsFix() = GpsFix(
        latitude = latitude,
        longitude = longitude,
        elevationMeters = if (hasAltitude()) altitude.toInt() else 0
    )

    suspend fun reverseGeocode(
        context: Context,
        latitude: Double,
        longitude: Double,
        indiaPlaces: IndiaPlaces?
    ): ResolvedLocation {
        val loadedPlaces = indiaPlaces ?: runCatching {
            withContext(Dispatchers.IO) { IndiaPlaces.load(context) }
        }.getOrNull()
        val near = loadedPlaces?.let { withContext(Dispatchers.Default) { it.nearest(latitude, longitude) } }
        val zone = CityInputValidator.suggestTimeZone(latitude, longitude, near) ?: TimeZone.getDefault().id

        val nearIndia = near?.takeIf {
            it.second <= CityInputValidator.INDIA_NEAREST_MAX_KM && zone == IndiaPlaces.TIME_ZONE
        }?.first

        val geocoderAddress = if (Geocoder.isPresent()) {
            withTimeoutOrNull(GEOCODE_TIMEOUT_MS) {
                geocodeByCoordinates(context, latitude, longitude)
            }
        } else null

        val city = geocoderAddress?.let { it.locality ?: it.subAdminArea ?: it.featureName }
            ?.takeIf { it.isNotBlank() }
            ?: nearIndia?.name
            ?: ""
        val state = geocoderAddress?.adminArea?.takeIf { it.isNotBlank() }
            ?: nearIndia?.state
            ?: ""
        val country = geocoderAddress?.countryName?.takeIf { it.isNotBlank() }
            ?: if (nearIndia != null) "India" else ""

        return ResolvedLocation(city = city, state = state, country = country, timeZoneId = zone)
    }

    suspend fun searchGlobalCities(
        context: Context,
        query: String,
        indiaPlaces: IndiaPlaces?
    ): List<CityLocation> {
        if (query.trim().length < 3 || !Geocoder.isPresent()) return emptyList()
        val addresses = withTimeoutOrNull(GEOCODE_TIMEOUT_MS) {
            geocodeByName(context, query.trim(), 8)
        }.orEmpty()
        if (addresses.isEmpty()) return emptyList()

        val results = mutableListOf<CityLocation>()
        for (addr in addresses) {
            if (!addr.hasLatitude() || !addr.hasLongitude()) continue
            val lat = addr.latitude
            val lng = addr.longitude
            val namePart = addr.locality ?: addr.subAdminArea ?: addr.featureName ?: continue
            val regionPart = addr.adminArea?.takeIf { it.isNotBlank() && !it.equals(namePart, ignoreCase = true) }
            val countryPart = addr.countryName?.takeIf { it.isNotBlank() }
            val label = listOfNotNull(namePart, regionPart ?: countryPart).joinToString(", ")
            val near = indiaPlaces?.let { withContext(Dispatchers.Default) { it.nearest(lat, lng) } }
            val tz = CityInputValidator.suggestTimeZone(lat, lng, near) ?: TimeZone.getDefault().id
            if (results.none { it.name.equals(label, ignoreCase = true) }) {
                results += CityLocation(label, lat, lng, tz)
            }
        }
        return results
    }

    private suspend fun geocodeByCoordinates(context: Context, lat: Double, lng: Double): Address? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { cont ->
                runCatching {
                    Geocoder(context, Locale.ENGLISH).getFromLocation(lat, lng, 1) { list ->
                        if (cont.isActive) cont.resume(list.firstOrNull())
                    }
                }.onFailure { if (cont.isActive) cont.resume(null) }
            }
        } else {
            withContext(Dispatchers.IO) {
                @Suppress("DEPRECATION")
                runCatching { Geocoder(context, Locale.ENGLISH).getFromLocation(lat, lng, 1)?.firstOrNull() }.getOrNull()
            }
        }

    private suspend fun geocodeByName(context: Context, query: String, maxResults: Int): List<Address> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { cont ->
                runCatching {
                    Geocoder(context, Locale.ENGLISH).getFromLocationName(query, maxResults) { list ->
                        if (cont.isActive) cont.resume(list)
                    }
                }.onFailure { if (cont.isActive) cont.resume(emptyList()) }
            }
        } else {
            withContext(Dispatchers.IO) {
                @Suppress("DEPRECATION")
                runCatching { Geocoder(context, Locale.ENGLISH).getFromLocationName(query, maxResults).orEmpty() }.getOrElse { emptyList() }
            }
        }
}
