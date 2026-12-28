package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerItem
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshBuilder
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.PICTURE_RADIUS
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.meshShape
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

// A snail on a skateboard, seen from behind; it looks towards -z. Every part is shaped around the point it turns around

/** Where the snail stands on its board. */
internal const val BOARD_TOP = 0.25f
internal const val WHEEL_RADIUS = 0.1f

/** From the middle of the board to each axle. */
internal const val AXLE_AT = 0.55f

/** On the foot of the snail. */
internal val ShellPlace = Point3(0f, 0.61f, 0.05f)
internal val HeadPlace = Point3(0f, 0.11f, -0.6f)

/** On the head. */
internal val FeelersPlace = Point3(0f, 0.79f, -0.32f)

/** On the shell: the disc with the profile picture. */
internal val PicturePlace = Point3(0f, 0.03f, 0.47f)
internal const val PICTURE_PITCH = -0.3f

internal val ShellHalf = Point3(0.44f, 0.52f, 0.5f)
private const val SWIRL_STEPS = 26
private const val SWIRL_TURNS = 2.1f
private const val BLADES = 3

/** Of the frame around the profile picture. It stands out a bit, so the picture looks set into the shell. */
private const val FRAME_INSIDE = PICTURE_RADIUS * 0.87f
private const val FRAME_OUTSIDE = PICTURE_RADIUS * 1.12f
private const val FRAME_FRONT = 0.1f
private const val FRAME_BACK = -0.06f
private const val FRAME_SIDES = 32

/**
 * Round, stands at the same place as the picture.
 * Keywords: frame, picture, profile, badge, ring, shell
 */
internal fun pictureFrameShape(): MeshShape = meshShape {
    fun at(side: Int, radius: Float, z: Float): Point3 {
        val angle = side * 2 * PI.toFloat() / FRAME_SIDES
        return Point3(radius * cos(angle), radius * sin(angle), z)
    }
    repeat(FRAME_SIDES) { side ->
        val next = side + 1
        quad(at(side, FRAME_INSIDE, FRAME_FRONT), at(side, FRAME_OUTSIDE, FRAME_FRONT), at(next, FRAME_OUTSIDE, FRAME_FRONT), at(next, FRAME_INSIDE, FRAME_FRONT), WorldColors.pictureFrame, glow = 0.1f)
        quad(at(side, FRAME_OUTSIDE, FRAME_BACK), at(next, FRAME_OUTSIDE, FRAME_BACK), at(next, FRAME_OUTSIDE, FRAME_FRONT), at(side, FRAME_OUTSIDE, FRAME_FRONT), WorldColors.pictureFrame)
    }
}

internal fun boardShape(): MeshShape = meshShape {
    val thickness = BOARD_TOP - 0.18f
    box(Point3(0f, 0.18f, 0f), 0.62f, thickness, 1.4f, WorldColors.board, topColor = WorldColors.boardGrip)
    for (end in listOf(-1f, 1f)) kick(end, thickness)
    for (z in listOf(-AXLE_AT, AXLE_AT)) box(Point3(0f, 0.1f, z), 0.4f, 0.08f, 0.12f, WorldColors.boardGrip)
}

/** The end of the board that is bent up. */
private fun MeshBuilder.kick(end: Float, thickness: Float) {
    fun at(x: Float, y: Float, z: Float) = Point3(x * end, y, z * end)
    val bottom = 0.18f
    val top = bottom + thickness
    quad(at(-0.22f, top + 0.12f, 1f), at(0.22f, top + 0.12f, 1f), at(0.31f, top, 0.7f), at(-0.31f, top, 0.7f), WorldColors.boardGrip)
    quad(at(0.31f, bottom, 0.7f), at(0.22f, bottom + 0.12f, 1f), at(-0.22f, bottom + 0.12f, 1f), at(-0.31f, bottom, 0.7f), WorldColors.board)
    quad(at(0.22f, bottom + 0.12f, 1f), at(0.22f, top + 0.12f, 1f), at(-0.22f, top + 0.12f, 1f), at(-0.22f, bottom + 0.12f, 1f), WorldColors.board)
    quad(at(0.31f, top, 0.7f), at(0.22f, top + 0.12f, 1f), at(0.22f, bottom + 0.12f, 1f), at(0.31f, bottom, 0.7f), WorldColors.board)
    quad(at(-0.22f, bottom + 0.12f, 1f), at(-0.22f, top + 0.12f, 1f), at(-0.31f, top, 0.7f), at(-0.31f, bottom, 0.7f), WorldColors.board)
}

/** Two wheels with a light spot, so one sees them turn. */
internal fun axleShape(): MeshShape = meshShape {
    for (x in listOf(-0.27f, 0.27f)) {
        tube(Point3(x - 0.06f, 0f, 0f), Point3(x + 0.06f, 0f, 0f), WHEEL_RADIUS, WHEEL_RADIUS, WorldColors.wheel, sides = 12)
        box(Point3(x, WHEEL_RADIUS * 0.7f, 0f), 0.13f, WHEEL_RADIUS * 0.4f, 0.05f, WorldColors.barWhite)
    }
}

internal fun footShape(): MeshShape = meshShape {
    ellipsoid(Point3(0f, 0.11f, -0.1f), Point3(0.27f, 0.15f, 0.8f), WorldColors.snailSkin)
}

internal fun headShape(): MeshShape = meshShape {
    val skin = WorldColors.snailSkin
    tube(Point3(0f, -0.02f, -0.06f), Point3(0f, 0.64f, -0.28f), 0.19f, 0.15f, skin)
    ellipsoid(Point3(0f, 0.69f, -0.3f), Point3(0.21f, 0.2f, 0.22f), skin)
}

internal fun feelersShape(): MeshShape = meshShape {
    for (side in listOf(-1f, 1f)) {
        val tip = Point3(side * 0.19f, 0.45f, -0.03f)
        tube(Point3(side * 0.1f, 0f, 0f), tip, 0.035f, 0.03f, WorldColors.snailSkin, sides = 6)
        ellipsoid(tip, Point3(0.09f, 0.09f, 0.09f), WorldColors.eye)
        ellipsoid(tip + Point3(0f, 0f, -0.06f), Point3(0.05f, 0.05f, 0.05f), WorldColors.pupil)
    }
}

internal fun shellShape(color: Color): MeshShape = meshShape {
    ellipsoid(Point3.Zero, ShellHalf, color, rings = 16, sides = 24)
    for (side in listOf(-1f, 1f)) swirl(side, color.darker())
}

/** Runs around on one side of the shell, up to its edge. */
private fun MeshBuilder.swirl(side: Float, color: Color) {
    fun onShell(step: Int): Point3 {
        val share = step.toFloat() / SWIRL_STEPS
        val angle = share * SWIRL_TURNS * 2 * PI.toFloat()
        val out = 0.1f + 0.78f * share
        return Point3(side * ShellHalf.x * sqrt(1f - out * out), ShellHalf.y * out * sin(angle), ShellHalf.z * out * cos(angle))
    }
    repeat(SWIRL_STEPS) { step -> tube(onShell(step), onShell(step + 1), 0.032f, 0.032f, color, sides = 5) }
}

private fun Color.darker() = Color(red * 0.62f, green * 0.62f, blue * 0.62f)

/** Turns around its mast. Stands on zero. */
internal fun propellerShape(): MeshShape = meshShape { propeller() }

internal fun MeshBuilder.propeller() {
    tube(Point3.Zero, Point3(0f, 0.34f, 0f), 0.045f, 0.035f, WorldColors.steel, sides = 8)
    ellipsoid(Point3(0f, 0.36f, 0f), Point3(0.1f, 0.08f, 0.1f), WorldColors.barWhite, rings = 6, sides = 10)
    repeat(BLADES) { number -> standing(Point3(0f, 0.33f, 0f), turn = number * 2 * PI.toFloat() / BLADES) { blade() } }
}

/** Along x, leaning a bit into its way. */
private fun MeshBuilder.blade() {
    val color = RunnerItem.PROPELLER.color
    val inner = listOf(Point3(0.07f, 0.02f, 0.06f), Point3(0.07f, -0.02f, -0.06f))
    val outer = listOf(Point3(0.82f, 0.04f, 0.13f), Point3(0.82f, -0.04f, -0.13f))
    quad(inner[0], outer[0], outer[1], inner[1], color, glow = 0.15f)
    quad(inner[1], outer[1], outer[0], inner[0], color, glow = 0.15f)
}

/** Flies away from a crash. */
internal fun starShape(): MeshShape = meshShape {
    fun corner(index: Int): Point3 {
        val angle = index * PI.toFloat() / 5 + PI.toFloat() / 2
        val radius = if (index % 2 == 0) 0.2f else 0.085f
        return Point3(radius * cos(angle), radius * sin(angle), 0f)
    }
    for (front in listOf(0.035f, -0.035f)) repeat(10) { index ->
        val middle = Point3(0f, 0f, front)
        val here = corner(index)
        val next = corner(index + 1)
        if (front > 0) quad(middle, here, next, next, WorldColors.star, glow = 0.6f) else quad(middle, next, here, here, WorldColors.star, glow = 0.6f)
    }
}
