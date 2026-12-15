package org.lerchenflo.schneaggchatv3mp.app.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color

/**
 * The same scheme with accent colors that are readable as text on the app's surfaces, and
 * with readable text on those accents. Accents that are readable already stay unchanged.
 */
fun ColorScheme.withReadableAccents(): ColorScheme {
    val readablePrimary = readableAccent(primary)
    val readableSecondary = readableAccent(secondary)
    val readableTertiary = readableAccent(tertiary)
    val readableError = readableAccent(error)
    return copy(
        primary = readablePrimary,
        onPrimary = readableOnAccent(onPrimary, readablePrimary),
        secondary = readableSecondary,
        onSecondary = readableOnAccent(onSecondary, readableSecondary),
        tertiary = readableTertiary,
        onTertiary = readableOnAccent(onTertiary, readableTertiary),
        error = readableError,
        onError = readableOnAccent(onError, readableError),
    )
}

/** Screens use [ColorScheme.surface], dialogs [ColorScheme.surfaceContainerHigh]. */
private fun ColorScheme.readableAccent(accent: Color): Color = accent
    .readableOn(surface, textColor = onSurface)
    .readableOn(surfaceContainerHigh, textColor = onSurface)

private fun ColorScheme.readableOnAccent(content: Color, accent: Color): Color =
    content.readableOn(accent, textColor = maxOf(surface, onSurface, compareBy<Color> { contrastRatio(it, accent) }))
