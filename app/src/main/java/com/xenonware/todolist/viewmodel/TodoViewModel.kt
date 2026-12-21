package com.xenonware.todolist.viewmodel

import android.app.Application
import android.util.Log
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateSetOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.xenonware.todolist.R
import com.xenonware.todolist.data.SharedPreferenceManager
import com.xenonware.todolist.viewmodel.classes.TodoItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

private const val TAG = "Sync"

const val DEFAULT_LIST_ID = "default_my_tasks_list_id"

class TodoViewModel(
    application: Application,
    private val taskViewModel: TaskViewModel
) : AndroidViewModel(application) {

    private val prefsManager = SharedPreferenceManager(application.applicationContext)
    private val resources = application.resources
    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()

    private val defaultListName: String = resources.getString(R.string.my_tasklist)

    val drawerItems = mutableStateListOf<TodoItem>()


    private val _selectedDrawerItemId = mutableStateOf(DEFAULT_LIST_ID)
    val selectedDrawerItemId: State<String> = _selectedDrawerItemId

    var isDrawerSelectionModeActive by mutableStateOf(false)
        private set

    var showAddListDialog by mutableStateOf(false)
    var showRenameListDialog by mutableStateOf(false)
    var itemToRenameId by mutableStateOf<String?>(null)
    var itemToRenameCurrentName by mutableStateOf("")
    var showConfirmDeleteDialog by mutableStateOf(false)

    val drawerOpenFlow = MutableStateFlow(false)

    private var firestoreListener: ListenerRegistration? = null

    private val _syncError = MutableStateFlow<String?>(null)

    private var currentTodoId = 1
    private val syncingTodoIds = mutableStateSetOf<String>()
    private val offlineTodoIds = mutableStateSetOf<String>()

    init {
        loadDrawerItems()
        auth.addAuthStateListener { firebaseAuth ->
            val user = firebaseAuth.currentUser
            Log.d(TAG, "TodoVM auth state changed, user=${user?.uid}")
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

        startFirestoreListener(uid)

        if (signedInForUid == uid) {
            Log.d(TAG, "TodoVM.onSignedIn uid=$uid (already reconciled)")
            return
        }
        signedInForUid = uid
        Log.d(TAG, "TodoVM.onSignedIn uid=$uid")

        syncListsToCloud(uid)
    }

    fun onSignedOut() {
        val hadSignedInThisSession = signedInForUid != null

        firestoreListener?.remove()
        firestoreListener = null
        signedInForUid = null

        if (!hadSignedInThisSession) {
            Log.d(TAG, "TodoVM onSignedOut ignored (transient null before first sign-in)")
            return
        }

        val localLists = drawerItems.filter { it.id == DEFAULT_LIST_ID }
        if (localLists.size != drawerItems.size) {
            drawerItems.clear()
            drawerItems.addAll(localLists)
            if (drawerItems.none { it.id == DEFAULT_LIST_ID }) {
                drawerItems.add(
                    0,
                    TodoItem(
                        id = DEFAULT_LIST_ID,
                        title = defaultListName,
                        isSelectedForAction = false,
                        isOffline = false
                    )
                )
            }
            saveDrawerItems()
            _selectedDrawerItemId.value = DEFAULT_LIST_ID
            taskViewModel.currentSelectedListId = DEFAULT_LIST_ID
        }
    }

    private fun loadDrawerItems() {
        val loadedItems = prefsManager.drawerTodoItems.toMutableList()
        if (loadedItems.none { it.id == DEFAULT_LIST_ID }) {
            loadedItems.add(
                0,
                TodoItem(
                    id = DEFAULT_LIST_ID,
                    title = defaultListName,
                    isSelectedForAction = false,
                    updatedAt = System.currentTimeMillis()
                )
            )
            prefsManager.drawerTodoItems = loadedItems
        }
        var migratedGroups = 0
        val normalized = loadedItems.map { item ->
            @Suppress("DEPRECATION")
            if (item.isOffline) {
                migratedGroups++
                item.copy(isOffline = false)
            } else {
                item
            }
        }

        drawerItems.clear()
        drawerItems.addAll(normalized)
        drawerItems.replaceAll { it.copy(isSelectedForAction = false) }

        if (migratedGroups > 0) {
            prefsManager.drawerTodoItems = drawerItems.toList()
            Log.d(TAG, "TodoVM migrated $migratedGroups offline group(s) to online")
        }

        currentTodoId = if (drawerItems.isNotEmpty()) {
            (drawerItems.maxOfOrNull { it.id.toIntOrNull() ?: 0 } ?: 0) + 1
        } else {
            1
        }

        offlineTodoIds.clear()

        if (drawerItems.none { it.id == _selectedDrawerItemId.value }) {
            _selectedDrawerItemId.value = DEFAULT_LIST_ID
        }

        taskViewModel.currentSelectedListId = _selectedDrawerItemId.value
        isDrawerSelectionModeActive = false
        Log.d(TAG, "TodoVM loadDrawerItems loaded=${drawerItems.size}")
    }

    private fun startFirestoreListener(userId: String) {
        if (firestoreListener != null) return
        Log.d(TAG, "TodoVM startFirestoreListener for uid=$userId")

        firestoreListener = firestore.collection("tasks").document(userId).collection("user_lists")
            .addSnapshotListener { snapshot, e ->
                if (e != null) {
                    Log.e(TAG, "TodoVM listener ERROR", e)
                    _syncError.value = e.localizedMessage ?: "Group listener failed"
                    return@addSnapshotListener
                }
                if (snapshot == null) return@addSnapshotListener
                Log.d(TAG, "TodoVM listener fired, ${snapshot.documentChanges.size} change(s), " +
                    "${snapshot.documents.size} doc(s), fromCache=${snapshot.metadata.isFromCache}")

                for (change in snapshot.documentChanges) {
                    val item = try {
                        change.document.toObject(TodoItem::class.java).let { raw ->
                            val resolvedId = raw.id.ifBlank { change.document.id }
                            raw.copy(id = resolvedId)
                        }
                    } catch (ex: Exception) {
                        Log.e(TAG, "TodoVM failed to parse document ${change.document.id}", ex)
                        null
                    }
                    if (item == null) continue

                    when (change.type) {
                        DocumentChange.Type.ADDED -> {
                            val index = drawerItems.indexOfFirst { it.id == item.id }
                            if (index == -1) {
                                Log.d(TAG, "TodoVM remote ADD ${item.id}")
                                drawerItems.add(item.copy(isOffline = false))
                            } else {
                                val newItem = item.copy(isOffline = false)
                                if (drawerItems[index] != newItem) {
                                    Log.d(TAG, "TodoVM remote ADD-as-MOD ${item.id}")
                                    drawerItems[index] = newItem
                                }
                            }
                        }
                        DocumentChange.Type.MODIFIED -> {
                            val index = drawerItems.indexOfFirst { it.id == item.id }
                            if (index != -1) {
                                val newItem = item.copy(isOffline = false)
                                if (drawerItems[index] != newItem) {
                                    Log.d(TAG, "TodoVM remote MOD ${item.id}")
                                    drawerItems[index] = newItem
                                }
                            } else {
                                Log.d(TAG, "TodoVM remote MOD-as-ADD ${item.id}")
                                drawerItems.add(item.copy(isOffline = false))
                            }
                        }
                        DocumentChange.Type.REMOVED -> {
                            val index = drawerItems.indexOfFirst { it.id == item.id }
                            if (index != -1) {
                                Log.d(TAG, "TodoVM remote DEL ${item.id}")
                                if (_selectedDrawerItemId.value == item.id) {
                                    _selectedDrawerItemId.value = DEFAULT_LIST_ID
                                    taskViewModel.currentSelectedListId = DEFAULT_LIST_ID
                                }
                                drawerItems.removeAt(index)
                                taskViewModel.clearTasksForList(item.id)
                            }
                        }
                    }
                }
                saveDrawerItems()

                uploadGroupsMissingFromCloud(userId, snapshot.documents.map { it.id }.toSet())
            }
    }


    private fun uploadGroupsMissingFromCloud(userId: String, cloudIds: Set<String>) {
        if (auth.currentUser?.uid != userId) return

        val missing = drawerItems.filter { it.id !in cloudIds && it.id !in syncingTodoIds }
        if (missing.isEmpty()) return

        syncingTodoIds.addAll(missing.map { it.id })
        viewModelScope.launch {
            try {
                val batch = firestore.batch()
                val listsRef = firestore.collection("tasks").document(userId)
                    .collection("user_lists")
                missing.forEach { list ->
                    Log.d(TAG, "TodoVM pushing missing group ${list.id} (${list.title})")
                    batch.set(
                        listsRef.document(list.id),
                        list.copy(updatedAt = System.currentTimeMillis())
                    )
                }
                batch.commit().await()
                Log.d(TAG, "TodoVM pushed ${missing.size} missing group(s)")
                _syncError.value = null
            } catch (e: Exception) {
                Log.e(TAG, "TodoVM failed to push missing groups", e)
                _syncError.value = e.localizedMessage ?: "Group upload failed"
            } finally {
                syncingTodoIds.removeAll(missing.map { it.id }.toSet())
            }
        }
    }

    private fun syncListsToCloud(userId: String) {
        val localLists = drawerItems.toList()
        if (localLists.isEmpty()) return

        viewModelScope.launch {
            val cloudListIds = try {
                firestore.collection("tasks").document(userId).collection("user_lists")
                    .get().await().documents.map { it.id }.toSet()
            } catch (e: Exception) {
                Log.e(TAG, "TodoVM could not read cloud list ids, skipping upload", e)
                return@launch
            }

            val toUpload = localLists.filter { list ->
                list.id !in syncingTodoIds && list.id !in cloudListIds
            }
            if (toUpload.isEmpty()) return@launch

            syncingTodoIds.addAll(toUpload.map { it.id })
            try {
                val batch = firestore.batch()
                val listsRef = firestore.collection("tasks").document(userId).collection("user_lists")
                toUpload.forEach { list ->
                    batch.set(
                        listsRef.document(list.id),
                        list.copy(updatedAt = System.currentTimeMillis())
                    )
                }
                batch.commit().await()
                toUpload.forEach { offlineTodoIds.remove(it.id) }
                Log.d(TAG, "TodoVM uploaded ${toUpload.size} list(s)")
            } catch (e: Exception) {
                Log.e(TAG, "TodoVM initial list upload FAILED for ${toUpload.map { it.id }}", e)
                _syncError.value = e.localizedMessage ?: "List upload failed"
            } finally {
                syncingTodoIds.removeAll(toUpload.map { it.id }.toSet())
            }
        }
    }

    fun saveDrawerItems() {
        prefsManager.drawerTodoItems = drawerItems.toList()
    }

    fun onDrawerItemClick(itemId: String) {
        if (!isDrawerSelectionModeActive) {
            if (_selectedDrawerItemId.value != itemId) {
                _selectedDrawerItemId.value = itemId
                taskViewModel.currentSelectedListId = itemId
                drawerItems.replaceAll { it.copy(isSelectedForAction = false) }
                isDrawerSelectionModeActive = false
            }
        } else {
            val index = drawerItems.indexOfFirst { it.id == itemId }
            if (index != -1) {
                val item = drawerItems[index]
                drawerItems[index] = item.copy(isSelectedForAction = !item.isSelectedForAction)
                if (drawerItems.none { it.isSelectedForAction }) {
                    isDrawerSelectionModeActive = false
                }
            }
        }
    }

    fun onItemLongClick(itemId: String) {
        if (!isDrawerSelectionModeActive) {
            isDrawerSelectionModeActive = true
        }
        val index = drawerItems.indexOfFirst { it.id == itemId }
        if (index != -1) {
            val item = drawerItems[index]
            drawerItems[index] = item.copy(isSelectedForAction = !item.isSelectedForAction)

            if (drawerItems.none { it.isSelectedForAction }) {
                isDrawerSelectionModeActive = false
            }
        }
    }

    fun onItemCheckedChanged(itemId: String, isChecked: Boolean) {
        val index = drawerItems.indexOfFirst { it.id == itemId }
        if (index != -1) {
            drawerItems[index] = drawerItems[index].copy(isSelectedForAction = isChecked)
            if (!isChecked && drawerItems.none { it.isSelectedForAction }) {
                isDrawerSelectionModeActive = false
            } else if (isChecked) {
                isDrawerSelectionModeActive = true
            }
        }
    }

    fun clearAllSelections() {
        drawerItems.replaceAll { it.copy(isSelectedForAction = false) }
        isDrawerSelectionModeActive = false
    }

    fun openAddListDialog() {
        showAddListDialog = true
    }

    fun closeAddListDialog() {
        showAddListDialog = false
    }

    fun onConfirmAddNewList(newListName: String) {
        if (newListName.isNotBlank()) {
            val newListId = java.util.UUID.randomUUID().toString()
            val newItem = TodoItem(
                id = newListId,
                title = newListName.trim(),
                isSelectedForAction = false,
                updatedAt = System.currentTimeMillis()
            )
            drawerItems.add(newItem)
            saveDrawerItems()
            _selectedDrawerItemId.value = newListId
            taskViewModel.currentSelectedListId = newListId
            isDrawerSelectionModeActive = false
            drawerItems.replaceAll { it.copy(isSelectedForAction = false) }

            val user = auth.currentUser
            if (user != null) {
                syncingTodoIds.add(newListId)
                viewModelScope.launch {
                    try {
                        Log.d(TAG, "onConfirmAddNewList $newListId pushing to Firestore")
                        firestore.collection("tasks").document(user.uid)
                            .collection("user_lists")
                            .document(newListId)
                            .set(newItem)
                            .await()
                        Log.d(TAG, "onConfirmAddNewList $newListId pushed OK")
                    } catch (e: Exception) {
                        Log.e(TAG, "onConfirmAddNewList $newListId push FAILED", e)
                        _syncError.value = e.localizedMessage ?: "Group upload failed"
                    } finally {
                        syncingTodoIds.remove(newListId)
                    }
                }
            } else {
                Log.d(TAG, "onConfirmAddNewList $newListId no signed-in user, kept local until sign-in")
            }
        }
        closeAddListDialog()
    }

    fun openRenameListDialog(itemId: String, currentName: String) {
        itemToRenameId = itemId
        itemToRenameCurrentName = currentName
        showRenameListDialog = true
    }

    fun closeRenameListDialog() {
        showRenameListDialog = false
        itemToRenameId = null
        itemToRenameCurrentName = ""
    }

    fun onConfirmRenameList(newName: String) {
        if (newName.isNotBlank()) {
            itemToRenameId?.let { idToRename ->
                val index = drawerItems.indexOfFirst { it.id == idToRename }
                if (index != -1) {
                    val updatedItem = drawerItems[index].copy(
                        title = newName.trim(),
                        updatedAt = System.currentTimeMillis()
                    )
                    drawerItems[index] = updatedItem
                    saveDrawerItems()


                    val user = auth.currentUser
                    if (user != null) {
                        syncingTodoIds.add(idToRename)
                        viewModelScope.launch {
                            try {
                                Log.d(TAG, "onConfirmRenameList $idToRename pushing")
                                firestore.collection("tasks").document(user.uid)
                                    .collection("user_lists")
                                    .document(idToRename)
                                    .set(updatedItem)
                                    .await()
                                Log.d(TAG, "onConfirmRenameList $idToRename pushed OK")
                            } catch (e: Exception) {
                                Log.e(TAG, "onConfirmRenameList $idToRename push FAILED", e)
                                _syncError.value = e.localizedMessage ?: "Group rename failed"
                            } finally {
                                syncingTodoIds.remove(idToRename)
                            }
                        }
                    }
                }
            }
        }
        closeRenameListDialog()
        itemToRenameId?.let { deselectedId ->
            val index = drawerItems.indexOfFirst { it.id == deselectedId }
            if (index != -1 && drawerItems[index].isSelectedForAction) {
                drawerItems[index] = drawerItems[index].copy(isSelectedForAction = false)
                if (drawerItems.none { it.isSelectedForAction }) {
                    isDrawerSelectionModeActive = false
                }
            }
        }
    }

    fun openConfirmDeleteDialog() {
        if (drawerItems.any { it.isSelectedForAction }) {
            showConfirmDeleteDialog = true
        }
    }

    fun closeConfirmDeleteDialog() {
        showConfirmDeleteDialog = false
    }

    fun onConfirmDeleteSelected() {
        val itemsToProcess = drawerItems.filter { it.isSelectedForAction }.toList()
        var selectedListWasAlteredOrRemoved = false
        val user = auth.currentUser

        itemsToProcess.forEach { item ->
            if (item.id == DEFAULT_LIST_ID) {
                val defaultListIndex = drawerItems.indexOfFirst { it.id == DEFAULT_LIST_ID }
                if (defaultListIndex != -1) {
                    val updatedDefault = drawerItems[defaultListIndex].copy(title = defaultListName, isSelectedForAction = false)
                    drawerItems[defaultListIndex] = updatedDefault

                    if (user != null) {
                        viewModelScope.launch {
                            try {
                                Log.d(TAG, "onConfirmDeleteSelected resetting default list")
                                firestore.collection("tasks").document(user.uid)
                                    .collection("user_lists")
                                    .document(DEFAULT_LIST_ID)
                                    .set(updatedDefault)
                                    .await()
                                Log.d(TAG, "onConfirmDeleteSelected default list reset OK")
                            } catch (e: Exception) {
                                Log.e(TAG, "onConfirmDeleteSelected default list reset FAILED", e)
                            }
                        }
                    }
                }
                taskViewModel.clearTasksForList(DEFAULT_LIST_ID)
                if(_selectedDrawerItemId.value == DEFAULT_LIST_ID) selectedListWasAlteredOrRemoved = true

            } else {
                drawerItems.removeAll { it.id == item.id }
                taskViewModel.clearTasksForList(item.id)
                offlineTodoIds.remove(item.id)
                if (_selectedDrawerItemId.value == item.id) {
                    _selectedDrawerItemId.value = DEFAULT_LIST_ID
                    taskViewModel.currentSelectedListId = DEFAULT_LIST_ID
                    selectedListWasAlteredOrRemoved = true
                }

                if (user != null) {
                    viewModelScope.launch {
                        try {
                            Log.d(TAG, "onConfirmDeleteSelected deleting list ${item.id}")
                            firestore.collection("tasks").document(user.uid)
                                .collection("user_lists")
                                .document(item.id)
                                .delete()
                                .await()
                            Log.d(TAG, "onConfirmDeleteSelected deleted list ${item.id} OK")
                        } catch (e: Exception) {
                            Log.e(TAG, "onConfirmDeleteSelected delete list ${item.id} FAILED", e)
                        }
                    }
                }
            }
        }

        saveDrawerItems()

        if (selectedListWasAlteredOrRemoved) {
            if (drawerItems.none { it.id == _selectedDrawerItemId.value }) {
                _selectedDrawerItemId.value = drawerItems.firstOrNull { it.id == DEFAULT_LIST_ID }?.id ?: drawerItems.firstOrNull()?.id ?: DEFAULT_LIST_ID
                taskViewModel.currentSelectedListId = _selectedDrawerItemId.value
            }
        }
        drawerItems.replaceAll { it.copy(isSelectedForAction = false) }
        isDrawerSelectionModeActive = false
        closeConfirmDeleteDialog()
    }
}