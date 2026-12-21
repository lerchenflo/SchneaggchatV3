package org.lerchenflo.schneaggchatv3mp.sharedUi.picture

import androidx.compose.ui.graphics.ImageBitmap
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.size.Precision
import org.lerchenflo.schneaggchatv3mp.utilities.media.PictureManager

/**
 * Loads [url] through the app's Coil loader (with its memory and disk cache) as an [ImageBitmap],
 * for code that draws the picture itself. A larger picture is scaled down to fit [maxWidth] ×
 * [maxHeight], a smaller one keeps its size. Null when it can't be loaded.
 */
suspend fun PictureManager.loadRemoteImageBitmap(
    context: PlatformContext,
    url: String,
    maxWidth: Int,
    maxHeight: Int,
): ImageBitmap? {
    val request = ImageRequest.Builder(context)
        .data(url)
        .size(maxWidth, maxHeight)
        .precision(Precision.INEXACT)
        .build()
    val result = SingletonImageLoader.get(context).execute(request) as? SuccessResult ?: return null
    return toImageBitmap(result.image)
}
