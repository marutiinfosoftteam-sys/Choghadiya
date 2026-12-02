package com.example.choghadiya.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.material.icons.rounded.AccessTimeFilled
import com.example.choghadiya.ui.components.DiyaIcon
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import com.example.choghadiya.ui.components.GradientIcon
import com.example.choghadiya.ui.components.IconGradients
import com.example.choghadiya.ui.components.RahuMarker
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
import androidx.compose.foundation.rememberScrollState

import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.SettingsInputAntenna
import androidx.compose.material.icons.rounded.ThumbsUpDown
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.choghadiya.R
import com.example.choghadiya.model.CityLocation
import com.example.choghadiya.model.MuhuratIconStyle
import com.example.choghadiya.model.SunriseMode
import com.example.choghadiya.model.ThemeMode
import com.example.choghadiya.ui.components.SingleChoiceDialog
import com.example.choghadiya.ui.theme.AppTheme
import com.example.choghadiya.ui.theme.parchmentBackground
import com.example.choghadiya.util.LocaleHelper

private enum class SettingsDialog { NONE, THEME, CLOCK, ICON, SUNRISE, CITY_SOURCE }

/** Colours of the round setting icons. */
/** Settings icon for "Choghadiya Muhurat Icon": shows the style that is currently chosen. */
@Composable
private fun MuhuratIconPreview(style: MuhuratIconStyle) {
    when (style) {
        MuhuratIconStyle.TRADITIONAL -> Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(34.dp)
                .drawBehind {
                    drawCircle(Brush.radialGradient(listOf(Color(0xFFFFA726), Color(0x00FFA726))))
                }
        ) { DiyaIcon(height = 28.dp) }
        MuhuratIconStyle.MODERN -> GradientIcon(Icons.Rounded.ThumbsUpDown, listOf(Color(0xFF2E7D32), Color(0xFFC62828)), size = 30.dp)
    }
}

@Composable
fun SettingsScreen(
    languageTag: String,
    selectedCity: CityLocation,
    themeMode: ThemeMode,
    is24HourFormat: Boolean,
    muhuratIconStyle: MuhuratIconStyle,
    sunriseMode: SunriseMode,
    showRahuKala: Boolean,
    onOpenLanguage: () -> Unit,
    onThemeSelected: (ThemeMode) -> Unit,
    onClockSelected: (Boolean) -> Unit,
    onMuhuratIconSelected: (MuhuratIconStyle) -> Unit,
    onSunriseModeSelected: (SunriseMode) -> Unit,
    onToggleRahuKala: (Boolean) -> Unit,
    onOpenCitySearch: () -> Unit,
    onOpenGpsLocation: () -> Unit,
    onAddCity: () -> Unit,
    /** Only for users in regions where consent is required (EEA / UK), as Google requires. */
    showPrivacyOptions: Boolean = false,
    onOpenPrivacyOptions: () -> Unit = {}
) {
    val palette = AppTheme.palette
    var dialog by rememberSaveable { mutableStateOf(SettingsDialog.NONE) }

    val deviceLanguage = stringResource(R.string.settings_language_device)
    val languageLabel = LocaleHelper.SUPPORTED.firstOrNull { it.tag == languageTag }?.nativeName ?: deviceLanguage
    val themeLabels = listOf(
        ThemeMode.LIGHT to stringResource(R.string.theme_light),
        ThemeMode.RED to stringResource(R.string.theme_red),
        ThemeMode.GREEN to stringResource(R.string.theme_green),
        ThemeMode.BLUE to stringResource(R.string.theme_blue),
        ThemeMode.DARK to stringResource(R.string.theme_dark),
        ThemeMode.SYSTEM to stringResource(R.string.theme_system)
    )
    val clockLabels = listOf(true to stringResource(R.string.clock_24), false to stringResource(R.string.clock_12))
    val iconLabels = listOf(
        MuhuratIconStyle.TRADITIONAL to stringResource(R.string.icon_traditional),
        MuhuratIconStyle.MODERN to stringResource(R.string.icon_modern)
    )
    val sunriseLabels = listOf(
        SunriseMode.HINDU to stringResource(R.string.sunrise_centre),
        SunriseMode.UPPER_LIMB to stringResource(R.string.sunrise_upper)
    )
    fun <T> label(options: List<Pair<T, String>>, value: T) = options.first { it.first == value }.second

    Column(
        Modifier
            .fillMaxSize()
            .parchmentBackground()
            .verticalScroll(rememberScrollState())
    ) {
        SettingItem({ GradientIcon(Icons.Rounded.Translate, IconGradients.language, size = 30.dp) }, stringResource(R.string.settings_language), languageLabel) {
            onOpenLanguage()
        }
        SettingItem({ GradientIcon(Icons.Rounded.Palette, IconGradients.theme, size = 30.dp) }, stringResource(R.string.settings_theme), label(themeLabels, themeMode)) {
            dialog = SettingsDialog.THEME
        }
        SettingItem({ GradientIcon(Icons.Rounded.AccessTimeFilled, IconGradients.clock, size = 30.dp) }, stringResource(R.string.settings_clock), label(clockLabels, is24HourFormat)) {
            dialog = SettingsDialog.CLOCK
        }
        SettingItem({ MuhuratIconPreview(muhuratIconStyle) }, stringResource(R.string.settings_muhurat_icon), label(iconLabels, muhuratIconStyle)) {
            dialog = SettingsDialog.ICON
        }
        SettingItem({ GradientIcon(Icons.Rounded.WbTwilight, IconGradients.sunrise, size = 30.dp) }, stringResource(R.string.settings_sunrise), label(sunriseLabels, sunriseMode)) {
            dialog = SettingsDialog.SUNRISE
        }
        SettingItem(
            icon = { RahuMarker(contentDescription = null, size = 30.dp) },
            title = stringResource(R.string.settings_show_rahu),
            value = stringResource(if (showRahuKala) R.string.settings_show_rahu_on else R.string.settings_show_rahu_off),
            trailing = {
                Switch(
                    checked = showRahuKala,
                    onCheckedChange = onToggleRahuKala,
                    colors = SwitchDefaults.colors(checkedTrackColor = palette.accent)
                )
            },
            onClick = { onToggleRahuKala(!showRahuKala) }
        )
        SettingItem({ GradientIcon(Icons.Rounded.TravelExplore, IconGradients.citySearch, size = 30.dp) }, stringResource(R.string.settings_city), selectedCity.name) {
            dialog = SettingsDialog.CITY_SOURCE
        }
        SettingItem({ GradientIcon(Icons.Rounded.AddLocationAlt, IconGradients.addCity, size = 30.dp) }, stringResource(R.string.settings_add_city), stringResource(R.string.settings_add_city_sub), onClick = onAddCity)
        if (showPrivacyOptions) {
            SettingItem(
                { GradientIcon(Icons.Rounded.PrivacyTip, listOf(Color(0xFF00897B), Color(0xFF5C6BC0)), size = 30.dp) },
                stringResource(R.string.settings_privacy_choices),
                stringResource(R.string.settings_privacy_choices_sub),
                onClick = onOpenPrivacyOptions
            )
        }
    }

    when (dialog) {
        SettingsDialog.CITY_SOURCE -> ChooseCitySourceDialog(
            onManual = { dialog = SettingsDialog.NONE; onOpenCitySearch() },
            onGps = { dialog = SettingsDialog.NONE; onOpenGpsLocation() },
            onDismiss = { dialog = SettingsDialog.NONE }
        )
        SettingsDialog.THEME -> SingleChoiceDialog(
            title = stringResource(R.string.settings_theme),
            options = themeLabels,
            selected = themeMode,
            onSelect = { dialog = SettingsDialog.NONE; onThemeSelected(it) },
            onDismiss = { dialog = SettingsDialog.NONE }
        )
        SettingsDialog.CLOCK -> SingleChoiceDialog(
            title = stringResource(R.string.settings_clock),
            options = clockLabels,
            selected = is24HourFormat,
            onSelect = { dialog = SettingsDialog.NONE; onClockSelected(it) },
            onDismiss = { dialog = SettingsDialog.NONE }
        )
        SettingsDialog.ICON -> SingleChoiceDialog(
            title = stringResource(R.string.settings_muhurat_icon),
            options = iconLabels,
            selected = muhuratIconStyle,
            onSelect = { dialog = SettingsDialog.NONE; onMuhuratIconSelected(it) },
            onDismiss = { dialog = SettingsDialog.NONE }
        )
        SettingsDialog.SUNRISE -> SingleChoiceDialog(
            title = stringResource(R.string.settings_sunrise),
            options = sunriseLabels,
            selected = sunriseMode,
            onSelect = { dialog = SettingsDialog.NONE; onSunriseModeSelected(it) },
            onDismiss = { dialog = SettingsDialog.NONE }
        )
        SettingsDialog.NONE -> Unit
    }
}

@Composable
private fun ChooseCitySourceDialog(
    onManual: () -> Unit,
    onGps: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = AppTheme.palette
    val dialogBg = if (palette.isDark) palette.surface else Color.White
    val itemTint = if (palette.isDark) palette.textSecondary else Color(0xFF4F5560)
    val itemText = if (palette.isDark) palette.textPrimary else Color(0xFF2B2F38)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = dialogBg,
        title = {
            Text(
                stringResource(R.string.choose_from_title),
                color = palette.accent,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Medium
            )
        },
        text = {
            Column {
                ChooseSourceOption(
                    icon = Icons.Rounded.TravelExplore,
                    label = stringResource(R.string.choose_manually),
                    tint = itemTint,
                    textColor = itemText,
                    onClick = onManual
                )
                ChooseSourceOption(
                    icon = Icons.Rounded.SettingsInputAntenna,
                    label = stringResource(R.string.choose_gps),
                    tint = itemTint,
                    textColor = itemText,
                    onClick = onGps
                )
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    stringResource(R.string.dialog_cancel).uppercase(),
                    color = palette.accent,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    )
}

@Composable
private fun ChooseSourceOption(
    icon: ImageVector,
    label: String,
    tint: Color,
    textColor: Color,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(26.dp))
        Spacer(Modifier.width(18.dp))
        Text(label, color = textColor, fontSize = 17.sp)
    }
}

/** One settings row: round coloured icon, title, current value, divider below. */
@Composable
private fun SettingItem(
    icon: @Composable () -> Unit,
    title: String,
    value: String,
    trailing: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    val palette = AppTheme.palette
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        // Colourful, feature-related icon without a circle behind it.
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(42.dp)) { icon() }
        Spacer(Modifier.width(18.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = palette.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Medium)
            Text(value, color = palette.textSecondary, fontSize = 15.sp)
        }
        if (trailing != null) trailing()
    }
    HorizontalDivider(color = palette.border)
}
