package org.lerchenflo.schneaggchatv3mp.games.domain.music

private const val SECONDS_PER_MINUTE = 60.0
private const val STEPS_PER_BEAT = 4
private const val DRUM_VARIANTS = 3

/** Echo and room of the last bars must already be there when the song starts, else the loop would have a gap. */
private const val LEAD_IN_BARS = 2

/**
 * Computes the sound of a [Song] bar by bar, much faster than it plays. The end runs over into the beginning, so it can be looped.
 *
 * Call [renderBar] exactly [Song.barCount] times from one thread. Equal notes are computed once ([ToneGenerator], [DrumGenerator])
 * and forgotten after their last use.
 */
class SongRenderer(private val song: Song) {
    private val secondsPerStep = SECONDS_PER_MINUTE / song.beatsPerMinute / STEPS_PER_BEAT
    private val samplesPerStep = secondsPerStep * SAMPLE_RATE

    /** Length of the whole loop in samples per side. */
    val sampleCount: Int = barStart(song.barCount)

    private val placedNotes = song.voices.flatMap(::placedNotesOf)
    private val kicks = placedNotes.filter { it.isKick }
    private val rendered = HashMap<Any, StereoSamples>()
    private val lastSamples: Map<Any, Int> = placedNotes.groupingBy { it.key }.fold(0) { last, note -> maxOf(last, note.start + note.size) }

    private val echo = SideToSideEcho(delay = (samplesPerStep * 3).toInt())
    private val leftRoom = Room(widening = 0)
    private val rightRoom = Room(widening = 1)
    private val limiter = Limiter()
    private var leftRumble = 0.0
    private var rightRumble = 0.0
    private var nextBar = 0

    /**
     * Computes the next bar as 16-bit samples, left and right by turns. The first call also computes the bars that lead in.
     * Keywords: render, song, bar, samples, pcm, music
     */
    fun renderBar(): ShortArray {
        check(nextBar < song.barCount) { "The song has only ${song.barCount} bars" }
        if (nextBar == 0) repeat(LEAD_IN_BARS) { mixBar(song.barCount - LEAD_IN_BARS + it) }
        val bar = nextBar++
        return mixBar(bar).also { forgetNotesAfter(bar) }
    }

    private fun barStart(bar: Int): Int = (bar * STEPS_PER_BAR * samplesPerStep + 0.5).toInt()

    private fun forgetNotesAfter(bar: Int) {
        rendered.keys.removeAll { lastSamples.getValue(it) <= barStart(bar + 1) }
    }

    /** A note at its place in the song. Equal [key]s have the same samples. */
    private inner class PlacedNote(
        val key: Any,
        val start: Int,
        val size: Int,
        val gain: Float,
        val room: Float,
        val echo: Float,
        val ducking: Float,
        val kick: Drum?,
        val render: () -> StereoSamples,
    ) {
        val isKick: Boolean get() = kick != null

        fun samples(): StereoSamples = rendered.getOrPut(key, render)
    }

    private fun placedNotesOf(voice: Voice): List<PlacedNote> = when (val instrument = voice.instrument) {
        is Tone -> voice.notes.map { placedTone(instrument, voice.loudness, it) }
        is Drum -> voice.notes.mapIndexed { index, note -> placedDrum(instrument, voice.loudness, note, variant = index % DRUM_VARIANTS) }
    }

    /**
     * Gives the sample a note starts at, with the swing of the song.
     * Keywords: start, swing, groove, sample, note
     */
    private fun sampleStartOf(note: Note): Int {
        val delay = if (note.start % STEPS_PER_BEAT == STEPS_PER_BEAT / 2) song.swing else 0.0
        return ((note.start + delay) * samplesPerStep).toInt()
    }

    private fun placedTone(tone: Tone, loudness: Double, note: Note) = PlacedNote(
        key = tone to note.sound,
        start = sampleStartOf(note),
        size = sizeOf(tone, note.sound, secondsPerStep),
        gain = (loudness * note.sound.strength).toFloat(),
        room = tone.room.toFloat(),
        echo = tone.echo.toFloat(),
        ducking = tone.ducking.toFloat(),
        kick = null,
        render = { ToneGenerator(tone, note.sound, secondsPerStep).render() },
    )

    /** A drum hit harder only gets louder, so its strength is not a part of the key. */
    private fun placedDrum(drum: Drum, loudness: Double, note: Note, variant: Int): PlacedNote {
        val sound = note.sound.copy(strength = 1.0)
        return PlacedNote(
            key = Triple(drum, sound, variant),
            start = sampleStartOf(note),
            size = sizeOf(drum, sound, secondsPerStep),
            gain = (loudness * note.sound.strength).toFloat(),
            room = drum.room.toFloat(),
            echo = 0f,
            ducking = 0f,
            kick = drum.takeIf { it.isKick },
            render = { DrumGenerator(drum, sound, variant, secondsPerStep).render() },
        )
    }

    /** The sounds of one bar before the effects. */
    private class BarMix(val size: Int) {
        val left = FloatArray(size)
        val right = FloatArray(size)
        val leftRoom = FloatArray(size)
        val rightRoom = FloatArray(size)
        val leftEcho = FloatArray(size)
        val rightEcho = FloatArray(size)

        /** How far a kick pushes the others down, 0 to 1. */
        val push = FloatArray(size)
    }

    private fun mixBar(bar: Int): ShortArray {
        val start = barStart(bar)
        val mix = BarMix(size = barStart(bar + 1) - start)
        kicks.forEach { kick -> kick.forEachPlaceIn(start, mix.size) { kick.pushInto(mix, it) } }
        placedNotes.forEach { note -> note.forEachPlaceIn(start, mix.size) { note.addTo(mix, it) } }
        return finished(mix)
    }

    /**
     * Calls [onPlace] with the note's start relative to the bar when it sounds in it. A note over the end of the song sounds at the beginning too.
     * Keywords: note, overlap, bar, loop, wrap
     */
    private inline fun PlacedNote.forEachPlaceIn(barStart: Int, barSize: Int, onPlace: (Int) -> Unit) {
        for (offset in intArrayOf(start - barStart, start - barStart - sampleCount)) {
            if (offset < barSize && offset + size > 0) onPlace(offset)
        }
    }

    private fun PlacedNote.pushInto(mix: BarMix, offset: Int) {
        val drum = kick ?: return
        for (index in maxOf(0, offset) until minOf(mix.size, offset + size)) {
            val push = drum.pushAfter((index - offset).toDouble() / SAMPLE_RATE).toFloat()
            if (push > mix.push[index]) mix.push[index] = push
        }
    }

    /**
     * Adds the part of a note that sounds in this bar to the direct sound, the room and the echo.
     * Keywords: mix, add, note, bar, ducking
     */
    private fun PlacedNote.addTo(mix: BarMix, offset: Int) {
        val samples = samples()
        for (index in maxOf(0, offset) until minOf(mix.size, offset + samples.size)) {
            val loudness = gain * (1 - ducking * mix.push[index])
            val left = samples.left[index - offset] * loudness
            val right = samples.right[index - offset] * loudness
            mix.left[index] += left
            mix.right[index] += right
            mix.leftRoom[index] += left * room
            mix.rightRoom[index] += right * room
            mix.leftEcho[index] += left * echo
            mix.rightEcho[index] += right * echo
        }
    }

    /**
     * Adds echo and room, takes inaudible rumble out, limits the peaks and gives 16-bit samples.
     * Keywords: effects, master, limiter, echo, room, pcm
     */
    private fun finished(mix: BarMix): ShortArray {
        val output = ShortArray(mix.size * 2)
        for (index in 0 until mix.size) {
            echo.next(mix.leftEcho[index].toDouble(), mix.rightEcho[index].toDouble())
            val effectLoudness = 1 - 0.65 * mix.push[index]
            val left = mix.left[index] + (echo.left * 0.6 + leftRoom.next(mix.leftRoom[index] + echo.left * 0.3) * 0.9) * effectLoudness
            val right = mix.right[index] + (echo.right * 0.6 + rightRoom.next(mix.rightRoom[index] + echo.right * 0.3) * 0.9) * effectLoudness
            leftRumble += 0.0042 * (left - leftRumble)
            rightRumble += 0.0042 * (right - rightRumble)
            limiter.next((left - leftRumble) * song.gain, (right - rightRumble) * song.gain)
            output[2 * index] = (limiter.left * Short.MAX_VALUE).toInt().toShort()
            output[2 * index + 1] = (limiter.right * Short.MAX_VALUE).toInt().toShort()
        }
        return output
    }
}
