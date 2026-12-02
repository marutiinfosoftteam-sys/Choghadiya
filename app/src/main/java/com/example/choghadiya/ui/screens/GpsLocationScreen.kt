package com.example.choghadiya.ui.screens

import android.Manifest
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.choghadiya.R
import com.example.choghadiya.data.CityInputValidator
import com.example.choghadiya.data.IndiaPlaces
import com.example.choghadiya.data.LocationHelper
import com.example.choghadiya.data.PlaceNameParts
import com.example.choghadiya.model.CityLocation
import com.example.choghadiya.ui.theme.AppTheme
import com.example.choghadiya.ui.theme.parchmentBackground
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.TimeZone

private enum class GpsStatus { READY, PERMISSION_DENIED, LOCATION_DISABLED, UNAVAILABLE }

@Composable
fun GpsLocationScreen(
    selectedCity: CityLocation,
    /** City picked in City Search (Settings → Manual): its details are shown and GPS is not used. */
    pickedCity: CityLocation? = null,
    indiaPlaces: IndiaPlaces?,
    onNeedIndiaPlaces: () -> Unit,
    onSaveCity: (CityLocation) -> Unit
) {
    val palette = AppTheme.palette
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val allZones = remember { TimeZone.getAvailableIDs().filter { it.contains('/') && !it.startsWith("Etc/") }.sorted() }

    val source = pickedCity ?: selectedCity
    val initLat = remember(source) { CityInputValidator.toDms(source.latitude, isLatitude = true) }
    val initLng = remember(source) { CityInputValidator.toDms(source.longitude, isLatitude = false) }

    val initialParts = remember(source) { PlaceNameParts.of(source) }
    var city by rememberSaveable { mutableStateOf(initialParts.city) }
    var state by rememberSaveable { mutableStateOf(initialParts.state) }
    var country by rememberSaveable { mutableStateOf(initialParts.country) }
    // "Surat, India": fill in the state from the offline places database once it has loaded.
    var stateLookedUp by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(indiaPlaces) {
        val places = indiaPlaces ?: return@LaunchedEffect
        if (!stateLookedUp && initialParts.isIndia && state.isBlank()) {
            val found = withContext(Dispatchers.Default) {
                PlaceNameParts.stateFor(places, initialParts.city, source.latitude, source.longitude)
            }
            if (state.isBlank()) state = found
        }
        stateLookedUp = true
    }

    var latDeg by rememberSaveable { mutableIntStateOf(initLat.degrees) }
    var latMin by rememberSaveable { mutableIntStateOf(initLat.minutes) }
    var latSec by rememberSaveable { mutableIntStateOf(initLat.seconds) }
    var latHemi by rememberSaveable { mutableStateOf(initLat.hemisphere.toString()) }

    var lngDeg by rememberSaveable { mutableIntStateOf(initLng.degrees) }
    var lngMin by rememberSaveable { mutableIntStateOf(initLng.minutes) }
    var lngSec by rememberSaveable { mutableIntStateOf(initLng.seconds) }
    var lngHemi by rememberSaveable { mutableStateOf(initLng.hemisphere.toString()) }

    var olsonTimezone by rememberSaveable {
        mutableStateOf(
            CityInputValidator.resolveTimeZoneId(source.timeZoneId, allZones) ?: IndiaPlaces.TIME_ZONE
        )
    }
    var elevation by rememberSaveable { mutableStateOf("0") }

    var gpsStatus by remember { mutableStateOf(GpsStatus.READY) }
    var showTimezonePicker by remember { mutableStateOf(false) }
    var showErrors by remember { mutableStateOf(false) }

    fun applyGpsFix(fix: LocationHelper.GpsFix) {
        val dmsLat = CityInputValidator.toDms(fix.latitude, isLatitude = true)
        val dmsLng = CityInputValidator.toDms(fix.longitude, isLatitude = false)
        latDeg = dmsLat.degrees; latMin = dmsLat.minutes; latSec = dmsLat.seconds; latHemi = dmsLat.hemisphere.toString()
        lngDeg = dmsLng.degrees; lngMin = dmsLng.minutes; lngSec = dmsLng.seconds; lngHemi = dmsLng.hemisphere.toString()
        elevation = fix.elevationMeters.toString()
    }

    suspend fun populateFromFix(fix: LocationHelper.GpsFix) {
        applyGpsFix(fix)
        val resolved = LocationHelper.reverseGeocode(
            context = context,
            latitude = fix.latitude,
            longitude = fix.longitude,
            indiaPlaces = indiaPlaces
        )
        if (resolved.city.isNotBlank()) city = resolved.city
        state = resolved.state
        country = resolved.country
        olsonTimezone = CityInputValidator.resolveTimeZoneId(resolved.timeZoneId, allZones) ?: olsonTimezone
        gpsStatus = GpsStatus.READY
    }

    fun fetchLocation() {
        scope.launch {
            val cached = LocationHelper.getLastKnownFix(context)
            if (cached != null) populateFromFix(cached)
            when (val res = LocationHelper.fetchCurrentLocation(context)) {
                is LocationHelper.GpsFetchResult.Success -> populateFromFix(res.fix)
                LocationHelper.GpsFetchResult.PermissionMissing -> gpsStatus = GpsStatus.PERMISSION_DENIED
                LocationHelper.GpsFetchResult.LocationDisabled -> if (cached == null) gpsStatus = GpsStatus.LOCATION_DISABLED
                LocationHelper.GpsFetchResult.Unavailable -> if (cached == null) gpsStatus = GpsStatus.UNAVAILABLE
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) fetchLocation() else gpsStatus = GpsStatus.PERMISSION_DENIED
    }

    LaunchedEffect(Unit) {
        onNeedIndiaPlaces()
        if (pickedCity != null) return@LaunchedEffect // manual pick: keep the chosen city's details
        if (LocationHelper.hasLocationPermission(context)) {
            fetchLocation()
        } else {
            permissionLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        }
    }

    val decimalLat = CityInputValidator.DmsCoordinate(
        latDeg, if (latDeg == 90) 0 else latMin, if (latDeg == 90) 0 else latSec, latHemi.first()
    ).toDecimal()
    val decimalLng = CityInputValidator.DmsCoordinate(
        lngDeg, if (lngDeg == 180) 0 else lngMin, if (lngDeg == 180) 0 else lngSec, lngHemi.first()
    ).toDecimal()
    val offsetDisplay = remember(olsonTimezone) { CityInputValidator.formatUtcOffsetHours(olsonTimezone) }

    Column(
        Modifier
            .fillMaxSize()
            .parchmentBackground()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        when (gpsStatus) {
            GpsStatus.PERMISSION_DENIED -> {
                StatusActionBanner(
                    message = stringResource(R.string.gps_permission_required),
                    actionLabel = stringResource(R.string.gps_grant_permission),
                    onAction = {
                        permissionLauncher.launch(
                            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                        )
                    }
                )
            }
            GpsStatus.LOCATION_DISABLED -> {
                StatusActionBanner(
                    message = stringResource(R.string.gps_location_disabled),
                    actionLabel = stringResource(R.string.gps_enable_location),
                    onAction = {
                        context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                    }
                )
            }
            GpsStatus.UNAVAILABLE -> {
                StatusActionBanner(
                    message = stringResource(R.string.gps_unavailable),
                    actionLabel = stringResource(R.string.gps_retry),
                    onAction = { fetchLocation() }
                )
            }
            GpsStatus.READY -> Unit
        }

        UnderlinedInputField(
            label = stringResource(R.string.gps_field_city),
            value = city,
            onValueChange = { city = it },
            capitalization = KeyboardCapitalization.Words
        )
        if (showErrors && city.isBlank()) {
            Text(stringResource(R.string.gps_error_city), color = palette.warning, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))
        }
        Spacer(Modifier.height(14.dp))

        UnderlinedInputField(
            label = stringResource(R.string.gps_field_state),
            value = state,
            onValueChange = { state = it },
            capitalization = KeyboardCapitalization.Words
        )
        Spacer(Modifier.height(14.dp))

        UnderlinedInputField(
            label = stringResource(R.string.gps_field_country),
            value = country,
            onValueChange = { country = it },
            capitalization = KeyboardCapitalization.Words
        )
        Spacer(Modifier.height(16.dp))

        FieldLabel(stringResource(R.string.gps_field_latitude))
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            DmsDropdown(
                value = latDeg.toString(),
                options = (0..90).map { it.toString() },
                onSelect = { selected ->
                    latDeg = selected.toInt()
                    if (latDeg == 90) { latMin = 0; latSec = 0 }
                },
                modifier = Modifier.weight(1f)
            )
            DmsDropdown(
                value = (if (latDeg == 90) 0 else latMin).toString(),
                options = (if (latDeg == 90) 0..0 else 0..59).map { it.toString() },
                onSelect = { latMin = it.toInt() },
                modifier = Modifier.weight(1f)
            )
            DmsDropdown(
                value = (if (latDeg == 90) 0 else latSec).toString(),
                options = (if (latDeg == 90) 0..0 else 0..59).map { it.toString() },
                onSelect = { latSec = it.toInt() },
                modifier = Modifier.weight(1f)
            )
            DmsDropdown(
                value = latHemi,
                options = listOf("N", "S"),
                onSelect = { latHemi = it },
                modifier = Modifier.weight(0.85f)
            )
        }
        Spacer(Modifier.height(16.dp))

        FieldLabel(stringResource(R.string.gps_field_longitude))
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            DmsDropdown(
                value = lngDeg.toString(),
                options = (0..180).map { it.toString() },
                onSelect = { selected ->
                    lngDeg = selected.toInt()
                    if (lngDeg == 180) { lngMin = 0; lngSec = 0 }
                },
                modifier = Modifier.weight(1f)
            )
            DmsDropdown(
                value = (if (lngDeg == 180) 0 else lngMin).toString(),
                options = (if (lngDeg == 180) 0..0 else 0..59).map { it.toString() },
                onSelect = { lngMin = it.toInt() },
                modifier = Modifier.weight(1f)
            )
            DmsDropdown(
                value = (if (lngDeg == 180) 0 else lngSec).toString(),
                options = (if (lngDeg == 180) 0..0 else 0..59).map { it.toString() },
                onSelect = { lngSec = it.toInt() },
                modifier = Modifier.weight(1f)
            )
            DmsDropdown(
                value = lngHemi,
                options = listOf("E", "W"),
                onSelect = { lngHemi = it },
                modifier = Modifier.weight(0.85f)
            )
        }
        if (showErrors && CityInputValidator.isZeroPoint(decimalLat, decimalLng)) {
            Text(stringResource(R.string.gps_error_coords), color = palette.warning, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
        }
        Spacer(Modifier.height(16.dp))

        FieldLabel(stringResource(R.string.gps_field_timezone))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showTimezonePicker = true }
        ) {
            Column(Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 40.dp)
                        .padding(horizontal = 4.dp)
                ) {
                    Text(
                        olsonTimezone,
                        color = palette.textPrimary,
                        fontSize = 17.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(Icons.Rounded.ArrowDropDown, contentDescription = null, tint = palette.textPrimary)
                }
                HorizontalDivider(color = palette.textSecondary.copy(alpha = 0.7f), thickness = 1.dp)
            }
        }
        Spacer(Modifier.height(16.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(Modifier.weight(1f)) {
                UnderlinedInputField(
                    label = stringResource(R.string.gps_field_elevation),
                    value = elevation,
                    onValueChange = { elevation = it },
                    keyboardType = KeyboardType.Number
                )
            }
            Column(Modifier.weight(1f)) {
                FieldLabel(stringResource(R.string.gps_field_offset))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 38.dp)
                        .padding(horizontal = 4.dp)
                ) {
                    Text(offsetDisplay, color = palette.textPrimary, fontSize = 17.sp)
                }
                HorizontalDivider(color = palette.textSecondary.copy(alpha = 0.7f), thickness = 1.dp)
            }
        }

        Spacer(Modifier.height(28.dp))

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            Button(
                onClick = {
                    val zeroPoint = CityInputValidator.isZeroPoint(decimalLat, decimalLng)
                    val unchangedPick = pickedCity != null &&
                        city == initialParts.city && country == initialParts.country &&
                        latDeg == initLat.degrees && latMin == initLat.minutes && latSec == initLat.seconds &&
                        latHemi == initLat.hemisphere.toString() &&
                        lngDeg == initLng.degrees && lngMin == initLng.minutes && lngSec == initLng.seconds &&
                        lngHemi == initLng.hemisphere.toString() &&
                        olsonTimezone == (CityInputValidator.resolveTimeZoneId(pickedCity.timeZoneId, allZones) ?: IndiaPlaces.TIME_ZONE)
                    if (unchangedPick) {
                        // Nothing edited: use the picked city itself (exact coordinates and name).
                        onSaveCity(pickedCity!!)
                    } else if (city.isNotBlank() && !zeroPoint) {
                        val suffix = country.trim().ifBlank { state.trim() }
                        val displayName = if (suffix.isBlank()) city.trim() else "${city.trim()}, $suffix"
                        onSaveCity(CityLocation(displayName, decimalLat, decimalLng, olsonTimezone))
                    } else {
                        showErrors = true
                    }
                },
                shape = RoundedCornerShape(4.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.fab,
                    contentColor = Color.White
                )
            ) {
                Text(
                    stringResource(R.string.action_save),
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 2.dp)
                )
            }
        }
        Spacer(Modifier.height(24.dp))
    }

    if (showTimezonePicker) {
        TimezonePickerDialog(
            zones = allZones,
            selected = olsonTimezone,
            onSelect = {
                olsonTimezone = it
                showTimezonePicker = false
            },
            onDismiss = { showTimezonePicker = false }
        )
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(
        text = text,
        color = AppTheme.palette.textPrimary,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        modifier = Modifier.padding(bottom = 4.dp)
    )
}

@Composable
private fun UnderlinedInputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.None,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    val palette = AppTheme.palette
    Column(Modifier.fillMaxWidth()) {
        FieldLabel(label)
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 38.dp)
                .padding(horizontal = 4.dp)
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(color = palette.textPrimary, fontSize = 17.sp),
                cursorBrush = SolidColor(palette.accent),
                keyboardOptions = KeyboardOptions(
                    capitalization = capitalization,
                    keyboardType = keyboardType,
                    imeAction = ImeAction.Next
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
        HorizontalDivider(color = palette.textSecondary.copy(alpha = 0.7f), thickness = 1.dp)
    }
}

@Composable
private fun DmsDropdown(
    value: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = AppTheme.palette
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier.clickable { expanded = true }) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 38.dp)
                    .padding(horizontal = 4.dp)
            ) {
                Text(value, color = palette.textPrimary, fontSize = 16.sp, modifier = Modifier.weight(1f))
                Icon(Icons.Rounded.ArrowDropDown, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.size(20.dp))
            }
            HorizontalDivider(color = palette.textSecondary.copy(alpha = 0.7f), thickness = 1.dp)
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.heightIn(max = 320.dp)
        ) {
            options.forEach { opt ->
                DropdownMenuItem(
                    text = { Text(opt) },
                    onClick = {
                        expanded = false
                        onSelect(opt)
                    }
                )
            }
        }
    }
}

@Composable
private fun StatusActionBanner(
    message: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    val palette = AppTheme.palette
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
    ) {
        Text(message, color = palette.warning, fontSize = 13.sp, modifier = Modifier.weight(1f))
        TextButton(onClick = onAction) {
            Text(actionLabel, color = palette.accent, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun TimezonePickerDialog(
    zones: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var filter by remember { mutableStateOf("") }
    val filtered = remember(filter, zones) {
        val q = filter.trim()
        if (q.isEmpty()) zones
        else zones.filter { it.contains(q, ignoreCase = true) }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.gps_field_timezone)) },
        text = {
            Column(Modifier.heightIn(max = 420.dp)) {
                OutlinedTextField(
                    value = filter,
                    onValueChange = { filter = it },
                    placeholder = { Text(stringResource(R.string.search_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                LazyColumn {
                    items(filtered, key = { it }) { zone ->
                        Text(
                            text = zone,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (zone == selected) FontWeight.Bold else FontWeight.Normal,
                            color = if (zone == selected) AppTheme.palette.accent else AppTheme.palette.textPrimary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(zone) }
                                .padding(vertical = 10.dp, horizontal = 4.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.dialog_cancel)) } }
    )
}
