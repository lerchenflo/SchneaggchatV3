package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

private const val SIDE = 24f
private const val BEAMS = 4

/** The lamp with straight beams, as on the dashboard of every car. */
internal val HighBeamIcon: ImageVector by lazy {
    ImageVector.Builder(name = "HighBeam", defaultWidth = SIDE.dp, defaultHeight = SIDE.dp, viewportWidth = SIDE, viewportHeight = SIDE).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(12.5f, 5f)
            curveTo(19f, 5f, 22f, 8.5f, 22f, 12f)
            curveTo(22f, 15.5f, 19f, 19f, 12.5f, 19f)
            curveTo(11.4f, 14.5f, 11.4f, 9.5f, 12.5f, 5f)
            close()
        }
        repeat(BEAMS) { index ->
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.7f, strokeLineCap = StrokeCap.Round) {
                moveTo(2.5f, 6.6f + index * 3.6f)
                lineTo(8.6f, 6.6f + index * 3.6f)
            }
        }
    }.build()
}
