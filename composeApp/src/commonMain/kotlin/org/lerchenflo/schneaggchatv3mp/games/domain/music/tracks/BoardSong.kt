package org.lerchenflo.schneaggchatv3mp.games.domain.music.tracks

import org.lerchenflo.schneaggchatv3mp.games.domain.music.Drum
import org.lerchenflo.schneaggchatv3mp.games.domain.music.Song
import org.lerchenflo.schneaggchatv3mp.games.domain.music.SongWriter
import org.lerchenflo.schneaggchatv3mp.games.domain.music.Tone

private val CHORDS = listOf("A3 C4 E4 G4", "F3 A3 C4 E4", "D3 F3 A3 C4", "E3 G3 B3 D4", "A3 C4 E4 G4", "C3 E3 G3 B3", "D3 F3 A3 C4", "E3 G#3 B3 D4")
private val ROOTS = listOf("A2", "F2", "D2", "E2", "A2", "C2", "D2", "E2")
private val PICKING = listOf(0 to 0, 3 to 1, 6 to 2, 8 to 3, 11 to 2, 14 to 1)

private const val THOUGHT = "E4:12 G4:4 | A4:12 -:4 | C5:6 A4:6 F4:4 | G4:12 -:4 | E4:12 G4:4 | C5:12 B4:4 | A4:8 F4:8 | E4:12 -:4"
private const val SECOND_THOUGHT = "-:4 C5:4 B4:4 G4:4 | A4:12 -:4 | -:4 F4:4 A4:4 C5:4 | B4:12 -:4 | -:4 E5:4 C5:4 A4:4 | G4:12 -:4 | F4:4 A4:4 D5:4 C5:4 | B4:12 -:4"

/**
 * Patient keys over a quiet ticking, for chess and other board games. About 63 seconds.
 * Keywords: music, track, board, chess, schneaggo, calm, think, song
 */
internal fun boardSong(): Song = SongWriter(beatsPerMinute = 92, barCount = 24, gain = 0.73, transposedBy = -3).apply {
    accompaniment(bar = 0)
    melody(Tone.SOFT_KEYS, 0.58, bar = 0, THOUGHT)
    accompaniment(bar = 8)
    melody(Tone.MUSIC_BOX, 0.48, bar = 8, SECOND_THOUGHT)
    accompaniment(bar = 16)
    melody(Tone.SOFT_KEYS, 0.50, bar = 16, THOUGHT)
    melody(Tone.MUSIC_BOX, 0.22, bar = 16, SECOND_THOUGHT)
}.toSong()

/**
 * Plays eight bars of picked keys, bass and a ticking like a clock.
 * Keywords: accompaniment, picking, bass, ticking, calm
 */
private fun SongWriter.accompaniment(bar: Int) {
    chords(Tone.SOFT_PAD, 0.12, bar, CHORDS, length = 14.4)
    bass(0.40, bar, ROOTS, listOf(0 to 0, 10 to 0), Tone.SOFT_BASS, length = 5.0)
    pickedChords(Tone.SOFT_KEYS, 0.20, bar, CHORDS, PICKING)
    drum(Drum.HAT, 0.05, bar, listOf(4, 12), bars = CHORDS.size)
}
