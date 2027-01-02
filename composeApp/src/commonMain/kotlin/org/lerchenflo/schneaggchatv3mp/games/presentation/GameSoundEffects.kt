package org.lerchenflo.schneaggchatv3mp.games.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalInspectionMode
import org.koin.compose.koinInject
import org.lerchenflo.schneaggchatv3mp.games.domain.sound.GameSound
import org.lerchenflo.schneaggchatv3mp.games.domain.sound.GameSounds

/**
 * Has the [sounds] of a game ready as long as the calling screen is shown, and returns what plays one of them. Silent in a preview.
 * Keywords: sound, effect, play, game, screen, remember
 */
@Composable
internal fun rememberGameSounds(sounds: Set<GameSound>): (GameSound) -> Unit {
    if (LocalInspectionMode.current) return {}
    val player = koinInject<GameSounds>()
    DisposableEffect(player, sounds) {
        val screen = Any()
        player.open(screen, sounds)
        onDispose { player.close(screen) }
    }
    return remember(player) { player::play }
}
