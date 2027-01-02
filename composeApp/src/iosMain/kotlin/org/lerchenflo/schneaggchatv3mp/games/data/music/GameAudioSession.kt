@file:OptIn(ExperimentalForeignApi::class)

package org.lerchenflo.schneaggchatv3mp.games.data.music

import kotlinx.cinterop.ExperimentalForeignApi
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryAmbient
import platform.AVFAudio.AVAudioSessionSetActiveOptionNotifyOthersOnDeactivation
import platform.AVFAudio.setActive
import platform.Foundation.NSLock

/**
 * The app's audio session while games are heard, shared by the music and the sound effects: whoever ends last gives it back.
 * The category Ambient is Apple's for sound a game can do without, the silent switch mutes it and other apps play on.
 */
internal object GameAudioSession {
    private val session = AVAudioSession.sharedInstance()
    private val lock = NSLock()
    private var users = 0
    private var categoryBefore: String? = null

    /**
     * Makes the session ready for games, once more for each caller.
     * Keywords: audio, session, ambient, activate, ios
     */
    fun open() = locked {
        if (users++ > 0) return@locked
        categoryBefore = session.category
        session.setCategory(AVAudioSessionCategoryAmbient, error = null)
        // Without an active session the system doesn't report changes
        session.setActive(true, error = null)
    }

    /**
     * Gives the session back as it was, when nobody else has it open.
     * Keywords: audio, session, deactivate, restore, ios
     */
    fun close() = locked {
        if (--users > 0) return@locked
        session.setActive(false, withOptions = AVAudioSessionSetActiveOptionNotifyOthersOnDeactivation, error = null)
        categoryBefore?.let { session.setCategory(it, error = null) }
    }

    private inline fun locked(change: () -> Unit) {
        lock.lock()
        try {
            change()
        } finally {
            lock.unlock()
        }
    }
}
