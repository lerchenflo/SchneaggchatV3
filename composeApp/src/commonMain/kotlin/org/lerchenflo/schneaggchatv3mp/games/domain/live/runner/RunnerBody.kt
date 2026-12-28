package org.lerchenflo.schneaggchatv3mp.games.domain.live.runner

import kotlin.math.abs
import kotlin.math.roundToInt

/** BUMP: against the side of a platform. PICKUP: a coin or an item. */
enum class ContactKind { CRASH, BUMP, SLIP, PICKUP }

class Contact(val at: Long, val what: RunnerObject, val kind: ContactKind)

/** Where one runner is: lane, height and distance from the inputs, and what they run into. */
class RunnerBody(startLane: Int, private val pace: RunnerPace, private val lanes: Int = LANES) {

    private sealed interface Flight {
        fun heightAt(millis: Long): Double
    }

    private class Jump(val startedAt: Long, val from: Double, val height: Double, val lasts: Long) : Flight {
        override fun heightAt(millis: Long): Double = from + height * jumpShare((millis - startedAt).toDouble() / lasts)
    }

    /** Off an edge, or down fast out of the air. */
    private class Fall(val startedAt: Long, val from: Double, val speed: Double = 0.0) : Flight {
        override fun heightAt(millis: Long): Double = ((millis - startedAt) / 1000.0).let { from - speed * it - FALL_GRAVITY * it * it / 2 }
    }

    /** With the propeller. */
    private class Soaring(val startedAt: Long, val from: Double, val until: Long) : Flight {
        override fun heightAt(millis: Long): Double = from + (FLY_HEIGHT - from) * smooth((millis - startedAt).toDouble() / FLY_RISE_MS)
    }

    private class Lag(val startedAt: Long, val from: Double, val peak: Double) {
        fun at(millis: Long): Double {
            val passed = (millis - startedAt).toDouble()
            return if (passed <= STUMBLE_MS) from + (peak - from) * smooth(passed / STUMBLE_MS)
            else peak * (1 - smooth((passed - STUMBLE_MS) / (CATCH_UP_MS - STUMBLE_MS)))
        }
    }

    /** Where the runner is or goes to. */
    var lane = startLane
        private set
    private var changeFrom = laneX(startLane)
    private var changeAt = 0L
    private var changeMillis = LANE_CHANGE_MS

    /** Of the ground, a ramp or a platform under a runner who is not in the air. */
    private var ground = 0.0
    private var flight: Flight? = null
    private var duckUntil = 0L
    private var ducksOnLanding = false

    private var lag: Lag? = null

    /** Those that still slow the runner down, for a phone that has to work out the lag itself. */
    var stumbles: List<Long> = emptyList()
        private set

    /** [advance] has come this far. */
    private var time = 0L
    private val touched = HashSet<Int>()

    /** The platform whose side the runner just ran against, until they are out of its lane again. */
    private var bumpedInto: Int? = null

    // ── Where ──

    fun distanceAt(millis: Long): Double = pace.distanceAt(millis) - lagAt(millis)

    fun lagAt(millis: Long): Double = lag?.at(millis) ?: 0.0

    fun xAt(millis: Long): Double = changeFrom + (laneX(lane) - changeFrom) * smooth((millis - changeAt).toDouble() / changeMillis)

    /** The nearest one while changing. */
    fun laneAt(millis: Long): Int = (xAt(millis) / LANE_WIDTH).roundToInt()

    /** Of the feet. */
    fun heightAt(millis: Long): Double = flight?.heightAt(millis) ?: ground

    fun isInAir(): Boolean = flight != null

    fun isFlying(): Boolean = flight is Soaring

    fun isDucking(millis: Long): Boolean = flight == null && millis < duckUntil

    // ── Inputs ──

    fun changeLane(at: Long, to: Int, isSlow: Boolean = false) {
        changeFrom = xAt(at)
        lane = to
        changeAt = at
        changeMillis = if (isSlow) SLOW_LANE_CHANGE_MS else LANE_CHANGE_MS
    }

    /** From the side of a platform in [platformLane] back to the lane the runner came from, wherever they wanted to go. */
    fun bumpBack(at: Long, platformLane: Int) {
        val side = if (changeFrom < laneX(platformLane)) -1 else 1
        changeLane(at, (platformLane + side).coerceIn(0, lanes - 1))
    }

    /** Does nothing in the air. */
    fun jump(at: Long, isHigh: Boolean = false) {
        if (flight != null) return
        duckUntil = at
        flight = if (isHigh) Jump(at, ground, HIGH_JUMP_HEIGHT, HIGH_JUMP_MS) else Jump(at, ground, JUMP_HEIGHT, JUMP_MS)
    }

    /** In the air: down fast, then duck. Does nothing with the propeller. */
    fun duck(at: Long) {
        when (flight) {
            null -> duckUntil = at + DUCK_MS
            is Soaring -> return
            is Jump, is Fall -> {
                flight = Fall(at, heightAt(at), DIVE_SPEED)
                ducksOnLanding = true
            }
        }
    }

    /** Also out of a jump. Until then nothing on the ground is in the way. */
    fun fly(at: Long, until: Long) {
        flight = Soaring(at, heightAt(at).coerceAtLeast(0.0), until)
        duckUntil = at
        ducksOnLanding = false
    }

    fun stumble(at: Long) {
        val current = lagAt(at)
        stumbles = if (current > 0.01) stumbles + at else listOf(at)
        lag = Lag(at, from = current, peak = minOf(MAX_LAG, current + STUMBLE_LAG))
    }

    /** After a crash into the front of a platform. */
    fun putOnPlatform() {
        flight = null
        ground = PLATFORM_HEIGHT
    }

    // ── Running ──

    /**
     * Runs on to [until]. With [isJudged] this decides what happens: a bump goes back to the lane before. Without,
     * it only follows a phone that decides by itself.
     */
    fun advance(until: Long, objects: Collection<RunnerObject>, hasMagnet: Boolean = false, isJudged: Boolean = true): List<Contact> {
        val contacts = mutableListOf<Contact>()
        while (time < until) {
            val before = time
            time = minOf(until, time + STEP_MS)
            step(before, time, objects, hasMagnet, isJudged, contacts)
        }
        return contacts
    }

    private fun step(before: Long, now: Long, objects: Collection<RunnerObject>, hasMagnet: Boolean, isJudged: Boolean, contacts: MutableList<Contact>) {
        val from = distanceAt(before)
        val to = distanceAt(now)
        for (thing in objects) {
            if (thing.id == bumpedInto) {
                if (thing.lane == laneAt(now)) continue
                bumpedInto = null
            }
            if (thing.id in touched || !isTouching(thing, before, now, from, to, hasMagnet)) continue
            val kind = contactWith(thing, before, now) ?: continue
            contacts += Contact(now, thing, kind)
            when {
                thing.kind != ObjectKind.PLATFORM -> touched += thing.id
                kind == ContactKind.CRASH -> putOnPlatform()
                else -> {
                    bumpedInto = thing.id
                    if (isJudged) bumpBack(now, thing.lane)
                }
            }
        }
        settle(now, supportAt(before, now, to, objects))
    }

    private fun isTouching(thing: RunnerObject, before: Long, now: Long, from: Double, to: Double, hasMagnet: Boolean): Boolean {
        val isPickup = thing.kind == ObjectKind.COIN || thing.kind == ObjectKind.ITEM
        val isPulled = hasMagnet && thing.kind == ObjectKind.COIN
        if (thing.lane != laneAt(now) && !isPulled) return false
        val reach = if (isPulled) MAGNET_REACH else if (isPickup) PICKUP_REACH else 0.0
        val begin = thing.placeAt(now, pace) - reach
        val end = thing.placeAt(before, pace) + (thing.length ?: 0.0) + reach
        return maxOf(from, to) >= begin && minOf(from, to) <= end
    }

    /** Null: the runner gets past it. */
    private fun contactWith(thing: RunnerObject, before: Long, now: Long): ContactKind? {
        val feet = heightAt(now)
        val isPickup = thing.kind == ObjectKind.COIN || thing.kind == ObjectKind.ITEM
        if (isFlying() && !isPickup) return null
        return when (thing.kind) {
            ObjectKind.BLOCK, ObjectKind.LOW -> ContactKind.CRASH.takeUnless { isHighEnoughFor(thing, before, now) }
            ObjectKind.HIGH -> ContactKind.CRASH.takeUnless { isHighEnoughFor(thing, before, now) || isDucking(now) }
            ObjectKind.RAMP -> null
            ObjectKind.PLATFORM -> when {
                isHighEnoughFor(thing, before, now) -> null
                laneAt(before) != thing.lane -> ContactKind.BUMP
                else -> ContactKind.CRASH
            }
            ObjectKind.COIN, ObjectKind.ITEM -> ContactKind.PICKUP.takeIf {
                val height = thing.height ?: 0.0
                // The magnet doesn't reach up to the coins for whoever flies
                abs(height - feet) <= PICKUP_HEIGHT || thing.lane != laneAt(now) && height < FLY_HEIGHT
            }
            ObjectKind.SLIME -> ContactKind.SLIP.takeIf { flight == null && ground < EDGE_HELP }
        }
    }

    /**
     * Whether the runner gets onto the [thing], at any moment of the step: whoever comes down fast falls more than the help in one, and would fall through the roof.
     * Keywords: land, stand, top, roof, height, obstacle, platform
     */
    private fun isHighEnoughFor(thing: RunnerObject, before: Long, now: Long): Boolean {
        val top = topOf(thing.kind) ?: return false
        val help = if (thing.kind == ObjectKind.PLATFORM) EDGE_HELP else OBSTACLE_HELP
        return maxOf(heightAt(before), heightAt(now)) >= top - help
    }

    /**
     * How high somebody stands on it in meters, null: nobody can.
     * Keywords: height, top, stand, obstacle, platform
     */
    private fun topOf(kind: ObjectKind): Double? = when (kind) {
        ObjectKind.BLOCK -> BLOCK_HEIGHT
        ObjectKind.LOW -> LOW_HEIGHT
        ObjectKind.HIGH -> HIGH_BAR_TOP
        ObjectKind.PLATFORM -> PLATFORM_HEIGHT
        ObjectKind.RAMP, ObjectKind.COIN, ObjectKind.ITEM, ObjectKind.SLIME -> null
    }

    /**
     * The height somebody at [distance] stands on, 0 for the ground. Whatever they crashed into doesn't hold them.
     * Keywords: support, ground, stand, height, ramp, platform, obstacle
     */
    private fun supportAt(before: Long, now: Long, distance: Double, objects: Collection<RunnerObject>): Double {
        val lane = laneAt(now)
        return objects.maxOfOrNull { thing ->
            val behindStart = distance - thing.placeAt(now, pace)
            val length = thing.length ?: 0.0
            when {
                thing.lane != lane || behindStart < 0 || behindStart > length -> 0.0
                thing.kind == ObjectKind.RAMP -> PLATFORM_HEIGHT * behindStart / length
                thing.id !in touched && isHighEnoughFor(thing, before, now) -> topOf(thing.kind) ?: 0.0
                else -> 0.0
            }
        } ?: 0.0
    }

    private fun settle(now: Long, support: Double) {
        val flying = flight
        when {
            flying is Soaring -> if (now >= flying.until) flight = Fall(flying.until, FLY_HEIGHT)
            flying != null -> if (flying.heightAt(now) <= support) land(now, support)
            support < ground - EDGE_HELP -> flight = Fall(now, ground)
            else -> ground = support
        }
    }

    private fun land(now: Long, support: Double) {
        flight = null
        ground = support
        if (ducksOnLanding) duckUntil = now + DUCK_MS
        ducksOnLanding = false
    }

    private companion object {
        /** At top speed less than a meter, so nothing is jumped over. */
        const val STEP_MS = 25L

        /** Somebody falls [JUMP_HEIGHT] in half the time of a jump. */
        const val FALL_GRAVITY = 8 * JUMP_HEIGHT * 1_000_000 / (JUMP_MS * JUMP_MS)
    }
}
