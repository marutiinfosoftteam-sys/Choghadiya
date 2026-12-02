package com.example.choghadiya.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.ThumbsUpDown
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.choghadiya.R
import com.example.choghadiya.calculator.ChoghadiyaCalculator
import com.example.choghadiya.model.ChoghadiyaType
import com.example.choghadiya.model.Tone
import com.example.choghadiya.ui.components.qualityColor
import com.example.choghadiya.ui.theme.AppTheme
import com.example.choghadiya.ui.theme.parchmentBackground
import java.util.Calendar

@Composable
fun UnderstandChoghadiyaScreen() {
    val palette = AppTheme.palette
    Column(
        Modifier
            .fillMaxSize()
            .parchmentBackground()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        InfoSection(Icons.Rounded.AutoStories, R.string.u_what_title, R.string.u_what_body)
        InfoSection(Icons.Rounded.Calculate, R.string.u_calc_title, R.string.u_calc_body)

        SectionTitle(Icons.Rounded.AccessTime, stringResource(R.string.u_types_title))
        ChoghadiyaType.entries.forEach { TypeCard(it) }

        InfoSection(Icons.Rounded.Loop, R.string.u_order_title, R.string.u_order_body)
        InfoSection(Icons.Rounded.Block, R.string.u_rahu_title, R.string.u_rahu_body)
        InfoSection(Icons.Rounded.WarningAmber, R.string.u_vela_title, R.string.u_vela_body)
        WeekdayReferenceTable()
        InfoSection(Icons.Rounded.TipsAndUpdates, R.string.u_choose_title, R.string.u_choose_body)
        InfoSection(Icons.Rounded.PhoneAndroid, R.string.u_app_title, R.string.u_app_body)
        InfoSection(Icons.Rounded.Info, R.string.u_disclaimer_title, R.string.u_disclaimer_body)
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun SectionTitle(icon: ImageVector, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
        Icon(icon, contentDescription = null, tint = AppTheme.palette.accent, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(8.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = AppTheme.palette.textPrimary)
    }
}

@Composable
private fun InfoSection(icon: ImageVector, titleRes: Int, bodyRes: Int) {
    Column {
        SectionTitle(icon, stringResource(titleRes))
        Text(
            stringResource(bodyRes),
            style = MaterialTheme.typography.bodyMedium,
            color = AppTheme.palette.textPrimary,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

@Composable
private fun TypeCard(type: ChoghadiyaType) {
    val palette = AppTheme.palette
    val tone = type.quality.tone
    val color = qualityColor(type.quality)
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = palette.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, palette.border, RoundedCornerShape(12.dp))
    ) {
        Row(Modifier.padding(12.dp)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .background(color, RoundedCornerShape(10.dp))
            ) {
                Icon(
                    when (tone) {
                        Tone.GOOD -> Icons.Rounded.ThumbUp
                        Tone.NEUTRAL -> Icons.Rounded.ThumbsUpDown
                        Tone.BAD -> Icons.Rounded.ThumbDown
                    },
                    contentDescription = null,
                    tint = palette.onBadge,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    stringResource(type.nameRes) + " – " + stringResource(type.quality.labelRes),
                    style = MaterialTheme.typography.titleSmall,
                    color = color
                )
                Text(
                    stringResource(R.string.u_planet, stringResource(type.planetRes)),
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textSecondary
                )
                Text(
                    stringResource(type.meaningRes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textPrimary,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
    }
}

/** Generated from the calculator so the table can never disagree with the timings. */
@Composable
private fun WeekdayReferenceTable() {
    val palette = AppTheme.palette
    val weekdays = stringArrayResource(R.array.weekdays_short)
    val headers = listOf(
        stringResource(R.string.u_table_weekday),
        stringResource(R.string.rahu_kaal),
        stringResource(R.string.vela_vaar),
        stringResource(R.string.vela_kaal),
        stringResource(R.string.vela_kaal_ratri)
    )
    Column(
        Modifier
            .fillMaxWidth()
            .border(1.dp, palette.border, RoundedCornerShape(12.dp))
            .background(palette.surface, RoundedCornerShape(12.dp))
            .padding(8.dp)
    ) {
        Text(
            stringResource(R.string.u_table_title),
            style = MaterialTheme.typography.labelLarge,
            color = palette.accent,
            modifier = Modifier.padding(4.dp)
        )
        TableRow(headers, header = true)
        (Calendar.SUNDAY..Calendar.SATURDAY).forEach { d ->
            val kaalRatri = (1..8).filter { ChoghadiyaCalculator.isKaalRatriSlot(d, it) }.joinToString(", ")
            TableRow(
                listOf(
                    weekdays[d - 1],
                    ChoghadiyaCalculator.getRahuKalamSlotIndex(d).toString(),
                    ChoghadiyaCalculator.getVaarVelaSlot(d).toString(),
                    ChoghadiyaCalculator.getKaalVelaSlot(d).toString(),
                    kaalRatri
                ),
                header = false
            )
        }
    }
}

@Composable
private fun TableRow(cells: List<String>, header: Boolean) {
    val palette = AppTheme.palette
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (header) Modifier.background(palette.currentRow, RoundedCornerShape(6.dp)) else Modifier)
            .padding(vertical = 6.dp)
    ) {
        cells.forEachIndexed { i, text ->
            Text(
                text,
                style = if (header) MaterialTheme.typography.labelSmall else MaterialTheme.typography.bodyMedium,
                fontWeight = if (header || i == 0) FontWeight.SemiBold else FontWeight.Normal,
                color = palette.textPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(if (i == 0) 0.9f else 1f)
            )
        }
    }
}
