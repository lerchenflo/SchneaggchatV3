package org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles

import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt

private const val TURNS = 1_000
private const val NEARBY = 0.002f

/**
 * The outer skin of a car or its cabin: round corners, and width and ends that change with the height.
 *
 * A place on it has a *way* and a *share*. The way goes around: 0 is the middle of the front, 0 to 1 leads along the left side
 * to the middle of the rear, 0 to -1 along the right side. The share goes upwards, from 0 at the lower edge to 1 at the upper one.
 * Everything stands on y = 0 and drives towards -z.
 */
internal class Hull(
    /** 2 is an ellipse seen from above, more has tighter corners. */
    private val frontCorners: Float,
    private val rearCorners: Float,
    private val halfWidth: (share: Float) -> Float,
    val front: (share: Float) -> Float,
    val rear: (share: Float) -> Float,
    private val lower: (z: Float) -> Float,
    private val upper: (z: Float) -> Float,
    val detail: Detail = Detail.FULL,
) {
    private val ways = measureWays()

    fun at(way: Float, share: Float): Point3 {
        val around = if (way > 1f) way - 2f else way
        val turn = turnAt(abs(around))
        val z = zAt(turn, share)
        return Point3(-sign(around) * acrossAt(turn) * halfWidth(share), heightAt(z, share), z)
    }

    /** A bit outside of the skin. */
    fun above(way: Float, share: Float, lift: Float): Point3 = at(way, share) + outAt(way, share) * lift

    fun heightAt(z: Float, share: Float): Float = lower(z) + (upper(z) - lower(z)) * share

    fun shareAt(z: Float, height: Float): Float = (height - lower(z)) / (upper(z) - lower(z))

    /** On the left side. */
    fun wayAlong(z: Float): Float = wayWhere { zAt(it, MIDDLE) >= z }

    /** At the front, [across] from 0 in the middle to 1 at the left side. */
    fun wayAcross(across: Float): Float = wayWhere { acrossAt(it) >= across }

    /** The same at the rear. */
    fun wayAcrossRear(across: Float): Float = wayWhere { it > PI / 2 && acrossAt(it) <= across }

    private fun outAt(way: Float, share: Float): Point3 {
        val onward = at(way + NEARBY, share) - at(way - NEARBY, share)
        val upwards = at(way, share + NEARBY) - at(way, share - NEARBY)
        return onward.cross(upwards).normalized()
    }

    private fun zAt(turn: Float, share: Float): Float {
        val first = front(share)
        val last = rear(share)
        return (first + last) / 2 + (last - first) / 2 * alongAt(turn)
    }

    private fun acrossAt(turn: Float): Float = sin(turn).coerceAtLeast(0f).pow(2 / cornersAt(turn))

    private fun alongAt(turn: Float): Float = -sign(cos(turn)) * abs(cos(turn)).pow(2 / cornersAt(turn))

    private fun cornersAt(turn: Float) = if (turn < PI / 2) frontCorners else rearCorners

    /** How far around each of the evenly spread turns is, so that equal ways are equally long. */
    private fun measureWays(): FloatArray {
        val lengths = FloatArray(TURNS + 1)
        for (index in 1..TURNS) {
            val before = turnOf(index - 1)
            val here = turnOf(index)
            val z = zAt(here, MIDDLE) - zAt(before, MIDDLE)
            val x = (acrossAt(here) - acrossAt(before)) * halfWidth(MIDDLE)
            lengths[index] = lengths[index - 1] + sqrt(x * x + z * z)
        }
        return FloatArray(TURNS + 1) { lengths[it] / lengths[TURNS] }
    }

    private fun turnAt(way: Float): Float {
        val next = ways.asList().binarySearch(way).let { if (it < 0) -it - 1 else it }.coerceIn(1, TURNS)
        val step = ways[next] - ways[next - 1]
        return turnOf(next - 1) + PI.toFloat() / TURNS * if (step > 0f) (way - ways[next - 1]) / step else 0f
    }

    private fun wayWhere(isReached: (turn: Float) -> Boolean): Float = ways[(0..TURNS).firstOrNull { isReached(turnOf(it)) } ?: TURNS]

    private fun turnOf(index: Int): Float = index * PI.toFloat() / TURNS

    private companion object {
        const val MIDDLE = 0.5f
    }
}
