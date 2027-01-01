package org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.messagecomposables.content

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.BrokenImage
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.MicOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.media_downloading

/** Background of the placeholders: the text color, faint, so it fits both bubble colors. */
private const val PLACEHOLDER_BACKGROUND_ALPHA = 0.12f

/**
 * Shown in place of a picture whose file can't be shown: a square box as wide as a picture, so the
 * message has about its later size. [icon] and [text] say which case it is (not downloaded yet, not
 * loadable, deleted on the server). With [onClick] a tap loads it; while [downloading] a spinner and
 * "Downloading…" show instead.
 */
@Composable
fun ImagePlaceholder(
    icon: ImageVector,
    text: String,
    color: Color,
    shape: Shape,
    modifier: Modifier = Modifier,
    downloading: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(shape)
            .background(color.copy(alpha = PLACEHOLDER_BACKGROUND_ALPHA))
            .then(if (onClick != null) Modifier.clickable(enabled = !downloading, onClick = onClick) else Modifier)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (downloading) {
            CircularProgressIndicator(color = color, modifier = Modifier.size(48.dp))
        } else {
            Icon(
                imageVector = icon,
                contentDescription = null, // the text says it
                tint = color,
                modifier = Modifier.size(48.dp),
            )
        }
        Text(
            text = if (downloading) stringResource(Res.string.media_downloading) else text,
            style = MaterialTheme.typography.bodyMedium,
            color = color,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * A voice message that is not on this device yet (older than the auto-download window, or still on
 * its way): a round download button where the player's play button sits, so the message keeps its
 * height after the download. A tap loads it ([onClick]); while [downloading] a spinner and
 * "Downloading…" show instead.
 */
@Composable
fun VoiceDownloadPlaceholder(
    text: String,
    downloading: Boolean,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.clickable(enabled = !downloading, onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RoundMediaIcon(icon = Icons.Outlined.Download, loading = downloading, color = color)
        Text(
            text = if (downloading) stringResource(Res.string.media_downloading) else text,
            style = MaterialTheme.typography.bodyMedium,
            color = color,
        )
    }
}

/**
 * One file: [icon], and next to it the [name] over [info] (its size or state). [progress]: see [RoundMediaIcon].
 * Keywords: file, row, icon, name, size, state, progress
 */
@Composable
fun FileRow(
    icon: ImageVector,
    name: String,
    info: String,
    loading: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
    progress: Float? = null,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RoundMediaIcon(icon = icon, loading = loading, color = color, progress = progress)
        Column(modifier = Modifier.weight(1f, fill = false)) {
            // Cut in the middle, so the real ending always shows
            Text(
                text = name,
                style = MaterialTheme.typography.bodyMedium,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.MiddleEllipsis,
            )
            Text(
                text = info,
                style = MaterialTheme.typography.bodySmall,
                color = color,
            )
        }
    }
}

/**
 * [icon] in a faint round box, as large as the play button of a voice message. While [loading] a ring instead:
 * filled up to [progress] (0 to 1), a spinner when that is not known. The text next to it says what it means.
 * Keywords: icon, round, media, file, voice, download, spinner, progress
 */
@Composable
fun RoundMediaIcon(
    icon: ImageVector,
    loading: Boolean,
    color: Color,
    progress: Float? = null,
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(color.copy(alpha = PLACEHOLDER_BACKGROUND_ALPHA)),
        contentAlignment = Alignment.Center,
    ) {
        if (loading && progress != null && progress > 0f) {
            CircularProgressIndicator(
                progress = { progress },
                color = color,
                trackColor = color.copy(alpha = PLACEHOLDER_BACKGROUND_ALPHA),
                strokeWidth = 3.dp,
                modifier = Modifier.size(32.dp),
            )
        } else if (loading) {
            CircularProgressIndicator(color = color, strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
        } else {
            Icon(
                imageVector = icon,
                contentDescription = null, // the text says it
                tint = color,
            )
        }
    }
}

/**
 * Shown in place of a voice message deleted on the server (media retention) with no copy on this
 * device: one line with [icon] and [text]. The caption, reactions and replies of the message stay.
 */
@Composable
fun MediaPlaceholder(
    icon: ImageVector,
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null, // the text says it
            tint = color,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = color,
        )
    }
}

/** An own message bubble around the preview, so the placeholders show on their real background. */
@Composable
private fun PreviewBubble(content: @Composable (Color) -> Unit) {
    SchneaggchatTheme {
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(15.dp),
            modifier = Modifier.width(260.dp),
        ) {
            Column(modifier = Modifier.padding(6.dp)) {
                content(MaterialTheme.colorScheme.onPrimaryContainer)
            }
        }
    }
}

@Preview
@Composable
private fun ImagePlaceholderPreview() {
    PreviewBubble { color ->
        ImagePlaceholder(
            icon = Icons.Outlined.Download,
            text = "Tap to download the picture",
            color = color,
            shape = RoundedCornerShape(9.dp),
            onClick = {},
        )
    }
}

@Preview
@Composable
private fun ImagePlaceholderDownloadingPreview() {
    PreviewBubble { color ->
        ImagePlaceholder(
            icon = Icons.Outlined.Download,
            text = "Tap to download the picture",
            color = color,
            shape = RoundedCornerShape(9.dp),
            downloading = true,
            onClick = {},
        )
    }
}

@Preview
@Composable
private fun ImagePlaceholderBrokenPreview() {
    PreviewBubble { color ->
        ImagePlaceholder(
            icon = Icons.Outlined.BrokenImage,
            text = "Picture can't be loaded",
            color = color,
            shape = RoundedCornerShape(9.dp),
        )
    }
}

@Preview
@Composable
private fun VoiceDownloadPlaceholderPreview() {
    PreviewBubble { color ->
        VoiceDownloadPlaceholder(
            text = "Tap to download the voice message",
            downloading = false,
            color = color,
            onClick = {},
        )
    }
}

@Preview
@Composable
private fun VoiceDownloadPlaceholderDownloadingPreview() {
    PreviewBubble { color ->
        VoiceDownloadPlaceholder(
            text = "Tap to download the voice message",
            downloading = true,
            color = color,
            onClick = {},
        )
    }
}

@Preview
@Composable
private fun MediaPlaceholderPreview() {
    PreviewBubble { color ->
        MediaPlaceholder(
            icon = Icons.Outlined.MicOff,
            text = "Voice message deleted",
            color = color,
        )
    }
}

@Preview
@Composable
private fun FileRowPreview() {
    PreviewBubble { color ->
        FileRow(Icons.AutoMirrored.Outlined.InsertDriveFile, "Invoice 2026.pdf", "3.4 MB", loading = false, color = color)
        FileRow(Icons.Outlined.Download, "A very long name that does not fit into the bubble.docx", "870 KB", loading = false, color = color)
        FileRow(Icons.Outlined.Download, "holiday.zip", "Downloading…", loading = true, color = color)
        FileRow(Icons.Outlined.Download, "music.zip", "42 % · 18.2 MB", loading = true, color = color, progress = 0.42f)
        FileRow(Icons.AutoMirrored.Outlined.InsertDriveFile, "old.pdf", "No longer available", loading = false, color = color)
    }
}
