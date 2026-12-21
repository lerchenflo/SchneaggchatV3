package org.lerchenflo.schneaggchatv3mp.sharedUi.buttons

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import org.maplibre.compose.overlay.CompassDefaults

private val BUTTON_SIZE = 40.dp
private val NEEDLE_SIZE = 24.dp
private val DISPLAY_ELEVATION = 6.dp

/**
 * The map's compass needle (MapLibre's, like [org.lerchenflo.schneaggchatv3mp.sharedUi.map.MapLocateButton])
 * outside a map: it points north for a view facing [headingDegrees] (clockwise from north, read
 * while drawing, so turning the view doesn't recompose). With [onClick] it is a button, e.g. to
 * turn the view to north; without it only a display.
 */
@Composable
fun CompassButton(
    headingDegrees: () -> Float,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    if (onClick != null) {
        SmallFloatingActionButton(
            onClick = onClick,
            containerColor = colors.surface,
            contentColor = colors.onSurface,
            modifier = modifier,
        ) {
            CompassNeedle(headingDegrees)
        }
    } else {
        Surface(
            shape = FloatingActionButtonDefaults.smallShape,
            color = colors.surface,
            contentColor = colors.onSurface,
            shadowElevation = DISPLAY_ELEVATION,
            modifier = modifier.size(BUTTON_SIZE),
        ) {
            Box(contentAlignment = Alignment.Center) {
                CompassNeedle(headingDegrees)
            }
        }
    }
}

@Composable
private fun CompassNeedle(headingDegrees: () -> Float) {
    Image(
        painter = CompassDefaults.needlePainter(),
        contentDescription = CompassDefaults.contentDescription(),
        modifier = Modifier
            .size(NEEDLE_SIZE)
            .graphicsLayer { rotationZ = -headingDegrees() },
    )
}
