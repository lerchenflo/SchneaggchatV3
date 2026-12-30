package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlinkerSide
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.Controls
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud.takeGameKeys
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sign

/** The finger steers fully after this way to one side. */
private val FULL_STEER_LENGTH = 72.dp

/** In radians, about 14 degrees. The first one of them does nothing, a hand is never quite still. */
private const val FULL_TILT = 0.245f
private const val STILL_TILT = 0.02f

/** More than 1: small movements steer finely. A slow car takes every movement as it is, a fast one nearly. In km/h. */
private const val SLOW_STEER_CURVE = 1f
private const val FAST_STEER_CURVE = 1.15f
private const val SLOW_KMH = 60f
private const val FAST_KMH = 160f

internal enum class SteeringWay { TILT, TOUCH }

/** What the fingers, the keys and the hands do right now. */
@Stable
internal class RacerSteering(private val tilt: Tilt?) {
    val canTilt: Boolean get() = tilt != null
    var way by mutableStateOf(if (tilt != null) SteeringWay.TILT else SteeringWay.TOUCH)
        private set
    var hasGas by mutableStateOf(false)
    var hasBrake by mutableStateOf(false)
    var hasHandbrake by mutableStateOf(false)

    /** Of the screen, see [driveWithHalves]. */
    var hasGasHalf by mutableStateOf(false)
    var hasBrakeHalf by mutableStateOf(false)
    val isGasPressed: Boolean get() = hasGas || hasGasHalf
    val isBrakePressed: Boolean get() = hasBrake || hasBrakeHalf

    /** As long as the button is held. Only the picture, the server knows nothing of it. */
    var looksBack by mutableStateOf(false)

    /** From -1 to 1, how far the finger is dragged to one side. */
    var finger by mutableFloatStateOf(0f)

    private val heldKeys = mutableSetOf<Key>()

    fun change(way: SteeringWay) {
        this.way = way
    }

    /**
     * What the race gets with every picture, for a car that drives so many [kmh].
     * Keywords: controls, steer, gas, brake, input, speed
     */
    fun controls(kmh: Float) = Controls(
        steer = steer(kmh).toDouble(),
        hasGas = isGasPressed || isHeld(GasKeys),
        hasBrake = isBrakePressed || isHeld(BrakeKeys),
        hasHandbrake = hasHandbrake || isHeld(HandbrakeKeys),
    )

    /**
     * From -1 to 1, by the keys, the finger or how the device is held. Held level it always goes straight on, however it was held at the start.
     * Keywords: steer, wheel, tilt, finger, keys, input
     */
    private fun steer(kmh: Float): Float {
        val keys = (if (isHeld(RightKeys)) 1f else 0f) - (if (isHeld(LeftKeys)) 1f else 0f)
        if (keys != 0f) return keys
        if (way == SteeringWay.TOUCH || tilt == null) return curved(finger, kmh)
        val turned = tilt.angle()
        return curved((abs(turned) - STILL_TILT).coerceAtLeast(0f) * sign(turned) / (FULL_TILT - STILL_TILT), kmh)
    }

    /**
     * Makes small movements smaller, the more the faster the car is. Everything of them stays everything.
     * Keywords: curve, sensitivity, fine, speed, steer, stable
     */
    private fun curved(share: Float, kmh: Float): Float {
        val curve = lerp(SLOW_STEER_CURVE, FAST_STEER_CURVE, ((kmh - SLOW_KMH) / (FAST_KMH - SLOW_KMH)).coerceIn(0f, 1f))
        return abs(share).coerceAtMost(1f).pow(curve) * sign(share)
    }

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
        hasHandbrake = false
        hasGasHalf = false
        hasBrakeHalf = false
        looksBack = false
        finger = 0f
        heldKeys.clear()
    }

    private companion object {
        val GasKeys = setOf(Key.DirectionUp, Key.W)
        val BrakeKeys = setOf(Key.DirectionDown, Key.S)
        val LeftKeys = setOf(Key.DirectionLeft, Key.A)
        val RightKeys = setOf(Key.DirectionRight, Key.D)
        val HandbrakeKeys = setOf(Key.Spacebar)
        val DrivingKeys = GasKeys + BrakeKeys + LeftKeys + RightKeys + HandbrakeKeys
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

/**
 * The whole picture is a pedal: a finger on the right half gives gas, one on the left half brakes. Who steers with a finger does that on the left half instead.
 * Whatever is pressed on a button counts only there.
 * Keywords: pedal, half, screen, touch, gas, brake, finger, steer
 */
internal fun Modifier.driveWithHalves(steering: RacerSteering): Modifier = pointerInput(steering) {
    val fullLength = FULL_STEER_LENGTH.toPx()
    val onGas = mutableSetOf<PointerId>()
    val onBrake = mutableSetOf<PointerId>()
    var steers: PointerInputChange? = null
    try {
        awaitPointerEventScope {
            while (true) {
                awaitPointerEvent().changes.forEach { change ->
                    val isNew = change.changedToDown()
                    when {
                        !change.pressed -> {
                            onGas -= change.id
                            onBrake -= change.id
                            if (steers?.id == change.id) {
                                steers = null
                                steering.finger = 0f
                            }
                        }
                        isNew && change.position.x >= size.width / 2 -> onGas += change.id
                        isNew && steering.way == SteeringWay.TILT -> onBrake += change.id
                        isNew && steers == null -> steers = change
                    }
                    steers?.takeIf { it.id == change.id }?.let { steering.finger = ((change.position.x - it.position.x) / fullLength).coerceIn(-1f, 1f) }
                }
                steering.hasGasHalf = onGas.isNotEmpty()
                steering.hasBrakeHalf = onBrake.isNotEmpty()
            }
        }
    } finally {
        steering.hasGasHalf = false
        steering.hasBrakeHalf = false
        if (steers != null) steering.finger = 0f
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

private val BoostKeys = setOf(Key.ShiftLeft, Key.ShiftRight)
private val TrickKeys = setOf(Key.T)
private val BlinkerKeys = mapOf(Key.Q to BlinkerSide.LEFT, Key.E to BlinkerSide.RIGHT, Key.H to BlinkerSide.HAZARD)

/** Arrow keys or WASD, space for the handbrake, Shift for the boost, T for a trick, L for the light horn, Q and E for the blinkers, H for the hazard lights, B to look back. */
@Composable
internal fun Modifier.driveWithKeys(steering: RacerSteering, onAction: (RacerLiveAction) -> Unit): Modifier = takeGameKeys(
    onLost = {
        steering.releaseAll()
        onAction(RacerLiveAction.OnLightHornHold(false))
    },
) { event ->
    val isDown = event.type == KeyEventType.KeyDown
    val blinker = BlinkerKeys[event.key]
    when {
        blinker != null -> if (steering.isNewlyPressed(event.key, isDown)) onAction(RacerLiveAction.OnBlinkerPress(blinker))
        event.key == Key.L -> if (steering.isNewlyPressed(event.key, isDown) || !isDown) onAction(RacerLiveAction.OnLightHornHold(isDown))
        event.key == Key.B -> steering.looksBack = isDown
        event.key in TrickKeys -> if (steering.isNewlyPressed(event.key, isDown)) onAction(RacerLiveAction.OnTrick)
        event.key in BoostKeys -> if (steering.isNewlyPressed(event.key, isDown)) onAction(RacerLiveAction.OnBoost)
        else -> return@takeGameKeys steering.onKey(event.key, isDown)
    }
    true
}
