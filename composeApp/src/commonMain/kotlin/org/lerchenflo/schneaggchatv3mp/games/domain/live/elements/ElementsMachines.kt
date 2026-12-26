package org.lerchenflo.schneaggchatv3mp.games.domain.live.elements

import kotlin.math.abs
import kotlin.math.hypot

// This file, ElementsLevel.kt and ElementsPhysics.kt are the same in the app and on the server, see there.

/** How long a mover that goes back and forth by itself waits at both ends. */
private const val LOOP_PAUSE_MILLIS = 800.0

private const val LEVER_REACH = 1.5
private const val DOOR_REACH = 0.6
private const val FLOOR_REACH = 0.15

/** Where a mover goes: from one share of its way to another, 0 is its start and 1 its end. */
data class ElementsRun(val from: Double, val to: Double, val startedAt: Double) {
    companion object {
        val AT_START = ElementsRun(from = 0.0, to = 0.0, startedAt = 0.0)
    }
}

/** From 0 to 1. */
fun ElementsMover.shareAt(run: ElementsRun, at: Double): Double {
    val way = maxOf(at - run.startedAt, 0.0) / wholeWayMillis
    return if (run.to > run.from) minOf(run.from + way, run.to) else maxOf(run.from - way, run.to)
}

/** For one that is always on. */
private fun ElementsMover.loopShareAt(millisSinceStart: Double): Double {
    val oneWay = wholeWayMillis + LOOP_PAUSE_MILLIS
    val inLoop = maxOf(millisSinceStart, 0.0) % (2 * oneWay)
    return if (inLoop < oneWay) minOf(inLoop / wholeWayMillis, 1.0) else maxOf(1 - (inLoop - oneWay) / wholeWayMillis, 0.0)
}

private val ElementsMover.wholeWayMillis: Double get() = hypot(wayX, wayY) / speed * 1000

/** A box to push. Whoever moved it last decides where it is, the others are told with [placeAt]. */
class ElementsBox(val start: ElementsBoxStart) {
    val solid = ElementsSolid(BOX_SIZE, BOX_SIZE)
    val body = ElementsBody(BOX_SIZE, BOX_SIZE, climbsSlopes = false, ownSolid = solid)

    private var pushedTo = 0

    init {
        body.placeAt(start.x, start.y)
        solid.placeAt(start.x - BOX_SIZE / 2, start.y - BOX_SIZE)
    }

    /** For the next step. */
    fun push(direction: Int) {
        if (body.isGrounded) pushedTo = direction
    }

    fun step(world: ElementsWorld) {
        body.speedX = pushedTo * PUSH_SPEED
        pushedTo = 0
        body.step(world)
        moveSolid()
    }

    /** From the net; who stands on it goes along. */
    fun moveTo(x: Double, y: Double) {
        body.placeAt(x, y)
        moveSolid()
    }

    private fun moveSolid() = solid.moveTo(body.x - BOX_SIZE / 2, body.y - BOX_SIZE)
}

/** The machines and boxes of a level while it is played; [startsAt] is when it began. */
class ElementsWorld(override val level: ElementsLevel, private val startsAt: Double) : ElementsSurroundings {
    private val moverSolids = level.movers.map { ElementsSolid(it.width, it.height).apply { placeAt(it.x, it.y) } }
    private val runs = level.movers.map { ElementsRun.AT_START }.toMutableList()
    private val isBlowing = level.fans.map { it.trigger.isAlwaysOn }.toBooleanArray()

    val boxes: List<ElementsBox> = level.boxes.map(::ElementsBox)
    override val solids: List<ElementsSolid> = moverSolids + boxes.map { it.solid }

    fun solidOf(mover: Int): ElementsSolid = moverSolids[mover]

    fun boxOf(solid: ElementsSolid): ElementsBox? = boxes.find { it.solid === solid }

    fun start(mover: Int, run: ElementsRun) {
        runs[mover] = run
    }

    fun turnFan(fan: Int, isOn: Boolean) {
        isBlowing[fan] = isOn
    }

    fun isFanOn(fan: Int): Boolean = isBlowing[fan]

    /** How far the mover with this index is on its way then. */
    fun shareAt(mover: Int, at: Double): Double {
        val moving = level.movers[mover]
        return if (moving.trigger.isAlwaysOn) moving.loopShareAt(at - startsAt) else moving.shareAt(runs[mover], at)
    }

    /** Before the boxes and figures make their step. */
    fun moveMachines(at: Double) {
        for (index in moverSolids.indices) {
            val mover = level.movers[index]
            val share = shareAt(index, at)
            moverSolids[index].moveTo(mover.x + mover.wayX * share, mover.y + mover.wayY * share)
        }
    }

    override fun isBlownAt(x: Double, y: Double): Boolean {
        for (index in level.fans.indices) {
            val fan = level.fans[index]
            if (isBlowing[index] && x >= fan.x && x <= fan.x + fan.width && y >= fan.y && y <= fan.y + fan.height) return true
        }
        return false
    }
}

/** Decides what the switches do. Only the server has one, the phones are told the runs that come out of it. */
class ElementsSwitchboard(private val level: ElementsLevel) {
    private val pressedAt = mutableMapOf<String, Double>()
    private val leversOn = level.levers.filter { it.isOnAtStart }.map { it.id }.toMutableSet()
    private val runs = level.movers.map { ElementsRun.AT_START }.toMutableList()

    var activeSwitchIds: Set<String> = leversOn.toSet()
        private set

    fun runOf(mover: Int): ElementsRun = runs[mover]

    fun isFanOn(fan: Int): Boolean = level.fans[fan].trigger.isOn(activeSwitchIds)

    fun turn(leverId: String, isOn: Boolean) {
        if (isOn) leversOn += leverId else leversOn -= leverId
    }

    /** The movers that start or turn around now, by their index. */
    fun update(at: Double, isPressed: (ElementsButton) -> Boolean): List<Int> {
        level.buttons.filter(isPressed).forEach { pressedAt[it.id] = at }
        val activeButtons = level.buttons.filter { button -> pressedAt[button.id]?.let { at - it <= button.stays } == true }
        activeSwitchIds = leversOn + activeButtons.map { it.id }
        return level.movers.indices.filter { !level.movers[it].trigger.isAlwaysOn && redirect(it, at) }
    }

    private fun redirect(index: Int, at: Double): Boolean {
        val mover = level.movers[index]
        val target = if (mover.trigger.isOn(activeSwitchIds)) 1.0 else 0.0
        if (runs[index].to == target) return false
        runs[index] = ElementsRun(from = mover.shareAt(runs[index], at), to = target, startedAt = at)
        return true
    }
}

/** For a body of this [width] with its middle at [x] and its lower edge at [y]. */
fun ElementsButton.isUnder(x: Double, y: Double, width: Double): Boolean =
    abs(y - this.y) <= FLOOR_REACH && x + width / 4 >= this.x && x - width / 4 <= this.x + this.width

/** True or false when somebody just went past it to the right or to the left, else null. */
fun ElementsLever.turnedBy(xBefore: Double, xNow: Double, y: Double): Boolean? = when {
    y > this.y + FLOOR_REACH || y < this.y - LEVER_REACH -> null
    x in xBefore..<xNow -> true
    x in xNow..<xBefore -> false
    else -> null
}

fun ElementsSpot.isGemTouchedBy(x: Double, y: Double): Boolean =
    abs(x - this.x) <= FIGURE_WIDTH && y >= this.y - 1 && y - FIGURE_HEIGHT <= this.y

fun ElementsSpot.isDoorOf(element: ElementsElement, x: Double, y: Double): Boolean =
    this.element == element && abs(x - this.x) <= DOOR_REACH && abs(y - this.y) <= FLOOR_REACH
