package org.lerchenflo.schneaggchatv3mp.games.presentation.live

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ChessPieceKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameId
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.chess.drawChessPiece

private val SCENERY_CORNER = 24.dp

/** The scenery ends in the page below, so only its upper corners are round. */
internal val SCENERY_SHAPE = RoundedCornerShape(topStart = SCENERY_CORNER, topEnd = SCENERY_CORNER)

/** For a picture that doesn't end in the color of the ground below it. */
internal val ROUND_SCENERY_SHAPE = RoundedCornerShape(SCENERY_CORNER)

/** The things in a scenery grow with its height, but not beyond this share of its width. */
private const val MAX_UNIT_TO_WIDTH = 0.55f

/** Points a ridge is drawn with, enough to look round. */
private const val RIDGE_STEPS = 48

private const val SWIRL_STEPS = 32
private const val SWIRL_TURNS = 2.1f

private class SceneryColors(
    val sky: Color,
    val sun: Color,
    val onSun: Color,
    val farRidge: Color,
    val middleRidge: Color,
    val nearRidge: Color,
    val ground: Color,
    val accent: Color,
    val secondAccent: Color,
)

/**
 * Mountains in the colors of the theme with the game's sign as the sun, so every game has a picture,
 * also a new one. A game can add its own touch in [drawTouchOf]. The lowest hill is the [ground]
 * below the scenery, so what follows there stands on it.
 */
@Composable
internal fun LiveScenery(
    gameId: LiveGameId?,
    modifier: Modifier = Modifier,
    ground: Color = MaterialTheme.colorScheme.background,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val colors = rememberSceneryColors(ground)
    val sign = rememberVectorPainter(gameId.icon)
    Box(modifier = modifier) {
        Canvas(modifier = Modifier.matchParentSize().clipToBounds()) {
            drawRect(colors.sky)
            drawSun(sign, colors)
            drawRidge(colors.farRidge, top = 0.42f, swing = 0.16f, waves = 1.6f, shift = 0.4f)
            drawRidge(colors.middleRidge, top = 0.6f, swing = 0.12f, waves = 1.1f, shift = 2.4f)
            drawRidge(colors.nearRidge, top = 0.76f, swing = 0.07f, waves = 0.8f, shift = 4.6f)
            drawTouchOf(gameId, colors)
            drawRidge(colors.ground, top = 0.93f, swing = 0.03f, waves = 0.9f, shift = 1f)
        }
        content()
    }
}

@Composable
private fun rememberSceneryColors(ground: Color): SceneryColors {
    val scheme = MaterialTheme.colorScheme
    return remember(scheme, ground) {
        SceneryColors(
            sky = lerp(scheme.background, scheme.secondary, 0.22f),
            sun = scheme.primary,
            onSun = scheme.onPrimary,
            farRidge = lerp(scheme.background, scheme.secondary, 0.42f),
            middleRidge = lerp(scheme.background, scheme.primary, 0.42f),
            nearRidge = lerp(scheme.background, scheme.primary, 0.7f),
            ground = ground,
            accent = scheme.error,
            secondAccent = scheme.secondary,
        )
    }
}

private val DrawScope.unit: Float get() = minOf(size.height, size.width * MAX_UNIT_TO_WIDTH)

private fun DrawScope.drawSun(sign: Painter, colors: SceneryColors) {
    val radius = unit * 0.19f
    val center = Offset(size.width * 0.74f, size.height * 0.33f)
    drawCircle(colors.sun.copy(alpha = 0.18f), radius * 1.45f, center)
    drawCircle(colors.sun, radius, center)
    val side = radius * 1.15f
    translate(center.x - side / 2, center.y - side / 2) {
        with(sign) { draw(Size(side, side), colorFilter = ColorFilter.tint(colors.onSun)) }
    }
}

/** A line of hills: [top] and [swing] in heights of the picture, [waves] over its width. */
private fun DrawScope.drawRidge(color: Color, top: Float, swing: Float, waves: Float, shift: Float) {
    val path = Path().apply {
        moveTo(0f, size.height)
        for (step in 0..RIDGE_STEPS) {
            val share = step / RIDGE_STEPS.toFloat()
            lineTo(share * size.width, ridgeHeight(share, top, swing, waves, shift) * size.height)
        }
        lineTo(size.width, size.height)
        close()
    }
    drawPath(path, color)
}

private fun ridgeHeight(share: Float, top: Float, swing: Float, waves: Float, shift: Float): Float {
    val position = share * waves * 2 * PI.toFloat() + shift
    return top + swing * (0.7f * sin(position) + 0.3f * sin(position * 2.7f))
}

private fun DrawScope.drawTouchOf(gameId: LiveGameId?, colors: SceneryColors) {
    when (gameId) {
        LiveGameId.SCHNEAGGGUESS_LIVE -> {
            drawPin(Offset(size.width * 0.2f, size.height * 0.62f), unit * 0.3f, colors.accent, colors.ground)
            drawPin(Offset(size.width * 0.46f, size.height * 0.72f), unit * 0.18f, colors.secondAccent, colors.ground)
        }
        LiveGameId.SCHNEAGG_IO -> drawTrail(colors)
        LiveGameId.JASS_LIVE -> drawCards(colors)
        LiveGameId.WORDLE_LIVE -> drawLetterTiles(colors)
        LiveGameId.BLOCKFALL_LIVE -> drawBlocks(colors)
        LiveGameId.TIC_TAC_TOE_LIVE -> drawNoughtsAndCrosses(colors)
        LiveGameId.FOUR_IN_A_ROW_LIVE -> drawDiscRack(colors)
        LiveGameId.CHESS_LIVE -> drawChessPieces(colors)
        LiveGameId.ODD_ONE_OUT_LIVE -> drawOddTile(colors)
        LiveGameId.YATZI_LIVE -> drawDice(colors)
        LiveGameId.UNDERCOVER_LIVE, LiveGameId.WHO_WROTE_IT_LIVE, LiveGameId.SALT_LIVE, LiveGameId.CATEGORIES_LIVE -> drawSpeechBubbles(colors)
        LiveGameId.BOOM_GRID_LIVE -> drawBombs(colors)
        LiveGameId.TOWER_LIVE -> drawTower(colors)
        LiveGameId.MAZE_LIVE -> drawDotTrail(colors)
        LiveGameId.SWIPE_LIVE -> drawArrows(colors)
        LiveGameId.RUNNER_LIVE -> drawSkatingSnail(colors)
        LiveGameId.ELEMENTS_LIVE -> drawFlameAndDrop(colors)
        LiveGameId.TAROCK_LIVE, LiveGameId.SCHNEAGGO_LIVE, LiveGameId.BLACKJACK_LIVE -> drawCards(colors)
        LiveGameId.RACER_LIVE -> drawSpeedingCar(colors)
        LiveGameId.DRAW_GUESS_LIVE -> drawScribble(colors)
        LiveGameId.SCHNEAGG_RODEO_LIVE -> drawJumpingFence(colors)
        LiveGameId.PARTY_LIVE -> drawPennants(colors)
        null -> Unit
    }
}

/** A string of pennants across the sky. */
private fun DrawScope.drawPennants(colors: SceneryColors) {
    val pennants = 9
    val width = size.width / pennants
    fun hang(x: Float) = size.height * (0.01f + 0.05f * sin(x / size.width * PI.toFloat()))
    val pennantColors = listOf(colors.accent, colors.sun, colors.secondAccent)
    repeat(pennants) { index ->
        val left = Offset(index * width, hang(index * width))
        val right = Offset((index + 1) * width, hang((index + 1) * width))
        drawLine(colors.farRidge, left, right, strokeWidth = unit * 0.012f)
        val pennant = Path().apply {
            moveTo(left.x + width * 0.12f, left.y)
            lineTo(right.x - width * 0.12f, right.y)
            lineTo((left.x + right.x) / 2, (left.y + right.y) / 2 + unit * 0.12f)
            close()
        }
        drawPath(pennant, pennantColors[index % pennantColors.size])
    }
}

/** A map pin whose tip stands on [tip]. */
private fun DrawScope.drawPin(tip: Offset, height: Float, color: Color, hole: Color) {
    val radius = height * 0.34f
    val head = tip - Offset(0f, height - radius)
    val point = Path().apply {
        moveTo(tip.x, tip.y)
        lineTo(head.x - radius * 0.9f, head.y + radius * 0.45f)
        lineTo(head.x + radius * 0.9f, head.y + radius * 0.45f)
        close()
    }
    drawPath(point, color)
    drawCircle(color, radius, head)
    drawCircle(hole, radius * 0.4f, head)
}

/** A guessed row standing in the grass, one tile fallen over. */
private fun DrawScope.drawLetterTiles(colors: SceneryColors) {
    val side = unit * 0.17f
    val corner = CornerRadius(side * 0.18f)
    listOf(colors.secondAccent, colors.accent, colors.sun, colors.accent).forEachIndexed { index, color ->
        val topLeft = Offset(size.width * 0.08f + index * side * 1.15f, size.height * 0.62f + (index % 2) * side * 0.1f)
        rotate(if (index == 3) 28f else 0f, pivot = topLeft + Offset(side / 2, side)) {
            drawRoundRect(color, topLeft, Size(side, side), corner)
            drawRoundRect(colors.onSun, topLeft, Size(side, side), corner, style = Stroke(side * 0.06f))
        }
    }
}

/** An unfinished wall, and the piece that would fit falling towards it. */
private fun DrawScope.drawBlocks(colors: SceneryColors) {
    val side = unit * 0.12f
    val left = size.width * 0.07f
    val floor = size.height * 0.84f
    fun block(column: Int, row: Float, color: Color) {
        val topLeft = Offset(left + column * side, floor - (row + 1) * side)
        drawRect(color, topLeft, Size(side, side))
        drawRect(colors.onSun, topLeft, Size(side, side), style = Stroke(side * 0.08f))
    }
    listOf(0, 1, 3, 4).forEach { block(it, 0f, colors.secondAccent) }
    listOf(0, 4).forEach { block(it, 1f, colors.accent) }
    listOf(1 to 3.4f, 2 to 3.4f, 3 to 3.4f, 2 to 2.4f).forEach { (column, row) -> block(column, row, colors.sun) }
}

/** Everybody says the same, only one says something else. */
private fun DrawScope.drawSpeechBubbles(colors: SceneryColors) {
    listOf(colors.secondAccent, colors.secondAccent, colors.accent, colors.secondAccent).forEachIndexed { index, color ->
        val bubble = Size(unit * 0.17f, unit * 0.12f)
        val topLeft = Offset(size.width * 0.08f + index * bubble.width * 1.25f, size.height * (0.56f + (index % 2) * 0.06f))
        val tail = Path().apply {
            moveTo(topLeft.x + bubble.width * 0.25f, topLeft.y + bubble.height * 0.9f)
            lineTo(topLeft.x + bubble.width * 0.2f, topLeft.y + bubble.height * 1.4f)
            lineTo(topLeft.x + bubble.width * 0.55f, topLeft.y + bubble.height * 0.9f)
            close()
        }
        drawPath(tail, color)
        drawRoundRect(color, topLeft, bubble, CornerRadius(bubble.height * 0.4f))
        repeat(3) { dot ->
            drawCircle(colors.ground, bubble.height * 0.1f, topLeft + Offset(bubble.width * (0.25f + dot * 0.25f), bubble.height / 2))
        }
    }
}

/** Two bombs in the grass, the front one about to go off. */
private fun DrawScope.drawBombs(colors: SceneryColors) {
    fun bomb(center: Offset, radius: Float, spark: Float) {
        val fuseEnd = center + Offset(radius * 1.1f, -radius * 1.3f)
        drawLine(colors.onSun, center, fuseEnd, strokeWidth = radius * 0.2f)
        drawCircle(colors.sun, spark, fuseEnd)
        drawCircle(colors.accent, radius, center)
        drawCircle(colors.onSun, radius, center, style = Stroke(radius * 0.08f))
        drawCircle(colors.sun, radius * 0.2f, center - Offset(radius * 0.4f, radius * 0.4f))
    }
    bomb(Offset(size.width * 0.4f, size.height * 0.66f), unit * 0.09f, unit * 0.03f)
    bomb(Offset(size.width * 0.19f, size.height * 0.7f), unit * 0.14f, unit * 0.06f)
}

/** A tower that got narrower with every bar, the next one is not over it yet. */
private fun DrawScope.drawTower(colors: SceneryColors) {
    val bar = Size(unit * 0.4f, unit * 0.07f)
    val left = size.width * 0.07f
    val floor = size.height * 0.86f
    fun bar(row: Float, x: Float, share: Float, color: Color) {
        val topLeft = Offset(left + x * bar.width, floor - (row + 1) * bar.height)
        val part = Size(bar.width * share, bar.height)
        drawRoundRect(color, topLeft, part, CornerRadius(bar.height / 2))
        drawRoundRect(colors.onSun, topLeft, part, CornerRadius(bar.height / 2), style = Stroke(bar.height * 0.1f))
    }
    bar(0f, 0f, 1f, colors.accent)
    bar(1f, 0.08f, 0.9f, colors.secondAccent)
    bar(2f, 0.08f, 0.78f, colors.sun)
    bar(3f, 0.16f, 0.7f, colors.accent)
    bar(4.8f, 0.5f, 0.7f, colors.secondAccent)
}

/** Dots to eat along the hill, one of them big. */
private fun DrawScope.drawDotTrail(colors: SceneryColors) {
    repeat(6) { index ->
        val middle = Offset(size.width * (0.06f + index * 0.07f), size.height * (0.8f - 0.025f * index))
        val radius = unit * if (index == 5) 0.07f else 0.03f
        drawCircle(if (index == 5) colors.accent else colors.sun, radius, middle)
        drawCircle(colors.onSun, radius, middle, style = Stroke(unit * 0.008f))
    }
}

/** Arrows flying over the hill, the last one goes the other way. */
private fun DrawScope.drawArrows(colors: SceneryColors) {
    listOf(colors.secondAccent, colors.sun, colors.accent).forEachIndexed { index, color ->
        val middle = Offset(size.width * (0.14f + index * 0.17f), size.height * (0.72f - 0.06f * index))
        val length = unit * 0.13f
        rotate(if (index == 2) 180f else 0f, pivot = middle) {
            val arrow = Path().apply {
                moveTo(middle.x + length, middle.y)
                lineTo(middle.x, middle.y - length * 0.8f)
                lineTo(middle.x, middle.y - length * 0.35f)
                lineTo(middle.x - length, middle.y - length * 0.35f)
                lineTo(middle.x - length, middle.y + length * 0.35f)
                lineTo(middle.x, middle.y + length * 0.35f)
                lineTo(middle.x, middle.y + length * 0.8f)
                close()
            }
            drawPath(arrow, color)
            drawPath(arrow, colors.onSun, style = Stroke(length * 0.07f))
        }
    }
}

/** On its board over the hill, after a bow of coins. */
private fun DrawScope.drawSkatingSnail(colors: SceneryColors) {
    val radius = unit * 0.12f
    val board = Offset(size.width * 0.24f, size.height * 0.7f)
    repeat(4) { index ->
        val share = index / 3f
        val coin = board + Offset(radius * (3.4f + index * 1.2f), -radius * (1.2f + 4f * share * (1 - share)))
        drawCircle(colors.sun, radius * 0.4f, coin)
        drawCircle(colors.onSun, radius * 0.4f, coin, style = Stroke(radius * 0.08f))
    }
    rotate(-7f, pivot = board) {
        for (wheel in listOf(-1f, 1f)) drawCircle(colors.accent, radius * 0.22f, board + Offset(wheel * radius * 1.1f, radius * 0.24f))
        drawLine(colors.onSun, board - Offset(radius * 1.7f, 0f), board + Offset(radius * 1.7f, 0f), strokeWidth = radius * 0.2f, cap = StrokeCap.Round)
        drawSnail(foot = board - Offset(0f, radius * 0.1f), radius, colors)
    }
}

/** Two friends who must not touch each other's pool. */
private fun DrawScope.drawFlameAndDrop(colors: SceneryColors) {
    val radius = unit * 0.13f
    val middle = Offset(size.width * 0.26f, size.height * 0.62f)
    listOf(colors.accent to -1.4f, colors.secondAccent to 1.4f).forEach { (color, side) ->
        val center = middle + Offset(side * radius, 0f)
        val body = Path().apply {
            moveTo(center.x, center.y - radius * 2.2f)
            cubicTo(center.x + radius * 0.3f, center.y - radius * 1.2f, center.x + radius, center.y - radius * 0.7f, center.x + radius, center.y)
            cubicTo(center.x + radius, center.y + radius * 1.3f, center.x - radius, center.y + radius * 1.3f, center.x - radius, center.y)
            cubicTo(center.x - radius, center.y - radius * 0.7f, center.x - radius * 0.3f, center.y - radius * 1.2f, center.x, center.y - radius * 2.2f)
            close()
        }
        drawPath(body, color)
        for (eye in listOf(-0.35f, 0.35f)) drawCircle(colors.ground, radius * 0.17f, center + Offset(eye * radius, 0f))
    }
}

/** Low and flat over the hill, with the wind behind it. */
private fun DrawScope.drawSpeedingCar(colors: SceneryColors) {
    val length = unit * 0.62f
    val rear = Offset(size.width * 0.17f, size.height * 0.78f)
    fun at(along: Float, up: Float) = rear + Offset(along, -up) * length
    val body = Path().apply {
        moveTo(at(0f, 0.05f))
        lineTo(at(0.01f, 0.2f))
        quadraticTo(at(0.16f, 0.24f), at(0.28f, 0.3f))
        quadraticTo(at(0.5f, 0.36f), at(0.66f, 0.22f))
        quadraticTo(at(0.92f, 0.2f), at(1f, 0.1f))
        lineTo(at(0.99f, 0.05f))
        close()
    }
    val window = Path().apply {
        moveTo(at(0.3f, 0.215f))
        quadraticTo(at(0.44f, 0.33f), at(0.61f, 0.215f))
        close()
    }
    for ((index, height) in listOf(0.27f, 0.17f, 0.08f).withIndex()) {
        drawLine(colors.onSun, at(-0.34f + index * 0.07f, height), at(-0.07f, height), strokeWidth = length * 0.018f, cap = StrokeCap.Round)
    }
    drawPath(body, colors.accent)
    drawPath(window, colors.sky)
    drawLine(colors.accent, at(0.01f, 0.27f), at(0.13f, 0.27f), strokeWidth = length * 0.03f, cap = StrokeCap.Round)
    for (along in listOf(0.2f, 0.8f)) {
        drawCircle(colors.onSun, length * 0.085f, at(along, 0.06f))
        drawCircle(colors.sun, length * 0.045f, at(along, 0.06f))
    }
}

private fun Path.moveTo(point: Offset) = moveTo(point.x, point.y)
private fun Path.lineTo(point: Offset) = lineTo(point.x, point.y)
private fun Path.quadraticTo(bend: Offset, end: Offset) = quadraticTo(bend.x, bend.y, end.x, end.y)

/** Looks to the right, the shell as big as [radius]. */
private fun DrawScope.drawSnail(foot: Offset, radius: Float, colors: SceneryColors) {
    val head = foot + Offset(radius * 1.35f, -radius * 1.15f)
    val body = Path().apply {
        moveTo(foot.x - radius * 1.5f, foot.y)
        lineTo(foot.x + radius * 0.9f, foot.y)
        quadraticTo(foot.x + radius * 1.5f, foot.y, head.x, head.y)
    }
    for (aside in listOf(-0.25f, 0.35f)) {
        val feeler = head + Offset(radius * aside, -radius * 0.75f)
        drawLine(colors.sun, head, feeler, strokeWidth = radius * 0.1f, cap = StrokeCap.Round)
        drawCircle(colors.sun, radius * 0.12f, feeler)
    }
    drawPath(body, colors.sun, style = Stroke(radius * 0.42f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawCircle(colors.sun, radius * 0.32f, head)
    val shell = foot + Offset(-radius * 0.2f, -radius * 1.05f)
    drawCircle(colors.secondAccent, radius, shell)
    drawPath(swirl(shell, radius * 0.78f), colors.onSun, style = Stroke(radius * 0.13f, cap = StrokeCap.Round))
}

private fun swirl(middle: Offset, radius: Float) = Path().apply {
    for (step in 0..SWIRL_STEPS) {
        val share = step / SWIRL_STEPS.toFloat()
        val angle = share * SWIRL_TURNS * 2 * PI.toFloat()
        val point = middle + Offset(cos(angle), sin(angle)) * (radius * share)
        if (step == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y)
    }
}

/** Three cards of a hand stuck into the slope. */
private fun DrawScope.drawCards(colors: SceneryColors) {
    val card = Size(unit * 0.2f, unit * 0.32f)
    val foot = Offset(size.width * 0.14f, size.height * 0.84f)
    listOf(-22f to colors.secondAccent, 0f to colors.ground, 22f to colors.accent).forEach { (degrees, color) ->
        rotate(degrees, pivot = foot) {
            val corner = CornerRadius(card.width * 0.14f)
            val topLeft = foot - Offset(card.width / 2, card.height)
            drawRoundRect(color, topLeft, card, corner)
            drawRoundRect(colors.onSun, topLeft, card, corner, style = Stroke(card.width * 0.05f))
        }
    }
}

/** Three by three lines stuck into the slope, with a game in progress. */
private fun DrawScope.drawNoughtsAndCrosses(colors: SceneryColors) {
    val cell = unit * 0.15f
    val topLeft = Offset(size.width * 0.12f, size.height * 0.5f)
    val line = cell * 0.12f
    fun center(row: Int, column: Int) = topLeft + Offset((column + 0.5f) * cell, (row + 0.5f) * cell)
    rotate(-8f, pivot = center(1, 1)) {
        for (index in 1..2) {
            drawLine(colors.onSun, topLeft + Offset(index * cell, 0f), topLeft + Offset(index * cell, 3 * cell), line, StrokeCap.Round)
            drawLine(colors.onSun, topLeft + Offset(0f, index * cell), topLeft + Offset(3 * cell, index * cell), line, StrokeCap.Round)
        }
        val arm = cell * 0.26f
        listOf(center(0, 0), center(1, 1), center(2, 0)).forEach { middle ->
            drawLine(colors.accent, middle - Offset(arm, arm), middle + Offset(arm, arm), line * 1.4f, StrokeCap.Round)
            drawLine(colors.accent, middle + Offset(-arm, arm), middle + Offset(arm, -arm), line * 1.4f, StrokeCap.Round)
        }
        listOf(center(0, 2), center(2, 1)).forEach { drawCircle(colors.secondAccent, arm, it, style = Stroke(line * 1.4f)) }
    }
}

/** The upright board with discs of both players in it. */
private fun DrawScope.drawDiscRack(colors: SceneryColors) {
    val cell = unit * 0.11f
    val topLeft = Offset(size.width * 0.1f, size.height * 0.5f)
    drawRoundRect(colors.onSun, topLeft, Size(5 * cell, 4 * cell), CornerRadius(cell * 0.3f))
    // From the bottom up, column by column
    val stacks = listOf("A", "BAB", "AAB", "BA", "")
    stacks.forEachIndexed { column, stack ->
        for (level in 0 until 4) {
            val color = when (stack.getOrNull(level)) {
                'A' -> colors.accent
                'B' -> colors.secondAccent
                else -> colors.ground
            }
            drawCircle(color, cell * 0.38f, topLeft + Offset((column + 0.5f) * cell, (3.5f - level) * cell))
        }
    }
}

/** A king and a pawn in the grass. */
private fun DrawScope.drawChessPieces(colors: SceneryColors) {
    drawChessPiece(ChessPieceKind.KING, topLeft = Offset(size.width * 0.08f, size.height * 0.42f), side = unit * 0.5f, color = colors.accent, outline = colors.onSun)
    drawChessPiece(ChessPieceKind.PAWN, topLeft = Offset(size.width * 0.08f + unit * 0.4f, size.height * 0.56f), side = unit * 0.36f, color = colors.secondAccent, outline = colors.onSun)
}

/** Two dice on the slope. */
private fun DrawScope.drawDice(colors: SceneryColors) {
    drawDie(topLeft = Offset(size.width * 0.1f, size.height * 0.56f), color = colors.accent, pipColor = colors.onSun, pips = listOf(0 to 0, 2 to 0, 1 to 1, 0 to 2, 2 to 2))
    drawDie(topLeft = Offset(size.width * 0.1f + unit * 0.3f, size.height * 0.62f), color = colors.secondAccent, pipColor = colors.onSun, pips = listOf(0 to 0, 1 to 1, 2 to 2))
}

/** [pips] as column to row in a grid of three by three. */
private fun DrawScope.drawDie(topLeft: Offset, color: Color, pipColor: Color, pips: List<Pair<Int, Int>>) {
    val side = unit * 0.24f
    drawRoundRect(color, topLeft, Size(side, side), CornerRadius(side * 0.2f))
    pips.forEach { (column, row) ->
        drawCircle(pipColor, side * 0.09f, topLeft + Offset((column + 1) * side / 4, (row + 1) * side / 4))
    }
}

/** Equal tiles on the slope, except for one. */
private fun DrawScope.drawOddTile(colors: SceneryColors) {
    val side = unit * 0.14f
    val oddTile = 1 to 2
    for (row in 0 until 3) {
        for (column in 0 until 3) {
            drawRoundRect(
                color = if (row to column == oddTile) colors.accent else colors.secondAccent,
                topLeft = Offset(size.width * 0.12f + column * side * 1.12f, size.height * 0.48f + row * side * 1.12f),
                size = Size(side, side),
                cornerRadius = CornerRadius(side * 0.18f),
            )
        }
    }
}

/** Two posts with poles between them, to be jumped over. */
private fun DrawScope.drawJumpingFence(colors: SceneryColors) {
    val left = size.width * 0.14f
    val right = left + unit * 0.5f
    val top = size.height * 0.56f
    val bottom = top + unit * 0.36f
    repeat(3) { index ->
        val y = top + unit * (0.06f + index * 0.1f)
        drawLine(if (index % 2 == 0) colors.accent else colors.secondAccent, Offset(left, y), Offset(right, y), strokeWidth = unit * 0.045f, cap = StrokeCap.Round)
    }
    listOf(left, right).forEach { x -> drawLine(colors.onSun, Offset(x, top), Offset(x, bottom), strokeWidth = unit * 0.05f, cap = StrokeCap.Round) }
}

/** A sheet of paper in the grass with a flower on it. */
private fun DrawScope.drawScribble(colors: SceneryColors) {
    val sheet = Size(unit * 0.56f, unit * 0.42f)
    val topLeft = Offset(size.width * 0.1f, size.height * 0.5f)
    val flower = topLeft + Offset(sheet.width * 0.5f, sheet.height * 0.36f)
    val petal = unit * 0.045f
    rotate(-7f, pivot = topLeft) {
        drawRoundRect(colors.onSun, topLeft, sheet, CornerRadius(unit * 0.03f))
        drawLine(colors.accent, flower, flower + Offset(0f, sheet.height * 0.5f), strokeWidth = unit * 0.025f, cap = StrokeCap.Round)
        listOf(Offset(petal, 0f), Offset(-petal, 0f), Offset(0f, petal), Offset(0f, -petal)).forEach { drawCircle(colors.secondAccent, petal, flower + it) }
        drawCircle(colors.sun, petal * 0.8f, flower)
    }
}

/** Claimed tiles on the slope, and a trail that leaves them. */
private fun DrawScope.drawTrail(colors: SceneryColors) {
    val tile = unit * 0.085f
    listOf(0 to 0, 1 to 0, 2 to 0, 0 to 1, 1 to 1, 2 to 1, 3 to 1, 1 to 2, 2 to 2).forEach { (column, row) ->
        drawRoundRect(
            color = colors.accent,
            topLeft = Offset(size.width * 0.3f + column * tile * 1.1f, size.height * 0.6f + row * tile * 1.1f),
            size = Size(tile, tile),
            cornerRadius = CornerRadius(tile * 0.2f),
        )
    }
    val trail = Path().apply {
        moveTo(size.width * 0.3f + tile * 4.4f, size.height * 0.72f)
        cubicTo(size.width * 0.58f, size.height * 0.5f, size.width * 0.64f, size.height * 0.95f, size.width * 0.84f, size.height * 0.68f)
    }
    drawPath(
        path = trail,
        color = colors.secondAccent,
        style = Stroke(tile * 0.5f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(tile * 0.6f, tile * 0.8f))),
    )
}

@Preview
@Composable
private fun LiveSceneryPreview() {
    SchneaggchatTheme {
        Column {
            (LiveGameId.entries + null).forEach {
                LiveScenery(gameId = it, modifier = Modifier.fillMaxWidth().height(170.dp))
            }
        }
    }
}
