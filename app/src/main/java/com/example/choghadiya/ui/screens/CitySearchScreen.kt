package com.example.choghadiya.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.choghadiya.R
import com.example.choghadiya.data.CityDatabase
import com.example.choghadiya.data.CityInputValidator
import com.example.choghadiya.data.IndiaPlaces
import com.example.choghadiya.data.LocationHelper
import com.example.choghadiya.model.CityLocation
import com.example.choghadiya.ui.components.SectionLabel
import com.example.choghadiya.ui.theme.AppTheme
import com.example.choghadiya.ui.theme.parchmentBackground
import com.example.choghadiya.util.formatCoordinate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.TimeZone

@Composable
fun CitySearchScreen(
    selectedCity: CityLocation,
    customCities: List<CityLocation>,
    indiaPlaces: IndiaPlaces?,
    onNeedIndiaPlaces: () -> Unit,
    onCitySelected: (CityLocation) -> Unit,
    onDeleteCity: (CityLocation) -> Unit
) {
    val palette = AppTheme.palette
    val context = LocalContext.current
    var query by rememberSaveable { mutableStateOf("") }

    val q = query.trim()
    val custom = if (q.isEmpty()) emptyList() else customCities.filter { it.name.contains(q, ignoreCase = true) }
    val builtIn = if (q.isEmpty()) emptyList() else CityDatabase.CITIES.filter { it.name.contains(q, ignoreCase = true) }

    // Offline search across every city, town and village in India (GeoNames data),
    // plus quiet platform Geocoder fallback when offline matches are scarce.
    LaunchedEffect(Unit) { onNeedIndiaPlaces() }
    var placeResult by remember { mutableStateOf<IndiaPlaces.SearchResult?>(null) }
    var globalResults by remember { mutableStateOf<List<CityLocation>>(emptyList()) }

    LaunchedEffect(q, indiaPlaces) {
        globalResults = emptyList()
        if (q.isEmpty()) {
            placeResult = null
            return@LaunchedEffect
        }
        val offlineRes = indiaPlaces?.let { withContext(Dispatchers.Default) { it.search(q) } }
        placeResult = offlineRes
        if (q.length >= 3 && builtIn.size + (offlineRes?.places?.size ?: 0) < 3) {
            delay(150)
            globalResults = LocationHelper.searchGlobalCities(context, q, indiaPlaces)
        }
    }

    // Hide database entries that duplicate a built-in city already listed above.
    val places = placeResult?.places.orEmpty().filterNot { place ->
        builtIn.any { city ->
            city.name.startsWith(place.name, ignoreCase = true) &&
                IndiaPlaces.distanceKm(city.latitude, city.longitude, place.latitude, place.longitude) < 15.0
        }
    }
    val dedupedGlobal = globalResults.filterNot { g ->
        builtIn.any { IndiaPlaces.distanceKm(it.latitude, it.longitude, g.latitude, g.longitude) < 15.0 } ||
            places.any { IndiaPlaces.distanceKm(it.latitude, it.longitude, g.latitude, g.longitude) < 15.0 }
    }

    Column(
        Modifier
            .fillMaxSize()
            .parchmentBackground()
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 42.dp)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(
                            text = stringResource(R.string.search_hint),
                            color = palette.textSecondary.copy(alpha = 0.85f),
                            fontSize = 18.sp
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = TextStyle(color = palette.textPrimary, fontSize = 18.sp),
                        cursorBrush = SolidColor(palette.accent),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Search
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Rounded.Clear, stringResource(R.string.cd_clear), tint = palette.textSecondary)
                    }
                }
            }
            HorizontalDivider(color = palette.textPrimary.copy(alpha = 0.7f), thickness = 1.dp)
        }

        if (q.isNotEmpty()) {
            LazyColumn(Modifier.fillMaxSize()) {
                if (custom.isNotEmpty()) {
                    item { SectionLabel(stringResource(R.string.my_cities)) }
                    items(custom, key = { "c:" + it.name + it.latitude + it.longitude }) { city ->
                        CityRow(
                            city = city,
                            selected = city.sameAs(selectedCity),
                            isCustom = true,
                            onClick = { onCitySelected(city) },
                            onDelete = { onDeleteCity(city) }
                        )
                    }
                }
                if (builtIn.isNotEmpty()) {
                    item { SectionLabel(stringResource(R.string.all_cities)) }
                    items(builtIn, key = { "b:" + it.name }) { city ->
                        CityRow(
                            city = city,
                            selected = city.sameAs(selectedCity),
                            isCustom = false,
                            onClick = { onCitySelected(city) },
                            onDelete = null
                        )
                    }
                }
                if (places.isNotEmpty()) {
                    item { SectionLabel(stringResource(R.string.places_section)) }
                    items(places, key = { "p:" + it.index }) { place ->
                        val city = place.toCityLocation()
                        CityRow(
                            city = city,
                            selected = city.sameAs(selectedCity),
                            isCustom = false,
                            onClick = { onCitySelected(city) },
                            onDelete = null,
                            detail = place.district.takeIf { it.isNotBlank() },
                            icon = Icons.Rounded.Place
                        )
                    }
                    val total = placeResult?.totalMatches ?: 0
                    if (total > places.size) {
                        item {
                            Text(
                                stringResource(R.string.places_more, places.size.toString(), total.toString()),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                            )
                        }
                    }
                }
                if (dedupedGlobal.isNotEmpty()) {
                    item { SectionLabel(stringResource(R.string.global_cities_section)) }
                    items(dedupedGlobal, key = { "g:" + it.name + it.latitude + it.longitude }) { city ->
                        CityRow(
                            city = city,
                            selected = city.sameAs(selectedCity),
                            isCustom = false,
                            onClick = { onCitySelected(city) },
                            onDelete = null
                        )
                    }
                }
                if (custom.isEmpty() && builtIn.isEmpty() && places.isEmpty() && dedupedGlobal.isEmpty() && indiaPlaces != null) {
                    item {
                        Text(
                            stringResource(R.string.no_results, q),
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                            modifier = Modifier.padding(24.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CityRow(
    city: CityLocation,
    selected: Boolean,
    isCustom: Boolean,
    onClick: () -> Unit,
    onDelete: (() -> Unit)?,
    detail: String? = null,
    icon: ImageVector = if (isCustom) Icons.Rounded.LocationCity else Icons.Rounded.Public
) {
    val palette = AppTheme.palette
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .then(if (selected) Modifier.background(palette.currentRow) else Modifier)
            .clickable(onClick = onClick)
            .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp)
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = palette.textSecondary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(city.name, style = MaterialTheme.typography.bodyLarge, color = palette.textPrimary)
            Text(
                (if (detail != null) "$detail · " else "") +
                    "${formatCoordinate(city.latitude)}, ${formatCoordinate(city.longitude)} · ${city.timeZoneId}",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
        }
        if (selected) {
            Icon(Icons.Rounded.Check, stringResource(R.string.cd_selected), tint = palette.accent, modifier = Modifier.padding(horizontal = 8.dp))
        }
        if (onDelete != null) {
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.Delete, stringResource(R.string.cd_delete_city, city.name), tint = palette.textSecondary)
            }
        }
    }
    HorizontalDivider(color = palette.border, thickness = 0.5.dp)
}

@Composable
fun AddCustomCityDialog(
    initialName: String = "",
    indiaPlaces: IndiaPlaces?,
    onDismiss: () -> Unit,
    onAddCity: (CityLocation) -> Unit
) {
    val palette = AppTheme.palette
    val allZones = remember { TimeZone.getAvailableIDs().filter { it.contains('/') && !it.startsWith("Etc/") }.sorted() }
    var name by rememberSaveable { mutableStateOf(initialName) }
    var latitude by rememberSaveable { mutableStateOf("") }
    var longitude by rememberSaveable { mutableStateOf("") }
    var timeZoneId by rememberSaveable { mutableStateOf(TimeZone.getDefault().id) }
    var timeZoneEditedByUser by rememberSaveable { mutableStateOf(false) }
    var showErrors by rememberSaveable { mutableStateOf(false) }

    val lat = CityInputValidator.parseLatitude(latitude)
    val lng = CityInputValidator.parseLongitude(longitude)
    val nameOk = name.isNotBlank()
    val zeroPoint = CityInputValidator.isZeroPoint(lat, lng)
    val latOk = CityInputValidator.isValidLatitude(lat) && !zeroPoint
    val lngOk = CityInputValidator.isValidLongitude(lng) && !zeroPoint
    val resolvedTz = CityInputValidator.resolveTimeZoneId(timeZoneId, allZones)
    val tzOk = resolvedTz != null
    val suggestions = if (tzOk) emptyList() else {
        val tzQuery = timeZoneId.trim()
        val matches = allZones.filter { it.contains(tzQuery, ignoreCase = true) }.take(6)
        if (tzQuery.equals("ist", ignoreCase = true) ||
            (tzQuery.length >= 2 && "india".startsWith(tzQuery, ignoreCase = true))
        ) {
            (listOf(IndiaPlaces.TIME_ZONE) + matches).distinct().take(6)
        } else {
            matches
        }
    }

    // Automatic time zone: nearest known place in India, else nearest global/built-in anchor city.
    var nearest by remember { mutableStateOf<Pair<IndiaPlaces.Place, Double>?>(null) }
    var detectedZone by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(lat, lng, indiaPlaces, latOk, lngOk) {
        nearest = null
        detectedZone = null
        if (!latOk || !lngOk) return@LaunchedEffect
        delay(50)
        val near = indiaPlaces?.let { withContext(Dispatchers.Default) { it.nearest(lat!!, lng!!) } }
        val zone = CityInputValidator.suggestTimeZone(lat!!, lng!!, near)
        detectedZone = zone
        nearest = near?.takeIf {
            it.second <= CityInputValidator.INDIA_NEAREST_MAX_KM &&
                (zone == null || zone == IndiaPlaces.TIME_ZONE)
        }
        if (!timeZoneEditedByUser) zone?.let { timeZoneId = it }
    }
    val warnings = if (latOk && lngOk && tzOk) CityInputValidator.warnings(lat!!, lng!!, resolvedTz!!) else emptyList()

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.AddLocationAlt, contentDescription = null) },
        title = { Text(stringResource(R.string.add_city_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.field_city_name)) },
                    isError = showErrors && !nameOk,
                    supportingText = if (showErrors && !nameOk) ({ Text(stringResource(R.string.error_name)) }) else null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = latitude,
                    onValueChange = { latitude = it },
                    label = { Text(stringResource(R.string.field_latitude)) },
                    isError = showErrors && !latOk,
                    supportingText = when {
                        showErrors && zeroPoint -> ({ Text(stringResource(R.string.error_zero_coordinates)) })
                        showErrors && !latOk -> ({ Text(stringResource(R.string.error_latitude)) })
                        else -> null
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, autoCorrectEnabled = false, imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = longitude,
                    onValueChange = { longitude = it },
                    label = { Text(stringResource(R.string.field_longitude)) },
                    isError = showErrors && !lngOk,
                    supportingText = if (showErrors && !lngOk) ({ Text(stringResource(R.string.error_longitude)) }) else null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, autoCorrectEnabled = false, imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = timeZoneId,
                    onValueChange = { timeZoneId = it; timeZoneEditedByUser = true },
                    label = { Text(stringResource(R.string.field_timezone)) },
                    isError = (showErrors || timeZoneId.isNotBlank()) && !tzOk,
                    supportingText = if (showErrors && !tzOk) ({ Text(stringResource(R.string.error_timezone)) }) else null,
                    singleLine = true,
                    trailingIcon = {
                        if (timeZoneId.isNotEmpty()) {
                            IconButton(onClick = { timeZoneId = "" }) { Icon(Icons.Rounded.Clear, stringResource(R.string.cd_clear)) }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                suggestions.forEach { zone ->
                    Surface(
                        color = AppTheme.palette.background,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { timeZoneId = zone; timeZoneEditedByUser = true }
                    ) {
                        Text(
                            zone,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }
                nearest?.let { (place, km) ->
                    InfoLine(
                        stringResource(R.string.add_city_nearest, place.displayName, String.format(Locale.ENGLISH, "%.1f", km)),
                        palette.textSecondary
                    )
                }
                if (detectedZone != null && detectedZone == resolvedTz) {
                    InfoLine(stringResource(R.string.add_city_tz_auto, resolvedTz!!), palette.good)
                }
                warnings.forEach { warning ->
                    InfoLine(
                        when (warning) {
                            is CityInputValidator.Warning.TimeZoneMismatch ->
                                stringResource(R.string.add_city_tz_mismatch, String.format(Locale.ENGLISH, "%.1f", warning.hours))
                            CityInputValidator.Warning.OutsideIndiaWithIst -> stringResource(R.string.add_city_outside_india)
                        },
                        palette.warning
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (nameOk && latOk && lngOk && tzOk) {
                    onAddCity(CityLocation(name.trim(), lat!!, lng!!, resolvedTz!!))
                } else {
                    showErrors = true
                }
            }) { Text(stringResource(R.string.action_add)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.dialog_cancel)) } }
    )
}

@Composable
private fun InfoLine(text: String, color: androidx.compose.ui.graphics.Color) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = color,
        modifier = Modifier.padding(top = 6.dp)
    )
}
