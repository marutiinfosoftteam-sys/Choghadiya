package com.example.choghadiya.ui.screens

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.choghadiya.R
import com.example.choghadiya.model.ChoghadiyaDate
import com.example.choghadiya.model.ChoghadiyaPeriod
import com.example.choghadiya.model.CityLocation
import com.example.choghadiya.model.DayChoghadiyaData
import com.example.choghadiya.model.MuhuratIconStyle
import com.example.choghadiya.ui.components.AnimatedHourglass
import com.example.choghadiya.ui.components.CappedFontScale
import com.example.choghadiya.ui.components.MuhuratIcon
import com.example.choghadiya.ui.components.RahuMarker
import com.example.choghadiya.ui.components.VelaMarker
import com.example.choghadiya.ui.components.qualityColor
import com.example.choghadiya.ui.theme.AppTheme
import com.example.choghadiya.ui.theme.parchmentBackground
import com.example.choghadiya.util.TimeFormatter
import com.example.choghadiya.util.formatCountdown
import com.example.choghadiya.util.fullDateText
import com.example.choghadiya.util.rememberTimeFormatter
import com.example.choghadiya.util.timeRangeText
import kotlinx.coroutines.launch
import java.util.Calendar

/**
 * Home screen. Fixed top: "running now" banner (always today's), date bar and weekday tabs.
 * Below: scrollable day / night Choghadiya list, notes and a scroll-to-top/bottom button.
 */
@Composable
fun MainChoghadiyaScreen(
    data: DayChoghadiyaData,
    todayData: DayChoghadiyaData,
    nowMillis: Long,
    isToday: Boolean,
    selectedCity: CityLocation,
    is24HourFormat: Boolean,
    showRahuKala: Boolean,
    muhuratIconStyle: MuhuratIconStyle,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onSwipeDay: (days: Int) -> Unit,
    onWeekdaySelected: (Int) -> Unit,
    /** Shown under the timings list (the Home ad banner); takes no space when empty. */
    bottomContent: @Composable () -> Unit = {}
) {
    val palette = AppTheme.palette
    val formatter = rememberTimeFormatter(data.timeZoneId, data.date, is24HourFormat)
    val timeSize = if (is24HourFormat) 16.sp else 13.sp
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    // True while the list is at (or within a few pixels of) the top.
    val atTop by remember { derivedStateOf { scroll.value <= 8 } }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .parchmentBackground()
    ) {
        // On short screens (landscape, small phones, split screen, large font) the banner
        // scrolls away with the list so the timings always keep most of the height.
        val compact = maxHeight < 560.dp
        val banner: @Composable () -> Unit = {
            todayData.currentPeriod?.let { current ->
                CappedFontScale {
                    NowBanner(todayData, current, current.endTimeEpochMillis - nowMillis, is24HourFormat, muhuratIconStyle)
                }
            }
        }
    // Horizontal swipe anywhere on Home (date bar, weekday tabs or the list below) moves one
    // day: swipe left → next day, swipe right → previous day (Sat → next Sun starts the next
    // week). Vertical scrolling and
    // taps are unaffected because the detector only claims clearly horizontal drags.
    val swipeThresholdPx = with(LocalDensity.current) { 56.dp.toPx() }
    val currentOnSwipeDay by rememberUpdatedState(onSwipeDay)
    Column(Modifier.fillMaxSize()) {
    Column(
        Modifier
            .fillMaxWidth()
            .weight(1f)
            .pointerInput(Unit) {
                var totalDx = 0f
                detectHorizontalDragGestures(
                    onDragStart = { totalDx = 0f },
                    onDragCancel = { totalDx = 0f },
                    onDragEnd = {
                        if (totalDx <= -swipeThresholdPx) currentOnSwipeDay(1)
                        else if (totalDx >= swipeThresholdPx) currentOnSwipeDay(-1)
                        totalDx = 0f
                    }
                ) { change, dragAmount ->
                    change.consume()
                    totalDx += dragAmount
                }
            }
    ) {
        if (!compact) banner()
        CappedFontScale {
            DateBar(date = data.date, onPreviousDay = onPreviousDay, onNextDay = onNextDay)
            WeekdayTabs(selectedDayOfWeek = data.date.dayOfWeek, onWeekdaySelected = onWeekdaySelected)
        }

        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(scroll)
            ) {
                if (compact) banner()
                if (data.isPolar) {
                    Text(
                        text = stringResource(R.string.polar_message, selectedCity.name),
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.textPrimary,
                        modifier = Modifier.padding(24.dp)
                    )
                } else {
                    SectionHeader(
                        icon = Icons.Rounded.WbSunny,
                        title = stringResource(R.string.day_choghadiya),
                        sunText = stringResource(R.string.sunrise_at, formatter.format(data.sunriseEpochMillis))
                    )
                    data.dayPeriods.forEach { ChoghadiyaRow(it, formatter, showRahuKala, isToday, timeSize, muhuratIconStyle) }
                    SectionHeader(
                        icon = Icons.Rounded.Bedtime,
                        title = stringResource(R.string.night_choghadiya),
                        sunText = stringResource(R.string.sunset_at, formatter.format(data.sunsetEpochMillis))
                    )
                    data.nightPeriods.forEach { ChoghadiyaRow(it, formatter, showRahuKala, isToday, timeSize, muhuratIconStyle) }
                }
                Notes(city = selectedCity, showRahuKala = showRahuKala)
            }

            // Scroll button: shown only while the list is at the top; tapping it jumps to the
            // end. It disappears as soon as the list is scrolled down.
            androidx.compose.animation.AnimatedVisibility(
                visible = atTop && scroll.maxValue > 0,
                enter = fadeIn() + scaleIn(),
                exit = fadeOut() + scaleOut(),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 16.dp)
            ) {
                ScrollButton(onClick = { scope.launch { scroll.animateScrollTo(scroll.maxValue) } })
            }
        }
    }
        // Below the swipe area, so touching the ad never changes the date.
        bottomContent()
    }
    }
}

/** Bordered table cell used by the banner and the list. */
@Composable
private fun Cell(
    modifier: Modifier = Modifier,
    background: Color = AppTheme.palette.rowBackground,
    content: @Composable () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .background(background)
            .border(0.5.dp, AppTheme.palette.border)
    ) { content() }
}

/** 2×2 banner: time range | badge on top, countdown | date below. Always today's running Choghadiya. */
@Composable
private fun NowBanner(
    today: DayChoghadiyaData,
    period: ChoghadiyaPeriod,
    remainingMillis: Long,
    is24HourFormat: Boolean,
    iconStyle: MuhuratIconStyle
) {
    val palette = AppTheme.palette
    val formatter = rememberTimeFormatter(today.timeZoneId, today.date, is24HourFormat)
    val color = qualityColor(period.type.quality)
    val weekdays = stringArrayResource(R.array.weekdays_short)
    val months = stringArrayResource(R.array.months_full)
    val cellHeight = Modifier.heightIn(min = 34.dp)

    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp)
            .border(1.dp, palette.border)
    ) {
        Column(Modifier.weight(1f)) {
            Cell(cellHeight.fillMaxWidth()) {
                Text(
                    timeRangeText(formatter, period.startTimeEpochMillis, period.endTimeEpochMillis),
                    color = color,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (is24HourFormat) 17.sp else 14.sp,
                    maxLines = 1
                )
            }
            Cell(cellHeight.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AnimatedHourglass(contentDescription = null, size = 20.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        formatCountdown(remainingMillis),
                        color = palette.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 17.sp
                    )
                }
            }
        }
        Column(Modifier.weight(1f)) {
            Cell(cellHeight.fillMaxWidth(), background = color) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 6.dp)) {
                    MuhuratIcon(period.type.quality, iconStyle, height = 20.dp)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        badgeText(period),
                        color = palette.onBadge,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Cell(cellHeight.fillMaxWidth()) {
                Text(
                    stringResource(
                        R.string.date_banner,
                        weekdays[today.date.dayOfWeek - 1],
                        months[today.date.month - 1],
                        today.date.day.toString()
                    ),
                    color = palette.textPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun badgeText(period: ChoghadiyaPeriod): String =
    stringResource(period.type.nameRes) + " - " + stringResource(period.type.quality.labelRes)

@Composable
private fun DateBar(date: ChoghadiyaDate, onPreviousDay: () -> Unit, onNextDay: () -> Unit) {
    val palette = AppTheme.palette
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .heightIn(min = 48.dp)
            .background(palette.dateBar)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxHeight()
                .width(56.dp)
                .clickable(onClick = onPreviousDay)
        ) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, stringResource(R.string.cd_previous_day), tint = palette.onHeader)
        }
        Box(Modifier.fillMaxHeight().width(1.dp).background(palette.dateBarDivider))
        Text(
            text = fullDateText(date),
            color = palette.onHeader,
            fontWeight = FontWeight.Bold,
            fontSize = 19.sp,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 6.dp)
        )
        Box(Modifier.fillMaxHeight().width(1.dp).background(palette.dateBarDivider))
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxHeight()
                .width(56.dp)
                .clickable(onClick = onNextDay)
        ) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, stringResource(R.string.cd_next_day), tint = palette.onHeader)
        }
    }
}

@Composable
private fun WeekdayTabs(selectedDayOfWeek: Int, onWeekdaySelected: (Int) -> Unit) {
    val palette = AppTheme.palette
    val names = stringArrayResource(R.array.weekdays_short)
    Row(
        Modifier
            .fillMaxWidth()
            .background(palette.bar)
    ) {
        (Calendar.SUNDAY..Calendar.SATURDAY).forEach { dayOfWeek ->
            val isSelected = dayOfWeek == selectedDayOfWeek
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 42.dp)
                    .semantics { selected = isSelected }
                    .clickable(role = Role.Tab) { onWeekdaySelected(dayOfWeek) }
            ) {
                Text(
                    text = names[dayOfWeek - 1],
                    color = if (isSelected) palette.tabSelected else palette.tabText,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                    fontSize = 16.sp,
                    maxLines = 1,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
                if (isSelected) {
                    Box(
                        Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth(0.7f)
                            .height(3.dp)
                            .background(palette.tabSelected)
                    )
                }
            }
        }
    }
}

/** Two-cell header: "☀ Day Choghadiya" | "Sunrise - 07:02". */
@Composable
private fun SectionHeader(icon: ImageVector, title: String, sunText: String) {
    val palette = AppTheme.palette
    Row(
        Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .padding(top = 2.dp)
    ) {
        Cell(
            Modifier
                .weight(1f)
                .fillMaxHeight()
                .heightIn(min = 38.dp),
            background = palette.surface
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
            ) {
                Icon(icon, contentDescription = null, tint = palette.accent, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(6.dp))
                Text(title, color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }
        Cell(
            Modifier
                .weight(1f)
                .fillMaxHeight()
                .heightIn(min = 38.dp),
            background = palette.surface
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
            ) {
                Icon(Icons.Rounded.WbTwilight, contentDescription = null, tint = palette.sunText, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                Text(sunText, color = palette.sunText, fontSize = 16.sp, maxLines = 2)
            }
        }
    }
}

@Composable
private fun ChoghadiyaRow(
    period: ChoghadiyaPeriod,
    formatter: TimeFormatter,
    showRahuKala: Boolean,
    isToday: Boolean,
    timeSize: TextUnit,
    iconStyle: MuhuratIconStyle
) {
    val palette = AppTheme.palette
    val isNow = isToday && period.isCurrent
    val rowBg = if (isNow) palette.currentRow else palette.rowBackground
    Row(
        Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .heightIn(min = 38.dp)
    ) {
        Cell(
            Modifier
                .weight(1f)
                .fillMaxHeight(),
            background = rowBg
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(2.dp)
                    .background(qualityColor(period.type.quality), RoundedCornerShape(3.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        badgeText(period),
                        color = palette.onBadge,
                        fontSize = 15.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 2
                    )
                    Text(
                        stringResource(R.string.u_planet, stringResource(period.type.planetRes)),
                        color = palette.onBadge.copy(alpha = 0.85f),
                        fontSize = 10.sp,
                        lineHeight = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                MuhuratIcon(period.type.quality, iconStyle, height = 20.dp)
            }
        }
        Cell(
            Modifier
                .weight(1f)
                .fillMaxHeight(),
            background = rowBg
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
            ) {
                Text(
                    timeRangeText(formatter, period.startTimeEpochMillis, period.endTimeEpochMillis),
                    color = palette.textPrimary,
                    fontSize = timeSize,
                    fontWeight = if (isNow) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 2,
                    modifier = Modifier.weight(1f)
                )
                if (isNow) {
                    AnimatedHourglass(stringResource(R.string.chip_now), size = 20.dp)
                }
                if (showRahuKala && period.isRahuKalam) RahuMarker(stringResource(R.string.rahu_kaal), size = 22.dp)
                if (showRahuKala) period.velaType?.let { VelaMarker(stringResource(it.labelRes), size = 22.dp) }
            }
        }
    }
}

@Composable
private fun ScrollButton(onClick: () -> Unit) {
    FloatingActionButton(
        onClick = onClick,
        shape = CircleShape,
        containerColor = AppTheme.palette.fab,
        contentColor = Color.White
    ) {
        Icon(Icons.Rounded.UnfoldMore, contentDescription = stringResource(R.string.cd_scroll_list))
    }
}

@Composable
private fun Notes(city: CityLocation, showRahuKala: Boolean) {
    val palette = AppTheme.palette
    Column(Modifier.padding(horizontal = 10.dp, vertical = 10.dp)) {
        Text(stringResource(R.string.notes_title), color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        listOf(
            stringResource(R.string.note_timezone, city.name, city.timeZoneId),
            stringResource(R.string.note_sunrise)
        ).forEach { note ->
            Row(Modifier.padding(top = 4.dp)) {
                Text("•  ", color = palette.textPrimary, fontSize = 13.sp)
                Text(note, color = palette.textPrimary, fontSize = 13.sp, lineHeight = 18.sp)
            }
        }
        if (showRahuKala) {
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                RahuMarker(contentDescription = null, size = 20.dp)
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.rahu_kaal), color = palette.textPrimary, fontSize = 13.sp)
                Spacer(Modifier.width(16.dp))
                VelaMarker(contentDescription = null, size = 20.dp)
                Spacer(Modifier.width(6.dp))
                Text(
                    listOf(R.string.vela_vaar, R.string.vela_kaal, R.string.vela_kaal_ratri).map { stringResource(it) }.joinToString(" / "),
                    color = palette.textPrimary,
                    fontSize = 13.sp
                )
            }
        }
    }
}
