package org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles

import io.github.erkko68.filament.MaterialInstance
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import kotlin.math.abs
import kotlin.math.sqrt

/** As many as the material (runner_lacquer.mat) has room for. */
private const val DENTS = 10

/** A dent is less high than wide. */
private const val FLATNESS = 0.68f

/** In meters, from here on the metal around a dent is scratched all over. */
private const val SCRATCHED_FROM = 0.28f
private const val LAMP_BREAKS_AT = 0.12f

/** In meters, for each meter per second of a hit. */
private const val DEPTH_PER_SPEED = 0.0075f
private const val DEEPEST_END = 0.42f
private const val DEEPEST_SIDE = 0.16f

/** The least that a corner gets of a hit at the other one. */
private const val OTHER_CORNER = 0.2f
private const val DENT_HEIGHT = 0.6f
private const val SIDE_HEIGHT = 0.65f

/** As deep as this at the front the bonnet folds up, and the engine smokes. */
private const val BONNET_FOLDS_AT = 0.16f
private const val BONNET_FOLDS_BY = 0.5f
private const val GLASS_BREAKS_AT = 0.27f

/** As deep as this at one corner the bumper comes loose there and hangs down, in meters. */
private const val BUMPER_LOOSE_AT = 0.14f
private const val BUMPER_HANGS_BY = 0.17f
private const val BUMPER_HEIGHT = 0.36f

/** Pushes the metal within [radius] of [at] by [push], [halfLength] is its reach along the car. In meters from the middle of the car on the road. */
internal class Dent(val at: Point3, val radius: Float, val halfLength: Float, val push: Point3) {
    private val strength = (sqrt(push.x * push.x + push.y * push.y + push.z * push.z) / SCRATCHED_FROM).coerceAtMost(1f)

    /** From 0 to 1, how damaged the car is at [point]. The same as in the material. */
    fun damageAt(point: Point3): Float {
        val x = (point.x - at.x) / radius
        val y = (point.y - at.y) / (radius * FLATNESS)
        val z = (point.z - at.z) / halfLength
        val inside = (1f - x * x - y * y - z * z).coerceAtLeast(0f)
        return inside * inside * (3f - 2f * inside) * strength
    }
}

internal fun List<Dent>.breakLampAt(place: Point3): Boolean = any { it.damageAt(place) > LAMP_BREAKS_AT }

internal fun MaterialInstance.dent(dents: List<Dent>) {
    val places = FloatArray(DENTS * 4)
    val pushes = FloatArray(DENTS * 4)
    dents.take(DENTS).forEachIndexed { index, dent ->
        dent.at.let { floatArrayOf(it.x, it.y, it.z, dent.radius) }.copyInto(places, index * 4)
        dent.push.let { floatArrayOf(it.x, it.y, it.z, dent.halfLength) }.copyInto(pushes, index * 4)
    }
    setParameter("dentPlaces", MaterialInstance.FloatElement.FLOAT4, places, 0, DENTS)
    setParameter("dentPushes", MaterialInstance.FloatElement.FLOAT4, pushes, 0, DENTS)
    setParameter("dents", minOf(dents.size, DENTS))
}

/** All that has happened to a car of this [width] and [length], every hit makes it worse. Its front is at -z. */
internal class CarDamage(private val width: Float, private val length: Float) {
    private class End(var left: Float = 0f, var right: Float = 0f) {
        val deepest: Float get() = maxOf(left, right)

        /** [aside]: where the other one was, from -1 (left) to 1 (right). */
        fun hit(speed: Float, aside: Float) {
            val depth = speed * DEPTH_PER_SPEED
            left = (left + depth * (1f - aside).coerceIn(OTHER_CORNER, 1f)).coerceAtMost(DEEPEST_END)
            right = (right + depth * (1f + aside).coerceIn(OTHER_CORNER, 1f)).coerceAtMost(DEEPEST_END)
        }
    }

    private val front = End()
    private val rear = End()
    private var leftSide = 0f
    private var rightSide = 0f
    private var roof = 0f

    val isGlassBroken: Boolean get() = maxOf(front.deepest, rear.deepest) >= GLASS_BREAKS_AT || roof > 0f

    /** From 0 to 1. */
    val smoke: Float get() = ((front.deepest - BONNET_FOLDS_AT) / (DEEPEST_END - BONNET_FOLDS_AT)).coerceIn(0f, 1f)

    /** [speed]: how much faster than the other one, in meters per second. */
    fun hitFront(speed: Float, aside: Float) = front.hit(speed, aside)

    fun hitRear(speed: Float, aside: Float) = rear.hit(speed, aside)

    /** [side]: -1 left, 1 right. */
    fun hitSide(side: Int, depth: Float) {
        if (side < 0) leftSide = (leftSide + depth).coerceAtMost(DEEPEST_SIDE) else rightSide = (rightSide + depth).coerceAtMost(DEEPEST_SIDE)
    }

    /** It turned over. */
    fun crushRoof(height: Float) {
        roof = height
    }

    fun dents(): List<Dent> = buildList {
        for ((end, depths) in listOf(-1f to front, 1f to rear)) for ((side, depth) in listOf(-1f to depths.left, 1f to depths.right)) {
            if (depth > 0f) add(endDent(end, side, depth))
        }
        for ((end, depths) in listOf(-1f to front, 1f to rear)) if (depths.deepest > BUMPER_LOOSE_AT) add(looseBumper(end, side = if (depths.left > depths.right) -1f else 1f))
        val fold = front.deepest - BONNET_FOLDS_AT
        if (fold > 0f) add(Dent(Point3(0f, 0.95f, -length * 0.33f), radius = width * 0.55f, halfLength = 0.6f, push = Point3(0f, 0.06f + fold * BONNET_FOLDS_BY, 0f)))
        for ((side, depth) in listOf(-1f to leftSide, 1f to rightSide)) {
            if (depth > 0f) add(Dent(Point3(side * width / 2, SIDE_HEIGHT, 0.1f), radius = 0.35f + depth, halfLength = 1.3f + depth, push = Point3(-side * depth, 0f, 0f)))
        }
        if (roof > 0f) add(Dent(Point3(-0.3f, roof, 0f), radius = 0.9f, halfLength = 1f, push = Point3(0.05f, -0.12f, 0f)))
    }

    /**
     * The bumper of an [end] (-1 front, 1 rear) hangs down on the [side] that was hit harder.
     * Keywords: bumper, loose, hang, damage, dent
     */
    private fun looseBumper(end: Float, side: Float): Dent =
        Dent(Point3(side * width * 0.42f, BUMPER_HEIGHT, end * length / 2), radius = 0.75f, halfLength = 0.42f, push = Point3(side * 0.03f, -BUMPER_HANGS_BY, end * 0.07f))

    /** At one corner of an [end] (-1 front, 1 rear). The deeper, the wider. */
    private fun endDent(end: Float, side: Float, depth: Float): Dent {
        val reach = 0.6f + 1.9f * depth
        return Dent(Point3(side * width * 0.28f, DENT_HEIGHT, end * length / 2), reach, reach, push = Point3(-side * depth * 0.15f, 0f, -end * depth))
    }
}

/** [other] is so far beside [own], from -1 (left) to 1 (right). */
internal fun asideOf(own: Float, other: Float, width: Float): Float = ((other - own) / width).let { if (abs(it) < 0.05f) 0f else it.coerceIn(-1f, 1f) }
