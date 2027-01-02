package org.lerchenflo.schneaggchatv3mp.games.domain.music

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sign
import kotlin.math.tanh

/** Repeats the sound after [delay] samples, each time on the other side and more quietly. [left] and [right] are heard after [next]. */
internal class SideToSideEcho(private val delay: Int) {
    private val leftMemory = DoubleArray(delay)
    private val rightMemory = DoubleArray(delay)
    private var position = 0
    private var fromRight = 0.0
    private var fromLeft = 0.0

    var left = 0.0
        private set
    var right = 0.0
        private set

    /**
     * Takes in one sample per side and sets what comes back now.
     * Keywords: echo, delay, stereo, pingpong, sample
     */
    fun next(leftInput: Double, rightInput: Double) {
        left = leftMemory[position]
        right = rightMemory[position]
        fromRight += 0.5 * (right - fromRight)
        fromLeft += 0.5 * (left - fromLeft)
        leftMemory[position] = leftInput + fromRight * 0.45
        rightMemory[position] = rightInput * 0.6 + fromLeft * 0.45
        if (++position == delay) position = 0
    }
}

/** The reverberation of a room for one side. Another [widening] makes the two sides different, so the room sounds wide. */
internal class Room(widening: Int) {
    private val wayToWall = DelayLine(WAY_TO_WALL)
    private val combs = Array(COMB_DELAYS.size) { Comb(COMB_DELAYS[it] + widening * 29) }
    private val allPasses = Array(ALL_PASS_DELAYS.size) { AllPass(ALL_PASS_DELAYS[it] + widening * 23) }
    private var low = 0.0

    /**
     * Takes in one sample and gives the room's answer, without its bass: that would only blur.
     * Keywords: room, reverb, reverberation, hall, sample
     */
    fun next(input: Double): Double {
        val arrived = wayToWall.next(input * 0.16)
        var sum = 0.0
        for (index in combs.indices) combs[index].next(arrived).let { if (index % 2 == 0) sum += it else sum -= it }
        for (index in allPasses.indices) sum = allPasses[index].next(sum)
        low += 0.03 * (sum - low)
        return sum - low
    }

    private companion object {
        /** In samples; lengths without a common divisor, so the echoes never meet. */
        const val WAY_TO_WALL = 900
        val COMB_DELAYS = intArrayOf(1687, 1931, 2203, 2473, 1559, 1801, 2069, 2347)
        val ALL_PASS_DELAYS = intArrayOf(556, 441, 225)
    }
}

/** Gives every sample back [size] samples later. */
private class DelayLine(private val size: Int) {
    private val memory = DoubleArray(size)
    private var position = 0

    fun next(input: Double): Double {
        val delayed = memory[position]
        memory[position] = input
        if (++position == size) position = 0
        return delayed
    }
}

/** An echo that runs in a circle and loses its high tones with every turn. */
private class Comb(private val size: Int) {
    private val memory = DoubleArray(size)
    private var position = 0
    private var dull = 0.0

    fun next(input: Double): Double {
        val delayed = memory[position]
        dull += 0.55 * (delayed - dull)
        memory[position] = input + dull * 0.87
        if (++position == size) position = 0
        return delayed
    }
}

/** Blurs single echoes into an even sound without changing its color. */
private class AllPass(private val size: Int) {
    private val memory = DoubleArray(size)
    private var position = 0

    fun next(input: Double): Double {
        val delayed = memory[position]
        val stored = input + 0.55 * delayed
        memory[position] = stored
        if (++position == size) position = 0
        return delayed - 0.55 * stored
    }
}

/**
 * Turns the sound down shortly before a peak would distort. What comes out is [LOOK_AHEAD] samples (3 ms) late, as [left] and [right] after [next].
 */
internal class Limiter {
    private val leftAhead = DoubleArray(LOOK_AHEAD)
    private val rightAhead = DoubleArray(LOOK_AHEAD)
    private val allowedGains = DoubleArray(LOOK_AHEAD) { 1.0 }
    private var position = 0
    private var lowestGain = 1.0
    private var lowestLeavesIn = 0
    private var gain = 1.0

    var left = 0.0
        private set
    var right = 0.0
        private set

    /**
     * Takes in one sample per side and sets the ones that are heard now, never above 1.
     * Keywords: limiter, peak, loudness, clip, gain
     */
    fun next(leftInput: Double, rightInput: Double) {
        val leftDue = leftAhead[position]
        val rightDue = rightAhead[position]
        leftAhead[position] = leftInput
        rightAhead[position] = rightInput
        val peak = max(abs(leftInput), abs(rightInput))
        remember(allowedGain = if (peak > CEILING) CEILING / peak else 1.0)
        if (++position == LOOK_AHEAD) position = 0

        gain += (lowestGain - gain) * (if (lowestGain < gain) 0.05 else 0.0003)
        left = rounded(leftDue * gain)
        right = rounded(rightDue * gain)
    }

    /**
     * Keeps the lowest gain of the samples that are still ahead. Searches all of them only when the lowest one has passed.
     * Keywords: minimum, window, gain, peak, search
     */
    private fun remember(allowedGain: Double) {
        allowedGains[position] = allowedGain
        lowestLeavesIn--
        if (allowedGain <= lowestGain) {
            lowestGain = allowedGain
            lowestLeavesIn = LOOK_AHEAD
        } else if (lowestLeavesIn <= 0) {
            lowestGain = 1.0
            for (age in LOOK_AHEAD - 1 downTo 0) {
                val candidate = allowedGains[(position - age + LOOK_AHEAD) % LOOK_AHEAD]
                if (candidate <= lowestGain) {
                    lowestGain = candidate
                    lowestLeavesIn = LOOK_AHEAD - age
                }
            }
        }
    }

    private fun rounded(sample: Double): Double {
        val size = abs(sample)
        return if (size <= STRAIGHT_UNTIL) sample else sign(sample) * (STRAIGHT_UNTIL + ROUNDING * tanh((size - STRAIGHT_UNTIL) / ROUNDING))
    }

    private companion object {
        const val LOOK_AHEAD = 132
        const val CEILING = 1.15
        const val STRAIGHT_UNTIL = 0.65
        const val ROUNDING = 0.31
    }
}
