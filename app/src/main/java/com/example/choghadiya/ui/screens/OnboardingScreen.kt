package com.example.choghadiya.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.GpsOff
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import com.example.choghadiya.R
import com.example.choghadiya.data.CityDatabase
import com.example.choghadiya.data.IndiaPlaces
import com.example.choghadiya.data.LocationHelper
import com.example.choghadiya.model.CityLocation
import com.example.choghadiya.ui.components.AppLogo
import com.example.choghadiya.ui.components.CappedFontScale
import com.example.choghadiya.ui.components.GradientIcon
import com.example.choghadiya.ui.components.IconGradients
import com.example.choghadiya.ui.theme.AppTheme
import com.example.choghadiya.ui.theme.parchmentBackground
import com.example.choghadiya.util.LocaleHelper
import com.example.choghadiya.util.formatCoordinate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class OnboardingCityState {
    WAITING_PERMISSION,
    DETECTING,
    DETECTED,
    DENIED_DEFAULT_MUMBAI,
    GPS_OFF_DEFAULT_MUMBAI,
    MANUAL_SELECTED
}

/**
 * First-launch 3-step onboarding rendered on the same watermarked parchment background
 * as the rest of Choghadiya. Shows Welcome -> Language -> Location/City before Home.
 */
@Composable
fun OnboardingScreen(
    step: Int,
    onStepChanged: (Int) -> Unit,
    languageTag: String,
    selectedCity: CityLocation,
    indiaPlaces: IndiaPlaces?,
    onNeedIndiaPlaces: () -> Unit,
    onLanguageSelected: (String) -> Unit,
    onCitySelected: (CityLocation) -> Unit,
    onFinish: () -> Unit
) {
    BackHandler(enabled = step > 0) { onStepChanged(step - 1) }

    Box(
        Modifier
            .fillMaxSize()
            .parchmentBackground()
            .systemBarsPadding()
    ) {
        Column(Modifier.fillMaxSize()) {
            InEnglish(enabled = step != 1) {
                OnboardingStepBar(
                    step = step,
                    onBack = if (step > 0) ({ onStepChanged(step - 1) }) else null
                )
            }

            AnimatedContent(
                targetState = step,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                label = "onboarding_step",
                modifier = Modifier.weight(1f)
            ) { activeStep ->
                when (activeStep) {
                    0 -> InEnglish {
                        WelcomeOnboardingStep(onNext = { onStepChanged(1) })
                    }
                    1 -> LanguageOnboardingStep(
                        languageTag = languageTag,
                        onLanguageSelected = onLanguageSelected,
                        onNext = { onStepChanged(2) }
                    )
                    else -> InEnglish {
                        LocationCityOnboardingStep(
                            selectedCity = selectedCity,
                            indiaPlaces = indiaPlaces,
                            onNeedIndiaPlaces = onNeedIndiaPlaces,
                            onCitySelected = onCitySelected,
                            onFinish = onFinish
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InEnglish(
    enabled: Boolean = true,
    content: @Composable () -> Unit
) {
    if (!enabled) {
        content()
        return
    }
    val baseContext = LocalContext.current
    val englishContext = remember(baseContext) {
        LocaleHelper.fixedLanguageContext(baseContext, "en")
    }
    val englishResources = remember(englishContext) { englishContext.resources }
    val englishConfig = remember(englishResources) { englishResources.configuration }
    CompositionLocalProvider(
        LocalContext provides englishContext,
        LocalConfiguration provides englishConfig,
        LocalResources provides englishResources,
        content = content
    )
}

@Composable
private fun OnboardingStepBar(
    step: Int,
    onBack: (() -> Unit)?
) {
    val palette = AppTheme.palette
    CappedFontScale {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            if (onBack != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = palette.surface.copy(alpha = 0.82f),
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier.size(38.dp)
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.fillMaxSize()) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = palette.textPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            } else {
                Spacer(Modifier.size(38.dp))
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(3) { index ->
                    val active = index == step
                    val completed = index < step
                    Box(
                        Modifier
                            .height(8.dp)
                            .width(if (active) 26.dp else 8.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    active -> palette.header
                                    completed -> palette.accent.copy(alpha = 0.65f)
                                    else -> palette.border.copy(alpha = 0.7f)
                                }
                            )
                    )
                }
            }

            Box(
                contentAlignment = Alignment.CenterEnd,
                modifier = Modifier.width(38.dp)
            ) {
                Text(
                    text = stringResource(R.string.onb_step, (step + 1).toString(), "3"),
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.accent,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun WelcomeOnboardingStep(onNext: () -> Unit) {
    val palette = AppTheme.palette
    val cardAlpha = if (palette.isDark) 0.90f else 0.78f

    CappedFontScale(max = 1.15f) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = palette.surface.copy(alpha = cardAlpha),
                border = BorderStroke(1.5.dp, palette.border),
                modifier = Modifier.size(68.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(6.dp)) {
                    AppLogo(size = 54.dp)
                }
            }

            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.app_name),
                fontSize = 28.sp,
                lineHeight = 32.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.2).sp,
                color = palette.textPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(5.dp))
            Box(
                Modifier
                    .width(42.dp)
                    .height(2.5.dp)
                    .clip(CircleShape)
                    .background(palette.header)
            )
            Spacer(Modifier.height(5.dp))
            Text(
                text = stringResource(R.string.app_tagline),
                fontSize = 14.5.sp,
                lineHeight = 19.sp,
                fontWeight = FontWeight.Medium,
                color = palette.textSecondary,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(10.dp))

            // Fits cleanly within one viewport without scrolling: hero image adapts to available height.
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = palette.surface.copy(alpha = cardAlpha),
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                    ) {
                        Image(
                            painter = painterResource(R.drawable.onboarding_hero),
                            contentDescription = stringResource(R.string.app_tagline),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(4.dp)
                        )
                    }

                    HorizontalDivider(
                        color = palette.border.copy(alpha = 0.7f),
                        modifier = Modifier.padding(vertical = 8.dp)
                    )

                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OnboardingFeatureRow(
                            icon = {
                                GradientIcon(Icons.Rounded.WbTwilight, IconGradients.sunrise, size = 20.dp)
                            },
                            title = stringResource(R.string.onb_feat_timings_title),
                            description = stringResource(R.string.onb_feat_timings_desc)
                        )
                        OnboardingFeatureRow(
                            icon = {
                                GradientIcon(Icons.Rounded.Translate, IconGradients.language, size = 20.dp)
                            },
                            title = stringResource(R.string.onb_feat_lang_title),
                            description = stringResource(R.string.onb_feat_lang_desc)
                        )
                        OnboardingFeatureRow(
                            icon = {
                                GradientIcon(Icons.Rounded.TravelExplore, IconGradients.citySearch, size = 20.dp)
                            },
                            title = stringResource(R.string.onb_feat_city_title),
                            description = stringResource(R.string.onb_feat_city_desc)
                        )
                    }
                }
            }

            OnboardingPrimaryButton(
                text = stringResource(R.string.onb_get_started),
                onClick = onNext
            )
        }
    }
}

@Composable
private fun OnboardingFeatureRow(
    icon: @Composable () -> Unit,
    title: String,
    description: String
) {
    val palette = AppTheme.palette
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = palette.rowBackground.copy(alpha = 0.85f),
            border = BorderStroke(1.dp, palette.border.copy(alpha = 0.65f)),
            modifier = Modifier.size(36.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                icon()
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 13.5.sp,
                lineHeight = 17.sp,
                color = palette.textPrimary,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = description,
                fontSize = 12.sp,
                lineHeight = 15.5.sp,
                color = palette.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun LanguageOnboardingStep(
    languageTag: String,
    onLanguageSelected: (String) -> Unit,
    onNext: () -> Unit
) {
    val palette = AppTheme.palette
    val cardAlpha = if (palette.isDark) 0.90f else 0.78f
    val options = rememberAppLanguageOptions()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
    ) {
        OnboardingStepHeader(
            icon = Icons.Rounded.Language,
            iconColors = IconGradients.addCity,
            title = stringResource(R.string.onb_lang_title),
            subtitle = stringResource(R.string.onb_lang_subtitle),
            cardAlpha = cardAlpha,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = palette.surface.copy(alpha = cardAlpha),
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .selectableGroup()
            ) {
                itemsIndexed(options, key = { _, item -> item.first.ifEmpty { "device" } }) { index, (tag, nativeName, englishName) ->
                    val selected = tag == languageTag
                    LanguageOptionRow(
                        nativeName = nativeName,
                        englishName = englishName,
                        selected = selected,
                        selectedColor = palette.currentRow.copy(alpha = 0.92f),
                        onClick = { if (!selected) onLanguageSelected(tag) }
                    )
                    if (index < options.lastIndex) {
                        HorizontalDivider(color = palette.border.copy(alpha = 0.65f))
                    }
                }
            }
        }

        OnboardingPrimaryButton(
            text = stringResource(R.string.onb_continue),
            onClick = onNext
        )
    }
}

@Composable
private fun LocationCityOnboardingStep(
    selectedCity: CityLocation,
    indiaPlaces: IndiaPlaces?,
    onNeedIndiaPlaces: () -> Unit,
    onCitySelected: (CityLocation) -> Unit,
    onFinish: () -> Unit
) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val palette = AppTheme.palette
    val scope = rememberCoroutineScope()
    val cardAlpha = if (palette.isDark) 0.90f else 0.80f

    var cityState by rememberSaveable { mutableStateOf(OnboardingCityState.WAITING_PERMISSION) }
    var hasPromptedPermission by rememberSaveable { mutableStateOf(false) }
    var denialCount by rememberSaveable { mutableIntStateOf(0) }
    var showManualSearch by rememberSaveable { mutableStateOf(false) }
    var manualQuery by rememberSaveable { mutableStateOf("") }

    fun applyDefaultMumbai(targetState: OnboardingCityState) {
        onCitySelected(CityDatabase.MUMBAI)
        cityState = targetState
    }

    fun detectCityFromGps() {
        cityState = OnboardingCityState.DETECTING
        scope.launch {
            val cached = LocationHelper.getLastKnownFix(context)
            val fix = when (val fresh = LocationHelper.fetchCurrentLocation(context)) {
                is LocationHelper.GpsFetchResult.Success -> fresh.fix
                LocationHelper.GpsFetchResult.PermissionMissing -> {
                    applyDefaultMumbai(OnboardingCityState.DENIED_DEFAULT_MUMBAI)
                    return@launch
                }
                LocationHelper.GpsFetchResult.LocationDisabled -> {
                    if (cached != null) cached else {
                        applyDefaultMumbai(OnboardingCityState.GPS_OFF_DEFAULT_MUMBAI)
                        return@launch
                    }
                }
                LocationHelper.GpsFetchResult.Unavailable -> {
                    if (cached != null) cached else {
                        applyDefaultMumbai(OnboardingCityState.GPS_OFF_DEFAULT_MUMBAI)
                        return@launch
                    }
                }
            }

            val resolved = LocationHelper.reverseGeocode(
                context = context,
                latitude = fix.latitude,
                longitude = fix.longitude,
                indiaPlaces = indiaPlaces
            )
            val cityName = listOfNotNull(
                resolved.city.takeIf { it.isNotBlank() },
                resolved.state.takeIf { it.isNotBlank() } ?: resolved.country.takeIf { it.isNotBlank() }
            ).joinToString(", ")

            val detected = if (cityName.isBlank()) {
                CityDatabase.MUMBAI
            } else {
                CityLocation(
                    name = cityName,
                    latitude = fix.latitude,
                    longitude = fix.longitude,
                    timeZoneId = resolved.timeZoneId
                )
            }
            onCitySelected(detected)
            cityState = if (cityName.isBlank()) OnboardingCityState.GPS_OFF_DEFAULT_MUMBAI else OnboardingCityState.DETECTED
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            detectCityFromGps()
        } else {
            denialCount++
            applyDefaultMumbai(OnboardingCityState.DENIED_DEFAULT_MUMBAI)
        }
    }

    fun requestLocationPermission() {
        val canShowSystemDialog = denialCount == 0 ||
            (activity != null && (
                ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.ACCESS_FINE_LOCATION) ||
                    ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.ACCESS_COARSE_LOCATION)
                ))
        if (canShowSystemDialog) {
            permissionLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        } else {
            context.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", context.packageName, null)
                }
            )
        }
    }

    // Trigger Android's native system permission dialog ("Allow while using the app" / "Don't allow")
    // cleanly upon arriving on Screen 3 unless permission is already granted.
    LaunchedEffect(Unit) {
        onNeedIndiaPlaces()
        if (LocationHelper.hasLocationPermission(context)) {
            detectCityFromGps()
        } else if (!hasPromptedPermission) {
            hasPromptedPermission = true
            permissionLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        }
    }

    // Optional manual search results using built-in cities + 500k+ offline GeoNames IndiaPlaces
    val mq = manualQuery.trim()
    val builtInMatches = remember(mq) {
        if (mq.isEmpty()) emptyList() else CityDatabase.CITIES.filter { it.name.contains(mq, ignoreCase = true) }
    }
    var placeResult by remember { mutableStateOf<IndiaPlaces.SearchResult?>(null) }
    LaunchedEffect(mq, indiaPlaces) {
        if (mq.isEmpty()) {
            placeResult = null
            return@LaunchedEffect
        }
        placeResult = indiaPlaces?.let { withContext(Dispatchers.Default) { it.search(mq) } }
    }
    val placeMatches = remember(builtInMatches, placeResult) {
        placeResult?.places.orEmpty().filterNot { p ->
            builtInMatches.any { c ->
                c.name.startsWith(p.name, ignoreCase = true) &&
                    IndiaPlaces.distanceKm(c.latitude, c.longitude, p.latitude, p.longitude) < 15.0
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            OnboardingStepHeader(
                icon = Icons.Rounded.AddLocationAlt,
                iconColors = IconGradients.addCity,
                title = stringResource(R.string.onb_city_title),
                subtitle = stringResource(R.string.onb_city_subtitle),
                cardAlpha = cardAlpha,
                modifier = Modifier.padding(bottom = 14.dp)
            )

            // City resolution card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = palette.surface.copy(alpha = cardAlpha),
                border = BorderStroke(
                    width = if (cityState == OnboardingCityState.DETECTED || cityState == OnboardingCityState.MANUAL_SELECTED) 1.5.dp else 1.dp,
                    color = if (cityState == OnboardingCityState.DETECTED || cityState == OnboardingCityState.MANUAL_SELECTED) palette.best else palette.border
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when (cityState) {
                        OnboardingCityState.WAITING_PERMISSION -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.GpsFixed,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(26.dp)
                                )
                                Text(
                                    text = stringResource(R.string.gps_permission_required),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textPrimary,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            OutlinedButton(
                                onClick = { requestLocationPermission() },
                                border = BorderStroke(1.dp, palette.accent),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.GpsFixed, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.onb_city_allow_btn),
                                    color = palette.accent
                                )
                            }
                        }
                        OnboardingCityState.DETECTING -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = palette.accent,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(26.dp)
                                )
                                Text(
                                    text = stringResource(R.string.onb_city_detecting),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textPrimary,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                        OnboardingCityState.DETECTED,
                        OnboardingCityState.DENIED_DEFAULT_MUMBAI,
                        OnboardingCityState.GPS_OFF_DEFAULT_MUMBAI,
                        OnboardingCityState.MANUAL_SELECTED -> {
                            val badgeColor = when (cityState) {
                                OnboardingCityState.DETECTED, OnboardingCityState.MANUAL_SELECTED -> palette.best
                                else -> palette.accent
                            }
                            val badgeText = when (cityState) {
                                OnboardingCityState.DETECTED -> stringResource(R.string.onb_city_detected_badge)
                                OnboardingCityState.MANUAL_SELECTED -> stringResource(R.string.onb_city_manual_badge)
                                else -> stringResource(R.string.onb_city_default_badge)
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = when (cityState) {
                                        OnboardingCityState.DETECTED, OnboardingCityState.MANUAL_SELECTED -> Icons.Rounded.CheckCircle
                                        else -> Icons.Rounded.GpsOff
                                    },
                                    contentDescription = null,
                                    tint = badgeColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = badgeText,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = badgeColor,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.rowBackground.copy(alpha = 0.72f))
                                    .border(1.dp, palette.border.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                                    .padding(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Place,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(26.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = selectedCity.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.textPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${formatCoordinate(selectedCity.latitude)}, " +
                                            "${formatCoordinate(selectedCity.longitude)} · ${selectedCity.timeZoneId}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary
                                    )
                                }
                            }

                            if (cityState == OnboardingCityState.DENIED_DEFAULT_MUMBAI) {
                                Text(
                                    text = stringResource(R.string.onb_city_denied_note),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            } else if (cityState == OnboardingCityState.GPS_OFF_DEFAULT_MUMBAI) {
                                Text(
                                    text = stringResource(R.string.onb_city_gps_off_note),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (cityState == OnboardingCityState.DENIED_DEFAULT_MUMBAI) {
                                    OutlinedButton(
                                        onClick = { requestLocationPermission() },
                                        border = BorderStroke(1.dp, palette.accent),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.GpsFixed, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(R.string.onb_city_allow_btn),
                                            color = palette.accent,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                } else if (cityState == OnboardingCityState.GPS_OFF_DEFAULT_MUMBAI) {
                                    OutlinedButton(
                                        onClick = {
                                            if (LocationHelper.isLocationEnabled(context)) {
                                                detectCityFromGps()
                                            } else {
                                                context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                                            }
                                        },
                                        border = BorderStroke(1.dp, palette.accent),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(
                                                if (LocationHelper.isLocationEnabled(context)) R.string.gps_retry
                                                else R.string.gps_enable_location
                                            ),
                                            color = palette.accent,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = palette.border.copy(alpha = 0.6f))

                    TextButton(
                        onClick = {
                            if (!showManualSearch) onNeedIndiaPlaces()
                            showManualSearch = !showManualSearch
                        },
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TravelExplore,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(
                                if (showManualSearch) R.string.onb_city_hide_manual
                                else R.string.onb_city_manual_toggle
                            ),
                            color = palette.accent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            AnimatedVisibility(visible = showManualSearch) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = palette.surface.copy(alpha = cardAlpha),
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 42.dp)
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Box(Modifier.weight(1f)) {
                                if (manualQuery.isEmpty()) {
                                    Text(
                                        text = stringResource(R.string.search_hint),
                                        color = palette.textSecondary.copy(alpha = 0.85f),
                                        fontSize = 15.sp
                                    )
                                }
                                BasicTextField(
                                    value = manualQuery,
                                    onValueChange = { manualQuery = it },
                                    singleLine = true,
                                    textStyle = TextStyle(color = palette.textPrimary, fontSize = 15.sp),
                                    cursorBrush = SolidColor(palette.accent),
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Words,
                                        imeAction = ImeAction.Search
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            if (manualQuery.isNotEmpty()) {
                                IconButton(onClick = { manualQuery = "" }, modifier = Modifier.size(30.dp)) {
                                    Icon(Icons.Rounded.Clear, stringResource(R.string.cd_clear), tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                        HorizontalDivider(color = palette.border)

                        val displayedCities = if (mq.isEmpty()) {
                            CityDatabase.CITIES.take(6)
                        } else {
                            (builtInMatches + placeMatches.take(15).map { it.toCityLocation() })
                        }
                        Column(Modifier.padding(top = 6.dp)) {
                            displayedCities.forEach { city ->
                                val isSel = city.sameAs(selectedCity)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSel) palette.currentRow else Color.Transparent)
                                        .clickable {
                                            onCitySelected(city)
                                            cityState = OnboardingCityState.MANUAL_SELECTED
                                        }
                                        .padding(horizontal = 8.dp, vertical = 9.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocationCity,
                                        contentDescription = null,
                                        tint = if (isSel) palette.accent else palette.textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = city.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.textPrimary,
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (isSel) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
        }

        OnboardingPrimaryButton(
            text = stringResource(R.string.onb_finish),
            enabled = cityState != OnboardingCityState.WAITING_PERMISSION &&
                cityState != OnboardingCityState.DETECTING,
            onClick = onFinish
        )
    }
}

@Composable
private fun OnboardingStepHeader(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconColors: List<Color>,
    title: String,
    subtitle: String,
    cardAlpha: Float,
    modifier: Modifier = Modifier
) {
    val palette = AppTheme.palette
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = palette.surface.copy(alpha = cardAlpha),
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier.size(46.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(5.dp)) {
                    AppLogo(size = 34.dp)
                }
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.surface.copy(alpha = cardAlpha),
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier.size(46.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    GradientIcon(icon, iconColors, size = 24.dp)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = palette.textPrimary,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textSecondary,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun OnboardingPrimaryButton(
    text: String,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val palette = AppTheme.palette
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = palette.header,
            contentColor = palette.onHeader,
            disabledContainerColor = palette.border.copy(alpha = 0.5f),
            disabledContentColor = palette.onHeader.copy(alpha = 0.7f)
        ),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 16.dp)
            .heightIn(min = 52.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.width(8.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
    }
}
