package org.lerchenflo.schneaggchatv3mp.chat.presentation.imageviewer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.lerchenflo.schneaggchatv3mp.chat.domain.Message
import org.lerchenflo.schneaggchatv3mp.sharedUi.picture.PictureLayerView
import org.lerchenflo.schneaggchatv3mp.sharedUi.picture.rememberPictureMissing
import org.lerchenflo.schneaggchatv3mp.sharedUi.picture.ForgetStoredPictureOnClose
import org.lerchenflo.schneaggchatv3mp.sharedUi.picture.rememberStoredPicture
import org.lerchenflo.schneaggchatv3mp.sharedUi.picture.rememberStoredPictureLayer
import org.lerchenflo.schneaggchatv3mp.sharedUi.rememberZoomState
import org.lerchenflo.schneaggchatv3mp.sharedUi.zoomable
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.close
import schneaggchatv3mp.composeapp.generated.resources.download
import schneaggchatv3mp.composeapp.generated.resources.media_expired_image
import schneaggchatv3mp.composeapp.generated.resources.media_tap_to_download_image
import schneaggchatv3mp.composeapp.generated.resources.picture_layer_hide
import schneaggchatv3mp.composeapp.generated.resources.picture_layer_show

/**
 * Fullscreen viewer of the images of chat [chatId], opened on the image of message [startLocalPK].
 * Swipe left / right goes to the next / previous image; an image not on this device yet shows a
 * download button and loads only on a tap. Pinch zooms; while zoomed, swiping pans the picture
 * instead of turning the page.
 */
@Composable
fun ImageViewerDialog(
    chatId: String,
    startLocalPK: Long,
    onDismiss: () -> Unit,
) {
    val viewModel = koinViewModel<ImageViewerViewModel>(key = "imageViewer_$chatId") { parametersOf(chatId) }
    val state by viewModel.state.collectAsStateWithLifecycle()

    ViewerDialog(state = state, startLocalPK = startLocalPK, onAction = viewModel::onAction, onDismiss = onDismiss)
}

/**
 * Fullscreen viewer of only the opened view-once [message], no swiping to other pictures. Its
 * [Message.mediaPath] is the copy made for this one view.
 * Keywords: view once, picture, image, fullscreen, viewer, opened
 */
@Composable
fun ViewOncePictureDialog(
    message: Message,
    onDismiss: () -> Unit,
) {
    // Only for the save button, the picture is not among the chat's pictures any more
    val viewModel = koinViewModel<ImageViewerViewModel>(key = "imageViewer_${message.chatId}") { parametersOf(message.chatId) }
    val state = remember(message) { ImageViewerState(images = listOf(message.toViewerImage()), isLoading = false) }

    ForgetStoredPictureOnClose(message.mediaPath)
    ViewerDialog(state = state, startLocalPK = message.localPK, onAction = viewModel::onAction, onDismiss = onDismiss)
}

/**
 * The dark fullscreen window of the viewer: a spinner while the pictures load, then the pages.
 * Keywords: viewer, dialog, fullscreen, picture, pager
 */
@Composable
private fun ViewerDialog(
    state: ImageViewerState,
    startLocalPK: Long,
    onAction: (ImageViewerAction) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.9f)),
            contentAlignment = Alignment.Center
        ) {
            if (state.isLoading) {
                CircularProgressIndicator(color = Color.White)
            } else {
                ImagePager(
                    state = state,
                    startLocalPK = startLocalPK,
                    onAction = onAction,
                    onDismiss = onDismiss,
                )
            }
        }
    }
}

@Composable
private fun ImagePager(
    state: ImageViewerState,
    startLocalPK: Long,
    onAction: (ImageViewerAction) -> Unit,
    onDismiss: () -> Unit,
) {
    val images = state.images
    val pagerState = rememberPagerState(
        initialPage = images.indexOfFirst { it.localPK == startLocalPK }.coerceAtLeast(0)
    ) { images.size }
    // The shown page is zoomed in: one-finger drags pan the picture, the pager stays put
    var currentPageZoomed by remember { mutableStateOf(false) }
    val currentImage = images.getOrNull(pagerState.currentPage)
    val currentHasLayer = rememberStoredPictureLayer(currentImage?.pictureUrl) != null
    // For every page: who wants to show the clean pictures doesn't tap again on each
    var layerHidden by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        HorizontalPager(
            state = pagerState,
            key = { images[it].localPK },
            userScrollEnabled = !currentPageZoomed,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val image = images[page]
            val zoomState = rememberZoomState()
            val isCurrentPage = page == pagerState.currentPage
            LaunchedEffect(isCurrentPage, zoomState.scale) {
                if (isCurrentPage) currentPageZoomed = zoomState.scale > 1f
            }
            ViewerPage(
                image = image,
                loading = image.message.id in state.loadingMessageIds,
                layerHidden = layerHidden,
                onLoadClick = { onAction(ImageViewerAction.OnLoadImage(image)) },
                modifier = Modifier.zoomable(zoomState)
            )
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (images.size > 1) {
                Text(
                    text = "${pagerState.currentPage + 1} / ${images.size}",
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(end = 8.dp)
                )
            }
            if (currentHasLayer) {
                IconButton(
                    onClick = { layerHidden = !layerHidden },
                    modifier = Modifier.padding(end = 8.dp)
                ) {
                    Icon(
                        imageVector = if (layerHidden) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                        contentDescription = stringResource(
                            if (layerHidden) Res.string.picture_layer_show else Res.string.picture_layer_hide
                        ),
                        tint = Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
            if (currentImage?.pictureUrl != null) {
                IconButton(
                    onClick = { onAction(ImageViewerAction.OnSaveClick(currentImage, layerShown = !(currentHasLayer && layerHidden))) },
                    modifier = Modifier.padding(end = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = stringResource(Res.string.download),
                        tint = Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(Res.string.close),
                    tint = Color.White,
                    modifier = Modifier.size(32.dp)
                )
            }
        }

        currentImage?.message?.content?.takeIf { it.isNotBlank() }?.let { caption ->
            ImageCaption(caption = caption, modifier = Modifier.align(Alignment.BottomCenter))
        }
    }
}

/** The text sent with the picture: a dark strip at the bottom, a long one scrolls. */
@Composable
private fun ImageCaption(caption: String, modifier: Modifier = Modifier) {
    Text(
        text = caption,
        color = Color.White,
        style = MaterialTheme.typography.bodyLarge,
        modifier = modifier
            .fillMaxWidth()
            .background(Color.Black.copy(alpha = 0.6f))
            .heightIn(max = 160.dp)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    )
}

/**
 * One picture: the image with its texts and drawings on top (unless [layerHidden]), a spinner while it
 * loads, or a download button while its file is not on this device (a tap loads it, after a failed load a
 * tap tries again). A text when it can't come back because the server deleted it too.
 * Keywords: viewer, page, picture, layer, download, loading, expired
 */
@Composable
private fun ViewerPage(
    image: ViewerImage,
    loading: Boolean,
    layerHidden: Boolean,
    onLoadClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var pictureMissing by rememberPictureMissing(image.pictureUrl, downloading = loading)

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        when {
            image.pictureUrl != null && !pictureMissing -> {
                val layer = rememberStoredPictureLayer(image.pictureUrl)
                var pictureSize by remember(image.pictureUrl) { mutableStateOf(Size.Zero) }
                // Zoomed as one, so the texts stay at their place
                Box(modifier = modifier) {
                    AsyncImage(
                        model = rememberStoredPicture(image.pictureUrl),
                        contentDescription = image.message.content.ifEmpty { null },
                        contentScale = ContentScale.Fit,
                        onSuccess = { pictureSize = it.painter.intrinsicSize },
                        onError = { pictureMissing = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (layer != null && !layerHidden) {
                        PictureLayerView(layer = layer, pictureSize = pictureSize, modifier = Modifier.matchParentSize())
                    }
                }
            }
            loading -> CircularProgressIndicator(color = Color.White)
            image.message.mediaExpired -> Text(
                text = stringResource(Res.string.media_expired_image),
                color = Color.White,
                style = MaterialTheme.typography.bodyLarge,
            )
            else -> IconButton(onClick = onLoadClick, modifier = Modifier.size(72.dp)) {
                Icon(
                    imageVector = Icons.Default.Download,
                    contentDescription = stringResource(Res.string.media_tap_to_download_image),
                    tint = Color.White,
                    modifier = Modifier.size(48.dp)
                )
            }
        }
    }
}
