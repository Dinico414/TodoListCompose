package com.xenonware.todolist.viewmodel.classes

import com.google.firebase.firestore.Exclude
import kotlinx.serialization.Serializable

@Suppress("unused")
@Serializable
data class TodoItem(
    @Serializable(with = StringOrIntSerializer::class)
    var id: String = "",
    var title: String = "",
    @get:Exclude var isSelectedForAction: Boolean = false,
    var updatedAt: Long = 0L,
    @get:Exclude
    @Deprecated("Groups are always online; this is only a legacy decode target.")
    @Suppress("DEPRECATION")
    var isOffline: Boolean = false
) {
    constructor() : this(id = "", title = "", isSelectedForAction = false, isOffline = false)

}
