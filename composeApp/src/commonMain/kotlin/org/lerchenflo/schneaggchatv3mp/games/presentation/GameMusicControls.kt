package org.lerchenflo.schneaggchatv3mp.games.presentation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.music.GameMusic
import org.lerchenflo.schneaggchatv3mp.games.domain.music.GameTrack
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.game_music_off
import schneaggchatv3mp.composeapp.generated.resources.game_music_on

/**
 * Plays [track] as long as the calling screen is shown, [isQuiet] in the background of a lobby. Null is silence.
 * Keywords: music, play, track, screen, game, lobby
 */
@Composable
fun PlayGameMusic(track: GameTrack?, isQuiet: Boolean = false) {
    val music = koinInject<GameMusic>()
    val screen = remember { Any() }
    LaunchedEffect(music, track, isQuiet) { music.play(screen, track, isQuiet) }
    DisposableEffect(music) { onDispose { music.stop(screen) } }
}

/**
 * Switches the music of all games on and off, for the title bar of a game.
 * Keywords: music, button, switch, mute, title, icon
 */
@Composable
fun GameMusicButton(modifier: Modifier = Modifier) {
    // A preview has no player
    if (LocalInspectionMode.current) {
        GameMusicButton(isOn = true, onSwitch = {}, modifier = modifier)
        return
    }
    val music = koinInject<GameMusic>()
    val isOn by music.isOn.collectAsStateWithLifecycle()
    GameMusicButton(isOn = isOn, onSwitch = music::setOn, modifier = modifier)
}

@Composable
private fun GameMusicButton(isOn: Boolean, onSwitch: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    IconButton(onClick = { onSwitch(!isOn) }, modifier = modifier) {
        Icon(
            imageVector = if (isOn) Icons.Default.MusicNote else Icons.Default.MusicOff,
            contentDescription = stringResource(if (isOn) Res.string.game_music_off else Res.string.game_music_on),
        )
    }
}

@Preview
@Composable
private fun GameMusicButtonPreview() {
    SchneaggchatTheme { GameMusicButton(isOn = false, onSwitch = {}) }
}
