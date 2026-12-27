package org.lerchenflo.schneaggchatv3mp.games.domain.live.racer

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sign

/** Two cars that touch come to the same speed. Not at once: the server must still see how hard they met. */
private const val SAME_SPEED_SECONDS = 0.12

/** In meters per second, each second, for every meter the cars are inside of each other by the server. */
private const val PRESSED_APART = 20.0

/**
 * Side by side they stay this far inside of each other as long as one leans on the other. Without it they would touch and part again and again.
 * For every meter more they part that much faster.
 */
private const val LEANS_INSIDE = 0.08
private const val PARTS_FASTER = 2.0

/** Side by side a car that has just touched the other one comes back to it gently, up to this gap. Farther away it is a new touch. */
private const val STILL_BESIDE = 0.6

/** How fast the other car gives way in the picture, and how it comes back to where the server has it. */
private const val GIVES_WAY_SECONDS = 0.03
private const val COMES_BACK_SECONDS = 0.2
private const val FARTHEST_ASIDE = 1.5
private const val OVER_BELOW = 0.01
private const val LONGEST_STEP_SECONDS = 0.05

/** What the own car gets from touching others. */
class Shove(val sideways: Double, val forward: Double)

/**
 * The own car and the others push each other on this phone at once, without waiting for the server. Everybody's phone does this for its
 * own car; the others are only drawn aside. The server still decides which rams count, and moves the computer drivers.
 */
class PlayerContacts {
    /** [side]: where the other car is, 1 to the right or in front. [isAlong]: one behind the other. */
    private class Contact(val isAlong: Boolean, val side: Int) {
        /** In meters, how far the other car is drawn away from where the server has it. */
        var aside = 0.0

        /** The speed the own car got from it and still has, see [PUSH_FADE]. */
        var given = 0.0
    }

    private val contacts = HashMap<String, Contact>()
    private var lastAt = 0L

    /** Moves the [others] in the picture. The result is for the own car. */
    fun follow(own: OwnDrive, others: List<OtherDrive>, now: Long): Shove {
        val seconds = ((now - lastAt) / 1000.0).coerceIn(0.0, LONGEST_STEP_SECONDS)
        lastAt = now
        contacts.keys.retainAll(others.map { it.userId }.toSet())
        var sideways = 0.0
        var forward = 0.0
        for (other in others) {
            val contact = contactOf(own, other) ?: continue
            val shove = contact.press(own, other, seconds)
            if (contact.isAlong) forward += shove else sideways += shove
        }
        return Shove(sideways, forward)
    }

    /** What is left to do for the own car after a [ram] with [otherId] that the server reports: the phone has done a part of it already, and everything of a soft one. */
    fun restOf(ram: Shove, otherId: String, isReal: Boolean): Shove {
        val contact = contacts[otherId] ?: return ram
        if (!isReal) return Shove(0.0, 0.0)
        return if (contact.isAlong) Shove(ram.sideways, ram.forward.without(contact.given)) else Shove(ram.sideways.without(contact.given), ram.forward)
    }

    private fun Double.without(given: Double): Double =
        if (sign(this) == sign(given)) sign(this) * (abs(this) - abs(given)).coerceAtLeast(0.0) else this

    private fun contactOf(own: OwnDrive, other: OtherDrive): Contact? {
        contacts[other.userId]?.let { return it }
        val sideways = overlap(own.state.x - other.state.x, CAR_WIDTH, CAR_WIDTH)
        val along = overlap(own.state.place - other.state.place, own.values.length, other.values.length)
        if (sideways <= 0 || along <= 0) return null
        val isAlong = sideways > along
        val distance = if (isAlong) other.state.place - own.state.place else other.state.x - own.state.x
        return Contact(isAlong, side = if (distance < 0) -1 else 1).also { contacts[other.userId] = it }
    }

    private fun Contact.press(own: OwnDrive, other: OtherDrive, seconds: Double): Double {
        val inside = insideOf(own, other)
        val depth = inside.coerceAtLeast(0.0)
        aside += (minOf(depth, FARTHEST_ASIDE) - aside) * shareAfter(seconds, if (depth > aside) GIVES_WAY_SECONDS else COMES_BACK_SECONDS)
        val isLeaning = !isAlong && inside > -STILL_BESIDE
        val shove = if (inside > 0 || isLeaning) shoveOf(own, other, inside, seconds) else 0.0
        given = given * exp(-seconds / PUSH_FADE) + shove
        if (isAlong) other.drawAside(sideways = 0.0, along = side * aside) else other.drawAside(sideways = side * aside, along = 0.0)
        if (inside <= 0 && !isLeaning && aside < OVER_BELOW) contacts -= other.userId
        return shove
    }

    /** How far they are inside of each other. Negative: the gap between them. */
    private fun Contact.insideOf(own: OwnDrive, other: OtherDrive): Double {
        val sideways = other.state.x - own.state.x
        val along = other.state.place - own.state.place
        val length = (own.values.length + other.values.length) / 2
        val isBeside = if (isAlong) abs(sideways) < CAR_WIDTH else abs(along) < length
        if (!isBeside) return -FARTHEST_ASIDE
        return if (isAlong) length - side * along else CAR_WIDTH - side * sideways
    }

    /** Away from the other car, the heavier one gets less of it. */
    private fun Contact.shoveOf(own: OwnDrive, other: OtherDrive, depth: Double, seconds: Double): Double {
        val share = other.values.weight / (own.values.weight + other.values.weight)
        if (!isAlong) return leanOn(own, other, share, depth, seconds)
        val slower = (side * (own.state.speed - other.state.speed)).coerceAtLeast(0.0) * shareAfter(seconds, SAME_SPEED_SECONDS)
        return -side * share * (slower + minOf(depth, FARTHEST_ASIDE) * PRESSED_APART * seconds)
    }

    /** Both phones get the same speed for both cars from how the two drivers steer, so nobody has to wait for what the other car does. */
    private fun Contact.leanOn(own: OwnDrive, other: OtherDrive, share: Double, depth: Double, seconds: Double): Double {
        val wanted = own.steersTo()
        val together = if (other.isAtRail(side)) 0.0 else wanted + (other.steersTo() - wanted) * share
        val goal = together - side * (depth - LEANS_INSIDE) * PARTS_FASTER
        val fading = (own.state.sideways - wanted) * (1 - exp(-seconds / PUSH_FADE))
        val shove = (goal - own.state.sideways) * shareAfter(seconds, SAME_SPEED_SECONDS) + fading
        return if (side * shove < 0) shove else 0.0
    }

    /** The sideways speed that the driver steers to. */
    private fun Drive.steersTo(): Double = sidewaysFor(controls.steer, state.speed, values)

    private fun shareAfter(seconds: Double, lasts: Double): Double = 1 - exp(-seconds / lasts)
}
