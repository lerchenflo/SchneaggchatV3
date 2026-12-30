package org.lerchenflo.schneaggchatv3mp.games.domain.live.racer

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sign

/** Two cars that touch come to the same speed. Not at once: the server must still see how hard they met. */
private const val SAME_SPEED_SECONDS = 0.12

/** In meters per second, each second, for every meter the cars are inside of each other by the server. */
private const val PRESSED_APART = 20.0

/** How fast the other car gives way in the picture, and how it comes back to where the server has it. */
private const val GIVES_WAY_SECONDS = 0.03
private const val COMES_BACK_SECONDS = 0.2
private const val FARTHEST_ASIDE = 1.5
private const val OVER_BELOW = 0.01

/** So long the own car keeps about a third of what it got from the other one. */
private const val GIVEN_FADES_SECONDS = 0.25
private const val LONGEST_STEP_SECONDS = 0.05

/** Whoever steers into the car beside it turns its nose only so far that it goes sideways faster than that one by this at most, in meters per second. The tires still hold against that. */
private const val STEERS_IN_FASTER = 2.0

/** Who comes from the side too fast for the tires is this far inside of the other car, in meters. Then it is stopped at once and parts again, so fast in meters per second. */
private const val DEEP_INSIDE = 0.6
private const val PARTS_AFTER_STOP = 1.0

/** Two cars whose heights differ by more than this don't touch, in meters. */
private const val OVER_EACH_OTHER = 1.8

private val Drive.width: Double get() = state.widthOf(values)
private val Drive.length: Double get() = state.lengthOf(values)


/** What the own car gets from touching others. */
class Shove(val sideways: Double, val forward: Double)

/**
 * The own car and the others push each other on this phone at once, without waiting for the server. Everybody's phone does this for its
 * own car; the others are only drawn aside. The server still decides which rams count, and moves the computer drivers. Side by side both go by
 * [leanOnEachOther], so three cars in a row go the same way on every phone.
 */
class PlayerContacts(private val rules: RaceRules) {
    /** [side]: where the other car is, 1 to the right or in front. [isAlong]: one behind the other. */
    private class Contact(val isAlong: Boolean, val side: Int) {
        /** In meters, how far the other car is drawn away from where the server has it. */
        var aside = 0.0

        /** One of the two slides. Then nobody leans on the other, and the server moves both apart. */
        var isSliding = false

        /** The speed the own car got from it and still has, see [GIVEN_FADES_SECONDS]. */
        var given = 0.0
    }

    private val contacts = HashMap<String, Contact>()

    /** Others who are side by side and have touched: what is behind the neighbour counts for the own car too. */
    private val othersTouching = HashSet<Set<String>>()

    /** In meters, how far those are drawn aside whom the neighbour is pushed into. Their phone hears of it a moment later. */
    private val passedOn = HashMap<String, Double>()
    private var lastAt = 0L

    /** Only needed when one of two cars is off the road. */
    private val course by lazy { RacerCourse(rules.road, rules.shortcuts.all) }

    /** Where the others are in the numbers of the own car, by user id. Worked out once for every picture. */
    private val seenStates = HashMap<String, CarState>()

    private fun seen(drive: Drive): CarState = seenStates[drive.userId] ?: drive.state

    private fun gainOf(drive: Drive): Double = seen(drive).let { rules.shortcuts.wayGainAt(it.place, it.x) }

    private fun sidewaysOverlap(one: Drive, other: Drive): Double = overlap(seen(one).x - seen(other).x, one.width, other.width)

    private fun alongOverlap(one: Drive, other: Drive): Double = overlap((seen(one).place - seen(other).place) / gainOf(one), one.length, other.length)

    /** Moves the [others] in the picture. The result is for the own car. */
    fun follow(own: OwnDrive, others: List<OtherDrive>, vehicles: Collection<Vehicle>, now: Long): Shove {
        val seconds = ((now - lastAt) / 1000.0).coerceIn(0.0, LONGEST_STEP_SECONDS)
        lastAt = now
        seenStates.clear()
        others.associateTo(seenStates) { it.userId to rules.seenFrom(own.state, it.state, course) }
        contacts.keys.retainAll(others.map { it.userId }.toSet())
        val touched = others.mapNotNull { other -> contactOf(own, other)?.let { other to it } }
        val beside = touched.filter { (_, contact) -> !contact.isAlong }
        val sideways = leanSideways(own, others, beside.map { (other, _) -> other }, vehicles, now, seconds) + beside.sumOf { (other, contact) -> contact.stopInside(own, other) }
        val forward = touched.sumOf { (other, contact) -> contact.press(own, other, sideways, seconds) }
        passOn(own, others, seconds)
        return Shove(sideways, forward)
    }

    /**
     * What is left of the [controls] of the [own] car: nobody can steer right through a car that is beside it. Without contact, off the road, in a slide and in a drift all of it.
     * Keywords: steer, limit, wheel, beside, push, through, contact
     */
    fun limited(own: OwnDrive, others: Collection<Drive>, controls: Controls): Controls {
        val car = own.state
        if (car.isDrifting || car.isSliding || car.forward <= 0 || rules.groundOf(car) == CarGround.LAND) return controls
        return others.fold(controls) { left, other ->
            val contact = contacts[other.userId]?.takeIf { !it.isAlong } ?: return@fold left
            val most = wheelFor(car, seen(other).sideways + contact.side * STEERS_IN_FASTER, rules.shortcuts.bendAt(car.place, car.x), own.values)
            left.copy(steer = if (contact.side > 0) minOf(left.steer, most) else maxOf(left.steer, most))
        }
    }

    private fun leanSideways(own: OwnDrive, others: List<OtherDrive>, beside: List<OtherDrive>, vehicles: Collection<Vehicle>, now: Long, seconds: Double): Double {
        followOthers(others)
        if (beside.isEmpty()) return 0.0
        fun leaning(drive: Drive) = leaningCar(seen(drive), drive.values, vehicles, rules, now)
        val ownCar = leaning(own)
        val cars = others.associate { it.userId to leaning(it) }
        val touching = beside.map { ownCar to cars.getValue(it.userId) } +
            othersTouching.map { pair -> pair.map(cars::getValue).let { (one, other) -> one to other } }
        return leanOnEachOther(cars.values + ownCar, touching, seconds).getValue(ownCar)
    }

    private fun followOthers(others: List<OtherDrive>) {
        val touching = othersTouching.toSet()
        othersTouching.clear()
        others.forEachIndexed { index, one ->
            for (other in others.drop(index + 1)) {
                val pair = setOf(one.userId, other.userId)
                val sideways = sidewaysOverlap(one, other)
                val along = alongOverlap(one, other)
                if (along > 0 && sideways <= along && sideways > if (pair in touching) -STILL_BESIDE else 0.0) othersTouching += pair
            }
        }
    }

    /** What is left to do for the own car after a [ram] with [otherId] that the server reports: the phone has done a part of it already, and everything of a soft one. */
    fun restOf(ram: Shove, otherId: String, isReal: Boolean): Shove {
        val contact = contacts[otherId]?.takeIf { !it.isSliding } ?: return ram
        if (!isReal) return Shove(0.0, 0.0)
        return if (contact.isAlong) Shove(ram.sideways, ram.forward.without(contact.given)) else Shove(ram.sideways.without(contact.given), ram.forward)
    }

    private fun Double.without(given: Double): Double =
        if (sign(this) == sign(given)) sign(this) * (abs(this) - abs(given)).coerceAtLeast(0.0) else this

    private fun contactOf(own: OwnDrive, other: OtherDrive): Contact? {
        contacts[other.userId]?.let { return it }
        val sideways = sidewaysOverlap(own, other)
        val along = alongOverlap(own, other)
        if (sideways <= 0 || along <= 0 || isOver(own, other)) return null
        val isAlong = sideways > along
        val distance = if (isAlong) seen(other).place - own.state.place else seen(other).x - own.state.x
        return Contact(isAlong, side = if (distance < 0) -1 else 1).also { contacts[other.userId] = it }
    }

    /** Draws the other car aside. [sideways]: what the own car gets from all who are beside it. The result is what it gets forward. */
    private fun Contact.press(own: OwnDrive, other: OtherDrive, sideways: Double, seconds: Double): Double {
        isSliding = own.state.isSliding || other.state.isSliding
        val inside = insideOf(own, other)
        val depth = inside.coerceAtLeast(0.0)
        aside = asideAfter(aside, depth, seconds)
        val forward = if (isAlong && inside > 0) pushAlong(own, other, inside, seconds) else 0.0
        given = given * exp(-seconds / GIVEN_FADES_SECONDS) + if (isAlong) forward else sideways.takeIf { side * it < 0 } ?: 0.0
        if (isAlong) other.drawAside(sideways = 0.0, along = side * aside * gainOf(own)) else other.drawAside(sideways = side * aside, along = 0.0)
        val isLeaning = !isAlong && inside > -STILL_BESIDE
        if (inside <= 0 && !isLeaning && aside < OVER_BELOW) contacts -= other.userId
        return forward
    }

    /** From the own car to the outside, only in the picture. */
    private fun passOn(own: OwnDrive, others: List<OtherDrive>, seconds: Double) {
        val row = others.filter { contacts[it.userId]?.isAlong == false }.toMutableList()
        for (other in others.filter { it.userId !in contacts }.sortedBy { abs(seen(it).x - own.state.x) }) {
            val side = sideOf(seen(other).x, own.state.x)
            val inside = row.filter { alongOverlap(it, other) > 0 && side * (seen(it).x - own.state.x) > 0 }
                .maxOfOrNull { sidewaysOverlap(it, other) } ?: 0.0
            val aside = asideAfter(passedOn[other.userId] ?: 0.0, inside.coerceAtLeast(0.0), seconds)
            if (aside < OVER_BELOW) passedOn -= other.userId else passedOn[other.userId] = aside
            other.drawAside(sideways = side * aside, along = 0.0)
            if (inside > -STILL_BESIDE) row += other
        }
    }

    private fun asideAfter(before: Double, depth: Double, seconds: Double): Double =
        before + (minOf(depth, FARTHEST_ASIDE) - before) * shareAfter(seconds, if (depth > before) GIVES_WAY_SECONDS else COMES_BACK_SECONDS)

    /** One of them flies over the other one. */
    private fun isOver(own: Drive, other: Drive): Boolean = abs(own.airHeight - other.airHeight) > OVER_EACH_OTHER

    /** How far they are inside of each other. Negative: the gap between them. */
    private fun Contact.insideOf(own: OwnDrive, other: OtherDrive): Double {
        val sideways = seen(other).x - own.state.x
        val along = (seen(other).place - own.state.place) / gainOf(own)
        val width = (own.width + other.width) / 2
        val length = (own.length + other.length) / 2
        val isBeside = if (isAlong) abs(sideways) < width else abs(along) < length
        if (!isBeside || isOver(own, other)) return -FARTHEST_ASIDE
        return if (isAlong) length - side * along else width - side * sideways
    }

    /** Away from the other car, the heavier one gets less of it. */
    private fun Contact.pushAlong(own: OwnDrive, other: OtherDrive, depth: Double, seconds: Double): Double {
        val share = other.values.weight / (own.values.weight + other.values.weight)
        val slower = (side * (own.state.speed - seen(other).speed)).coerceAtLeast(0.0) * shareAfter(seconds, SAME_SPEED_SECONDS)
        return -side * share * (slower + minOf(depth, FARTHEST_ASIDE) * PRESSED_APART * seconds)
    }

    /**
     * What the own car gets sideways when it is far inside of a car beside it and still goes on into it, else 0. In meters per second.
     * Keywords: stop, ram, inside, sideways, through, push
     */
    private fun Contact.stopInside(own: OwnDrive, other: OtherDrive): Double {
        val closing = side * (own.state.sideways - seen(other).sideways) + PARTS_AFTER_STOP
        return if (closing > 0 && insideOf(own, other) > DEEP_INSIDE) -side * closing else 0.0
    }

    private fun shareAfter(seconds: Double, lasts: Double): Double = 1 - exp(-seconds / lasts)
}
