package org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggio

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.dp
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IO_NO_OWNER
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoMap
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoMatch

/** Height of the wall below the lower edge of a slab, in tiles. */
private const val SLAB_HEIGHT = 0.22f

private const val UNOWNED_BADGE_ALPHA = 0.4f

/** The others only show what they pay when a team gets it. */
private const val MIN_SHOWN_POINTS = 3

/** The board as one calm island. */
internal fun DrawScope.drawGround(ground: IoGroundOutlines, view: BoardView, colors: IoColors) {
    drawRect(colors.background)
    inTiles(view) {
        drawSlab(ground.island, view, colors.ground, colors.groundWall)
        drawOutline(ground.hills, view, colors.hill)
        drawOutline(ground.forests, view, colors.forest)
    }
}

/** What blocks the way, as far as it lies on the ground: lakes and the feet of the mountains. Above all land, so nobody overlooks them. [seconds] moves the water. */
internal fun DrawScope.drawObstacles(ground: IoGroundOutlines, view: BoardView, colors: IoColors, seconds: Float) = inTiles(view) {
    ground.lakes.forEach { if (it.reach.overlaps(view.visible)) it.drawOn(this, colors, seconds) }
    ground.peaks.forEach { if (it.reach.overlaps(view.visible)) it.drawShadowOn(this, colors) }
    drawSlab(ground.mountains, view, colors.rockFoot, colors.rockShade)
}

/** High enough to hide what is behind them, but never one of the [snails]. Only those that stand in the [playable] circle. */
internal fun DrawScope.drawPeaks(ground: IoGroundOutlines, view: BoardView, colors: IoColors, snails: List<Offset>, playable: IoCircle?) = inTiles(view) {
    ground.peaks.forEach { peak ->
        val isShown = peak.reach.overlaps(view.visible) && (playable == null || peak.middle in playable)
        if (isShown) peak.drawOn(this, colors, eye = view.visible.center, snails = snails)
    }
}

/** In tile units. */
internal class IoCircle(private val center: Offset, private val radius: Float) {
    operator fun contains(place: Offset): Boolean = (place - center).getDistance() < radius
}

private fun DrawScope.drawSlab(outline: IoOutline, view: BoardView, color: Color, wallColor: Color) {
    drawSlabWall(outline, view, wallColor)
    drawOutline(outline, view, color)
}

/** Seen below the top of a slab, which comes over it. */
internal fun DrawScope.drawSlabWall(outline: IoOutline, view: BoardView, color: Color) =
    translate(top = SLAB_HEIGHT / BOARD_TILT) { drawOutline(outline, view, color) }

/**
 * In tile units, see [inTiles]. The area without smooth edges, which the graphics chip can keep from frame to
 * frame, and a hairline that makes its edge smooth. [color] must not be see-through, or the hairline shows.
 */
internal fun DrawScope.drawOutline(outline: IoOutline, view: BoardView, color: Color) {
    if (!outline.bounds.overlaps(view.visible)) return
    val area = Paint().apply {
        this.color = color
        isAntiAlias = false
    }
    drawIntoCanvas { it.drawPath(outline.path, area) }
    drawPath(outline.path, color, style = Stroke(Stroke.HairlineWidth))
}

/** What an area pays, in the color of the team that gets it. */
internal fun DrawScope.drawRegionBadges(
    match: IoMatch,
    map: IoMap,
    view: BoardView,
    colors: IoColors,
    measurer: TextMeasurer,
    style: TextStyle,
) {
    map.regions.forEach { region ->
        val owner = match.regionOwners[region.id]
        val isUnderLand = match.land[region.centerY.toInt() * map.size + region.centerX.toInt()] != IO_NO_OWNER
        if (region.points == 0 || owner == null && (region.points < MIN_SHOWN_POINTS || isUnderLand)) return@forEach
        val text = measurer.measure("+${region.points}", style)
        val topLeft = view.point(region.centerX, region.centerY) - Offset(text.size.width / 2f, text.size.height / 2f)
        if (owner != null) drawBadgeBackground(topLeft, Size(text.size.width.toFloat(), text.size.height.toFloat()), colors.labelBackground)
        drawText(text, color = owner?.let(colors::team) ?: colors.label.copy(alpha = UNOWNED_BADGE_ALPHA), topLeft = topLeft)
    }
}

/** The color of a team can't be read on its own land. */
private fun DrawScope.drawBadgeBackground(textTopLeft: Offset, textSize: Size, color: Color) {
    val padding = Offset(6.dp.toPx(), 1.dp.toPx())
    val size = Size(textSize.width + padding.x * 2, textSize.height + padding.y * 2)
    drawRoundRect(color, textTopLeft - padding, size, CornerRadius(size.height / 2))
}
