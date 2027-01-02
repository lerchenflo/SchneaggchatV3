package org.lerchenflo.schneaggchatv3mp.games.data.sound

import org.lerchenflo.schneaggchatv3mp.games.domain.music.SAMPLE_RATE
import java.util.concurrent.ConcurrentLinkedQueue
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.Clip
import javax.sound.sampled.LineUnavailableException

private const val BYTES_PER_SAMPLE = 2

internal actual fun newSoundOutput(): SoundOutput = DesktopSoundOutput()

/** Has a [Clip] open for every sound. */
private class DesktopSoundOutput : SoundOutput {
    private val format = AudioFormat(SAMPLE_RATE.toFloat(), BYTES_PER_SAMPLE * Byte.SIZE_BITS, 1, true, false)
    private val clips = ConcurrentLinkedQueue<Clip>()

    override fun load(name: String, samples: ShortArray): LoadedSound? {
        val bytes = ByteArray(samples.size * BYTES_PER_SAMPLE) { (samples[it / 2].toInt() shr (it % 2 * Byte.SIZE_BITS)).toByte() }
        val clip = try {
            AudioSystem.getClip().apply { open(format, bytes, 0, bytes.size) }
        } catch (e: LineUnavailableException) {
            println("Game sounds: $name not loaded: ${e.message}")
            return null
        } catch (e: IllegalArgumentException) {
            // A computer without any sound output
            println("Game sounds: $name not loaded: ${e.message}")
            return null
        }
        clips += clip
        return LoadedSound {
            clip.stop()
            clip.framePosition = 0
            clip.start()
        }
    }

    override fun release() = clips.forEach { it.close() }
}
