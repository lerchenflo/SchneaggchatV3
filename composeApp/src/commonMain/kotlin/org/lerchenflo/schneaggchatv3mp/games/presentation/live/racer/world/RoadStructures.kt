package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Finish
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshBuilder
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import kotlin.math.PI

private val Concrete = Color(0xFF9C9A93)
private val DarkConcrete = Color(0xFF7C7A74)
private val Metal = Color(0xFF8D949B)
private val Bank = Color(0xFF66764F)
private val SignBlue = Color(0xFF1C4E9C)
private val SignWhite = Color(0xFFEDEFF0)
private const val BRIDGE_REACH = 46f
private const val BRIDGE_CLEARANCE = 6.2f
private const val GANTRY_CLEARANCE = 6f
private const val POLE_BESIDE = 1.2f

/** On one board, more would not fit. */
private const val LANES_PER_BOARD = 2

/** Another road leads over this one. */
internal fun MeshBuilder.bridge(z: Float, lanes: Int) {
    val pillarAt = pavedHalf(lanes) + 2.4f
    box(Point3(0f, BRIDGE_CLEARANCE, z), BRIDGE_REACH * 2, 1.1f, 9f, Concrete)
    for (end in listOf(-1f, 1f)) {
        val edge = z + end * 4.6f
        box(Point3(0f, BRIDGE_CLEARANCE - 0.15f, edge), BRIDGE_REACH * 2, 1.5f, 0.35f, DarkConcrete)
        for (height in listOf(1.75f, 2.2f)) box(Point3(0f, BRIDGE_CLEARANCE + height, edge), BRIDGE_REACH * 2, 0.07f, 0.07f, Metal, glow = Finish.CHROME.mark)
        for (post in -15..15) box(Point3(post * 3f, BRIDGE_CLEARANCE + 1.3f, edge), 0.07f, 0.95f, 0.07f, Metal)
    }
    for (side in listOf(-1f, 1f)) {
        for (end in listOf(-1f, 1f)) tube(Point3(side * pillarAt, -0.5f, z + end * 2.6f), Point3(side * pillarAt, BRIDGE_CLEARANCE, z + end * 2.6f), 0.55f, 0.55f, Concrete, sides = 14)
        // The bank that carries its end
        val bank = Point3(side * (BRIDGE_REACH - 4f), -2f, z)
        box(bank, 34f, BRIDGE_CLEARANCE + 2f, 26f, Bank, topShare = 0.45f, glow = Finish.GRASS.mark)
    }
}

/** Everybody drives to Italy, in both directions. */
private const val WAY = "EXIT"
private const val GOAL = "BRENNER"

/** Blue boards over the lanes, for both directions. */
internal fun MeshBuilder.signGantry(z: Float, lanes: Int) {
    val poleAt = pavedHalf(lanes) + POLE_BESIDE
    for (x in listOf(-poleAt, poleAt)) tube(Point3(x, 0f, z), Point3(x, GANTRY_CLEARANCE + 2.6f, z), 0.14f, 0.12f, Metal, sides = 10)
    for (height in listOf(GANTRY_CLEARANCE + 0.5f, GANTRY_CLEARANCE + 2.1f)) box(Point3(0f, height, z), 2 * poleAt, 0.14f, 0.14f, Metal)
    for (turn in listOf(0f, PI.toFloat())) standing(Point3(0f, GANTRY_CLEARANCE, z), turn = turn) { boards(lanes) }
}

/** Over the lanes to the right, for somebody who comes from +z. */
private fun MeshBuilder.boards(lanes: Int) {
    var from = 0
    for (carried in (0 until lanes).chunked(LANES_PER_BOARD)) {
        val middle = (from + carried.size / 2f) * LANE
        board(Point3(middle, 0f, 0.2f), width = if (carried.size == 1) 3.2f else 6f, height = 2.9f, arrows = carried.size)
        from += carried.size
    }
}

private fun MeshBuilder.board(at: Point3, width: Float, height: Float, arrows: Int) {
    box(at, width, height, 0.1f, SignWhite)
    box(at + Point3(0f, 0.08f, 0.03f), width - 0.16f, height - 0.16f, 0.1f, SignBlue)
    val room = width - 0.5f
    signText(WAY, at + Point3(0f, height * 0.77f, 0.1f), room, height = 0.42f, SignWhite)
    signText(GOAL, at + Point3(0f, height * 0.41f, 0.1f), room, height = 0.8f, SignWhite)
    repeat(arrows) { number -> arrowDown(at + Point3((number + 0.5f - arrows / 2f) * LANE, 0.25f, 0.1f)) }
}

private fun MeshBuilder.arrowDown(tip: Point3) {
    box(tip + Point3(0f, 0.3f, 0f), 0.13f, 0.5f, 0.02f, SignWhite)
    quad(tip, tip + Point3(0.3f, 0.36f, 0.01f), tip + Point3(-0.3f, 0.36f, 0.01f), tip, SignWhite)
}
