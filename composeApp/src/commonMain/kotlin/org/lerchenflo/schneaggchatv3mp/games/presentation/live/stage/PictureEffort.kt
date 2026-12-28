package org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage

import io.github.erkko68.filament.AntiAliasing
import io.github.erkko68.filament.QualityLevel
import io.github.erkko68.filament.View

private const val WATCHED_PICTURES = 45

/** On a very slow device so many pictures take far too long. */
private const val WATCHED_SECONDS = 1.5f

/** So often in a row, for a moment every device can be busy with something else. */
private const val SLOW_TIMES = 2

/** With 60 pictures a second that is every tenth one missing, which already looks like stuttering. */
private const val SLOW_PICTURE_SECONDS = 0.0183f

/** One long picture is something else, e.g. the app coming back from the background. Some in a row are a device that is far too slow. */
private const val HICCUP_SECONDS = 0.12f
private const val HICCUPS_IN_A_ROW = 2
private const val LONGEST_PICTURE_SECONDS = 1f

/** So slow that single steps would take too long: two at once, or right to the simplest picture. */
private const val VERY_SLOW_PICTURE_SECONDS = 0.035f
private const val HARDLY_MOVING_SECONDS = 0.08f

/** So long everything has to be fast before a better picture is tried again. */
private const val SECONDS_UNTIL_BETTER = 6f

/** After each try that was too much, for a change is seen a bit. */
private const val LONGER_AFTER_FAILURE = 4f

/** From the most beautiful picture to the fastest one. [isPlain]: only what is needed to play, see [RunnerStage.isPlain]. */
private enum class PictureLevel(val hasManySamples: Boolean = false, val scale: Float = 1f, val hasShadows: Boolean = true, val isPlain: Boolean = false) {
    BEST(hasManySamples = true),
    FEWER_SAMPLES,
    SMALLER(scale = 0.8f),
    SMALLEST(scale = 0.65f),
    WITHOUT_SHADOWS(scale = 0.65f, hasShadows = false),
    PLAIN(scale = 0.5f, hasShadows = false, isPlain = true),
}

/**
 * Makes the picture simpler step by step on a device that is too slow for it, and better again when there is time. The player can also ask for the simplest one.
 * [onMeasured] is told about once a second how many pictures there were in each second, and how many seconds that was measured.
 */
internal class PictureEffort(private val view: View, private val onMeasured: (picturesPerSecond: Float, seconds: Float) -> Unit) {
    private var level = PictureLevel.BEST
    private var seconds = 0f
    private var pictures = 0
    private var slowTimes = 0
    private var fastSeconds = 0f
    private var secondsUntilBetter = SECONDS_UNTIL_BETTER
    private var isTrying = false
    private var hiccups = 0
    private var shown = level

    val isPlain: Boolean get() = shown.isPlain

    fun onPicture(passedSeconds: Float, wantsPlain: Boolean) {
        watch(passedSeconds)
        show(if (wantsPlain) PictureLevel.PLAIN else level)
    }

    /**
     * Counts the pictures until there are enough to judge, single long ones are left out.
     * Keywords: measure, frame rate, fps, average, slow, pictures
     */
    private fun watch(passedSeconds: Float) {
        hiccups = if (passedSeconds > HICCUP_SECONDS) hiccups + 1 else 0
        if (hiccups in 1..HICCUPS_IN_A_ROW) return
        seconds += passedSeconds.coerceAtMost(LONGEST_PICTURE_SECONDS)
        if (++pictures < WATCHED_PICTURES && seconds < WATCHED_SECONDS) return
        val average = seconds / pictures
        onMeasured(1 / average, seconds)
        if (average > SLOW_PICTURE_SECONDS) onSlow(average) else onFast()
        seconds = 0f
        pictures = 0
    }

    private fun onSlow(average: Float) {
        fastSeconds = 0f
        if (++slowTimes < SLOW_TIMES) return
        slowTimes = 0
        if (isTrying) secondsUntilBetter *= LONGER_AFTER_FAILURE
        isTrying = false
        change(
            by = when {
                average > HARDLY_MOVING_SECONDS -> PictureLevel.entries.size
                average > VERY_SLOW_PICTURE_SECONDS -> 2
                else -> 1
            },
        )
    }

    private fun onFast() {
        slowTimes = 0
        fastSeconds += seconds
        if (level == PictureLevel.BEST || fastSeconds < secondsUntilBetter) return
        fastSeconds = 0f
        isTrying = true
        change(by = -1)
    }

    private fun change(by: Int) {
        level = PictureLevel.entries[(level.ordinal + by).coerceIn(PictureLevel.entries.indices)]
    }

    private fun show(level: PictureLevel) {
        if (level == shown) return
        shown = level
        view.multiSampleAntiAliasingOptions = view.multiSampleAntiAliasingOptions.apply { enabled = level.hasManySamples }
        view.antiAliasing = if (level.hasManySamples || level.isPlain) AntiAliasing.NONE else AntiAliasing.FXAA
        view.isShadowingEnabled = level.hasShadows && canStageCastShadows
        view.dynamicResolutionOptions = view.dynamicResolutionOptions.apply {
            enabled = level.scale < 1f
            minScale = floatArrayOf(level.scale, level.scale)
            maxScale = floatArrayOf(level.scale, level.scale)
            // The better one follows the edges, that is more than just bigger pixels
            quality = if (level.isPlain) QualityLevel.LOW else QualityLevel.MEDIUM
        }
    }
}
