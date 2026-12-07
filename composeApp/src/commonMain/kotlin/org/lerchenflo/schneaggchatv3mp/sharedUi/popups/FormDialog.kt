package org.lerchenflo.schneaggchatv3mp.sharedUi.popups

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import org.jetbrains.compose.resources.stringResource
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.cancel

/**
 * A dialog with text fields on [KeyboardSafeDialog]: [title] and [content] scroll, [problem] and
 * the buttons below them stay in view.
 *
 * @param isSaving shows a spinner in the confirm button and locks it
 * @param problem what stops the confirm, in the error color above the buttons
 */
@Composable
fun FormDialog(
    title: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    confirmEnabled: Boolean = true,
    isSaving: Boolean = false,
    problem: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    KeyboardSafeDialog(
        onDismiss = onDismiss,
        confirmButton = {
            Button(onClick = onConfirm, enabled = confirmEnabled && !isSaving) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text(text = confirmText)
                }
            }
        },
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())
        ) {
            KeyboardSafeDialogTitle(text = title)
            content()
        }
        if (problem != null) {
            Text(text = problem, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
        }
    }
}

/**
 * A dialog that is always fully visible between the status bar and the keyboard, with a cancel
 * button. [content] gets the height the buttons leave and has to scroll by itself. A tap next to
 * the dialog doesn't close it, so typed text doesn't get lost.
 */
@Composable
fun KeyboardSafeDialog(
    onDismiss: () -> Unit,
    confirmButton: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        properties = formDialogProperties(),
        // The dialog takes the whole window and centers its card in the space the keyboard leaves
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .imePadding()
            .padding(horizontal = 24.dp, vertical = 8.dp)
            .wrapContentSize(),
        text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp), content = content) },
        confirmButton = confirmButton,
        dismissButton = { TextButton(onClick = onDismiss) { Text(text = stringResource(Res.string.cancel)) } },
    )
}

/** Belongs into the scrolling part, else nothing is left for the fields in landscape with the keyboard open. */
@Composable
fun KeyboardSafeDialogTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineSmall,
        color = AlertDialogDefaults.titleContentColor,
        modifier = Modifier.padding(bottom = 8.dp),
    )
}

/** The whole window for the dialog, which then keeps itself above the keyboard; no closing by a tap next to it. */
internal expect fun formDialogProperties(): DialogProperties
