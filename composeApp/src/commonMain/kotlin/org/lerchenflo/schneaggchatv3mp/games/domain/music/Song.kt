package org.lerchenflo.schneaggchatv3mp.games.domain.music

/** Sixteenth notes in a bar, the smallest step of a [Song]. */
const val STEPS_PER_BAR = 16

/**
 * A looping piece of music as notes, written with a [SongWriter]. It holds no sound, that is computed from it on the device by a [SongRenderer].
 *
 * [gain] makes songs of a kind equally loud, it has to be measured once per song. [swing]: how many sixteenth notes late the second
 * half of each beat comes, 0 is straight, 2/3 is the swing of jazz.
 */
class Song(val beatsPerMinute: Int, val barCount: Int, val gain: Double, val swing: Double, val voices: List<Voice>)

/** All notes one [Instrument] plays with the same [loudness] (1 = full). */
class Voice(val instrument: Instrument, val loudness: Double, val notes: List<Note>)

/** A [Sound] and when it starts, in sixteenth notes from the beginning of the [Song]. */
class Note(val start: Int, val sound: Sound)

/**
 * How one note sounds, no matter when. Equal sounds of an [Instrument] only have to be computed once.
 *
 * [pitch] is the MIDI number (69 = A4), 0 for drums without a pitch. [length] is in sixteenth notes, [strength] from 0 to 1.
 * [glideFrom]: semitones above the pitch the note slides in from. [brightness]: how far the filter is open, 1 = as the instrument has it.
 * [swings]: how often a [Tone.GROWL] opens and closes.
 */
data class Sound(
    val pitch: Int = 0,
    val length: Double = 1.0,
    val strength: Double = 1.0,
    val glideFrom: Int = 0,
    val brightness: Double = 1.0,
    val swings: Int = 0,
)
