@file:OptIn(ExperimentalForeignApi::class)

package org.lerchenflo.schneaggchatv3mp.games.data.sound

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.get
import kotlinx.cinterop.set
import org.lerchenflo.schneaggchatv3mp.games.data.music.GameAudioSession
import org.lerchenflo.schneaggchatv3mp.games.domain.music.SAMPLE_RATE
import platform.AVFAudio.AVAudioEngine
import platform.AVFAudio.AVAudioFormat
import platform.AVFAudio.AVAudioPCMBuffer
import platform.AVFAudio.AVAudioPlayerNode
import platform.AVFAudio.AVAudioPlayerNodeBufferInterrupts

private const val MOST_SOUNDS_AT_ONCE = 8

internal actual fun newSoundOutput(): SoundOutput = IosSoundOutput()

/** Plays through an [AVAudioEngine] with some players that take turns. The [GameAudioSession] lets the silent switch mute it. */
private class IosSoundOutput : SoundOutput {
    private val format = AVAudioFormat(standardFormatWithSampleRate = SAMPLE_RATE.toDouble(), channels = 1u)
    private val engine = AVAudioEngine()
    private val players = List(MOST_SOUNDS_AT_ONCE) { AVAudioPlayerNode() }
    private var nextPlayer = 0

    init {
        GameAudioSession.open()
        players.forEach {
            engine.attachNode(it)
            engine.connect(it, to = engine.mainMixerNode, format = format)
        }
        engine.startAndReturnError(null)
    }

    override fun load(name: String, samples: ShortArray): LoadedSound? {
        val buffer = AVAudioPCMBuffer(pCMFormat = format, frameCapacity = samples.size.toUInt())
        buffer.frameLength = samples.size.toUInt()
        val target = buffer.floatChannelData?.get(0) ?: return null
        for (index in samples.indices) target[index] = samples[index] / Short.MAX_VALUE.toFloat()
        return LoadedSound { play(buffer) }
    }

    private fun play(buffer: AVAudioPCMBuffer) {
        // A call or new headphones stop the engine; a player without a running engine would crash the app
        if (!engine.running && !engine.startAndReturnError(null)) return
        val player = players[nextPlayer]
        nextPlayer = (nextPlayer + 1) % players.size
        player.scheduleBuffer(buffer, atTime = null, options = AVAudioPlayerNodeBufferInterrupts, completionHandler = null)
        player.play()
    }

    override fun release() {
        players.forEach { it.stop() }
        engine.stop()
        GameAudioSession.close()
    }
}
