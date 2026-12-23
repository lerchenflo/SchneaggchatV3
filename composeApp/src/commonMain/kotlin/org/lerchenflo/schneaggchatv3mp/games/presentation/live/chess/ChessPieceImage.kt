package org.lerchenflo.schneaggchatv3mp.games.presentation.live.chess

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ChessColor
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ChessPieceKind
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.chess_bishop
import schneaggchatv3mp.composeapp.generated.resources.chess_king
import schneaggchatv3mp.composeapp.generated.resources.chess_knight
import schneaggchatv3mp.composeapp.generated.resources.chess_pawn
import schneaggchatv3mp.composeapp.generated.resources.chess_queen
import schneaggchatv3mp.composeapp.generated.resources.chess_rook

/** The shapes below stand in the middle of a square with this side, whose corner is at [SHAPE_START]. */
private const val SHAPE_SIZE = 36f
private const val SHAPE_START = 2f
private const val OUTLINE_WIDTH = 2.6f
private const val DETAIL_WIDTH = 1.4f

@Composable
internal fun ChessPieceImage(kind: ChessPieceKind, color: ChessColor, size: Dp, modifier: Modifier = Modifier) {
    val fill = color.pieceColor
    val outline = color.other.pieceColor
    Canvas(modifier = modifier.size(size)) { drawChessPiece(kind, topLeft = Offset.Zero, side = this.size.width, color = fill, outline = outline) }
}

/** White is the lighter one of the theme's two strongest colors, in a light and in a dark theme. */
private val ChessColor.pieceColor: Color
    @Composable get() {
        val colors = listOf(MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.onSurface).sortedBy { it.luminance() }
        return if (this == ChessColor.WHITE) colors.last() else colors.first()
    }

internal val ChessColor.other: ChessColor get() = if (this == ChessColor.WHITE) ChessColor.BLACK else ChessColor.WHITE

internal val ChessPieceKind.title: StringResource
    get() = when (this) {
        ChessPieceKind.KING -> Res.string.chess_king
        ChessPieceKind.QUEEN -> Res.string.chess_queen
        ChessPieceKind.ROOK -> Res.string.chess_rook
        ChessPieceKind.BISHOP -> Res.string.chess_bishop
        ChessPieceKind.KNIGHT -> Res.string.chess_knight
        ChessPieceKind.PAWN -> Res.string.chess_pawn
    }

internal fun DrawScope.drawChessPiece(kind: ChessPieceKind, topLeft: Offset, side: Float, color: Color, outline: Color) {
    val shape = pieceShapes.getValue(kind)
    withTransform({
        translate(topLeft.x, topLeft.y)
        scale(side / SHAPE_SIZE, side / SHAPE_SIZE, pivot = Offset.Zero)
        translate(-SHAPE_START, -SHAPE_START)
    }) {
        // All outlines first, so none of them runs through the inside where two parts meet
        shape.parts.forEach { drawPath(it, outline, style = Stroke(OUTLINE_WIDTH, cap = StrokeCap.Round, join = StrokeJoin.Round)) }
        shape.parts.forEach { drawPath(it, color) }
        shape.details.forEach { drawPath(it, outline, style = Stroke(DETAIL_WIDTH, cap = StrokeCap.Round)) }
    }
}

/** [parts] together are the piece, [details] are lines on it. */
private class PieceShape(val parts: List<Path>, val details: List<Path>)

private val foot = pathOf("M11 31 H29 V35 H11 Z")

private val pieceShapes: Map<ChessPieceKind, PieceShape> = mapOf(
    ChessPieceKind.PAWN to PieceShape(
        parts = listOf(pathOf("M20 17 C21 24 25 26 26.5 31 H13.5 C15 26 19 24 20 17 Z"), pathOf("M15 18.5 H25 V21 H15 Z"), circle(20f, 13.5f, 4.8f), foot),
        details = emptyList(),
    ),
    ChessPieceKind.ROOK to PieceShape(
        parts = listOf(pathOf("M12 8 H15.8 V11 H18 V8 H22 V11 H24.2 V8 H28 V15.5 H12 Z"), pathOf("M14.5 15.5 H25.5 L27 31 H13 Z"), foot),
        details = listOf(pathOf("M14.5 16 H25.5"), pathOf("M13.4 28 H26.6")),
    ),
    ChessPieceKind.BISHOP to PieceShape(
        parts = listOf(pathOf("M20 8.5 C27 13.5 27 21 23.5 25 H16.5 C13 21 13 13.5 20 8.5 Z"), pathOf("M16.5 25 H23.5 L26 31 H14 Z"), circle(20f, 7f, 1.9f), foot),
        details = listOf(pathOf("M20 13.5 V20.5"), pathOf("M16.8 17 H23.2"), pathOf("M16.5 25.3 H23.5")),
    ),
    ChessPieceKind.KNIGHT to PieceShape(
        parts = listOf(pathOf("M14 31 C13.5 25 19.5 22.5 19.5 18 L14 21.5 C12 22.5 9.5 20.5 10.5 18.5 L15 11 L16 6.5 L19.5 9.5 C27 10 30 18 27.5 31 Z"), foot),
        details = listOf(pathOf("M17 13.4 V13.6"), pathOf("M22 12.5 C25 15.5 25.8 20 25 26")),
    ),
    ChessPieceKind.QUEEN to PieceShape(
        parts = listOf(
            pathOf("M10.5 12.5 L15.5 19 L20 9.5 L24.5 19 L29.5 12.5 L26.5 27 H13.5 Z"),
            pathOf("M13.5 27 H26.5 L27.5 31 H12.5 Z"),
            circle(10.5f, 11.5f, 1.9f),
            circle(20f, 8f, 2.1f),
            circle(29.5f, 11.5f, 1.9f),
            foot,
        ),
        details = listOf(pathOf("M13.8 26.5 C17 25 23 25 26.2 26.5")),
    ),
    ChessPieceKind.KING to PieceShape(
        parts = listOf(
            pathOf("M18.8 4 H21.2 V6.6 H23.8 V9 H21.2 V13 H18.8 V9 H16.2 V6.6 H18.8 Z"),
            pathOf("M20 13 C23 10.5 31 11.5 30 18 C29.4 22 27 24 26.5 27 H13.5 C13 24 10.6 22 10 18 C9 11.5 17 10.5 20 13 Z"),
            pathOf("M13.5 27 H26.5 L27.5 31 H12.5 Z"),
            foot,
        ),
        details = listOf(pathOf("M20 14.5 V22"), pathOf("M13.8 26.5 C17 25 23 25 26.2 26.5")),
    ),
)

private fun pathOf(data: String): Path = PathParser().parsePathString(data).toPath()

private fun circle(x: Float, y: Float, radius: Float): Path = Path().apply { addOval(Rect(Offset(x, y), radius)) }

@Preview
@Composable
private fun ChessPieceImagePreview() {
    SchneaggchatTheme {
        Row { ChessPieceKind.entries.forEach { ChessPieceImage(kind = it, color = ChessColor.WHITE, size = 48.dp) } }
    }
}
