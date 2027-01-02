package org.lerchenflo.schneaggchatv3mp.games.domain.music.tracks

import org.lerchenflo.schneaggchatv3mp.games.domain.music.Drum
import org.lerchenflo.schneaggchatv3mp.games.domain.music.Song
import org.lerchenflo.schneaggchatv3mp.games.domain.music.SongWriter
import org.lerchenflo.schneaggchatv3mp.games.domain.music.Tone

private val CHORDS = listOf("E3 A3 C4", "F3 A3 C4", "F3 A3 D4", "E3 G#3 B3")
private val ROOTS = listOf("A1", "F1", "D2", "E2")
private val BASS_RHYTHM = listOf(0 to 0, 3 to 0, 6 to 12, 8 to 0, 11 to 0, 14 to 12)
private val CHORD_RHYTHM = listOf(2, 5, 10, 13)

private const val QUESTION = "A4:3 C5:3 B4:2 A4:4 E4:4 | A4:3 C5:3 D5:2 C5:4 A4:4 | D5:3 F5:3 E5:2 D5:4 C5:4 | B4:3 G#4:3 B4:2 E5:8"
private const val ANSWER = "E5:3 C5:3 B4:2 A4:4 C5:4 | F5:3 C5:3 A4:2 C5:4 D5:4 | D5:3 F5:3 E5:2 D5:4 F5:4 | E5:3 D5:3 B4:2 G#4:4 B4:4"

private val TICKING = listOf(0, 2, 1, 2)

/**
 * Groovy and a little tense for quizzes, without a hard drop so there is room to think. About 61 seconds.
 * Keywords: music, track, quiz, think, ticking, groove, song
 */
internal fun quizSong(): Song = SongWriter(beatsPerMinute = 126, barCount = 32, gain = 1.1, transposedBy = -2).apply {
    arpeggio(0.18, bar = 0, CHORDS, TICKING)
    chords(Tone.PAD, 0.10, bar = 0, CHORDS)
    groove(bar = 4)
    melody(Tone.PLUCK, 0.40, bar = 4, QUESTION)
    groove(bar = 8)
    melody(Tone.PLUCK, 0.40, bar = 8, ANSWER)
    arpeggio(0.10, bar = 8, CHORDS, TICKING)

    chords(Tone.PAD, 0.14, bar = 12, CHORDS)
    melody(Tone.BELL, 0.34, bar = 12, QUESTION)
    drum(Drum.HAT, 0.14, bar = 12, 0..15 step 2)
    fill(bar = 15)

    groove(bar = 16)
    melody(Tone.PLUCK, 0.34, bar = 16, QUESTION)
    melody(Tone.LOW_LEAD, 0.22, bar = 16, QUESTION, raisedBy = -12)
    groove(bar = 20)
    melody(Tone.PLUCK, 0.34, bar = 20, ANSWER)
    melody(Tone.LOW_LEAD, 0.22, bar = 20, ANSWER, raisedBy = -12)
    arpeggio(0.10, bar = 20, CHORDS, TICKING)

    chords(Tone.PAD, 0.12, bar = 24, CHORDS)
    arpeggio(0.16, bar = 24, CHORDS, TICKING)
    drum(Drum.KICK, 0.50, bar = 24, listOf(0, 8))
    groove(bar = 28)
    melody(Tone.BELL, 0.30, bar = 28, ANSWER)
    fill(bar = 31)
}.toSong()

/**
 * Plays four bars of beat, bass and short chords.
 * Keywords: groove, beat, bass, chords, quiz
 */
private fun SongWriter.groove(bar: Int) {
    drum(Drum.KICK, 0.58, bar, listOf(0, 4, 8, 12))
    drum(Drum.CLAP, 0.34, bar, listOf(4, 12))
    drum(Drum.HAT, 0.18, bar, listOf(2, 3, 6, 10, 11, 14))
    bass(0.28, bar, ROOTS, BASS_RHYTHM)
    chords(Tone.CHORD, 0.09, bar, CHORDS, CHORD_RHYTHM, length = 1.1)
}
