package org.lerchenflo.schneaggchatv3mp.games.presentation.drawing

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoFixNormal
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FormatColorFill
import androidx.compose.material.icons.filled.HorizontalRule
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Square
import androidx.compose.material.icons.outlined.Square
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.drawing.BLACK_INK
import org.lerchenflo.schneaggchatv3mp.games.domain.drawing.Drawing
import org.lerchenflo.schneaggchatv3mp.games.domain.drawing.DrawingKind
import org.lerchenflo.schneaggchatv3mp.games.domain.drawing.WHITE_INK
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.drawing_clear
import schneaggchatv3mp.composeapp.generated.resources.drawing_color
import schneaggchatv3mp.composeapp.generated.resources.drawing_eraser
import schneaggchatv3mp.composeapp.generated.resources.drawing_line
import schneaggchatv3mp.composeapp.generated.resources.drawing_oval
import schneaggchatv3mp.composeapp.generated.resources.drawing_oval_filled
import schneaggchatv3mp.composeapp.generated.resources.drawing_paper
import schneaggchatv3mp.composeapp.generated.resources.drawing_pen
import schneaggchatv3mp.composeapp.generated.resources.drawing_rect
import schneaggchatv3mp.composeapp.generated.resources.drawing_rect_filled
import schneaggchatv3mp.composeapp.generated.resources.drawing_undo
import schneaggchatv3mp.composeapp.generated.resources.drawing_width

private const val COLORS_PER_ROW = 6
private const val BLOCKED_ALPHA = 0.25f

/** On the grid of the paper. */
private val PEN_WIDTHS = listOf(6, 12, 24, 48)

/** What the finger does on a [DrawingPad]. */
data class DrawingTool(
    val kind: DrawingKind = DrawingKind.PEN,
    val color: Int = BLACK_INK,
    val width: Int = PEN_WIDTHS[1],
    val isFilled: Boolean = false,
    val isEraser: Boolean = false,
    /** Where another color would count as a color of the drawing. */
    val hasWhiteEraser: Boolean = false,
) {
    fun inkOn(drawing: Drawing): Int = when {
        !isEraser -> color
        hasWhiteEraser -> WHITE_INK
        else -> drawing.paper
    }

    /** With another [kind], or the eraser. */
    fun switchedTo(kind: DrawingKind, isFilled: Boolean = false, isEraser: Boolean = false) = copy(kind = kind, isFilled = isFilled, isEraser = isEraser)
}

/**
 * Everything to draw with, below or beside a [DrawingPad].
 *
 * @param isPenOnly without shapes and without a way back, for a drawing out of one line.
 */
@Composable
internal fun DrawingTools(
    tool: DrawingTool,
    onToolChange: (DrawingTool) -> Unit,
    onPaperClick: () -> Unit,
    onUndoClick: () -> Unit,
    onClearClick: () -> Unit,
    modifier: Modifier = Modifier,
    isPenOnly: Boolean = false,
    isPaperEmpty: Boolean = false,
    /** Null: all of them. */
    onlyColor: Int? = null,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = modifier.fillMaxWidth()) {
        Palette(tool = tool, onlyColor = onlyColor, onToolChange = onToolChange)
        if (!isPenOnly) KindRow(tool = tool, onToolChange = onToolChange)
        Row(modifier = Modifier.fillMaxWidth()) {
            PEN_WIDTHS.forEach { width -> WidthButton(width = width, isChosen = tool.width == width, onClick = { onToolChange(tool.copy(width = width)) }) }
            ActionButton(Icons.Default.FormatColorFill, Res.string.drawing_paper, onClick = onPaperClick)
            if (!isPenOnly) {
                ActionButton(Icons.AutoMirrored.Filled.Undo, Res.string.drawing_undo, isEnabled = !isPaperEmpty, onClick = onUndoClick)
                ActionButton(Icons.Default.Delete, Res.string.drawing_clear, isEnabled = !isPaperEmpty, onClick = onClearClick)
            }
        }
    }
}

@Composable
private fun Palette(tool: DrawingTool, onlyColor: Int?, onToolChange: (DrawingTool) -> Unit) {
    DRAWING_COLORS.indices.chunked(COLORS_PER_ROW).forEach { places ->
        Row(modifier = Modifier.fillMaxWidth()) {
            places.forEach { place ->
                val isChosen = tool.color == place && !tool.isEraser
                val isEnabled = onlyColor == null || onlyColor == place
                val name = stringResource(Res.string.drawing_color, place + 1)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .selectable(selected = isChosen, enabled = isEnabled, role = Role.RadioButton) { onToolChange(tool.copy(color = place, isEraser = false)) }
                        .semantics { contentDescription = name }
                        .alpha(if (isEnabled) 1f else BLOCKED_ALPHA),
                ) {
                    val edge = if (isChosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                    Box(
                        modifier = Modifier
                            .size(if (isChosen) 38.dp else 32.dp)
                            .background(inkColor(place), CircleShape)
                            .border(width = if (isChosen) 4.dp else 1.dp, color = edge, shape = CircleShape),
                    )
                }
            }
        }
    }
}

private class KindChoice(val icon: ImageVector, val title: StringResource, val kind: DrawingKind, val isFilled: Boolean = false, val isEraser: Boolean = false)

private val KIND_CHOICES = listOf(
    KindChoice(Icons.Default.Brush, Res.string.drawing_pen, DrawingKind.PEN),
    KindChoice(Icons.Default.AutoFixNormal, Res.string.drawing_eraser, DrawingKind.PEN, isEraser = true),
    KindChoice(Icons.Default.HorizontalRule, Res.string.drawing_line, DrawingKind.LINE),
    KindChoice(Icons.Outlined.Square, Res.string.drawing_rect, DrawingKind.RECT),
    KindChoice(Icons.Default.Square, Res.string.drawing_rect_filled, DrawingKind.RECT, isFilled = true),
    KindChoice(Icons.Default.RadioButtonUnchecked, Res.string.drawing_oval, DrawingKind.OVAL),
    KindChoice(Icons.Default.Circle, Res.string.drawing_oval_filled, DrawingKind.OVAL, isFilled = true),
)

@Composable
private fun KindRow(tool: DrawingTool, onToolChange: (DrawingTool) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth()) {
        KIND_CHOICES.forEach { choice ->
            val isChosen = tool.kind == choice.kind && tool.isFilled == choice.isFilled && tool.isEraser == choice.isEraser
            ChoiceButton(isChosen = isChosen, title = stringResource(choice.title), onClick = { onToolChange(tool.switchedTo(choice.kind, choice.isFilled, choice.isEraser)) }) {
                Icon(imageVector = choice.icon, contentDescription = null)
            }
        }
    }
}

@Composable
private fun RowScope.WidthButton(width: Int, isChosen: Boolean, onClick: () -> Unit) {
    ChoiceButton(isChosen = isChosen, title = stringResource(Res.string.drawing_width, PEN_WIDTHS.indexOf(width) + 1), onClick = onClick) {
        val dot = 6.dp + 6.dp * PEN_WIDTHS.indexOf(width)
        val color = if (isChosen) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
        Box(modifier = Modifier.size(dot).background(color, CircleShape))
    }
}

@Composable
private fun RowScope.ChoiceButton(isChosen: Boolean, title: String, onClick: () -> Unit, content: @Composable () -> Unit) {
    Surface(
        selected = isChosen,
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = if (isChosen) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.background,
        contentColor = if (isChosen) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.weight(1f).height(48.dp).semantics { contentDescription = title },
    ) {
        Box(contentAlignment = Alignment.Center) { content() }
    }
}

@Composable
private fun RowScope.ActionButton(icon: ImageVector, title: StringResource, isEnabled: Boolean = true, onClick: () -> Unit) {
    IconButton(onClick = onClick, enabled = isEnabled, modifier = Modifier.weight(1f)) {
        Icon(imageVector = icon, contentDescription = stringResource(title))
    }
}

@Preview
@Composable
private fun DrawingToolsPreview() {
    SchneaggchatTheme { DrawingTools(tool = DrawingTool(color = 4), onToolChange = {}, onPaperClick = {}, onUndoClick = {}, onClearClick = {}) }
}
