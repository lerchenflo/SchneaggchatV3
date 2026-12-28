package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer

import org.lerchenflo.schneaggchatv3mp.games.domain.live.PictureQuality
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.PictureMeasurement

/** In pictures a second. */
private const val SLOW_BELOW = 40f

/** For a moment every device can be busy. */
private const val SLOW_SECONDS = 5f

/** What helps a device that is too slow: another [quality]. [isSwitched]: it is already on, otherwise the player is asked. */
internal data class SlowPictureHelp(val quality: PictureQuality, val isSwitched: Boolean)

/** Decides from the measured pictures a second when the player hears about a slow picture. [RacerLiveViewModel] asks it for each race anew. */
internal class SlowPictureWatch {
    private var slowSeconds = 0f
    private var hasProposed = false
    private var hasToldSwitch = false

    /**
     * Takes the next [measurement]. Null: nothing to say. [chosen] by the player, null for automatic: then the device
     * first tries everything but the simple picture by itself. Each message comes once.
     * Keywords: fps, frame rate, slow, simple picture, propose, automatic
     */
    fun follow(measurement: PictureMeasurement, chosen: PictureQuality?): SlowPictureHelp? {
        val simplest = PictureQuality.SIMPLE
        if (chosen == null && measurement.shown != simplest && measurement.recommended == simplest) return tellSwitch()
        val proposed = if (chosen == null) simplest else measurement.recommended
        val hasTriedAll = chosen != null || measurement.shown == PictureQuality.VERY_LOW
        val isSlow = measurement.picturesPerSecond < SLOW_BELOW && hasTriedAll && proposed < measurement.shown
        slowSeconds = if (isSlow) slowSeconds + measurement.seconds else 0f
        if (hasProposed || slowSeconds < SLOW_SECONDS) return null
        hasProposed = true
        return SlowPictureHelp(proposed, isSwitched = false)
    }

    private fun tellSwitch(): SlowPictureHelp? = SlowPictureHelp(PictureQuality.SIMPLE, isSwitched = true).takeUnless { hasToldSwitch }.also { hasToldSwitch = true }
}
