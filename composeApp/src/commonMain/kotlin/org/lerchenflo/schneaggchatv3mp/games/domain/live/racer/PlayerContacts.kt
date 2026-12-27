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
private const val LONGEST_STEP_SECONDS = 0.05

/** As the server counts it: softer ones are no ram, the cars only touch. */
private const val REAL_RAM = 2.5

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

    /** What is left to do for the own car after a [ram] with [otherId] that the server reports: the phone has done a part of it already. */
    fun restOf(ram: Shove, otherId: String, isOnlyApart: Boolean): Shove {
        val contact = contacts[otherId] ?: return ram
        if (isOnlyApart) return Shove(0.0, 0.0)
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
        val depth = depthOf(own, other)
        aside += (minOf(depth, FARTHEST_ASIDE) - aside) * shareAfter(seconds, if (depth > aside) GIVES_WAY_SECONDS else COMES_BACK_SECONDS)
        val shove = if (depth > 0) shoveOf(own, other, depth, seconds) else 0.0
        given = given * exp(-seconds / PUSH_FADE) + shove
        if (isAlong) other.drawAside(sideways = 0.0, along = side * aside) else other.drawAside(sideways = side * aside, along = 0.0)
        if (depth <= 0 && aside < OVER_BELOW) contacts -= other.userId
        return shove
    }

    /** How far they are inside of each other, 0 when they don't touch. */
    private fun Contact.depthOf(own: OwnDrive, other: OtherDrive): Double {
        val sideways = other.state.x - own.state.x
        val along = other.state.place - own.state.place
        val length = (own.values.length + other.values.length) / 2
        val isBeside = if (isAlong) abs(sideways) < CAR_WIDTH else abs(along) < length
        if (!isBeside) return 0.0
        return (if (isAlong) length - side * along else CAR_WIDTH - side * sideways).coerceAtLeast(0.0)
    }

    /** Away from the other car, the heavier one gets less of it. */
    private fun Contact.shoveOf(own: OwnDrive, other: OtherDrive, depth: Double, seconds: Double): Double {
        val share = other.values.weight / (own.values.weight + other.values.weight)
        val closing = side * if (isAlong) own.state.speed - other.state.speed else own.state.sideways - other.state.sideways
        val slower = closing.coerceAtLeast(0.0) * shareAfter(seconds, SAME_SPEED_SECONDS)
        return -side * share * (slower + minOf(depth, FARTHEST_ASIDE) * PRESSED_APART * seconds)
    }

    private fun shareAfter(seconds: Double, lasts: Double): Double = 1 - exp(-seconds / lasts)
}

/** Whether the result counts it, as on the server. [isOnlyApart]: it only got two cars out of each other. */
fun isRealRam(sideways: Double, forward: Double, isOnlyApart: Boolean): Boolean = !isOnlyApart && abs(sideways) + forward >= REAL_RAM
