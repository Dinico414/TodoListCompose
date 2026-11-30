@file:Suppress("AssignedValueIsNeverRead")

package com.xenonware.todolist.ui.layouts.todo

import android.annotation.SuppressLint
import android.app.Application
import android.content.SharedPreferences
import android.text.format.DateFormat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.xenon.mylibrary.ActivityScreen
import com.xenon.mylibrary.res.FloatingToolbarContent
import com.xenon.mylibrary.res.GoogleProfilBorder
import com.xenon.mylibrary.res.GoogleProfilePicture
import com.xenon.mylibrary.res.XenonDialog
import com.xenon.mylibrary.res.XenonSnackbar
import com.xenon.mylibrary.theme.DeviceConfigProvider
import com.xenon.mylibrary.theme.QuicksandTitleVariable
import com.xenon.mylibrary.values.LargestPadding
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
import dev.chrisbanes.haze.hazeEffect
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

@SuppressLint("ConfigurationScreenWidthHeight")
@Composable
fun CoverTodo(
    viewModel: TaskViewModel = viewModel(),
    onOpenSettings: () -> Unit,
    appSize: IntSize,
) {
    DeviceConfigProvider(appSize = appSize) {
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
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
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
        sharedPreferenceManager.sharedPreferences.registerOnSharedPreferenceChangeListener(listener)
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

    LaunchedEffect(drawerState.isClosed) {
        if (drawerState.isClosed) {
            todoViewModel.clearAllSelections()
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

    LaunchedEffect(drawerState.isOpen) {
        todoViewModel.drawerOpenFlow.emit(drawerState.isOpen)
    }

    Box(modifier = Modifier.fillMaxSize()) {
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
        // The Scaffold keeps the bottom bar, but no longer hosts the snackbar: that is handed to
        // ActivityScreen below so it renders inside the content pane \u2014 centred, capped in width,
        // and lifted clear of the floating toolbar. A window-level host spanned the whole window.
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

                                // Time Box – now clickable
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
                                            onClick = { showTimePicker = true },
                                            onLongClick = {
                                                selectedDueTimeHour = null
                                                selectedDueTimeMinute = null
                                            }), contentAlignment = Alignment.Center) {
                                    val timeText =
                                        if (selectedDueTimeHour != null && selectedDueTimeMinute != null) {
                                            val cal = Calendar.getInstance().apply {
                                                set(Calendar.HOUR_OF_DAY, selectedDueTimeHour!!)
                                                set(Calendar.MINUTE, selectedDueTimeMinute!!)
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

                                // Date Box – now clickable and triggers callback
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
                                            onClick = { showDatePicker = true },
                                            onLongClick = { selectedDueDateMillis = null }),
                                    contentAlignment = Alignment.Center) {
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
                    } else null,

                    fabOverride = if (showTaskSheet) {
                        @Composable {
                            val taskTitle by taskEditingViewModel.taskTitle.collectAsStateWithLifecycle()
                            val canSave = taskTitle.isNotBlank()
                            FloatingActionButton(
                                onClick = {
                                    if (canSave) {
                                        saveTrigger = true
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

                content = { _ ->
                    Box(Modifier.fillMaxSize()) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = NoSpacing)
                        ) {
                            if (todoItemsWithHeaders.isEmpty() && currentSearchQuery.isBlank()) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(scaffoldPadding)
                                        .fillMaxWidth(), contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        // A single large check mark above the text. No trophy:
                                        // this is the "everything done" state, so the check is
                                        // the whole message.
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
                                        .padding(scaffoldPadding)
                                        .fillMaxWidth(), contentAlignment = Alignment.Center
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
                                    contentPadding = PaddingValues(
                                        top = NoSpacing,
                                        bottom = scaffoldPadding.calculateBottomPadding() + MediumPadding,
                                    )
                                ) {
                                    itemsIndexed(
                                        items = todoItemsWithHeaders,
                                        key = { index, item ->
                                            when (item) {
                                                is TaskItem -> "task_${item.id}"
                                                is String -> "header_${index}_${item.hashCode()}"
                                                else -> index.toString()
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
                                                    key = "task_${item.id}",
                                                    enabled = draggedItem?.currentHeader == item.currentHeader
                                                ) { isDragging ->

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

                })

            PredictiveBackHandler(enabled = showTaskSheet) { progressFlow ->
                try {
                    progressFlow.collect { event ->
                        backProgress = event.progress
                    }
                    handleDismissRequest()
                } catch (_: CancellationException) {
                    backProgress = 0f
                }
            }

            LaunchedEffect(showTaskSheet) {
                if (!showTaskSheet) {
                    delay(200.milliseconds)
                    backProgress = 0f
                }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                val scrimAlpha = 0.6f * (1f - backProgress / 2)
                AnimatedVisibility(
                    visible = showTaskSheet, enter = fadeIn(tween(300)), exit = fadeOut(tween(300))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(colorScheme.scrim.copy(alpha = scrimAlpha))
                            .combinedClickable(
                                onClick = { handleDismissRequest() },
                                indication = null,
                                interactionSource = remember { MutableInteractionSource() }))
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
                                shape = RoundedCornerShape((backProgress * 40).dp)
                                clip = true
                            },
                        color = if (isBlackedOut) Color.Black else colorScheme.surfaceContainer,
                    ) {
                        when {
                            showTaskSheet -> {
                                key(editingTask?.id ?: "new_task") {
                                    TaskSheet(
                                        onDismiss = handleDismissRequest,
                                        onSave = { task, desc, prio, listId, forceLocal, dueDate, dueH, dueM, steps ->
                                            viewModel.saveTask(task, desc, prio, listId, forceLocal, dueDate, dueH, dueM, steps)
                                            dismissAction()
                                        },
                                        taskEditingViewModel = taskEditingViewModel,
                                        isBlackThemeActive = isBlackedOut,
                                        isCoverModeActive = true,
                                        showDatePicker = showDatePicker,
                                        showTimePicker = showTimePicker,
                                        onDatePickerDismiss = { showDatePicker = false },
                                        onTimePickerDismiss = { showTimePicker = false },
                                        onTaskTitleChange = { textState = it },
                                        saveTrigger = saveTrigger,
                                        onSaveTriggerConsumed = { saveTrigger = false },
                                        onDateChange = { newDate ->
                                            selectedDueDateMillis = newDate
                                        },
                                        onTimeChange = { hour, minute ->
                                            selectedDueTimeHour = hour
                                            selectedDueTimeMinute = minute
                                        },
                                        backProgress = backProgress,
                                        allLists = todoViewModel.drawerItems.toList(),
                                        onAddNewList = { name -> todoViewModel.onConfirmAddNewList(name) },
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

        if (dialogHazeProgress > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .hazeEffect(screenHazeState) {
                        alpha = dialogHazeProgress
                    }
            )
        }

        if (showSortDialog) {
            DialogTaskItemSorting(
                currentSortOption = viewModel.currentSortOption,
                currentSortOrder = viewModel.currentSortOrder,
                onDismissRequest = { showSortDialog = false },
                onApplySort = { newOption, newOrder ->
                    viewModel.setSortCriteria(newOption, newOrder)
                }
            )
        }

        if (showFilterDialog) {
            DialogTaskItemFiltering(
                initialFilterStates = viewModel.filterStates.toMap(),
                onDismissRequest = { showFilterDialog = false },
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
                onDismissRequest = { showUnsavedChangesDialog = false },
                properties = DialogProperties(usePlatformDefaultWidth = true),
                title = stringResource(R.string.unsaved_changes),
                confirmButtonText = stringResource(R.string.proceed),
                onConfirmButtonClick = {
                    showUnsavedChangesDialog = false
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
}
}
