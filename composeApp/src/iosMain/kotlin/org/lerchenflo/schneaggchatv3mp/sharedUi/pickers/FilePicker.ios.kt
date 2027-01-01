package org.lerchenflo.schneaggchatv3mp.sharedUi.pickers

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.uikit.LocalUIViewController
import platform.Foundation.NSURL
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerViewController
import platform.UniformTypeIdentifiers.UTTypeData
import platform.darwin.NSObject

/** Gets the picked files from iOS, which already copied them into the app's temporary folder. */
private class FilePickerDelegate(
    private val onPicked: (List<PickedFile>) -> Unit
) : NSObject(), UIDocumentPickerDelegateProtocol {
    override fun documentPicker(controller: UIDocumentPickerViewController, didPickDocumentsAtURLs: List<*>) {
        val files = didPickDocumentsAtURLs.mapNotNull { url -> (url as? NSURL)?.path?.let { pickedFileAt(it) } }
        if (files.isNotEmpty()) onPicked(files)
    }
}

@Composable
actual fun rememberFilePicker(onPicked: (List<PickedFile>) -> Unit): () -> Unit {
    val screen = LocalUIViewController.current
    val currentOnPicked by rememberUpdatedState(onPicked)
    // Remembered because iOS doesn't hold it itself
    val delegate = remember { FilePickerDelegate { currentOnPicked(it) } }
    return {
        // UTTypeData: every file, but no folders. As a copy, so it stays readable after the window closed
        val picker = UIDocumentPickerViewController(forOpeningContentTypes = listOf(UTTypeData), asCopy = true)
        picker.allowsMultipleSelection = true
        picker.delegate = delegate
        screen.presentViewController(picker, animated = true, completion = null)
    }
}
