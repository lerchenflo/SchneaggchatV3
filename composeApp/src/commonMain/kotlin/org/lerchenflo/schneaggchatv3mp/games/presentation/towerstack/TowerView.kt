package org.lerchenflo.schneaggchatv3mp.games.presentation.towerstack

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import org.lerchenflo.schneaggchatv3mp.games.domain.towerstack.BlockArea
import org.lerchenflo.schneaggchatv3mp.games.domain.towerstack.SlideAxis
import org.lerchenflo.schneaggchatv3mp.games.domain.towerstack.TOWER_FIELD_SIZE

// The tower seen from a corner, for the game alone and online. Everything in units of the field.

internal const val TOWER_BLOCK_HEIGHT = 22f

/** What the picture has to have room for: a bar at the end of its way, on either axis. */
private const val VIEW_WIDTH = 345f
private const val VIEW_HEIGHT = 360f

/** Between the ground and the lower edge of the picture, at least and of its height. */
private const val GROUND_SPACE = 95f
private const val GROUND_SHARE = 0.28f

/** The tower grows up to here from the top, then the picture moves with it. */
private const val TOP_SPACE = 175f

/** How far one step along an axis goes to the side and down in the picture. */
private const val SIDE = 0.866f
private const val DOWN = 0.46f

/** The light comes from above and the right. */
private const val RIGHT_FACE_SHADE = 0.2f
private const val LEFT_FACE_SHADE = 0.42f
private const val TOP_FACE_LIGHT = 0.16f
private const val EDGE_LIGHT = 0.45f
private const val EDGE_WIDTH = 1.1f

private const val SHADOW_ALPHA = 0.28f
private const val SHADOW_REACH = 14f
private const val PLATE_MARGIN = 26f
private const val PLATE_HEIGHT = 10f

private const val SNAIL_SIZE = 44f

/** Brighter than the bar below it, which has the same color. */
private const val SNAIL_LIGHT = 0.6f

private const val GRAVITY = 620f

/** How far falling blocks fly to the side in a second, the upper ones of a tower further. */
private const val FALL_SPREAD = 26f
private const val CUT_SPREAD = 45f
private const val FALL_SPIN_DEGREES = 40f

/** [origin]: where the middle of the field's ground is in the picture. [scale]: pixels of one unit. */
internal class TowerView(val scale: Float, private val origin: Offset) {
    fun point(x: Float, up: Float, z: Float): Offset {
        val fromMiddleX = x - TOWER_FIELD_SIZE / 2
        val fromMiddleZ = z - TOWER_FIELD_SIZE / 2
        return origin + Offset((fromMiddleX - fromMiddleZ) * SIDE, (fromMiddleX + fromMiddleZ) * DOWN - up) * scale
    }
}

/** The lower side of a block, the ground is level 0. */
internal fun heightOf(level: Int): Float = level * TOWER_BLOCK_HEIGHT

/** [climbed]: how high the tower is, animated, so the picture follows it. */
internal fun DrawScope.towerView(climbed: Float): TowerView {
    val scale = minOf(size.width / VIEW_WIDTH, size.height / VIEW_HEIGHT)
    val groundY = maxOf(size.height / scale - maxOf(GROUND_SPACE, size.height / scale * GROUND_SHARE), TOP_SPACE + climbed)
    return TowerView(scale, Offset(size.width / 2, groundY * scale))
}

/** What the tower stands on. */
internal fun DrawScope.drawTowerPlate(view: TowerView, color: Color) {
    val ground = BlockArea.GROUND
    val plate = BlockArea(ground.x - PLATE_MARGIN, ground.z - PLATE_MARGIN, ground.width + 2 * PLATE_MARGIN, ground.depth + 2 * PLATE_MARGIN)
    drawBox(view, plate, bottom = -PLATE_HEIGHT, height = PLATE_HEIGHT, color = color)
    val shadow = BlockArea(ground.x, ground.z, ground.width + SHADOW_REACH, ground.depth + SHADOW_REACH)
    drawPath(quad(view, shadow, up = 0f), Color.Black.copy(alpha = SHADOW_ALPHA))
}

internal fun DrawScope.drawTowerBlock(view: TowerView, area: BlockArea, level: Int, color: Color) =
    drawBox(view, area, bottom = heightOf(level), height = TOWER_BLOCK_HEIGHT, color = color)

/** Of a tower that was knocked over. [seconds] since then, 0: at its place. */
internal fun DrawScope.drawTumblingBlock(view: TowerView, area: BlockArea, level: Int, color: Color, seconds: Float) {
    val side = if (level % 4 < 2) 1 else -1
    val spread = side * FALL_SPREAD * seconds * (1 + level % 5)
    val axis = SlideAxis.atHeight(level)
    drawFalling(view, area.with(axis, area.startOn(axis) + spread), level, color, seconds, spin = side * (1f + level % 3) / 2)
}

/** What hung over [placed] when it was cut off, [seconds] ago. */
internal fun DrawScope.drawCutPiece(view: TowerView, piece: BlockArea, placed: BlockArea, axis: SlideAxis, level: Int, color: Color, seconds: Float) {
    val side = if (isBehind(piece, placed, axis)) -1 else 1
    drawFalling(view, piece.with(axis, piece.startOn(axis) + side * CUT_SPREAD * seconds), level, color, seconds, spin = side.toFloat())
}

/** Pieces on this side have to be drawn before the tower. */
internal fun isBehind(piece: BlockArea, placed: BlockArea, axis: SlideAxis): Boolean = piece.startOn(axis) < placed.startOn(axis)

private fun DrawScope.drawFalling(view: TowerView, area: BlockArea, level: Int, color: Color, seconds: Float, spin: Float) {
    val bottom = heightOf(level) - GRAVITY * seconds * seconds / 2
    val pivot = view.point(area.centerX, bottom + TOWER_BLOCK_HEIGHT / 2, area.centerZ)
    rotate(degrees = FALL_SPIN_DEGREES * spin * seconds, pivot = pivot) { drawBox(view, area, bottom, TOWER_BLOCK_HEIGHT, color) }
}

/** On top of a bar of [level], looking where the bar goes: [isHeadingBack] to the start of its [axis]. */
internal fun DrawScope.drawRidingSnail(
    view: TowerView,
    image: ImageBitmap,
    area: BlockArea,
    level: Int,
    axis: SlideAxis,
    isHeadingBack: Boolean,
    color: Color,
    outline: Color,
    /** Of a jump: how far it has gone from there, and the tilt of the nose. */
    along: Float = 0f,
    up: Float = 0f,
    tiltDeg: Float = 0f,
) {
    val foot = view.point(
        x = area.centerX + if (axis == SlideAxis.X) along else 0f,
        up = heightOf(level + 1) + up,
        z = area.centerZ + if (axis == SlideAxis.Z) along else 0f,
    )
    drawSnail(
        image = image,
        centerX = foot.x,
        footY = foot.y,
        size = SNAIL_SIZE * view.scale,
        facingLeft = (axis == SlideAxis.X) == isHeadingBack,
        tiltDeg = tiltDeg,
        color = lerp(color, Color.White, SNAIL_LIGHT).copy(alpha = color.alpha),
        outline = outline,
    )
}

/** The three sides one can see. */
private fun DrawScope.drawBox(view: TowerView, area: BlockArea, bottom: Float, height: Float, color: Color) {
    val top = bottom + height
    val right = area.endOn(SlideAxis.X)
    val front = area.endOn(SlideAxis.Z)
    if (view.point(area.x, top, area.z).y > size.height || view.point(right, bottom, front).y < 0) return
    val nearTop = view.point(right, top, front)
    val nearBottom = view.point(right, bottom, front)
    val rightTop = view.point(right, top, area.z)
    val leftTop = view.point(area.x, top, front)
    drawPath(polygon(listOf(nearTop, rightTop, view.point(right, bottom, area.z), nearBottom)), lerp(color, Color.Black, RIGHT_FACE_SHADE))
    drawPath(polygon(listOf(nearTop, leftTop, view.point(area.x, bottom, front), nearBottom)), lerp(color, Color.Black, LEFT_FACE_SHADE))
    drawPath(quad(view, area, top), lerp(color, Color.White, TOP_FACE_LIGHT))
    val edge = lerp(color, Color.White, EDGE_LIGHT)
    drawLine(edge, leftTop, nearTop, EDGE_WIDTH * view.scale, StrokeCap.Round)
    drawLine(edge, nearTop, rightTop, EDGE_WIDTH * view.scale, StrokeCap.Round)
}

private fun quad(view: TowerView, area: BlockArea, up: Float): Path {
    val right = area.endOn(SlideAxis.X)
    val front = area.endOn(SlideAxis.Z)
    return polygon(listOf(view.point(area.x, up, area.z), view.point(right, up, area.z), view.point(right, up, front), view.point(area.x, up, front)))
}

private fun polygon(corners: List<Offset>) = Path().apply {
    moveTo(corners.first().x, corners.first().y)
    corners.drop(1).forEach { lineTo(it.x, it.y) }
    close()
}
