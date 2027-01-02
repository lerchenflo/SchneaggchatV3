package org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.messagecomposables.content.image

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BrokenImage
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.HideImage
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.lerchenflo.schneaggchatv3mp.chat.domain.Message
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.MediaDownloadTracker
import org.lerchenflo.schneaggchatv3mp.chat.presentation.imageviewer.ImageViewerDialog
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.MessageAction
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.messagecomposables.content.ImagePlaceholder
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.messagecomposables.content.text.TextMessageContentView
import org.lerchenflo.schneaggchatv3mp.sharedUi.picture.rememberPictureMissing
import org.lerchenflo.schneaggchatv3mp.sharedUi.picture.PictureLayerView
import org.lerchenflo.schneaggchatv3mp.sharedUi.picture.rememberStoredPicture
import org.lerchenflo.schneaggchatv3mp.sharedUi.picture.rememberStoredPictureLayer
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.media_expired_image
import schneaggchatv3mp.composeapp.generated.resources.media_image_unavailable
import schneaggchatv3mp.composeapp.generated.resources.media_tap_to_download_image

/**
 * Display only, the picture itself stays square-cornered. 9dp = the bubble's 15dp corner minus its
 * 6dp padding, so the picture's corners run parallel to the bubble's. The placeholders use it too.
 */
private val PictureShape = RoundedCornerShape(9.dp)

/**
 * A picture message bubble: the picture with its texts and drawings on top, a tap shows it full screen, and
 * the caption below. Without the file a placeholder says why, or loads it with a tap.
 * Keywords: message, bubble, picture, image, caption, layer, download
 */
@Composable
fun ImageMessageContentView(
    message: Message,
    ownId: String,
    modifier: Modifier = Modifier,
    /** Group chat: the caption highlights the own name in messages of others. */
    inGroupChat: Boolean = false,
    useMD: Boolean = false,
    myMessage: Boolean = false,
    onAction: (MessageAction) -> Unit = {},
    mediaDownloadTracker: MediaDownloadTracker = koinInject(),
) {
    var showFullscreen by remember { mutableStateOf(false) }

    // Width / height of the loaded picture. Sizing the node to it makes the clip below follow the
    // picture's own edges - with a node larger than the drawn picture the rounded corners would
    // fall on empty space next to it.
    // Kept when an own picture gets its final file after sending, so the bubble doesn't jump.
    var aspectRatio by remember(message.localPK) { mutableStateOf<Float?>(null) }

    val imageModifier = modifier
        .fillMaxWidth()
        .then(aspectRatio?.let { Modifier.aspectRatio(it) } ?: Modifier)
        .clip(PictureShape)
        .pointerInput(Unit) {
            detectTapGestures(
                onTap = { showFullscreen = true },
                onLongPress = {}
            )
        }


    Column(
        // widthIn first, so the 67% is taken from at most 600dp: pictures stop at about 400dp on big
        // screens and phones keep their size. The other order would not cap anything.
        modifier = Modifier
            .widthIn(max = 600.dp)
            .fillMaxWidth(0.67f)
    ) {
        val downloadingIds by mediaDownloadTracker.downloading.collectAsState()
        val downloading = message.id in downloadingIds
        var pictureMissing by rememberPictureMissing(message.mediaPath, downloading)
        val placeholderColor = if (myMessage) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant

        when {
            !message.mediaPath.isNullOrEmpty() && !pictureMissing -> {
                val layer = rememberStoredPictureLayer(message.mediaPath)
                Box(modifier = imageModifier, propagateMinConstraints = true) {
                    AsyncImage(
                        model = rememberStoredPicture(message.mediaPath),
                        contentDescription = "image",
                        contentScale = ContentScale.Crop,
                        onSuccess = { state ->
                            val image = state.result.image
                            if (image.width > 0 && image.height > 0) aspectRatio = image.width.toFloat() / image.height
                        },
                        onError = { pictureMissing = true },
                    )
                    val ratio = aspectRatio
                    if (layer != null && ratio != null) {
                        PictureLayerView(layer = layer, pictureSize = Size(ratio, 1f), modifier = Modifier.matchParentSize())
                    }
                }
            }
            // Deleted on the server and not on this device: it will never come
            message.mediaExpired -> ImagePlaceholder(
                icon = Icons.Outlined.HideImage,
                text = stringResource(Res.string.media_expired_image),
                color = placeholderColor,
                shape = PictureShape,
            )
            // An unsent message whose file is gone: the server never had it
            message.id == null -> ImagePlaceholder(
                icon = Icons.Outlined.BrokenImage,
                text = stringResource(Res.string.media_image_unavailable),
                color = placeholderColor,
                shape = PictureShape,
            )
            // Not downloaded yet (older than the auto-download window, or still on its way) or the file
            // is gone from this device: a tap loads it
            else -> ImagePlaceholder(
                icon = Icons.Outlined.Download,
                text = stringResource(Res.string.media_tap_to_download_image),
                color = placeholderColor,
                shape = PictureShape,
                downloading = downloading,
                onClick = { onAction(MessageAction.DownloadMedia(message)) },
            )
        }

        if (message.content.isNotEmpty()) {
            TextMessageContentView(
                useMD = useMD,
                message = message,
                myMessage = myMessage,
                ownId = ownId,
                inGroupChat = inGroupChat,
                modifier = Modifier
                    .padding(top = 4.dp)
            )
        }
    }

    if (showFullscreen) {
        ImageViewerDialog(
            chatId = message.chatId,
            startLocalPK = message.localPK,
            onDismiss = { showFullscreen = false },
        )
    }
}