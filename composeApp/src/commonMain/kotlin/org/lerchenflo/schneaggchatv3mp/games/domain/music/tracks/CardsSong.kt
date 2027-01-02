package org.lerchenflo.schneaggchatv3mp.games.domain.music.tracks

import org.lerchenflo.schneaggchatv3mp.games.domain.music.Drum
import org.lerchenflo.schneaggchatv3mp.games.domain.music.Song
import org.lerchenflo.schneaggchatv3mp.games.domain.music.SongWriter
import org.lerchenflo.schneaggchatv3mp.games.domain.music.Tone

private val CHORDS = listOf(
    "F3 A#3 D4", "E3 A#3 D4", "E3 A3 C4", "F#3 C4 D4",
    "F3 A#3 D4", "E3 A#3 D4", "E3 A3 C4", "F#3 C4 D4",
    "D3 A3 D4", "E3 A#3 D4", "E3 A3 C4", "E3 A#3 D4",
)
private const val SLOW_BASS = "G2:8 D2:8 | C3:8 G2:8 | F2:8 C3:8 | D3:8 A2:8 | G2:8 A#2:8 | C3:8 G2:8 | F2:8 C3:8 | D3:8 C3:8 | " +
    "A#2:8 F2:8 | C3:8 G2:8 | F2:8 C3:8 | C3:8 G2:8"

private const val THEME = "-:2 D5:2 F5:2 D5:2 A#4:4 -:4 | -:2 E5:2 D5:2 C5:2 A#4:4 G4:4 | A4:8 -:8 | -:4 F#4:2 A4:2 C5:4 D5:4 | " +
    "F5:6 D5:2 A#4:4 -:4 | -:2 G5:2 E5:4 D5:2 C5:2 A4:4 | C5:12 -:4 | -:16 | " +
    "D5:2 F5:2 A5:6 G5:2 F5:4 | E5:4 D5:2 C5:2 G4:4 A#4:4 | A4:12 -:4 | -:16"
private const val SOLO = "G4:6 A#4:2 D5:8 | C5:6 A#4:2 G4:8 | A4:4 C5:4 F4:8 | F#4:4 A4:4 D4:8 | " +
    "G4:6 A#4:2 D5:8 | E5:6 D5:2 C5:8 | A4:4 F4:4 C5:8 | A4:4 F#4:4 D4:8 | " +
    "D5:6 F5:2 D5:4 A#4:4 | C5:6 E5:2 C5:4 G4:4 | F4:4 A4:4 C5:8 | A#4:4 G4:4 E4:4 F#4:4"

private const val LAZY_SWING = 0.5

/**
 * Slow, soft jazz for the card table. About 65 seconds.
 * Keywords: music, track, cards, jass, tarock, blackjack, swing, jazz, song
 */
internal fun cardsSong(): Song = SongWriter(beatsPerMinute = 88, barCount = 24, gain = 0.72, transposedBy = -5, swing = LAZY_SWING).apply {
    band(bar = 0)
    melody(Tone.SOFT_KEYS, 0.44, bar = 0, THEME)
    band(bar = 12)
    melody(Tone.MUSIC_BOX, 0.32, bar = 12, SOLO)
}.toSong()

/**
 * Plays twelve bars of slow bass, soft chords and brushes.
 * Keywords: band, swing, slow, bass, brushes, jazz
 */
private fun SongWriter.band(bar: Int) {
    melody(Tone.SOFT_BASS, 0.42, bar, SLOW_BASS)
    chords(Tone.SOFT_PAD, 0.10, bar, CHORDS, length = 14.4)
    chords(Tone.SOFT_KEYS, 0.10, bar, CHORDS, steps = listOf(6), length = 4.0)
    drum(Drum.BRUSH, 0.08, bar, listOf(4, 12), bars = CHORDS.size)
}
