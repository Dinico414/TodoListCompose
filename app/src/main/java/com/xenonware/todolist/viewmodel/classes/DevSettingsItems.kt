package com.xenonware.todolist.viewmodel.classes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import com.xenon.mylibrary.res.LocalSettingsDefaults
import com.xenon.mylibrary.res.SettingsGroup
import com.xenon.mylibrary.res.SettingsSwitchTile
import com.xenon.mylibrary.res.resolved
import com.xenonware.todolist.R
import com.xenonware.todolist.viewmodel.DevSettingsViewModel
import com.xenonware.todolist.viewmodel.SettingsViewModel

@Suppress("unused")
@Composable
fun DevSettingsItems(
    settingsViewModel: SettingsViewModel,
    viewModel: DevSettingsViewModel,
    modifier: Modifier = Modifier,
) {
    val isDeveloperModeEnabled by viewModel.devModeToggleState.collectAsState()

    val (
        _,
        _,
        _,
        outerGroupSpacing,
        _,
        _,
        _,
        descriptionColor,
        _,
        _,
        _,
        _,
        _,
        _,
        _,
    ) = LocalSettingsDefaults.current.resolved()

    LocalContext.current
    LocalHapticFeedback.current

    // No padding here on purpose. The screen already applies `contentHorizontalPadding` /
    // `contentTopPadding` / `contentBottomPadding` around this list, so padding it again doubled the
    // inset. `SettingsItems` is the sibling to copy: it adds none either, and the screen is the
    // single place that knows the cover-vs-compact values.
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(outerGroupSpacing),
    ) {
        Text(
            text = stringResource(id = R.string.dev_settings_description),
            style = typography.labelLarge.copy(color = descriptionColor),
            modifier = Modifier.align(alignment = Alignment.CenterHorizontally)
        )

        SettingsGroup {
            item {
                SettingsSwitchTile(
                    title = stringResource(id = R.string.developer_options_title),
                    subtitle = "",
                    checked = isDeveloperModeEnabled,
                    onCheckedChange = { newCheckedState ->
                        viewModel.setDeveloperModeEnabled(newCheckedState)
                    },
                    onClick = {
                        val newCheckedState = !isDeveloperModeEnabled
                        viewModel.setDeveloperModeEnabled(newCheckedState)
                    },
                )
            }
        }
    }
}
