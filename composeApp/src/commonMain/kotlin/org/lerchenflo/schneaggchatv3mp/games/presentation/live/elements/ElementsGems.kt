package org.lerchenflo.schneaggchatv3mp.games.presentation.live.elements

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.abs
import kotlin.math.sin
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.ElementsElement

private val ThinLine = Stroke(width = 0.05f)

/** Draws gems, always with the same path. */
internal class ElementsGemPainter {
    private val path = Path()

    /** Turns with the [seconds]. */
    fun draw(scope: DrawScope, element: ElementsElement?, center: Offset, seconds: Float) = with(scope) {
        val colors = element?.colors
        val turn = 0.75f + 0.25f * abs(sin(seconds * 1.3f))
        withTransform({
            translate(center.x, center.y)
            scale(turn, 1f, pivot = Offset.Zero)
        }) {
            drawCircle(colors?.main ?: ElementsColors.whiteGem, 0.62f, Offset.Zero, alpha = 0.16f)
            gemOutline()
            drawPath(path, colors?.main ?: ElementsColors.whiteGem)
            gemFacet()
            drawPath(path, colors?.light ?: ElementsColors.glass, alpha = 0.75f)
            gemOutline()
            drawPath(path, colors?.deep ?: ElementsColors.lightIron, style = ThinLine)
        }
    }

    private fun gemOutline() {
        path.rewind()
        path.moveTo(-0.2f, -0.34f)
        path.lineTo(0.2f, -0.34f)
        path.lineTo(0.38f, -0.1f)
        path.lineTo(0f, 0.4f)
        path.lineTo(-0.38f, -0.1f)
        path.close()
    }

    private fun gemFacet() {
        path.rewind()
        path.moveTo(-0.2f, -0.34f)
        path.lineTo(0.08f, -0.34f)
        path.lineTo(-0.06f, -0.1f)
        path.lineTo(-0.38f, -0.1f)
        path.close()
    }
}
