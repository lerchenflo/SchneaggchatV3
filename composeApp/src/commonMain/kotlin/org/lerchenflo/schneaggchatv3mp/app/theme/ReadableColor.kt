package org.lerchenflo.schneaggchatv3mp.app.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

/** WCAG AA contrast for normal text. */
private const val MIN_TEXT_CONTRAST = 4.5f

private const val MIX_STEPS = 10

/**
 * This color when it is readable on [background], else mixed with [textColor] just as far
 * as needed. All colors must be opaque, else the contrast is wrong.
 */
fun Color.readableOn(background: Color, textColor: Color): Color =
    (0..MIX_STEPS)
        .map { step -> lerp(this, textColor, step / MIX_STEPS.toFloat()) }
        .firstOrNull { contrastRatio(it, background) >= MIN_TEXT_CONTRAST }
        ?: textColor

internal fun contrastRatio(first: Color, second: Color): Float {
    val firstLuminance = first.luminance()
    val secondLuminance = second.luminance()
    return (maxOf(firstLuminance, secondLuminance) + 0.05f) / (minOf(firstLuminance, secondLuminance) + 0.05f)
}
