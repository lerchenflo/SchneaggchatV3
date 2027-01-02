package org.lerchenflo.schneaggchatv3mp.games.domain.music.tracks

import org.lerchenflo.schneaggchatv3mp.games.domain.music.Drum
import org.lerchenflo.schneaggchatv3mp.games.domain.music.Song
import org.lerchenflo.schneaggchatv3mp.games.domain.music.SongWriter
import org.lerchenflo.schneaggchatv3mp.games.domain.music.Tone

private val CHORDS = listOf("E3 G3 C4", "D3 G3 B3", "E3 A3 C4", "F3 A3 C4")
private val ROOTS = listOf("C2", "G1", "A1", "F1")
private val BASS_RHYTHM = listOf(2 to 0, 3 to 12, 6 to 0, 7 to 0, 10 to 0, 11 to 12, 14 to 0, 15 to 7)

private const val TUNE = "E5:2 E5:1 -:1 G5:2 E5:2 C5:4 D5:2 E5:2 | D5:2 D5:1 -:1 G5:2 D5:2 B4:4 G4:4 | C5:2 C5:1 -:1 E5:2 C5:2 A4:4 C5:2 D5:2 | "
private const val OPEN_END = TUNE + "C5:3 A4:3 F4:2 G4:4 A4:2 B4:2"
private const val HAPPY_END = TUNE + "C5:3 D5:3 F5:2 E5:2 D5:2 C5:4"

private val BOUNCE = listOf(0, 2, 1, 2, 3, 2)

/**
 * Cheerful electro for the party games, in a major key. About 66 seconds.
 * Keywords: music, track, party, swipe, elements, happy, song
 */
internal fun partySong(): Song = SongWriter(beatsPerMinute = 146, barCount = 40, gain = 0.97, transposedBy = -3).apply {
    melody(Tone.PLUCK, 0.42, bar = 0, OPEN_END)
    melody(Tone.PLUCK, 0.42, bar = 4, HAPPY_END)
    drum(Drum.CLAP, 0.30, bar = 4, listOf(4, 12))
    drum(Drum.OPEN_HAT, 0.20, bar = 4, listOf(2, 6, 10, 14))
    chords(Tone.CHORD, 0.08, bar = 4, CHORDS, steps = listOf(2, 6, 10, 14), length = 1.2)
    melody(Tone.PLUCK, 0.36, bar = 8, OPEN_END)
    buildUp(bar = 8, CHORDS)

    drop(bar = 12, OPEN_END)
    drop(bar = 16, HAPPY_END)
    arpeggio(0.10, bar = 16, CHORDS, BOUNCE)

    chords(Tone.PAD, 0.15, bar = 20, CHORDS)
    melody(Tone.BELL, 0.34, bar = 20, OPEN_END)
    drum(Drum.CLAP, 0.22, bar = 20, listOf(4, 12))
    melody(Tone.CHIP, 0.28, bar = 24, HAPPY_END, hold = 0.6)
    buildUp(bar = 24, CHORDS)

    drop(bar = 28, OPEN_END)
    drop(bar = 32, HAPPY_END)
    arpeggio(0.10, bar = 32, CHORDS, BOUNCE)
    drop(bar = 36, HAPPY_END)
    melody(Tone.CHIP, 0.12, bar = 36, HAPPY_END, raisedBy = 12, hold = 0.5)
}.toSong()

/**
 * Plays four loud bars with a bouncing bass.
 * Keywords: drop, party, melody, beat, bass
 */
private fun SongWriter.drop(bar: Int, melody: String) {
    danceBeat(bar)
    layeredMelody(bar, CHORDS, melody)
    bass(0.32, bar, ROOTS, BASS_RHYTHM)
}
