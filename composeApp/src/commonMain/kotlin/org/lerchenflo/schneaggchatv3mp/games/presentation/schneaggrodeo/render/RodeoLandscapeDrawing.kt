package org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggrodeo.render

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.DrawScope
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggrodeo.RodeoMushroomUi
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggrodeo.RodeoSectionUi
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.sin

// The landscape behind the track: forests, and
// the magic mushrooms growing on the track.

private const val TREE_SPACING = 14f

/** A section of landscape: a forest. */
internal fun DrawScope.drawSection(section: RodeoSectionUi, context: RodeoDrawContext) = drawForest(section, context)

/** Conifers of different heights, only the ones in the picture. */
private fun DrawScope.drawForest(forest: RodeoSectionUi, context: RodeoDrawContext) {
    val unit = context.unit
    val visibleWidth = size.width / unit
    val first = maxOf(0, floor(-forest.x / TREE_SPACING).toInt() - 1)
    val last = minOf((forest.width / TREE_SPACING).toInt(), floor((visibleWidth - forest.x) / TREE_SPACING).toInt() + 2)
    for (index in first..last) {
        val treeX = forest.x + index * TREE_SPACING + 5f * cloudNoise(forest.seed, index)
        val height = 30f + 22f * cloudNoise(forest.seed, index + 100)
        val width = height * 0.42f
        fun p(dx: Float, y: Float) = context.p(treeX + dx, y)
        drawRect(TREE_TRUNK, p(-1f, height * 0.25f), Size(2f * unit, height * 0.25f * unit))
        val leaves = if (index % 2 == 0) TREE_LEAVES else TREE_LEAVES_DARK
        // Three stacked tiers, narrowing to the top
        listOf(0.2f to 1f, 0.45f to 0.78f, 0.68f to 0.55f).forEach { (bottom, widthShare) ->
            val tierWidth = width * widthShare
            drawPath(
                polygonPath(::p, -tierWidth / 2f to height * bottom, 0f to height * (bottom + 0.34f), tierWidth / 2f to height * bottom),
                leaves
            )
        }
    }
}

/** A red toadstool with white dots, its stem standing on the ground. */
internal fun DrawScope.drawMushroom(mushroom: RodeoMushroomUi, context: RodeoDrawContext) {
    val unit = context.unit
    fun p(dx: Float, y: Float) = context.p(mushroom.x + dx, y)
    drawRoundRect(MUSHROOM_STEM, p(-0.7f, 2.2f), Size(1.4f * unit, 2.2f * unit), CornerRadius(0.5f * unit))
    val cap = Path().apply {
        val left = p(-2.2f, 2f)
        val right = p(2.2f, 2f)
        val top = p(0f, 5.2f)
        moveTo(left.x, left.y)
        cubicTo(left.x, top.y, right.x, top.y, right.x, right.y)
        close()
    }
    drawPath(cap, MUSHROOM_RED)
    listOf(-1.1f to 3.1f, 0.4f to 3.9f, 1.3f to 2.8f).forEachIndexed { index, (dx, y) ->
        drawCircle(MUSHROOM_DOTS, radius = (0.3f + 0.15f * cloudNoise(mushroom.seed, index)) * unit, center = p(dx, y))
    }
}

/** A few swirls over the picture while a slow-motion mushroom works. */
internal fun DrawScope.drawSlowMotionHaze(color: Color, unit: Float, distance: Float) {
    drawRect(color.copy(alpha = 0.08f))
    repeat(5) { index ->
        val center = Offset(
            (cloudNoise(index, 1) * size.width + distance * unit * 0.1f) % size.width,
            cloudNoise(index, 2) * size.height
        )
        drawCircle(color.copy(alpha = 0.1f), radius = (4f + 3f * cloudNoise(index, 3)) * unit, center = center)
    }
}

/** Points along each edge of the wobbly outline. */
private const val WOBBLE_STEPS = 24
/** Ripples per unit along the outline (6 per edge); 9 full waves around, so they meet where they began. */
private const val WOBBLE_WAVES = 0.75f * PI.toFloat()

/**
 * A mushroom works: a wavy band creeps in from every edge of the picture, [strength] 0..1 thick,
 * rippling with [clock]; two bands in [outer] and [inner] color, out of step with each other.
 */
internal fun DrawScope.drawWobblyOutline(strength: Float, clock: Float, unit: Float, outer: Color, inner: Color) {
    fun band(depth: Float, phase: Float) = Path().apply {
        fillType = PathFillType.EvenOdd
        addRect(Rect(Offset.Zero, size))
        val w = size.width
        val h = size.height
        val deepest = depth * strength
        // Inner edge, clockwise from the top left: how far in it reaches ripples along the edge
        fun inset(along: Float) = deepest * (0.55f + 0.45f * sin(along * WOBBLE_WAVES + clock * 5f + phase))
        fun along(from: Float, to: Float, step: Int) = from + (to - from) * step / WOBBLE_STEPS.toFloat()
        moveTo(deepest, inset(0f))
        for (i in 0..WOBBLE_STEPS) lineTo(along(deepest, w - deepest, i), inset(along(0f, 6f, i)))
        for (i in 0..WOBBLE_STEPS) lineTo(w - inset(along(6f, 12f, i)), along(deepest, h - deepest, i))
        for (i in 0..WOBBLE_STEPS) lineTo(along(w - deepest, deepest, i), h - inset(along(12f, 18f, i)))
        for (i in 0..WOBBLE_STEPS) lineTo(inset(along(18f, 24f, i)), along(h - deepest, deepest, i))
        close()
    }
    drawPath(band(3.2f * unit, 0f), outer.copy(alpha = 0.45f))
    drawPath(band(1.8f * unit, PI.toFloat()), inner.copy(alpha = 0.55f))
}
