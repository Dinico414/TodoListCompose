package com.xenonware.todolist.ui.layouts.settings

import android.os.Build
import android.text.format.DateFormat
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.xenon.mylibrary.ActivityScreen
import com.xenon.mylibrary.res.DialogClearDataConfirmation
import com.xenon.mylibrary.res.DialogCoverDisplaySelection
import com.xenon.mylibrary.res.DialogLanguageSelection
import com.xenon.mylibrary.res.DialogResetSettingsConfirmation
import com.xenon.mylibrary.res.DialogSignOut
import com.xenon.mylibrary.res.DialogThemeSelection
import com.xenon.mylibrary.res.DialogVersionNumber
import com.xenon.mylibrary.res.ThemeSetting
import com.xenon.mylibrary.theme.DeviceConfigProvider
import com.xenon.mylibrary.theme.LocalDeviceConfig
import com.xenon.mylibrary.theme.coverValue
import com.xenon.mylibrary.values.LargestPadding
import com.xenon.mylibrary.values.MediumPadding
import com.xenon.mylibrary.values.NoSpacing
import com.xenonware.todolist.BuildConfig
import com.xenonware.todolist.R
import com.xenonware.todolist.presentation.sign_in.GoogleAuthUiClient
import com.xenonware.todolist.presentation.sign_in.SignInState
import com.xenonware.todolist.ui.res.DialogDateTimeFormatSelection
import com.xenon.mylibrary.theme.LayoutType
import com.xenonware.todolist.viewmodel.SettingsViewModel
import com.xenonware.todolist.viewmodel.classes.SettingsItems
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

@Composable
fun Settings(
    onNavigateBack: () -> Unit,
    viewModel: SettingsViewModel,
    onNavigateToDeveloperOptions: () -> Unit,
    state: SignInState,
    googleAuthUiClient: GoogleAuthUiClient,
    onSignInClick: () -> Unit,
    onSignOutClick: () -> Unit,
    onConfirmSignOut: () -> Unit,
    appSize: IntSize,
    layoutType: LayoutType = LayoutType.SMALL,
    isLandscape: Boolean = false,
) {
    DeviceConfigProvider(appSize = appSize) {
        val context = LocalContext.current

    val currentThemeTitle by viewModel.currentThemeTitle.collectAsState()
    val showThemeDialog by viewModel.showThemeDialog.collectAsState()
    val themeOptions = remember { ThemeSetting.entries.toTypedArray() }
    val dialogSelectedThemeIndex by viewModel.dialogPreviewThemeIndex.collectAsState()
    val currentLanguage by viewModel.currentLanguage.collectAsState()
    val showClearDataDialog by viewModel.showClearDataDialog.collectAsState()
    val showResetSettingsDialog by viewModel.showResetSettingsDialog.collectAsState()
    val showCoverSelectionDialog by viewModel.showCoverSelectionDialog.collectAsState()
    val coverThemeEnabled by viewModel.enableCoverTheme.collectAsState()

    val showLanguageDialog by viewModel.showLanguageDialog.collectAsState()
    val availableLanguages by viewModel.availableLanguages.collectAsState()
    val selectedLanguageTagInDialog by viewModel.selectedLanguageTagInDialog.collectAsState()
    val showVersionDialog by viewModel.showVersionDialog.collectAsState()
    val showSignOutDialog by viewModel.showSignOutDialog.collectAsState()

    val showDateTimeFormatDialog by viewModel.showDateTimeFormatDialog.collectAsState()
    val availableDateFormats = viewModel.availableDateFormats
    val selectedDateFormatInDialog by viewModel.selectedDateFormatInDialog.collectAsState()
    val selectedTimeFormatInDialog by viewModel.selectedTimeFormatInDialog.collectAsState()
    val currentFormattedDateTime by viewModel.currentFormattedDateTime.collectAsState()

    val twentyFourHourTimePattern = "HH:mm"
    val twelveHourTimePattern = "h:mm a"
    val systemTimePattern = remember {
        val is24Hour = DateFormat.is24HourFormat(context)
        if (is24Hour) twentyFourHourTimePattern else twelveHourTimePattern
    }


    val packageManager = context.packageManager
    val packageName = context.packageName
    val packageInfo = remember {
        try {
            packageManager.getPackageInfo(packageName, 0)
        } catch (_: Exception) {
            null
        }
    }
    val appVersion = packageInfo?.versionName ?: "N/A"
    val xenonUIVersion = BuildConfig.XENON_UI_VERSION
    val xenonCommonsVersion = BuildConfig.XENON_COMMONS_VERSION

    val containerSize = LocalWindowInfo.current.containerSize
    val applyCoverThemeActual = remember(containerSize, coverThemeEnabled) {
        viewModel.applyCoverTheme(containerSize) && coverThemeEnabled
    }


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

    val hazeState = rememberHazeState()

    val contentHorizontalPadding = coverValue(LargestPadding, NoSpacing)
    val contentTopPadding = coverValue(LargestPadding, MediumPadding)
    val contentBottomPadding = coverValue(LargestPadding, MediumPadding)

    ActivityScreen(
        titleText = stringResource(id = R.string.settings),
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
        expandable = isAppBarExpandable,

        onNavigationIconClick = onNavigateBack,
        hasNavigationIconExtraContent = false,
        actions = {},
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
                SettingsItems(
                    viewModel = viewModel,
                    currentThemeTitle = currentThemeTitle,
                    applyCoverTheme = applyCoverThemeActual,
                    coverThemeEnabled = coverThemeEnabled,
                    currentLanguage = currentLanguage,
                    currentFormat = currentFormattedDateTime,
                    appVersion = appVersion,
                    onNavigateToDeveloperOptions = onNavigateToDeveloperOptions,
                    state = state,
                    googleAuthUiClient = googleAuthUiClient,
                    onSignInClick = onSignInClick,
                    onSignOutClick = onSignOutClick
                )
            }
        })

    val isAnyDialogOpen = showThemeDialog || showCoverSelectionDialog || showClearDataDialog ||
            showResetSettingsDialog || showLanguageDialog || showVersionDialog || showSignOutDialog || showDateTimeFormatDialog

    val dialogHazeProgress by animateFloatAsState(
        targetValue = if (isAnyDialogOpen) 1f else 0f,
        animationSpec = tween(durationMillis = 300, easing = EaseOut),
        label = "dialogHazeProgress"
    )

    val dialogScrimStyle = remember {
        HazeBlurStyle { alpha(dialogHazeProgress) }
    }

    if (dialogHazeProgress > 0f) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeBlur(
                    input = HazeInput.Backdrop(hazeState),
                    style = dialogScrimStyle,
                )
        )
    }

    if (showThemeDialog) {
        DialogThemeSelection(
            themeOptions = themeOptions,
            currentThemeIndex = dialogSelectedThemeIndex,
            onThemeSelected = { index -> viewModel.onThemeOptionSelectedInDialog(index) },
            onDismiss = { viewModel.dismissThemeDialog() },
            onConfirm = { viewModel.applySelectedTheme() },
            dialogTitle = stringResource(id = R.string.theme),
            confirmText = stringResource(id = R.string.ok)
        )
    }
    if (showCoverSelectionDialog) {
        DialogCoverDisplaySelection(
            onConfirm = {
                viewModel.saveCoverDisplayMetrics(
                    containerSize
                )
            },
            onDismiss = { viewModel.dismissCoverThemeDialog() },
            dialogTitle = stringResource(id = R.string.cover_screen_dialog_title),
            confirmText = stringResource(id = R.string.yes),
            action2Text = stringResource(id = R.string.no),
            descriptionText = stringResource(id = R.string.cover_dialog_description)
        )
    }
    if (showClearDataDialog) {
        DialogClearDataConfirmation(
            onConfirm = { viewModel.confirmClearData() },
            onDismiss = { viewModel.dismissClearDataDialog() },
            dialogTitle = stringResource(id = R.string.clear_data_dialog_title),
            confirmText = stringResource(id = R.string.confirm),
            descriptionText = stringResource(id = R.string.clear_data_dialog_description)
        )
    }
    if (showResetSettingsDialog) {
        DialogResetSettingsConfirmation(
            onConfirm = { viewModel.confirmResetSettings() },
            onDismiss = { viewModel.dismissResetSettingsDialog() },
            dialogTitle = stringResource(id = R.string.reset_settings_dialog_title),
            confirmText = stringResource(id = R.string.confirm),
            descriptionText = stringResource(id = R.string.reset_settings_dialog_description)
        )
    }
    if (showLanguageDialog && Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        DialogLanguageSelection(
            availableLanguages = availableLanguages,
            currentLanguageTag = selectedLanguageTagInDialog,
            onLanguageSelected = { tag -> viewModel.onLanguageSelectedInDialog(tag) },
            onDismiss = { viewModel.dismissLanguageDialog() },
            onConfirm = { viewModel.applySelectedLanguage() },
            dialogTitle = stringResource(id = R.string.language),
            confirmText = stringResource(id = R.string.ok)
        )
    }

    if (showDateTimeFormatDialog) {
        DialogDateTimeFormatSelection(
            availableDateFormats = availableDateFormats,
            currentDateFormatPattern = selectedDateFormatInDialog,
            currentTimeFormatPattern = selectedTimeFormatInDialog,
            onDateFormatSelected = { pattern -> viewModel.onDateFormatSelectedInDialog(pattern) },
            onTimeFormatSelected = { pattern -> viewModel.onTimeFormatSelectedInDialog(pattern) },
            onDismiss = { viewModel.dismissDateTimeFormatDialog() },
            onConfirm = { viewModel.applySelectedDateTimeFormats() },
            systemTimePattern = systemTimePattern,
            twentyFourHourTimePattern = twentyFourHourTimePattern,
            twelveHourTimePattern = twelveHourTimePattern
        )
    }

    if (showVersionDialog) {
        DialogVersionNumber(
            onDismiss = { viewModel.dismissVersionDialog() },
            dialogTitle = stringResource(id = R.string.version),
            confirmText = stringResource(id = R.string.more_infos),
            appString = stringResource(id = R.string.app_version),
            appVersion = appVersion,
            xenonUiString = stringResource(id = R.string.xenon_ui_version),
            xenonUIVersion = xenonUIVersion,
            xenonCommonsString = stringResource(id = R.string.xenon_commons_version),
            xenonCommonsVersion = xenonCommonsVersion
        )
    }
    if (showSignOutDialog) {
        DialogSignOut(
            onConfirm = onConfirmSignOut,
            onDismiss = { viewModel.dismissSignOutDialog() },
            dialogTitle = stringResource(id = R.string.sign_out),
            confirmText = stringResource(id = R.string.confirm),
            descriptionText = stringResource(id = R.string.sign_out_description)
        )
    }
    }
}
