package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.ShortcutKind
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshBuilder
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.meshShape

private val Board = Color(0xFF6E3F1E)
private val Sign = Color(0xFFF2EFE6)
private val Arrow = Color(0xFFFFC21A)
private val Hole = Color(0xFF14110F)
private val WarningRed = Color(0xFFC4161C)
private val Pole = Color(0xFF8D949B)
private const val WIDTH = 3.4f
private const val HEIGHT = 2.2f
private const val STANDS_AT = 1.7f

/**
 * What waits there, and an arrow to its [side]. With a jump there is a ramp above it. To be read from +z.
 * Keywords: sign, shortcut, arrow, kind, jump, warning
 */
internal fun shortcutSign(kind: ShortcutKind, side: Int, hasJump: Boolean): MeshShape = meshShape {
    for (x in listOf(-1.2f, 1.2f)) tube(Point3(x, 0f, 0f), Point3(x, STANDS_AT + HEIGHT, 0f), 0.07f, 0.07f, Pole, sides = 8)
    box(Point3(0f, STANDS_AT, 0.08f), WIDTH, HEIGHT, 0.06f, Sign)
    box(Point3(0f, STANDS_AT + 0.08f, 0.11f), WIDTH - 0.16f, HEIGHT - 0.16f, 0.06f, Board)
    val middle = Point3(0f, STANDS_AT + HEIGHT / 2, 0.15f)
    val picture = middle + Point3(-side * 0.8f, 0f, 0f)
    when (kind) {
        ShortcutKind.WOOD, ShortcutKind.FOREST -> firs(picture)
        ShortcutKind.TUNNEL, ShortcutKind.DARK_TUNNEL -> tunnelMouth(picture)
        ShortcutKind.GRAVEL -> stones(picture)
        ShortcutKind.BRIDGE -> archedBridge(picture)
    }
    if (hasJump) jumpWarning(Point3(0f, STANDS_AT + HEIGHT + 0.1f, 0.1f))
    arrow(middle + Point3(side * 0.75f, 0f, 0f), side)
}

private fun MeshBuilder.firs(at: Point3) {
    for ((x, size) in listOf(-0.42f to 0.75f, 0.32f to 1f)) {
        val foot = at + Point3(x, -0.75f, 0f)
        box(foot, 0.12f * size, 0.3f, 0.02f, Sign)
        repeat(3) { tier ->
            val low = foot + Point3(0f, (0.28f + tier * 0.34f) * size, 0f)
            wedge(low, half = (0.45f - tier * 0.1f) * size, height = 0.52f * size, Sign)
        }
    }
}

/** A way with loose stones on it. */
private fun MeshBuilder.stones(at: Point3) {
    for (x in listOf(-0.6f, 0.6f)) stroke(at + Point3(x, -0.75f, 0f), at + Point3(x * 0.4f, 0.7f, 0f), thickness = 0.1f, Sign)
    for ((x, y, size) in listOf(Triple(-0.2f, -0.5f, 0.2f), Triple(0.2f, -0.2f, 0.17f), Triple(-0.12f, 0.15f, 0.14f), Triple(0.1f, 0.45f, 0.11f))) {
        box(at + Point3(x, y, 0f), size, size * 0.7f, 0.02f, Sign, topShare = 0.6f)
    }
}

/** Seen from the side, with nothing to hold on to. */
private fun MeshBuilder.archedBridge(at: Point3) {
    box(at + Point3(0f, 0.15f, 0f), 1.4f, 0.14f, 0.02f, Sign)
    for (x in listOf(-0.5f, 0f, 0.5f)) box(at + Point3(x, -0.7f, 0f), 0.12f, 0.86f, 0.02f, Sign)
}

/** A board of its own: a ramp and a gap behind it. */
private fun MeshBuilder.jumpWarning(foot: Point3) {
    box(foot, 2.2f, 0.95f, 0.06f, Arrow)
    val ground = foot + Point3(0f, 0.18f, 0.05f)
    quad(ground + Point3(-0.95f, 0f, 0f), ground + Point3(-0.15f, 0f, 0f), ground + Point3(-0.15f, 0.42f, 0f), ground + Point3(-0.95f, 0f, 0f), Hole)
    box(ground + Point3(0.68f, 0f, 0f), 0.55f, 0.14f, 0.01f, Hole)
    stroke(ground + Point3(-0.1f, 0.48f, 0f), ground + Point3(0.2f, 0.6f, 0f), thickness = 0.07f, Hole)
    stroke(ground + Point3(0.2f, 0.6f, 0f), ground + Point3(0.5f, 0.35f, 0f), thickness = 0.07f, Hole)
}

private fun MeshBuilder.tunnelMouth(at: Point3) {
    for ((grow, color, lift) in listOf(Triple(0.2f, Sign, 0f), Triple(0f, Hole, 0.02f))) {
        val half = 0.5f + grow
        val foot = at + Point3(0f, -0.75f, lift)
        val arch = listOf(-1f to 0f, 1f to 0f, 1f to 0.75f, 0.75f to 1.15f, 0f to 1.35f, -0.75f to 1.15f, -1f to 0.75f).map { (x, y) -> foot + Point3(x * half, y + if (y > 0f) grow * 0.8f else 0f, 0f) }
        for (index in 1 until arch.lastIndex) quad(arch[0], arch[index], arch[index + 1], arch[0], color)
    }
}

private fun MeshBuilder.wedge(foot: Point3, half: Float, height: Float, color: Color) {
    val top = foot + Point3(0f, height, 0f)
    quad(foot + Point3(-half, 0f, 0f), foot + Point3(half, 0f, 0f), top, top, color)
}

/** Up and to the [side]. */
private fun MeshBuilder.arrow(at: Point3, side: Int) {
    val foot = at + Point3(-side * 0.35f, -0.7f, 0f)
    val tip = at + Point3(side * 0.45f, 0.65f, 0f)
    stroke(foot, tip, thickness = 0.2f, Arrow)
    stroke(tip, tip + Point3(-side * 0.75f, -0.02f, 0f), thickness = 0.2f, Arrow)
    stroke(tip, tip + Point3(-side * 0.02f, -0.75f, 0f), thickness = 0.2f, Arrow)
}

/** Stands on the rail outside of a tight bend to the [side]. */
internal fun bendSign(side: Int): MeshShape = meshShape {
    box(Point3(0f, 0f, 0f), 0.1f, 0.9f, 0.06f, Pole)
    box(Point3(0f, 0.8f, 0.06f), 1.5f, 1f, 0.05f, WarningRed)
    for (x in listOf(-0.35f, 0.35f)) {
        val tip = Point3(x + side * 0.22f, 1.3f, 0.1f)
        for (up in listOf(-1f, 1f)) stroke(tip, tip + Point3(-side * 0.38f, up * 0.4f, 0f), thickness = 0.2f, Sign)
    }
}
