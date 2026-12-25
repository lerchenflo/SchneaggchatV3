package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage

import io.github.erkko68.filament.View

private const val WATCHED_PICTURES = 90

/** So often in a row, for a moment every device can be busy with something else. */
private const val SLOW_TIMES = 2

/** Longer than that on average is below 50 pictures a second. */
private const val SLOW_PICTURE_SECONDS = 0.0205f

/** A single long one is something else, e.g. the app coming back from the background. */
private const val HICCUP_SECONDS = 0.12f
private const val COARSE_SCALE = 0.7f

/** Makes the picture simpler step by step on a device that is too slow for it. It never goes back up, that would be seen each time. */
internal class PictureEffort(private val view: View) {
    private val simplifications = ArrayDeque(listOf(::drawCoarser, ::leaveOutSmoothEdges, ::leaveOutShadows))
    private var seconds = 0f
    private var pictures = 0
    private var slowTimes = 0

    fun onPicture(passedSeconds: Float) {
        if (simplifications.isEmpty() || passedSeconds > HICCUP_SECONDS) return
        seconds += passedSeconds
        if (++pictures < WATCHED_PICTURES) return
        slowTimes = if (seconds / pictures > SLOW_PICTURE_SECONDS) slowTimes + 1 else 0
        if (slowTimes >= SLOW_TIMES) simplifications.removeFirst().invoke()
        seconds = 0f
        pictures = 0
    }

    private fun drawCoarser() {
        view.dynamicResolutionOptions = view.dynamicResolutionOptions.apply {
            enabled = true
            minScale = floatArrayOf(COARSE_SCALE, COARSE_SCALE)
            maxScale = floatArrayOf(COARSE_SCALE, COARSE_SCALE)
        }
    }

    private fun leaveOutShadows() {
        view.isShadowingEnabled = false
    }

    private fun leaveOutSmoothEdges() {
        view.multiSampleAntiAliasingOptions = view.multiSampleAntiAliasingOptions.apply { enabled = false }
    }
}
