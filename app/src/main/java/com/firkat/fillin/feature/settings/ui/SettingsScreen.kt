package com.firkat.fillin.feature.settings.ui

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.annotation.StringRes
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.firkat.fillin.R
import com.firkat.fillin.fmdesignsystem.FMIcons
import com.firkat.fillin.fmdesignsystem.FMTheme
import com.firkat.fillin.ui.icon.FillinIcons
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun SettingsRoute(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    SettingsScreen(budgetName = stringResource(state.budgetNameRes), onBack = onBack)
}

@Composable
internal fun SettingsScreen(
    budgetName: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Surface(modifier = modifier.fillMaxSize(), color = colors.background) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize().safeDrawingPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            val gutter = if (maxWidth <= 700.dp) 16.dp else 32.dp
            val titleSize = (maxWidth.value * 0.048f).coerceIn(36f, 58f).sp
            Column(
                modifier = Modifier
                    .widthIn(max = 608.dp + gutter * 2)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(top = 22.dp, bottom = FMTheme.dimensions.spaceLarge)
            ) {
                SettingsHeader(
                    titleSize = titleSize,
                    onBack = onBack,
                    modifier = Modifier.padding(start = gutter - 14.dp, end = gutter, bottom = 18.dp)
                )
                Column(modifier = Modifier.padding(horizontal = gutter)) {
                    SettingsRow(
                        title = stringResource(R.string.settings_personal_profile),
                        icon = FMIcons.Profile,
                        iconTint = colors.secondary
                    )
                    HorizontalDivider(color = colors.outlineVariant)
                    SettingsGroup(
                        title = stringResource(R.string.settings_current_budget),
                        items = budgetSettings,
                        supportingText = budgetName
                    )
                    SettingsGroup(title = stringResource(R.string.settings_data), items = dataSettings)
                    SettingsGroup(title = stringResource(R.string.settings_app), items = appSettings)
                }
            }
        }
    }
}

@Composable
private fun SettingsHeader(
    titleSize: TextUnit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) {
            Icon(
                painter = FillinIcons.Back,
                contentDescription = stringResource(R.string.navigation_back),
                modifier = Modifier.size(21.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = stringResource(R.string.navigation_settings),
            style = FMTheme.typography.displayTitle.copy(
                fontSize = titleSize,
                lineHeight = titleSize * 1.05f,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.055).em
            ),
            modifier = Modifier.semantics { heading() }
        )
    }
}

@Composable
private fun SettingsGroup(
    title: String,
    items: List<SettingsItem>,
    modifier: Modifier = Modifier,
    supportingText: String? = null
) {
    val colors = MaterialTheme.colorScheme
    Column(modifier = modifier.fillMaxWidth().padding(top = FMTheme.dimensions.spaceLarge)) {
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                modifier = Modifier.alignByBaseline().padding(end = 12.dp).semantics { heading() },
                style = FMTheme.typography.button.copy(fontSize = 14.sp, lineHeight = 20.sp),
                color = colors.onSurfaceVariant
            )
            if (supportingText != null) {
                Text(
                    text = supportingText,
                    modifier = Modifier.alignByBaseline(),
                    style = FMTheme.typography.status.copy(fontSize = 12.sp, lineHeight = 17.sp),
                    color = colors.onSurfaceVariant
                )
            }
        }
        items.forEachIndexed { index, item ->
            if (index > 0) HorizontalDivider(color = colors.outlineVariant)
            SettingsRow(title = stringResource(item.label), icon = item.icon())
        }
    }
}

@Composable
private fun SettingsRow(
    title: String,
    icon: Painter,
    modifier: Modifier = Modifier,
    iconTint: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = 52.dp).padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(painter = icon, contentDescription = null, modifier = Modifier.size(21.dp), tint = iconTint)
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            style = FMTheme.typography.snackbar.copy(lineHeight = 20.sp)
        )
        Icon(
            painter = FMIcons.ChevronRight,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private class SettingsItem(
    @param:StringRes val label: Int,
    val icon: @Composable () -> Painter
)

private val budgetSettings = listOf(
    SettingsItem(R.string.navigation_categories) { FMIcons.Categories },
    SettingsItem(R.string.settings_recurring_operations) { FMIcons.Repeat },
    SettingsItem(R.string.settings_daily_limit) { FMIcons.DailyLimit },
    SettingsItem(R.string.settings_sharing) { FillinIcons.FamilyAccess }
)

private val dataSettings = listOf(
    SettingsItem(R.string.profile_cloud_sync) { FillinIcons.CloudUpload },
    SettingsItem(R.string.settings_import_export) { FMIcons.Transfer }
)

private val appSettings = listOf(SettingsItem(R.string.app_about) { FMIcons.Info })

@Preview(name = "Settings", widthDp = 390, heightDp = 740)
@Preview(name = "Settings dark", widthDp = 390, heightDp = 740, uiMode = UI_MODE_NIGHT_YES)
@Preview(name = "Settings wide", widthDp = 840, heightDp = 740)
@Preview(name = "Settings large text", widthDp = 320, heightDp = 740, fontScale = 2f)
@Composable
private fun SettingsScreenPreview() {
    FMTheme(darkTheme = isSystemInDarkTheme()) {
        SettingsScreen(budgetName = stringResource(R.string.budget_overview_title), onBack = {})
    }
}
