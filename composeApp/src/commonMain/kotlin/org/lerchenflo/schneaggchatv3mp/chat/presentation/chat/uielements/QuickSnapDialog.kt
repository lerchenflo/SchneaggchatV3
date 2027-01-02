package org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.uielements

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Title
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.decodeToImageBitmap
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.ChatAction
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.QuickSnap
import org.lerchenflo.schneaggchatv3mp.sharedUi.picture.PictureEditorTools
import org.lerchenflo.schneaggchatv3mp.sharedUi.picture.PictureLayerEditor
import org.lerchenflo.schneaggchatv3mp.sharedUi.picture.rememberPictureEditorState
import org.lerchenflo.schneaggchatv3mp.utilities.media.PictureLayer
import org.lerchenflo.schneaggchatv3mp.utilities.media.PictureText
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.drawing_pen
import schneaggchatv3mp.composeapp.generated.resources.picture_saved
import schneaggchatv3mp.composeapp.generated.resources.quick_snap_discard
import schneaggchatv3mp.composeapp.generated.resources.quick_snap_save
import schneaggchatv3mp.composeapp.generated.resources.quick_snap_send
import schneaggchatv3mp.composeapp.generated.resources.quick_snap_text

/**
 * Full screen over the chat: the photo just taken with the quick snap button, to write and draw on, with Send,
 * Save and Discard. Going back discards it too.
 * Keywords: quick snap, photo, preview, text, drawing, send, save, discard
 */
@Composable
fun QuickSnapDialog(
    snap: QuickSnap,
    onAction: (ChatAction) -> Unit,
) {
    // The small copy: it is what gets sent. Null for the moment until it is decoded
    val picture by produceState<ImageBitmap?>(initialValue = null, snap.image) {
        value = withContext(Dispatchers.Default) { snap.image.compressed.decodeToImageBitmap() }
    }

    Dialog(
        onDismissRequest = { onAction(ChatAction.OnQuickSnapDiscard) },
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)
    ) {
        QuickSnapContent(
            picture = picture,
            layer = snap.layer,
            viewOnce = snap.viewOnce,
            saving = snap.saving,
            saved = snap.saved,
            onAction = onAction,
        )
    }
}

/**
 * What [QuickSnapDialog] shows: Discard, text, pen and Save on top, the photo to write and draw on ([picture],
 * null while it loads), view once and Send at the bottom. While somebody writes or draws, those tools take the
 * place of the bottom row.
 * Keywords: quick snap, photo, send, save, discard, text, drawing
 */
@Composable
private fun QuickSnapContent(
    picture: ImageBitmap?,
    layer: PictureLayer,
    viewOnce: Boolean,
    saving: Boolean,
    saved: Boolean,
    onAction: (ChatAction) -> Unit,
) {
    val editorState = rememberPictureEditorState()
    val onLayerChange: (PictureLayer) -> Unit = { onAction(ChatAction.OnQuickSnapLayerChange(it)) }

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.imePadding().padding(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth()) {
                IconButton(onClick = { onAction(ChatAction.OnQuickSnapDiscard) }) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(Res.string.quick_snap_discard)
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                IconButton(onClick = { onLayerChange(editorState.startWriting(layer)) }) {
                    Icon(imageVector = Icons.Default.Title, contentDescription = stringResource(Res.string.quick_snap_text))
                }
                IconToggleButton(
                    checked = editorState.drawing,
                    onCheckedChange = { onLayerChange(editorState.setDrawing(it, layer)) }
                ) {
                    Icon(imageVector = Icons.Default.Brush, contentDescription = stringResource(Res.string.drawing_pen))
                }
                // A tick in place of a snackbar, which would be hidden behind this dialog
                IconButton(onClick = { onAction(ChatAction.OnQuickSnapSave) }, enabled = !saved && !saving) {
                    Icon(
                        imageVector = if (saved) Icons.Default.Check else Icons.Default.Download,
                        contentDescription = stringResource(if (saved) Res.string.picture_saved else Res.string.quick_snap_save)
                    )
                }
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            ) {
                if (picture == null) CircularProgressIndicator()
                else PictureLayerEditor(
                    picture = picture,
                    layer = layer,
                    state = editorState,
                    onLayerChange = onLayerChange,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // In place of the bottom row, which comes back when the text or the drawing is done
            PictureEditorTools(layer = layer, state = editorState, onLayerChange = onLayerChange)
            if (!editorState.active) Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ViewOnceButton(
                    checked = viewOnce,
                    onCheckedChange = { onAction(ChatAction.OnQuickSnapViewOnceChange(it)) }
                )
                IconButton(
                    onClick = { onAction(ChatAction.OnQuickSnapSend) },
                    modifier = Modifier.padding(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = stringResource(Res.string.quick_snap_send)
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun QuickSnapContentPreview() {
    SchneaggchatTheme {
        QuickSnapContent(
            picture = ImageBitmap(300, 400),
            layer = PictureLayer(texts = listOf(PictureText("Servus!", x = 0.5, y = 0.3, color = "#FFD60A"))),
            viewOnce = true,
            saving = false,
            saved = false,
            onAction = {},
        )
    }
}
