package com.xenonware.todolist.ui.layouts.dev_settings

import android.annotation.SuppressLint
import android.content.Intent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.xenon.mylibrary.ActivityScreen
import com.xenon.mylibrary.theme.DeviceConfigProvider
import com.xenon.mylibrary.theme.LocalDeviceConfig
import com.xenon.mylibrary.theme.coverValue
import com.xenon.mylibrary.values.LargestPadding
import com.xenon.mylibrary.values.MediumPadding
import com.xenon.mylibrary.values.NoSpacing
import com.xenonware.todolist.R
import com.xenonware.todolist.viewmodel.DevSettingsViewModel
import com.xenon.mylibrary.theme.LayoutType
import com.xenonware.todolist.viewmodel.SettingsViewModel
import com.xenonware.todolist.viewmodel.classes.DevSettingsItems
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

@SuppressLint("ConfigurationScreenWidthHeight")
@Composable
fun DevSettings(
    onNavigateBack: () -> Unit,
    viewModel: DevSettingsViewModel,
    settingsViewModel: SettingsViewModel,
    layoutType: LayoutType = LayoutType.SMALL,
    isLandscape: Boolean = false,
    appSize: IntSize,
) {
    DeviceConfigProvider(appSize = appSize) {
        val context = LocalContext.current
        val hazeState = rememberHazeState()

        val configuration = LocalConfiguration.current
        val isCompact =
            LocalDeviceConfig.current.isCommunicator || LocalDeviceConfig.current.isMindOne
        val appHeight = configuration.screenHeightDp.dp

        // The expand rule is shared so every Xenon app agrees on it.
        val isAppBarExpandable = com.xenon.mylibrary.theme.isAppBarExpandable(
            layoutType = layoutType,
            isLandscape = isLandscape,
            isCompactDevice = isCompact,
            appHeight = appHeight,
        )

        val contentHorizontalPadding = coverValue(LargestPadding, NoSpacing)
        val contentTopPadding = coverValue(LargestPadding, MediumPadding)
        val contentBottomPadding = coverValue(LargestPadding, MediumPadding)

        ActivityScreen(
            titleText = stringResource(id = R.string.developer_options_title),
            expandable = isAppBarExpandable,
            navigationIconStartPadding = MediumPadding,
            navigationIconPadding = MediumPadding,
            navigationIconSpacing = NoSpacing,
            navigationIcon = {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.navigate_back_description),
                    modifier = Modifier.size(24.dp)
                )
            },
            onNavigationIconClick = onNavigateBack,
            hasNavigationIconExtraContent = false,
            actions = {
                IconButton(onClick = {
                    val packageManager = context.packageManager
                    val intent = packageManager.getLaunchIntentForPackage(context.packageName)
                    val componentName = intent?.component
                    val mainIntent = Intent.makeRestartActivityTask(componentName)
                    context.startActivity(mainIntent)
                    Runtime.getRuntime().exit(0)
                }) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = stringResource(R.string.restart_app_description)
                    )
                }
            },
            modifier = Modifier.hazeSource(hazeState),
            content = { _ ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(
                            start = contentHorizontalPadding,
                            end = contentHorizontalPadding,
                            top = contentTopPadding,
                            bottom = WindowInsets.safeDrawing.asPaddingValues()
                                .calculateBottomPadding() + contentBottomPadding
                        )
                ) {
                    DevSettingsItems(
                        settingsViewModel = settingsViewModel,
                        viewModel = viewModel
                    )
                }
            }
        )
    }
}
