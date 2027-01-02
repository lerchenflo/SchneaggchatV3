package org.lerchenflo.schneaggchatv3mp.games.domain.music

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** Samples per second of all music. */
internal const val SAMPLE_RATE = 44_100

/** The sound of one note in stereo, about -1 to 1. */
internal class StereoSamples(val left: FloatArray, val right: FloatArray) {
    val size: Int get() = left.size
}

/** Filter, envelope and pitch change slowly, every 16th sample is enough for them. */
private const val CONTROL_INTERVAL = 16

/** The sound is made with more samples than needed: distortion adds tones above the audible ones, they would come back as hiss. */
private const val OVERSAMPLING = 2
private const val INNER_RATE = SAMPLE_RATE * OVERSAMPLING

private const val CONCERT_PITCH = 69
private const val CONCERT_PITCH_HERTZ = 440.0
private const val SEMITONES_PER_OCTAVE = 12.0

/** Above this a [LowPass] takes nothing away that could be heard. */
private const val HIGHEST_CUTOFF = 15_000.0

/**
 * Gives the frequency in hertz of a MIDI number (69 = A4 = 440 Hz).
 * Keywords: pitch, midi, frequency, hertz, note
 */
internal fun frequencyOf(pitch: Int): Double = CONCERT_PITCH_HERTZ * semitones((pitch - CONCERT_PITCH).toDouble())

/**
 * Gives the factor a frequency is multiplied with to go up by [count] semitones.
 * Keywords: semitones, factor, frequency, interval, detune
 */
private fun semitones(count: Double): Double = 2.0.pow(count / SEMITONES_PER_OCTAVE)

/**
 * Gives how many samples per side a note has, with its fading out.
 * Keywords: note, length, samples, size, duration
 */
internal fun sizeOf(tone: Tone, sound: Sound, secondsPerStep: Double): Int =
    ((sound.length * secondsPerStep + tone.envelope.release) * SAMPLE_RATE).toInt()

/**
 * Computes the [sound] of a [Tone]: several detuned copies of a wave, through a closing filter and a soft distortion.
 * One generator makes one note, [SongRenderer] uses the result again wherever the same note comes back.
 */
internal class ToneGenerator(private val tone: Tone, private val sound: Sound, secondsPerStep: Double) {
    private val size = sizeOf(tone, sound, secondsPerStep)
    private val heldSeconds = sound.length * secondsPerStep
    private val frequency = frequencyOf(sound.pitch)
    private val copies = WaveCopies(tone, frequency)
    private val partials = PartialSum(tone.partials, frequency)
    private val isBass = tone == Tone.BASS || tone == Tone.GROWL

    // A bass keeps its overtones with one filter, the others get two in a row
    private val leftFilters = tone.lowPass?.let { filtersFor(it) }.orEmpty()
    private val rightFilters = tone.lowPass?.let { filtersFor(it) }.orEmpty()
    private val leftHalving = RateHalving()
    private val rightHalving = RateHalving()

    private var bend = 1.0
    private var opening = 0.0
    private var filterSpeed = 0.0
    private var level = 0.0
    private var bassPhase = 0.0

    /**
     * Computes the whole note including its fading out.
     * Keywords: render, tone, note, samples, synthesizer
     */
    fun render(): StereoSamples {
        val samples = StereoSamples(FloatArray(size), FloatArray(size))
        for (index in 0 until size) {
            val seconds = index.toDouble() / SAMPLE_RATE
            if (index % CONTROL_INTERVAL == 0) updateControls(seconds)
            repeat(OVERSAMPLING) { addInnerSample(seconds) }
            val loudness = loudnessAt(seconds)
            samples.left[index] = (leftHalving.result() * loudness).toFloat()
            samples.right[index] = (rightHalving.result() * loudness).toFloat()
        }
        return samples
    }

    private fun filtersFor(lowPass: LowPass) = List(if (isBass) 1 else 2) { LowPassFilter(damping = if (it == 0) lowPass.damping else SECOND_DAMPING) }

    /**
     * Sets pitch bend, filter and loudness for the next samples.
     * Keywords: control, envelope, filter, glide, vibrato
     */
    private fun updateControls(seconds: Double) {
        bend = bendAt(seconds)
        level = tone.envelope.run { heldLoudness + (1 - heldLoudness) * exp(-(seconds - attack) / decay) }
        partials.fadeTo(seconds)
        val lowPass = tone.lowPass ?: return
        opening = if (tone == Tone.GROWL) swingAt(seconds) else exp(-seconds / lowPass.decay)
        val cutoff = (lowPass.base + lowPass.opening * opening * (0.4 + 0.6 * sound.strength)) * sound.brightness * sound.brightness + frequency * 0.8
        filterSpeed = 2 * sin(PI * cutoff.coerceAtMost(HIGHEST_CUTOFF) / (2 * INNER_RATE))
    }

    /**
     * Gives the factor on the frequency: a [Tone.LEAD] slides in and trembles a little when it is held long.
     * Keywords: bend, glide, slide, vibrato, pitch
     */
    private fun bendAt(seconds: Double): Double {
        if (tone != Tone.LEAD) return 1.0
        val glide = if (sound.glideFrom == 0) 1.0 else semitones(sound.glideFrom * exp(-seconds / GLIDE_SECONDS))
        val vibrato = if (seconds > VIBRATO_START_SECONDS) 1 + 0.006 * Sine.at(VIBRATO_HERTZ * seconds) else 1.0
        return glide * vibrato
    }

    /**
     * Gives how far a growl is open, 0 to 1, over its swings.
     * Keywords: growl, swing, wobble, filter, opening
     */
    private fun swingAt(seconds: Double): Double = (0.5 - 0.5 * Sine.at(sound.swings * seconds / heldSeconds + 0.25)).pow(1.3)

    /**
     * Gives the loudness while the note starts, is held and fades out.
     * Keywords: loudness, envelope, attack, release, fade
     */
    private fun loudnessAt(seconds: Double): Double {
        val held = if (seconds < tone.envelope.attack) seconds / tone.envelope.attack else level
        return if (seconds > heldSeconds) held * (1 - (seconds - heldSeconds) / tone.envelope.release) else held
    }

    private fun addInnerSample(seconds: Double) {
        when (tone.wave) {
            Wave.PARTIALS -> return addToBothSides(shaped(partials.sampleAt(seconds), leftFilters))
            Wave.BELL -> copies.ring(frequency, seconds)
            else -> copies.advance(bend, opening)
        }
        if (isBass) bassPhase += frequency * bend / INNER_RATE
        leftHalving.add(shaped(copies.left, leftFilters))
        rightHalving.add(shaped(copies.right, rightFilters))
    }

    private fun addToBothSides(sample: Double) {
        leftHalving.add(sample)
        rightHalving.add(sample)
    }

    /**
     * Filters and distorts one sample; a bass gets its clean deep tone back afterwards.
     * Keywords: filter, distort, drive, bass, shape
     */
    private fun shaped(sample: Double, filters: List<LowPassFilter>): Double {
        var filtered = sample
        for (index in filters.indices) filtered = filters[index].next(filtered, filterSpeed)
        val driven = softClipped(filtered * tone.drive * 0.7)
        return if (isBass) driven * 0.75 + 0.6 * Sine.at(bassPhase) else driven
    }

    private companion object {
        const val SECOND_DAMPING = 1.2
        const val GLIDE_SECONDS = 0.018
        const val VIBRATO_START_SECONDS = 0.2
        const val VIBRATO_HERTZ = 5.8
    }
}

/**
 * Rounds off samples above 1 instead of cutting them, a fast replacement of tanh.
 * Keywords: clip, distortion, saturate, tanh, limit
 */
internal fun softClipped(sample: Double): Double = when {
    sample > 3 -> 1.0
    sample < -3 -> -1.0
    else -> sample * (27 + sample * sample) / (27 + 9 * sample * sample)
}

/** The detuned copies of a [Tone]'s wave, for the octave above too. [left] and [right] are their sum after each step. */
private class WaveCopies(private val tone: Tone, frequency: Double) {
    private val octaves = if (tone.octave > 0) 2 else 1
    private val count = octaves * tone.copies
    private val phases = DoubleArray(count) { ((it / tone.copies * 7 + it % tone.copies) * 0.381 + 0.13) % 1 }
    private val steps = DoubleArray(count) { frequency * (it / tone.copies + 1) * semitones(tone.detune * spreadOf(it)) / INNER_RATE }
    private val leftGains = DoubleArray(count) { gainOf(it) * (1 - panOf(it)) }
    private val rightGains = DoubleArray(count) { gainOf(it) * (1 + panOf(it)) }

    var left = 0.0
        private set
    var right = 0.0
        private set

    /** Place of a copy between the lowest (-1) and the highest (1). */
    private fun spreadOf(index: Int): Double = if (tone.copies > 1) 2.0 * (index % tone.copies) / (tone.copies - 1) - 1 else 0.0

    private fun panOf(index: Int): Double = spreadOf(index) * tone.width * (if (index % tone.copies % 2 == 1) -1 else 1)

    private fun gainOf(index: Int): Double = (if (index >= tone.copies) tone.octave else 1.0) / sqrt(tone.copies.toDouble())

    /**
     * Moves every copy on by one sample, [bend] changes their frequency, [opening] makes a growl harsher.
     * Keywords: oscillator, advance, phase, wave, sample
     */
    fun advance(bend: Double, opening: Double) {
        left = 0.0
        right = 0.0
        for (index in 0 until count) {
            val step = steps[index] * bend
            var phase = phases[index] + step
            if (phase >= 1) phase -= 1
            phases[index] = phase
            val sample = when (tone.wave) {
                Wave.SAW -> 2 * phase - 1 - edgeCorrection(phase, step)
                Wave.PULSE -> pulse(phase, step)
                else -> growl(phase, opening)
            }
            left += sample * leftGains[index]
            right += sample * rightGains[index]
        }
    }

    /**
     * Sets both sides to a bell [seconds] after it was hit.
     * Keywords: bell, chime, strike, overtones, sample
     */
    fun ring(frequency: Double, seconds: Double) {
        val turns = frequency * seconds
        val strike = 1.6 * exp(-seconds / 0.12) / (2 * PI)
        left = Sine.at(turns + strike * Sine.at(3.5 * turns)) + 0.3 * exp(-seconds / 0.2) * Sine.at(2 * turns)
        right = left
    }

    private fun pulse(phase: Double, step: Double): Double {
        val fallingEdge = if (phase >= PULSE_WIDTH) phase - PULSE_WIDTH else phase + 1 - PULSE_WIDTH
        return (if (phase < PULSE_WIDTH) 1.5 else -0.5) + edgeCorrection(phase, step) - edgeCorrection(fallingEdge, step)
    }

    private fun growl(phase: Double, opening: Double): Double =
        Sine.at(phase + ((1.2 + 3.2 * opening) * Sine.at(2 * phase) + 1.1 * opening * Sine.at(5 * phase)) / (2 * PI))

    /**
     * Rounds the jump of a wave at its edge (PolyBLEP), a hard jump would sound like hiss.
     * Keywords: polyblep, edge, aliasing, saw, pulse
     */
    private fun edgeCorrection(phase: Double, step: Double): Double = when {
        phase < step -> (phase / step).let { it + it - it * it - 1 }
        phase > 1 - step -> ((phase - 1) / step).let { it * it + it + it + 1 }
        else -> 0.0
    }

    private companion object {
        const val PULSE_WIDTH = 0.25
    }
}

/** The pure tones of a soft instrument added up. */
private class PartialSum(private val partials: List<Partial>, private val frequency: Double) {
    private val gains = DoubleArray(partials.size)

    /**
     * Sets how loud each tone still is after some [seconds].
     * Keywords: partials, overtones, decay, fade, loudness
     */
    fun fadeTo(seconds: Double) {
        for (index in gains.indices) gains[index] = partials[index].loudness * exp(-seconds / partials[index].decay)
    }

    /**
     * Gives the sum of all tones at a moment of the note.
     * Keywords: partials, sum, sine, additive, sample
     */
    fun sampleAt(seconds: Double): Double {
        var sum = 0.0
        for (index in gains.indices) sum += gains[index] * Sine.at(frequency * partials[index].multiple * seconds)
        return sum
    }
}

/** Lets low tones through. Less [damping] makes the tones around the cutoff louder. */
private class LowPassFilter(private val damping: Double) {
    private var low = 0.0
    private var band = 0.0

    /**
     * Filters the next sample, [speed] is 0 when closed and about 1 when fully open.
     * Keywords: filter, lowpass, cutoff, resonance, sample
     */
    fun next(sample: Double, speed: Double): Double {
        band += speed * (sample - low - damping * band)
        low += speed * band
        return low
    }
}

/** Takes the tones out that don't fit into half the sample rate. [result] is asked after every second [add]. */
private class RateHalving {
    private val recent = DoubleArray(SIZE)
    private var newest = 0

    fun add(sample: Double) {
        newest = (newest + SIZE - 1) and (SIZE - 1)
        recent[newest] = sample
    }

    fun result(): Double = 0.006 * (ago(0) + ago(10)) - 0.051 * (ago(2) + ago(8)) + 0.295 * (ago(4) + ago(6)) + 0.5 * ago(5)

    private fun ago(count: Int): Double = recent[(newest + count) and (SIZE - 1)]

    private companion object {
        /** A power of two, so the position wraps with a bit mask. */
        const val SIZE = 16
    }
}

/** Sine from a table, many times faster than computing it. */
private object Sine {
    private const val SIZE = 4096
    private val table = FloatArray(SIZE + 1) { sin(2 * PI * it / SIZE).toFloat() }

    /**
     * Gives the sine after a number of full [turns], not below 0.
     * Keywords: sine, table, wave, fast, turns
     */
    fun at(turns: Double): Double {
        val position = (turns - turns.toInt()).let { if (it < 0) it + 1 else it } * SIZE
        val index = position.toInt()
        return table[index] + (position - index) * (table[index + 1] - table[index])
    }
}
