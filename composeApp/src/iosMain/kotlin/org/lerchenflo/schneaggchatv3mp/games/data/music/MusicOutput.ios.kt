@file:OptIn(ExperimentalForeignApi::class)

package org.lerchenflo.schneaggchatv3mp.games.data.music

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.get
import kotlinx.cinterop.set
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.lerchenflo.schneaggchatv3mp.games.domain.music.SAMPLE_RATE
import platform.AVFAudio.AVAudioEngine
import platform.AVFAudio.AVAudioFormat
import platform.AVFAudio.AVAudioPCMBuffer
import platform.AVFAudio.AVAudioPlayerNode
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryAmbient
import platform.AVFAudio.AVAudioSessionInterruptionNotification
import platform.AVFAudio.AVAudioSessionInterruptionTypeBegan
import platform.AVFAudio.AVAudioSessionInterruptionTypeKey
import platform.AVFAudio.AVAudioSessionRouteChangeNotification
import platform.AVFAudio.AVAudioSessionRouteChangeReasonKey
import platform.AVFAudio.AVAudioSessionRouteChangeReasonOldDeviceUnavailable
import platform.AVFAudio.AVAudioSessionSetActiveOptionNotifyOthersOnDeactivation
import platform.AVFAudio.AVAudioSessionSilenceSecondaryAudioHintNotification
import platform.AVFAudio.secondaryAudioShouldBeSilencedHint
import platform.AVFAudio.setActive
import platform.Foundation.NSNotification
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSNumber
import platform.darwin.DISPATCH_TIME_NOW
import platform.darwin.NSEC_PER_SEC
import platform.darwin.NSObjectProtocol
import platform.darwin.dispatch_semaphore_create
import platform.darwin.dispatch_semaphore_signal
import platform.darwin.dispatch_semaphore_wait
import platform.darwin.dispatch_time

private const val SIDES = 2

internal actual fun newMusicOutput(): MusicOutput = IosMusicOutput()

/**
 * Streams to an [AVAudioEngine]. The category Ambient is Apple's for music a game can do without: the silent switch mutes it.
 * It would play over the user's own music, so the hint of the system decides there.
 */
private class IosMusicOutput : MusicOutput {
    private val session = AVAudioSession.sharedInstance()
    private var categoryBefore: String? = null
    private var observers = emptyList<NSObjectProtocol>()

    private var isInterrupted = false
    private var isUnplugged = false

    private var engine: AVAudioEngine? = null
    private var node: AVAudioPlayerNode? = null
    private val format = AVAudioFormat(standardFormatWithSampleRate = SAMPLE_RATE.toDouble(), channels = SIDES.toUInt())
    private var freeBuffers = dispatch_semaphore_create(0)

    private val _isSilenced = MutableStateFlow(true)
    override val isSilenced: StateFlow<Boolean> = _isSilenced.asStateFlow()

    override fun prepare() {
        categoryBefore = session.category
        session.setCategory(AVAudioSessionCategoryAmbient, error = null)
        // Without an active session the system doesn't report changes
        session.setActive(true, error = null)
        isInterrupted = false
        isUnplugged = false
        observers = listOf(
            observe(AVAudioSessionSilenceSecondaryAudioHintNotification) { },
            observe(AVAudioSessionInterruptionNotification) { isInterrupted = it.reason(AVAudioSessionInterruptionTypeKey) == AVAudioSessionInterruptionTypeBegan },
            observe(AVAudioSessionRouteChangeNotification) {
                if (it.reason(AVAudioSessionRouteChangeReasonKey) == AVAudioSessionRouteChangeReasonOldDeviceUnavailable) isUnplugged = true
            },
        )
        updateSilenced()
    }

    private fun observe(name: String?, onChange: (NSNotification) -> Unit): NSObjectProtocol =
        NSNotificationCenter.defaultCenter.addObserverForName(name, `object` = null, queue = null) { notification ->
            notification?.let(onChange)
            updateSilenced()
        }

    private fun NSNotification.reason(key: String?): ULong? = (userInfo?.get(key) as? NSNumber)?.unsignedLongValue

    private fun updateSilenced() {
        _isSilenced.value = isInterrupted || isUnplugged || session.secondaryAudioShouldBeSilencedHint
    }

    override fun start(): Boolean {
        val newEngine = AVAudioEngine()
        val newNode = AVAudioPlayerNode()
        newEngine.attachNode(newNode)
        newEngine.connect(newNode, to = newEngine.mainMixerNode, format = format)
        if (!newEngine.startAndReturnError(null)) return false
        newNode.play()
        freeBuffers = dispatch_semaphore_create(BUFFER_COUNT)
        engine = newEngine
        node = newNode
        return true
    }

    override fun write(samples: ShortArray, sampleCount: Int): Boolean {
        val node = node ?: return false
        val free = freeBuffers
        // An engine the system has stopped gives no buffer back
        if (dispatch_semaphore_wait(free, dispatch_time(DISPATCH_TIME_NOW, NSEC_PER_SEC.toLong())) != 0L) return false
        val frameCount = sampleCount / SIDES
        val buffer = AVAudioPCMBuffer(pCMFormat = format, frameCapacity = frameCount.toUInt())
        buffer.frameLength = frameCount.toUInt()
        val sides = buffer.floatChannelData ?: return false
        for (side in 0 until SIDES) {
            val target = sides[side] ?: return false
            for (frame in 0 until frameCount) target[frame] = samples[frame * SIDES + side] / Short.MAX_VALUE.toFloat()
        }
        node.scheduleBuffer(buffer, completionHandler = { dispatch_semaphore_signal(free) })
        return true
    }

    override fun stop() {
        // All buffers are free again once everything was heard
        val played = dispatch_time(DISPATCH_TIME_NOW, 2L * OUTPUT_BUFFER_MILLIS * NANOS_PER_MILLI)
        if (node != null) repeat(BUFFER_COUNT.toInt()) { dispatch_semaphore_wait(freeBuffers, played) }
        // A semaphore must not be freed with less than it was created with
        if (node != null) repeat(BUFFER_COUNT.toInt()) { dispatch_semaphore_signal(freeBuffers) }
        node?.stop()
        engine?.stop()
        node = null
        engine = null
    }

    override fun release() {
        observers.forEach(NSNotificationCenter.defaultCenter::removeObserver)
        observers = emptyList()
        session.setActive(false, withOptions = AVAudioSessionSetActiveOptionNotifyOthersOnDeactivation, error = null)
        categoryBefore?.let { session.setCategory(it, error = null) }
        _isSilenced.value = true
    }

    private companion object {
        const val NANOS_PER_MILLI = 1_000_000L

        /** Each holds 23 ms, together about [OUTPUT_BUFFER_MILLIS]. */
        const val BUFFER_COUNT = 8L
    }
}
