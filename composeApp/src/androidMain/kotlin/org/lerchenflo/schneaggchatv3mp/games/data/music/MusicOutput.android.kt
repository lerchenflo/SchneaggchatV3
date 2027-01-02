package org.lerchenflo.schneaggchatv3mp.games.data.music

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.koin.mp.KoinPlatform
import org.lerchenflo.schneaggchatv3mp.games.domain.music.SAMPLE_RATE

private const val BYTES_PER_FRAME = 4

/** Silent or only vibrating. */
internal val AudioManager.isMuted: Boolean get() = ringerMode != AudioManager.RINGER_MODE_NORMAL

internal actual fun newMusicOutput(): MusicOutput = AndroidMusicOutput(KoinPlatform.getKoin().get<Context>())

/**
 * Streams to an [AudioTrack]. Follows the audio focus, stays silent on a muted phone and when something else already plays,
 * and stops when the headphones are pulled out.
 */
private class AndroidMusicOutput(private val context: Context) : MusicOutput {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val attributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
    private val focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
        .setAudioAttributes(attributes)
        .setOnAudioFocusChangeListener(::onFocusChange)
        .build()
    private val deviceChanges = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = onDeviceChange(intent.action)
    }

    // Written by the player's thread and by the main thread, where the system reports changes
    @Volatile
    private var hasFocus = false
    private var track: AudioTrack? = null

    private val _isSilenced = MutableStateFlow(true)
    override val isSilenced: StateFlow<Boolean> = _isSilenced.asStateFlow()

    private val isMuted: Boolean get() = audioManager.isMuted

    override fun prepare() {
        val changes = IntentFilter(AudioManager.RINGER_MODE_CHANGED_ACTION).apply { addAction(AudioManager.ACTION_AUDIO_BECOMING_NOISY) }
        ContextCompat.registerReceiver(context, deviceChanges, changes, ContextCompat.RECEIVER_NOT_EXPORTED)
        askForFocus()
    }

    /**
     * Takes the audio focus, but never from somebody who already plays something, and not for a muted phone.
     * Keywords: audio, focus, request, music, muted
     */
    private fun askForFocus() {
        hasFocus = !isMuted && !audioManager.isMusicActive && audioManager.requestAudioFocus(focusRequest) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        updateSilenced()
    }

    private fun updateSilenced() {
        _isSilenced.value = isMuted || !hasFocus
    }

    /** Lowering the music for a short notice is done by the system. */
    private fun onFocusChange(change: Int) {
        when (change) {
            AudioManager.AUDIOFOCUS_GAIN -> hasFocus = true
            AudioManager.AUDIOFOCUS_LOSS, AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> hasFocus = false
        }
        updateSilenced()
    }

    private fun onDeviceChange(action: String?) {
        when (action) {
            AudioManager.ACTION_AUDIO_BECOMING_NOISY -> loseFocus()
            // Opened with a muted phone: the focus was never asked for
            AudioManager.RINGER_MODE_CHANGED_ACTION -> if (!hasFocus && !isMuted && track == null) askForFocus()
        }
        updateSilenced()
    }

    private fun loseFocus() {
        audioManager.abandonAudioFocusRequest(focusRequest)
        hasFocus = false
    }

    override fun start(): Boolean {
        val format = AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(SAMPLE_RATE)
            .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
            .build()
        val smallestBuffer = AudioTrack.getMinBufferSize(SAMPLE_RATE, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_16BIT)
        return try {
            track = AudioTrack.Builder()
                .setAudioAttributes(attributes)
                .setAudioFormat(format)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .setBufferSizeInBytes(maxOf(smallestBuffer, SAMPLE_RATE * BYTES_PER_FRAME * OUTPUT_BUFFER_MILLIS / 1000))
                .build()
                .apply { play() }
            true
        } catch (e: RuntimeException) {
            // The builder and play() throw when the device has no free audio track
            println("Game music: no audio track: ${e.message}")
            stop()
            false
        }
    }

    override fun write(samples: ShortArray, sampleCount: Int): Boolean =
        (track?.write(samples, 0, sampleCount, AudioTrack.WRITE_BLOCKING) ?: -1) >= 0

    override fun stop() {
        val playing = track ?: return
        track = null
        if (playing.playState == AudioTrack.PLAYSTATE_PLAYING) {
            playing.stop()
            // release() would cut off what is still in the buffer
            Thread.sleep(OUTPUT_BUFFER_MILLIS.toLong())
        }
        playing.release()
    }

    override fun release() {
        context.unregisterReceiver(deviceChanges)
        loseFocus()
        updateSilenced()
    }
}
