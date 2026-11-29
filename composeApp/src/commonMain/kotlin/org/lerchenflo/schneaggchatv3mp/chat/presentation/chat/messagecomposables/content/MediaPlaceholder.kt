package org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.messagecomposables.content

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.media_downloading

/**
 * Shown in place of an image or voice message whose file can't be shown: not downloaded yet, not
 * loadable, or deleted on the server (media retention) with no copy on this device. The caption,
 * reactions and replies of the message stay. [icon] and [text] say which case it is.
 */
/**
 * An image or voice message older than the auto-download window that is not on this device: a
 * tap loads it ([onClick]); while [downloading] a spinner and "Downloading…" show instead.
 */
@Composable
fun MediaDownloadPlaceholder(
    text: String,
    downloading: Boolean,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (downloading) {
        Row(
            modifier = modifier.padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircularProgressIndicator(color = color, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
            Text(
                text = stringResource(Res.string.media_downloading),
                style = MaterialTheme.typography.bodyMedium,
                color = color,
            )
        }
    } else {
        MediaPlaceholder(
            icon = Icons.Outlined.Download,
            text = text,
            color = color,
            modifier = modifier.clickable(onClick = onClick),
        )
    }
}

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
