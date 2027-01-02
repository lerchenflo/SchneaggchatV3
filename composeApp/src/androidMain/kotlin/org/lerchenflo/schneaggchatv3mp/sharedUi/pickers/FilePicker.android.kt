package org.lerchenflo.schneaggchatv3mp.sharedUi.pickers

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.io.asSource
import java.io.FileNotFoundException

@Composable
actual fun rememberFilePicker(onPicked: (List<PickedFile>) -> Unit): () -> Unit {
    val contentResolver = LocalContext.current.applicationContext.contentResolver
    val scope = rememberCoroutineScope()
    val currentOnPicked by rememberUpdatedState(onPicked)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        scope.launch {
            // A cloud app may ask its server for the name
            val files = withContext(Dispatchers.IO) { uris.map { contentResolver.pickedFile(it) } }
            if (files.isNotEmpty()) currentOnPicked(files)
        }
    }
    return {
        try {
            launcher.launch(arrayOf("*/*"))
        } catch (e: Exception) {
            Log.w("FilePicker", "No app to pick files", e)
        }
    }
}

/**
 * Asks the app behind [uri] for name and size of the file. Without a name the end of the link is used.
 * Keywords: picked, file, uri, name, size, content resolver
 */
private fun ContentResolver.pickedFile(uri: Uri): PickedFile {
    var name: String? = null
    var size: Long? = null
    try {
        query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { row ->
            if (row.moveToFirst()) {
                val nameColumn = row.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeColumn = row.getColumnIndex(OpenableColumns.SIZE)
                if (nameColumn >= 0) name = row.getString(nameColumn)
                if (sizeColumn >= 0 && !row.isNull(sizeColumn)) size = row.getLong(sizeColumn)
            }
        }
    } catch (e: Exception) {
        Log.w("FilePicker", "Name and size of the picked file not readable", e)
    }
    return PickedFile(
        name = name ?: uri.lastPathSegment?.substringAfterLast('/').orEmpty(),
        size = size,
        open = { openInputStream(uri)?.asSource() ?: throw FileNotFoundException("Picked file is gone") },
    )
}
