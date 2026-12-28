package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer

/** In pictures a second. */
private const val HARDLY_PLAYABLE_BELOW = 20f
private const val SLOW_BELOW = 40f

/** For a moment every device can be busy, and by then the picture has already got simpler in small steps. */
private const val HARDLY_PLAYABLE_SECONDS = 2.5f
private const val SLOW_SECONDS = 6f

/** What helps a device that is too slow: to propose the simple picture to the player, or to switch it on at once. */
internal enum class SlowPictureHelp { PROPOSE, SWITCH }

/** Decides from the measured pictures a second when the simple picture is needed. [RacerLiveViewModel] asks it and does what it says. */
internal class SlowPictureWatch {
    private var hardlyPlayableFor = 0f
    private var slowFor = 0f

    /**
     * Takes the next measurement over so many [seconds]. Null: fast enough, or not slow for long enough yet.
     * Keywords: fps, frame rate, slow, simple picture, propose, automatic
     */
    fun follow(picturesPerSecond: Float, seconds: Float): SlowPictureHelp? {
        hardlyPlayableFor = if (picturesPerSecond < HARDLY_PLAYABLE_BELOW) hardlyPlayableFor + seconds else 0f
        slowFor = if (picturesPerSecond < SLOW_BELOW) slowFor + seconds else 0f
        return when {
            hardlyPlayableFor >= HARDLY_PLAYABLE_SECONDS -> SlowPictureHelp.SWITCH
            slowFor >= SLOW_SECONDS -> SlowPictureHelp.PROPOSE
            else -> null
        }
    }
}
