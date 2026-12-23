package org.lerchenflo.schneaggchatv3mp.games.presentation.live.swipe

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazeDirection
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SwipeArrow
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SwipeRound
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SwipeRule
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.rememberServerFrames
import org.lerchenflo.schneaggchatv3mp.sharedUi.badges.BadgeColor

private const val TURN_MILLIS = 160f

/** [arrow] as it points in this moment of [round]. */
@Composable
internal fun RunningSwipeArrow(arrow: SwipeArrow, round: SwipeRound, serverNow: () -> Long, size: Dp, modifier: Modifier = Modifier) {
    val now by rememberServerFrames(serverNow)
    val turnedAt = (round.startsAt + round.endsAt) / 2
    val turned = ((now - turnedAt) / TURN_MILLIS + 1f).coerceIn(0f, 1f)
    val target = arrow.points.degrees
    val degrees = arrow.turnsFrom?.let { from -> from.degrees + shortestTurn(from.degrees, target) * turned } ?: target
    SwipeArrowPicture(degrees = degrees, rule = arrow.rule, size = size, modifier = modifier)
}

/** Never told apart by the color alone: filled is along, outlined against, crossed out not at all. */
@Composable
internal fun SwipeArrowPicture(degrees: Float, rule: SwipeRule, size: Dp, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Canvas(modifier = modifier.size(size)) {
        rotate(degrees) { drawArrow(rule, rule.color(colors)) }
        if (rule == SwipeRule.DONT) {
            val edge = this.size.width * 0.14f
            drawLine(colors.error, Offset(edge, this.size.height - edge), Offset(this.size.width - edge, edge), this.size.width * 0.07f, StrokeCap.Round)
        }
    }
}

private fun SwipeRule.color(colors: ColorScheme): Color = when (this) {
    SwipeRule.ALONG -> BadgeColor.GREEN.container
    SwipeRule.AGAINST -> colors.error
    SwipeRule.DONT -> colors.outline
}

/** Clockwise from pointing to the right. */
internal val MazeDirection.degrees: Float
    get() = when (this) {
        MazeDirection.RIGHT -> 0f
        MazeDirection.DOWN -> 90f
        MazeDirection.LEFT -> 180f
        MazeDirection.UP -> 270f
    }

private fun shortestTurn(from: Float, to: Float): Float = (to - from + 540f).mod(360f) - 180f

private fun DrawScope.drawArrow(rule: SwipeRule, color: Color) {
    val side = size.minDimension
    val line = side * 0.07f
    fun at(x: Float, y: Float) = Offset(side * x, side * y)
    val corners = listOf(at(0.92f, 0.5f), at(0.52f, 0.14f), at(0.52f, 0.36f), at(0.08f, 0.36f), at(0.08f, 0.64f), at(0.52f, 0.64f), at(0.52f, 0.86f))
    val arrow = Path().apply {
        corners.forEachIndexed { index, corner -> if (index == 0) moveTo(corner.x, corner.y) else lineTo(corner.x, corner.y) }
        close()
    }
    if (rule != SwipeRule.AGAINST) drawPath(arrow, color)
    drawPath(arrow, color, style = Stroke(width = line, join = StrokeJoin.Round))
}

@Preview
@Composable
private fun SwipeArrowPreview() {
    SchneaggchatTheme {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SwipeRule.entries.forEach { SwipeArrowPicture(degrees = 0f, rule = it, size = 96.dp) }
        }
    }
}
