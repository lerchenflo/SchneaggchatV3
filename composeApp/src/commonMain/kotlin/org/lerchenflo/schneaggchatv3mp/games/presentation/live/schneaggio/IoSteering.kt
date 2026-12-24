package org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggio

import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlin.math.atan2

/** Shorter moves are a resting finger, not a direction. */
private val DEAD_ZONE = 8.dp

/** The finger pulls the middle of its stick along from here on, so turning back stays a short move. */
private val STICK_RADIUS = 48.dp

/** A joystick that is wherever the finger comes down, so no thumb has to look for it. [boardTilt]: how flat the board is drawn, the snail drives where the finger points on it. */
fun Modifier.steerWithTouch(onSteer: (angle: Double) -> Unit, onRelease: () -> Unit = {}, boardTilt: Float = 1f): Modifier = pointerInput(onSteer) {
    awaitEachGesture {
        val down = awaitFirstDown()
        var stickMiddle = down.position
        do {
            val event = awaitPointerEvent()
            val finger = event.changes.find { it.id == down.id } ?: break
            val reach = finger.position - stickMiddle
            if (reach.getDistance() > DEAD_ZONE.toPx()) onSteer(Offset(reach.x, reach.y / boardTilt).angle())
            stickMiddle = pulledAlong(stickMiddle, finger.position, STICK_RADIUS.toPx())
            finger.consume()
        } while (finger.pressed)
        onRelease()
    }
}

private fun pulledAlong(middle: Offset, finger: Offset, radius: Float): Offset {
    val reach = finger - middle
    val distance = reach.getDistance()
    return if (distance <= radius) middle else finger - reach * (radius / distance)
}

private fun Offset.angle(): Double = atan2(y.toDouble(), x.toDouble())

/** Arrow keys or WASD, two at once steer between them. */
@Composable
fun Modifier.steerWithKeys(onSteer: (angle: Double) -> Unit, onRelease: () -> Unit = {}): Modifier {
    val focusRequester = remember { FocusRequester() }
    val pressed = remember { mutableSetOf<Offset>() }
    LaunchedEffect(focusRequester) { focusRequester.requestFocus() }
    return focusRequester(focusRequester)
        .onPreviewKeyEvent { event ->
            val direction = directionOf(event.key) ?: return@onPreviewKeyEvent false
            if (event.type == KeyEventType.KeyDown) pressed += direction else pressed -= direction
            val sum = pressed.fold(Offset.Zero, Offset::plus)
            if (sum != Offset.Zero) onSteer(sum.angle()) else onRelease()
            true
        }
        .focusable()
}

/** Space bar, for the hand that doesn't steer. */
fun Modifier.useExtraWithKey(onUse: () -> Unit): Modifier = onPreviewKeyEvent { event ->
    if (event.key != Key.Spacebar) return@onPreviewKeyEvent false
    if (event.type == KeyEventType.KeyDown) onUse()
    true
}

private fun directionOf(key: Key): Offset? = when (key) {
    Key.DirectionUp, Key.W -> Offset(0f, -1f)
    Key.DirectionDown, Key.S -> Offset(0f, 1f)
    Key.DirectionLeft, Key.A -> Offset(-1f, 0f)
    Key.DirectionRight, Key.D -> Offset(1f, 0f)
    else -> null
}
