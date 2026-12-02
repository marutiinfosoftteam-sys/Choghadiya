package com.example.choghadiya.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.choghadiya.Screen
import com.example.choghadiya.calculator.ChoghadiyaCalculator
import com.example.choghadiya.data.IndiaPlaces
import com.example.choghadiya.data.UserPreferencesRepository
import com.example.choghadiya.model.ChoghadiyaDate
import com.example.choghadiya.model.CityLocation
import com.example.choghadiya.model.DayChoghadiyaData
import com.example.choghadiya.model.MuhuratIconStyle
import com.example.choghadiya.model.SunriseMode
import com.example.choghadiya.model.ThemeMode
import com.example.choghadiya.tracking.Tracker
import com.example.choghadiya.util.LocaleHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ChoghadiyaViewModel(
    application: Application,
    private val savedState: SavedStateHandle
) : AndroidViewModel(application) {

    private val repository = UserPreferencesRepository(application)

    private val _selectedCity = MutableStateFlow(repository.selectedCity)
    val selectedCity: StateFlow<CityLocation> = _selectedCity.asStateFlow()

    private val _customCities = MutableStateFlow(repository.customCities)
    val customCities: StateFlow<List<CityLocation>> = _customCities.asStateFlow()

    private val _is24HourFormat = MutableStateFlow(repository.is24HourFormat)
    val is24HourFormat: StateFlow<Boolean> = _is24HourFormat.asStateFlow()

    private val _showRahuKala = MutableStateFlow(repository.showRahuKala)
    val showRahuKala: StateFlow<Boolean> = _showRahuKala.asStateFlow()

    private val _themeMode = MutableStateFlow(repository.themeMode)
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _muhuratIconStyle = MutableStateFlow(repository.muhuratIconStyle)
    val muhuratIconStyle: StateFlow<MuhuratIconStyle> = _muhuratIconStyle.asStateFlow()

    private val _sunriseMode = MutableStateFlow(repository.sunriseMode)
    val sunriseMode: StateFlow<SunriseMode> = _sunriseMode.asStateFlow()

    private val _languageTag = MutableStateFlow(LocaleHelper.currentTag(application))
    val languageTag: StateFlow<String> = _languageTag.asStateFlow()

    private val _showOnboarding = MutableStateFlow(!repository.onboardingCompleted)
    val showOnboarding: StateFlow<Boolean> = _showOnboarding.asStateFlow()

    private val _onboardingStep = MutableStateFlow((savedState[KEY_ONBOARDING_STEP] ?: 0).coerceIn(0, 2))
    val onboardingStep: StateFlow<Int> = _onboardingStep.asStateFlow()

    private val _backStack = MutableStateFlow(restoreBackStack())
    val backStack: StateFlow<List<Screen>> = _backStack.asStateFlow()

    private val _now = MutableStateFlow(System.currentTimeMillis())
    val now: StateFlow<Long> = _now.asStateFlow()

    private val _selectedDate = MutableStateFlow(restoreDate() ?: todayDate())
    val selectedDate: StateFlow<ChoghadiyaDate> = _selectedDate.asStateFlow()

    /** The Choghadiya day that is running right now (changes at sunrise, not midnight). */
    private val _today = MutableStateFlow(todayDate())
    val today: StateFlow<ChoghadiyaDate> = _today.asStateFlow()

    private val _choghadiyaData = MutableStateFlow(calculateFor(_selectedDate.value))
    val choghadiyaData: StateFlow<DayChoghadiyaData> = _choghadiyaData.asStateFlow()

    /** Today's Choghadiya – drives the "running now" banner whatever date is being viewed. */
    private val _todayData = MutableStateFlow(calculateFor(_today.value))
    val todayData: StateFlow<DayChoghadiyaData> = _todayData.asStateFlow()

    /** When true the screen keeps showing "today" and rolls over at sunrise. */
    private var followToday: Boolean = savedState[KEY_FOLLOW] ?: true

    private var ticker: Job? = null

    /** Offline database of Indian places; null until loaded (first city search). */
    private val _indiaPlaces = MutableStateFlow<IndiaPlaces?>(null)
    val indiaPlaces: StateFlow<IndiaPlaces?> = _indiaPlaces.asStateFlow()
    private var placesLoading: Job? = null

    init {
        // GA4 user properties: lets every report be split by language and settings.
        Tracker.userProperty(Tracker.UserProps.LANGUAGE, _languageTag.value)
        Tracker.userProperty("set_theme", _themeMode.value.name.lowercase())
        Tracker.userProperty("set_clock", if (_is24HourFormat.value) "24h" else "12h")
        Tracker.userProperty("set_icon", _muhuratIconStyle.value.name.lowercase())
        Tracker.userProperty("set_sunrise", _sunriseMode.value.name.lowercase())
        Tracker.userProperty("set_rahu", _showRahuKala.value.toString())
        if (_showOnboarding.value && _onboardingStep.value == 0) Tracker.tutorialBegin()
    }

    fun loadIndiaPlaces() {
        if (_indiaPlaces.value != null || placesLoading?.isActive == true) return
        placesLoading = viewModelScope.launch {
            _indiaPlaces.value = withContext(Dispatchers.IO) {
                try {
                    Tracker.trace("india_places_load") { IndiaPlaces.load(getApplication()) }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Throwable) {
                    null
                }
            }
        }
    }

    /** Called from Activity.onStart – the clock only runs while the app is visible. */
    fun startTicker() {
        if (ticker?.isActive == true) return
        ticker = viewModelScope.launch {
            while (isActive) {
                tick()
                delay(1000L - System.currentTimeMillis() % 1000L)
            }
        }
    }

    /** Called from Activity.onStop. */
    fun stopTicker() {
        ticker?.cancel()
        ticker = null
    }

    private fun tick() {
        val now = System.currentTimeMillis()
        _now.value = now
        val today = todayDate(now)
        if (today != _today.value) {
            _today.value = today
            if (followToday) {
                setDate(today) // sunrise passed: roll over to the new Choghadiya day
                return
            }
        }
        val todayData = _todayData.value
        val period = todayData.currentPeriod
        val stale = todayData.date != today ||
            (!todayData.isPolar && (period == null || now !in period.startTimeEpochMillis until period.endTimeEpochMillis))
        if (stale) recalculate() // the running Choghadiya just ended
    }

    /** @param method analytics label: arrow_prev | arrow_next | swipe_prev | swipe_next */
    fun changeDateByDays(days: Int, method: String) {
        setDate(_selectedDate.value.plusDays(days))
        trackDate(method)
    }

    fun setWeekday(dayOfWeek: Int) {
        setDate(_selectedDate.value.withDayOfWeek(dayOfWeek))
        trackDate("weekday_tab")
    }

    /** @param month 1-based. */
    fun setSelectedDate(year: Int, month: Int, day: Int) {
        setDate(ChoghadiyaDate(year, month, day))
        trackDate("date_picker")
    }

    fun goToToday() {
        _today.value = todayDate()
        setDate(_today.value)
    }

    /** Today from the menu / sidebar (tracked), as opposed to internal resets. */
    fun goToTodayFrom(method: String) {
        goToToday()
        trackDate(method)
    }

    private fun trackDate(method: String) =
        Tracker.dateChanged(method, epochDay(_selectedDate.value) - epochDay(_today.value))

    private fun epochDay(d: ChoghadiyaDate): Long =
        java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).run {
            clear()
            set(d.year, d.month - 1, d.day, 12, 0, 0)
            timeInMillis / 86_400_000L
        }

    /** @param method analytics label: onboarding | search | manual_details | gps | custom_add … */
    fun setSelectedCity(city: CityLocation, method: String) {
        _selectedCity.value = city
        repository.selectedCity = city
        goToToday()
        Tracker.citySelected(method, city.name, city.timeZoneId)
    }

    fun addCustomCity(city: CityLocation, method: String) {
        val updated = _customCities.value.filterNot { it.sameAs(city) || it.name.equals(city.name, ignoreCase = true) } + city
        _customCities.value = updated
        repository.customCities = updated
        setSelectedCity(city, method)
    }

    fun removeCustomCity(city: CityLocation) {
        val updated = _customCities.value.filterNot { it.sameAs(city) }
        _customCities.value = updated
        repository.customCities = updated
        Tracker.customCityDeleted()
    }

    fun set24HourFormat(enabled: Boolean) {
        _is24HourFormat.value = enabled
        repository.is24HourFormat = enabled
        Tracker.settingChanged("clock", if (enabled) "24h" else "12h")
    }

    fun setShowRahuKala(enabled: Boolean) {
        _showRahuKala.value = enabled
        repository.showRahuKala = enabled
        Tracker.settingChanged("rahu", enabled.toString())
    }

    fun setThemeMode(mode: ThemeMode) {
        _themeMode.value = mode
        repository.themeMode = mode
        Tracker.settingChanged("theme", mode.name.lowercase())
    }

    fun setMuhuratIconStyle(style: MuhuratIconStyle) {
        _muhuratIconStyle.value = style
        repository.muhuratIconStyle = style
        Tracker.settingChanged("icon", style.name.lowercase())
    }

    fun setSunriseMode(mode: SunriseMode) {
        _sunriseMode.value = mode
        repository.sunriseMode = mode
        Tracker.settingChanged("sunrise", mode.name.lowercase())
        val wasToday = _selectedDate.value == _today.value
        _today.value = todayDate()
        if (wasToday) setDate(_today.value) else recalculate()
    }

    fun navigate(screen: Screen) {
        val next = if (screen == Screen.MAIN) listOf(Screen.MAIN) else _backStack.value.filterNot { it == screen } + screen
        _backStack.value = next
        savedState[KEY_BACK_STACK] = ArrayList(next.map { it.name })
    }

    /** True while City Search was opened from Settings → Manual: picking a city opens its details page. */
    private val _manualCityFlow = MutableStateFlow(savedState[KEY_MANUAL_FLOW] ?: false)
    val manualCityFlow: StateFlow<Boolean> = _manualCityFlow.asStateFlow()

    /** City shown on the details (GPS) page after a manual pick; null = detect by GPS. */
    private val _cityDetails = MutableStateFlow(restoreCityDetails())
    val cityDetails: StateFlow<CityLocation?> = _cityDetails.asStateFlow()

    fun openCitySearch(fromSettingsManual: Boolean) {
        _manualCityFlow.value = fromSettingsManual
        savedState[KEY_MANUAL_FLOW] = fromSettingsManual
        navigate(Screen.CITY_SEARCH)
    }

    fun openGpsLocation() {
        setCityDetails(null)
        navigate(Screen.GPS_LOCATION)
    }

    fun openCityDetails(city: CityLocation) {
        setCityDetails(city)
        navigate(Screen.GPS_LOCATION)
    }

    private fun setCityDetails(city: CityLocation?) {
        _cityDetails.value = city
        savedState[KEY_DETAILS_TEXT] = city?.let { arrayOf(it.name, it.timeZoneId) }
        savedState[KEY_DETAILS_COORDS] = city?.let { doubleArrayOf(it.latitude, it.longitude) }
    }

    private fun restoreCityDetails(): CityLocation? {
        val text: Array<String> = savedState[KEY_DETAILS_TEXT] ?: return null
        val coords: DoubleArray = savedState[KEY_DETAILS_COORDS] ?: return null
        if (text.size != 2 || coords.size != 2) return null
        return CityLocation(text[0], coords[0], coords[1], text[1])
    }

    fun goBack() {
        val current = _backStack.value
        if (current.size > 1) {
            val next = current.dropLast(1)
            _backStack.value = next
            savedState[KEY_BACK_STACK] = ArrayList(next.map { it.name })
        }
    }

    fun setLanguageTag(tag: String) {
        if (tag == _languageTag.value) return
        _languageTag.value = tag
        LocaleHelper.setLanguage(getApplication(), tag)
        Tracker.languageChanged(tag)
    }

    fun refreshLanguage() {
        val current = LocaleHelper.currentTag(getApplication())
        if (current != _languageTag.value) _languageTag.value = current
    }

    fun setOnboardingStep(step: Int) {
        val clamped = step.coerceIn(0, 2)
        _onboardingStep.value = clamped
        savedState[KEY_ONBOARDING_STEP] = clamped
    }

    fun completeOnboarding() {
        repository.onboardingCompleted = true
        _showOnboarding.value = false
        Tracker.tutorialComplete()
    }

    private fun setDate(date: ChoghadiyaDate) {
        _selectedDate.value = date
        followToday = date == _today.value
        savedState[KEY_DATE] = intArrayOf(date.year, date.month, date.day)
        savedState[KEY_FOLLOW] = followToday
        recalculate()
    }

    private fun recalculate() {
        val now = System.currentTimeMillis()
        _now.value = now
        val today = calculateFor(_today.value, now)
        _todayData.value = today
        _choghadiyaData.value = if (_selectedDate.value == _today.value) today else calculateFor(_selectedDate.value, now)
    }

    private fun calculateFor(date: ChoghadiyaDate, now: Long = System.currentTimeMillis()) = ChoghadiyaCalculator.calculateDayChoghadiya(
        date = date,
        location = _selectedCity.value,
        currentTimeMillis = now,
        sunriseMode = _sunriseMode.value
    )

    private fun todayDate(now: Long = System.currentTimeMillis()) =
        ChoghadiyaCalculator.currentChoghadiyaDate(now, _selectedCity.value, _sunriseMode.value)

    private fun restoreDate(): ChoghadiyaDate? {
        val follow: Boolean = savedState[KEY_FOLLOW] ?: true
        if (follow) return null
        val parts: IntArray = savedState[KEY_DATE] ?: return null
        return if (parts.size == 3) ChoghadiyaDate(parts[0], parts[1], parts[2]) else null
    }

    private fun restoreBackStack(): List<Screen> {
        val names: List<String> = savedState[KEY_BACK_STACK] ?: return listOf(Screen.MAIN)
        val restored = names.mapNotNull { name -> Screen.entries.firstOrNull { it.name == name } }
        return restored.ifEmpty { listOf(Screen.MAIN) }
    }

    private companion object {
        const val KEY_DATE = "selected_date"
        const val KEY_FOLLOW = "follow_today"
        const val KEY_BACK_STACK = "back_stack"
        const val KEY_ONBOARDING_STEP = "onboarding_step"
        const val KEY_MANUAL_FLOW = "manual_city_flow"
        const val KEY_DETAILS_TEXT = "city_details_text"
        const val KEY_DETAILS_COORDS = "city_details_coords"
    }
}
