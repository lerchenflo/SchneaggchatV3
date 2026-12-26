package org.lerchenflo.schneaggchatv3mp.games.presentation.live.elements

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.exp
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.ElementsLevel

/** With fields smaller than this nobody sees any more what is what. */
private val SMALLEST_FIELD: Dp = 15.dp

/** So many fields beside each other are enough to see what comes. */
private const val CLOSE_COLUMNS = 14
private const val SOFTNESS_SECONDS = 0.22

/** On a phone held upright the whole level would be tiny. */
internal fun isTooNarrowFor(level: ElementsLevel, width: Dp): Boolean = width / level.columns < SMALLEST_FIELD

/** Which part of the level is seen in a picture of this [size]: all of it, or, when that [isClose], the part around a figure. */
internal class ElementsCamera(private val size: Size, private val level: ElementsLevel, val isClose: Boolean) {
    /** In pixels. */
    val field: Float = when {
        isClose -> minOf(size.height / level.rowCount, size.width / CLOSE_COLUMNS)
        else -> minOf(size.height / level.rowCount, size.width / level.columns)
    }
    val shownColumns: Float = size.width / field
    val shownRows: Float = size.height / field

    /** The upper left corner of the picture, in fields. */
    var left = placeOf(middle = level.columns / 2.0, shown = shownColumns, all = level.columns)
        private set
    var top = placeOf(middle = level.rowCount / 2.0, shown = shownRows, all = level.rowCount)
        private set
    private var isPlaced = false

    fun follow(x: Double, y: Double, seconds: Double) {
        val wantedLeft = placeOf(x, shownColumns, level.columns)
        val wantedTop = placeOf(y, shownRows, level.rowCount)
        val share = if (isPlaced) (1 - exp(-seconds / SOFTNESS_SECONDS)).toFloat() else 1f
        isPlaced = true
        left += (wantedLeft - left) * share
        top += (wantedTop - top) * share
    }

    /** Never beyond the edge of the level, and in the middle when there is room left. */
    private fun placeOf(middle: Double, shown: Float, all: Int): Float =
        if (shown >= all) (all - shown) / 2 else (middle.toFloat() - shown / 2).coerceIn(0f, all - shown)
}
