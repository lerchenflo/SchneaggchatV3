package org.lerchenflo.schneaggchatv3mp.games.data.music

private const val SIDES = 2

/** Frames (one sample per side) a change from silent to full takes: a quarter of a second. */
private const val FULL_FADE_FRAMES = 11_025

/** Changes the loudness of samples without a jump. It starts silent. */
internal class Fader {
    private var loudness = 0f
    private val output = ShortArray(CHUNK_SAMPLES)

    /**
     * Gives up to [CHUNK_SAMPLES] of the [samples] from [start] on, on their way to the loudness [target] (0 to 1). The result is overwritten by the next call.
     * Keywords: fade, loudness, volume, samples, chunk
     */
    fun faded(samples: ShortArray, start: Int, count: Int, target: Float): ShortArray {
        for (frame in 0 until count / SIDES) {
            loudness += (target - loudness).coerceIn(-1f / FULL_FADE_FRAMES, 1f / FULL_FADE_FRAMES)
            val index = frame * SIDES
            output[index] = (samples[start + index] * loudness).toInt().toShort()
            output[index + 1] = (samples[start + index + 1] * loudness).toInt().toShort()
        }
        return output
    }

    companion object {
        /** About 23 ms in stereo. */
        const val CHUNK_SAMPLES = 2048
    }
}
