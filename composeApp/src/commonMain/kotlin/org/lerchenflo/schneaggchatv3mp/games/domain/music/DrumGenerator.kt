package org.lerchenflo.schneaggchatv3mp.games.domain.music

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

private const val LEFT = 0
private const val SIDES = 2

/** Share of a [Drum] that goes into the room. */
internal val Drum.room: Double
    get() = when (this) {
        Drum.KICK -> 0.0
        Drum.HARD_KICK -> 0.02
        Drum.HAT, Drum.OPEN_HAT, Drum.SWELL, Drum.BRUSH -> 0.12
        Drum.TOM -> 0.25
        Drum.SNARE, Drum.CRASH, Drum.RISER -> 0.30
        Drum.CLAP -> 0.35
        Drum.BOOM -> 0.50
    }

internal val Drum.isKick: Boolean get() = this == Drum.KICK || this == Drum.HARD_KICK

/**
 * Gives how strongly a kick pushes the other instruments down [seconds] after it was hit, 1 = fully. This pumping is typical for dance music.
 * Keywords: kick, ducking, sidechain, pump, loudness
 */
internal fun Drum.pushAfter(seconds: Double): Double = when (this) {
    Drum.KICK -> (1 - seconds / 0.20).coerceAtLeast(0.0).pow(2)
    Drum.HARD_KICK -> (1 - seconds / 0.22).coerceAtLeast(0.0)
    else -> 0.0
}

/**
 * Gives how many samples per side a hit has.
 * Keywords: drum, length, samples, size, duration
 */
internal fun sizeOf(drum: Drum, sound: Sound, secondsPerStep: Double): Int {
    val seconds = when (drum) {
        Drum.CRASH -> 2.2
        Drum.BOOM -> 1.6
        Drum.RISER, Drum.SWELL -> sound.length * secondsPerStep
        else -> 0.5
    }
    return (seconds * SAMPLE_RATE).toInt()
}

/**
 * Computes one hit of a [drum] from falling tones and noise. Another [variant] has other noise, so a fast row of hits doesn't sound like a machine.
 */
internal class DrumGenerator(private val drum: Drum, sound: Sound, variant: Int, secondsPerStep: Double) {
    private val random = Random(drum.ordinal * 10 + variant)
    private val size = sizeOf(drum, sound, secondsPerStep)
    private val frequency = frequencyOf(sound.pitch)

    private var turn = 0.0
    private val noise = DoubleArray(SIDES)
    private val previousNoise = DoubleArray(SIDES)
    private val low = DoubleArray(SIDES)
    private val lower = DoubleArray(SIDES)

    /**
     * Computes the whole hit.
     * Keywords: render, drum, hit, noise, samples
     */
    fun render(): StereoSamples {
        val sides = Array(SIDES) { FloatArray(size) }
        for (index in 0 until size) {
            val seconds = index.toDouble() / SAMPLE_RATE
            turn += 2 * PI * hertzAt(seconds) / SAMPLE_RATE
            drawNoise()
            for (side in 0 until SIDES) sides[side][index] = sampleAt(seconds, progress = index.toDouble() / size, side).toFloat()
        }
        return StereoSamples(sides[0], sides[1])
    }

    /** The right side hears a part of the left noise of the moment before, that keeps the hit in the middle. */
    private fun drawNoise() {
        noise.copyInto(previousNoise)
        noise[0] = random.nextDouble(-1.0, 1.0)
        noise[1] = 0.65 * random.nextDouble(-1.0, 1.0) + 0.35 * noise[0]
    }

    /**
     * Gives the frequency of the tone in the hit, it falls fast from a high start.
     * Keywords: drum, frequency, falling, kick, tom
     */
    private fun hertzAt(seconds: Double): Double = when (drum) {
        Drum.KICK -> 50 + 260 * exp(-seconds / 0.014) + 50 * exp(-seconds / 0.05)
        Drum.HARD_KICK -> frequency + 420 * exp(-seconds / 0.012) + 80 * exp(-seconds / 0.05)
        Drum.SNARE -> 190 + 160 * exp(-seconds / 0.01)
        Drum.TOM -> frequency * (1 + 1.2 * exp(-seconds / 0.03))
        Drum.BOOM -> 38 + 70 * exp(-seconds / 0.12)
        else -> 0.0
    }

    private fun sampleAt(seconds: Double, progress: Double, side: Int): Double = when (drum) {
        Drum.KICK -> tanh(2 * sin(turn) * exp(-seconds / 0.10)) * cutAfter(0.22, seconds) + 0.35 * noise[LEFT] * exp(-seconds / 0.002)
        Drum.HARD_KICK -> hardKickAt(seconds, side)
        Drum.SNARE -> snareAt(seconds, side)
        Drum.TOM -> sin(turn) * exp(-seconds / 0.12) + 0.15 * noise[side] * exp(-seconds / 0.01)
        Drum.CLAP -> clapAt(seconds, side)
        Drum.HAT -> 0.5 * brightNoise(side) * exp(-seconds / 0.016)
        Drum.OPEN_HAT -> 0.5 * brightNoise(side) * exp(-seconds / 0.07)
        Drum.CRASH -> noiseAboveLow(side) * exp(-seconds / 0.55)
        Drum.BRUSH -> 0.5 * brightNoise(side) * exp(-seconds / 0.05) * (seconds / 0.02).coerceAtMost(1.0)
        Drum.BOOM -> tanh(1.8 * sin(turn)) * exp(-seconds / 0.45) + 1.6 * lowNoise(side, 0.08) * exp(-seconds / 0.3)
        Drum.SWELL -> noiseAboveLow(side) * progress.pow(4)
        Drum.RISER -> riserAt(progress, side)
    }

    private fun hardKickAt(seconds: Double, side: Int): Double {
        val body = tanh(7 * (sin(turn) + 0.3 * sin(2 * turn) + 0.12 * sin(3 * turn)) * exp(-seconds / 0.15))
        low[side] += 0.6 * (body - low[side])
        return low[side] * cutAfter(0.28, seconds) + 0.3 * noise[LEFT] * exp(-seconds / 0.002)
    }

    private fun snareAt(seconds: Double, side: Int): Double {
        low[side] += 0.6 * (brightNoise(side) - low[side])
        return 0.8 * sin(turn) * exp(-seconds / 0.055) + (low[side] + 0.35 * noise[side]) * exp(-seconds / 0.10)
    }

    /** Three very short claps and then a longer one, like several hands. */
    private fun clapAt(seconds: Double, side: Int): Double {
        val loudness = if (seconds < 0.03) exp(-(seconds % 0.01) / 0.004) else exp(-(seconds - 0.03) / 0.09)
        return 2.1 * bandNoise(side, openness = 0.45, lowCut = 0.12) * loudness
    }

    private fun riserAt(progress: Double, side: Int): Double {
        val openness = 0.05 + 0.6 * progress * progress
        return 1.5 * bandNoise(side, openness, lowCut = openness * 0.35) * progress * progress
    }

    private fun brightNoise(side: Int): Double = noise[side] - previousNoise[side]

    private fun lowNoise(side: Int, openness: Double): Double {
        low[side] += openness * (noise[side] - low[side])
        return low[side]
    }

    private fun noiseAboveLow(side: Int): Double = noise[side] - lowNoise(side, 0.4)

    /**
     * Gives noise without its highest and its lowest part.
     * Keywords: noise, band, filter, clap, riser
     */
    private fun bandNoise(side: Int, openness: Double, lowCut: Double): Double {
        lower[side] += lowCut * (lowNoise(side, openness) - lower[side])
        return low[side] - lower[side]
    }

    /** Keeps the loudness until [end] and then fades out in a moment. */
    private fun cutAfter(end: Double, seconds: Double): Double = if (seconds < end) 1.0 else exp(-(seconds - end) / 0.02)
}
