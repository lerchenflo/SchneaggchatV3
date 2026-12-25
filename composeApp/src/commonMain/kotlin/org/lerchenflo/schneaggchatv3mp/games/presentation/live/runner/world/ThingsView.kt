package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world

import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.ObjectKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.PLATFORM_HEIGHT
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerItem
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerObject
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerPace
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.laneX
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.RunnerStage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.StageMesh
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.StageThing
import kotlin.math.abs
import kotlin.math.sin

private const val SHOWN_BEHIND = 12.0
private const val SHOWN_AHEAD = 170.0

/** What comes into view is only looked for after this many meters. */
private const val STRIDE = 4.0
private const val RAMP_LENGTH = 8f
private const val RAMP_TOUCHES_WITHIN = 0.5

/** Meters that the followed snail is past something. */
private const val STARTS_TO_SINK_BEHIND = 0.4f
private const val ITEM_SCALE = 1.7f

/** In radians to both sides. Never further, from the side a shape can't be told apart. */
private const val ITEM_SWING = 0.6f
private const val SPREAD_MILLIS = 140f
private const val SMALLEST_SPREAD = 0.01f
private const val SINK_SECONDS = 0.35f
private const val SUNK_BEHIND = 2.6f
private const val SINK_DEPTH = 3f
private const val SINKS_WITHIN_LANES = 0.8f

/** A bar somebody has ducked under grows so high that the camera fits through as well. */
private const val STARTS_TO_OPEN_BEHIND = 0.2f
private const val OPEN_BEHIND = 2.2f
private const val OPEN_HEIGHT = 3.6f

private const val CLEARED_AHEAD = 1.2
private val Obstacles = setOf(ObjectKind.BLOCK, ObjectKind.LOW, ObjectKind.HIGH)

private const val KNOCKED_MILLIS = 900L
private const val KNOCK_UP = 9f
private const val KNOCK_AHEAD = 26f
private const val KNOCK_ASIDE = 5f
private const val GRAVITY = 22f
private const val KNOCK_SPIN = 9f

/** Obstacles, platforms and items. A figure that is passed is used again for the next thing of its kind. */
internal class ThingsView(private val stage: RunnerStage, private val pace: RunnerPace) {

    private class ShownThing(val thing: RunnerObject, val figure: StageThing, val pool: FigurePool, val glow: StageThing?) {
        var knockedAt: Long? = null

        /** From 0 to 1: gone into the ground, so it doesn't stand between the camera and the followed snail. */
        var sunkShare = 0f
        var isGate = false
        var openShare = 0f
        var hasRushedPast = false
    }

    private val pools = mapOf(
        ObjectKind.LOW to FigurePool(stage, stage.mesh(lowBarShape())),
        ObjectKind.HIGH to FigurePool(stage, stage.mesh(highBarShape())),
        ObjectKind.BLOCK to FigurePool(stage, stage.mesh(crateShape())),
        ObjectKind.RAMP to FigurePool(stage, stage.mesh(rampShape(RAMP_LENGTH))),
        ObjectKind.SLIME to FigurePool(stage, stage.mesh(slimeShape())),
    )
    private val trains = HashMap<Train, FigurePool>()
    private val items = RunnerItem.entries.associateWith { FigurePool(stage, stage.mesh(itemShape(it))) }
    private val itemGlows = RunnerItem.entries.associateWith { FigurePool(stage, stage.mesh(itemGlowShape(it)), castsShadow = false) }
    private val shown = LinkedHashMap<Int, ShownThing>()
    private val taken = HashSet<Int>()
    private val landings = HashMap<Int, Long>()

    private var objects: List<RunnerObject> = emptyList()
    private var middle = Double.NEGATIVE_INFINITY

    /** It is the own runner's, for the others it is still there. */
    fun take(thing: RunnerObject) {
        taken += thing.id
        shown.remove(thing.id)?.let(::giveBack)
    }

    /** Thrown slime isn't on the road before that. */
    fun landAt(slime: RunnerObject, time: Long) {
        landings[slime.id] = time
    }

    /** Flies out of the way of who ran into it. */
    fun knockAway(thing: RunnerObject, now: Long) {
        shown[thing.id]?.takeIf { thing.kind != ObjectKind.PLATFORM }?.knockedAt = now
    }

    /** The camera goes through under it, after who has ducked. */
    fun openGate(bar: RunnerObject) {
        shown[bar.id]?.isGate = true
    }

    /** Whom nothing can harm would run right through the obstacles in the way, so these make room. */
    fun clearWay(lane: Int, distance: Double, now: Long) = shown.values.forEach { shown ->
        val thing = shown.thing
        if (thing.kind !in Obstacles || thing.lane != lane || shown.knockedAt != null) return@forEach
        if (distance - thing.placeAt(now, pace) in -CLEARED_AHEAD..(thing.length ?: 0.0)) shown.knockedAt = now
    }

    /** For the picture of the winner: everything that could be in front of the camera goes into the ground. */
    fun sinkAll(seconds: Float) = shown.values.forEach { it.sunkShare = minOf(1f, it.sunkShare + seconds / SINK_SECONDS) }

    /** Calls [onRush] once for each oncoming train whose front has just passed [distance], with how far beside it that is. */
    fun findRushingTrains(distance: Double, followedX: Float, now: Long, onRush: (aside: Float) -> Unit) = shown.values.forEach {
        if (it.thing.speed == null || it.hasRushedPast || it.thing.placeAt(now, pace) > distance) return@forEach
        it.hasRushedPast = true
        onRush(toWorldX(laneX(it.thing.lane)) - followedX)
    }

    /** [distance] and [followedX]: where the snail is that the camera runs behind. */
    fun show(all: List<RunnerObject>, distance: Double, followedX: Float, now: Long) {
        if (all !== objects || distance - middle >= STRIDE) {
            objects = all
            middle = distance
            putDown(distance, now)
        }
        val left = shown.values.iterator()
        while (left.hasNext()) {
            val next = left.next()
            if (isGone(next, now)) {
                left.remove()
                taken += next.thing.id
                giveBack(next)
            } else {
                makeRoomBehind(next, distance, followedX, now)
                animate(next, now)
            }
        }
    }

    /** For the camera, which comes along behind the snail. */
    private fun makeRoomBehind(shown: ShownThing, distance: Double, followedX: Float, now: Long) {
        val thing = shown.thing
        val passed = (distance - thing.placeAt(now, pace) - (thing.length ?: 0.0)).toFloat()
        val isBeside = abs(toWorldX(laneX(thing.lane)) - followedX) > LANE * SINKS_WITHIN_LANES
        when {
            shown.isGate -> shown.openShare = maxOf(shown.openShare, shareBetween(passed, STARTS_TO_OPEN_BEHIND, OPEN_BEHIND))
            // Whoever has just come up a ramp is above it
            thing.kind == ObjectKind.RAMP || isBeside -> Unit
            else -> shown.sunkShare = maxOf(shown.sunkShare, shareBetween(passed, STARTS_TO_SINK_BEHIND, SUNK_BEHIND))
        }
    }

    private fun isGone(shown: ShownThing, now: Long): Boolean = shown.knockedAt?.let { now - it > KNOCKED_MILLIS } == true

    private fun putDown(distance: Double, now: Long) {
        shown.values.filter { it.thing.placeAt(now, pace) + (it.thing.length ?: 0.0) < distance - SHOWN_BEHIND }.forEach {
            shown.remove(it.thing.id)
            giveBack(it)
        }
        objects.forEach { thing ->
            if (thing.id in shown || thing.id in taken) return@forEach
            val pool = poolOf(thing) ?: return@forEach
            val place = thing.placeAt(now, pace)
            if (place + (thing.length ?: 0.0) < distance - SHOWN_BEHIND || place > distance + SHOWN_AHEAD) return@forEach
            shown[thing.id] = ShownThing(thing, pool.take(), pool, glow = itemGlows[thing.item]?.take()).also { stand(it, place) }
        }
    }

    private fun giveBack(shown: ShownThing) {
        shown.pool.giveBack(shown.figure)
        shown.glow?.let { itemGlows.getValue(shown.thing.item ?: return).giveBack(it) }
    }

    private fun poolOf(thing: RunnerObject): FigurePool? = when (thing.kind) {
        ObjectKind.ITEM -> items[thing.item]
        ObjectKind.PLATFORM -> trainOf(thing).let { trains.getOrPut(it) { FigurePool(stage, stage.mesh(trainShape(it.wagons, it.front), bendRoom = 6f)) } }
        else -> pools[thing.kind]
    }

    private data class Train(val wagons: Int, val front: TrainFront)

    private fun trainOf(thing: RunnerObject) = Train(
        wagons = wagonsFor(thing.length ?: 0.0),
        front = when {
            thing.speed != null -> TrainFront.ONCOMING
            objects.any { it.kind == ObjectKind.RAMP && it.lane == thing.lane && abs(it.at + (it.length ?: 0.0) - thing.at) < RAMP_TOUCHES_WITHIN } -> TrainFront.RAMP
            else -> TrainFront.WALL
        },
    )

    /** [spread]: from 0 to 1, slime that has just landed. */
    private fun stand(shown: ShownThing, place: Double, spread: Float = 1f) {
        val thing = shown.thing
        val stretch = when (thing.kind) {
            ObjectKind.BLOCK -> thing.length ?: 1.0
            ObjectKind.PLATFORM -> (thing.length ?: 0.0).let { it / (wagonsFor(it) * WAGON_LENGTH) }
            else -> 1.0
        }
        shown.figure.moveTo(
            x = toWorldX(laneX(thing.lane)),
            y = -SINK_DEPTH * shown.sunkShare,
            z = toWorldZ(place),
            scaleX = spread,
            scaleY = spread * mix(1f, OPEN_HEIGHT, shown.openShare),
            scaleZ = stretch.toFloat() * spread,
        )
    }

    private fun animate(shown: ShownThing, now: Long) {
        val thing = shown.thing
        val knockedAt = shown.knockedAt
        when {
            knockedAt != null -> fly(shown, (now - knockedAt) / 1000f)
            thing.kind == ObjectKind.ITEM -> hover(shown, now / 1000f)
            thing.speed != null || shown.isGate || shown.sunkShare > 0f -> stand(shown, thing.placeAt(now, pace))
            thing.id in landings -> stand(shown, thing.at, spread = spreadOf(thing, now))
        }
    }

    private fun spreadOf(slime: RunnerObject, now: Long): Float {
        val landedFor = now - (landings[slime.id] ?: return 1f)
        if (landedFor >= SPREAD_MILLIS) landings.remove(slime.id)
        return shareBetween(landedFor.toFloat(), 0f, SPREAD_MILLIS).coerceAtLeast(SMALLEST_SPREAD)
    }

    private fun hover(shown: ShownThing, seconds: Float) {
        val thing = shown.thing
        val x = toWorldX(laneX(thing.lane))
        val z = toWorldZ(thing.at)
        val height = (thing.height ?: 0.0).toFloat()
        shown.figure.moveTo(x, height + 0.35f + 0.12f * sin(seconds * 3f) - SINK_DEPTH * shown.sunkShare, z, turn = ITEM_SWING * sin(seconds * 2.2f), scaleX = ITEM_SCALE)
        val ground = if (height > PLATFORM_HEIGHT) PLATFORM_HEIGHT.toFloat() else 0f
        shown.glow?.isShown = shown.sunkShare == 0f
        shown.glow?.moveTo(x, ground, z, scaleX = 1f + 0.12f * sin(seconds * 6f))
    }

    private fun fly(shown: ShownThing, seconds: Float) {
        val thing = shown.thing
        val aside = if (thing.id % 2 == 0) KNOCK_ASIDE else -KNOCK_ASIDE
        shown.figure.moveTo(
            x = toWorldX(laneX(thing.lane)) + aside * seconds,
            y = KNOCK_UP * seconds - GRAVITY / 2 * seconds * seconds,
            z = toWorldZ(thing.at) - KNOCK_AHEAD * seconds,
            pitch = -KNOCK_SPIN * seconds,
            roll = aside * seconds,
            scaleX = 1f - 0.4f * seconds,
        )
    }
}

/** Figures of one shape, as many as are seen at once. */
private class FigurePool(private val stage: RunnerStage, private val mesh: StageMesh, private val castsShadow: Boolean = true) {
    private val free = ArrayDeque<StageThing>()

    fun take(): StageThing = (free.removeLastOrNull() ?: stage.add(mesh, castsShadow = castsShadow)).also { it.isShown = true }

    fun giveBack(figure: StageThing) {
        figure.isShown = false
        free.addLast(figure)
    }
}
