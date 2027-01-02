package org.lerchenflo.schneaggchatv3mp.sharedUi.picture

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.maxLength
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.rememberSyncedTextFieldState
import org.lerchenflo.schneaggchatv3mp.utilities.media.PictureLayer
import org.lerchenflo.schneaggchatv3mp.utilities.media.PictureText
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.drawing_color
import schneaggchatv3mp.composeapp.generated.resources.tag_filter_done
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** The fixed colors for texts and drawings (user, 2027-01-02): white, black, red, yellow, green, blue. */
private val PICTURE_COLORS = listOf("#FFFFFF", "#000000", "#FF3B30", "#FFD60A", "#34C759", "#0A84FF")

/** How far around a text a finger still grabs it. */
private val TEXT_TOUCH_MARGIN = 16.dp

/** Degrees two fingers have to turn before it counts as rotating. */
private const val ROTATION_SLOP = 3f

/**
 * What is going on in a [PictureLayerEditor], shared with its [PictureTextInput]. The texts themselves are
 * in the [PictureLayer] the screen keeps.
 */
@Stable
class PictureEditorState {
    /** "#RRGGBB" of the next text. */
    var color: String by mutableStateOf(PICTURE_COLORS.first())

    /** Place of the text being written in [PictureLayer.texts], null while none is. */
    var writing: Int? by mutableStateOf(null)
}

@Composable
fun rememberPictureEditorState(): PictureEditorState = remember { PictureEditorState() }

/**
 * [picture] with [layer] on top, to be changed with the fingers: a tap writes a new text there or changes the
 * tapped one, dragging moves a text, a second finger turns it. The screen shows a [PictureTextInput] while
 * [PictureEditorState.writing] is set.
 * Keywords: picture, layer, editor, text, move, rotate, tap, draw
 */
@Composable
fun PictureLayerEditor(
    picture: ImageBitmap,
    layer: PictureLayer,
    state: PictureEditorState,
    onLayerChange: (PictureLayer) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pictureSize = Size(picture.width.toFloat(), picture.height.toFloat())
    val textMeasurer = rememberTextMeasurer()
    val currentLayer by rememberUpdatedState(layer)
    val currentOnLayerChange by rememberUpdatedState(onLayerChange)
    // Only the finished move goes to the screen, not every step of the finger
    var moved by remember { mutableStateOf<IndexedValue<PictureText>?>(null) }
    LaunchedEffect(layer) { moved = null }

    Box(
        modifier = modifier.pointerInput(pictureSize, state, textMeasurer) {
            detectTextGestures(
                textAt = { position -> textAt(position, currentLayer.texts, fittedPicture(pictureSize, size.toSize()), textMeasurer) },
                onTap = { position, index ->
                    val changed = state.tapped(position, index, currentLayer, fittedPicture(pictureSize, size.toSize()))
                    if (changed != currentLayer) currentOnLayerChange(changed)
                },
                onMove = { index, pan, rotation ->
                    currentLayer.texts.getOrNull(index)?.let { text ->
                        moved = IndexedValue(index, text.movedBy(pan, rotation, fittedPicture(pictureSize, size.toSize())))
                    }
                },
                onMoveEnd = { moved?.let { currentOnLayerChange(currentLayer.withText(it.index, it.value)) } },
            )
        }
    ) {
        Image(
            bitmap = picture,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )
        PictureLayerView(
            layer = moved?.let { layer.withText(it.index, it.value) } ?: layer,
            pictureSize = pictureSize,
            modifier = Modifier.matchParentSize()
        )
    }
}

/**
 * The text field and colors for the text being written in a [PictureLayerEditor], nothing while none is.
 * An emptied text is removed when done.
 * Keywords: picture, text, input, field, color, write, done
 */
@Composable
fun PictureTextInput(
    layer: PictureLayer,
    state: PictureEditorState,
    onLayerChange: (PictureLayer) -> Unit,
    modifier: Modifier = Modifier,
) {
    val index = state.writing ?: return
    val text = layer.texts.getOrNull(index) ?: return
    val finish = { onLayerChange(state.finishWriting(layer)) }

    Column(modifier = modifier) {
        PictureColorRow(
            selected = text.color,
            onSelect = { color ->
                state.color = color
                onLayerChange(layer.withText(index, text.copy(color = color)))
            }
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            key(index) {
                val focusRequester = remember { FocusRequester() }
                LaunchedEffect(Unit) { focusRequester.requestFocus() }
                OutlinedTextField(
                    state = rememberSyncedTextFieldState(text.text) {
                        onLayerChange(layer.withText(index, text.copy(text = it)))
                    },
                    inputTransformation = InputTransformation.maxLength(PictureLayer.MAX_TEXT_LENGTH),
                    lineLimits = TextFieldLineLimits.SingleLine,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done
                    ),
                    onKeyboardAction = { finish() },
                    modifier = Modifier.weight(1f).focusRequester(focusRequester)
                )
            }
            IconButton(onClick = finish) {
                Icon(imageVector = Icons.Default.Check, contentDescription = stringResource(Res.string.tag_filter_done))
            }
        }
    }
}

/**
 * A row with the fixed colors for texts and drawings, [selected] is "#RRGGBB".
 * Keywords: color, picker, palette, row, select
 */
@Composable
private fun PictureColorRow(
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
        PICTURE_COLORS.forEachIndexed { index, color ->
            val isSelected = color == selected
            val description = stringResource(Res.string.drawing_color, index + 1)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .selectable(selected = isSelected, onClick = { onSelect(color) })
                    .semantics { contentDescription = description }
            ) {
                Box(
                    modifier = Modifier
                        .size(if (isSelected) 36.dp else 28.dp)
                        .background(pictureColor(color), CircleShape)
                        .border(
                            width = if (isSelected) 3.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            shape = CircleShape
                        )
                )
            }
        }
    }
}

/**
 * What a tap at [position] does: ends the writing, else opens the text with [index], else starts a new one
 * there. [picture] is where the picture lies, a tap next to it does nothing.
 * @return the layer after the tap
 * Keywords: tap, text, new, edit, finish, layer
 */
private fun PictureEditorState.tapped(position: Offset, index: Int?, layer: PictureLayer, picture: Rect): PictureLayer = when {
    writing != null -> finishWriting(layer)
    index != null -> {
        color = layer.texts[index].color
        writing = index
        layer
    }
    picture.contains(position) && layer.texts.size < PictureLayer.MAX_TEXTS -> {
        writing = layer.texts.size
        layer.copy(
            texts = layer.texts + PictureText(
                text = "",
                x = ((position.x - picture.left) / picture.width).toDouble(),
                y = ((position.y - picture.top) / picture.height).toDouble(),
                color = color,
            )
        )
    }
    else -> layer
}

/**
 * Ends the writing.
 * @return [layer] without empty texts
 * Keywords: finish, writing, text, empty, remove
 */
private fun PictureEditorState.finishWriting(layer: PictureLayer): PictureLayer {
    writing = null
    return layer.copy(texts = layer.texts.filter { it.text.isNotBlank() })
}

private fun PictureLayer.withText(index: Int, text: PictureText): PictureLayer =
    copy(texts = texts.mapIndexed { i, old -> if (i == index) text else old })

/**
 * This text after the fingers moved by [pan] pixels and turned by [degrees]. Its middle stays on the picture.
 * Keywords: text, move, rotate, drag, place
 */
private fun PictureText.movedBy(pan: Offset, degrees: Float, picture: Rect): PictureText = copy(
    x = (x + pan.x / picture.width).coerceIn(0.0, 1.0),
    y = (y + pan.y / picture.height).coerceIn(0.0, 1.0),
    rotation = rotation + degrees,
)

/**
 * Index of the topmost text under [position], null when there is none.
 * Keywords: text, hit, touch, find, position
 */
private fun PointerInputScope.textAt(
    position: Offset,
    texts: List<PictureText>,
    picture: Rect,
    textMeasurer: TextMeasurer,
): Int? {
    if (picture.isEmpty) return null
    val margin = TEXT_TOUCH_MARGIN.toPx()
    return texts.indexOfLast { text ->
        val size = measurePictureText(text, picture, textMeasurer).size
        val distance = position - picture.placeOf(text.x, text.y)
        // Turned back, so the text lies straight
        val angle = text.rotation * PI / 180
        val alongText = distance.x * cos(angle) + distance.y * sin(angle)
        val acrossText = distance.y * cos(angle) - distance.x * sin(angle)
        abs(alongText) <= size.width / 2 + margin && abs(acrossText) <= size.height / 2 + margin
    }.takeIf { it >= 0 }
}

/**
 * Tells taps from moving and turning a text. [onMove] gets the text's index and everything since the first
 * touch: pixels and degrees. Dragging where no text is does nothing.
 * Keywords: gesture, tap, drag, rotate, text, fingers
 */
private suspend fun PointerInputScope.detectTextGestures(
    textAt: (Offset) -> Int?,
    onTap: (Offset, Int?) -> Unit,
    onMove: (Int, Offset, Float) -> Unit,
    onMoveEnd: () -> Unit,
) = awaitEachGesture {
    val start = awaitFirstDown().position
    val index = textAt(start)
    var pan = Offset.Zero
    var rotation = 0f
    var moving = false
    do {
        val event = awaitPointerEvent()
        pan += event.calculatePan()
        rotation += event.calculateRotation()
        if (pan.getDistance() > viewConfiguration.touchSlop || abs(rotation) > ROTATION_SLOP) moving = true
        if (moving && index != null) {
            onMove(index, pan, rotation)
            event.changes.forEach { it.consume() }
        }
    } while (event.changes.any { it.pressed })

    if (!moving) onTap(start, index) else if (index != null) onMoveEnd()
}

private val previewLayer = PictureLayer(texts = listOf(PictureText("Servus!", x = 0.5, y = 0.3, rotation = -10.0, color = "#FFD60A")))

@Preview
@Composable
private fun PictureLayerEditorPreview() {
    SchneaggchatTheme {
        PictureLayerEditor(
            picture = ImageBitmap(300, 400),
            layer = previewLayer,
            state = rememberPictureEditorState(),
            onLayerChange = {},
            modifier = Modifier.size(300.dp, 400.dp),
        )
    }
}

@Preview
@Composable
private fun PictureTextInputPreview() {
    SchneaggchatTheme {
        Surface {
            PictureTextInput(
                layer = previewLayer,
                state = remember { PictureEditorState().apply { writing = 0 } },
                onLayerChange = {},
            )
        }
    }
}

@Preview
@Composable
private fun PictureColorRowPreview() {
    SchneaggchatTheme {
        Surface { PictureColorRow(selected = "#FF3B30", onSelect = {}) }
    }
}
