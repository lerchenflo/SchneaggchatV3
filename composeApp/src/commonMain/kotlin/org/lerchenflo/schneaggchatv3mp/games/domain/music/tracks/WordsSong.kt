package org.lerchenflo.schneaggchatv3mp.games.domain.music.tracks

import org.lerchenflo.schneaggchatv3mp.games.domain.music.Drum
import org.lerchenflo.schneaggchatv3mp.games.domain.music.Song
import org.lerchenflo.schneaggchatv3mp.games.domain.music.SongWriter
import org.lerchenflo.schneaggchatv3mp.games.domain.music.Tone

private val CHORDS = listOf("F3 A3 C4 E4", "E3 G3 B3 D4", "D3 F3 A3 C4", "C3 G3 B3 E4", "F3 A3 C4 E4", "G3 A3 D4 F4", "A2 E3 G3 C4", "G3 B3 D4 F4")
private val ROOTS = listOf("F2", "E2", "D2", "C2", "F2", "G2", "A2", "G2")
private val PICKING = listOf(2 to 0, 4 to 2, 6 to 1, 8 to 3, 10 to 2, 12 to 1)

private const val TUNE = "-:8 E4:4 G4:4 | D4:12 -:4 | -:4 C4:4 E4:4 A4:4 | G4:12 -:4 | -:8 C5:4 A4:4 | F4:8 D4:8 | -:4 E4:4 G4:4 C4:4 | D4:12 -:4"
private const val LONG_TUNE = "A4:12 G4:4 | E4:12 -:4 | F4:8 A4:8 | G4:12 -:4 | C5:12 A4:4 | G4:8 F4:8 | E4:8 G4:8 | D4:12 -:4"

/**
 * A quiet music box for word and number puzzles. About 70 seconds.
 * Keywords: music, track, words, wordle, crossword, calm, puzzle, song
 */
internal fun wordsSong(): Song = SongWriter(beatsPerMinute = 82, barCount = 24, gain = 0.72, transposedBy = -2).apply {
    accompaniment(bar = 0)
    melody(Tone.MUSIC_BOX, 0.62, bar = 0, TUNE)
    accompaniment(bar = 8)
    melody(Tone.SOFT_KEYS, 0.55, bar = 8, LONG_TUNE)
    accompaniment(bar = 16)
    melody(Tone.MUSIC_BOX, 0.55, bar = 16, TUNE)
    melody(Tone.SOFT_KEYS, 0.30, bar = 16, LONG_TUNE, raisedBy = -12)
}.toSong()

/**
 * Plays eight bars of soft chords, bass and single picked notes.
 * Keywords: accompaniment, chords, picking, calm, background
 */
private fun SongWriter.accompaniment(bar: Int) {
    chords(Tone.SOFT_PAD, 0.16, bar, CHORDS, length = 14.4)
    bass(0.34, bar, ROOTS, listOf(0 to 0), Tone.SOFT_BASS, length = 12.0)
    pickedChords(Tone.MUSIC_BOX, 0.23, bar, CHORDS, PICKING)
}
