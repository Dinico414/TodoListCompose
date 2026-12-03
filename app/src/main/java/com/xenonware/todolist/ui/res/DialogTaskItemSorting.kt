package com.xenonware.todolist.ui.res

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.toLowerCase
import androidx.compose.ui.window.DialogProperties
import com.xenon.mylibrary.res.XenonDialog
import com.xenon.mylibrary.res.XenonSingleChoiceButtonGroup
import com.xenon.mylibrary.values.IconSizeSmaller
import com.xenon.mylibrary.values.LargerPadding
import com.xenon.mylibrary.values.LargestPadding
import com.xenon.mylibrary.values.MediumPadding
import com.xenonware.todolist.R
import com.xenonware.todolist.viewmodel.SortOption
import com.xenonware.todolist.viewmodel.SortOrder


@Composable
fun SortOption.toDisplayString(): String {
    val lowercaseName = this.name.replace("_", " ").toLowerCase(LocalLocale.current)
    if (lowercaseName.isEmpty()) {
        return ""
    }
    return lowercaseName.replaceFirstChar {
        if (it.isLowerCase()) {
            it.titlecaseChar()
        } else {
            it
        }
    }
}


@Composable
fun DialogTaskItemSorting(
    currentSortOption: SortOption,
    currentSortOrder: SortOrder,
    onDismissRequest: () -> Unit,
    onApplySort: (SortOption, SortOrder) -> Unit,
) {
    var selectedOption by remember { mutableStateOf(currentSortOption) }
    var selectedOrder by remember { mutableStateOf(currentSortOrder) }

    val sortOptions = SortOption.entries
    val sortOrderOptions = SortOrder.entries

    XenonDialog(
        onDismissRequest = onDismissRequest,
        title = stringResource(id = R.string.sort_tasks_description),
        confirmButtonText = stringResource(id = R.string.ok),
        onConfirmButtonClick = {
            onApplySort(selectedOption, selectedOrder)
            onDismissRequest()
        },
        properties = DialogProperties(usePlatformDefaultWidth = true),
        contentManagesScrolling = false
    ) {
        Column {
            XenonSingleChoiceButtonGroup(
                options = sortOrderOptions,
                selectedOption = selectedOrder,
                onOptionSelect = { order -> selectedOrder = order },
                label = { order ->
                    when (order) {
                        SortOrder.ASCENDING -> stringResource(R.string.ascending_label)
                        SortOrder.DESCENDING -> stringResource(R.string.descending_label)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                containerColor = colorScheme.surfaceContainerLow,
                selectedContainerColor = colorScheme.primary,
                contentColor = colorScheme.onSurface,
                selectedContentColor = colorScheme.onPrimary,
                icon = { order, isSelected ->
                    val iconTint = if (isSelected) colorScheme.onPrimary else colorScheme.onSurface
                    when (order) {
                        SortOrder.ASCENDING -> Icon(
                            painter = painterResource(id = R.drawable.sort_ascending),
                            contentDescription = stringResource(R.string.ascending_label),
                            tint = iconTint,
                            modifier = Modifier
                                .padding(end = MediumPadding)
                                .size(IconSizeSmaller)
                        )

                        SortOrder.DESCENDING -> Icon(
                            painter = painterResource(id = R.drawable.sort_descending),
                            contentDescription = stringResource(R.string.descending_label),
                            tint = iconTint,
                            modifier = Modifier
                                .padding(end = MediumPadding)
                                .size(IconSizeSmaller)
                        )
                    }
                }
            )

            Spacer(Modifier.height(LargestPadding))

            Column(Modifier.selectableGroup()) {
                sortOptions.forEach { option ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(100.0f))
                            .selectable(
                                selected = (option == selectedOption),
                                onClick = { selectedOption = option },
                                role = Role.RadioButton
                            ), verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = (option == selectedOption),
                            onClick = { selectedOption = option })
                        Spacer(Modifier.width(LargerPadding))
                        Text(
                            text = option.toDisplayString(),
                            style = typography.bodyLarge,
                            color = colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

