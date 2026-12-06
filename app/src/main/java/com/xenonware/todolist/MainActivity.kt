package com.xenonware.todolist

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import com.xenonware.todolist.data.SharedPreferenceManager
import com.xenonware.todolist.presentation.sign_in.GoogleAuthUiClient
import com.xenonware.todolist.presentation.sign_in.SignInEvent
import com.xenonware.todolist.presentation.sign_in.SignInViewModel
import com.xenonware.todolist.ui.layouts.todo.Todo
import com.xenonware.todolist.ui.theme.ScreenEnvironment
import com.xenonware.todolist.viewmodel.TaskViewModel
import kotlinx.coroutines.launch
import java.util.Locale

class MainActivity : ComponentActivity() {

    private val viewModel: TaskViewModel by viewModels()
    private val signInViewModel: SignInViewModel by viewModels {
        SignInViewModel.SignInViewModelFactory(application)
    }

    private lateinit var sharedPreferenceManager: SharedPreferenceManager

    private val googleAuthUiClient by lazy {
        GoogleAuthUiClient(
            context = applicationContext
        )
    }

    /**
     * Theme preferences are Compose state, not read-once fields.
     *
     * They used to be plain `var`s refreshed in `onResume` followed by `recreate()`. That rebuild
     * threw the whole composition away, so any palette cross-fade had no previous colours to
     * animate from — the new Activity simply appeared in the new theme. Holding them as state lets
     * the change happen inside the *same* composition, which is what makes the fade visible.
     */
    private val themePreferenceState = mutableStateOf(0)
    private val blackedOutModeState = mutableStateOf(false)
    private val coverThemeEnabledState = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        sharedPreferenceManager = SharedPreferenceManager(applicationContext)

        // Seed the delegate once for the cold start only. Subsequent in-app changes are handled in
        // Compose and must NOT call setDefaultNightMode, because that recreates the Activity.
        updateAppCompatDelegateTheme(sharedPreferenceManager.theme)

        themePreferenceState.value = sharedPreferenceManager.theme
        blackedOutModeState.value = sharedPreferenceManager.blackedOutModeEnabled
        coverThemeEnabledState.value = sharedPreferenceManager.coverThemeEnabled

        setContent {
            val currentContext = LocalContext.current
            val currentContainerSize = LocalWindowInfo.current.containerSize
            val applyCoverTheme = remember(currentContainerSize, coverThemeEnabledState.value) {
                sharedPreferenceManager.isCoverThemeApplied(currentContainerSize)
            }

            LaunchedEffect(Unit) {
                signInViewModel.signInEvent.collect { event ->
                    if (event is SignInEvent.SignedInSuccessfully) {
                        viewModel.onSignedIn()
                    }
                }
            }
            ScreenEnvironment(
                themePreference = themePreferenceState.value,
                coverTheme = applyCoverTheme,
                blackedOutModeEnabled = blackedOutModeState.value
            ) { layoutType, isLandscape ->
                Todo(
                    viewModel = viewModel,
                    layoutType = layoutType,
                    isLandscape = isLandscape,
                    onOpenSettings = {
                        val intent = Intent(currentContext, SettingsActivity::class.java)
                        currentContext.startActivity(intent)
                    },
                    appSize = currentContainerSize,
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        lifecycleScope.launch {
            val user = googleAuthUiClient.getSignedInUser()
            val isSignedIn = user != null
            val wasSignedIn = sharedPreferenceManager.isUserLoggedIn

            sharedPreferenceManager.isUserLoggedIn = isSignedIn
            signInViewModel.updateSignInState(isSignedIn)

            if (isSignedIn) {
                viewModel.onSignedIn()
            } else if (wasSignedIn) {
                viewModel.onSignedOut()
            }
        }

        // Push the current preferences into the Compose state that `setContent` reads. No
        // `recreate()`: the colour change is applied in place so it can cross-fade.
        //
        // `updateAppCompatDelegateTheme` is deliberately NOT called here. It maps to
        // `AppCompatDelegate.setDefaultNightMode`, which recreates the Activity and would both
        // defeat the animation and double-apply the theme.
        themePreferenceState.value = sharedPreferenceManager.theme
        coverThemeEnabledState.value = sharedPreferenceManager.coverThemeEnabled
        blackedOutModeState.value = sharedPreferenceManager.blackedOutModeEnabled
    }

    override fun attachBaseContext(newBase: Context) {
        var context = newBase
        val prefs = SharedPreferenceManager(newBase)
        val savedTag = prefs.languageTag
        if (savedTag.isNotEmpty() && Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            val locale = Locale.forLanguageTag(savedTag)
            Locale.setDefault(locale)
            val config = Configuration(newBase.resources.configuration)
            config.setLocale(locale)
            config.setLayoutDirection(locale)
            context = newBase.createConfigurationContext(config)
        }
        super.attachBaseContext(ContextWrapper(context))
    }

    private fun updateAppCompatDelegateTheme(themePref: Int) {
        if (themePref >= 0 && themePref < sharedPreferenceManager.themeFlag.size) {
            AppCompatDelegate.setDefaultNightMode(sharedPreferenceManager.themeFlag[themePref])
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
        }
    }
}

