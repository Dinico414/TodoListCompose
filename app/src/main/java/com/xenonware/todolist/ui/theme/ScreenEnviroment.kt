package com.xenonware.todolist.ui.theme

import android.content.res.Configuration
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import com.google.accompanist.systemuicontroller.rememberSystemUiController
import com.xenon.mylibrary.theme.CoverTokens
import com.xenon.mylibrary.theme.DefaultCoverTokens
import com.xenon.mylibrary.theme.LayoutType
import com.xenon.mylibrary.theme.ProvideCoverMode
import com.xenon.mylibrary.theme.resolveLayoutType

/**
 * Todo's theme host.
 *
 * The size-class breakpoints, cover palette and the cover overrides for
 * [com.xenon.mylibrary.res.SettingsDefaults] come from Xenon-Commons ([resolveLayoutType] and
 * [ProvideCoverMode]); Todo only contributes what is genuinely app-specific here — its own
 * [XenonTheme] (extended palette, `LocalIsDarkTheme`) — mirroring how Notes is wired.
 */
@Composable
fun ScreenEnvironment(
    themePreference: Int,
    coverTheme: Boolean,
    blackedOutModeEnabled: Boolean,
    useDynamicColor: Boolean = true,
    coverTokens: CoverTokens = DefaultCoverTokens,
    content: @Composable (layoutType: LayoutType, isLandscape: Boolean) -> Unit
) {
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val screenWidth = this.maxWidth
        val screenHeight = this.maxHeight
        val dimensionForLayout = if (isLandscape) screenHeight else screenWidth

        val layoutType = resolveLayoutType(dimensionForLayout, coverTheme)
        val isCoverMode = layoutType == LayoutType.COVER

        val appIsDarkTheme = when {
            isCoverMode -> true
            else -> when (themePreference) {
                0 -> false
                1 -> true
                else -> isSystemInDarkTheme()
            }
        }

        XenonTheme(
            darkTheme = appIsDarkTheme,
            useBlackedOutDarkTheme = appIsDarkTheme && blackedOutModeEnabled,
            isCoverMode = isCoverMode,
            dynamicColor = useDynamicColor,
        ) {
            @Suppress("DEPRECATION") val systemUiController = rememberSystemUiController()
            val view = LocalView.current

            val darkIconsForSystemBars = !isCoverMode && !appIsDarkTheme

            if (!view.isInEditMode) {
                SideEffect {
                    systemUiController.setStatusBarColor(
                        color = Color.Transparent, darkIcons = darkIconsForSystemBars
                    )
                    systemUiController.setNavigationBarColor(
                        color = Color.Transparent,
                        darkIcons = darkIconsForSystemBars,
                        navigationBarContrastEnforced = false
                    )
                }
            }

            // Single origin of the cover flag: every downstream screen reads it through
            // `LocalCoverMode` instead of threading a `coverMode` boolean down the tree.
            ProvideCoverMode(isCoverMode = isCoverMode, coverTokens = coverTokens) {
                content(layoutType, isLandscape)
            }
        }
    }
}
