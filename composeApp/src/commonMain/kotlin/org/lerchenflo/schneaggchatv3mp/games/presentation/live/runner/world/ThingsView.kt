package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world

import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.ObjectKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerItem
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerObject
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerPace
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.laneX
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.RunnerStage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.StageMesh
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.StageThing
import kotlin.math.sin

private const val SHOWN_BEHIND = 12.0
private const val SHOWN_AHEAD = 170.0

/** What comes into view is only looked for after this many meters. */
private const val STRIDE = 4.0
private const val RAMP_LENGTH = 8f

private const val KNOCKED_MILLIS = 900L
private const val KNOCK_UP = 9f
private const val KNOCK_AHEAD = 26f
private const val KNOCK_ASIDE = 5f
private const val GRAVITY = 22f
private const val KNOCK_SPIN = 9f

/** Obstacles, platforms and items. A figure that is passed is used again for the next thing of its kind. */
internal class ThingsView(private val stage: RunnerStage, private val pace: RunnerPace) {

    private class ShownThing(val thing: RunnerObject, val figure: StageThing, val pool: FigurePool) {
        var knockedAt: Long? = null
    }

    private val pools = mapOf(
        ObjectKind.LOW to FigurePool(stage, stage.mesh(lowBarShape())),
        ObjectKind.HIGH to FigurePool(stage, stage.mesh(highBarShape())),
        ObjectKind.BLOCK to FigurePool(stage, stage.mesh(crateShape())),
        ObjectKind.RAMP to FigurePool(stage, stage.mesh(rampShape(RAMP_LENGTH))),
        ObjectKind.PLATFORM to FigurePool(stage, stage.mesh(wagonShape(), bendRoom = 6f)),
        ObjectKind.SLIME to FigurePool(stage, stage.mesh(slimeShape())),
    )
    private val items = RunnerItem.entries.associateWith { FigurePool(stage, stage.mesh(itemShape(it))) }
    private val shown = LinkedHashMap<Int, ShownThing>()
    private val taken = HashSet<Int>()

    private var objects: List<RunnerObject> = emptyList()
    private var middle = Double.NEGATIVE_INFINITY

    /** It is the own runner's, for the others it is still there. */
    fun take(thing: RunnerObject) {
        taken += thing.id
        shown.remove(thing.id)?.let { it.pool.giveBack(it.figure) }
    }

    /** Flies out of the way of who ran into it. */
    fun knockAway(thing: RunnerObject, now: Long) {
        shown[thing.id]?.takeIf { thing.kind != ObjectKind.PLATFORM }?.knockedAt = now
    }

    fun show(all: List<RunnerObject>, distance: Double, now: Long) {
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
                next.pool.giveBack(next.figure)
            } else {
                animate(next, now)
            }
        }
    }

    private fun isGone(shown: ShownThing, now: Long): Boolean = shown.knockedAt?.let { now - it > KNOCKED_MILLIS } == true

    private fun putDown(distance: Double, now: Long) {
        shown.values.filter { it.thing.placeAt(now, pace) + (it.thing.length ?: 0.0) < distance - SHOWN_BEHIND }.forEach {
            shown.remove(it.thing.id)
            it.pool.giveBack(it.figure)
        }
        objects.forEach { thing ->
            if (thing.id in shown || thing.id in taken) return@forEach
            val pool = poolOf(thing) ?: return@forEach
            val place = thing.placeAt(now, pace)
            if (place + (thing.length ?: 0.0) < distance - SHOWN_BEHIND || place > distance + SHOWN_AHEAD) return@forEach
            shown[thing.id] = ShownThing(thing, pool.take(), pool).also { stand(it, place) }
        }
    }

    private fun poolOf(thing: RunnerObject): FigurePool? = if (thing.kind == ObjectKind.ITEM) items[thing.item] else pools[thing.kind]

    private fun stand(shown: ShownThing, place: Double) {
        val thing = shown.thing
        val isStretched = thing.kind == ObjectKind.BLOCK || thing.kind == ObjectKind.PLATFORM
        shown.figure.moveTo(
            x = toWorldX(laneX(thing.lane)),
            y = 0f,
            z = toWorldZ(place),
            scaleX = 1f,
            scaleZ = if (isStretched) (thing.length ?: 1.0).toFloat() else 1f,
        )
    }

    private fun animate(shown: ShownThing, now: Long) {
        val thing = shown.thing
        val knockedAt = shown.knockedAt
        when {
            knockedAt != null -> fly(shown, (now - knockedAt) / 1000f)
            thing.speed != null -> stand(shown, thing.placeAt(now, pace))
            thing.kind == ObjectKind.ITEM -> hover(shown, now / 1000f)
        }
    }

    private fun hover(shown: ShownThing, seconds: Float) {
        val thing = shown.thing
        shown.figure.moveTo(
            x = toWorldX(laneX(thing.lane)),
            y = (thing.height ?: 0.0).toFloat() + 0.15f + 0.12f * sin(seconds * 3f),
            z = toWorldZ(thing.at),
            turn = seconds * 2.2f,
            scaleX = 1.25f,
        )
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
private class FigurePool(private val stage: RunnerStage, private val mesh: StageMesh) {
    private val free = ArrayDeque<StageThing>()

    fun take(): StageThing = (free.removeLastOrNull() ?: stage.add(mesh)).also { it.isShown = true }

    fun giveBack(figure: StageThing) {
        figure.isShown = false
        free.addLast(figure)
    }
}
