package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_racer_brake
import schneaggchatv3mp.composeapp.generated.resources.live_racer_gas

private const val PRESS_MILLIS = 70

/** In degrees, away from the driver. */
private const val PRESSED_LEAN = 24f
private const val PRESSED_SCALE = 0.95f
private val GasSize = DpSize(86.dp, 140.dp)
private val BRAKE_HEIGHT = 140.dp

/** A thumb that comes down a bit too high still presses the pedal. */
private val TOUCH_ABOVE = 12.dp
private const val GAS_RIBS = 6
private const val BRAKE_RIBS = 6

/**
 * The tall one for the right thumb.
 * Keywords: gas, pedal, accelerate, thumb, button
 */
@Composable
internal fun GasPedal(isPressed: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier) =
    Pedal(stringResource(Res.string.live_racer_gas), GasSize, GAS_RIBS, MaterialTheme.colorScheme.primary, isPressed, onChange, modifier)

/**
 * The wide one, as wide as there is room.
 * Keywords: brake, pedal, stop, slow, thumb, button
 */
@Composable
internal fun BrakePedal(width: Dp, isPressed: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier) =
    Pedal(stringResource(Res.string.live_racer_brake), DpSize(width, BRAKE_HEIGHT), BRAKE_RIBS, MaterialTheme.colorScheme.error, isPressed, onChange, modifier)

/**
 * A metal plate with ribs of rubber. It hangs at the top and gives way below the thumb. [accent] lights up while it is pressed. [size] is without [TOUCH_ABOVE].
 * Keywords: pedal, press, hold, thumb, plate, touch
 */
@Composable
private fun Pedal(label: String, size: DpSize, ribs: Int, accent: Color, isPressed: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier) {
    val pressed by animateFloatAsState(if (isPressed) 1f else 0f, tween(PRESS_MILLIS))
    val plate = MaterialTheme.colorScheme.surfaceContainerHighest
    val rubber = MaterialTheme.colorScheme.onSurface
    Canvas(
        modifier = modifier
            .holdToPress(onChange)
            .padding(top = TOUCH_ABOVE)
            .size(size)
            .semantics {
                role = Role.Button
                contentDescription = label
            }
            .graphicsLayer {
                transformOrigin = TransformOrigin(0.5f, 0f)
                rotationX = PRESSED_LEAN * pressed
                scaleX = 1f - (1f - PRESSED_SCALE) * pressed
            }
    ) {
        drawPlate(plate, lerp(rubber, accent, pressed), rubber)
        drawRibs(ribs, lerp(rubber, accent, pressed))
    }
}

private fun DrawScope.drawPlate(plate: Color, edge: Color, shadow: Color) {
    val corner = CornerRadius(size.minDimension * 0.18f)
    val rim = size.minDimension * 0.045f
    drawRoundRect(shadow.copy(alpha = 0.35f), topLeft = Offset(0f, rim * 1.6f), size = size, cornerRadius = corner)
    drawRoundRect(edge, cornerRadius = corner)
    drawRoundRect(plate, topLeft = Offset(rim, rim), size = Size(size.width - 2 * rim, size.height - 2 * rim), cornerRadius = CornerRadius(corner.x - rim))
}

private fun DrawScope.drawRibs(count: Int, color: Color) {
    val left = size.width * 0.17f
    val step = size.height * 0.8f / count
    repeat(count) { index ->
        drawRoundRect(
            color = color,
            topLeft = Offset(left, size.height * 0.1f + step * (index + 0.24f)),
            size = Size(size.width - 2 * left, step * 0.52f),
            cornerRadius = CornerRadius(step * 0.26f),
        )
    }
}

@Preview
@Composable
private fun PedalsPreview() {
    SchneaggchatTheme {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.Bottom) {
            BrakePedal(width = 132.dp, isPressed = false, onChange = {})
            GasPedal(isPressed = true, onChange = {})
        }
    }
}
