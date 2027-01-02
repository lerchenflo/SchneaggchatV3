package org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggio

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IO_NO_OWNER
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoFeedType
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoLand
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoPose
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoTilePlace

private const val BURST_MILLIS = 700.0
private const val GAIN_MILLIS = 1_200.0
private const val FILL_MILLIS = 800.0
private const val ROCK_FADE_MILLIS = 350.0
private const val ROCK_SHAKE_MILLIS = 400.0

/** Fewer new tiles are only the way of a snail. */
private const val MIN_FILLED_TILES = 4

private const val CUBES = 9
private val TEXT_EDGE = 4.dp

/** All in tiles. */
private const val CUBE_SIZE = 0.35f
private const val CUBE_WALL = 0.12f
private const val CUBE_REACH = 2.2
private const val CUBE_JUMP = 1.1
private const val FILL_JUMP = 0.5f
private const val WAVE_WIDTH = 1.4f
private const val GAIN_START = 1.6f
private const val GAIN_RISE = 1.6f
private const val ROCK_SHAKE = 0.18f
private const val ROCK_WALL = 0.22f
private const val ROCK_CORNER = 0.25f

private const val ROCK_SHAKES = 4

private val CUTS = setOf(IoFeedType.TRAIL_CUT, IoFeedType.ENCLOSED, IoFeedType.EXTRA_SAVED, IoFeedType.SELF_CRASH, IoFeedType.ZONE_DEATH)

/** What happened on the board and is shown for a moment: a snail was cut or filled an area, or the own one got points or hit a rock. */
internal class IoEffects(private val ownSlot: Int?, private val boardSize: Int) {
    /** [progress] from 0 to 1, then it is over. */
    class Burst(val slot: Int, val pose: IoPose, val progress: Float)

    class Gain(val points: Int, val progress: Float)

    /** New land; its color pours out from [origin], where the snail closed it, as far as [reach]. */
    class Filled(val slot: Int, val outline: IoOutline, val origin: Offset, val reach: Float)

    class Fill(val filled: Filled, val progress: Float)

    /** [shake]: how far the shaking is, from 0 to 1. [strength] goes from 1 to 0 once the snail is free. */
    class RockHit(val tile: IoTilePlace, val shake: Float, val strength: Float)

    private class RockContact(var tile: IoTilePlace, var ageMillis: Double = 0.0, var freeMillis: Double = 0.0)

    private class Running<T>(val what: T, val lastsMillis: Double, var ageMillis: Double = 0.0) {
        val progress: Float get() = (ageMillis / lastsMillis).toFloat()
    }

    private val runningBursts = mutableListOf<Running<Pair<Int, IoPose>>>()
    private val runningFills = mutableListOf<Running<Filled>>()
    private var runningGain: Running<Int>? = null
    private var rockContact: RockContact? = null

    /** Counts up when the own snail runs into something, not again while it slides along. */
    var rockHits by mutableIntStateOf(0)
        private set

    /** Null before the first match: what happened until then is not shown again. */
    private var lastEventId: Long? = null
    private var ownPoints: Int? = null
    private var land: IoLand? = null

    val bursts: List<Burst> get() = runningBursts.map { Burst(it.what.first, it.what.second, it.progress) }

    /** Where the own snail was cut, as long as its cubes fly. */
    val ownCutPose: IoPose? get() = runningBursts.find { it.what.first == ownSlot }?.what?.second
    val fills: List<Fill> get() = runningFills.map { Fill(it.what, it.progress) }
    val gain: Gain? get() = runningGain?.let { Gain(it.what, it.progress) }

    val rockHit: RockHit?
        get() = rockContact?.let {
            RockHit(
                tile = it.tile,
                shake = (it.ageMillis / ROCK_SHAKE_MILLIS).coerceAtMost(1.0).toFloat(),
                strength = (1 - it.freeMillis / ROCK_FADE_MILLIS).toFloat(),
            )
        }

    /** For every frame in which [tile] blocks the own snail. */
    fun onRockHit(tile: IoTilePlace) {
        val contact = rockContact ?: RockContact(tile).also {
            rockContact = it
            rockHits++
        }
        contact.tile = tile
        contact.freeMillis = 0.0
    }

    /** [poseOf]: where a snail was before [match], one that was cut is not in it any more. */
    fun onMatch(match: IoMatch, poseOf: (slot: Int) -> IoPose?) {
        val seenUntil = lastEventId
        if (seenUntil != null) {
            match.feed.filter { it.id > seenUntil && it.type in CUTS }.forEach { event ->
                val slot = event.slot ?: return@forEach
                poseOf(slot)?.let { runningBursts += Running(slot to it, BURST_MILLIS) }
            }
        }
        land?.takeIf { it !== match.land }?.let { before -> addFills(before, match, poseOf) }
        land = match.land
        lastEventId = match.feed.lastOrNull()?.id ?: seenUntil ?: 0
        val points = match.scores[ownSlot]?.points ?: return
        val gained = points - (ownPoints ?: points)
        if (gained > 0) runningGain = Running(gained, GAIN_MILLIS)
        ownPoints = points
    }

    private fun addFills(before: IoLand, match: IoMatch, poseOf: (slot: Int) -> IoPose?) {
        val newTiles = mutableMapOf<Int, MutableList<Int>>()
        for (index in 0 until match.land.size) {
            val owner = match.land[index]
            if (owner != before[index] && owner != IO_NO_OWNER) newTiles.getOrPut(owner) { mutableListOf() } += index
        }
        newTiles.forEach { (slot, tiles) ->
            val pose = poseOf(slot)
            if (pose == null || tiles.size < MIN_FILLED_TILES) return@forEach
            val isNew = BooleanArray(boardSize * boardSize)
            tiles.forEach { isNew[it] = true }
            val outline = outlineOf(boardSize, isNew)
            val origin = Offset(pose.x.toFloat(), pose.y.toFloat())
            val corners = with(outline.bounds) { listOf(topLeft, topRight, bottomLeft, bottomRight) }
            runningFills += Running(Filled(slot, outline, origin, reach = corners.maxOf { (it - origin).getDistance() }), FILL_MILLIS)
        }
    }

    fun advance(frameMillis: Double) {
        runningFills.forEach { it.ageMillis += frameMillis }
        runningFills.removeAll { it.ageMillis >= it.lastsMillis }
        runningBursts.forEach { it.ageMillis += frameMillis }
        runningBursts.removeAll { it.ageMillis >= it.lastsMillis }
        runningGain?.let { it.ageMillis += frameMillis }
        runningGain = runningGain?.takeIf { it.ageMillis < it.lastsMillis }
        rockContact?.let {
            it.ageMillis += frameMillis
            it.freeMillis += frameMillis
        }
        rockContact = rockContact?.takeIf { it.freeMillis < ROCK_FADE_MILLIS }
    }
}

/** Little cubes in the color of the snail fly off to all sides and shrink. */
internal fun DrawScope.drawBurst(burst: IoEffects.Burst, view: BoardView, colors: IoColors) {
    val side = CUBE_SIZE * view.tile * (1 - burst.progress)
    val wall = Offset(0f, CUBE_WALL * view.tile * (1 - burst.progress))
    // Fast at first
    val way = 1.0 - (1 - burst.progress) * (1 - burst.progress)
    val height = (sin(burst.progress * PI) * CUBE_JUMP).toFloat()
    repeat(CUBES) { index ->
        val angle = 2 * PI * index / CUBES
        // Every second one flies less far
        val distance = way * CUBE_REACH * (if (index % 2 == 0) 1.0 else 0.6)
        val topLeft = view.point(burst.pose.x + cos(angle) * distance, burst.pose.y + sin(angle) * distance, height) - Offset(side / 2, side / 2)
        drawRect(colors.landWall(burst.slot), topLeft + wall, Size(side, side))
        drawRect(colors.snail(burst.slot), topLeft, Size(side, side))
    }
}

/** The tile that stopped the snail turns red and shakes, so it is clear that there is no way through. */
internal fun DrawScope.drawRockHit(hit: IoEffects.RockHit, view: BoardView, colors: IoColors) {
    val swing = sin(hit.shake * ROCK_SHAKES * 2 * PI) * (1 - hit.shake) * ROCK_SHAKE
    val topLeft = view.point(hit.tile.column + swing, hit.tile.row.toDouble())
    val size = Size(view.tile, view.tileHeight)
    val corner = CornerRadius(view.tile * ROCK_CORNER)
    drawRoundRect(colors.blockedWall, topLeft + Offset(0f, ROCK_WALL * view.tile), size, corner, alpha = hit.strength)
    drawRoundRect(colors.blocked, topLeft, size, corner, alpha = hit.strength)
}

/** The new land jumps up a little while its color pours over it, with a bright wave in front. */
internal fun DrawScope.drawFill(fill: IoEffects.Fill, view: BoardView, colors: IoColors) {
    val filled = fill.filled
    // Drawing inside a cut out shape is slow, so not for land out of sight
    if (!filled.outline.bounds.overlaps(view.visible)) return
    inTiles(view) {
        // Fast at first
        val radius = filled.reach * (1 - (1 - fill.progress) * (1 - fill.progress)) + WAVE_WIDTH * fill.progress
        val jump = (sin(fill.progress * PI) * FILL_JUMP).toFloat()
        // Only as high as the jump: the land below has its own wall, and none where it touches the land from before
        listOf(0f, -jump / 2).forEach { height -> translate(top = height) { drawOutline(filled.outline, view, colors.landWall(filled.slot)) } }
        translate(top = -jump) {
            drawOutline(filled.outline, view, colors.trail(filled.slot))
            clipPath(filled.outline.path) {
                drawCircle(colors.snail(filled.slot), radius, filled.origin)
                drawCircle(colors.glow(filled.slot), radius, filled.origin, style = Stroke(WAVE_WIDTH))
            }
        }
    }
}

/** "+3" that goes up from the own snail at [pose]. */
internal fun DrawScope.drawGain(gain: IoEffects.Gain, pose: IoPose, slot: Int, view: BoardView, colors: IoColors, measurer: TextMeasurer, style: TextStyle) {
    val text = measurer.measure("+${gain.points}", style)
    val middle = view.point(pose.x, pose.y, height = GAIN_START + GAIN_RISE * gain.progress)
    val topLeft = middle - Offset(text.size.width / 2f, text.size.height / 2f)
    drawOutlinedText(text, topLeft, colors.name(slot), colors.ground, alpha = 1 - gain.progress * gain.progress)
}

/** With an edge in the color of the ground, so a colored text can be read on land of the same color. */
internal fun DrawScope.drawOutlinedText(text: TextLayoutResult, topLeft: Offset, color: Color, edge: Color, alpha: Float = 1f) {
    drawText(text, edge, topLeft, alpha, drawStyle = Stroke(TEXT_EDGE.toPx(), join = StrokeJoin.Round))
    drawText(text, color, topLeft, alpha, drawStyle = Fill)
}
