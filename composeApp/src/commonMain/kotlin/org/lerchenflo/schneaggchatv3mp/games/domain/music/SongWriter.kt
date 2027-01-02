package org.lerchenflo.schneaggchatv3mp.games.domain.music

import kotlin.math.pow

private const val OCTAVE = 12
private const val STEPS_PER_BEAT = 4
private const val BARS_PER_PART = 4

/** Semitones; a slide over more sounds like a siren. */
private const val MAX_GLIDE = 7

/**
 * Collects the notes of a [Song]. Bars count from 0, steps are sixteenth notes within a bar, loudness and strength go from 0 to 1.
 *
 * Notes are written as name and octave ("F#4"), a chord as its notes ("E3 G3 B3"), a melody as "note:steps" ("E4:3 -:1", - is a rest,
 * | only separates the bars for the reader). Everything is played [transposedBy] semitones higher, except the toms.
 */
class SongWriter(private val beatsPerMinute: Int, private val barCount: Int, private val gain: Double, private val transposedBy: Int = 0, private val swing: Double = 0.0) {
    private val notes = LinkedHashMap<Pair<Instrument, Double>, MutableList<Note>>()

    /**
     * Gives the finished song with the notes of each voice in order of time.
     * Keywords: song, build, finish, notes, voices, music
     */
    fun toSong() = Song(
        beatsPerMinute = beatsPerMinute,
        barCount = barCount,
        gain = gain,
        swing = swing,
        voices = notes.map { (voice, notes) -> Voice(voice.first, loudness = voice.second, notes.sortedBy { it.start }) },
    )

    /**
     * Plays a tune from [bar] on, [raisedBy] semitones higher than written. [hold] is the share of each note that sounds, the rest is a gap.
     * A [Tone.LEAD] slides from one note to the next.
     * Keywords: melody, tune, notes, lead, play, slide
     */
    fun melody(tone: Tone, loudness: Double, bar: Int, melody: String, raisedBy: Int = 0, hold: Double = 0.9) {
        var previousPitch: Int? = null
        melodyStepsOf(melody).forEach { step ->
            if (step.pitch != null) {
                val glideFrom = previousPitch?.takeIf { tone == Tone.LEAD }?.let { (it - step.pitch).coerceIn(-MAX_GLIDE, MAX_GLIDE) } ?: 0
                add(tone, loudness, bar, step.start, Sound(pitch = step.pitch + raisedBy, length = step.length * hold, glideFrom = glideFrom))
            }
            previousPitch = step.pitch
        }
    }

    /**
     * Plays a tune on all layers of a drop: in front, an octave lower, and with the [chords] (one per bar) under every note.
     * Keywords: melody, lead, layers, drop, chords, loud
     */
    fun layeredMelody(bar: Int, chords: List<String>, melody: String) {
        melody(Tone.LEAD, 0.40, bar, melody, hold = 0.88)
        melody(Tone.LOW_LEAD, 0.20, bar, melody, raisedBy = -OCTAVE, hold = 0.8)
        chordsUnderMelody(0.15, bar, chords, melody, hold = 0.85)
    }

    /**
     * Hits the chord of each bar together with every note of the [melody], so the melody gets full and heavy.
     * Keywords: chords, melody, accent, drop, harmony
     */
    fun chordsUnderMelody(loudness: Double, bar: Int, chords: List<String>, melody: String, hold: Double) {
        melodyStepsOf(melody).filter { it.pitch != null }.forEach { step ->
            pitchesOf(chords[step.start / STEPS_PER_BAR]).forEach { add(Tone.CHORD, loudness, bar, step.start, Sound(pitch = it, length = step.length * hold)) }
        }
    }

    /**
     * Plays one chord per bar, at each of the [steps] and [length] steps long.
     * Keywords: chords, harmony, pad, progression, play
     */
    fun chords(tone: Tone, loudness: Double, bar: Int, chords: List<String>, steps: Iterable<Int> = listOf(0), length: Double = 15.5) {
        chords.forEachIndexed { index, chord ->
            steps.forEach { step -> pitchesOf(chord).forEach { add(tone, loudness, bar + index, step, Sound(pitch = it, length = length)) } }
        }
    }

    /**
     * Plays one [roots] note per bar in the rhythm of [pattern]: step to the semitones above the root.
     * Keywords: bass, bassline, rhythm, pattern, root
     */
    fun bass(loudness: Double, bar: Int, roots: List<String>, pattern: List<Pair<Int, Int>>, tone: Tone = Tone.BASS, length: Double = 0.85) {
        roots.forEachIndexed { index, root ->
            pattern.forEach { (step, raisedBy) -> add(tone, loudness, bar + index, step, Sound(pitch = pitchOf(root) + raisedBy, length = length)) }
        }
    }

    /**
     * Plays the notes of each bar's chord one after the other, one per step. [order] holds their places in the chord, the one after the last is the first an octave up.
     * Keywords: arpeggio, chord, broken, sixteenth, pattern
     */
    fun arpeggio(loudness: Double, bar: Int, chords: List<String>, order: List<Int>) {
        chords.forEachIndexed { index, chord ->
            val pitches = pitchesOf(chord).let { it + (it.first() + OCTAVE) }
            repeat(STEPS_PER_BAR) { step ->
                val strength = if (step % STEPS_PER_BEAT == 0) 0.78 else 0.44
                add(Tone.ARPEGGIO, loudness, bar + index, step, Sound(pitch = pitches[order[step % order.size]], length = 0.8, strength = strength))
            }
        }
    }

    /**
     * Picks single notes out of each bar's chord: [pattern] holds the step and the place of the note in the chord.
     * Keywords: pick, chord, broken, accompaniment, pattern
     */
    fun pickedChords(tone: Tone, loudness: Double, bar: Int, chords: List<String>, pattern: List<Pair<Int, Int>>, length: Double = 2.0) {
        chords.forEachIndexed { index, chord ->
            pattern.forEach { (step, place) -> add(tone, loudness, bar + index, step, Sound(pitch = pitchesOf(chord)[place], length = length)) }
        }
    }

    /**
     * Lets the bass growl once from [step] on for [length] steps, opening and closing [swings] times.
     * Keywords: growl, bass, wobble, dubstep, answer
     */
    fun growl(loudness: Double, bar: Int, step: Int, note: String, length: Int, swings: Int) =
        add(Tone.GROWL, loudness, bar, step, Sound(pitch = pitchOf(note), length = length * 0.92, swings = swings))

    /**
     * Hits a drum at the same [steps] of [bars] bars.
     * Keywords: drum, beat, rhythm, hit, hat, clap
     */
    fun drum(drum: Drum, loudness: Double, bar: Int, steps: Iterable<Int>, bars: Int = BARS_PER_PART) =
        repeat(bars) { index -> steps.forEach { add(drum, loudness, bar + index, it, Sound()) } }

    /**
     * Hits a [Drum.HARD_KICK] on every beat with the [roots] note of its bar. The last beat is left out for the [fill].
     * Keywords: kick, hardstyle, beat, bass, drum
     */
    fun hardKicks(loudness: Double, bar: Int, roots: List<String>) = roots.forEachIndexed { index, root ->
        beats(isLastBar = index == roots.lastIndex).forEach { add(Drum.HARD_KICK, loudness, bar + index, it, Sound(pitch = pitchOf(root))) }
    }

    /**
     * Plays four bars of dance beat: impact, kick on every beat, clap, hats and a fill at the end.
     * Keywords: drums, beat, dance, drop, kick, house
     */
    fun danceBeat(bar: Int) {
        repeat(BARS_PER_PART) { drum(Drum.KICK, 0.62, bar + it, beats(isLastBar = it == BARS_PER_PART - 1), bars = 1) }
        drum(Drum.CLAP, 0.50, bar, listOf(4, 12))
        drum(Drum.OPEN_HAT, 0.30, bar, listOf(2, 6, 10, 14))
        drum(Drum.HAT, 0.16, bar, listOf(0, 1, 3, 4, 5, 7, 8, 9, 11, 12, 13, 15))
        impact(bar, boomLoudness = 0.45)
        fill(bar + BARS_PER_PART - 1)
    }

    /**
     * Starts a drop with a crash and a deep boom.
     * Keywords: impact, drop, crash, boom, start
     */
    fun impact(bar: Int, boomLoudness: Double) {
        add(Drum.CRASH, 0.30, bar, 0, Sound())
        add(Drum.BOOM, boomLoudness, bar, 0, Sound())
    }

    /**
     * Leads from [bar] over to the next part with toms and snares.
     * Keywords: fill, drums, toms, transition, snare
     */
    fun fill(bar: Int) {
        listOf(12 to "A3", 13 to "A3", 14 to "E3", 15 to "C3").forEach { (step, note) -> addAsWritten(Drum.TOM, 0.50, bar, step, Sound(pitch = pitchOf(note))) }
        listOf(10 to 0.56, 13 to 0.78, 14 to 0.89, 15 to 1.0).forEach { (step, strength) -> add(Drum.SNARE, 0.38, bar, step, Sound(strength = strength)) }
        add(Drum.SWELL, 0.30, bar, 8, Sound(length = 8.0))
    }

    /**
     * Builds up to a drop: the chords (one per bar) open up, the snares get denser, and the last half bar is almost silent.
     * Keywords: build, tension, riser, snare, roll, drop
     */
    fun buildUp(bar: Int, chords: List<String>) {
        val silenceStart = chords.size * STEPS_PER_BAR - STEPS_PER_BAR / 2
        (0 until silenceStart step 2).forEach { step ->
            val brightness = 0.28 + 0.72 * (step.toDouble() / silenceStart).pow(1.5)
            pitchesOf(chords[step / STEPS_PER_BAR]).forEach { add(Tone.CHORD, 0.12, bar, step, Sound(pitch = it, length = 1.3, brightness = brightness)) }
        }
        add(Drum.RISER, 0.36, bar, 0, Sound(length = silenceStart.toDouble()))
        snareRoll(bar, stepCount = silenceStart)
        add(Drum.SWELL, 0.40, bar, silenceStart, Sound(length = 8.0))
        listOf(4, 6).forEach { add(Drum.SNARE, 0.50, bar, silenceStart + it, Sound()) }
    }

    /**
     * Plays snares that get louder and come faster towards the end.
     * Keywords: snare, roll, build, faster, drum
     */
    private fun snareRoll(bar: Int, stepCount: Int) {
        var step = 0
        while (step < stepCount) {
            val progress = step.toDouble() / stepCount
            add(Drum.SNARE, 0.36, bar, step, Sound(strength = 0.22 + 0.78 * progress))
            step += if (progress < 0.5) 4 else if (progress < 0.78) 2 else 1
        }
    }

    /**
     * Transposes the sound and keeps it above the lowest pitch of the instrument.
     * Keywords: add, note, transpose, octave, voice
     */
    private fun add(instrument: Instrument, loudness: Double, bar: Int, step: Int, sound: Sound) {
        val transposed = if (sound.pitch == 0) 0 else sound.pitch + transposedBy
        val pitch = if (transposed < instrument.lowestPitch) transposed + OCTAVE else transposed
        addAsWritten(instrument, loudness, bar, step, sound.copy(pitch = pitch))
    }

    /**
     * Adds a note without changing its pitch.
     * Keywords: add, note, voice, start, step
     */
    private fun addAsWritten(instrument: Instrument, loudness: Double, bar: Int, step: Int, sound: Sound) {
        notes.getOrPut(instrument to loudness) { mutableListOf() } += Note(start = bar * STEPS_PER_BAR + step, sound = sound)
    }
}

/**
 * The steps of the four beats of a bar, without the fourth in the last bar before a new part.
 * Keywords: beats, steps, bar, kick
 */
private fun beats(isLastBar: Boolean) = if (isLastBar) listOf(0, 4, 8) else listOf(0, 4, 8, 12)

/** One entry of a written melody; [pitch] is null for a rest, [start] counts from the beginning of the melody. */
private class MelodyStep(val start: Int, val pitch: Int?, val length: Int)

/**
 * Reads a melody written as "E4:3 -:1 | ...". Fails when it doesn't end with a full bar, which is always a slip of the pen.
 * Keywords: parse, melody, text, notes, steps
 */
private fun melodyStepsOf(melody: String): List<MelodyStep> {
    var start = 0
    val steps = melody.split(' ').filter { it.isNotEmpty() && it != "|" }.map { entry ->
        val (note, length) = entry.split(':')
        MelodyStep(start, pitch = if (note == "-") null else pitchOf(note), length = length.toInt()).also { start += it.length }
    }
    require(start % STEPS_PER_BAR == 0) { "Melody ends after $start steps, in the middle of a bar: $melody" }
    return steps
}

private val NOTE_NAMES = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")

/**
 * Gives the MIDI number of a note like "F#4" (A4 = 69).
 * Keywords: note, pitch, midi, number, name
 */
private fun pitchOf(note: String): Int = NOTE_NAMES.indexOf(note.dropLast(1)) + OCTAVE * (note.last().digitToInt() + 1)

/**
 * Gives the MIDI numbers of a chord like "E3 G3 B3".
 * Keywords: chord, notes, pitches, midi
 */
private fun pitchesOf(chord: String): List<Int> = chord.split(' ').map(::pitchOf)
