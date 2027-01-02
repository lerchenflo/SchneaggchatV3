package org.lerchenflo.schneaggchatv3mp.games.domain.sound

/** The sound effects of all games. Always on, but a muted phone stays silent. */
interface GameSounds {
    /**
     * Gets the [sounds] of a game ready as long as [screen] is shown. Until they are, [play] stays silent.
     * Keywords: sound, effect, load, prepare, screen
     */
    fun open(screen: Any, sounds: Set<GameSound>)

    /**
     * Frees what [open] has made ready, once no screen needs it.
     * Keywords: sound, effect, release, leave, screen
     */
    fun close(screen: Any)

    /**
     * Plays a sound at once, beside others that are still heard. Several in a row get higher, if the [sound] has steps for it.
     * Keywords: sound, effect, play, coin, row
     */
    fun play(sound: GameSound)
}
