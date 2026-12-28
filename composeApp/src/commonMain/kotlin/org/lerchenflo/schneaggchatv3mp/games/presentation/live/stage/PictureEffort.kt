package org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage

import io.github.erkko68.filament.AntiAliasing
import io.github.erkko68.filament.QualityLevel
import io.github.erkko68.filament.View
import org.lerchenflo.schneaggchatv3mp.games.domain.live.PictureQuality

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

/** So slow that single steps would take too long: two at once. */
private const val VERY_SLOW_PICTURE_SECONDS = 0.035f

/** 20 pictures a second. With fewer nobody can play, so it goes right to the simplest picture without asking. */
private const val HARDLY_PLAYABLE_SECONDS = 0.05f

/** So long everything has to be fast before a better picture is tried again. */
private const val SECONDS_UNTIL_BETTER = 6f

/** After each try that was too much, for a change is seen a bit. */
private const val LONGER_AFTER_FAILURE = 4f

/** What the picture of each [PictureQuality] is made of. [scale]: of its width and height. [isRough]: nothing smooths its edges or makes bright things glow. */
private enum class PictureLevel(val hasManySamples: Boolean = false, val scale: Float = 1f, val hasShadows: Boolean = true, val isRough: Boolean = false) {
    BEST(hasManySamples = true),
    FEWER_SAMPLES,
    SMALLER(scale = 0.75f),
    WITHOUT_SHADOWS(scale = 0.6f, hasShadows = false),
    ROUGH(scale = 0.45f, hasShadows = false, isRough = true),
    ROUGHEST(scale = 0.33f, hasShadows = false, isRough = true),
}

private val PictureQuality.level: PictureLevel
    get() = when (this) {
        PictureQuality.SIMPLE -> PictureLevel.ROUGHEST
        PictureQuality.VERY_LOW -> PictureLevel.ROUGH
        PictureQuality.LOW -> PictureLevel.WITHOUT_SHADOWS
        PictureQuality.MEDIUM -> PictureLevel.SMALLER
        PictureQuality.HIGH -> PictureLevel.FEWER_SAMPLES
        PictureQuality.BEST -> PictureLevel.BEST
    }

/** [picturesPerSecond] over so many [seconds] with the quality [shown], and which one is [recommended] for this device after it. */
internal data class PictureMeasurement(val picturesPerSecond: Float, val seconds: Float, val shown: PictureQuality, val recommended: PictureQuality)

/** What a player decides about the picture, asked by [PictureEffort] for every picture. */
internal interface PictureControl {
    /** Null: the device finds it out by itself. */
    val chosen: PictureQuality?

    /** What the device managed the last time. */
    val startsWith: PictureQuality

    /**
     * Is told about once a second how fast the picture is.
     * Keywords: measured, frame rate, fps, recommendation, quality
     */
    fun onMeasured(measurement: PictureMeasurement)
}

/**
 * Makes the picture simpler step by step on a device that is too slow for it, and better again when there is time. A quality chosen in the
 * [control] stays as it is, then only the recommendation changes. Without a [control] nobody can be asked, so it goes down to the simplest one.
 */
internal class PictureEffort(private val view: View, private val control: PictureControl?) {
    private var recommended = control?.startsWith ?: PictureQuality.BEST
    private var seconds = 0f
    private var pictures = 0
    private var slowTimes = 0
    private var fastSeconds = 0f
    private var secondsUntilBetter = SECONDS_UNTIL_BETTER

    /** The quality before the last try of a better one. */
    private var triedFrom: PictureQuality? = null
    private var hiccups = 0
    private var shown = PictureLevel.BEST
    private var hasGlow = false
    private var measured = recommended

    /** The quality of the next picture. */
    val wanted: PictureQuality get() = control?.chosen ?: recommended

    /**
     * Takes how long the last picture took and changes the next one if needed.
     * Keywords: picture, frame, time, quality, adjust, slow
     */
    fun onPicture(passedSeconds: Float) {
        if (wanted != measured) startMeasuring()
        watch(passedSeconds)
        show(wanted.level)
    }

    /**
     * Forgets what was measured with another quality.
     * Keywords: reset, measure, quality, changed
     */
    private fun startMeasuring() {
        measured = wanted
        seconds = 0f
        pictures = 0
        slowTimes = 0
        fastSeconds = 0f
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
        if (average > SLOW_PICTURE_SECONDS) onSlow(average) else onFast()
        control?.onMeasured(PictureMeasurement(1 / average, seconds, shown = measured, recommended = recommended))
        seconds = 0f
        pictures = 0
    }

    /**
     * Recommends a simpler picture once it was slow twice in a row. [average] in seconds for one picture.
     * Keywords: slow, simpler, quality, downscale, recommend
     */
    private fun onSlow(average: Float) {
        fastSeconds = 0f
        if (++slowTimes < SLOW_TIMES) return
        slowTimes = 0
        val steps = when {
            average > HARDLY_PLAYABLE_SECONDS -> PictureQuality.entries.size
            average > VERY_SLOW_PICTURE_SECONDS -> 2
            else -> 1
        }
        val simpler = maxOf(measured.after(-steps), lowestByItself(average))
        recommended = minOf(recommended, simpler)
        if (triedFrom != null) secondsUntilBetter *= LONGER_AFTER_FAILURE
        triedFrom = null
    }

    /**
     * How far down it goes without asking: to the simplest picture only when nobody could play otherwise, or when it came from there.
     * Keywords: lowest, limit, simplest, automatic, quality
     */
    private fun lowestByItself(average: Float): PictureQuality {
        val isAsking = control != null && control.chosen == null
        val canGoToSimplest = !isAsking || average > HARDLY_PLAYABLE_SECONDS || triedFrom == PictureQuality.SIMPLE
        return if (canGoToSimplest) PictureQuality.SIMPLE else PictureQuality.VERY_LOW
    }

    /**
     * Tries a better picture after some fast seconds. What the player chose and what runs well is recommended at least.
     * Keywords: fast, better, quality, upscale, recommend
     */
    private fun onFast() {
        slowTimes = 0
        fastSeconds += seconds
        recommended = maxOf(recommended, measured)
        if (control?.chosen != null || recommended == PictureQuality.BEST || fastSeconds < secondsUntilBetter) return
        triedFrom = recommended
        recommended = recommended.after(1)
    }

    private fun PictureQuality.after(steps: Int): PictureQuality = PictureQuality.entries[(ordinal + steps).coerceIn(PictureQuality.entries.indices)]

    /**
     * Sets the view up for this [level], nothing happens if it is already shown.
     * Keywords: apply, level, shadows, resolution, samples, view
     */
    private fun show(level: PictureLevel) {
        if (level == shown) return
        if (!shown.isRough) hasGlow = view.bloomOptions.enabled
        shown = level
        view.multiSampleAntiAliasingOptions = view.multiSampleAntiAliasingOptions.apply { enabled = level.hasManySamples }
        view.antiAliasing = if (level.hasManySamples || level.isRough) AntiAliasing.NONE else AntiAliasing.FXAA
        view.bloomOptions = view.bloomOptions.apply { enabled = hasGlow && !level.isRough }
        view.isShadowingEnabled = level.hasShadows && canStageCastShadows
        view.dynamicResolutionOptions = view.dynamicResolutionOptions.apply {
            enabled = level.scale < 1f
            minScale = floatArrayOf(level.scale, level.scale)
            maxScale = floatArrayOf(level.scale, level.scale)
            // The better one follows the edges, that is more than just bigger pixels
            quality = if (level.isRough) QualityLevel.LOW else QualityLevel.MEDIUM
        }
    }
}
