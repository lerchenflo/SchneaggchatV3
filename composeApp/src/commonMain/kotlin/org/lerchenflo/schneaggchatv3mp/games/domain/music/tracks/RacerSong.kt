package org.lerchenflo.schneaggchatv3mp.games.domain.music.tracks

import org.lerchenflo.schneaggchatv3mp.games.domain.music.Drum
import org.lerchenflo.schneaggchatv3mp.games.domain.music.Song
import org.lerchenflo.schneaggchatv3mp.games.domain.music.SongWriter
import org.lerchenflo.schneaggchatv3mp.games.domain.music.Tone

private val CHORDS = listOf("E3 G3 B3", "E3 G3 C4", "D3 G3 B3", "D3 F#3 A3")
private val ROOTS = listOf("E1", "C2", "G1", "D2")
private val QUIET_CHORDS = listOf("E3 A3 C4", "D3 G3 B3", "E3 G3 C4", "D3 F#3 A3")
private val BASS_RHYTHM = listOf(2 to 0, 3 to 0, 6 to 12, 7 to 0, 10 to 0, 11 to 0, 14 to 12, 15 to 0)

private const val HOOK = "B4:2 B4:1 -:1 D5:2 B4:2 E5:3 D5:3 B4:2 | G4:2 G4:1 -:1 A4:2 B4:2 A4:3 G4:3 E4:2 | B4:2 B4:1 -:1 D5:2 B4:2 E5:3 D5:3 B4:2 | "
private const val OPEN_END = HOOK + "A4:2 A4:1 -:1 B4:2 D5:2 F#5:3 E5:3 D5:2"
private const val HIGH_END = HOOK + "F#5:2 F#5:1 -:1 G5:2 F#5:2 E5:2 D5:2 B4:4"

/** Stops early, the growling bass answers in the gap. */
private const val CUT_END = HOOK + "A4:2 A4:1 -:1 B4:2 D5:2 -:8"
private const val QUIET_MELODY = "E5:6 D5:2 C5:8 | D5:6 B4:2 G4:8 | E5:6 D5:2 C5:4 E5:4 | F#5:8 D5:8"

private val UP_AND_DOWN = listOf(0, 1, 2, 3, 2, 1)
private val DOWN_AND_UP = listOf(3, 2, 1, 0, 1, 2)

/**
 * Melodic electro for racing: one short hook, two drops. About 66 seconds.
 * Keywords: music, track, race, brennerautobahn, electro, song
 */
internal fun racerSong(): Song = SongWriter(beatsPerMinute = 145, barCount = 40, gain = 0.94, transposedBy = -2).apply {
    melody(Tone.PLUCK, 0.40, bar = 0, OPEN_END)
    melody(Tone.PLUCK, 0.40, bar = 4, HIGH_END)
    chords(Tone.PAD, 0.09, bar = 4, CHORDS)
    drum(Drum.HAT, 0.14, bar = 4, listOf(2, 6, 10, 14))
    drum(Drum.CLAP, 0.25, bar = 4, listOf(4, 12))
    melody(Tone.PLUCK, 0.34, bar = 8, OPEN_END)
    buildUp(bar = 8, CHORDS)

    dropWithAnswer(bar = 12)
    drop(bar = 16, HIGH_END)
    arpeggio(0.10, bar = 16, CHORDS, UP_AND_DOWN)

    chords(Tone.PAD, 0.15, bar = 20, QUIET_CHORDS)
    melody(Tone.BELL, 0.34, bar = 20, QUIET_MELODY)
    arpeggio(0.10, bar = 20, QUIET_CHORDS, listOf(0, 2, 1, 3))
    melody(Tone.PLUCK, 0.36, bar = 24, HIGH_END)
    buildUp(bar = 24, CHORDS)

    dropWithAnswer(bar = 28)
    drop(bar = 32, HIGH_END)
    arpeggio(0.10, bar = 32, CHORDS, UP_AND_DOWN)
    drop(bar = 36, HIGH_END)
    arpeggio(0.10, bar = 36, CHORDS, DOWN_AND_UP)
    melody(Tone.CHIP, 0.13, bar = 36, HIGH_END, raisedBy = 12, hold = 0.5)
}.toSong()

/**
 * Plays four loud bars with the melody in front.
 * Keywords: drop, race, melody, beat, bass
 */
private fun SongWriter.drop(bar: Int, melody: String) {
    loudMelody(bar, melody)
    bass(0.32, bar, ROOTS, BASS_RHYTHM)
}

/**
 * Like [drop], but the bass growls in the second half of the last bar.
 * Keywords: drop, growl, answer, race, bass
 */
private fun SongWriter.dropWithAnswer(bar: Int) {
    loudMelody(bar, CUT_END)
    bass(0.32, bar, ROOTS.dropLast(1), BASS_RHYTHM)
    bass(0.32, bar + 3, ROOTS.takeLast(1), BASS_RHYTHM.filter { (step, _) -> step < 8 })
    growl(0.50, bar + 3, step = 8, "D2", length = 2, swings = 1)
    growl(0.50, bar + 3, step = 10, "D3", length = 1, swings = 1)
    growl(0.50, bar + 3, step = 11, "D2", length = 2, swings = 2)
    growl(0.50, bar + 3, step = 13, "D2", length = 3, swings = 3)
}

/**
 * Plays the beat and the melody on all layers.
 * Keywords: melody, lead, layers, chords, beat
 */
private fun SongWriter.loudMelody(bar: Int, melody: String) {
    danceBeat(bar)
    melody(Tone.LEAD, 0.40, bar, melody, hold = 0.88)
    melody(Tone.LOW_LEAD, 0.20, bar, melody, raisedBy = -12, hold = 0.8)
    chordsUnderMelody(0.15, bar, CHORDS, melody, hold = 0.85)
}
