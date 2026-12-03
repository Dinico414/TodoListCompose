package com.xenonware.todolist.viewmodel.classes

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Splitscreen
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import com.xenon.mylibrary.R
import com.xenon.mylibrary.res.LocalSettingsDefaults
import com.xenon.mylibrary.res.SettingsGoogleTile
import com.xenon.mylibrary.res.SettingsGroup
import com.xenon.mylibrary.res.SettingsSwitchMenuTile
import com.xenon.mylibrary.res.SettingsSwitchTile
import com.xenon.mylibrary.res.SettingsTile
import com.xenon.mylibrary.res.resolved
import com.xenonware.todolist.R.string
import com.xenonware.todolist.presentation.sign_in.GoogleAuthUiClient
import com.xenonware.todolist.presentation.sign_in.SignInState
import com.xenonware.todolist.viewmodel.SettingsViewModel


@Composable
fun SettingsItems(
    viewModel: SettingsViewModel,
    currentThemeTitle: String,
    applyCoverTheme: Boolean,
    coverThemeEnabled: Boolean,
    currentLanguage: String,
    currentFormat: String,
    appVersion: String,
    onNavigateToDeveloperOptions: () -> Unit,
    state: SignInState,
    googleAuthUiClient: GoogleAuthUiClient,
    onSignInClick: () -> Unit,
    onSignOutClick: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val blackedOutEnabled by viewModel.blackedOutModeEnabled.collectAsState()
    val developerModeEnabled by viewModel.developerModeEnabled.collectAsState()
    val spannedUiEnabled by viewModel.spannedUiEnabled.collectAsState()
    val userData by lazy { googleAuthUiClient.getSignedInUser() }
    val deviceConfig = com.xenon.mylibrary.theme.LocalDeviceConfig.current

    val (_, _, _, outerGroupSpacing, _, _, tileSubtitleColor) =
        LocalSettingsDefaults.current.resolved()

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(outerGroupSpacing),
    ) {
        SettingsGroup {
            item {
                SettingsGoogleTile(
                    title = if (state.isSignInSuccessful) userData?.username ?: "Signed in" else stringResource(string.sign_in_with_google),
                    subtitle = if (state.isSignInSuccessful) userData?.email else null,
                    profilePictureUrl = userData?.profilePictureUrl,
                    noAccIcon = painterResource(R.drawable.ic_default_icon),
                    isSignedIn = state.isSignInSuccessful,
                    onClick = if (state.isSignInSuccessful) onSignOutClick else onSignInClick,
                    iconContentDescription = stringResource(string.profile_picture),
                    backgroundColor = Color.Transparent,
                )
            }
        }

        SettingsGroup {
            item {
                SettingsTile(
                    title = stringResource(string.theme),
                    subtitle = "${stringResource(string.current)} $currentThemeTitle",
                    onClick = { viewModel.onThemeSettingClicked() },
                    icon = { Icon(painterResource(R.drawable.ic_themes), null, tint = tileSubtitleColor) },
                )
            }
            item {
                SettingsSwitchTile(
                    title = stringResource(string.blacked_out),
                    subtitle = stringResource(string.blacked_out_description),
                    checked = blackedOutEnabled,
                    onCheckedChange = { viewModel.setBlackedOutEnabled(it) },
                    onClick = { viewModel.setBlackedOutEnabled(!blackedOutEnabled) },
                    icon = { Icon(painterResource(R.drawable.ic_blacked_out), null, tint = tileSubtitleColor) },
                )
            }
            item {
                SettingsSwitchMenuTile(
                    title = stringResource(string.cover_screen_mode),
                    subtitle = "${stringResource(string.selected_cover_screen)}\n(${if (applyCoverTheme) stringResource(string.active) else stringResource(string.inactive)})",
                    checked = coverThemeEnabled,
                    onCheckedChange = { viewModel.setCoverThemeEnabled(it) },
                    onClick = { viewModel.onCoverThemeClicked() },
                    icon = { Icon(painterResource(R.drawable.ic_cover_screen), null, tint = tileSubtitleColor) },
                )
            }

            if (deviceConfig.isSurfaceDuo) {
                item {
                    SettingsSwitchTile(
                        title = stringResource(string.spanned_ui),
                        subtitle = stringResource(string.spanned_ui_description),
                        checked = spannedUiEnabled,
                        onCheckedChange = { viewModel.setSpannedUiEnabled(it) },
                        onClick = { viewModel.setSpannedUiEnabled(!spannedUiEnabled) },
                        icon = {
                            Icon(
                                imageVector = Icons.Rounded.Splitscreen,
                                stringResource(string.spanned_ui),
                                modifier = Modifier.rotate(90f),
                                tint = tileSubtitleColor
                            )
                        },
                    )
                }
            }
        }

        SettingsGroup {
            item {
                SettingsTile(
                    title = stringResource(string.language),
                    subtitle = "${stringResource(string.current)} $currentLanguage",
                    onClick = { viewModel.onLanguageSettingClicked(context) },
                    icon = {
                        Icon(
                            painterResource(R.drawable.ic_language),
                            null,
                            tint = tileSubtitleColor
                        )
                    },
                )

                LaunchedEffect(Unit) { viewModel.updateCurrentLanguage() }
            }
            item {
                SettingsTile(
                    title = stringResource(string.date_time_format),
                    subtitle = "${stringResource(string.current)} $currentFormat",
                    onClick = { viewModel.onTimeFormatClicked() },
                    icon = {
                        Icon(
                            painterResource(R.drawable.ic_time),
                            stringResource(string.time_format),
                            tint = tileSubtitleColor
                        )
                    },
                )
            }
        }

        // --- system ---
        SettingsGroup {
            item {
                SettingsTile(
                    title = stringResource(string.clear_data),
                    subtitle = stringResource(string.clear_data_description),
                    onClick = {
                        viewModel.onClearDataClicked(); haptic.performHapticFeedback(
                        HapticFeedbackType.LongPress
                    )
                    },
                    icon = { Icon(painterResource(R.drawable.ic_reset), null, tint = tileSubtitleColor) },
                )
            }
            item {
                SettingsTile(
                    title = stringResource(string.reset_settings),
                    subtitle = stringResource(string.reset_all_settings_description),
                    onClick = {
                        viewModel.onResetSettingsClicked(); haptic.performHapticFeedback(
                        HapticFeedbackType.LongPress
                    )
                    },
                    icon = {
                        Icon(
                            painterResource(R.drawable.ic_reset_settings),
                            null,
                            tint = tileSubtitleColor
                        )
                    },
                )
            }
            item {
                SettingsTile(
                    title = stringResource(string.version),
                    subtitle = "v $appVersion" + if (developerModeEnabled) " (${stringResource(string.developer)})" else "",
                    onClick = { viewModel.onInfoTileClicked() },
                    onLongClick = { viewModel.openImpressum(context) },
                    icon = { Icon(painterResource(R.drawable.ic_info), null, tint = tileSubtitleColor) },
                )
            }
        }

        SettingsGroup {
            item {
                SettingsTile(
                    title = stringResource(string.buy_me_a_coffee),
                    subtitle = stringResource(string.buy_me_a_coffee_description, stringResource(string.app_name)),
                    onClick = {
                        val intent =
                            Intent(Intent.ACTION_VIEW, "https://www.buymeacoffee.com/xenonware".toUri())
                        context.startActivity(intent)
                    },
                    icon = {
                        Icon(
                            painterResource(R.drawable.ic_buy_me_a_coffee),
                            null,
                            tint = tileSubtitleColor
                        )
                    },
                    showTrailingIcon = true,
                )
            }
        }

        // --- dev ---
        if (developerModeEnabled) {
            SettingsGroup {
                item {
                    SettingsTile(
                        title = stringResource(string.developer_options_title),
                        subtitle = stringResource(string.dev_settings_description),
                        onClick = onNavigateToDeveloperOptions,
                        icon = { Icon(painterResource(R.drawable.ic_developer), null, tint = tileSubtitleColor) },
                    )
                }
            }
        }
    }
}
