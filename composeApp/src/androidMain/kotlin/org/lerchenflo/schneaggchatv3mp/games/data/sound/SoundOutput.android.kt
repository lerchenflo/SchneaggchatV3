package org.lerchenflo.schneaggchatv3mp.games.data.sound

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import org.koin.mp.KoinPlatform
import org.lerchenflo.schneaggchatv3mp.games.data.music.isMuted
import org.lerchenflo.schneaggchatv3mp.games.domain.music.SAMPLE_RATE
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder

private const val MOST_SOUNDS_AT_ONCE = 8
private const val WAV_HEADER_BYTES = 44

/** Bytes of the header that come after the field with the file's size. */
private const val WAV_BYTES_AFTER_SIZE = 36
private const val WAV_FORMAT_BYTES = 16
private const val WAV_PCM: Short = 1
private const val BYTES_PER_SAMPLE = 2

internal actual fun newSoundOutput(): SoundOutput = AndroidSoundOutput(KoinPlatform.getKoin().get<Context>())

/** Plays through a [SoundPool], Android's player for short sounds of games. It takes no samples, only files. */
private class AndroidSoundOutput(context: Context) : SoundOutput {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val folder = File(context.cacheDir, "game_sounds")
    private val pool = SoundPool.Builder()
        .setMaxStreams(MOST_SOUNDS_AT_ONCE)
        .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
        .build()

    private val isSilent: Boolean get() = audioManager.isMuted || audioManager.mode != AudioManager.MODE_NORMAL

    override fun load(name: String, samples: ShortArray): LoadedSound? {
        // The same name every time: the files of the last game are overwritten instead of piling up
        val file = File(folder, "$name.wav")
        try {
            folder.mkdirs()
            file.writeBytes(wavOf(samples))
        } catch (e: IOException) {
            println("Game sounds: $name not written: ${e.message}")
            return null
        }
        val id = pool.load(file.path, 1)
        return LoadedSound { if (!isSilent) pool.play(id, 1f, 1f, 1, 0, 1f) }
    }

    override fun release() = pool.release()
}

/**
 * Packs samples for one loudspeaker into the bytes of a WAV file.
 * Keywords: wav, file, header, samples, bytes
 */
private fun wavOf(samples: ShortArray): ByteArray {
    val soundBytes = samples.size * BYTES_PER_SAMPLE
    return ByteBuffer.allocate(WAV_HEADER_BYTES + soundBytes).order(ByteOrder.LITTLE_ENDIAN).apply {
        put("RIFF".encodeToByteArray())
        putInt(WAV_BYTES_AFTER_SIZE + soundBytes)
        put("WAVEfmt ".encodeToByteArray())
        putInt(WAV_FORMAT_BYTES)
        putShort(WAV_PCM)
        putShort(1) // One loudspeaker
        putInt(SAMPLE_RATE)
        putInt(SAMPLE_RATE * BYTES_PER_SAMPLE)
        putShort(BYTES_PER_SAMPLE.toShort())
        putShort((BYTES_PER_SAMPLE * Byte.SIZE_BITS).toShort())
        put("data".encodeToByteArray())
        putInt(soundBytes)
        samples.forEach(::putShort)
    }.array()
}
