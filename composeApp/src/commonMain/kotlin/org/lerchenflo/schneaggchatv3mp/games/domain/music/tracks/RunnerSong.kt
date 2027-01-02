package org.lerchenflo.schneaggchatv3mp.games.domain.music.tracks

import org.lerchenflo.schneaggchatv3mp.games.domain.music.Drum
import org.lerchenflo.schneaggchatv3mp.games.domain.music.Song
import org.lerchenflo.schneaggchatv3mp.games.domain.music.SongWriter
import org.lerchenflo.schneaggchatv3mp.games.domain.music.Tone

private val CHORDS = listOf("E3 A3 C4", "F3 A3 C4", "E3 G3 C4", "D3 G3 B3")
private val ROOTS = listOf("A1", "F1", "C2", "G1")
private val BASS_RHYTHM = listOf(2 to 0, 3 to 0, 6 to 0, 7 to 12, 10 to 0, 11 to 0, 14 to 12, 15 to 0)

/** The same rhythm in every bar, that is what sticks. */
private const val THEME = "A4:3 C5:3 E5:6 D5:4 | C5:3 A4:3 C5:6 D5:4 | E5:3 E5:3 G5:6 E5:4 | D5:3 C5:3 D5:6 B4:4"
private const val HIGH_THEME = "A4:3 C5:3 E5:6 D5:4 | C5:3 A4:3 C5:6 D5:4 | E5:3 G5:3 A5:6 G5:4 | E5:3 D5:3 B4:2 D5:8"

/**
 * Happy hardcore for running games: a big melody over hard kicks, two drops. About 63 seconds.
 * Keywords: music, track, runner, snail, rodeo, hardcore, song
 */
internal fun runnerSong(): Song = SongWriter(beatsPerMinute = 168, barCount = 44, gain = 0.73, transposedBy = -2).apply {
    melody(Tone.PLUCK, 0.40, bar = 0, THEME)
    melody(Tone.PLUCK, 0.40, bar = 4, HIGH_THEME)
    chords(Tone.PAD, 0.10, bar = 4, CHORDS)
    drum(Drum.CLAP, 0.25, bar = 4, listOf(4, 12))
    arpeggio(0.08, bar = 4, CHORDS, listOf(0, 1, 2, 3))
    melody(Tone.PLUCK, 0.36, bar = 8, HIGH_THEME)
    buildUp(bar = 8, CHORDS)

    drop(bar = 12, THEME)
    drop(bar = 16, HIGH_THEME)
    dropWithSparkle(bar = 20)

    chords(Tone.PAD, 0.16, bar = 24, CHORDS)
    melody(Tone.BELL, 0.36, bar = 24, THEME)
    chords(Tone.PAD, 0.14, bar = 28, CHORDS)
    melody(Tone.PLUCK, 0.38, bar = 28, HIGH_THEME)
    buildUp(bar = 28, CHORDS)

    drop(bar = 32, THEME)
    dropWithSparkle(bar = 36)
    dropWithSparkle(bar = 40)
}.toSong()

/**
 * Plays four loud bars over hard kicks.
 * Keywords: drop, hardcore, kick, melody, bass
 */
private fun SongWriter.drop(bar: Int, melody: String) {
    impact(bar, boomLoudness = 0.40)
    hardKicks(0.52, bar, ROOTS)
    drum(Drum.CLAP, 0.46, bar, listOf(4, 12))
    drum(Drum.OPEN_HAT, 0.36, bar, listOf(2, 6, 10, 14))
    drum(Drum.HAT, 0.14, bar, listOf(1, 3, 5, 7, 9, 11, 13, 15))
    fill(bar + 3)
    bass(0.32, bar, ROOTS, BASS_RHYTHM)
    melody(Tone.LEAD, 0.44, bar, melody, hold = 0.95)
    melody(Tone.LOW_LEAD, 0.20, bar, melody, raisedBy = -12)
    chordsUnderMelody(0.15, bar, CHORDS, melody, hold = 0.9)
}

/**
 * The [drop] with the high theme and two more layers on top.
 * Keywords: drop, arpeggio, chip, layers, climax
 */
private fun SongWriter.dropWithSparkle(bar: Int) {
    drop(bar, HIGH_THEME)
    arpeggio(0.11, bar, CHORDS, listOf(0, 1, 2, 3, 2, 1))
    melody(Tone.CHIP, 0.11, bar, HIGH_THEME, raisedBy = 12, hold = 0.6)
}
