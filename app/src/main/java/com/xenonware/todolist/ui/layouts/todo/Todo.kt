@file:Suppress("AssignedValueIsNeverRead")

package com.xenonware.todolist.ui.layouts.todo

import android.annotation.SuppressLint
import android.app.Application
import android.content.SharedPreferences
import android.text.format.DateFormat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.xenon.mylibrary.ActivityScreen
import com.xenon.mylibrary.DrawerMode
import com.xenon.mylibrary.rememberAdaptiveDrawerState
import com.xenon.mylibrary.res.FloatingToolbarContent
import com.xenon.mylibrary.res.GoogleProfilBorder
import com.xenon.mylibrary.res.GoogleProfilePicture
import com.xenon.mylibrary.res.SpannedModeFAB
import com.xenon.mylibrary.res.ToolbarSlot
import com.xenon.mylibrary.res.XenonDialog
import com.xenon.mylibrary.res.XenonSnackbar
import com.xenon.mylibrary.theme.DeviceConfigProvider
import com.xenon.mylibrary.theme.LocalCoverMode
import com.xenon.mylibrary.theme.LocalDeviceConfig
import com.xenon.mylibrary.theme.QuicksandTitleVariable
import com.xenon.mylibrary.values.ExtraLargePadding
import com.xenon.mylibrary.values.LargestPadding
import com.xenon.mylibrary.values.LargestSpacing
import com.xenon.mylibrary.values.MediumLargePadding
import com.xenon.mylibrary.values.MediumPadding
import com.xenon.mylibrary.values.NoCornerRadius
import com.xenon.mylibrary.values.NoSpacing
import com.xenon.mylibrary.values.SmallPadding
import com.xenon.mylibrary.values.SmallSpacing
import com.xenonware.todolist.R
import com.xenonware.todolist.data.SharedPreferenceManager
import com.xenonware.todolist.presentation.sign_in.GoogleAuthUiClient
import com.xenonware.todolist.presentation.sign_in.SignInViewModel
import com.xenonware.todolist.ui.res.DialogCreateRenameList
import com.xenonware.todolist.ui.res.DialogDeleteListConfirm
import com.xenonware.todolist.ui.res.DialogTaskItemFiltering
import com.xenonware.todolist.ui.res.DialogTaskItemSorting
import com.xenonware.todolist.ui.res.TaskItemCell
import com.xenonware.todolist.ui.res.TaskSheet
import com.xenonware.todolist.ui.res.TodoListContent
import com.xenonware.todolist.ui.theme.LocalIsDarkTheme
import com.xenonware.todolist.ui.theme.extendedMaterialColorScheme
import com.xenonware.todolist.viewmodel.LayoutType
import com.xenonware.todolist.viewmodel.SnackbarEvent
import com.xenonware.todolist.viewmodel.TaskEditingViewModel
import com.xenonware.todolist.viewmodel.TaskViewModel
import com.xenonware.todolist.viewmodel.TodoViewModel
import com.xenonware.todolist.viewmodel.TodoViewModelFactory
import com.xenonware.todolist.viewmodel.classes.TaskItem
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import sh.calvin.reorderable.DragGestureDetector
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import java.util.Calendar
import java.util.Locale
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.milliseconds

private val DrawerWidth = 360.dp
private val RailWidth = 72.dp

@SuppressLint("ConfigurationScreenWidthHeight")
@Composable
fun Todo(
    viewModel: TaskViewModel = viewModel(),
    layoutType: LayoutType = LayoutType.SMALL,
    isLandscape: Boolean = false,
    onOpenSettings: () -> Unit,
    appSize: IntSize,
) {
    DeviceConfigProvider(appSize = appSize) {
        val isCoverMode = LocalCoverMode.current

        // ============================================================================
        // 1. Device, Screen & Layout Configuration
        // ============================================================================
        var backProgress by remember { mutableFloatStateOf(0f) }
        val context = LocalContext.current
        val sharedPreferenceManager = remember { SharedPreferenceManager(context) }

        // ============================================================================
        // 2. ViewModel & Application Context
        // ============================================================================
        val application = LocalContext.current.applicationContext as Application
        val todoViewModel: TodoViewModel = viewModel(
            factory = TodoViewModelFactory(application, viewModel)
        )
        val taskEditingViewModel: TaskEditingViewModel = viewModel()
        val haptic = LocalHapticFeedback.current
        var showUnsavedChangesDialog by remember { mutableStateOf(false) }

        // ============================================================================
        // 3. Currently Editing Task (shared state)
        // ============================================================================
        var showDatePicker by rememberSaveable { mutableStateOf(false) }
        var showTimePicker by rememberSaveable { mutableStateOf(false) }
        val showTaskSheet by viewModel.showTaskSheet.collectAsStateWithLifecycle()
        val editingTask by viewModel.editingTask.collectAsStateWithLifecycle()
        var textState by rememberSaveable { mutableStateOf("") }
        var selectedDueDateMillis by rememberSaveable { mutableStateOf<Long?>(null) }
        var selectedDueTimeHour by rememberSaveable { mutableStateOf<Int?>(null) }
        var selectedDueTimeMinute by rememberSaveable { mutableStateOf<Int?>(null) }

        // ============================================================================
        // 4. Controls / Triggers
        // ============================================================================
        var saveTrigger by remember { mutableStateOf(false) }

        // ============================================================================
        // 5. UI / Navigation / Interaction State
        // ============================================================================
        val isDarkTheme = LocalIsDarkTheme.current
        var isSearchActive by rememberSaveable { mutableStateOf(false) }

        val dismissAction = {
            viewModel.hideTaskSheet()
            isSearchActive = false
            viewModel.setSearchQuery("")
            taskEditingViewModel.clearAllStates(todoViewModel.selectedDrawerItemId.value)
        }

        val hasUnsavedChanges = {
            val originalTask = editingTask
            val vmTitle = taskEditingViewModel.taskTitle.value
            val vmDescription = taskEditingViewModel.description.value
            val vmPriority = taskEditingViewModel.priority.value
            val vmListId = taskEditingViewModel.listId.value
            val vmIsOffline = taskEditingViewModel.isOffline.value
            val vmDate = taskEditingViewModel.dueDateMillis.value
            val vmHour = taskEditingViewModel.dueTimeHour.value
            val vmMinute = taskEditingViewModel.dueTimeMinute.value
            val vmSteps = taskEditingViewModel.steps.value

            if (originalTask == null) {
                vmTitle.isNotBlank() || vmDescription.isNotBlank() || vmSteps.any { it.text.isNotBlank() }
            } else {
                originalTask.task != vmTitle.trim() ||
                        (originalTask.description ?: "") != vmDescription.trim() ||
                        originalTask.priority != vmPriority ||
                        originalTask.listId != vmListId ||
                        originalTask.isOffline != vmIsOffline ||
                        originalTask.dueDateMillis != vmDate ||
                        originalTask.dueTimeHour != vmHour ||
                        originalTask.dueTimeMinute != vmMinute ||
                        originalTask.steps != vmSteps
            }
        }

        val handleDismissRequest = {
            if (hasUnsavedChanges()) {
                backProgress = 0f
                showUnsavedChangesDialog = true
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            } else {
                dismissAction()
            }
        }

        val onEditItem: (TaskItem) -> Unit = { itemToEdit ->
            taskEditingViewModel.setFromTask(itemToEdit)
            viewModel.showTaskSheetForEdit(itemToEdit)
        }

        val onAddNewTask = {
            taskEditingViewModel.clearAllStates(todoViewModel.selectedDrawerItemId.value)
            viewModel.showTaskSheetForNewTask()
        }

        val hazeState = rememberHazeState()
        val screenHazeState = rememberHazeState()
        var showSortDialog by remember { mutableStateOf(false) }
        var showFilterDialog by remember { mutableStateOf(false) }
        val scope = rememberCoroutineScope()
        val snackbarHostState = remember { SnackbarHostState() }
        val lazyListState = rememberLazyListState()

        // ============================================================================
        // 6. ViewModel-derived / List & Search State
        // ============================================================================
        val selectedListId by todoViewModel.selectedDrawerItemId
        val todoItemsWithHeaders = viewModel.taskItems
        val currentSearchQuery by viewModel.searchQuery.collectAsState()

        // ============================================================================
        // 7. Theme & Blackout Mode
        // ============================================================================
        val isBlackedOut by produceState(
            initialValue = sharedPreferenceManager.blackedOutModeEnabled && isDarkTheme
        ) {
            val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
                if (key == "blacked_out_mode_enabled") {
                    value = sharedPreferenceManager.blackedOutModeEnabled
                }
            }
            sharedPreferenceManager.sharedPreferences.registerOnSharedPreferenceChangeListener(
                listener
            )
            awaitDispose {
                sharedPreferenceManager.sharedPreferences.unregisterOnSharedPreferenceChangeListener(
                    listener
                )
            }
        }

        // ============================================================================
        // 8. Authentication & Google Sign-in
        // ============================================================================
        val googleAuthUiClient = remember {
            GoogleAuthUiClient(
                context = context.applicationContext
            )
        }
        val signInViewModel: SignInViewModel = viewModel()
        val state by signInViewModel.state.collectAsStateWithLifecycle()
        val userData = googleAuthUiClient.getSignedInUser()

        // ============================================================================
        // 9. Snackbar & Undo Strings
        // ============================================================================
        val undoActionLabel = stringResource(R.string.undo)
        val deletedTaskSnackbar = stringResource(R.string.deleted_task)

        // ============================================================================
        // 10. Side Effects / LaunchedEffect blocks
        // ============================================================================
        LaunchedEffect(selectedListId) {
            viewModel.currentSelectedListId = selectedListId
        }

        LaunchedEffect(showTaskSheet, editingTask) {
            if (showTaskSheet) {
                isSearchActive = false
                if (editingTask != null) {
                    taskEditingViewModel.setFromTask(editingTask!!)
                }
            }
        }

        LaunchedEffect(Unit) {
            viewModel.snackbarEvent.collectLatest { event ->
                when (event) {
                    is SnackbarEvent.ShowUndoDeleteSnackbar -> {
                        val result = snackbarHostState.showSnackbar(
                            message = "$deletedTaskSnackbar\n${event.taskItem.task}",
                            actionLabel = undoActionLabel,
                            duration = SnackbarDuration.Long
                        )
                        if (result == SnackbarResult.ActionPerformed) {
                            viewModel.undoRemoveItem()
                        } else {
                            viewModel.confirmRemoveItem()
                        }
                    }
                }
            }
        }

        Box(modifier = Modifier.fillMaxSize()) {
            // ========================================================================
            // 11. Dialog Haze Backdrop
            // ========================================================================
            val isAnyDialogOpen = showSortDialog || showFilterDialog ||
                    todoViewModel.showAddListDialog || todoViewModel.showRenameListDialog || todoViewModel.showConfirmDeleteDialog ||
                    showUnsavedChangesDialog

            val dialogHazeProgress by animateFloatAsState(
                targetValue = if (isAnyDialogOpen) 1f else 0f,
                animationSpec = tween(durationMillis = 300, easing = EaseOut),
                label = "dialogHazeProgress"
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (isAnyDialogOpen || dialogHazeProgress > 0f) Modifier.hazeSource(screenHazeState)
                        else Modifier
                    )
            ) {
                if (isCoverMode) {
                    // ================================================================
                    // 12. Cover / Foldable Presentation
                    // ================================================================
                    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

                    LaunchedEffect(drawerState.isClosed) {
                        if (drawerState.isClosed) {
                            todoViewModel.clearAllSelections()
                        }
                    }

                    LaunchedEffect(drawerState.isOpen) {
                        todoViewModel.drawerOpenFlow.emit(drawerState.isOpen)
                    }

                    ModalNavigationDrawer(
                        drawerContent = {
                            TodoListContent(
                                viewModel = todoViewModel,
                                layoutType = LayoutType.COVER,
                                signInViewModel = signInViewModel,
                                googleAuthUiClient = googleAuthUiClient,
                                onDrawerItemClicked = { _ ->
                                    scope.launch { drawerState.close() }
                                }
                            )
                        }, drawerState = drawerState
                    ) {
                        // The Scaffold keeps the bottom bar, but no longer hosts the snackbar: that
                        // is handed to ActivityScreen below so it renders inside the content pane —
                        // centred, capped in width, and lifted clear of the floating toolbar. A
                        // window-level host spanned the whole window.
                        Scaffold(
                            bottomBar = {
                                FloatingToolbarContent(
                                    hazeState = hazeState,
                                    onSearchQueryChanged = { newQuery ->
                                        viewModel.setSearchQuery(newQuery)
                                    },
                                    currentSearchQuery = currentSearchQuery,
                                    lazyListState = lazyListState,
                                    allowToolbarScrollBehavior = true,
                                    isSelectedColor = extendedMaterialColorScheme.inverseErrorContainer,
                                    selectedNoteIds = emptyList(),
                                    onClearSelection = { },
                                    isAddModeActive = false,
                                    onAddModeToggle = {
                                        onAddNewTask()
                                    },
                                    isSearchActive = isSearchActive,
                                    onIsSearchActiveChange = { isSearchActive = it },
                                    defaultContent = { iconsAlphaDuration, showActionIconsExceptSearch ->
                                        Row {
                                            val iconAlphaTarget = if (isSearchActive) 0f else 1f

                                            val sortIconAlpha by animateFloatAsState(
                                                targetValue = iconAlphaTarget, animationSpec = tween(
                                                    durationMillis = iconsAlphaDuration,
                                                    delayMillis = if (isSearchActive) 0 else 0
                                                ), label = "SortIconAlpha"
                                            )
                                            IconButton(
                                                onClick = { showSortDialog = true },
                                                modifier = Modifier.alpha(sortIconAlpha),
                                                enabled = !isSearchActive && showActionIconsExceptSearch
                                            ) {
                                                Icon(
                                                    Icons.Rounded.SortByAlpha,
                                                    contentDescription = stringResource(R.string.sort_tasks_description),
                                                    tint = colorScheme.onSurface
                                                )
                                            }

                                            val filterIconAlpha by animateFloatAsState(
                                                targetValue = iconAlphaTarget, animationSpec = tween(
                                                    durationMillis = iconsAlphaDuration,
                                                    delayMillis = if (isSearchActive) 100 else 0
                                                ), label = "FilterIconAlpha"
                                            )
                                            IconButton(
                                                onClick = { showFilterDialog = true },
                                                modifier = Modifier.alpha(filterIconAlpha),
                                                enabled = !isSearchActive && showActionIconsExceptSearch
                                            ) {
                                                Icon(
                                                    Icons.Rounded.FilterAlt,
                                                    contentDescription = stringResource(R.string.filter_tasks_description),
                                                    tint = colorScheme.onSurface
                                                )
                                            }

                                            val settingsIconAlpha by animateFloatAsState(
                                                targetValue = iconAlphaTarget, animationSpec = tween(
                                                    durationMillis = iconsAlphaDuration,
                                                    delayMillis = if (isSearchActive) 200 else 0
                                                ), label = "SettingsIconAlpha"
                                            )
                                            IconButton(
                                                onClick = onOpenSettings,
                                                modifier = Modifier.alpha(settingsIconAlpha),
                                                enabled = !isSearchActive && showActionIconsExceptSearch
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Settings,
                                                    contentDescription = stringResource(R.string.settings),
                                                    tint = colorScheme.onSurface
                                                )
                                            }
                                        }
                                    },
                                    contentOverride = if (showTaskSheet) {
                                        @Composable {
                                            TodoDueDateRow(
                                                selectedDueDateMillis = selectedDueDateMillis,
                                                selectedDueTimeHour = selectedDueTimeHour,
                                                selectedDueTimeMinute = selectedDueTimeMinute,
                                                onShowDatePicker = { showDatePicker = true },
                                                onShowTimePicker = { showTimePicker = true },
                                                onClearDate = { selectedDueDateMillis = null },
                                                onClearTime = {
                                                    selectedDueTimeHour = null
                                                    selectedDueTimeMinute = null
                                                },
                                            )
                                        }
                                    } else null,
                                    fabOverride = if (showTaskSheet) {
                                        @Composable {
                                            TodoSaveFab(
                                                taskEditingViewModel = taskEditingViewModel,
                                                onSave = { saveTrigger = true },
                                            )
                                        }
                                    } else null,
                                )
                            },
                        ) { scaffoldPadding ->
                            val coverScreenBackgroundColor = Color.Black
                            val coverScreenContentColor = Color.White

                            ActivityScreen(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding()
                                    .hazeSource(hazeState)
                                    .onSizeChanged { },
                                titleText = stringResource(id = R.string.app_name),

                                snackbarHost = {
                                    SnackbarHost(hostState = snackbarHostState) { snackbarData ->
                                        XenonSnackbar(
                                            snackbarData = snackbarData,
                                            maxLines = 2
                                        )
                                    }
                                },

                                expandable = false,
                                screenBackgroundColor = coverScreenBackgroundColor,
                                contentBackgroundColor = coverScreenBackgroundColor,
                                appBarNavigationIconContentColor = coverScreenContentColor,
                                contentCornerRadius = NoCornerRadius,
                                navigationIconStartPadding = MediumPadding,
                                navigationIconPadding = if (state.isSignInSuccessful) SmallPadding else MediumPadding,
                                navigationIconSpacing = SmallSpacing,

                                navigationIcon = {
                                    Icon(
                                        Icons.Rounded.Menu,
                                        contentDescription = stringResource(R.string.open_navigation_menu),
                                        modifier = Modifier.size(24.dp)
                                    )
                                },

                                onNavigationIconClick = {
                                    scope.launch {
                                        if (drawerState.isClosed) drawerState.open() else drawerState.close()
                                    }
                                },
                                hasNavigationIconExtraContent = state.isSignInSuccessful,

                                navigationIconExtraContent = {
                                    if (state.isSignInSuccessful) {
                                        Box(contentAlignment = Alignment.Center) {
                                            GoogleProfilBorder(
                                                isSignedIn = true,
                                                modifier = Modifier.size(32.dp),
                                                strokeWidth = 2.5.dp
                                            )

                                            GoogleProfilePicture(
                                                noAccIcon = painterResource(id = R.drawable.default_icon),
                                                profilePictureUrl = userData?.profilePictureUrl,
                                                contentDescription = stringResource(R.string.profile_picture),
                                                modifier = Modifier.size(26.dp)
                                            )
                                        }
                                    }
                                },

                                actions = {},

                                // Cover hosts the bar in this Scaffold's own `bottomBar`, so
                                // `scaffoldPadding` already includes its height. The ActivityScreen
                                // padding is intentionally ignored here to avoid double-counting.
                                content = { _ ->
                                    TodoTaskList(
                                        viewModel = viewModel,
                                        todoItemsWithHeaders = todoItemsWithHeaders,
                                        currentSearchQuery = currentSearchQuery,
                                        lazyListState = lazyListState,
                                        onEditItem = onEditItem,
                                        contentPadding = scaffoldPadding,
                                    )
                                })

                            TodoTaskSheetBackHandler(
                                showTaskSheet = showTaskSheet,
                                onBackProgressChange = { backProgress = it },
                                onDismissRequest = handleDismissRequest,
                            )

                            TodoTaskSheetOverlay(
                                showTaskSheet = showTaskSheet,
                                backProgress = backProgress,
                                onDismissRequest = handleDismissRequest,
                                dismissAction = dismissAction,
                                viewModel = viewModel,
                                taskEditingViewModel = taskEditingViewModel,
                                editingTask = editingTask,
                                todoViewModel = todoViewModel,
                                isBlackedOut = isBlackedOut,
                                showDatePicker = showDatePicker,
                                showTimePicker = showTimePicker,
                                onShowDatePickerChange = { showDatePicker = it },
                                onShowTimePickerChange = { showTimePicker = it },
                                onTaskTitleChange = { textState = it },
                                saveTrigger = saveTrigger,
                                onSaveTriggerConsumed = { saveTrigger = false },
                                onSelectedDueDateMillisChange = { selectedDueDateMillis = it },
                                onSelectedDueTimeChange = { hour, minute ->
                                    selectedDueTimeHour = hour
                                    selectedDueTimeMinute = minute
                                },
                            )
                        }
                    }
                } else {
                    // ================================================================
                    // 13. Compact / Adaptive Presentation
                    // ================================================================
                    val deviceConfig = LocalDeviceConfig.current
                    val configuration = LocalConfiguration.current
                    val isCompact =
                        LocalDeviceConfig.current.isCommunicator || LocalDeviceConfig.current.isMindOne
                    val appHeight = configuration.screenHeightDp.dp

                    val isAppBarExpandable = when (layoutType) {
                        LayoutType.COVER -> false
                        LayoutType.SMALL -> false
                        LayoutType.COMPACT -> !isLandscape && !isCompact && appHeight >= 460.dp
                        LayoutType.MEDIUM -> true
                        LayoutType.EXPANDED -> true
                    }

                    val isSpannedUiEnabled by produceState(
                        initialValue = sharedPreferenceManager.spannedUiEnabled
                    ) {
                        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
                            if (key == "spanned_ui_enabled") {
                                value = sharedPreferenceManager.spannedUiEnabled
                            }
                        }
                        sharedPreferenceManager.sharedPreferences.registerOnSharedPreferenceChangeListener(
                            listener
                        )
                        awaitDispose {
                            sharedPreferenceManager.sharedPreferences.unregisterOnSharedPreferenceChangeListener(
                                listener
                            )
                        }
                    }

                    val spannedCapable = deviceConfig.isSpannedLandscape && isSpannedUiEnabled

                    val isLargeScreen =
                        (layoutType == LayoutType.MEDIUM || layoutType == LayoutType.EXPANDED) && (!deviceConfig.isSurfaceDuo || spannedCapable)

                    val drawerState = rememberAdaptiveDrawerState()

                    val isSplitNavigation = spannedCapable && drawerState.isPinned

                    // Landscape always uses the docked side rail. The toolbar lays the rail out
                    // itself when it is handed this flag, so the screen no longer hosts it in
                    // ActivityScreen's right sliver; phones get the same rail as tablets rather
                    // than a second presentation to maintain.
                    val useVerticalToolbar = isLandscape && !isSplitNavigation

                    LaunchedEffect(drawerState.isOpen) {
                        if (!drawerState.isOpen) {
                            todoViewModel.clearAllSelections()
                        }
                    }

                    LaunchedEffect(drawerState.isOpen) {
                        todoViewModel.drawerOpenFlow.emit(drawerState.isOpen)
                    }

                    val floatingToolbar: @Composable (ToolbarSlot) -> Unit = { slot ->
                        val bottomPaddingNavigationBar =
                            WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                        val imePaddingValues = WindowInsets.ime.asPaddingValues()
                        val imeHeight = imePaddingValues.calculateBottomPadding()

                        val targetBottomPadding =
                            remember(imeHeight, bottomPaddingNavigationBar, imePaddingValues) {
                                val calculatedPadding = if (imeHeight > bottomPaddingNavigationBar) {
                                    imeHeight + MediumLargePadding
                                } else {
                                    max(
                                        bottomPaddingNavigationBar, imePaddingValues.calculateTopPadding()
                                    ) + MediumLargePadding
                                }
                                max(calculatedPadding, 0.dp)
                            }

                        val animatedBottomPadding by animateDpAsState(
                            targetValue = targetBottomPadding, animationSpec = spring(
                                dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow
                            ), label = "bottomPaddingAnimation"
                        )

                        FloatingToolbarContent(
                            hazeState = hazeState,
                            onSearchQueryChanged = { newQuery ->
                                viewModel.setSearchQuery(newQuery)
                            },
                            currentSearchQuery = currentSearchQuery,
                            lazyListState = lazyListState,
                            allowToolbarScrollBehavior = !isAppBarExpandable,
                            isSelectedColor = extendedMaterialColorScheme.inverseErrorContainer,
                            selectedNoteIds = emptyList(),
                            onClearSelection = { },
                            isAddModeActive = false,
                            onAddModeToggle = {
                                onAddNewTask()
                            },
                            isSearchActive = isSearchActive,
                            onIsSearchActiveChange = { isSearchActive = it },
                            useVerticalToolbar = useVerticalToolbar,
                            railWidth = RailWidth,
                            slot = slot,
                            defaultContent = { iconsAlphaDuration, showActionIconsExceptSearch ->
                                val inRail = useVerticalToolbar && !deviceConfig.isSurfaceDuo
                                val iconAlphaTarget = if (isSearchActive && !inRail) 0f else 1f
                                val iconsEnabled =
                                    (inRail || !isSearchActive) && showActionIconsExceptSearch

                                @Composable
                                fun Actions() {
                                    val sortIconAlpha by animateFloatAsState(
                                        targetValue = iconAlphaTarget, animationSpec = tween(
                                            durationMillis = iconsAlphaDuration,
                                            delayMillis = if (isSearchActive && !inRail) 0 else 0
                                        ), label = "SortIconAlpha"
                                    )
                                    IconButton(
                                        onClick = { showSortDialog = true },
                                        modifier = Modifier.alpha(sortIconAlpha),
                                        enabled = iconsEnabled
                                    ) {
                                        Icon(
                                            Icons.Rounded.SortByAlpha,
                                            contentDescription = stringResource(R.string.sort_tasks_description),
                                            tint = colorScheme.onSurface
                                        )
                                    }

                                    val filterIconAlpha by animateFloatAsState(
                                        targetValue = iconAlphaTarget, animationSpec = tween(
                                            durationMillis = iconsAlphaDuration,
                                            delayMillis = if (isSearchActive && !inRail) 100 else 0
                                        ), label = "FilterIconAlpha"
                                    )
                                    IconButton(
                                        onClick = { showFilterDialog = true },
                                        modifier = Modifier.alpha(filterIconAlpha),
                                        enabled = iconsEnabled
                                    ) {
                                        Icon(
                                            Icons.Rounded.FilterAlt,
                                            contentDescription = stringResource(R.string.filter_tasks_description),
                                            tint = colorScheme.onSurface
                                        )
                                    }

                                    val settingsIconAlpha by animateFloatAsState(
                                        targetValue = iconAlphaTarget, animationSpec = tween(
                                            durationMillis = iconsAlphaDuration,
                                            delayMillis = if (isSearchActive && !inRail) 200 else 0
                                        ), label = "SettingsIconAlpha"
                                    )
                                    IconButton(
                                        onClick = onOpenSettings,
                                        modifier = Modifier.alpha(settingsIconAlpha),
                                        enabled = iconsEnabled
                                    ) {
                                        Icon(
                                            Icons.Rounded.Settings,
                                            contentDescription = stringResource(R.string.settings),
                                            tint = colorScheme.onSurface
                                        )
                                    }
                                }

                                if (inRail) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Actions()
                                    }
                                } else {
                                    Row { Actions() }
                                }
                            },
                            fabOverride = if (showTaskSheet) {
                                @Composable {
                                    TodoSaveFab(
                                        taskEditingViewModel = taskEditingViewModel,
                                        onSave = { saveTrigger = true },
                                    )
                                }
                            } else null,
                            isSpannedMode = spannedCapable,
                            fabOnLeftInSpannedMode = deviceConfig.fabOnLeft,
                            spannedModeHingeGap = deviceConfig.hingeGapDp,
                            spannedModeFab = {
                                SpannedModeFAB(
                                    hazeState = hazeState,
                                    onClick = deviceConfig.toggleFabSide,
                                    modifier = Modifier.padding(bottom = animatedBottomPadding),
                                )
                            },
                            contentOverride = if (showTaskSheet) {
                                @Composable {
                                    TodoDueDateRow(
                                        selectedDueDateMillis = selectedDueDateMillis,
                                        selectedDueTimeHour = selectedDueTimeHour,
                                        selectedDueTimeMinute = selectedDueTimeMinute,
                                        onShowDatePicker = { showDatePicker = true },
                                        onShowTimePicker = { showTimePicker = true },
                                        onClearDate = { selectedDueDateMillis = null },
                                        onClearTime = {
                                            selectedDueTimeHour = null
                                            selectedDueTimeMinute = null
                                        },
                                    )
                                }
                            } else null,
                        )
                    }

                    val taskSheetOverlay: @Composable () -> Unit = {
                        TodoTaskSheetOverlay(
                            showTaskSheet = showTaskSheet,
                            backProgress = backProgress,
                            onDismissRequest = handleDismissRequest,
                            dismissAction = dismissAction,
                            viewModel = viewModel,
                            taskEditingViewModel = taskEditingViewModel,
                            editingTask = editingTask,
                            todoViewModel = todoViewModel,
                            isBlackedOut = isBlackedOut,
                            showDatePicker = showDatePicker,
                            showTimePicker = showTimePicker,
                            onShowDatePickerChange = { showDatePicker = it },
                            onShowTimePickerChange = { showTimePicker = it },
                            onTaskTitleChange = { textState = it },
                            saveTrigger = saveTrigger,
                            onSaveTriggerConsumed = { saveTrigger = false },
                            onSelectedDueDateMillisChange = { selectedDueDateMillis = it },
                            onSelectedDueTimeChange = { hour, minute ->
                                selectedDueTimeHour = hour
                                selectedDueTimeMinute = minute
                            },
                            isLargeScreen = isLargeScreen,
                            isDrawerPinned = drawerState.isPinned,
                        )
                    }

                    // Was a bare `Scaffold` whose padding fed the list. The inset now arrives via
                    // `ActivityScreen`'s content lambda, so a Scaffold here would have nothing to
                    // contribute — and reading its padding as well would double-count the inset.
                    Box(modifier = Modifier.fillMaxSize()) {
                        ActivityScreen(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding()
                                .hazeSource(hazeState)
                                .onSizeChanged { _ ->
                                },

                            snackbarHost = {
                                SnackbarHost(hostState = snackbarHostState) { snackbarData ->
                                    XenonSnackbar(
                                        snackbarData = snackbarData,
                                        maxLines = 2
                                    )
                                }
                            },
                            titleText = stringResource(id = R.string.app_name),

                            expandable = isAppBarExpandable,

                            navigationIconStartPadding = MediumPadding,
                            navigationIconPadding = if (state.isSignInSuccessful) {
                                SmallPadding
                            } else {
                                MediumPadding
                            },
                            navigationIconSpacing = SmallSpacing,

                            navigationIcon = {
                                Icon(
                                    Icons.Rounded.Menu,
                                    contentDescription = stringResource(R.string.open_navigation_menu),
                                    modifier = Modifier.size(24.dp)
                                )
                            },
                            hasNavigationIconExtraContent = state.isSignInSuccessful,

                            navigationIconExtraContent = {
                                if (state.isSignInSuccessful) {
                                    Box(contentAlignment = Alignment.Center) {
                                        GoogleProfilBorder(
                                            isSignedIn = true,
                                            modifier = Modifier.size(32.dp),
                                            strokeWidth = 2.5.dp
                                        )

                                        GoogleProfilePicture(
                                            noAccIcon = painterResource(id = R.drawable.default_icon),
                                            profilePictureUrl = userData?.profilePictureUrl,
                                            contentDescription = stringResource(R.string.profile_picture),
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                }
                            },

                            actions = {},
                            isLargeScreenLayout = isLargeScreen,
                            drawerState = drawerState,
                            isSpannedMode = spannedCapable,
                            isNavigationTapDisabled = isSplitNavigation,
                            allowDrawerPinning = !deviceConfig.isSurfaceDuo || spannedCapable,
                            drawerWidth = DrawerWidth,
                            toolbar = floatingToolbar,
                            useVerticalToolbar = useVerticalToolbar,
                            railWidth = RailWidth,
                            overlayContent = taskSheetOverlay,
                            sheetOpen = showTaskSheet,
                            drawerContent = { mode ->
                                TodoListContent(
                                    viewModel = todoViewModel,
                                    layoutType = layoutType,
                                    signInViewModel = signInViewModel,
                                    googleAuthUiClient = googleAuthUiClient,
                                    onDrawerItemClicked = { _ ->
                                        if (mode == DrawerMode.Overlay) {
                                            scope.launch { drawerState.close() }
                                        } else {
                                            todoViewModel.clearAllSelections()
                                        }
                                    },
                                    isSpannedUiEnabled = isSplitNavigation,
                                    mode = mode
                                )
                            },
                            // `contentPadding` carries the full bottom inset (safe drawing + the
                            // floating toolbar's height + its breathing room). Dropping it was the
                            // bug: the list then reserved nothing and the last task slid under the
                            // bar.
                            content = { contentPadding ->
                                TodoTaskList(
                                    viewModel = viewModel,
                                    todoItemsWithHeaders = todoItemsWithHeaders,
                                    currentSearchQuery = currentSearchQuery,
                                    lazyListState = lazyListState,
                                    onEditItem = onEditItem,
                                    contentPadding = contentPadding,
                                )
                            })

                        TodoTaskSheetBackHandler(
                            showTaskSheet = showTaskSheet,
                            onBackProgressChange = { backProgress = it },
                            onDismissRequest = handleDismissRequest,
                        )
                    }
                }
            }

            val dialogScrimStyle = remember {
                HazeBlurStyle { alpha(dialogHazeProgress) }
            }

            if (dialogHazeProgress > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .hazeBlur(
                            input = HazeInput.Backdrop(screenHazeState),
                            style = dialogScrimStyle,
                        )
                )
            }

            TodoDialogs(
                viewModel = viewModel,
                todoViewModel = todoViewModel,
                showSortDialog = showSortDialog,
                onShowSortDialogChange = { showSortDialog = it },
                showFilterDialog = showFilterDialog,
                onShowFilterDialogChange = { showFilterDialog = it },
                showUnsavedChangesDialog = showUnsavedChangesDialog,
                onShowUnsavedChangesDialogChange = { showUnsavedChangesDialog = it },
                dismissAction = dismissAction,
            )
        }
    }
}

/**
 * Shared task list body used by both presentations. The compact layout is the baseline; the cover
 * branch only swaps in its own paddings, item keys and reorder animation.
 */
@Composable
private fun TodoTaskList(
    viewModel: TaskViewModel,
    todoItemsWithHeaders: List<Any>,
    currentSearchQuery: String,
    lazyListState: LazyListState,
    onEditItem: (TaskItem) -> Unit,
    // Supplied by `ActivityScreen`: the complete bottom inset (safe drawing + the floating
    // toolbar's height + its breathing room), already correct for every orientation/state. The
    // app deliberately does no toolbar arithmetic of its own.
    contentPadding: PaddingValues,
) {
    val isCoverMode = LocalCoverMode.current

    Box(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = if (isCoverMode) NoSpacing else LargestSpacing)
        ) {
            val emptyStatePadding = if (isCoverMode) {
                Modifier.padding(contentPadding)
            } else {
                Modifier.padding(
                    top = contentPadding.calculateTopPadding(),
                    bottom = contentPadding.calculateBottomPadding(),
                )
            }

            if (todoItemsWithHeaders.isEmpty() && currentSearchQuery.isBlank()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .then(emptyStatePadding)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = colorScheme.onSurface,
                            modifier = Modifier.size(80.dp)
                        )

                        Spacer(Modifier.height(8.dp))

                        Text(
                            text = stringResource(R.string.all_done),
                            fontFamily = QuicksandTitleVariable,
                            style = typography.titleLarge.copy(
                                fontSize = typography.titleLarge.fontSize * 1.1f
                            ),
                        )
                    }
                }
            } else if (todoItemsWithHeaders.isEmpty() && currentSearchQuery.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .then(emptyStatePadding)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.no_search_results),
                        fontFamily = QuicksandTitleVariable,
                        style = typography.titleLarge,
                    )
                }
            } else {
                val reorderableLazyListState =
                    rememberReorderableLazyListState(lazyListState) { from, to ->
                        viewModel.swapDisplayOrder(from.index, to.index)
                    }
                var draggedItem: TaskItem? by remember { mutableStateOf(null) }

                LazyColumn(
                    state = lazyListState,
                    modifier = Modifier.weight(1f),
                    // Reserved on the *scroll content*, not as padding on the container: a
                    // container pad shrinks the content pane and the exposed surface reads as a
                    // solid bar above the toolbar. Here it is just empty scrollable space.
                    contentPadding = if (isCoverMode) {
                        PaddingValues(
                            top = NoSpacing,
                            bottom = contentPadding.calculateBottomPadding() + MediumPadding,
                        )
                    } else {
                        PaddingValues(
                            top = ExtraLargePadding,
                            bottom = contentPadding.calculateBottomPadding(),
                        )
                    }
                ) {
                    itemsIndexed(
                        items = todoItemsWithHeaders,
                        key = { index, item ->
                            if (isCoverMode) {
                                when (item) {
                                    is TaskItem -> "task_${item.id}"
                                    is String -> "header_${index}_${item.hashCode()}"
                                    else -> index.toString()
                                }
                            } else {
                                if (item is TaskItem) item.id else item.hashCode()
                            }
                        }
                    ) { index, item ->
                        when (item) {
                            is String -> {
                                Text(
                                    text = item,
                                    style = typography.titleMedium.copy(
                                        fontStyle = FontStyle.Italic
                                    ),
                                    fontWeight = FontWeight.Thin,
                                    textAlign = TextAlign.Start,
                                    fontFamily = QuicksandTitleVariable,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(
                                            top = if (index == 0) 0.dp else LargestPadding,
                                            bottom = SmallPadding,
                                            start = SmallPadding,
                                            end = LargestPadding
                                        )
                                )
                            }

                            is TaskItem -> {
                                ReorderableItem(
                                    state = reorderableLazyListState,
                                    key = if (isCoverMode) "task_${item.id}" else item.id,
                                    enabled = draggedItem?.currentHeader == item.currentHeader
                                ) { isDragging ->
                                    if (isCoverMode) {
                                        val isAnyDragActive = draggedItem != null
                                        val targetScale = when {
                                            isDragging -> 1.0f // Dragged item stays full size
                                            isAnyDragActive -> 0.95f // Everything else shrinks
                                            else -> 1.0f // Default
                                        }

                                        val scale by animateFloatAsState(
                                            targetValue = targetScale,
                                            animationSpec = spring(
                                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                                stiffness = Spring.StiffnessLow,
                                                visibilityThreshold = 0.0001f
                                            ),
                                            label = "cover-mode-scale"
                                        )

                                        TaskItemCell(
                                            item = item,
                                            onToggleCompleted = {
                                                viewModel.toggleCompleted(item.id)
                                            },
                                            onDeleteItem = {
                                                viewModel.prepareRemoveItem(item.id)
                                            },
                                            onEditItem = onEditItem,
                                            modifier = Modifier
                                                .draggableHandle(
                                                    enabled = true,
                                                    onDragStarted = {
                                                        draggedItem = item
                                                    },
                                                    onDragStopped = {
                                                        draggedItem = null
                                                        viewModel.saveAllTasks()
                                                    },
                                                    dragGestureDetector = DragGestureDetector.LongPress
                                                )
                                                .zIndex(if (isDragging) 4F else 0F)
                                                .scale(scale)
                                        )
                                    } else {
                                        val configuration = LocalConfiguration.current
                                        val screenWidthDp = configuration.screenWidthDp.toFloat()

                                        val dynamicTargetScale =
                                            remember(screenWidthDp) {
                                                val minWidth = 300f
                                                val maxWidth = 1000f
                                                val maxScale = 1.05f
                                                val minScale = 1.02f

                                                val lerp =
                                                    maxScale + (screenWidthDp - minWidth) * (minScale - maxScale) / (maxWidth - minWidth)
                                                lerp.coerceIn(minScale, maxScale)
                                            }

                                        val myCustomSpec = remember(dynamicTargetScale) {
                                            if (dynamicTargetScale < 1.02f) {
                                                tween<Float>(
                                                    durationMillis = 250,
                                                    easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
                                                )
                                            } else {
                                                spring(
                                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                                    stiffness = Spring.StiffnessMediumLow
                                                )
                                            }
                                        }

                                        val scale by animateFloatAsState(
                                            targetValue = if (isDragging) dynamicTargetScale else 1f,
                                            animationSpec = myCustomSpec,
                                            label = "ultra-smooth-scale"
                                        )

                                        TaskItemCell(
                                            item = item,
                                            onToggleCompleted = {
                                                viewModel.toggleCompleted(item.id)
                                            },
                                            onDeleteItem = {
                                                viewModel.prepareRemoveItem(item.id)
                                            },
                                            onEditItem = onEditItem,
                                            isDragging = isDragging,
                                            modifier = Modifier
                                                .draggableHandle(
                                                    enabled = true,
                                                    onDragStarted = {
                                                        draggedItem = item
                                                    },
                                                    onDragStopped = {
                                                        draggedItem = null
                                                        viewModel.saveAllTasks()
                                                    },
                                                    dragGestureDetector = DragGestureDetector.LongPress
                                                )
                                                .zIndex(if (isDragging) 4f else 0f)
                                                .scale(scale)
                                        )
                                    }
                                }
                                val isLastItemInListOrNextIsHeader =
                                    index == todoItemsWithHeaders.lastIndex || (index + 1 < todoItemsWithHeaders.size && todoItemsWithHeaders[index + 1] is String)

                                if (!isLastItemInListOrNextIsHeader) {
                                    Spacer(
                                        modifier = Modifier.height(
                                            MediumPadding
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Shared predictive-back handling for the task sheet. Keeps the drag progress in sync and resets it
 * once the sheet is gone.
 */
@Composable
private fun TodoTaskSheetBackHandler(
    showTaskSheet: Boolean,
    onBackProgressChange: (Float) -> Unit,
    onDismissRequest: () -> Unit,
) {
    PredictiveBackHandler(enabled = showTaskSheet) { progressFlow ->
        try {
            progressFlow.collect { event ->
                onBackProgressChange(event.progress)
            }
            onDismissRequest()
        } catch (_: CancellationException) {
            onBackProgressChange(0f)
        }
    }

    LaunchedEffect(showTaskSheet) {
        if (!showTaskSheet) {
            delay(200.milliseconds)
            onBackProgressChange(0f)
        }
    }
}

/**
 * Task sheet overlay (scrim + sliding surface + editor). The compact layout is the baseline; the
 * cover branch keeps its own fade-out timing and corner-radius curve.
 */
@Composable
private fun TodoTaskSheetOverlay(
    showTaskSheet: Boolean,
    backProgress: Float,
    onDismissRequest: () -> Unit,
    dismissAction: () -> Unit,
    viewModel: TaskViewModel,
    taskEditingViewModel: TaskEditingViewModel,
    editingTask: TaskItem?,
    todoViewModel: TodoViewModel,
    isBlackedOut: Boolean,
    showDatePicker: Boolean,
    showTimePicker: Boolean,
    onShowDatePickerChange: (Boolean) -> Unit,
    onShowTimePickerChange: (Boolean) -> Unit,
    onTaskTitleChange: (String) -> Unit,
    saveTrigger: Boolean,
    onSaveTriggerConsumed: () -> Unit,
    onSelectedDueDateMillisChange: (Long?) -> Unit,
    onSelectedDueTimeChange: (Int?, Int?) -> Unit,
    isLargeScreen: Boolean = false,
    isDrawerPinned: Boolean = false,
) {
    val isCoverMode = LocalCoverMode.current
    Box(modifier = Modifier.fillMaxSize()) {
        val scrimAlpha = 0.6f * (1f - backProgress / 2)
        AnimatedVisibility(
            visible = showTaskSheet,
            enter = fadeIn(tween(300)),
            exit = fadeOut(tween(if (isCoverMode) 300 else 750))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colorScheme.scrim.copy(alpha = scrimAlpha))
                    .combinedClickable(
                        onClick = { onDismissRequest() },
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() })
            )
        }

        AnimatedVisibility(
            visible = showTaskSheet,
            enter = slideInVertically(initialOffsetY = { it }),
            exit = slideOutVertically(
                targetOffsetY = { it },
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
            )
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationY = backProgress * (size.height * 0.2f)
                        val radius = if (isCoverMode) {
                            (backProgress * 40).dp
                        } else {
                            val exponentialProgress =
                                kotlin.math.sqrt(backProgress.toDouble()).toFloat()
                            (exponentialProgress * 40).dp
                        }
                        shape = RoundedCornerShape(radius)
                        clip = true
                    },
                color = if (isBlackedOut) Color.Black else colorScheme.surfaceContainer,
            ) {
                if (showTaskSheet) {
                    key(editingTask?.id ?: "new_task") {
                        TaskSheet(
                            onDismiss = onDismissRequest,
                            onSave = { task, desc, prio, listId, forceLocal, dueDate, dueH, dueM, steps ->
                                viewModel.saveTask(
                                    task,
                                    desc,
                                    prio,
                                    listId,
                                    forceLocal,
                                    dueDate,
                                    dueH,
                                    dueM,
                                    steps
                                )
                                dismissAction()
                            },
                            taskEditingViewModel = taskEditingViewModel,
                            isBlackThemeActive = isBlackedOut,
                            isCoverModeActive = isCoverMode,
                            showDatePicker = showDatePicker,
                            showTimePicker = showTimePicker,
                            onDatePickerDismiss = { onShowDatePickerChange(false) },
                            onTimePickerDismiss = { onShowTimePickerChange(false) },
                            onTaskTitleChange = onTaskTitleChange,
                            saveTrigger = saveTrigger,
                            onSaveTriggerConsumed = onSaveTriggerConsumed,
                            onDateChange = { newDate ->
                                onSelectedDueDateMillisChange(newDate)
                            },
                            onTimeChange = { hour, minute ->
                                onSelectedDueTimeChange(hour, minute)
                            },
                            backProgress = backProgress,
                            allLists = todoViewModel.drawerItems.toList(),
                            onAddNewList = { name -> todoViewModel.onConfirmAddNewList(name) },
                            isDrawerPinned = isDrawerPinned
                        )
                    }
                }
            }
        }
    }
}

/**
 * Shared due date / time picker row shown in the floating toolbar while the task sheet is open.
 */
@Composable
private fun TodoDueDateRow(
    selectedDueDateMillis: Long?,
    selectedDueTimeHour: Int?,
    selectedDueTimeMinute: Int?,
    onShowDatePicker: () -> Unit,
    onShowTimePicker: () -> Unit,
    onClearDate: () -> Unit,
    onClearTime: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        // Animated colors
        val dateContainerColor by animateColorAsState(
            targetValue = if (selectedDueDateMillis != null) colorScheme.tertiary else colorScheme.surfaceBright,
            label = "dateContainer"
        )
        val dateContentColor by animateColorAsState(
            targetValue = if (selectedDueDateMillis != null) colorScheme.onTertiary else colorScheme.onSurface,
            label = "dateContent"
        )

        val timeContainerColor by animateColorAsState(
            targetValue = if (selectedDueTimeHour != null && selectedDueTimeMinute != null) colorScheme.tertiary else colorScheme.surfaceBright,
            label = "timeContainer"
        )
        val timeContentColor by animateColorAsState(
            targetValue = if (selectedDueTimeHour != null && selectedDueTimeMinute != null) colorScheme.onTertiary else colorScheme.onSurface,
            label = "timeContent"
        )

        val dateShape by animateDpAsState(
            targetValue = if (selectedDueDateMillis != null) 28.dp else 8.dp,
            label = "dateCorner"
        )
        val timeShape by animateDpAsState(
            targetValue = if (selectedDueTimeHour != null && selectedDueTimeMinute != null) 28.dp else 8.dp,
            label = "timeCorner"
        )

        // Time Box
        Box(
            modifier = Modifier
                .width(95.dp)
                .height(56.dp)
                .clip(
                    RoundedCornerShape(
                        topStart = 28.dp,
                        bottomStart = 28.dp,
                        topEnd = timeShape,
                        bottomEnd = timeShape
                    )
                )
                .background(timeContainerColor)
                .combinedClickable(
                    onClick = onShowTimePicker,
                    onLongClick = onClearTime
                ),
            contentAlignment = Alignment.Center
        ) {
            val timeText =
                if (selectedDueTimeHour != null && selectedDueTimeMinute != null) {
                    val cal = Calendar.getInstance().apply {
                        set(Calendar.HOUR_OF_DAY, selectedDueTimeHour)
                        set(Calendar.MINUTE, selectedDueTimeMinute)
                    }
                    DateFormat.format("HH:mm", cal).toString()
                } else stringResource(id = R.string.select_time)

            Text(
                text = timeText,
                style = typography.labelLarge,
                color = timeContentColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }

        Spacer(Modifier.width(2.dp))

        // Date Box
        Box(
            modifier = Modifier
                .width(95.dp)
                .height(56.dp)
                .clip(
                    RoundedCornerShape(
                        topStart = dateShape,
                        bottomStart = dateShape,
                        topEnd = 28.dp,
                        bottomEnd = 28.dp
                    )
                )
                .background(dateContainerColor)
                .combinedClickable(
                    onClick = onShowDatePicker,
                    onLongClick = onClearDate
                ),
            contentAlignment = Alignment.Center
        ) {
            val dateText = selectedDueDateMillis?.let { millis ->
                val sdf = java.text.SimpleDateFormat(
                    "MMM dd, yy", Locale.getDefault()
                )
                sdf.format(java.util.Date(millis))
            } ?: stringResource(id = R.string.select_date)

            Text(
                text = dateText,
                style = typography.labelLarge,
                color = dateContentColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Shared save FAB shown while the task sheet is open.
 */
@Composable
private fun TodoSaveFab(
    taskEditingViewModel: TaskEditingViewModel,
    onSave: () -> Unit,
) {
    val taskTitle by taskEditingViewModel.taskTitle.collectAsStateWithLifecycle()
    val canSave = taskTitle.isNotBlank()
    FloatingActionButton(
        onClick = {
            if (canSave) {
                onSave()
            }
        },
        containerColor = colorScheme.primary,
        contentColor = if (canSave) colorScheme.onPrimary else colorScheme.onPrimary.copy(
            alpha = 0.38f
        )
    ) {
        Icon(Icons.Rounded.Save, contentDescription = "Save task")
    }
}

/**
 * Shared dialog block: sorting, filtering, list create/rename, delete confirmation and the unsaved
 * changes warning. Identical for both presentations.
 */
@Composable
private fun TodoDialogs(
    viewModel: TaskViewModel,
    todoViewModel: TodoViewModel,
    showSortDialog: Boolean,
    onShowSortDialogChange: (Boolean) -> Unit,
    showFilterDialog: Boolean,
    onShowFilterDialogChange: (Boolean) -> Unit,
    showUnsavedChangesDialog: Boolean,
    onShowUnsavedChangesDialogChange: (Boolean) -> Unit,
    dismissAction: () -> Unit,
) {
    if (showSortDialog) {
        DialogTaskItemSorting(
            currentSortOption = viewModel.currentSortOption,
            currentSortOrder = viewModel.currentSortOrder,
            onDismissRequest = { onShowSortDialogChange(false) },
            onApplySort = { newOption, newOrder ->
                viewModel.setSortCriteria(newOption, newOrder)
            }
        )
    }

    if (showFilterDialog) {
        DialogTaskItemFiltering(
            initialFilterStates = viewModel.filterStates.toMap(),
            onDismissRequest = { onShowFilterDialogChange(false) },
            onApplyFilters = { newStates ->
                viewModel.updateMultipleFilterStates(newStates)
            },
            onResetFilters = {
                viewModel.resetAllFilters()
            }
        )
    }

    if (todoViewModel.showAddListDialog || todoViewModel.showRenameListDialog) {
        DialogCreateRenameList(
            showDialog = true,
            onDismiss = {
                todoViewModel.closeAddListDialog()
                todoViewModel.closeRenameListDialog()
            },
            onSave = { newName ->
                if (todoViewModel.showAddListDialog) {
                    todoViewModel.onConfirmAddNewList(newName)
                } else if (todoViewModel.showRenameListDialog) {
                    todoViewModel.onConfirmRenameList(newName)
                }
            },
            initialName = when {
                todoViewModel.showRenameListDialog -> todoViewModel.itemToRenameCurrentName
                todoViewModel.showAddListDialog -> ""
                else -> ""
            },
            title = when {
                todoViewModel.showAddListDialog -> stringResource(R.string.add_new_list_dialog_title)
                todoViewModel.showRenameListDialog -> stringResource(R.string.rename_list_dialog_title)
                else -> ""
            },
            confirmButtonText = stringResource(R.string.save)
        )
    }

    if (todoViewModel.showConfirmDeleteDialog) {
        val selectedCount = todoViewModel.drawerItems.count { it.isSelectedForAction }
        val deleteMessage = pluralStringResource(
            R.plurals.confirm_delete_lists_message,
            count = selectedCount
        )
        DialogDeleteListConfirm(
            showDialog = true,
            message = deleteMessage,
            onDismiss = { todoViewModel.closeConfirmDeleteDialog() },
            onConfirm = { todoViewModel.onConfirmDeleteSelected() }
        )
    }

    if (showUnsavedChangesDialog) {
        XenonDialog(
            onDismissRequest = { onShowUnsavedChangesDialogChange(false) },
            properties = DialogProperties(usePlatformDefaultWidth = true),
            title = stringResource(R.string.unsaved_changes),
            confirmButtonText = stringResource(R.string.proceed),
            onConfirmButtonClick = {
                onShowUnsavedChangesDialogChange(false)
                dismissAction()
            },
            containerColor = colorScheme.errorContainer,
            dismissIconButtonContainerColor = colorScheme.error.copy(alpha = 0.15f),
            dismissIconButtonContentColor = colorScheme.onErrorContainer.copy(
                alpha = 0.8f
            ),
            confirmContainerColor = colorScheme.error,
            confirmContentColor = colorScheme.onError,
            content = {
                Text(stringResource(R.string.warning_datalost))
            },
        )
    }
}
