package org.lerchenflo.schneaggchatv3mp.games.domain.music.tracks

import org.lerchenflo.schneaggchatv3mp.games.domain.music.Drum
import org.lerchenflo.schneaggchatv3mp.games.domain.music.Song
import org.lerchenflo.schneaggchatv3mp.games.domain.music.SongWriter
import org.lerchenflo.schneaggchatv3mp.games.domain.music.Tone

private val CHORDS = listOf("G3 B3 D4 F#4", "E3 G3 B3 D4", "C3 E3 G3 B3", "D3 F#3 A3 C4", "G3 B3 D4 F#4", "E3 G3 B3 D4", "A2 E3 G3 C4", "D3 F#3 A3 C4")
private val ROOTS = listOf("G2", "E2", "C2", "D2", "G2", "E2", "A2", "D2")
private val BASS_RHYTHM = listOf(0 to 0, 6 to 7, 8 to 0)

private const val STROLL = "B4:6 D5:2 B4:4 A4:4 | G4:12 -:4 | E4:6 G4:2 B4:4 A4:4 | F#4:12 -:4 | B4:6 D5:2 E5:4 D5:4 | B4:12 -:4 | C5:6 B4:2 A4:4 G4:4 | A4:12 -:4"
private const val VIEW = "D5:12 B4:4 | G4:8 B4:8 | E5:12 D5:4 | A4:16 | D5:12 F#5:4 | E5:8 B4:8 | C5:8 E5:8 | D5:12 -:4"

/**
 * A friendly stroll for looking around, drawing and guessing. About 58 seconds.
 * Keywords: music, track, cosy, schneaggguess, drawing, undercover, travel, song
 */
internal fun cosySong(): Song = SongWriter(beatsPerMinute = 100, barCount = 24, gain = 0.72, transposedBy = -4, swing = 0.3).apply {
    stroll(bar = 0)
    melody(Tone.MUSIC_BOX, 0.52, bar = 0, STROLL)
    stroll(bar = 8)
    melody(Tone.SOFT_KEYS, 0.52, bar = 8, VIEW)
    stroll(bar = 16)
    melody(Tone.MUSIC_BOX, 0.44, bar = 16, STROLL)
    melody(Tone.SOFT_KEYS, 0.28, bar = 16, VIEW, raisedBy = -12)
}.toSong()

/**
 * Plays eight bars of an easy beat with chords on the off-beats.
 * Keywords: accompaniment, stroll, beat, chords, cosy
 */
private fun SongWriter.stroll(bar: Int) {
    bass(0.44, bar, ROOTS, BASS_RHYTHM, Tone.SOFT_BASS, length = 3.0)
    chords(Tone.SOFT_KEYS, 0.11, bar, CHORDS, steps = listOf(4, 10, 12), length = 1.6)
    chords(Tone.SOFT_PAD, 0.07, bar, CHORDS, length = 14.4)
    drum(Drum.KICK, 0.20, bar, listOf(0, 8), bars = CHORDS.size)
    drum(Drum.BRUSH, 0.15, bar, listOf(4, 12), bars = CHORDS.size)
    drum(Drum.HAT, 0.05, bar, listOf(2, 6, 10, 14), bars = CHORDS.size)
}
