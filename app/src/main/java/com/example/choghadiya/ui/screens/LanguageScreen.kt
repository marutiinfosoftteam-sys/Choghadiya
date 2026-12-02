package com.example.choghadiya.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.choghadiya.R
import com.example.choghadiya.ui.theme.AppTheme
import com.example.choghadiya.ui.theme.parchmentBackground
import com.example.choghadiya.util.LocaleHelper

/** Returns "Device language" followed by every supported language in the app. */
@Composable
fun rememberAppLanguageOptions(): List<Triple<String, String, String>> {
    val deviceLanguage = stringResource(R.string.settings_language_device)
    return remember(deviceLanguage) {
        listOf(Triple("", deviceLanguage, "")) +
            LocaleHelper.SUPPORTED.map { Triple(it.tag, it.nativeName, if (it.tag == "en") "" else it.englishName) }
    }
}

/**
 * Shared single-choice language row used by both onboarding and Settings -> Choghadiya Language.
 */
@Composable
fun LanguageOptionRow(
    nativeName: String,
    englishName: String,
    selected: Boolean,
    selectedColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = AppTheme.palette
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .background(if (selected) selectedColor else Color.Transparent)
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        RadioButton(
            selected = selected,
            onClick = null,
            colors = RadioButtonDefaults.colors(selectedColor = palette.accent, unselectedColor = palette.textSecondary)
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                nativeName,
                color = palette.textPrimary,
                fontSize = 18.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
            if (englishName.isNotEmpty()) {
                Text(englishName, color = palette.textSecondary, fontSize = 14.sp)
            }
        }
    }
}

/**
 * Full-screen language picker (opened from the home page and from Settings).
 * Tapping a language applies it immediately in place – no dialog and no screen reload.
 */
@Composable
fun LanguageScreen(
    languageTag: String,
    onLanguageSelected: (String) -> Unit
) {
    val palette = AppTheme.palette
    val options = rememberAppLanguageOptions()

    LazyColumn(
        Modifier
            .fillMaxSize()
            .parchmentBackground()
            .selectableGroup()
    ) {
        items(options, key = { it.first.ifEmpty { "device" } }) { (tag, nativeName, englishName) ->
            val selected = tag == languageTag
            LanguageOptionRow(
                nativeName = nativeName,
                englishName = englishName,
                selected = selected,
                selectedColor = palette.currentRow,
                onClick = { if (!selected) onLanguageSelected(tag) }
            )
            HorizontalDivider(color = palette.border)
        }
    }
}
