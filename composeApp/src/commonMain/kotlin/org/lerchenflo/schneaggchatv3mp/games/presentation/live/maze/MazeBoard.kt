package org.lerchenflo.schneaggchatv3mp.games.presentation.live.maze

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import kotlin.math.PI
import kotlin.math.sin
import org.jetbrains.compose.resources.imageResource
import org.lerchenflo.schneaggchatv3mp.games.domain.live.Maze
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazeActor
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazeDirection
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazeMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazePosition
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.rememberServerFrames
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.drawSnail
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.icon_schneagg_alternative

// All sizes as a share of a tile
private const val WALL_WIDTH = 0.42f
private const val DOT_RADIUS = 0.1f
private const val BIG_DOT_RADIUS = 0.26f
private const val SNAIL_SIZE = 1.9f
private const val GHOST_WIDTH = 1.15f

private const val PULSE_MILLIS = 600f

/** This long before it is over the ghosts blink. */
private const val POWER_WARNING_MILLIS = 2_000L
private const val BLINK_MILLIS = 200L

/** Red, pink, cyan and orange in every theme: hardly any theme has four colors that are told apart on the run. */
private val GHOST_COLORS = listOf(Color(0xFFE53935), Color(0xFFF48FB1), Color(0xFF26C6DA), Color(0xFFFB8C00))

/** The maze with everybody in it, drawn anew with every frame. */
@Composable
internal fun MazeBoard(state: MazeLiveState, match: MazeMatch, maze: Maze, serverNow: () -> Long, modifier: Modifier = Modifier) {
    val now by rememberServerFrames(serverNow)
    val colors = MaterialTheme.colorScheme
    val snail = imageResource(Res.drawable.icon_schneagg_alternative)
    val textMeasurer = rememberTextMeasurer()
    val nameStyle = MaterialTheme.typography.labelSmall.copy(color = colors.onSurface, fontWeight = FontWeight.Bold)
    val names = match.actors.mapNotNull { it.userId }.associateWith { state.users[it]?.name.text() }
    val walls = remember(maze) { maze.wallLines() }
    val blocks = remember(maze) { maze.wallBlocks() }
    Canvas(modifier = modifier.aspectRatio(maze.columns.toFloat() / maze.rows.size).fillMaxSize().clipToBounds()) {
        val tile = size.width / maze.columns
        walls.forEach { (from, to) -> drawLine(colors.outline, from.toPixels(tile), to.toPixels(tile), tile * WALL_WIDTH, StrokeCap.Round) }
        blocks.forEach { drawRect(colors.outline, topLeft = it.toPixels(tile), size = Size(tile, tile)) }
        maze.tilesWith(Maze.DOOR).forEach { drawDoor(maze.middleOf(it), tile, colors.outlineVariant) }
        match.dots.forEach { drawCircle(colors.onSurface, tile * DOT_RADIUS, maze.middleOf(it).toPixels(tile)) }
        val pulse = 1f + 0.2f * sin(now % PULSE_MILLIS.toLong() / PULSE_MILLIS * 2 * PI.toFloat())
        match.bigDots.forEach { drawCircle(colors.primary, tile * BIG_DOT_RADIUS * pulse, maze.middleOf(it).toPixels(tile)) }
        // The snails on top, nobody loses sight of them
        match.actors.sortedBy { it.isRunner }.forEach { actor ->
            val position = state.positionOf(actor, now) ?: return@forEach
            if (actor.isRunner) {
                drawRunner(position, tile, snail, colors, isOwn = actor.userId == state.ownUserId)
            } else {
                drawGhost(position, tile, ghostColor(actor, match, now, colors), colors, isOwn = actor.userId == state.ownUserId)
            }
            names[actor.userId]?.let { drawName(it, position, tile, textMeasurer, nameStyle, colors.surface) }
        }
    }
}

/** Every wall tile to its wall neighbours on the right and below, one alone to itself. */
private fun Maze.wallLines(): List<Pair<Offset, Offset>> = tilesWith(Maze.WALL).flatMap { tile ->
    val column = tile % columns
    val row = tile / columns
    val here = Offset(column + 0.5f, row + 0.5f)
    listOfNotNull(
        here to here,
        (here to here + Offset(1f, 0f)).takeIf { isWall(column + 1, row) },
        (here to here + Offset(0f, 1f)).takeIf { isWall(column, row + 1) },
    )
}

/** Between four wall tiles that touch: their middle, so a thick wall has no holes. */
private fun Maze.wallBlocks(): List<Offset> = tilesWith(Maze.WALL).mapNotNull { tile ->
    val column = tile % columns
    val row = tile / columns
    val isBlock = isWall(column + 1, row) && isWall(column, row + 1) && isWall(column + 1, row + 1)
    Offset(column + 0.5f, row + 0.5f).takeIf { isBlock }
}

private fun Maze.middleOf(tile: Int) = Offset(tile % columns + 0.5f, tile / columns + 0.5f)

private fun Offset.toPixels(tile: Float) = this * tile

private fun MazePosition.middle(tile: Float) = Offset((x + 0.5f) * tile, (y + 0.5f) * tile)

private fun DrawScope.drawDoor(middle: Offset, tile: Float, color: Color) {
    val half = Offset(0.5f, 0f)
    drawLine(color, (middle - half).toPixels(tile), (middle + half).toPixels(tile), tile * WALL_WIDTH / 2)
}

private fun DrawScope.drawRunner(position: MazePosition, tile: Float, image: ImageBitmap, colors: ColorScheme, isOwn: Boolean) {
    val middle = position.middle(tile)
    if (isOwn) drawCircle(colors.primaryContainer, tile * 0.95f, middle)
    drawSnail(
        image = image,
        centerX = middle.x,
        footY = middle.y + tile * 0.5f,
        size = tile * SNAIL_SIZE,
        facingLeft = position.heading == MazeDirection.LEFT,
        tiltDeg = when (position.heading) {
            MazeDirection.UP -> -35f
            MazeDirection.DOWN -> 35f
            else -> 0f
        },
        color = if (isOwn) colors.onPrimaryContainer else colors.primary,
        outline = if (isOwn) colors.primaryContainer else colors.surface,
    )
}

/**
 * Gives the color of a ghost: its own one, or a pale one while the snails may catch it.
 * Keywords: ghost, color, scared, power, blink, maze, schneaggman
 */
private fun ghostColor(actor: MazeActor, match: MazeMatch, now: Long, colors: ColorScheme): Color {
    val scaredMillis = match.powerUntil - now
    val isBlinkingOff = scaredMillis < POWER_WARNING_MILLIS && scaredMillis / BLINK_MILLIS % 2 == 0L
    if (scaredMillis > 0 && !isBlinkingOff) return colors.surfaceVariant
    return GHOST_COLORS[actor.id % GHOST_COLORS.size]
}

/** A dome with three waves at the bottom, the eyes look where it goes. */
private fun DrawScope.drawGhost(position: MazePosition, tile: Float, color: Color, colors: ColorScheme, isOwn: Boolean) {
    val middle = position.middle(tile)
    val half = tile * GHOST_WIDTH / 2
    val body = Path().apply {
        moveTo(middle.x - half, middle.y + half)
        lineTo(middle.x - half, middle.y)
        arcTo(Rect(middle.x - half, middle.y - half, middle.x + half, middle.y + half), startAngleDegrees = 180f, sweepAngleDegrees = 180f, forceMoveTo = false)
        lineTo(middle.x + half, middle.y + half)
        repeat(3) { wave ->
            val right = middle.x + half - wave * half * 2 / 3
            quadraticTo(right - half / 3, middle.y + half * 0.5f, right - half * 2 / 3, middle.y + half)
        }
        close()
    }
    drawPath(body, color)
    drawPath(body, if (isOwn) colors.onSurface else colors.surface, style = Stroke(tile * if (isOwn) 0.14f else 0.08f))
    val look = when (position.heading) {
        MazeDirection.UP -> Offset(0f, -1f)
        MazeDirection.DOWN -> Offset(0f, 1f)
        MazeDirection.LEFT -> Offset(-1f, 0f)
        MazeDirection.RIGHT -> Offset(1f, 0f)
        null -> Offset.Zero
    } * (tile * 0.07f)
    listOf(-1, 1).forEach { side ->
        val eye = middle + Offset(side * half * 0.42f, -half * 0.15f)
        drawCircle(colors.surface, tile * 0.17f, eye)
        drawCircle(colors.onSurface, tile * 0.09f, eye + look)
    }
}

private fun DrawScope.drawName(name: String, position: MazePosition, tile: Float, textMeasurer: TextMeasurer, style: TextStyle, background: Color) {
    val text = textMeasurer.measure(name, style, maxLines = 1)
    val middle = position.middle(tile)
    val left = (middle.x - text.size.width / 2).coerceIn(0f, (size.width - text.size.width).coerceAtLeast(0f))
    val top = (middle.y - tile * 0.8f - text.size.height).coerceAtLeast(0f)
    drawText(text, topLeft = Offset(left, top), shadow = Shadow(background, blurRadius = tile * 0.3f))
}
