package org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage

import io.github.erkko68.filament.AntiAliasing
import io.github.erkko68.filament.QualityLevel
import io.github.erkko68.filament.View

private const val WATCHED_PICTURES = 45

/** So often in a row, for a moment every device can be busy with something else. */
private const val SLOW_TIMES = 2

/** With 60 pictures a second that is every tenth one missing, which already looks like stuttering. */
private const val SLOW_PICTURE_SECONDS = 0.0183f

/** A single long one is something else, e.g. the app coming back from the background. */
private const val HICCUP_SECONDS = 0.12f

/** So long everything has to be fast before a better picture is tried again. */
private const val SECONDS_UNTIL_BETTER = 6f

/** After each try that was too much, for a change is seen a bit. */
private const val LONGER_AFTER_FAILURE = 4f

/** From the most beautiful picture to the fastest one, in all of them the edges are smooth. */
private enum class PictureLevel(val hasManySamples: Boolean = false, val scale: Float = 1f, val hasShadows: Boolean = true) {
    BEST(hasManySamples = true),
    FEWER_SAMPLES,
    SMALLER(scale = 0.8f),
    SMALLEST(scale = 0.65f),
    WITHOUT_SHADOWS(scale = 0.65f, hasShadows = false),
}

/** Makes the picture simpler step by step on a device that is too slow for it, and better again when there is time. */
internal class PictureEffort(private val view: View) {
    private var level = PictureLevel.BEST
    private var seconds = 0f
    private var pictures = 0
    private var slowTimes = 0
    private var fastSeconds = 0f
    private var secondsUntilBetter = SECONDS_UNTIL_BETTER
    private var isTrying = false

    fun onPicture(passedSeconds: Float) {
        if (passedSeconds > HICCUP_SECONDS) return
        seconds += passedSeconds
        if (++pictures < WATCHED_PICTURES) return
        if (seconds / pictures > SLOW_PICTURE_SECONDS) onSlow() else onFast()
        seconds = 0f
        pictures = 0
    }

    private fun onSlow() {
        fastSeconds = 0f
        if (++slowTimes < SLOW_TIMES) return
        slowTimes = 0
        if (isTrying) secondsUntilBetter *= LONGER_AFTER_FAILURE
        isTrying = false
        change(by = 1)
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
        level = PictureLevel.entries.getOrNull(level.ordinal + by) ?: return
        view.multiSampleAntiAliasingOptions = view.multiSampleAntiAliasingOptions.apply { enabled = level.hasManySamples }
        view.antiAliasing = if (level.hasManySamples) AntiAliasing.NONE else AntiAliasing.FXAA
        view.isShadowingEnabled = level.hasShadows && canStageCastShadows
        view.dynamicResolutionOptions = view.dynamicResolutionOptions.apply {
            enabled = level.scale < 1f
            minScale = floatArrayOf(level.scale, level.scale)
            maxScale = floatArrayOf(level.scale, level.scale)
            // Not just bigger pixels: it follows the edges
            quality = QualityLevel.MEDIUM
        }
    }
}
