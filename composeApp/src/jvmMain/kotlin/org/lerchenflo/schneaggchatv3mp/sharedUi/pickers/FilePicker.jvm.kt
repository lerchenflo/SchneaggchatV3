package org.lerchenflo.schneaggchatv3mp.sharedUi.pickers

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import java.awt.FileDialog
import java.awt.Frame

@Composable
actual fun rememberFilePicker(onPicked: (List<PickedFile>) -> Unit): () -> Unit {
    val currentOnPicked by rememberUpdatedState(onPicked)
    return {
        val dialog = FileDialog(null as Frame?).apply { isMultipleMode = true }
        // Waits here until the window is closed, the app behind it keeps drawing
        dialog.isVisible = true
        val files = dialog.files.mapNotNull { pickedFileAt(it.absolutePath) }
        dialog.dispose()
        if (files.isNotEmpty()) currentOnPicked(files)
    }
}
