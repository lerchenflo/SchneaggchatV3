package org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.uielements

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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.decodeToImageBitmap
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.ChatAction
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.QuickSnap
import org.lerchenflo.schneaggchatv3mp.sharedUi.picture.PictureEditorTools
import org.lerchenflo.schneaggchatv3mp.sharedUi.picture.PictureLayerEditor
import org.lerchenflo.schneaggchatv3mp.sharedUi.picture.rememberPictureEditorState
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.ComboInputField
import org.lerchenflo.schneaggchatv3mp.utilities.media.PictureLayer
import org.lerchenflo.schneaggchatv3mp.utilities.media.PictureText
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.drawing_pen
import schneaggchatv3mp.composeapp.generated.resources.picture_saved
import schneaggchatv3mp.composeapp.generated.resources.quick_snap_caption
import schneaggchatv3mp.composeapp.generated.resources.quick_snap_discard
import schneaggchatv3mp.composeapp.generated.resources.quick_snap_save
import schneaggchatv3mp.composeapp.generated.resources.quick_snap_send

/**
 * Full screen over the chat: the photo just taken with the quick snap button, with a caption field, Send,
 * Save and Discard. Going back discards it too.
 * Keywords: quick snap, photo, preview, caption, send, save, discard
 */
@Composable
fun QuickSnapDialog(
    snap: QuickSnap,
    mentionContextIds: Set<String>,
    onAction: (ChatAction) -> Unit,
) {
    // The small copy: it is what gets sent
    val picture = remember(snap.image) { snap.image.compressed.decodeToImageBitmap() }

    Dialog(
        onDismissRequest = { onAction(ChatAction.OnQuickSnapDiscard) },
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)
    ) {
        QuickSnapContent(
            picture = picture,
            layer = snap.layer,
            caption = snap.caption,
            viewOnce = snap.viewOnce,
            saved = snap.saved,
            mentionContextIds = mentionContextIds,
            onAction = onAction,
        )
    }
}

/**
 * What [QuickSnapDialog] shows: Discard, pen and Save on top, the photo to write and draw on, caption, view
 * once and Send at the bottom. While somebody writes or draws on the photo, those tools take the caption's place.
 * Keywords: quick snap, photo, caption, send, save, discard, text, drawing
 */
@Composable
private fun QuickSnapContent(
    picture: ImageBitmap,
    layer: PictureLayer,
    caption: TextFieldValue,
    viewOnce: Boolean,
    saved: Boolean,
    mentionContextIds: Set<String>,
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
                IconToggleButton(
                    checked = editorState.drawing,
                    onCheckedChange = { onLayerChange(editorState.setDrawing(it, layer)) }
                ) {
                    Icon(imageVector = Icons.Default.Brush, contentDescription = stringResource(Res.string.drawing_pen))
                }
                // A tick in place of a snackbar, which would be hidden behind this dialog
                IconButton(onClick = { onAction(ChatAction.OnQuickSnapSave) }, enabled = !saved) {
                    Icon(
                        imageVector = if (saved) Icons.Default.Check else Icons.Default.Download,
                        contentDescription = stringResource(if (saved) Res.string.picture_saved else Res.string.quick_snap_save)
                    )
                }
            }

            PictureLayerEditor(
                picture = picture,
                layer = layer,
                state = editorState,
                onLayerChange = onLayerChange,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            )

            // In place of the caption, which comes back when the text or the drawing is done
            PictureEditorTools(layer = layer, state = editorState, onLayerChange = onLayerChange)
            if (!editorState.active) Row(verticalAlignment = Alignment.Bottom) {
                ComboInputField(
                    value = caption,
                    onValueChange = { onAction(ChatAction.OnQuickSnapCaptionChange(it)) },
                    contextIds = mentionContextIds,
                    placeholder = { Text(stringResource(Res.string.quick_snap_caption)) },
                    modifier = Modifier.weight(1f)
                )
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
            caption = TextFieldValue(""),
            viewOnce = true,
            saved = false,
            mentionContextIds = emptySet(),
            onAction = {},
        )
    }
}
