package org.lerchenflo.schneaggchatv3mp.games.domain.sound

import org.lerchenflo.schneaggchatv3mp.games.domain.music.SAMPLE_RATE
import org.lerchenflo.schneaggchatv3mp.games.domain.music.softClipped
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.random.Random

private const val SEMITONES_PER_OCTAVE = 12.0

/** Without these a part would begin and end with a click. */
private const val FADE_IN_SECONDS = 0.003
private const val FADE_OUT_SECONDS = 0.008

/** Loud parts that come together still fit. */
private const val GAIN = 0.85

/** Share of a turn in which a pulse is up, and how far it goes: it would sound louder than a triangle otherwise. */
private const val PULSE_WIDTH = 0.25
private const val PULSE_HEIGHT = 0.6

/**
 * Computes a [GameSound] as 16-bit samples for one loudspeaker, [raisedBy] semitones higher than it is written.
 * Takes some milliseconds, so not for the main thread.
 * Keywords: sound, effect, render, samples, generate, pcm
 */
internal fun samplesOf(sound: GameSound, raisedBy: Int): ShortArray {
    val mix = DoubleArray(samplesIn(sound.parts.maxOf { it.startsAt + it.length }))
    sound.parts.forEach { part ->
        when (part) {
            is Beep -> part.addTo(mix, higher = 2.0.pow(raisedBy / SEMITONES_PER_OCTAVE))
            is Hiss -> part.addTo(mix)
        }
    }
    return ShortArray(mix.size) { (softClipped(mix[it] * GAIN) * Short.MAX_VALUE).toInt().toShort() }
}

private fun samplesIn(seconds: Double): Int = (seconds * SAMPLE_RATE).toInt()

private fun Beep.addTo(mix: DoubleArray, higher: Double) {
    var turns = 0.0
    forEachSampleIn(mix) { index, progress, envelope ->
        turns += from * higher * (to / from).pow(progress.pow(bend)) / SAMPLE_RATE
        mix[index] += waveAt(turns % 1) * envelope
    }
}

/**
 * Gives the height of the wave at a part of its turn, 0 to 1.
 * Keywords: wave, pulse, square, triangle, phase
 */
private fun Beep.waveAt(phase: Double): Double = when (form) {
    BeepForm.PULSE -> if (phase < PULSE_WIDTH) PULSE_HEIGHT else -PULSE_HEIGHT
    BeepForm.TRIANGLE -> 4 * abs(phase - 0.5) - 1
}

private fun Hiss.addTo(mix: DoubleArray) {
    // The same noise every time, so a sound never differs
    val random = Random(seed = 4)
    var low = 0.0
    var lower = 0.0
    forEachSampleIn(mix) { index, progress, envelope ->
        val openness = 1 - exp(-2 * PI * from * (to / from).pow(progress) / SAMPLE_RATE)
        low += openness * (random.nextDouble(-1.0, 1.0) - low)
        lower += openness * (low - lower)
        mix[index] += lower * envelope
    }
}

/**
 * Goes through the samples of a part: [onSample] gets the place in the [mix], the progress from 0 to 1 and the loudness there.
 * Keywords: samples, envelope, fade, loudness, loop
 */
private inline fun SoundPart.forEachSampleIn(mix: DoubleArray, onSample: (index: Int, progress: Double, envelope: Double) -> Unit) {
    val start = samplesIn(startsAt)
    val size = minOf(samplesIn(length), mix.size - start)
    for (sample in 0 until size) {
        val seconds = sample.toDouble() / SAMPLE_RATE
        val fadeIn = (seconds / FADE_IN_SECONDS).coerceAtMost(1.0)
        val fadeOut = ((size - sample) / (SAMPLE_RATE * FADE_OUT_SECONDS)).coerceAtMost(1.0)
        onSample(start + sample, sample.toDouble() / size, loudness * fadeIn * fadeOut * exp(-seconds / fade))
    }
}
