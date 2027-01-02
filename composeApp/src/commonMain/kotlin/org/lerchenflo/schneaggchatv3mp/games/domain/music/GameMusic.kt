package org.lerchenflo.schneaggchatv3mp.games.domain.music

import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.Serializable
import org.lerchenflo.schneaggchatv3mp.games.domain.GameSaveSlot

/** The background music of all games. Screens say what they want to hear, whether it really plays depends on the switch and the device. */
interface GameMusic {
    /** The user's switch, one for all games. */
    val isOn: StateFlow<Boolean>

    /**
     * Switches the music of all games on or off and remembers it.
     * Keywords: music, switch, mute, sound, setting
     */
    fun setOn(isOn: Boolean)

    /**
     * Asks for [track] as long as [screen] is shown; call it again to change something. The screen that asked last is heard.
     * Keywords: music, play, track, screen, lobby
     */
    fun play(screen: Any, track: GameTrack?, isQuiet: Boolean)

    /**
     * Takes back what [screen] asked for.
     * Keywords: music, stop, leave, screen, silence
     */
    fun stop(screen: Any)
}

/** Where the [GameMusicSwitch] is kept. */
object GameMusicSlot : GameSaveSlot {
    // Part of the stored key: never change it once shipped
    override val saveKey: String = "game_music"
    override val daily: Boolean = false
}

const val GAME_MUSIC_SWITCH_VERSION = 1

/** What is stored of the user's choice, without one the music is on. */
@Serializable
data class GameMusicSwitch(val isOn: Boolean = true)
