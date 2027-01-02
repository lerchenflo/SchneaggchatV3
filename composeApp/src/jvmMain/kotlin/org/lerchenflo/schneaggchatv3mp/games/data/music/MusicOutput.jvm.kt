package org.lerchenflo.schneaggchatv3mp.games.data.music

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.lerchenflo.schneaggchatv3mp.games.domain.music.SAMPLE_RATE
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.LineUnavailableException
import javax.sound.sampled.SourceDataLine

private const val BITS_PER_SAMPLE = 16
private const val SIDES = 2
private const val BYTES_PER_SAMPLE = 2

internal actual fun newMusicOutput(): MusicOutput = DesktopMusicOutput()

/** Streams to the computer's sound output. Java can't tell whether another program plays something, so it never has to be silent. */
private class DesktopMusicOutput : MusicOutput {
    private var line: SourceDataLine? = null

    override val isSilenced: StateFlow<Boolean> = MutableStateFlow(false).asStateFlow()

    override fun prepare() = Unit

    override fun start(): Boolean {
        val format = AudioFormat(SAMPLE_RATE.toFloat(), BITS_PER_SAMPLE, SIDES, true, false)
        return try {
            line = AudioSystem.getSourceDataLine(format).apply {
                open(format, SAMPLE_RATE * SIDES * BYTES_PER_SAMPLE * OUTPUT_BUFFER_MILLIS / 1000)
                start()
            }
            true
        } catch (e: LineUnavailableException) {
            println("Game music: no sound output: ${e.message}")
            false
        } catch (e: IllegalArgumentException) {
            // A computer without any sound output
            println("Game music: no sound output: ${e.message}")
            false
        }
    }

    override fun write(samples: ShortArray, sampleCount: Int): Boolean {
        val line = line ?: return false
        val bytes = ByteArray(sampleCount * BYTES_PER_SAMPLE)
        for (index in 0 until sampleCount) {
            bytes[index * 2] = samples[index].toByte()
            bytes[index * 2 + 1] = (samples[index].toInt() shr 8).toByte()
        }
        return line.write(bytes, 0, bytes.size) == bytes.size
    }

    override fun stop() {
        line?.let {
            it.drain()
            it.close()
        }
        line = null
    }

    override fun release() = Unit
}
