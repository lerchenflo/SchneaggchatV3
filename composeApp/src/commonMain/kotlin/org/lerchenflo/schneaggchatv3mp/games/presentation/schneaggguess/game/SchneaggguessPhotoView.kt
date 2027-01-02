package org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.game

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import coil3.PlatformContext
import coil3.compose.AsyncImage
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessPhoto
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.CompassButton
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.NormalButton
import org.lerchenflo.schneaggchatv3mp.sharedUi.panorama.PanoramaView
import org.lerchenflo.schneaggchatv3mp.sharedUi.panorama.PanoramaViewState
import org.lerchenflo.schneaggchatv3mp.sharedUi.panorama.isPanoramaShaped
import org.lerchenflo.schneaggchatv3mp.sharedUi.panorama.rememberPanoramaViewState
import org.lerchenflo.schneaggchatv3mp.sharedUi.rememberZoomState
import org.lerchenflo.schneaggchatv3mp.sharedUi.zoomable
import org.lerchenflo.schneaggchatv3mp.sharedUi.picture.loadRemoteImageBitmap
import org.lerchenflo.schneaggchatv3mp.utilities.media.PictureManager
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_panorama
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_photo_credit
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_photo_load_error
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_retry

/** Largest panorama kept in memory; a bigger original is scaled down while loading (plan decision 52). */
private const val PANORAMA_MAX_WIDTH = 4096
private const val PANORAMA_MAX_HEIGHT = 2048

/** Loads the photo at a url for code that draws it itself; null when it can't be loaded. */
typealias SchneaggguessPhotoLoader = suspend (url: String) -> ImageBitmap?

/**
 * The photo at [url] as a bitmap, through the image cache; null when it can't be loaded.
 * Keywords: load, photo, picture, bitmap, url, cache
 */
suspend fun PictureManager.loadSchneaggguessPhoto(context: PlatformContext, url: String): ImageBitmap? =
    loadRemoteImageBitmap(context, url, PANORAMA_MAX_WIDTH, PANORAMA_MAX_HEIGHT)

/** One after the other, so the next round's sharp photo never slows down the one on the screen. */
private val sharpPhotoDownload = Mutex()

/**
 * The sharp version of [photo]; null when there is none or it can't be loaded, the normal one then stays.
 * Keywords: load, photo, sharp, original, quality, download
 */
private suspend fun SchneaggguessPhotoLoader.loadSharp(photo: SchneaggguessPhoto): ImageBitmap? {
    val originalUrl = photo.originalUrl ?: return null
    return sharpPhotoDownload.withLock { invoke(originalUrl) }
}

/**
 * The round's photo with the photographer credit that opens it on mapillary.com (CC BY-SA) and a
 * compass when its direction is known. A 360° photo opens in the look-around view, any other
 * photo is shown as Mapillary delivers it, fitted and zoomable (pinch, mouse wheel). The sharp version
 * replaces it as soon as it is loaded, the view stays where it is.
 * [loadAttempt] changes on Retry, so the photo is requested again. [compassAlignment] is the corner
 * of the compass and the '360°' chip.
 */
@Composable
fun SchneaggguessPhotoView(
    photo: SchneaggguessPhoto,
    isLoaded: Boolean,
    loadFailed: Boolean,
    loadAttempt: Int,
    loadPhoto: SchneaggguessPhotoLoader,
    onLoaded: () -> Unit,
    onLoadFailed: () -> Unit,
    onRetryClick: () -> Unit,
    modifier: Modifier = Modifier,
    compassAlignment: Alignment = Alignment.TopEnd,
) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        if (loadFailed) {
            PhotoLoadError(onRetryClick = onRetryClick)
        } else {
            // A new photo starts unzoomed and facing its centre
            key(photo.imageId, loadAttempt) {
                if (photo.panorama) {
                    PanoramaPhoto(
                        photo = photo,
                        compassAlignment = compassAlignment,
                        loadPhoto = loadPhoto,
                        onLoaded = onLoaded,
                        onLoadFailed = onLoadFailed,
                    )
                } else {
                    FlatPhoto(photo = photo, loadPhoto = loadPhoto, onLoaded = onLoaded, onLoadFailed = onLoadFailed)
                    PhotoCompass(photo = photo, alignment = compassAlignment)
                }
            }
            if (!isLoaded) CircularProgressIndicator()
        }
        PhotoCredit(
            photo = photo,
            modifier = Modifier.align(Alignment.TopStart),
        )
    }
}

/**
 * Loads [photo] and its sharp version into the image cache while an earlier round is played, so its own round starts at once.
 * Keywords: preload, photo, next round, cache, sharp
 */
@Composable
fun PreloadPhotoEffect(photo: SchneaggguessPhoto?, loadPhoto: SchneaggguessPhotoLoader) {
    LaunchedEffect(photo?.imageId) {
        if (photo == null) return@LaunchedEffect
        loadPhoto(photo.url)
        loadPhoto.loadSharp(photo)
    }
}

/**
 * A photo that is no panorama. The sharp version is laid over the normal one, both have the same shape.
 * Keywords: flat, photo, zoom, sharp, picture
 */
@Composable
private fun FlatPhoto(
    photo: SchneaggguessPhoto,
    loadPhoto: SchneaggguessPhotoLoader,
    onLoaded: () -> Unit,
    onLoadFailed: () -> Unit,
) {
    var isShown by remember { mutableStateOf(false) }
    var sharpImage by remember { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(isShown) {
        if (isShown) sharpImage = loadPhoto.loadSharp(photo)
    }

    Box(modifier = Modifier.fillMaxSize().zoomable(rememberZoomState())) {
        AsyncImage(
            model = photo.url,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            onSuccess = {
                isShown = true
                onLoaded()
            },
            onError = { onLoadFailed() },
            modifier = Modifier.fillMaxSize(),
        )
        sharpImage?.let {
            Image(bitmap = it, contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
        }
    }
}

/** A 360° photo that isn't 2:1 after all is shown flat, so the round still works (plan decision 55). */
@Composable
private fun BoxScope.PanoramaPhoto(
    photo: SchneaggguessPhoto,
    compassAlignment: Alignment,
    loadPhoto: SchneaggguessPhotoLoader,
    onLoaded: () -> Unit,
    onLoadFailed: () -> Unit,
) {
    var image by remember { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(Unit) {
        val loaded = loadPhoto(photo.url)
        if (loaded == null) {
            onLoadFailed()
        } else {
            image = loaded
            onLoaded()
            // Another shape would change from the look-around view to the flat one in the middle of the round
            loadPhoto.loadSharp(photo)?.takeIf { isPanoramaShaped(it) == isPanoramaShaped(loaded) }?.let { image = it }
        }
    }

    val loadedImage = image ?: return
    if (isPanoramaShaped(loadedImage)) {
        val viewState = rememberPanoramaViewState()
        PanoramaView(image = loadedImage, state = viewState, cameraRotation = photo.rotation)
        PhotoCompass(photo = photo, alignment = compassAlignment, panoramaState = viewState)
    } else {
        Image(
            bitmap = loadedImage,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize().zoomable(rememberZoomState()),
        )
        PhotoCompass(photo = photo, alignment = compassAlignment)
    }
}

/**
 * In the [alignment] corner: '360°' for a look-around photo ([panoramaState]), and the compass. In a panorama it
 * turns with the view and a tap faces north; on a flat photo it only shows where north is.
 * No compass when the photo's direction is unknown.
 */
@Composable
private fun BoxScope.PhotoCompass(
    photo: SchneaggguessPhoto,
    alignment: Alignment,
    panoramaState: PanoramaViewState? = null,
) {
    val compassAngle = photo.compassAngle?.toFloat()
    val scope = rememberCoroutineScope()
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.align(alignment).padding(8.dp),
    ) {
        if (panoramaState != null) {
            Text(
                text = stringResource(Res.string.schneaggguess_panorama),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.7f), MaterialTheme.shapes.small)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }
        if (compassAngle != null) {
            CompassButton(
                headingDegrees = { compassAngle + (panoramaState?.yawDegrees ?: 0f) },
                onClick = panoramaState?.let { state ->
                    { scope.launch { state.animateYawTo(-compassAngle) } }
                },
            )
        }
    }
}

@Composable
private fun PhotoLoadError(onRetryClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(Res.string.schneaggguess_photo_load_error),
            color = MaterialTheme.colorScheme.error,
        )
        NormalButton(
            text = stringResource(Res.string.schneaggguess_retry),
            onClick = onRetryClick,
            primary = false,
        )
    }
}

@Composable
private fun PhotoCredit(photo: SchneaggguessPhoto, modifier: Modifier = Modifier) {
    val uriHandler = LocalUriHandler.current
    Text(
        text = stringResource(Res.string.schneaggguess_photo_credit, photo.photographer),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurface,
        textDecoration = TextDecoration.Underline,
        modifier = modifier
            .padding(8.dp)
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.7f), MaterialTheme.shapes.small)
            .clickable(enabled = photo.mapillaryUrl.isNotBlank()) { uriHandler.openUri(photo.mapillaryUrl) }
            .padding(horizontal = 6.dp, vertical = 2.dp),
    )
}
