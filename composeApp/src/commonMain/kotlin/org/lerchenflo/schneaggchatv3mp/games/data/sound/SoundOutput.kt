package org.lerchenflo.schneaggchatv3mp.games.data.sound

/** A sound the device has ready. */
internal fun interface LoadedSound {
    /** Starts it from the beginning. Silent on a muted phone. */
    fun play()
}

/**
 * The loudspeaker for short sounds of [GameSoundPlayer]. Apart from the music's: that one has samples for some hundred
 * milliseconds waiting, a sound would come too late.
 */
internal interface SoundOutput {
    /** Hands 16-bit samples for one loudspeaker to the device, [name] is unique. Null when it doesn't take them. */
    fun load(name: String, samples: ShortArray): LoadedSound?

    /** Ends everything; the loaded sounds must not be played any more. */
    fun release()
}

/**
 * Creates the output of this platform.
 * Keywords: sound, effect, output, speaker, platform
 */
internal expect fun newSoundOutput(): SoundOutput
