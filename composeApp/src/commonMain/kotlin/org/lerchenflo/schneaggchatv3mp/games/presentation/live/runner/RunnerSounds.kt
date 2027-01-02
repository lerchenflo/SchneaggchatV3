package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerStepKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.ObjectKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerHappening
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerRace
import org.lerchenflo.schneaggchatv3mp.games.domain.sound.GameSound
import org.lerchenflo.schneaggchatv3mp.games.presentation.rememberGameSounds

private val RunnerSounds = setOf(GameSound.COIN, GameSound.ITEM, GameSound.JUMP, GameSound.PUSH, GameSound.CRASH, GameSound.WIN)

/**
 * Plays a sound for everything that happens to the own runner, and when it [hasWon].
 * Keywords: sound, effect, coin, jump, push, crash, win
 */
@Composable
internal fun SoundWithRace(race: RunnerRace, ownUserId: String, hasWon: Boolean) {
    val play = rememberGameSounds(RunnerSounds)
    LaunchedEffect(race, play) {
        val happenings = race.happenings.reader()
        val sound = { happening: RunnerHappening ->
            soundOf(happening, ownUserId)?.let(play)
            Unit
        }
        while (true) withFrameNanos { happenings.readNew(sound) }
    }
    LaunchedEffect(hasWon) { if (hasWon) play(GameSound.WIN) }
}

private fun soundOf(happening: RunnerHappening, ownUserId: String): GameSound? = when (happening) {
    is RunnerHappening.Crash -> (if (happening.isSaved) GameSound.PUSH else GameSound.CRASH).takeIf { happening.userId == ownUserId }
    is RunnerHappening.Slip -> GameSound.PUSH.takeIf { happening.userId == ownUserId }
    is RunnerHappening.Push -> GameSound.PUSH.takeIf { ownUserId == happening.toId || ownUserId == happening.fromId && happening.toId != null }
    is RunnerHappening.Pickup -> if (happening.thing.kind == ObjectKind.COIN) GameSound.COIN else GameSound.ITEM
    is RunnerHappening.OwnMove -> GameSound.JUMP.takeIf { happening.kind == RunnerStepKind.JUMP }
    is RunnerHappening.CloseCall, is RunnerHappening.DuckedUnder, is RunnerHappening.EdgeTouched, is RunnerHappening.ItemTaken,
    is RunnerHappening.Out, is RunnerHappening.SlimeThrown, is RunnerHappening.Swing,
    -> null
}
