package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Finish
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshBuilder
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.shareBetween
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

internal val Meadow = Color(0xFF667650)
internal val HighMeadow = Color(0xFF868A5E)
internal val WoodFloor = Color(0xFF33432C)
internal val Rock = Color(0xFF8B8880)

/** Meters from the edge of the road. */
internal val LandRows = listOf(1.5f, 5f, 12f, 22f, 36f, 54f, 70f, 86f, 102f, 118f, 134f, 150f, 164f, 178f)
private const val PLAIN_COLUMNS = 13
private const val COLUMNS = 25

private const val WOODS_PER_SIDE = 5
private const val TREES_PER_WOOD = 16
private const val SIMPLE_TREES_FROM = 60f

/** Meadows that rise to hills with woods on them, rock at the top. */
internal fun MeshBuilder.land(side: Float, random: Random) {
    val woods = List(WOODS_PER_SIDE) { Wood(outwards = random.between(62f, 160f), z = -random.between(Wood.LENGTH, PIECE_LENGTH - Wood.LENGTH)) }
    skin(COLUMNS, LandRows.size, glow = Finish.GRASS.mark, color = { groundAt(it, woods) }) { column, row ->
        val along = PIECE_LENGTH * column / (COLUMNS - 1f)
        onLand(side, LandRows[row], if (side > 0) along - PIECE_LENGTH else -along)
    }
    woods.forEach { wood -> repeat(TREES_PER_WOOD) { standing(wood.anyPlace(side, random)) { farSpruce(random, random.between(8f, 15f)) } } }
}

/**
 * The same hills without anything on them.
 * Keywords: land, hills, plain, simple, ground
 */
internal fun MeshBuilder.plainLand(side: Float) = skin(PLAIN_COLUMNS, LandRows.size, glow = Finish.GRASS.mark, color = { groundAt(it, woods = emptyList()) }) { column, row ->
    val along = PIECE_LENGTH * column / (PLAIN_COLUMNS - 1f)
    onLand(side, LandRows[row], if (side > 0) along - PIECE_LENGTH else -along)
}

/** Not too close to the ends of a piece, there all of them have to look the same. */
private class Wood(private val outwards: Float, private val z: Float) {
    /** 1 in the middle, 0 outside. */
    fun shareAt(point: Point3): Float = 1f - hypot((abs(point.x) - PAVED_HALF - outwards) / WIDTH, (point.z - z) / LENGTH).coerceAtMost(1f)

    fun anyPlace(side: Float, random: Random) = onLand(side, outwards + random.between(-0.8f, 0.8f) * WIDTH, z + random.between(-0.8f, 0.8f) * LENGTH)

    companion object {
        const val WIDTH = 15f
        const val LENGTH = 24f
    }
}

private fun groundAt(point: Point3, woods: List<Wood>): Color {
    val grass = lerp(Meadow, HighMeadow, shareBetween(point.y, 8f, 30f))
    val ground = lerp(grass, Rock, shareBetween(point.y, 34f, 50f))
    return lerp(ground, WoodFloor, woods.maxOfOrNull { it.shareAt(point) } ?: 0f)
}

/** The same at both ends of a piece. */
internal fun landHeight(side: Float, outwards: Float, z: Float): Float {
    val around = z / PIECE_LENGTH * 2 * PI.toFloat()
    val rise = ((outwards - 5f) / 90f).coerceIn(0f, 1.6f)
    val waves = 1f + 0.45f * sin(around + side) + 0.25f * sin(around * 2 + outwards * 0.05f)
    val ditch = 0.05f + 0.35f * (1f - abs(outwards - 5f) / 5f).coerceAtLeast(0f)
    val crags = shareBetween(outwards, 90f, 150f) * (5f * sin(around * 3 + outwards * 0.11f) + 2.5f * sin(around * 5 - outwards * 0.23f))
    return rise * rise * 15f * waves + crags - ditch
}

/** Single trees near the road, more of them further away. */
internal fun MeshBuilder.trees(side: Float, random: Random, near: Int, wood: Int) {
    // Every second one so close that its shadow falls onto the road
    repeat(near) { number -> plant(side, if (number % 2 == 0) random.between(3f, 6f) else random.between(6f, 16f), random, isNear = true) }
    repeat(wood) { plant(side, 26f + 90f * random.nextFloat() * random.nextFloat(), random, isNear = false) }
}

private fun MeshBuilder.plant(side: Float, outwards: Float, random: Random, isNear: Boolean) {
    val z = -random.between(1f, PIECE_LENGTH - 1f)
    standing(onLand(side, outwards, z), turn = random.between(0f, 6f)) {
        when {
            outwards > SIMPLE_TREES_FROM -> farSpruce(random, random.between(8f, 15f))
            random.nextFloat() < (if (isNear) 0.35f else 0.72f) -> spruce(random, random.between(8f, 17f))
            else -> leafTree(random, random.between(6f, 11f), isNear)
        }
    }
}

/** [outwards]: meters from the edge of the road. */
internal fun onLand(side: Float, outwards: Float, z: Float) = Point3(side * (PAVED_HALF + outwards), landHeight(side, outwards, z), z)
