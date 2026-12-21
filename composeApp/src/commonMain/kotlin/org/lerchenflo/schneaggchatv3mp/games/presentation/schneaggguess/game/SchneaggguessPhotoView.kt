package org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.game

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessPhoto
import org.lerchenflo.schneaggchatv3mp.sharedUi.rememberZoomState
import org.lerchenflo.schneaggchatv3mp.sharedUi.zoomable
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_photo_credit
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_photo_load_error
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_retry

/**
 * The round's photo as Mapillary delivers it, fitted to the space and zoomable (pinch, mouse
 * wheel), with the photographer credit that opens the photo on mapillary.com (CC BY-SA).
 * [loadAttempt] changes on Retry, so the photo is requested again.
 */
@Composable
fun SchneaggguessPhotoView(
    photo: SchneaggguessPhoto,
    isLoaded: Boolean,
    loadFailed: Boolean,
    loadAttempt: Int,
    onLoaded: () -> Unit,
    onLoadFailed: () -> Unit,
    onRetryClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        if (loadFailed) {
            PhotoLoadError(onRetryClick = onRetryClick)
        } else {
            // A new photo starts unzoomed
            key(photo.imageId, loadAttempt) {
                AsyncImage(
                    model = photo.url,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    onSuccess = { onLoaded() },
                    onError = { onLoadFailed() },
                    modifier = Modifier.fillMaxSize().zoomable(rememberZoomState()),
                )
            }
            if (!isLoaded) CircularProgressIndicator()
        }
        PhotoCredit(
            photo = photo,
            modifier = Modifier.align(Alignment.TopStart),
        )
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
        TextButton(onClick = onRetryClick) {
            Text(stringResource(Res.string.schneaggguess_retry))
        }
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
