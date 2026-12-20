package org.lerchenflo.schneaggchatv3mp.sharedUi.picture

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalInspectionMode
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import kotlinx.coroutines.Dispatchers
import org.koin.compose.koinInject
import org.lerchenflo.schneaggchatv3mp.utilities.media.PictureManager

/**
 * Decoding one profile picture costs 20-30ms, and the chat selector shows a screenful of them at
 * once. Bounding the decoder keeps that burst from occupying every core while the list is still
 * being measured and drawn - Coil's default would otherwise spread it over the whole shared pool.
 */
private const val MAX_PARALLEL_DECODES = 3

/**
 * Installs the app wide Coil [ImageLoader], which keeps all fetching and decoding on a bounded
 * background dispatcher instead of the main thread. Safe to call more than once - only the first
 * call wins - but it has to run before the first image is requested.
 */
fun setupImageLoader() {
    SingletonImageLoader.setSafe { context ->
        ImageLoader.Builder(context)
            .decoderCoroutineContext(
                Dispatchers.Default.limitedParallelism(MAX_PARALLEL_DECODES, "CoilDecoder")
            )
            .fetcherCoroutineContext(
                Dispatchers.Default.limitedParallelism(MAX_PARALLEL_DECODES, "CoilFetcher")
            )
            .build()
    }
}

/**
 * What `AsyncImage` loads for [storedPicture], a picture as the database stores it (see
 * [PictureManager]). Null when there is none, and in previews.
 */
@Composable
fun rememberStoredPicture(storedPicture: String?): ImageRequest? {
    if (storedPicture.isNullOrBlank() || LocalInspectionMode.current) return null
    val pictureManager = koinInject<PictureManager>()
    val context = LocalPlatformContext.current
    return remember(storedPicture, pictureManager, context) {
        storedPictureRequest(context, pictureManager, storedPicture)
    }
}

/**
 * The whole stored value is the key in Coil's memory cache, not the file path: a changed profile or
 * group picture keeps its file name but gets a new stored value, so it is read again instead of
 * the old one staying until the app restarts.
 */
internal fun storedPictureRequest(
    context: PlatformContext,
    pictureManager: PictureManager,
    storedPicture: String,
): ImageRequest =
    ImageRequest.Builder(context)
        .data(pictureManager.path(storedPicture))
        .memoryCacheKey(storedPicture)
        .build()
