package org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggrodeo

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.decodeToImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readByteArray
import org.lerchenflo.schneaggchatv3mp.utilities.media.PictureManager

/** Profile pictures for the canvas, by user id. [storedPictures] that can't be read are left out. */
internal suspend fun PictureManager.loadRodeoPictures(storedPictures: Map<String, String>): Map<String, ImageBitmap> = withContext(Dispatchers.IO) {
    storedPictures.mapNotNull { (userId, storedPicture) -> loadPicture(storedPicture)?.let { userId to it } }.toMap()
}

private fun PictureManager.loadPicture(storedPicture: String): ImageBitmap? {
    if (storedPicture.isBlank()) return null
    return runCatching {
        SystemFileSystem.source(Path(path(storedPicture))).buffered().use { it.readByteArray() }.decodeToImageBitmap()
    }.getOrNull()
}
