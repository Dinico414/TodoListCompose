package com.xenonware.todolist.viewmodel

import android.app.Application
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateSetOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.xenonware.todolist.data.SharedPreferenceManager
import com.xenonware.todolist.viewmodel.classes.Priority
import com.xenonware.todolist.viewmodel.classes.TaskItem
import com.xenonware.todolist.viewmodel.classes.TaskStep
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "Sync"

enum class SortOption { FREE_SORTING, CREATION_DATE, DUE_DATE, COMPLETENESS, NAME, IMPORTANCE }
enum class SortOrder { ASCENDING, DESCENDING }
enum class FilterState { INCLUDED, EXCLUDED }

enum class FilterableAttribute {
    HAS_DESCRIPTION,
    IS_LOW_PRIORITY,
    IS_HIGH_PRIORITY,
    IS_HIGHEST_PRIORITY,
    HAS_DUE_DATE,
    HAS_DUE_TIME;

    fun toDisplayString(): String = when (this) {
        HAS_DESCRIPTION -> "Has Description"
        IS_LOW_PRIORITY -> "Low Importance"
        IS_HIGH_PRIORITY -> "High Importance"
        IS_HIGHEST_PRIORITY -> "Highest Importance"
        HAS_DUE_DATE -> "Has Due Date"
        HAS_DUE_TIME -> "Has Due Time"
    }
}

sealed class SnackbarEvent {
    data class ShowUndoDeleteSnackbar(val taskItem: TaskItem) : SnackbarEvent()
}

class TaskViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsManager = SharedPreferenceManager(application.applicationContext)
    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()

    private val _allTaskItems = mutableStateListOf<TaskItem>()
    val taskItems: List<Any>
        field = mutableStateListOf<Any>()

    private var currentTaskId = 1

    // Firestore sync tracking
    private val syncingTaskIds = mutableStateSetOf<String>()
    private val offlineTaskIds = mutableStateSetOf<String>()

    private var firestoreListener: ListenerRegistration? = null

    private val _showTaskSheet = MutableStateFlow(false)
    val showTaskSheet: StateFlow<Boolean> = _showTaskSheet.asStateFlow()

    private val _editingTask = MutableStateFlow<TaskItem?>(null)
    val editingTask: StateFlow<TaskItem?> = _editingTask.asStateFlow()

    private val _isOffline = MutableStateFlow(false)
    val isOffline: StateFlow<Boolean> = _isOffline.asStateFlow()

    fun showTaskSheetForNewTask() {
        setSearchQuery("")
        _editingTask.value = null
        _showTaskSheet.value = true
    }

    fun showTaskSheetForEdit(task: TaskItem) {
        setSearchQuery("")
        _editingTask.value = task
        _showTaskSheet.value = true
    }

    fun hideTaskSheet() {
        _showTaskSheet.value = false
        _editingTask.value = null
    }

    private var recentlyDeletedItem: TaskItem? = null
    private var recentlyDeletedItemOriginalIndex: Int = -1

    private val _snackbarEvent = MutableSharedFlow<SnackbarEvent>()
    val snackbarEvent: SharedFlow<SnackbarEvent> = _snackbarEvent.asSharedFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private var itemToDeleteOnConfirm: TaskItem? = null

    var currentSelectedListId: String? = DEFAULT_LIST_ID
        set(value) {
            if (field != value) {
                field = value
                applySortingAndFiltering()
            }
        }

    var currentSortOption: SortOption by mutableStateOf(SortOption.FREE_SORTING)
        private set
    var currentSortOrder: SortOrder by mutableStateOf(SortOrder.ASCENDING)
        private set

    var filterStates = mutableStateMapOf<FilterableAttribute, FilterState>()
        private set

    init {
        loadAllTasks()
        applySortingAndFiltering()

        auth.addAuthStateListener { firebaseAuth ->
            val user = firebaseAuth.currentUser
            Log.d(TAG, "TaskVM auth state changed, user=${user?.uid}")
            if (user != null) {
                onSignedIn(user.uid)
            } else {
                onSignedOut()
            }
        }
    }

    private var signedInForUid: String? = null

    fun onSignedIn(userId: String? = null) {
        val uid = userId ?: auth.currentUser?.uid ?: return

        startRealtimeListenerForFutureChanges(uid)

        if (signedInForUid == uid) {
            Log.d(TAG, "TaskVM.onSignedIn uid=$uid (already reconciled)")
            return
        }
        signedInForUid = uid
        Log.d(TAG, "TaskVM.onSignedIn uid=$uid")

        viewModelScope.launch {
            val localTasks = _allTaskItems.toList()
            if (localTasks.isEmpty()) return@launch

            val cloudIds = try {
                firestore.collection("tasks").document(uid).collection("user_tasks")
                    .get().await().documents.map { it.id }.toSet()
            } catch (e: Exception) {
                Log.e(TAG, "TaskVM could not read cloud ids, skipping upload", e)
                return@launch
            }

            val toUpload = localTasks.filter { task ->
                !task.isOffline && task.id !in syncingTaskIds && task.id !in cloudIds
            }
            if (toUpload.isEmpty()) return@launch

            syncingTaskIds.addAll(toUpload.map { it.id })
            applySortingAndFiltering()
            try {
                val batch = firestore.batch()
                val tasksRef = firestore.collection("tasks").document(uid).collection("user_tasks")
                toUpload.forEach { task ->
                    batch.set(
                        tasksRef.document(task.id),
                        task.copy(updatedAt = System.currentTimeMillis())
                    )
                }
                batch.commit().await()
                toUpload.forEach { offlineTaskIds.remove(it.id) }
            } catch (e: Exception) {
                Log.e(TAG, "TaskVM initial upload failed", e)
            } finally {
                syncingTaskIds.removeAll(toUpload.map { it.id }.toSet())
                applySortingAndFiltering()
            }
        }
    }

    fun onSignedOut() {
        firestoreListener?.remove()
        firestoreListener = null
        signedInForUid = null

        val localTasks = _allTaskItems.filter { it.isOffline }
        if (localTasks.size != _allTaskItems.size) {
            _allTaskItems.clear()
            _allTaskItems.addAll(localTasks)
            saveAllTasks()
            applySortingAndFiltering()
        }
    }

    private fun startRealtimeListenerForFutureChanges(userId: String) {
        if (firestoreListener != null) return
        Log.d(TAG, "TaskVM startRealtimeListener for uid=$userId")

        firestoreListener = firestore.collection("tasks").document(userId).collection("user_tasks")
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) return@addSnapshotListener
                Log.d(TAG, "TaskVM listener fired, ${snapshot.documentChanges.size} change(s)")

                snapshot.documentChanges.forEach { change ->
                    val task = try {
                        change.document.toObject(TaskItem::class.java).let { raw ->
                            val resolvedId = raw.id.ifBlank { change.document.id }
                            val resolvedListId = raw.listId.ifBlank { DEFAULT_LIST_ID }
                            raw.copy(id = resolvedId, listId = resolvedListId)
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "TaskVM failed to parse document ${change.document.id}", e)
                        null
                    }
                    if (task == null) return@forEach

                    if (task.id in syncingTaskIds) {
                        Log.d(TAG, "TaskVM skip ${task.id} (local write in flight)")
                        return@forEach
                    }

                    when (change.type) {
                        DocumentChange.Type.ADDED -> {
                            if (!offlineTaskIds.contains(task.id)) {
                                if (_allTaskItems.none { it.id == task.id }) {
                                    Log.d(TAG, "TaskVM remote ADD ${task.id}")
                                    _allTaskItems.add(0, task.copy(isOffline = false))
                                    saveAllTasks()
                                    applySortingAndFiltering()
                                }
                            }
                        }
                        DocumentChange.Type.MODIFIED -> {
                            if (!offlineTaskIds.contains(task.id)) {
                                val index = _allTaskItems.indexOfFirst { it.id == task.id }
                                if (index != -1) {
                                    val oldTask = _allTaskItems[index]
                                    val remoteIsNewer = task.updatedAt >= oldTask.updatedAt
                                    if (remoteIsNewer && oldTask != task) {
                                        Log.d(TAG, "TaskVM remote MOD ${task.id}")
                                        _allTaskItems[index] = task.copy(isOffline = false)
                                        saveAllTasks()
                                        applySortingAndFiltering()
                                    }
                                } else if (task.id !in syncingTaskIds) {
                                    Log.d(TAG, "TaskVM remote MOD-as-ADD ${task.id}")
                                    _allTaskItems.add(0, task.copy(isOffline = false))
                                    saveAllTasks()
                                    applySortingAndFiltering()
                                }
                            }
                        }
                        DocumentChange.Type.REMOVED -> {
                            if (!offlineTaskIds.contains(task.id)) {
                                Log.d(TAG, "TaskVM remote DEL ${task.id}")
                                _allTaskItems.removeAll { it.id == task.id }
                                saveAllTasks()
                                applySortingAndFiltering()
                            }
                        }
                    }
                }

                uploadTasksMissingFromCloud(userId, snapshot.documents.map { it.id }.toSet())
            }
    }

    private fun uploadTasksMissingFromCloud(userId: String, cloudIds: Set<String>) {
        if (auth.currentUser?.uid != userId) return

        val missing = _allTaskItems.filter { task ->
            !task.isOffline && task.id !in cloudIds && task.id !in syncingTaskIds
        }
        if (missing.isEmpty()) return

        syncingTaskIds.addAll(missing.map { it.id })
        applySortingAndFiltering()
        viewModelScope.launch {
            try {
                val batch = firestore.batch()
                val tasksRef = firestore.collection("tasks").document(userId)
                    .collection("user_tasks")
                missing.forEach { task ->
                    Log.d(TAG, "TaskVM pushing missing task ${task.id}")
                    batch.set(
                        tasksRef.document(task.id),
                        task.copy(updatedAt = System.currentTimeMillis())
                    )
                }
                batch.commit().await()
                Log.d(TAG, "TaskVM pushed ${missing.size} missing task(s)")
                missing.forEach { offlineTaskIds.remove(it.id) }
            } catch (e: Exception) {
                Log.e(TAG, "TaskVM failed to push missing tasks", e)
                missing.forEach { offlineTaskIds.add(it.id) }
            } finally {
                syncingTaskIds.removeAll(missing.map { it.id }.toSet())
                applySortingAndFiltering()
            }
        }
    }

    // ──────────────────────── CRUD WITH SYNC ────────────────────────

    fun saveTask(
        taskText: String,
        description: String?,
        priority: Priority,
        listId: String,
        forceLocal: Boolean,
        dueDateMillis: Long?,
        dueTimeHour: Int?,
        dueTimeMinute: Int?,
        steps: List<TaskStep>
    ) {
        if (taskText.isBlank() || listId.isBlank()) return

        val editing = _editingTask.value

        if (editing != null) {
            val updated = editing.copy(
                task = taskText.trim(),
                description = description?.trim()?.takeIf { it.isNotBlank() },
                priority = priority,
                listId = listId,
                dueDateMillis = dueDateMillis,
                dueTimeHour = dueTimeHour,
                dueTimeMinute = dueTimeMinute,
                steps = steps,
                isOffline = forceLocal,
            )
            updateItem(updated, forceLocal = forceLocal)
        } else {
            addItem(
                task = taskText.trim(),
                listId = listId,
                description = description?.trim()?.takeIf { it.isNotBlank() },
                priority = priority,
                dueDateMillis = dueDateMillis,
                dueTimeHour = dueTimeHour,
                dueTimeMinute = dueTimeMinute,
                steps = steps,
                forceLocal = forceLocal,
            )
        }

        hideTaskSheet()
    }

    fun addItem(
        task: String,
        listId: String,
        description: String? = null,
        priority: Priority = Priority.LOW,
        dueDateMillis: Long? = null,
        dueTimeHour: Int? = null,
        dueTimeMinute: Int? = null,
        steps: List<TaskStep> = emptyList(),
        forceLocal: Boolean = false
    ) {
        if (task.isBlank() || listId.isBlank()) return

        val newId = java.util.UUID.randomUUID().toString()
        val newTask = TaskItem(
            id = newId,
            task = task.trim(),
            description = description?.trim()?.takeIf { it.isNotBlank() },
            priority = priority,
            isCompleted = false,
            listId = listId,
            dueDateMillis = dueDateMillis,
            dueTimeHour = dueTimeHour,
            dueTimeMinute = dueTimeMinute,
            creationTimestamp = System.currentTimeMillis(),
            displayOrder = determineNextDisplayOrder(listId),
            steps = steps,
            updatedAt = System.currentTimeMillis(),
            isOffline = forceLocal
        )

        _allTaskItems.add(0, newTask)
        saveAllTasks()
        applySortingAndFiltering()

        if (forceLocal) {
            offlineTaskIds.add(newId)
        } else if (auth.currentUser != null) {
            val uid = auth.currentUser!!.uid
            viewModelScope.launch {
                syncingTaskIds.add(newId)
                applySortingAndFiltering()
                try {
                    firestore.collection("tasks").document(uid).collection("user_tasks")
                        .document(newId).set(newTask).await()
                    Log.d(TAG, "TaskVM uploaded new task $newId")
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to upload new task $newId", e)
                    offlineTaskIds.add(newId)
                } finally {
                    syncingTaskIds.remove(newId)
                    applySortingAndFiltering()
                }
            }
        }
    }

    fun updateItem(updatedItem: TaskItem, forceLocal: Boolean = false) {
        val index = _allTaskItems.indexOfFirst { it.id == updatedItem.id }
        if (index == -1) return

        val oldTask = _allTaskItems[index]
        val wasOffline = oldTask.isOffline
        val nowShouldBeOffline = forceLocal || updatedItem.isOffline

        val finalTask = updatedItem.copy(
            isOffline = nowShouldBeOffline,
            updatedAt = System.currentTimeMillis()
        )
        _allTaskItems[index] = finalTask

        if (nowShouldBeOffline) offlineTaskIds.add(finalTask.id)
        else offlineTaskIds.remove(finalTask.id)

        saveAllTasks()
        applySortingAndFiltering()

        if (!nowShouldBeOffline && auth.currentUser != null) {
            val uid = auth.currentUser!!.uid
            viewModelScope.launch {
                syncingTaskIds.add(finalTask.id)
                applySortingAndFiltering()
                try {
                    firestore.collection("tasks").document(uid)
                        .collection("user_tasks").document(finalTask.id)
                        .set(finalTask).await()
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to update task", e)
                } finally {
                    syncingTaskIds.remove(finalTask.id)
                    applySortingAndFiltering()
                }
            }
        } else if (!wasOffline && nowShouldBeOffline && auth.currentUser != null) {
            val uid = auth.currentUser!!.uid
            viewModelScope.launch {
                try {
                    firestore.collection("tasks").document(uid)
                        .collection("user_tasks").document(finalTask.id).delete().await()
                } catch (_: Exception) { }
            }
        }
    }

    // ──────────────────────── ORIGINAL FEATURES ────────────────────────

    fun setSearchQuery(query: String) {
        if (_searchQuery.value != query) {
            _searchQuery.value = query
            applySortingAndFiltering()
        }
    }

    private fun loadAllTasks() {
        currentSortOption = prefsManager.sortOption
        currentSortOrder = prefsManager.sortOrder
        val loadedTasks = prefsManager.taskItems
        _allTaskItems.clear()
        _allTaskItems.addAll(loadedTasks)
        currentTaskId = if (loadedTasks.isNotEmpty()) {
            (loadedTasks.maxOfOrNull { it.id.toIntOrNull() ?: 0 } ?: 0) + 1
        } else 1

        offlineTaskIds.clear()
        _allTaskItems.filter { it.isOffline }.forEach { offlineTaskIds.add(it.id) }
        Log.d(TAG, "loadAllTasks loaded=${loadedTasks.size} offline=${offlineTaskIds.size}")
    }

    fun saveAllTasks() {
        prefsManager.taskItems = _allTaskItems.toList()
    }

    fun swapDisplayOrder(from: Int, to: Int) {
        val item1 = taskItems[from] as? TaskItem ?: return
        val item2 = taskItems[to] as? TaskItem ?: return

        val tmp = item1.displayOrder
        item1.displayOrder = item2.displayOrder
        item2.displayOrder = tmp

        taskItems.add(to, taskItems.removeAt(from))
    }

    private fun determineNextDisplayOrder(forListId: String): Int {
        return _allTaskItems
            .filter { it.listId == forListId }
            .maxOfOrNull { it.displayOrder }?.plus(1) ?: 0
    }

    fun prepareRemoveItem(itemId: String) {
        itemToDeleteOnConfirm?.let { previous ->
            if (previous.id != itemId) {
                commitDeletion(previous)
            }
        }

        val itemIndex = _allTaskItems.indexOfFirst { it.id == itemId }
        if (itemIndex != -1) {
            val item = _allTaskItems[itemIndex]
            recentlyDeletedItem = item
            recentlyDeletedItemOriginalIndex = itemIndex
            itemToDeleteOnConfirm = item

            _allTaskItems.removeAt(itemIndex)
            applySortingAndFiltering(preserveRecentlyDeleted = true)

            viewModelScope.launch {
                _snackbarEvent.emit(SnackbarEvent.ShowUndoDeleteSnackbar(item))
            }
        }
    }

    fun confirmRemoveItem() {
        itemToDeleteOnConfirm?.let { commitDeletion(it) }

        saveAllTasks()
        recentlyDeletedItem = null
        recentlyDeletedItemOriginalIndex = -1
        itemToDeleteOnConfirm = null
    }

    private fun commitDeletion(item: TaskItem) {
        if (auth.currentUser != null && !item.isOffline) {
            val uid = auth.currentUser!!.uid
            viewModelScope.launch {
                try {
                    firestore.collection("tasks")
                        .document(uid)
                        .collection("user_tasks")
                        .document(item.id)
                        .delete()
                        .await()
                } catch (e: Exception) {
                    Log.e(TAG, "commitDeletion ${item.id} delete FAILED", e)
                }
            }
        }
    }

    fun undoRemoveItem() {
        recentlyDeletedItem?.let { itemToRestore ->
            if (recentlyDeletedItemOriginalIndex != -1 && recentlyDeletedItemOriginalIndex <= _allTaskItems.size) {
                _allTaskItems.add(recentlyDeletedItemOriginalIndex, itemToRestore)
            } else {
                _allTaskItems.add(itemToRestore)
            }

            itemToDeleteOnConfirm = null

            recentlyDeletedItem = null
            recentlyDeletedItemOriginalIndex = -1
            applySortingAndFiltering()

            saveAllTasks()
        }
    }

    fun toggleCompleted(itemId: String) {
        val indexInAll = _allTaskItems.indexOfFirst { it.id == itemId }
        if (indexInAll != -1) {
            val oldItem = _allTaskItems[indexInAll]
            val updatedItem = oldItem.copy(isCompleted = !oldItem.isCompleted)
            _allTaskItems[indexInAll] = updatedItem

            saveAllTasks()
            applySortingAndFiltering()

            if (auth.currentUser != null && !updatedItem.isOffline) {
                updateItem(updatedItem)
            }
        }
    }

    fun clearTasksForList(listIdToClear: String) {
        if (recentlyDeletedItem?.listId == listIdToClear) {
            recentlyDeletedItem = null
            recentlyDeletedItemOriginalIndex = -1
        }
        val toDelete = _allTaskItems.filter { it.listId == listIdToClear }
        val toDeleteIds = toDelete.map { it.id }.toSet()
        val tasksWereRemoved = _allTaskItems.removeAll { it.listId == listIdToClear }
        offlineTaskIds.removeAll(toDeleteIds)
        if (tasksWereRemoved) {
            saveAllTasks()
            applySortingAndFiltering()
        }

        if (auth.currentUser != null) {
            val uid = auth.currentUser!!.uid
            viewModelScope.launch {
                toDelete.filter { !it.isOffline }.forEach { task ->
                    try {
                        firestore.collection("tasks").document(uid)
                            .collection("user_tasks").document(task.id).delete().await()
                    } catch (_: Exception) { }
                }
            }
        }
    }

    fun setSortCriteria(option: SortOption, order: SortOrder) {
        if (currentSortOption != option || currentSortOrder != order) {
            currentSortOption = option
            currentSortOrder = order
            prefsManager.sortOption = option
            prefsManager.sortOrder = order
            applySortingAndFiltering()
        }
    }

    fun updateMultipleFilterStates(newStates: Map<FilterableAttribute, FilterState>) {
        var changed = false
        val attributesToRemove = filterStates.keys.filterNot { it in newStates.keys }
        attributesToRemove.forEach { attribute ->
            if (filterStates.remove(attribute) != null) changed = true
        }
        newStates.forEach { (attribute, newState) ->
            if (filterStates[attribute] != newState) {
                filterStates[attribute] = newState
                changed = true
            }
        }
        if (changed) applySortingAndFiltering()
    }

    fun resetAllFilters() {
        if (filterStates.isNotEmpty()) {
            filterStates.clear()
            applySortingAndFiltering()
        }
    }

    // ──────────────────────── SORTING & FILTERING ────────────────────────

    private fun applySortingAndFiltering(preserveRecentlyDeleted: Boolean = false) {
        val currentRecentlyDeleted = if (preserveRecentlyDeleted) recentlyDeletedItem else null
        val tempAllTaskItems = _allTaskItems.toMutableList()
        when {
            currentRecentlyDeleted != null && !tempAllTaskItems.contains(currentRecentlyDeleted) -> {
            }
        }

        taskItems.clear()
        var tasksToProcess = if (currentSelectedListId != null) {
            _allTaskItems.filter { it.listId == currentSelectedListId }
        } else emptyList()

        val currentQuery = searchQuery.value
        if (currentQuery.isNotBlank()) {
            tasksToProcess = tasksToProcess.filter { task ->
                task.task.contains(currentQuery, ignoreCase = true) ||
                        (task.description?.contains(currentQuery, ignoreCase = true) == true)
            }
        }

        if (filterStates.isNotEmpty()) {
            tasksToProcess = tasksToProcess.filter { task ->
                val includedFilters = filterStates.filterValues { it == FilterState.INCLUDED }.keys
                val matchesIncluded = includedFilters.isEmpty() || includedFilters.any { attribute -> task.matchesAttribute(attribute) }

                val excludedFilters = filterStates.filterValues { it == FilterState.EXCLUDED }.keys
                val matchesExcluded = excludedFilters.none { attribute -> task.matchesAttribute(attribute) }

                matchesIncluded && matchesExcluded
            }
        }

        val sortedTasks = sortTasks(tasksToProcess, currentSortOption, currentSortOrder)

        if (currentSortOption != SortOption.FREE_SORTING && sortedTasks.isNotEmpty()) {
            val groupedItems = mutableListOf<Any>()
            var lastHeader: String? = null
            for (task in sortedTasks) {
                task.currentHeader = getHeaderForTask(task, currentSortOption)
                if (task.currentHeader != lastHeader) {
                    groupedItems.add(task.currentHeader)
                    lastHeader = task.currentHeader
                }
                groupedItems.add(task)
            }
            taskItems.addAll(groupedItems)
        } else {
            sortedTasks.forEach { it.currentHeader = "" }
            taskItems.addAll(sortedTasks)
        }
    }

    private fun getHeaderForTask(task: TaskItem, sortOption: SortOption): String {
        return when (sortOption) {
            SortOption.COMPLETENESS -> if (task.isCompleted) "Completed" else "Not Completed"
            SortOption.IMPORTANCE -> "Importance: ${task.priority.name.lowercase().replaceFirstChar { it.titlecase() }}"
            SortOption.DUE_DATE -> {
                if (task.dueDateMillis == null) "No Due Date"
                else SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(task.dueDateMillis))
            }
            SortOption.CREATION_DATE -> SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(task.creationTimestamp))
            SortOption.NAME -> task.task.firstOrNull()?.uppercaseChar()?.toString() ?: "Unknown"
            SortOption.FREE_SORTING -> ""
        }
    }

    private fun TaskItem.matchesAttribute(attribute: FilterableAttribute): Boolean {
        return when (attribute) {
            FilterableAttribute.HAS_DESCRIPTION -> this.description?.isNotBlank() == true
            FilterableAttribute.IS_LOW_PRIORITY -> this.priority == Priority.LOW
            FilterableAttribute.IS_HIGH_PRIORITY -> this.priority == Priority.HIGH
            FilterableAttribute.IS_HIGHEST_PRIORITY -> this.priority == Priority.HIGHEST
            FilterableAttribute.HAS_DUE_DATE -> this.dueDateMillis != null
            FilterableAttribute.HAS_DUE_TIME -> this.dueTimeHour != null && this.dueTimeMinute != null
        }
    }

    private fun sortTasks(tasks: List<TaskItem>, option: SortOption, order: SortOrder): List<TaskItem> {
        val comparator: Comparator<TaskItem> = when (option) {
            SortOption.FREE_SORTING -> compareBy { it.displayOrder }
            SortOption.CREATION_DATE -> compareBy<TaskItem> { it.creationTimestamp }.thenBy { it.displayOrder }
            SortOption.DUE_DATE -> compareByDescending<TaskItem> { it.dueDateMillis == null }
                .thenBy { it.dueDateMillis }.thenBy { it.displayOrder }
            SortOption.COMPLETENESS -> compareBy<TaskItem> { it.isCompleted }.thenBy { it.displayOrder }
            SortOption.NAME -> compareBy<TaskItem, String>(String.CASE_INSENSITIVE_ORDER) { it.task }.thenBy { it.displayOrder }
            SortOption.IMPORTANCE -> compareByDescending<TaskItem> { it.priority.ordinal }.thenBy { it.displayOrder }
        }
        return if (order == SortOrder.ASCENDING) tasks.sortedWith(comparator) else tasks.sortedWith(comparator.reversed())
    }

    companion object {
        const val DEFAULT_LIST_ID = "default_my_tasks_list_id"
    }
}