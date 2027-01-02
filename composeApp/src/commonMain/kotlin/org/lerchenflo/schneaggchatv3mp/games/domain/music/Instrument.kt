package org.lerchenflo.schneaggchatv3mp.games.domain.music

/** What a [Voice] of a [Song] is played with: a [Tone] or a [Drum]. */
sealed interface Instrument {
    /** Deeper notes go up an octave, phone speakers don't play them. MIDI number. */
    val lowestPitch: Int
}

/** Deepest note a small speaker still gives something of: F1. */
private const val LOWEST_BASS_PITCH = 29

/** The basic form of the vibration a [Tone] starts from. */
enum class Wave { SAW, PULSE, BELL, GROWL, PARTIALS }

/** How a [Tone] rises and fades, in seconds; [heldLoudness] is what is left of it while the note is held. */
class Envelope(val attack: Double, val decay: Double, val heldLoudness: Double, val release: Double)

/** One pure tone in a soft instrument: [multiple] of the pitch, a third of it is left after [decay] seconds. */
class Partial(val multiple: Double, val loudness: Double, val decay: Double)

/** Takes the sharp overtones out of a [Tone]: open up to [base] + [opening] hertz at the start, then closing within [decay] seconds. */
class LowPass(val base: Double, val opening: Double, val decay: Double, val damping: Double)

/** Instruments with a pitch. The values were tuned by listening. */
enum class Tone(
    val wave: Wave,
    /** Copies played at the same time, spread over [detune] semitones and over [width] of the stereo picture. */
    val copies: Int,
    val detune: Double,
    val width: Double,
    /** Loudness of the same sound an octave higher. */
    val octave: Double,
    val envelope: Envelope,
    /** Null when nothing is filtered. */
    val lowPass: LowPass?,
    /** Share that goes into the room and into the echo. */
    val room: Double,
    val echo: Double,
    /** How much a kick pushes it down, 1 = silent for a moment. */
    val ducking: Double,
    val drive: Double,
    override val lowestPitch: Int = 0,
    /** What a tone of the form [Wave.PARTIALS] is made of. */
    val partials: List<Partial> = emptyList(),
) : Instrument {
    LEAD(Wave.SAW, copies = 7, detune = 0.26, width = 0.7, octave = 0.55, Envelope(0.002, 0.35, 0.85, 0.09), LowPass(5200.0, 7000.0, 0.25, 0.8), room = 0.42, echo = 0.28, ducking = 0.35, drive = 1.5),

    /** Supports the [LEAD] an octave lower. */
    LOW_LEAD(Wave.PULSE, copies = 3, detune = 0.10, width = 0.3, octave = 0.0, Envelope(0.002, 0.30, 0.80, 0.06), LowPass(2400.0, 3000.0, 0.20, 0.8), room = 0.15, echo = 0.10, ducking = 0.45, drive = 1.3),
    PLUCK(Wave.SAW, copies = 7, detune = 0.22, width = 0.9, octave = 0.45, Envelope(0.001, 0.15, 0.08, 0.16), LowPass(500.0, 10_500.0, 0.06, 0.55), room = 0.45, echo = 0.45, ducking = 0.35, drive = 1.5),
    CHIP(Wave.PULSE, copies = 2, detune = 0.06, width = 0.6, octave = 0.30, Envelope(0.002, 0.12, 0.60, 0.03), LowPass(7000.0, 3000.0, 0.10, 0.9), room = 0.20, echo = 0.25, ducking = 0.20, drive = 1.0),
    CHORD(Wave.SAW, copies = 7, detune = 0.30, width = 1.0, octave = 0.60, Envelope(0.002, 0.40, 0.70, 0.08), LowPass(3200.0, 7000.0, 0.16, 0.7), room = 0.40, echo = 0.08, ducking = 0.92, drive = 1.6),
    PAD(Wave.SAW, copies = 7, detune = 0.22, width = 1.0, octave = 0.25, Envelope(0.25, 1.0, 0.90, 0.45), LowPass(1700.0, 600.0, 1.0, 0.9), room = 0.60, echo = 0.0, ducking = 0.60, drive = 1.0),
    BASS(Wave.SAW, copies = 5, detune = 0.14, width = 0.3, octave = 0.50, Envelope(0.001, 0.11, 0.55, 0.02), LowPass(600.0, 6500.0, 0.06, 0.45), room = 0.03, echo = 0.0, ducking = 0.85, drive = 3.2, lowestPitch = LOWEST_BASS_PITCH),
    GROWL(Wave.GROWL, copies = 2, detune = 0.10, width = 0.5, octave = 0.0, Envelope(0.002, 1.0, 1.0, 0.02), LowPass(500.0, 6500.0, 0.0, 0.40), room = 0.12, echo = 0.0, ducking = 0.85, drive = 3.0, lowestPitch = LOWEST_BASS_PITCH),
    ARPEGGIO(Wave.PULSE, copies = 3, detune = 0.14, width = 1.0, octave = 0.20, Envelope(0.001, 0.07, 0.15, 0.06), LowPass(2600.0, 7500.0, 0.05, 0.6), room = 0.40, echo = 0.35, ducking = 0.50, drive = 1.0),
    BELL(Wave.BELL, copies = 1, detune = 0.0, width = 0.0, octave = 0.0, Envelope(0.001, 0.60, 0.05, 0.35), lowPass = null, room = 0.60, echo = 0.35, ducking = 0.20, drive = 1.0),
    MUSIC_BOX(SOFT_ENVELOPE, room = 0.35, echo = 0.33, listOf(Partial(1.0, 1.0, 1.1), Partial(2.0, 0.28, 0.6), Partial(3.01, 0.10, 0.3), Partial(5.4, 0.07, 0.10))),
    SOFT_KEYS(SOFT_ENVELOPE, room = 0.30, echo = 0.18, listOf(Partial(1.0, 1.0, 1.5), Partial(2.0, 0.22, 0.8), Partial(3.0, 0.07, 0.4), Partial(7.0, 0.03, 0.06))),
    SOFT_PAD(Envelope(0.7, 1.0, 1.0, 0.9), room = 0.50, echo = 0.0, listOf(Partial(0.997, 0.5, HELD), Partial(1.003, 0.5, HELD), Partial(2.0, 0.16, HELD), Partial(3.0, 0.05, HELD))),
    SOFT_BASS(Envelope(0.010, 1.0, 1.0, 0.08), room = 0.05, echo = 0.0, listOf(Partial(1.0, 1.0, 0.9), Partial(2.0, 0.35, 0.5), Partial(3.0, 0.12, 0.25)), lowestPitch = LOWEST_BASS_PITCH),
    ;

    /** A soft instrument: only pure tones, nothing detuned, distorted or pushed down by a kick. */
    constructor(envelope: Envelope, room: Double, echo: Double, partials: List<Partial>, lowestPitch: Int = 0) : this(
        Wave.PARTIALS, copies = 1, detune = 0.0, width = 0.0, octave = 0.0, envelope, lowPass = null, room, echo, ducking = 0.0, drive = 1.0, lowestPitch, partials,
    )
}

/** The fading is in the [Partial]s, here only the first and the last moment. */
private val SOFT_ENVELOPE = Envelope(attack = 0.005, decay = 1.0, heldLoudness = 1.0, release = 0.22)

/** Seconds of decay, so long that it is not heard. */
private const val HELD = 1000.0

/** Drums and noises. Only [HARD_KICK] and [TOM] have a pitch. */
enum class Drum(override val lowestPitch: Int = 0) : Instrument {
    KICK,

    /** Distorted, with the note of the bass in it. */
    HARD_KICK(lowestPitch = LOWEST_BASS_PITCH),
    SNARE,
    TOM,
    CLAP,
    HAT,
    OPEN_HAT,
    CRASH,

    /** Deep impact at a drop. */
    BOOM,

    /** Noise that gets louder and brighter over its whole length. */
    RISER,

    /** Like a [CRASH] played backwards. */
    SWELL,

    /** A brush over a snare drum, soft. */
    BRUSH,
}
