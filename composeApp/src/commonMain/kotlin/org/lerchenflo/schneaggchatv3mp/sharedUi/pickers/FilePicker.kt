package org.lerchenflo.schneaggchatv3mp.sharedUi.pickers

import androidx.compose.runtime.Composable
import kotlinx.io.RawSource
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem

/**
 * A file the user picked with [rememberFilePicker]. It still lies where it was and is only readable while
 * the app runs: copy it before sending.
 */
class PickedFile(
    /** Name with its ending. */
    val name: String,
    /** In bytes, null when the app the file comes from doesn't tell: count while copying then. */
    val size: Long?,
    /** Opens the file for reading piece by piece, only once: iPhone deletes its copy then. Throws when it is gone. */
    val open: () -> RawSource,
)

/**
 * The system's own window to pick files of every type, several at once. Needs no permission.
 * @param onPicked gets the picked files, never an empty list; not called when the user cancels
 * @return opens the window
 * Keywords: pick, choose, select, file, document, attach, multiple
 */
@Composable
expect fun rememberFilePicker(onPicked: (List<PickedFile>) -> Unit): () -> Unit

/**
 * The [PickedFile] for a file the app can read at [path], null for a folder or when it is gone.
 * Keywords: picked, file, path, size, name
 */
internal fun pickedFileAt(path: String): PickedFile? {
    val file = Path(path)
    val metadata = SystemFileSystem.metadataOrNull(file)?.takeIf { it.isRegularFile } ?: return null
    return PickedFile(name = file.name, size = metadata.size, open = { SystemFileSystem.source(file) })
}
