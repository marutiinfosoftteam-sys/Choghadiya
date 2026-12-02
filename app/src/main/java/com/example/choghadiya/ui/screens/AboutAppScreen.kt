package com.example.choghadiya.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.StarRate
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.choghadiya.R
import com.example.choghadiya.ui.components.AppLogo
import com.example.choghadiya.ui.components.SettingRow
import com.example.choghadiya.ui.theme.AppTheme
import com.example.choghadiya.ui.theme.parchmentBackground
import com.example.choghadiya.util.AppInfo
import com.example.choghadiya.util.AppLinks
import java.util.Calendar

@Composable
fun AboutAppScreen() {
    val palette = AppTheme.palette
    val context = LocalContext.current
    val versionName = remember { AppInfo.versionName(context) }
    val versionCode = remember { AppInfo.versionCode(context).toString() }
    val year = remember { Calendar.getInstance().get(Calendar.YEAR).toString() }

    Column(
        Modifier
            .fillMaxSize()
            .parchmentBackground()
            .verticalScroll(rememberScrollState())
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 24.dp, bottom = 8.dp, start = 16.dp, end = 16.dp)
        ) {
            AppLogo(size = 88.dp)
            Spacer(Modifier.height(12.dp))
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
            Text(stringResource(R.string.app_tagline), style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary, textAlign = TextAlign.Center)
            Spacer(Modifier.height(4.dp))
            Text(stringResource(R.string.about_version, versionName, versionCode), style = MaterialTheme.typography.labelLarge, color = palette.accent)
            Text(stringResource(R.string.about_developer, AppInfo.PUBLISHER_NAME), style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        }

        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            AboutCard(Icons.Rounded.Info, stringResource(R.string.about_app_title)) {
                Body(stringResource(R.string.about_app_body))
            }
            AboutCard(Icons.Rounded.Stars, stringResource(R.string.about_features_title)) {
                stringArrayResource(R.array.about_features).forEach { feature ->
                    Row(verticalAlignment = Alignment.Top, modifier = Modifier.padding(vertical = 2.dp)) {
                        Icon(Icons.Rounded.CheckCircle, null, tint = palette.good, modifier = Modifier.size(18.dp).padding(top = 2.dp))
                        Spacer(Modifier.width(8.dp))
                        Body(feature)
                    }
                }
            }
            AboutCard(Icons.Rounded.Science, stringResource(R.string.about_calc_title)) {
                Body(stringResource(R.string.about_calc_body))
            }
            AboutCard(Icons.Rounded.Map, stringResource(R.string.about_data_title)) {
                Body(stringResource(R.string.about_data_body))
            }
            AboutCard(Icons.Rounded.PrivacyTip, stringResource(R.string.about_privacy_title)) {
                Body(stringResource(R.string.about_privacy_body))
            }
            AboutCard(Icons.Rounded.Gavel, stringResource(R.string.about_disclaimer_title)) {
                Body(stringResource(R.string.about_disclaimer_body))
            }
        }

        Text(
            stringResource(R.string.about_contact_title),
            style = MaterialTheme.typography.labelLarge,
            color = palette.accent,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp)
        )
        SettingRow(Icons.Rounded.StarRate, stringResource(R.string.about_rate), onClick = { AppLinks.openPlayStoreListing(context) })
        SettingRow(Icons.Rounded.Share, stringResource(R.string.about_share), onClick = { AppLinks.shareApp(context) })
        HorizontalDivider(color = palette.border, modifier = Modifier.padding(top = 8.dp))

        Column(Modifier.padding(16.dp)) {
            Text(
                stringResource(R.string.about_copyright, year, AppInfo.PUBLISHER_NAME),
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun AboutCard(icon: ImageVector, title: String, content: @Composable () -> Unit) {
    val palette = AppTheme.palette
    Column(
        Modifier
            .fillMaxWidth()
            .border(1.dp, palette.border, RoundedCornerShape(12.dp))
            .background(palette.surface, RoundedCornerShape(12.dp))
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = palette.accent, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
        }
        Spacer(Modifier.height(6.dp))
        content()
    }
}

@Composable
private fun Body(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = AppTheme.palette.textPrimary)
}
