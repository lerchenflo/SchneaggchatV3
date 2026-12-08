package org.lerchenflo.schneaggchatv3mp.sharedUi.buttons

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import sh.calvin.reorderable.ReorderableListItemScope

/** Drag handle for a row of a `ReorderableColumn`: only a drag on it moves the row, a tap does nothing. */
@Composable
fun ReorderableListItemScope.ReorderHandle(
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val hapticFeedback = LocalHapticFeedback.current

    IconButton(
        modifier = modifier.draggableHandle(
            onDragStarted = {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
            },
            onDragStopped = {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.GestureEnd)
            },
        ),
        onClick = {},
    ) {
        Icon(
            imageVector = Icons.Rounded.DragHandle,
            contentDescription = contentDescription,
            modifier = Modifier.size(24.dp)
        )
    }
}
