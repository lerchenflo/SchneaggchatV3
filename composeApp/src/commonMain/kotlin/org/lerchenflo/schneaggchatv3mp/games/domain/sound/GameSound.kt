package org.lerchenflo.schneaggchatv3mp.games.domain.sound

import org.lerchenflo.schneaggchatv3mp.games.domain.music.frequencyOf
import org.lerchenflo.schneaggchatv3mp.games.domain.sound.BeepForm.PULSE
import org.lerchenflo.schneaggchatv3mp.games.domain.sound.BeepForm.TRIANGLE

private val NOT_RISING = listOf(0)

/** Semitones of a major scale. */
private val RISING = listOf(0, 2, 4, 5, 7, 9, 11, 12)

/**
 * The short sounds of the games, described by their [parts]. [steps] says how many semitones higher it gets when it comes
 * several times in a row, see [GameSounds.play].
 */
enum class GameSound(internal val parts: List<SoundPart>, internal val steps: List<Int> = NOT_RISING) {
    COIN(
        listOf(
            Beep(PULSE, from = frequencyOf(83), length = 0.06, loudness = 0.30, fade = 0.20),
            Beep(PULSE, from = frequencyOf(88), length = 0.26, loudness = 0.30, fade = 0.09, startsAt = 0.055),
        ),
        steps = RISING,
    ),
    ITEM(
        listOf(72, 76, 79, 84, 88).mapIndexed { index, pitch ->
            Beep(PULSE, from = frequencyOf(pitch), length = 0.14, loudness = 0.28, fade = 0.08, startsAt = index * 0.055)
        },
    ),
    JUMP(listOf(Beep(PULSE, from = 240.0, to = 680.0, length = 0.17, loudness = 0.26, fade = 0.16, bend = 0.7))),
    PUSH(
        listOf(
            Hiss(from = 3_500.0, to = 500.0, length = 0.20, loudness = 1.5, fade = 0.07),
            Beep(TRIANGLE, from = 190.0, to = 70.0, length = 0.18, loudness = 0.75, fade = 0.08, startsAt = 0.03),
        ),
    ),
    CRASH(
        listOf(
            Hiss(from = 5_000.0, to = 250.0, length = 0.55, loudness = 2.2, fade = 0.16),
            Beep(PULSE, from = 260.0, to = 45.0, length = 0.45, loudness = 0.42, fade = 0.20),
            Beep(TRIANGLE, from = 120.0, to = 38.0, length = 0.40, loudness = 0.90, fade = 0.15),
        ),
    ),
    WIN(
        listOf(0.0, 0.12, 0.24).map { Beep(PULSE, from = frequencyOf(72), length = 0.12, loudness = 0.26, fade = 0.084, startsAt = it) } +
            listOf(76, 79, 84).map { Beep(PULSE, from = frequencyOf(it), length = 0.60, loudness = 0.26, fade = 0.42, startsAt = 0.36) },
    ),
}
