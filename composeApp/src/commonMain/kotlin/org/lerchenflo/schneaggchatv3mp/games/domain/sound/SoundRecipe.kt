package org.lerchenflo.schneaggchatv3mp.games.domain.sound

/** PULSE is the sharp one of old consoles, TRIANGLE the dull one. */
internal enum class BeepForm { PULSE, TRIANGLE }

/** One layer of a sound effect, a [SoundGenerator] adds them up. All times in seconds, a third of the loudness is left after [fade]. */
internal sealed interface SoundPart {
    val startsAt: Double
    val length: Double
    val loudness: Double
    val fade: Double
}

/** A tone on its way from one frequency to another, in hertz. With a [bend] below 1 it is faster at the beginning. */
internal class Beep(
    val form: BeepForm,
    val from: Double,
    val to: Double = from,
    override val length: Double,
    override val loudness: Double,
    override val fade: Double,
    override val startsAt: Double = 0.0,
    val bend: Double = 1.0,
) : SoundPart

/** Noise that gets duller: only what is below the cutoff in hertz is left, and that goes [from] one [to] another. */
internal class Hiss(
    val from: Double,
    val to: Double,
    override val length: Double,
    override val loudness: Double,
    override val fade: Double,
    override val startsAt: Double = 0.0,
) : SoundPart
