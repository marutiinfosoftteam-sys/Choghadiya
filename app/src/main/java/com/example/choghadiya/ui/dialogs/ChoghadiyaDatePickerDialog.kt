package com.example.choghadiya.ui.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.ArrowDropUp
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.choghadiya.R
import com.example.choghadiya.model.ChoghadiyaDate
import com.example.choghadiya.ui.theme.AppTheme
import com.example.choghadiya.util.fullDateText
import java.util.Calendar
import java.util.TimeZone

/** Years offered by the year selection. */
private const val MIN_YEAR = 1900
private const val MAX_YEAR = 2100

/** Month-grid date picker. [onDateSelected] receives a 1-based month. */
@Composable
fun ChoghadiyaDatePickerDialog(
    initialDate: ChoghadiyaDate,
    today: ChoghadiyaDate,
    onDismissRequest: () -> Unit,
    onDateSelected: (year: Int, month: Int, day: Int) -> Unit
) {
    val palette = AppTheme.palette
    var year by rememberSaveable { mutableIntStateOf(initialDate.year) }
    var month by rememberSaveable { mutableIntStateOf(initialDate.month) } // 1-based
    var selectedDay by rememberSaveable { mutableIntStateOf(initialDate.day) }
    var showYears by rememberSaveable { mutableStateOf(false) }

    val monthStart = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(year, month - 1, 1, 12, 0, 0)
    }
    val daysInMonth = monthStart.getActualMaximum(Calendar.DAY_OF_MONTH)
    val leadingBlanks = monthStart.get(Calendar.DAY_OF_WEEK) - 1
    // Keep the selection valid when switching from e.g. 31 January to February.
    val day = selectedDay.coerceIn(1, daysInMonth)
    val selected = ChoghadiyaDate(year, month, day)

    val months = stringArrayResource(R.array.months_full)
    val initials = stringArrayResource(R.array.weekday_initials)

    fun shiftMonth(delta: Int) {
        val m = month - 1 + delta
        year += Math.floorDiv(m, 12)
        month = Math.floorMod(m, 12) + 1
    }

    Dialog(onDismissRequest = onDismissRequest) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = palette.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            // Scrolls on short screens (landscape, split screen, large font).
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(palette.header)
                        .padding(20.dp)
                ) {
                    Text(stringResource(R.string.picker_title), style = MaterialTheme.typography.labelLarge, color = palette.onHeader.copy(alpha = 0.85f))
                    Spacer(Modifier.height(4.dp))
                    // Tap the year to choose another year.
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showYears = !showYears }
                            .padding(vertical = 2.dp)
                    ) {
                        Text(
                            year.toString(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.onHeader.copy(alpha = if (showYears) 1f else 0.9f)
                        )
                        Icon(
                            if (showYears) Icons.Rounded.ArrowDropUp else Icons.Rounded.ArrowDropDown,
                            contentDescription = null,
                            tint = palette.onHeader
                        )
                    }
                    Text(fullDateText(selected), style = MaterialTheme.typography.titleLarge, color = palette.onHeader)
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    IconButton(onClick = { showYears = false; shiftMonth(-1) }) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, null, tint = palette.accent)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showYears = !showYears }
                            .padding(vertical = 6.dp)
                    ) {
                        Text(
                            "${months[month - 1]} $year",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary,
                            textAlign = TextAlign.Center
                        )
                        Icon(
                            if (showYears) Icons.Rounded.ArrowDropUp else Icons.Rounded.ArrowDropDown,
                            contentDescription = null,
                            tint = palette.accent
                        )
                    }
                    IconButton(onClick = { showYears = false; shiftMonth(1) }) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = palette.accent)
                    }
                }

                if (showYears) {
                    val years = (MIN_YEAR..MAX_YEAR).toList()
                    val gridState = rememberLazyGridState(
                        initialFirstVisibleItemIndex = ((year - MIN_YEAR) - 8).coerceAtLeast(0)
                    )
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(4),
                        state = gridState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(288.dp)
                            .padding(horizontal = 12.dp)
                    ) {
                        items(years) { y ->
                            val isSelected = y == year
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .padding(4.dp)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(if (isSelected) palette.accent else Color.Transparent)
                                    .then(if (y == today.year && !isSelected) Modifier.border(1.dp, palette.accent, RoundedCornerShape(22.dp)) else Modifier)
                                    .clickable {
                                        year = y
                                        showYears = false
                                    }
                            ) {
                                Text(
                                    y.toString(),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = if (isSelected || y == today.year) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) palette.surface else palette.textPrimary
                                )
                            }
                        }
                    }
                } else Column(Modifier.padding(horizontal = 12.dp)) {
                    Row(Modifier.fillMaxWidth()) {
                        initials.forEach {
                            Text(
                                it,
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.textSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    val rows = (leadingBlanks + daysInMonth + 6) / 7
                    for (r in 0 until rows) {
                        Row(Modifier.fillMaxWidth()) {
                            for (c in 0 until 7) {
                                val dayNum = r * 7 + c - leadingBlanks + 1
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).height(44.dp)) {
                                    if (dayNum in 1..daysInMonth) {
                                        val isSelected = dayNum == day
                                        val isToday = ChoghadiyaDate(year, month, dayNum) == today
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(40.dp)
                                                .background(if (isSelected) palette.accent else Color.Transparent, CircleShape)
                                                .then(if (isToday && !isSelected) Modifier.border(1.dp, palette.accent, CircleShape) else Modifier)
                                                .clickable { selectedDay = dayNum }
                                        ) {
                                            Text(
                                                dayNum.toString(),
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                                                color = if (isSelected) palette.surface else palette.textPrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp)
                ) {
                    TextButton(onClick = {
                        year = today.year; month = today.month; selectedDay = today.day; showYears = false
                    }) { Text(stringResource(R.string.picker_today)) }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onDismissRequest) { Text(stringResource(R.string.dialog_cancel)) }
                    TextButton(onClick = { onDateSelected(year, month, day) }) {
                        Text(stringResource(R.string.dialog_ok), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
