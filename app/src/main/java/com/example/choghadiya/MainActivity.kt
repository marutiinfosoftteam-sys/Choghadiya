package com.example.choghadiya

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.EditCalendar
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.StarRate
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color
import com.example.choghadiya.ui.ChoghadiyaViewModel
import com.example.choghadiya.ads.HomeBannerAd
import com.example.choghadiya.tracking.ConsentManager
import com.example.choghadiya.tracking.Tracker
import com.example.choghadiya.ui.components.AppLogo
import com.example.choghadiya.ui.components.BrandTitle
import com.example.choghadiya.ui.components.GradientIcon
import com.example.choghadiya.ui.components.IconGradients
import com.example.choghadiya.ui.theme.headerBrush
import com.example.choghadiya.ui.theme.isClassic
import com.example.choghadiya.ui.theme.parchmentBackground
import com.example.choghadiya.ui.dialogs.ChoghadiyaDatePickerDialog
import com.example.choghadiya.ui.screens.AboutAppScreen
import com.example.choghadiya.ui.screens.AddCustomCityDialog
import com.example.choghadiya.ui.screens.CitySearchScreen
import com.example.choghadiya.ui.screens.GpsLocationScreen
import com.example.choghadiya.ui.screens.LanguageScreen
import com.example.choghadiya.ui.screens.MainChoghadiyaScreen
import com.example.choghadiya.ui.screens.OnboardingScreen
import com.example.choghadiya.ui.screens.SettingsScreen
import com.example.choghadiya.ui.screens.UnderstandChoghadiyaScreen
import com.example.choghadiya.ui.theme.AppTheme
import com.example.choghadiya.ui.theme.ChoghadiyaTheme
import com.example.choghadiya.util.AppLinks
import com.example.choghadiya.util.LocaleHelper
import kotlinx.coroutines.launch

enum class Screen(@param:StringRes val titleRes: Int, val analyticsName: String) {
    MAIN(R.string.app_name, "home"),
    CITY_SEARCH(R.string.title_city_search, "city_search"),
    GPS_LOCATION(R.string.title_gps_location, "city_details"),
    SETTINGS(R.string.title_settings, "settings"),
    LANGUAGE(R.string.settings_language, "language"),
    UNDERSTAND_CHOGHADIYA(R.string.title_understand, "understand_choghadiya"),
    ABOUT_APP(R.string.title_about, "about")
}

class MainActivity : ComponentActivity() {

    private val viewModel: ChoghadiyaViewModel by viewModels()

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching { splashScreen.setOnExitAnimationListener { it.remove() } }
        }
        // The header is always a dark saffron/brown, so status-bar icons stay light.
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        // Consent (GDPR / UK form where required), then ads + attribution. Once per process.
        ConsentManager.gather(this)

        setContent {
            val themeMode by viewModel.themeMode.collectAsState()
            val languageTag by viewModel.languageTag.collectAsState()
            val activityContext = this@MainActivity
            val localizedContext = remember(activityContext, languageTag) {
                LocaleHelper.localizedContext(activityContext, languageTag)
            }
            // Keep a single CompositionLocalProvider slot regardless of whether localizedContext
            // matches activityContext, so changing language never tears down Compose screen state.
            // Keep layout LTR in every language; RTL text still shapes correctly inside lines.
            val localizedResources = remember(localizedContext, languageTag) { localizedContext.resources }
            val localizedConfig = remember(localizedResources, languageTag) { localizedResources.configuration }
            CompositionLocalProvider(
                LocalContext provides localizedContext,
                LocalConfiguration provides localizedConfig,
                LocalResources provides localizedResources,
                LocalLayoutDirection provides LayoutDirection.Ltr,
                LocalActivityResultRegistryOwner provides activityContext,
                LocalOnBackPressedDispatcherOwner provides activityContext
            ) {
                ChoghadiyaTheme(themeMode = themeMode) {
                    ChoghadiyaApp(viewModel = viewModel)
                }
            }
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        viewModel.refreshLanguage()
    }

    override fun onStart() {
        super.onStart()
        viewModel.startTicker()
    }

    override fun onStop() {
        viewModel.stopTicker()
        super.onStop()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChoghadiyaApp(viewModel: ChoghadiyaViewModel) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val view = LocalView.current
    val palette = AppTheme.palette

    val showOnboarding by viewModel.showOnboarding.collectAsState()
    val backStack by viewModel.backStack.collectAsState()
    val currentScreen = backStack.last()
    fun navigate(screen: Screen) = viewModel.navigate(screen)
    fun goBack() = viewModel.goBack()

    val useLightStatusBars = showOnboarding && !palette.isDark
    DisposableEffect(view, activity, useLightStatusBars) {
        val window = activity?.window
        if (window != null && !view.isInEditMode) {
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = useLightStatusBars
            WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !palette.isDark
        }
        onDispose {
            if (window != null && !view.isInEditMode) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
            }
        }
    }

    val selectedCity by viewModel.selectedCity.collectAsState()
    val indiaPlaces by viewModel.indiaPlaces.collectAsState()
    val languageTag by viewModel.languageTag.collectAsState()
    val onboardingStep by viewModel.onboardingStep.collectAsState()

    // GA4 screen_view for every destination (Compose screens share one Activity).
    LaunchedEffect(showOnboarding, onboardingStep, currentScreen) {
        Tracker.screen(if (showOnboarding) "onboarding_${onboardingStep + 1}" else currentScreen.analyticsName)
    }

    if (showOnboarding) {
        OnboardingScreen(
            step = onboardingStep,
            onStepChanged = viewModel::setOnboardingStep,
            languageTag = languageTag,
            selectedCity = selectedCity,
            indiaPlaces = indiaPlaces,
            onNeedIndiaPlaces = viewModel::loadIndiaPlaces,
            onLanguageSelected = viewModel::setLanguageTag,
            onCitySelected = { viewModel.setSelectedCity(it, "onboarding") },
            onFinish = viewModel::completeOnboarding
        )
        return
    }

    var showAddCustomCityDialog by rememberSaveable { mutableStateOf(false) }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showLikeDialog by rememberSaveable { mutableStateOf(false) }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    val data by viewModel.choghadiyaData.collectAsState()
    val todayData by viewModel.todayData.collectAsState()
    val now by viewModel.now.collectAsState()
    val today by viewModel.today.collectAsState()
    val selectedDate by viewModel.selectedDate.collectAsState()
    val customCities by viewModel.customCities.collectAsState()
    val is24HourFormat by viewModel.is24HourFormat.collectAsState()
    val showRahuKala by viewModel.showRahuKala.collectAsState()
    val themeMode by viewModel.themeMode.collectAsState()
    val sunriseMode by viewModel.sunriseMode.collectAsState()
    val muhuratIconStyle by viewModel.muhuratIconStyle.collectAsState()
    val manualCityFlow by viewModel.manualCityFlow.collectAsState()
    val cityDetails by viewModel.cityDetails.collectAsState()
    val privacyOptionsRequired by ConsentManager.privacyOptionsRequired.collectAsState()
    val isToday = selectedDate == today

    BackHandler(enabled = drawerState.isOpen) { scope.launch { drawerState.close() } }
    BackHandler(enabled = drawerState.isClosed && backStack.size > 1) { goBack() }

    fun closeDrawerThen(action: () -> Unit) {
        scope.launch { drawerState.close() }
        action()
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        // The sidebar opens only from the ☰ menu icon; swipe gestures are allowed only to
        // close it again (swiping on Home changes the week instead).
        gesturesEnabled = drawerState.isOpen,
        drawerContent = {
            // Narrower sidebar: at most 300 dp and never more than 80 % of the screen width.
            val drawerWidth = minOf(300f, LocalConfiguration.current.screenWidthDp * 0.8f).dp
            ModalDrawerSheet(
                drawerContainerColor = if (palette.isClassic) Color.Transparent else palette.background,
                windowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
                modifier = Modifier.width(drawerWidth)
            ) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .parchmentBackground()
                        .verticalScroll(rememberScrollState())
                ) {
                    DrawerHeader()
                    Spacer(Modifier.height(8.dp))
                    DrawerEntry(Icons.Rounded.Home, Color(0xFFE65100), R.string.drawer_home, selected = currentScreen == Screen.MAIN) {
                        closeDrawerThen { viewModel.goToTodayFrom("today_drawer"); navigate(Screen.MAIN) }
                    }
                    DrawerEntry(Icons.Rounded.Settings, Color(0xFF3F6FB5), R.string.title_settings, selected = currentScreen == Screen.SETTINGS) {
                        closeDrawerThen { navigate(Screen.SETTINGS) }
                    }
                    DrawerEntry(Icons.AutoMirrored.Rounded.MenuBook, Color(0xFF2E8B3A), R.string.title_understand, selected = currentScreen == Screen.UNDERSTAND_CHOGHADIYA) {
                        closeDrawerThen { navigate(Screen.UNDERSTAND_CHOGHADIYA) }
                    }
                    DrawerEntry(Icons.Rounded.Info, Color(0xFF00897B), R.string.title_about, selected = currentScreen == Screen.ABOUT_APP) {
                        closeDrawerThen { navigate(Screen.ABOUT_APP) }
                    }
                    HorizontalDivider(color = palette.border, modifier = Modifier.padding(horizontal = 28.dp, vertical = 8.dp))
                    DrawerEntry(Icons.Rounded.Favorite, Color(0xFFC62828), R.string.drawer_like) { closeDrawerThen { showLikeDialog = true } }
                    DrawerEntry(Icons.Rounded.Share, Color(0xFF8E44AD), R.string.drawer_share) { closeDrawerThen { AppLinks.shareApp(context) } }
                    DrawerEntry(Icons.Rounded.StarRate, Color(0xFFF39C12), R.string.drawer_rate) { closeDrawerThen { AppLinks.openPlayStoreListing(context) } }
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    ) {
        Scaffold(
            containerColor = palette.background,
            topBar = {
                TopAppBar(
                    title = {
                        androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically) {
                            when (currentScreen) {
                                Screen.MAIN -> {
                                    AppLogo(size = 36.dp)
                                    Spacer(Modifier.width(10.dp))
                                }
                                Screen.SETTINGS -> {
                                    Icon(Icons.Rounded.Build, contentDescription = null, modifier = Modifier.size(22.dp))
                                    Spacer(Modifier.width(10.dp))
                                }
                                Screen.CITY_SEARCH -> {
                                    Icon(Icons.Rounded.TravelExplore, contentDescription = null, modifier = Modifier.size(22.dp))
                                    Spacer(Modifier.width(10.dp))
                                }
                                Screen.GPS_LOCATION -> {
                                    Icon(Icons.Rounded.AddLocationAlt, contentDescription = null, modifier = Modifier.size(22.dp))
                                    Spacer(Modifier.width(10.dp))
                                }
                                Screen.LANGUAGE -> {
                                    Icon(Icons.Rounded.Translate, contentDescription = null, modifier = Modifier.size(22.dp))
                                    Spacer(Modifier.width(10.dp))
                                }
                                else -> Unit
                            }
                            if (currentScreen == Screen.MAIN) {
                                BrandTitle(stringResource(currentScreen.titleRes))
                            } else {
                                Text(
                                    stringResource(currentScreen.titleRes),
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        if (currentScreen == Screen.MAIN) {
                            IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                Icon(Icons.Rounded.Menu, stringResource(R.string.cd_open_menu))
                            }
                        } else {
                            IconButton(onClick = { goBack() }) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.cd_back))
                            }
                        }
                    },
                    actions = {
                        if (currentScreen == Screen.MAIN) {
                            IconButton(onClick = { navigate(Screen.LANGUAGE) }) {
                                Icon(Icons.Rounded.Language, stringResource(R.string.settings_language))
                            }
                            IconButton(onClick = { showDatePicker = true }) {
                                CalendarDayIcon(day = selectedDate.day, contentDescription = stringResource(R.string.cd_choose_date))
                            }
                        }
                        Box {
                            IconButton(onClick = { showOverflowMenu = true }) {
                                Icon(Icons.Rounded.MoreVert, stringResource(R.string.cd_more))
                            }
                            DropdownMenu(expanded = showOverflowMenu, onDismissRequest = { showOverflowMenu = false }) {
                                OverflowItem({ GradientIcon(Icons.Rounded.Settings, IconGradients.settings) }, R.string.menu_settings) {
                                    showOverflowMenu = false; navigate(Screen.SETTINGS)
                                }
                                OverflowItem({ GradientIcon(Icons.Rounded.Today, IconGradients.today) }, R.string.menu_today) {
                                    showOverflowMenu = false; viewModel.goToTodayFrom("today_menu"); navigate(Screen.MAIN)
                                }
                                OverflowItem({ GradientIcon(Icons.Rounded.EditCalendar, IconGradients.chooseDate) }, R.string.menu_choose_date) {
                                    showOverflowMenu = false; navigate(Screen.MAIN); showDatePicker = true
                                }
                                OverflowItem({ GradientIcon(Icons.Rounded.LocationOn, IconGradients.city) }, R.string.menu_change_city) {
                                    showOverflowMenu = false; viewModel.openCitySearch(fromSettingsManual = false)
                                }
                                OverflowItem({ GradientIcon(Icons.Rounded.Share, IconGradients.share) }, R.string.menu_share) {
                                    showOverflowMenu = false; AppLinks.shareApp(context)
                                }
                                OverflowItem({ GradientIcon(Icons.AutoMirrored.Rounded.ExitToApp, IconGradients.exit) }, R.string.menu_exit) {
                                    showOverflowMenu = false; activity?.finish()
                                }
                            }
                        }
                    },
                    modifier = Modifier.background(headerBrush()),
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        titleContentColor = palette.onHeader,
                        navigationIconContentColor = palette.onHeader,
                        actionIconContentColor = palette.onHeader
                    )
                )
            }
        ) { innerPadding ->
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (currentScreen) {
                    Screen.MAIN -> MainChoghadiyaScreen(
                        data = data,
                        todayData = todayData,
                        nowMillis = now,
                        isToday = isToday,
                        selectedCity = selectedCity,
                        is24HourFormat = is24HourFormat,
                        showRahuKala = showRahuKala,
                        muhuratIconStyle = muhuratIconStyle,
                        onPreviousDay = { viewModel.changeDateByDays(-1, "arrow_prev") },
                        onNextDay = { viewModel.changeDateByDays(1, "arrow_next") },
                        onSwipeDay = { days -> viewModel.changeDateByDays(days, if (days > 0) "swipe_next" else "swipe_prev") },
                        onWeekdaySelected = { viewModel.setWeekday(it) },
                        bottomContent = { HomeBannerAd() }
                    )
                    Screen.CITY_SEARCH -> CitySearchScreen(
                        selectedCity = selectedCity,
                        customCities = customCities,
                        indiaPlaces = indiaPlaces,
                        onNeedIndiaPlaces = viewModel::loadIndiaPlaces,
                        onCitySelected = {
                            // Settings → City Search → Manual: show the picked city's details first.
                            if (manualCityFlow) viewModel.openCityDetails(it)
                            else { viewModel.setSelectedCity(it, "search"); navigate(Screen.MAIN) }
                        },
                        onDeleteCity = { viewModel.removeCustomCity(it) }
                    )
                    Screen.GPS_LOCATION -> GpsLocationScreen(
                        selectedCity = selectedCity,
                        pickedCity = cityDetails,
                        indiaPlaces = indiaPlaces,
                        onNeedIndiaPlaces = viewModel::loadIndiaPlaces,
                        onSaveCity = { city ->
                            // An unedited manual pick is selected as it is; edited details become a custom city.
                            when {
                                cityDetails === city -> viewModel.setSelectedCity(city, "manual_details")
                                cityDetails != null -> viewModel.addCustomCity(city, "manual_edited")
                                else -> viewModel.addCustomCity(city, "gps")
                            }
                            navigate(Screen.MAIN)
                        }
                    )
                    Screen.SETTINGS -> SettingsScreen(
                        languageTag = languageTag,
                        selectedCity = selectedCity,
                        themeMode = themeMode,
                        is24HourFormat = is24HourFormat,
                        muhuratIconStyle = muhuratIconStyle,
                        sunriseMode = sunriseMode,
                        showRahuKala = showRahuKala,
                        onOpenLanguage = { navigate(Screen.LANGUAGE) },
                        onThemeSelected = viewModel::setThemeMode,
                        onClockSelected = viewModel::set24HourFormat,
                        onMuhuratIconSelected = viewModel::setMuhuratIconStyle,
                        onSunriseModeSelected = viewModel::setSunriseMode,
                        onToggleRahuKala = viewModel::setShowRahuKala,
                        onOpenCitySearch = { viewModel.openCitySearch(fromSettingsManual = true) },
                        onOpenGpsLocation = { viewModel.openGpsLocation() },
                        onAddCity = { viewModel.loadIndiaPlaces(); showAddCustomCityDialog = true },
                        showPrivacyOptions = privacyOptionsRequired,
                        onOpenPrivacyOptions = { activity?.let { ConsentManager.showPrivacyOptions(it) } }
                    )
                    Screen.LANGUAGE -> LanguageScreen(
                        languageTag = languageTag,
                        onLanguageSelected = viewModel::setLanguageTag
                    )
                    Screen.UNDERSTAND_CHOGHADIYA -> UnderstandChoghadiyaScreen()
                    Screen.ABOUT_APP -> AboutAppScreen()
                }
            }
        }
    }

    if (showAddCustomCityDialog) {
        AddCustomCityDialog(
            indiaPlaces = indiaPlaces,
            onDismiss = { showAddCustomCityDialog = false },
            onAddCity = {
                showAddCustomCityDialog = false
                viewModel.addCustomCity(it, "custom_add")
                navigate(Screen.MAIN)
            }
        )
    }

    if (showDatePicker) {
        ChoghadiyaDatePickerDialog(
            initialDate = selectedDate,
            today = today,
            onDismissRequest = { showDatePicker = false },
            onDateSelected = { year, month, day ->
                showDatePicker = false
                viewModel.setSelectedDate(year, month, day)
            }
        )
    }

    if (showLikeDialog) {
        AlertDialog(
            onDismissRequest = { showLikeDialog = false },
            icon = { Icon(Icons.Rounded.Favorite, contentDescription = null, tint = palette.bad) },
            title = { Text(stringResource(R.string.like_title)) },
            text = { Text(stringResource(R.string.like_message)) },
            confirmButton = {
                TextButton(onClick = { showLikeDialog = false; AppLinks.openPlayStoreListing(context) }) {
                    Text(stringResource(R.string.like_rate), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                androidx.compose.foundation.layout.Row {
                    TextButton(onClick = { showLikeDialog = false }) { Text(stringResource(R.string.like_later)) }
                    TextButton(onClick = { showLikeDialog = false; AppLinks.shareApp(context) }) { Text(stringResource(R.string.like_share)) }
                }
            }
        )
    }
}

@Composable
private fun DrawerHeader() {
    val palette = AppTheme.palette
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .background(headerBrush())
            .statusBarsPadding()
            .padding(vertical = 24.dp, horizontal = 16.dp)
    ) {
        AppLogo(size = 76.dp)
        Spacer(Modifier.height(10.dp))
        BrandTitle(stringResource(R.string.app_name), textSize = 26.dp)
        Text(stringResource(R.string.app_tagline), style = MaterialTheme.typography.bodyMedium, color = palette.onHeader.copy(alpha = 0.85f))
    }
}

/** Sidebar entry with its own colourful icon (no circle behind it). */
@Composable
private fun DrawerEntry(icon: ImageVector, iconColor: Color, @StringRes label: Int, selected: Boolean = false, onClick: () -> Unit) {
    val palette = AppTheme.palette
    val tint = if (palette.isDark) androidx.compose.ui.graphics.lerp(iconColor, Color.White, 0.3f) else iconColor
    NavigationDrawerItem(
        icon = { Icon(icon, contentDescription = null, tint = tint) },
        label = { Text(stringResource(label), style = MaterialTheme.typography.titleSmall) },
        selected = selected,
        onClick = onClick,
        colors = NavigationDrawerItemDefaults.colors(
            selectedContainerColor = palette.currentRow,
            unselectedContainerColor = Color.Transparent,
            selectedIconColor = palette.accent,
            unselectedIconColor = palette.accent,
            selectedTextColor = palette.textPrimary,
            unselectedTextColor = palette.textPrimary
        ),
        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
    )
}

@Composable
private fun OverflowItem(icon: @Composable () -> Unit, @StringRes label: Int, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(stringResource(label)) },
        leadingIcon = icon,
        onClick = onClick
    )
}

/** Calendar glyph showing the selected day number, like a desk calendar. */
@Composable
private fun CalendarDayIcon(day: Int, contentDescription: String) {
    Box(contentAlignment = Alignment.Center) {
        Icon(Icons.Rounded.CalendarToday, contentDescription = contentDescription, modifier = Modifier.size(26.dp))
        Text(
            text = day.toString(),
            // Fixed size: the number must stay inside the icon whatever the system font scale.
            fontSize = with(androidx.compose.ui.platform.LocalDensity.current) { 10.dp.toSp() },
            fontWeight = FontWeight.Bold,
            color = androidx.compose.material3.LocalContentColor.current,
            modifier = Modifier.offset(y = 3.dp)
        )
    }
}
