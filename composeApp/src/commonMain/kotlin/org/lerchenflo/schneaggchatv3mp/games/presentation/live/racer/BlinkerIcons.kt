package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

private const val SIDE = 24f

/** The arrows as on the dashboard of every car. They never turn around with the direction of the language. */
internal val LeftBlinkerIcon: ImageVector by lazy { arrowIcon(name = "LeftBlinker") { it } }
internal val RightBlinkerIcon: ImageVector by lazy { arrowIcon(name = "RightBlinker") { SIDE - it } }

/** Two triangles in each other. */
internal val HazardLightsIcon: ImageVector by lazy {
    icon(name = "HazardLights") {
        triangle(left = 2.5f, top = 3.5f, bottom = 20.5f)
        triangle(left = 7.8f, top = 10.2f, bottom = 17.4f)
    }
}

private fun arrowIcon(name: String, x: (Float) -> Float) = icon(name) {
    path(fill = SolidColor(Color.Black)) {
        moveTo(x(2f), 12f)
        lineTo(x(12f), 3.5f)
        lineTo(x(12f), 8.5f)
        lineTo(x(22f), 8.5f)
        lineTo(x(22f), 15.5f)
        lineTo(x(12f), 15.5f)
        lineTo(x(12f), 20.5f)
        close()
    }
}

private fun ImageVector.Builder.triangle(left: Float, top: Float, bottom: Float) {
    path(stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineJoin = StrokeJoin.Round) {
        moveTo(SIDE / 2, top)
        lineTo(SIDE - left, bottom)
        lineTo(left, bottom)
        close()
    }
}

private fun icon(name: String, draw: ImageVector.Builder.() -> Unit): ImageVector =
    ImageVector.Builder(name = name, defaultWidth = SIDE.dp, defaultHeight = SIDE.dp, viewportWidth = SIDE, viewportHeight = SIDE).apply(draw).build()
