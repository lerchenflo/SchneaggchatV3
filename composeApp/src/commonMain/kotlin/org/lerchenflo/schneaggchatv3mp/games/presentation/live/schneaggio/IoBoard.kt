package org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggio

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoExtra
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoMap
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoPickup
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoRound

/** How much shorter the way up and down looks because the camera is tilted. The rules know nothing of it. */
internal const val BOARD_TILT = 0.9f

private const val SNAIL_SIZE = 1.6f

/** In tiles, bigger than one so it is seen while driving fast. */
private const val PICKUP_SIZE = 1.3f
private const val PICKUP_HEIGHT = 0.35f

/** Of the block it is on. */
private const val ICON_SHARE = 0.7f

/** Keeps the time of the water small enough for exact steps. */
private const val WATER_CYCLE_MILLIS = 3_600_000L

/** The board around the camera of [scene], with [users]' pictures as shells. [land]: from [IoLandOutlines]. Draws anew with every frame, without recomposing. */
@Composable
internal fun IoBoard(
    match: IoMatch,
    ground: IoGroundOutlines,
    land: Map<Int, IoOutline>,
    scene: IoScene,
    colors: IoColors,
    names: Map<Int, String>,
    ownSlot: Int?,
    users: Map<String, UserIdentity>,
    serverNow: () -> Long,
    modifier: Modifier = Modifier,
) {
    val round = match.round ?: return
    var boardSize by remember { mutableStateOf(Size.Zero) }
    Box(modifier = modifier.fillMaxSize().clipToBounds().onSizeChanged { boardSize = it.toSize() }) {
        BoardCanvas(match, round, ground, land, scene, colors, names, ownSlot, serverNow)
        round.slots.forEach { slot ->
            if (slot.userId != null) ShellPicture(user = users[slot.userId], slot = slot.slot, scene = scene, boardSize = { boardSize })
        }
    }
}

@Composable
private fun BoardCanvas(
    match: IoMatch,
    round: IoRound,
    ground: IoGroundOutlines,
    land: Map<Int, IoOutline>,
    scene: IoScene,
    colors: IoColors,
    names: Map<Int, String>,
    ownSlot: Int?,
    serverNow: () -> Long,
) {
    val textMeasurer = rememberTextMeasurer(cacheSize = names.size + round.map.regions.size)
    val labelStyle = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
    val badgeStyle = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
    val gainStyle = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
    val extraIcons = IoExtra.entries.associateWith { rememberVectorPainter(it.icon) }
    Canvas(modifier = Modifier.fillMaxSize()) {
        scene.frame
        val view = BoardView(scene, size)
        drawGround(ground, view, colors)
        drawLand(land, view, colors)
        scene.effects.fills.forEach { drawFill(it, view, colors) }
        drawObstacles(ground, view, colors, seconds = (serverNow() % WATER_CYCLE_MILLIS) / 1000f)
        drawRegionBadges(match, round.map, view, colors, textMeasurer, badgeStyle)
        drawTrails(scene, view, colors)
        scene.effects.rockHit?.let { drawRockHit(it, view, colors) }
        drawPickups(match.pickups, round.map, view, extraIcons, colors)
        val zoneRadius = round.zoneRadiusAt(serverNow())
        zoneRadius?.let { drawZone(view.circle(round.map.center, round.map.center, it), colors, edgeWidth = 3.dp) }
        round.nextZoneRadiusAt(serverNow())?.let { drawNextZone(view.circle(round.map.center, round.map.center, it), colors.zone) }
        val poses = scene.snails.associateWith(scene::shownPose)
        poses.forEach { (snail, pose) -> drawSnail(pose, snail, view, colors) }
        drawPeaks(
            ground = ground,
            view = view,
            colors = colors,
            snails = poses.values.map { Offset(it.x.toFloat(), it.y.toFloat()) },
            playable = zoneRadius?.let { IoCircle(Offset(round.map.center.toFloat(), round.map.center.toFloat()), it.toFloat()) },
        )
        poses.forEach { (snail, pose) ->
            names[snail.slot]?.let { drawName(textMeasurer, it, labelStyle, pose, snail.slot, view, colors) }
        }
        scene.effects.bursts.forEach { drawBurst(it, view, colors) }
        val ownPose = scene.ownPose
        val gain = scene.effects.gain
        if (ownPose != null && ownSlot != null && gain != null) drawGain(gain, ownPose, ownSlot, view, colors, textMeasurer, gainStyle)
    }
}

/** From tile units to pixels, and which tiles are in view. The board is seen at an angle: its rows are closer together than its columns. */
internal class BoardView(scene: IoScene, private val size: Size) {
    val tile = (size.minDimension / scene.viewTiles).toFloat()
    val tileHeight = tile * BOARD_TILT
    private val left = scene.cameraX - size.width / 2 / tile
    private val top = scene.cameraY - size.height / 2 / tileHeight
    private val right = left + size.width / tile
    private val bottom = top + size.height / tileHeight

    /** In tile units, a little more than the screen: the walls of slabs reach out of their outline. */
    val visible = Rect(left.toFloat() - 1, top.toFloat() - 1, right.toFloat() + 1, bottom.toFloat() + 1)

    /** Snails are drawn a little bigger than their tile, only their middle counts for the rules. */
    val snailUnit = tile * SNAIL_SIZE

    /** Where a place of the board is on the screen, [height] tiles above the ground. */
    fun point(x: Double, y: Double, height: Float = 0f) =
        Offset(((x - left) * tile).toFloat(), ((y - top) * tileHeight).toFloat() - height * tile)

    /** What a circle on the ground looks like. */
    fun circle(x: Double, y: Double, radius: Double): Rect {
        val reach = Offset((radius * tile).toFloat(), (radius * tileHeight).toFloat())
        return Rect(point(x, y) - reach, point(x, y) + reach)
    }

    /** The direction something shows on the screen that drives with [angle] on the board. */
    fun screenAngle(angle: Double): Float = atan2(sin(angle) * BOARD_TILT, cos(angle)).toFloat()
}

/** Draws in tile units, so a path of the board stays the same one while the camera moves: much cheaper than a new one. */
internal inline fun DrawScope.inTiles(view: BoardView, crossinline draw: DrawScope.() -> Unit) = withTransform({
    val origin = view.point(0.0, 0.0)
    translate(origin.x, origin.y)
    scale(view.tile, view.tileHeight, pivot = Offset.Zero)
}) { draw() }

/** Small blocks that float over the ground. */
private fun DrawScope.drawPickups(
    pickups: List<IoPickup>,
    map: IoMap,
    view: BoardView,
    icons: Map<IoExtra, Painter>,
    colors: IoColors,
) {
    val side = view.tile * PICKUP_SIZE
    val corner = CornerRadius(side * 0.25f)
    val iconSize = side * ICON_SHARE
    pickups.forEach { pickup ->
        val x = pickup.tileIndex % map.size + 0.5
        val y = pickup.tileIndex / map.size + 0.5
        val topLeft = view.point(x, y, PICKUP_HEIGHT) - Offset(side / 2, side / 2)
        drawOval(colors.shadow, view.point(x, y) + Offset(-side * 0.45f, side * 0.35f), Size(side * 0.9f, side * 0.4f))
        drawRoundRect(colors.extraWall, topLeft + Offset(0f, side * 0.16f), Size(side, side), corner)
        drawRoundRect(colors.extra, topLeft, Size(side, side), corner)
        translate(topLeft.x + (side - iconSize) / 2, topLeft.y + (side - iconSize) / 2) {
            icons.getValue(pickup.extra).run { draw(Size(iconSize, iconSize), colorFilter = ColorFilter.tint(colors.onExtra)) }
        }
    }
}

/** Where the zone stops next, so there is time to move. */
internal fun DrawScope.drawNextZone(edge: Rect, color: Color) {
    val dash = 6.dp.toPx()
    drawOval(color, edge.topLeft, edge.size, style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash))))
}

/** Everything outside of the safe area filled, whoever drives in there is out; its [edge] as a line. */
internal fun DrawScope.drawZone(edge: Rect, colors: IoColors, edgeWidth: Dp) {
    val outside = Path().apply {
        fillType = PathFillType.EvenOdd
        addRect(Rect(Offset.Zero, size))
        addOval(edge)
    }
    drawPath(outside, colors.zone)
    drawOval(colors.zoneEdge, edge.topLeft, edge.size, style = Stroke(edgeWidth.toPx()))
}
