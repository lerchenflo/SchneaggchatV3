package org.lerchenflo.schneaggchatv3mp.games.presentation.live.blackjack

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.Path
import org.jetbrains.compose.resources.StringResource
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackSuit
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_suit_herz
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_suit_karo
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_suit_pik
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_suit_treff
import schneaggchatv3mp.composeapp.generated.resources.Res

// French cards look the same in every theme, like the real ones

internal val cardPaperColor = Color(0xFFFFFFFF)
internal val cardEdgeColor = Color(0xFFB9B4C0)
private val redInk = Color(0xFFC62828)
private val blackInk = Color(0xFF1D1A22)

internal val BlackjackSuit.ink: Color
    get() = when (this) {
        BlackjackSuit.HEARTS, BlackjackSuit.DIAMONDS -> redInk
        BlackjackSuit.CLUBS, BlackjackSuit.SPADES -> blackInk
    }

internal val BlackjackSuit.title: StringResource
    get() = when (this) {
        BlackjackSuit.HEARTS -> Res.string.live_tarock_suit_herz
        BlackjackSuit.DIAMONDS -> Res.string.live_tarock_suit_karo
        BlackjackSuit.CLUBS -> Res.string.live_tarock_suit_treff
        BlackjackSuit.SPADES -> Res.string.live_tarock_suit_pik
    }

/** [size] is the height of the sign. */
internal fun DrawScope.drawSuit(suit: BlackjackSuit, center: Offset, size: Float, color: Color = suit.ink, isUpsideDown: Boolean = false) {
    val path = suitPath(suit, center, size / 2)
    if (isUpsideDown) rotate(degrees = 180f, pivot = center) { drawPath(path, color) } else drawPath(path, color)
}

private fun suitPath(suit: BlackjackSuit, center: Offset, half: Float): Path {
    val pen = SuitPen(center, half)
    when (suit) {
        BlackjackSuit.HEARTS -> pen.drawHeart()
        BlackjackSuit.DIAMONDS -> pen.drawDiamond()
        BlackjackSuit.CLUBS -> pen.drawClub()
        BlackjackSuit.SPADES -> pen.drawSpade()
    }
    return pen.path
}

/** Draws in halves of the sign's height around its middle. All parts run clockwise, else they would cut holes into each other. */
private class SuitPen(private val center: Offset, private val half: Float) {
    val path = Path()

    private fun acrossAt(share: Float) = center.x + share * half
    private fun downAt(share: Float) = center.y + share * half

    private fun moveTo(x: Float, y: Float) = path.moveTo(acrossAt(x), downAt(y))
    private fun lineTo(x: Float, y: Float) = path.lineTo(acrossAt(x), downAt(y))
    private fun curveTo(x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float) =
        path.cubicTo(acrossAt(x1), downAt(y1), acrossAt(x2), downAt(y2), acrossAt(x3), downAt(y3))
    private fun circle(x: Float, y: Float, radius: Float) = path.addOval(Rect(center = Offset(acrossAt(x), downAt(y)), radius = radius * half))

    fun drawDiamond() {
        moveTo(0f, -1f)
        lineTo(0.72f, 0f)
        lineTo(0f, 1f)
        lineTo(-0.72f, 0f)
        path.close()
    }

    fun drawHeart() {
        moveTo(0f, -0.5f)
        curveTo(0.05f, -0.75f, 0.25f, -0.92f, 0.5f, -0.92f)
        curveTo(0.75f, -0.92f, 0.96f, -0.72f, 0.96f, -0.35f)
        curveTo(0.96f, 0.15f, 0.3f, 0.55f, 0f, 1f)
        curveTo(-0.3f, 0.55f, -0.96f, 0.15f, -0.96f, -0.35f)
        curveTo(-0.96f, -0.72f, -0.75f, -0.92f, -0.5f, -0.92f)
        curveTo(-0.25f, -0.92f, -0.05f, -0.75f, 0f, -0.5f)
        path.close()
    }

    fun drawSpade() {
        moveTo(0f, -1f)
        curveTo(0.3f, -0.55f, 0.94f, -0.2f, 0.94f, 0.25f)
        curveTo(0.94f, 0.55f, 0.72f, 0.7f, 0.5f, 0.7f)
        curveTo(0.28f, 0.7f, 0.1f, 0.6f, 0f, 0.4f)
        curveTo(-0.1f, 0.6f, -0.28f, 0.7f, -0.5f, 0.7f)
        curveTo(-0.72f, 0.7f, -0.94f, 0.55f, -0.94f, 0.25f)
        curveTo(-0.94f, -0.2f, -0.3f, -0.55f, 0f, -1f)
        path.close()
        drawStem()
    }

    fun drawClub() {
        circle(0f, -0.5f, radius = 0.46f)
        circle(0.5f, 0.2f, radius = 0.46f)
        circle(-0.5f, 0.2f, radius = 0.46f)
        circle(0f, 0f, radius = 0.25f)
        drawStem()
    }

    private fun drawStem() {
        moveTo(0f, 0.1f)
        curveTo(0.05f, 0.6f, 0.15f, 0.85f, 0.36f, 1f)
        lineTo(-0.36f, 1f)
        curveTo(-0.15f, 0.85f, -0.05f, 0.6f, 0f, 0.1f)
        path.close()
    }
}
