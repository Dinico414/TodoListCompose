package com.xenonware.todolist.ui.theme

import android.content.res.Configuration
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import com.google.accompanist.systemuicontroller.rememberSystemUiController
import com.xenon.mylibrary.res.LocalSettingsDefaults
import com.xenon.mylibrary.res.SettingsDefaults
import com.xenon.mylibrary.theme.LocalCoverMode
import com.xenonware.todolist.viewmodel.LayoutType

@Composable
fun ScreenEnvironment(
    themePreference: Int,
    coverTheme: Boolean,
    blackedOutModeEnabled: Boolean,
    content: @Composable (layoutType: LayoutType, isLandscape: Boolean) -> Unit
) {
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val useDynamicColor = true

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val screenWidth = this.maxWidth
        val screenHeight = this.maxHeight
        val dimensionForLayout = if (isLandscape) screenHeight else screenWidth

        val layoutType = when {
            coverTheme -> LayoutType.COVER
            dimensionForLayout < 320.dp -> LayoutType.SMALL
            dimensionForLayout < 600.dp -> LayoutType.COMPACT
            dimensionForLayout < 840.dp -> LayoutType.MEDIUM
            else -> LayoutType.EXPANDED
        }

        val appIsDarkTheme = when {
            layoutType == LayoutType.COVER -> true
            else -> when (themePreference) {
                0 -> false
                1 -> true
                else -> isSystemInDarkTheme()
            }
        }

        XenonTheme(
            darkTheme = appIsDarkTheme,
            useBlackedOutDarkTheme = appIsDarkTheme && blackedOutModeEnabled,
            dynamicColor = useDynamicColor
        ) {
            @Suppress("DEPRECATION") val systemUiController = rememberSystemUiController()
            val view = LocalView.current

            val systemBarColor = Color.Transparent
            val darkIconsForSystemBars =
                layoutType != LayoutType.COVER && !appIsDarkTheme

            if (!view.isInEditMode) {
                SideEffect {
                    systemUiController.setStatusBarColor(
                        color = systemBarColor, darkIcons = darkIconsForSystemBars
                    )
                    systemUiController.setNavigationBarColor(
                        color = Color.Transparent,
                        darkIcons = darkIconsForSystemBars,
                        navigationBarContrastEnforced = false
                    )
                }
            }
            // Single origin of the cover flag: every downstream screen/build-block reads it
            // through `LocalCoverMode` instead of threading a `coverMode` boolean down the tree.
            // `SettingsDefaults` is provided here as the one opt-in hook for app-wide tile styling
            // overrides; passing no arguments keeps the Xenon-Commons defaults, which is why items
            // files no longer declare any of these values.
            CompositionLocalProvider(
                LocalCoverMode provides (layoutType == LayoutType.COVER),
                LocalSettingsDefaults provides SettingsDefaults(),
            ) {
                content(layoutType, isLandscape)
            }
        }
    }
}