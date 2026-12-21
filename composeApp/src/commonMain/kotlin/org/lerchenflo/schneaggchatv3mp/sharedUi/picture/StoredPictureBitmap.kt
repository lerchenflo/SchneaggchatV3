package org.lerchenflo.schneaggchatv3mp.sharedUi.picture

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.decodeToImageBitmap
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readByteArray
import org.lerchenflo.schneaggchatv3mp.utilities.media.PictureManager

/**
 * The stored picture [storedPicture] (as kept in the database) as an [ImageBitmap], for code that
 * draws the picture itself (map markers). Reads the file, so call it off the composition. Null when
 * there is none or it can't be read.
 */
fun PictureManager.readStoredBitmap(storedPicture: String): ImageBitmap? {
    if (storedPicture.isBlank()) return null
    return runCatching {
        SystemFileSystem.source(Path(path(storedPicture))).buffered().readByteArray().decodeToImageBitmap()
    }.getOrNull()
}
