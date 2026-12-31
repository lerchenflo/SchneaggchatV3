package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.scenery

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.GROUND_LENGTH
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.TRACK_HALF
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.BothSides
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.LightColor
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshBuilder
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageMood
import kotlin.math.cos
import kotlin.math.sin

/** Lamps fly past in the dark. The haze is bright: far ahead there is always the light of the exit. */
internal val Tunnel = SceneLook(
    mood = StageMood(
        sun = LightColor(Color(0xFFFFE9C8), 1.7f),
        ambient = LightColor(Color(0xFFFFEBD0), 1f),
        ground = LightColor(Color(0xFFB8A794), 0.7f),
        zenith = LightColor(Color(0xFFFFF0CF)),
        horizon = LightColor(Color(0xFFFFF0CF)),
        mountains = LightColor(Color(0xFFFFF0CF)),
        mountainHeight = 0f,
        clouds = 0f,
        hazeStart = 70f,
        hazeDensity = 0.013f,
    ),
    ground = GroundColors(
        surface = Concrete,
        land = Color(0xFF6E6C6C),
        darkLand = Color(0xFF666464),
        road = Color(0xFF7C7F86),
        darkRoad = Color(0xFF6C6F77),
        joint = Color(0xFF484B52),
        line = Color(0xFFFFE08A),
        lineGlow = 0.35f,
        curb = Color(0xFFFFD25A),
        darkCurb = Color(0xFF3E4046),
        stone = Color(0xFF7A7068),
        tuft = null,
    ),
    hills = null,
    scenery = { tunnel() },
    gate = { tunnelMouth() },
)

internal const val TUNNEL_HALF = TRACK_HALF + 2.4f
private const val WALL_HEIGHT = 4.5f
private const val VAULT_HEIGHT = 7.5f
private const val VAULT_STEPS = 10
private const val RIB_DISTANCE = 12f
private const val LAMP_DISTANCE = 6f

private val Stone = Color(0xFF8B8788)
private val DarkStone = Color(0xFF7D797B)
private val Rib = Color(0xFFB9B1A8)
private val Cable = Color(0xFF3A3632)
private val Lamp = Color(0xFFFFD27A)
private val Arrow = Color(0xFF6BE3A0)
private val Rock = listOf(Color(0xFF9A8F84), Color(0xFF8B8076), Color(0xFFA79C90), Color(0xFF7F756B))
private val Grass = Color(0xFF6DB437)

/** From the right foot over the top to the left foot. */
private fun arch(half: Float, height: Float): List<Point3> = buildList {
    add(Point3(half, 0f, 0f))
    for (step in 0..VAULT_STEPS) {
        val angle = HALF_TURN * step / VAULT_STEPS
        add(Point3(cos(angle) * half, WALL_HEIGHT + sin(angle) * (height - WALL_HEIGHT), 0f))
    }
    add(Point3(-half, 0f, 0f))
}

private fun MeshBuilder.tunnel() {
    val inside = arch(TUNNEL_HALF, WALL_HEIGHT + VAULT_HEIGHT)
    val rings = (GROUND_LENGTH / LAMP_DISTANCE).toInt()
    repeat(rings) { ring ->
        val near = Point3(0f, 0f, -ring * LAMP_DISTANCE)
        val far = Point3(0f, 0f, -(ring + 1) * LAMP_DISTANCE)
        inside.zipWithNext().forEachIndexed { stone, (from, to) ->
            quad(from + near, to + near, to + far, from + far, if ((stone + ring) % 2 == 0) Stone else DarkStone)
        }
    }
    repeat((GROUND_LENGTH / RIB_DISTANCE).toInt()) { rib(-it * RIB_DISTANCE) }
    for (side in BothSides) {
        repeat(rings) { lamp ->
            val at = Point3(side * (TUNNEL_HALF - 0.25f), 3.9f, -(lamp + 0.5f) * LAMP_DISTANCE)
            box(at, 0.22f, 0.45f, 1.5f, Cable)
            box(at + Point3(-side * 0.1f, 0.08f, 0f), 0.16f, 0.28f, 1.3f, Lamp, glow = 1f)
        }
        for (height in listOf(2.3f, 2.6f)) alongRoad(side * (TUNNEL_HALF - 0.08f), height, width = 0.1f, height = 0.1f, Cable)
        repeat(3) { sign -> wayOut(Point3(side * (TUNNEL_HALF - 0.1f), 1.3f, -10f - sign * 20f)) }
    }
}

private fun MeshBuilder.rib(z: Float) {
    val outer = arch(TUNNEL_HALF, WALL_HEIGHT + VAULT_HEIGHT)
    val inner = arch(TUNNEL_HALF - 0.4f, WALL_HEIGHT + VAULT_HEIGHT - 0.4f)
    val near = Point3(0f, 0f, z)
    val far = Point3(0f, 0f, z - 0.8f)
    for (step in 0 until outer.lastIndex) {
        quad(outer[step] + near, outer[step + 1] + near, inner[step + 1] + near, inner[step] + near, Rib)
        quad(inner[step] + near, inner[step + 1] + near, inner[step + 1] + far, inner[step] + far, Rib)
    }
}

/** A lit sign that points ahead. */
private fun MeshBuilder.wayOut(at: Point3) {
    box(at, 0.08f, 0.5f, 1f, Cable)
    box(at + Point3(0f, 0.14f, 0.1f), 0.14f, 0.2f, 0.5f, Arrow, glow = 0.7f)
}

/** A steep rock with the way in. */
private fun MeshBuilder.tunnelMouth() {
    val hole = arch(TUNNEL_HALF, WALL_HEIGHT + VAULT_HEIGHT)
    val portal = arch(TUNNEL_HALF + 1.3f, WALL_HEIGHT + VAULT_HEIGHT + 1.3f)
    val front = Point3(0f, 0f, 0.6f)
    for (step in 0 until hole.lastIndex) {
        val color = if (step % 2 == 0) Rib else Color(0xFFC2B5A4)
        quad(portal[step] + front, portal[step + 1] + front, hole[step + 1] + front, hole[step] + front, color)
        quad(portal[step], portal[step + 1], portal[step + 1] + front, portal[step] + front, color)
        quad(hole[step] + front, hole[step + 1] + front, hole[step + 1], hole[step], color)
    }
    rockAround(portal)
}

private fun MeshBuilder.rockAround(portal: List<Point3>) {
    val middle = Point3(0f, WALL_HEIGHT, 0f)
    val rings = listOf(1f, 1.5f, 2.3f, 3.6f, 6f)
    fun onRock(step: Int, ring: Int): Point3 {
        val out = middle + (portal[step] - middle) * rings[ring]
        val rough = if (ring == 0) 0f else sin(step * 2.3f + ring * 4.1f)
        return Point3(out.x, out.y.coerceIn(if (step == 0 || step == portal.lastIndex) 0f else -9f, 26f) * (1f + rough * 0.08f), -ring * 2.6f + rough * 1.2f)
    }
    for (step in 0 until portal.lastIndex) for (ring in 0 until rings.lastIndex) {
        val a = onRock(step, ring + 1)
        val b = onRock(step + 1, ring + 1)
        val color = if (ring == rings.lastIndex - 1) Grass else Rock[(step * 3 + ring) % Rock.size]
        quad(a, b, onRock(step + 1, ring), onRock(step, ring), color)
    }
}
