package org.lerchenflo.schneaggchatv3mp.games.domain.music.tracks

import org.lerchenflo.schneaggchatv3mp.games.domain.music.Drum
import org.lerchenflo.schneaggchatv3mp.games.domain.music.Song
import org.lerchenflo.schneaggchatv3mp.games.domain.music.SongWriter
import org.lerchenflo.schneaggchatv3mp.games.domain.music.Tone

private val CHORDS = listOf("D3 F3 A3", "D3 F3 A#3", "C3 F3 A3", "C3 E3 G3")
private val ROOTS = listOf("D2", "A#1", "F1", "C2")
private val BASS_RHYTHM = listOf(0 to 0, 2 to 12, 3 to 0, 6 to 12, 8 to 0, 10 to 12, 11 to 0, 14 to 12, 15 to 7)

private const val HOOK = "A4:2 D5:2 A4:1 G4:1 F4:2 A4:4 F4:2 G4:2 | A#4:2 D5:2 A#4:1 A4:1 G4:2 F4:4 G4:4 | A4:2 C5:2 A4:1 G4:1 F4:2 A4:4 C5:4 | "
private const val SHORT_END = HOOK + "G4:2 C5:2 G4:1 E4:1 G4:2 C5:4 -:4"
private const val HIGH_END = HOOK + "G4:2 C5:2 E5:1 C5:1 E5:2 F5:4 E5:4"
private const val QUIET_MELODY = "D5:6 F5:2 E5:4 D5:4 | D5:6 C5:2 A#4:8 | C5:6 D5:2 C5:4 A4:4 | G4:4 A4:4 C5:8"

private val RUN_UP = listOf(0, 1, 2, 3)
private val ZIGZAG = listOf(0, 2, 1, 3, 2, 1)

/**
 * Chip music with a dance beat for falling blocks and towers, two drops. About 64 seconds.
 * Keywords: music, track, blocks, blockfall, tower, chiptune, song
 */
internal fun blocksSong(): Song = SongWriter(beatsPerMinute = 150, barCount = 40, gain = 0.93).apply {
    melody(Tone.CHIP, 0.36, bar = 0, SHORT_END, hold = 0.7)
    melody(Tone.CHIP, 0.36, bar = 4, HIGH_END, hold = 0.7)
    arpeggio(0.12, bar = 4, CHORDS, RUN_UP)
    drum(Drum.HAT, 0.16, bar = 4, listOf(2, 6, 10, 14))
    drum(Drum.CLAP, 0.25, bar = 4, listOf(4, 12))
    melody(Tone.CHIP, 0.32, bar = 8, SHORT_END, hold = 0.7)
    buildUp(bar = 8, CHORDS)

    drop(bar = 12, SHORT_END)
    drop(bar = 16, HIGH_END)
    arpeggio(0.12, bar = 16, CHORDS, ZIGZAG)

    chords(Tone.PAD, 0.15, bar = 20, CHORDS)
    melody(Tone.BELL, 0.34, bar = 20, QUIET_MELODY)
    arpeggio(0.10, bar = 20, CHORDS, RUN_UP)
    melody(Tone.PLUCK, 0.36, bar = 24, QUIET_MELODY)
    buildUp(bar = 24, CHORDS)

    drop(bar = 28, SHORT_END)
    drop(bar = 32, HIGH_END)
    arpeggio(0.12, bar = 32, CHORDS, ZIGZAG)
    drop(bar = 36, HIGH_END)
    arpeggio(0.12, bar = 36, CHORDS, RUN_UP)
}.toSong()

/**
 * Plays four loud bars, the chip sound doubles the melody an octave higher.
 * Keywords: drop, chip, melody, beat, bass
 */
private fun SongWriter.drop(bar: Int, melody: String) {
    danceBeat(bar)
    layeredMelody(bar, CHORDS, melody)
    melody(Tone.CHIP, 0.15, bar, melody, raisedBy = 12, hold = 0.5)
    bass(0.32, bar, ROOTS, BASS_RHYTHM)
}
