package org.lerchenflo.schneaggchatv3mp.games.domain.music.tracks

import org.lerchenflo.schneaggchatv3mp.games.domain.music.Drum
import org.lerchenflo.schneaggchatv3mp.games.domain.music.Song
import org.lerchenflo.schneaggchatv3mp.games.domain.music.SongWriter
import org.lerchenflo.schneaggchatv3mp.games.domain.music.Tone

private val CHORDS = listOf("F3 G#3 C4", "F3 G#3 C4", "F3 G#3 C#4", "D#3 G3 A#3")
private val ROOTS = listOf("F1", "F1", "C#2", "D#2")
private val BASS_RHYTHM = listOf(2 to 0, 3 to 0, 5 to 0, 6 to 12, 8 to 0, 10 to 0, 11 to 12, 13 to 0, 14 to 0)

private const val RIFF = "F4:3 G#4:3 A#4:2 C5:4 A#4:2 G#4:2 | F4:3 G#4:3 A#4:2 G#4:4 F4:4 | F4:3 G#4:3 C#5:2 C5:4 G#4:4 | "
private const val LOW_END = RIFF + "D#4:3 G4:3 A#4:2 C5:2 A#4:2 G4:4"
private const val HIGH_END = RIFF + "D#5:3 C5:3 A#4:2 C5:8"

/** Only its first half is played, the growl answers in the second. */
private const val CALL = "F4:3 G#4:3 A#4:2 -:8 | F4:3 G#4:3 A#4:2 -:8 | F4:3 G#4:3 C#5:2 -:8 | D#4:3 G4:3 A#4:2 -:8"

private val PULSE = listOf(0, 3, 1, 3, 2, 3)

/**
 * Dark bass music for the arena games: melody and growling bass answer each other. About 75 seconds.
 * Keywords: music, track, arena, maze, boom, bass, growl, song
 */
internal fun arenaSong(): Song = SongWriter(beatsPerMinute = 128, barCount = 40, gain = 0.97).apply {
    chords(Tone.PAD, 0.14, bar = 0, CHORDS)
    arpeggio(0.16, bar = 0, CHORDS, PULSE)
    melody(Tone.PLUCK, 0.40, bar = 4, LOW_END)
    arpeggio(0.10, bar = 4, CHORDS, PULSE)
    drum(Drum.KICK, 0.45, bar = 4, listOf(0, 4, 8, 12))
    drum(Drum.HAT, 0.14, bar = 4, listOf(2, 6, 10, 14))
    melody(Tone.PLUCK, 0.36, bar = 8, HIGH_END)
    buildUp(bar = 8, CHORDS)

    dropWithGrowls(bar = 12)
    drop(bar = 16, HIGH_END)

    chords(Tone.PAD, 0.16, bar = 20, CHORDS)
    melody(Tone.BELL, 0.34, bar = 20, LOW_END)
    melody(Tone.PLUCK, 0.38, bar = 24, HIGH_END)
    buildUp(bar = 24, CHORDS)

    dropWithGrowls(bar = 28)
    drop(bar = 32, LOW_END)
    drop(bar = 36, HIGH_END)
    arpeggio(0.12, bar = 36, CHORDS, PULSE)
}.toSong()

/**
 * Plays four loud bars with the whole melody.
 * Keywords: drop, melody, beat, bass, arena
 */
private fun SongWriter.drop(bar: Int, melody: String) {
    danceBeat(bar)
    layeredMelody(bar, CHORDS, melody)
    bass(0.34, bar, ROOTS, BASS_RHYTHM)
}

/**
 * Plays four loud bars in which the bass growls an answer to each half of the melody.
 * Keywords: drop, growl, answer, call, bass
 */
private fun SongWriter.dropWithGrowls(bar: Int) {
    danceBeat(bar)
    layeredMelody(bar, CHORDS, CALL)
    bass(0.34, bar, ROOTS, BASS_RHYTHM.filter { (step, _) -> step < 8 })
    ROOTS.forEachIndexed { index, root ->
        growl(0.50, bar + index, step = 8, root, length = 3, swings = if (index % 2 == 0) 1 else 3)
        growl(0.50, bar + index, step = 11, root, length = 2, swings = 1)
        growl(0.50, bar + index, step = 13, root, length = 3, swings = if (index % 2 == 0) 3 else 2)
    }
}
