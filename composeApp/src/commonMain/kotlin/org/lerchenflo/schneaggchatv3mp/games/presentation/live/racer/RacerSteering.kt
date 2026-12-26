package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer

import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlinkerSide
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.Controls
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sign

/** The finger steers fully after this way to one side. */
private val FULL_STEER_LENGTH = 72.dp

/** In radians, about 20 degrees. The first one of them does nothing, a hand is never quite still. */
private const val FULL_TILT = 0.35f
private const val STILL_TILT = 0.02f

/** More than 1: small movements steer finely. */
private const val STEER_CURVE = 1.25f

internal enum class SteeringWay { TILT, TOUCH }

/** What the fingers, the keys and the hands do right now. */
@Stable
internal class RacerSteering(private val tilt: Tilt?) {
    val canTilt: Boolean get() = tilt != null
    var way by mutableStateOf(if (tilt != null) SteeringWay.TILT else SteeringWay.TOUCH)
        private set
    var hasGas by mutableStateOf(false)
    var hasBrake by mutableStateOf(false)

    /** As long as the button is held. Only the picture, the server knows nothing of it. */
    var looksBack by mutableStateOf(false)

    /** From -1 to 1, how far the finger is dragged to one side. */
    var finger by mutableFloatStateOf(0f)

    private val heldKeys = mutableSetOf<Key>()

    /** How the device is held when the driver goes straight on. */
    private var straight = 0f

    fun change(way: SteeringWay) {
        this.way = way
        holdStraight()
    }

    fun holdStraight() {
        straight = tilt?.angle() ?: 0f
    }

    /** What the race gets with every picture. */
    fun controls() = Controls(
        steer = steer().toDouble(),
        hasGas = hasGas || isHeld(GasKeys),
        hasBrake = hasBrake || isHeld(BrakeKeys),
    )

    private fun steer(): Float {
        val keys = (if (isHeld(RightKeys)) 1f else 0f) - (if (isHeld(LeftKeys)) 1f else 0f)
        if (keys != 0f) return keys
        if (way == SteeringWay.TOUCH || tilt == null) return curved(finger)
        val turned = tilt.angle() - straight
        return curved((abs(turned) - STILL_TILT).coerceAtLeast(0f) * sign(turned) / (FULL_TILT - STILL_TILT))
    }

    private fun curved(share: Float): Float = abs(share).coerceAtMost(1f).pow(STEER_CURVE) * sign(share)

    private fun isHeld(keys: Set<Key>): Boolean = keys.any { it in heldKeys }

    /** False: the key means nothing here. */
    fun onKey(key: Key, isDown: Boolean): Boolean {
        if (key !in DrivingKeys) return false
        if (isDown) heldKeys += key else heldKeys -= key
        return true
    }

    /** Whether [key] was only now pressed: a held one is told again and again. */
    fun isNewlyPressed(key: Key, isDown: Boolean): Boolean {
        if (isDown) return heldKeys.add(key)
        heldKeys -= key
        return false
    }

    fun releaseAll() {
        hasGas = false
        hasBrake = false
        looksBack = false
        finger = 0f
        heldKeys.clear()
    }

    private companion object {
        val GasKeys = setOf(Key.DirectionUp, Key.W)
        val BrakeKeys = setOf(Key.DirectionDown, Key.S)
        val LeftKeys = setOf(Key.DirectionLeft, Key.A)
        val RightKeys = setOf(Key.DirectionRight, Key.D)
        val DrivingKeys = GasKeys + BrakeKeys + LeftKeys + RightKeys
    }
}

@Composable
internal fun rememberRacerSteering(key: Any): RacerSteering {
    val tilt = rememberTilt()
    return remember(key, tilt) { RacerSteering(tilt) }
}

/** Drag to one side and hold: the further, the more. Wherever the finger came down is the middle. */
internal fun Modifier.steerWithFinger(steering: RacerSteering): Modifier = pointerInput(steering) {
    val fullLength = FULL_STEER_LENGTH.toPx()
    awaitEachGesture {
        val down = awaitFirstDown()
        try {
            followUntilUp(down.id) { steering.finger = ((it.position.x - down.position.x) / fullLength).coerceIn(-1f, 1f) }
        } finally {
            steering.finger = 0f
        }
    }
}

/** Held down as long as a finger is on it. */
internal fun Modifier.holdToPress(onChange: (isPressed: Boolean) -> Unit): Modifier = pointerInput(onChange) {
    awaitEachGesture {
        val down = awaitFirstDown()
        down.consume()
        onChange(true)
        try {
            followUntilUp(down.id)
        } finally {
            onChange(false)
        }
    }
}

private suspend fun AwaitPointerEventScope.followUntilUp(finger: PointerId, onMove: (PointerInputChange) -> Unit = {}) {
    do {
        val change = awaitPointerEvent().changes.find { it.id == finger } ?: return
        onMove(change)
        change.consume()
    } while (change.pressed)
}

private val BlinkerKeys = mapOf(Key.Q to BlinkerSide.LEFT, Key.E to BlinkerSide.RIGHT, Key.H to BlinkerSide.HAZARD)

/** Arrow keys or WASD, L for the light horn, space for the boost, Q and E for the blinkers, H for the hazard lights, B to look back. */
@Composable
internal fun Modifier.driveWithKeys(steering: RacerSteering, onAction: (RacerLiveAction) -> Unit): Modifier {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(focusRequester) { focusRequester.requestFocus() }
    return focusRequester(focusRequester)
        .onPreviewKeyEvent { event ->
            val isDown = event.type == KeyEventType.KeyDown
            BlinkerKeys[event.key]?.let { button ->
                if (steering.isNewlyPressed(event.key, isDown)) onAction(RacerLiveAction.OnBlinkerPress(button))
                return@onPreviewKeyEvent true
            }
            when (event.key) {
                Key.L -> if (steering.isNewlyPressed(event.key, isDown) || !isDown) onAction(RacerLiveAction.OnLightHornHold(isDown))
                Key.B -> steering.looksBack = isDown
                Key.Spacebar -> if (isDown) onAction(RacerLiveAction.OnBoost)
                else -> return@onPreviewKeyEvent steering.onKey(event.key, isDown)
            }
            true
        }
        .focusable()
}
