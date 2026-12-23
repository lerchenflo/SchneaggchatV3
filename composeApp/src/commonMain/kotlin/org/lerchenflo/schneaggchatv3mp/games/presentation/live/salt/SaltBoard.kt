package org.lerchenflo.schneaggchatv3mp.games.presentation.live.salt

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import kotlin.math.sin
import kotlin.random.Random
import org.jetbrains.compose.resources.imageResource
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoSlot
import org.lerchenflo.schneaggchatv3mp.games.domain.live.Maze
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazeDirection
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazePoint
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazePosition
import org.lerchenflo.schneaggchatv3mp.games.domain.live.OTHERS_LATE_MILLIS
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SALT_TRAIL_MILLIS
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SALT_YARD
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SaltFarm
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SaltMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SaltPlayer
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SaltSabotage
import org.lerchenflo.schneaggchatv3mp.games.domain.live.canSee
import org.lerchenflo.schneaggchatv3mp.games.domain.live.sightFrom
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.rememberServerFrames
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggio.rememberIoColors
import org.lerchenflo.schneaggchatv3mp.games.presentation.towerstack.drawSnail
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.icon_schneagg_alternative

/** How many tiles fit into the shorter side. */
private const val TILES_IN_VIEW = 11f
private const val SIGHT = 6f
private const val SIGHT_OF_IMPOSTOR = 7f
private const val SIGHT_IN_THE_DARK = 2.5f

// As a share of a tile
private const val SNAIL_SIZE = 1.5f
private const val TRAIL_WIDTH = 0.35f

/** The slime lies under the foot, not under the shell. */
private const val TRAIL_DROP = 0.3f

private const val TRAIL_STRENGTH = 0.6f
private const val GHOST_ALPHA = 0.4f

private const val SALTING_MILLIS = 1_400
private const val SALT_GRAINS = 40

internal val STATION_SIGNS = listOf("🐄", "🧀", "🐑", "🐌", "🧦", "🧙", "✉️", "🛁")

/** The farm around the own snail, or all of it with [isWholeMap]. */
@Composable
internal fun SaltBoard(state: SaltState, match: SaltMatch, farm: SaltFarm, serverNow: () -> Long, modifier: Modifier = Modifier, isWholeMap: Boolean = false) {
    val map = farm.map
    val now by rememberServerFrames(serverNow)
    val colors = MaterialTheme.colorScheme
    val snail = imageResource(Res.drawable.icon_schneagg_alternative)
    val textMeasurer = rememberTextMeasurer(cacheSize = 64)
    val nameStyle = MaterialTheme.typography.labelMedium.copy(color = colors.onSurface, fontWeight = FontWeight.Bold)
    val names = match.players.associate { it.id to state.userOf(it.id)?.name.text() }
    val sabotage = match.activeSabotage(now)
    val snailColors = rememberSnailColors(match.players)
    val ownId = state.ownPlayer?.id
    val areaNames = farm.middles.keys.associateWith { stringResource(saltAreaTitle(it)) }
    val saltedAt = rememberSaltings(state, match, serverNow)
    Canvas(modifier = modifier.fillMaxSize().clipToBounds()) {
        fun shownTime(id: Int) = if (id == ownId) now else now - OTHERS_LATE_MILLIS
        val own = state.ownPlayer?.let { match.positionOf(it, now) }
        val seesAll = isWholeMap || own == null
        val tile = if (seesAll) minOf(size.width / map.columns, size.height / map.rows.size) else size.minDimension / TILES_IN_VIEW
        val camera = if (seesAll) Offset(map.columns / 2f, map.rows.size / 2f) else own.middle()
        translate(size.width / 2 - camera.x * tile, size.height / 2 - camera.y * tile) {
            drawSaltFarm(farm, tile, colors)
            drawAreaNames(farm, areaNames, tile, textMeasurer, colors)
            if (!isWholeMap) drawTrails(match, map, ::shownTime, tile, floorOf = { colors.saltFloor(farm.areas[it] ?: SALT_YARD) }) { id -> if (sabotage == SaltSabotage.SAME) colors.outline else snailColors[id] ?: colors.outline }
            drawStations(match, map, tile, textMeasurer)
            match.puddles.forEach { (id, puddle) ->
                val done = saltedAt[id]?.let { ((now - it) / SALTING_MILLIS.toFloat()).coerceIn(0f, 1f) } ?: 1f
                drawPuddle(map.middleOf(puddle), tile * done, tile, colors)
                if (done < 1f) drawSalting(map.middleOf(puddle), done, tile, snail, snailColors[id] ?: colors.outline, colors)
            }
            if (!isWholeMap) {
                match.players.filter { state.isSeen(it, match) }.forEach { player ->
                    val position = match.positionOf(player, shownTime(player.id)) ?: return@forEach
                    if (!seesAll && !state.isOut && player.id != ownId && !map.canSee(own.point(), position.point())) return@forEach
                    val isDisguised = sabotage == SaltSabotage.SAME && player.id != ownId
                    drawPlayer(position, tile, snail, if (isDisguised) colors.outline else snailColors[player.id] ?: colors.outline, colors.surface, isGhost = player.id in match.outIds)
                    match.busyAt[player.id]?.let { drawSign("💭", (position.middle() - Offset(0f, 1.7f)) * tile, tile * 0.6f, textMeasurer) }
                    if (!isDisguised) drawName(names[player.id].orEmpty(), position.middle(), tile, textMeasurer, nameStyle, colors.surface)
                }
            } else if (own != null) {
                drawCircle(colors.primary, tile * 0.7f, own.middle() * tile)
            }
        }
        if (!seesAll && !state.isOut) {
            val sight = if (match.isImpostor) SIGHT_OF_IMPOSTOR else if (sabotage == SaltSabotage.DARK) SIGHT_IN_THE_DARK else SIGHT
            drawFog(map.sightFrom(own.point(), sight), camera, tile, colors.scrim.copy(alpha = if (sabotage == SaltSabotage.DARK) 0.92f else 0.6f))
        }
    }
}

private fun SaltState.isSeen(player: SaltPlayer, match: SaltMatch): Boolean {
    if (player.id == ownPlayer?.id) return true
    return player.id !in match.hiddenIds && (player.id !in match.outIds || isOut || ownPlayer == null)
}

/** The same on every phone with the same theme, so in a meeting everybody can talk about the color of the slime. */
@Composable
internal fun rememberSnailColors(players: List<SaltPlayer>): Map<Int, Color> {
    val slots = players.map { IoSlot(slot = it.id, userId = it.userId, bot = false, standIn = false, team = it.id, shade = 0) }
    val colors = rememberIoColors(slots = slots, ownTeam = null)
    return players.associate { it.id to colors.snail(it.id) }
}

/** The slime gets paler until it has dried up: the strongest end shows where somebody went. */
private fun DrawScope.drawTrails(match: SaltMatch, map: Maze, shownTime: (id: Int) -> Long, tile: Float, floorOf: (tile: Int) -> Color, colorOf: (id: Int) -> Color) {
    match.trails.forEach { piece ->
        val now = shownTime(piece.id)
        val age = (now - piece.at) / SALT_TRAIL_MILLIS.toFloat()
        if (age !in 0f..1f) return@forEach
        val from = map.middleOf(piece.tile)
        // Only as far as the snail has already come
        val running = match.steps[piece.id]?.find { it.at == piece.at }
        val way = if (running == null) 1f else ((now - piece.at) / running.millis.toFloat()).coerceAtMost(1f)
        drawLine(
            // Not see-through, else every joint would be darker
            color = lerp(floorOf(piece.tile), colorOf(piece.id), (1f - age) * TRAIL_STRENGTH),
            start = from * tile + Offset(0f, tile * TRAIL_DROP),
            end = (from + (map.middleOf(piece.to) - from) * way) * tile + Offset(0f, tile * TRAIL_DROP),
            strokeWidth = tile * TRAIL_WIDTH,
            cap = StrokeCap.Round,
        )
    }
}

private fun MazePosition.point() = MazePoint(x + 0.5f, y + 0.5f)

private fun MazePosition.middle() = Offset(x + 0.5f, y + 0.5f)

private fun Maze.middleOf(tile: Int) = Offset(tile % columns + 0.5f, tile / columns + 0.5f)

/** The own open tasks are marked. */
private fun DrawScope.drawStations(match: SaltMatch, map: Maze, tile: Float, textMeasurer: TextMeasurer) {
    map.rows.forEachIndexed { row, signs ->
        signs.forEachIndexed { column, _ ->
            val middle = Offset(column + 0.5f, row + 0.5f)
            val station = map.stationAt(row * map.columns + column)
            if (station != null) {
                if (match.tasks.any { it.station == station && !it.isDone }) drawSign("❗", (middle - Offset(0f, 0.9f)) * tile, tile * 0.55f, textMeasurer)
                drawSign(STATION_SIGNS[station - 1], middle * tile, tile * 0.9f, textMeasurer)
            }
            if (map.rows[row][column] == SaltState.BELL) drawSign("🔔", middle * tile, tile * 0.9f, textMeasurer)
        }
    }
}

private fun DrawScope.drawSign(sign: String, middle: Offset, height: Float, textMeasurer: TextMeasurer) {
    val text = textMeasurer.measure(sign, TextStyle(fontSize = (height * 0.8f).toSp()))
    drawText(text, topLeft = middle - Offset(text.size.width / 2f, text.size.height / 2f))
}

/** [width]: how far it has spread, a [tile] when it is done. */
private fun DrawScope.drawPuddle(middle: Offset, width: Float, tile: Float, colors: ColorScheme) {
    val spot = Size(width * 1.1f, width * 0.7f)
    val topLeft = middle * tile - Offset(spot.width / 2, spot.height / 2)
    drawOval(colors.error, topLeft, spot)
    drawRoundRect(colors.errorContainer, topLeft + Offset(spot.width * 0.25f, spot.height * 0.2f), Size(spot.width * 0.3f, spot.height * 0.2f), CornerRadius(spot.height))
}

/** Salt rains down, and the snail melts into its puddle. [done] from 0 to 1. */
private fun DrawScope.drawSalting(middle: Offset, done: Float, tile: Float, image: ImageBitmap, color: Color, colors: ColorScheme) {
    val size = tile * SNAIL_SIZE * (1f - done)
    if (size >= 1f) {
        drawSnail(
            image = image,
            centerX = middle.x * tile,
            footY = (middle.y + 0.4f * (1f - done)) * tile,
            size = size,
            facingLeft = false,
            // Shakes its head at the salt
            tiltDeg = sin(done * 30f) * 12f,
            color = color,
            outline = colors.surface,
        )
    }
    val grains = Random(SALT_GRAINS)
    repeat(SALT_GRAINS) {
        val column = grains.nextFloat() * 1.4f - 0.7f
        val fall = (done * 2f - grains.nextFloat()).coerceIn(0f, 1f)
        if (fall in 0.01f..0.99f) drawCircle(colors.inverseSurface, tile * 0.05f, (middle + Offset(column, -1.6f + 1.9f * fall)) * tile)
    }
}

/** When everybody was salted before the own eyes, by the server's clock. A puddle found later just lies there. */
@Composable
private fun rememberSaltings(state: SaltState, match: SaltMatch, serverNow: () -> Long): Map<Int, Long> {
    val saltings = remember { mutableStateMapOf<Int, Long>() }
    var lastSeenIds by remember { mutableStateOf(emptySet<Int>()) }
    LaunchedEffect(match) {
        match.puddles.keys.filter { it in lastSeenIds && it !in saltings }.forEach { saltings[it] = serverNow() }
        lastSeenIds = match.players.filter { it.id !in match.puddles && it.id !in match.outIds && it.id !in match.hiddenIds }.map { it.id }.toSet()
    }
    return saltings
}

private fun DrawScope.drawPlayer(position: MazePosition, tile: Float, image: ImageBitmap, color: Color, outline: Color, isGhost: Boolean) {
    val alpha = if (isGhost) GHOST_ALPHA else 1f
    val middle = position.middle() * tile
    drawSnail(
        image = image,
        centerX = middle.x,
        footY = middle.y + tile * 0.4f,
        size = tile * SNAIL_SIZE,
        facingLeft = position.heading == MazeDirection.LEFT,
        tiltDeg = 0f,
        color = color.copy(alpha = alpha),
        outline = outline.copy(alpha = alpha),
    )
}

private fun DrawScope.drawName(name: String, middle: Offset, tile: Float, textMeasurer: TextMeasurer, style: TextStyle, background: Color) {
    val text = textMeasurer.measure(name, style, maxLines = 1)
    drawText(text, topLeft = Offset(middle.x * tile - text.size.width / 2, (middle.y - 0.75f) * tile - text.size.height), shadow = Shadow(background, blurRadius = tile * 0.2f))
}

/** Everything outside of [sight], with the [camera] in the middle of the screen. */
private fun DrawScope.drawFog(sight: List<MazePoint>, camera: Offset, tile: Float, color: Color) {
    val fog = Path().apply {
        fillType = PathFillType.EvenOdd
        addRect(Rect(Offset.Zero, size))
        sight.forEachIndexed { index, point ->
            val spot = center + (Offset(point.x, point.y) - camera) * tile
            if (index == 0) moveTo(spot.x, spot.y) else lineTo(spot.x, spot.y)
        }
        close()
    }
    drawPath(fog, color)
}
