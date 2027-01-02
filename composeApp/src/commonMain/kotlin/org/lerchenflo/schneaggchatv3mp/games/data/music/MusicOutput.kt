package org.lerchenflo.schneaggchatv3mp.games.data.music

import kotlinx.coroutines.flow.StateFlow

/** How much sound lies ready in the device. Long enough for a busy moment, short enough that a pause is heard at once. */
internal const val OUTPUT_BUFFER_MILLIS = 200

/**
 * The loudspeaker for background music, and what the system says about it. Used by [GameMusicPlayer] from one thread at a time:
 * [prepare], then any number of [start] and [stop], at last [release].
 */
internal interface MusicOutput {
    /** True while a game has to be silent: the phone is muted, somebody calls, or the user listens to something else. */
    val isSilenced: StateFlow<Boolean>

    /** Looks whether music is welcome now and listens for changes, which then come as [isSilenced]. */
    fun prepare()

    /** Opens the device. False when that is not possible. */
    fun start(): Boolean

    /** Adds [sampleCount] 16-bit samples, left and right by turns. Blocks while the buffer is full. False when the device is gone. */
    fun write(samples: ShortArray, sampleCount: Int): Boolean

    /** Lets what was written play to its end and closes the device. */
    fun stop()

    /** Gives the sound back to other apps. */
    fun release()
}

/**
 * Creates the output of this platform.
 * Keywords: music, output, speaker, audio, platform
 */
internal expect fun newMusicOutput(): MusicOutput
