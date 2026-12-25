package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.scenery

import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.GROUND_LENGTH
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.TRACK_HALF
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

internal const val HALF_TURN = PI.toFloat()

/** Nothing tall is nearer to the middle, it would stand between the camera and the road in the curves. */
internal const val OPEN_HALF = TRACK_HALF + 3.2f

private const val TRIES = 12
private const val FLAT_HALF = 13f
private const val FULL_HILLS = 42f
private const val HILL_AT_BORDER = 2f
private const val HILL_HEIGHT = 5f

/** The land beside the road: flat next to it, hills further out. Where pieces meet they are all equally high. */
internal class Land(private val hills: Float, random: Random) {
    private val phase = random.nextFloat() * 2 * HALF_TURN

    fun pointAt(x: Float, z: Float) = Point3(x, heightAt(x, z), z)

    private fun heightAt(x: Float, z: Float): Float {
        val share = ((abs(x) - FLAT_HALF) / (FULL_HILLS - FLAT_HALF)).coerceIn(0f, 1.6f)
        val fromBorder = sin(HALF_TURN * z / GROUND_LENGTH)
        val waves = 1f + 0.6f * sin(x * 0.11f + phase) + 0.4f * sin(z * 0.21f + phase * 2)
        return share * share * (HILL_AT_BORDER + hills * HILL_HEIGHT * waves * fromBorder * fromBorder)
    }
}

/** Finds places for the scenery on both sides of the road, one thing never stands inside of another. */
internal class Roadside(private val land: Land?, val random: Random) {
    private class Taken(val at: Point3, val radius: Float)

    private val taken = ArrayList<Taken>()

    /** Calls [put] up to [count] times. [nearest] and [farthest] go from the middle of the road to the edge of the thing. */
    fun spread(count: Int, radius: Float, nearest: Float = OPEN_HALF, farthest: Float, put: (Point3) -> Unit) = repeat(count) {
        findPlace(radius, nearest, farthest)?.let { at ->
            take(at, radius)
            put(at)
        }
    }

    fun take(at: Point3, radius: Float) {
        taken += Taken(at, radius)
    }

    fun side(): Float = if (random.nextBoolean()) 1f else -1f

    fun turn(): Float = random.nextFloat() * 2 * HALF_TURN

    fun between(from: Float, to: Float): Float = from + random.nextFloat() * (to - from)

    private fun findPlace(radius: Float, nearest: Float, farthest: Float): Point3? {
        repeat(TRIES) {
            val x = side() * between(nearest + radius, farthest + radius)
            val z = -random.nextFloat() * GROUND_LENGTH
            val at = land?.pointAt(x, z) ?: Point3(x, 0f, z)
            if (taken.none { hypot(it.at.x - at.x, it.at.z - at.z) < it.radius + radius }) return at
        }
        return null
    }
}

/** How far something has to be turned so that its front looks at the road. */
internal fun towardsRoad(at: Point3): Float = if (at.x > 0f) -HALF_TURN / 2 else HALF_TURN / 2
