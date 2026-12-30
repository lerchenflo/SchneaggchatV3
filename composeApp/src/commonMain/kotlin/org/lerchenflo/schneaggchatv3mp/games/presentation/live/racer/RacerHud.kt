package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.LocalParking
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Swipe
import androidx.compose.material.icons.filled.UTurnLeft
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlinkerSide
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.HudSurface
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.HudText
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud.RoundButton
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world.SIGNAL_BLINK_MILLIS
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_racer_next_car
import schneaggchatv3mp.composeapp.generated.resources.live_racer_back_on_road
import schneaggchatv3mp.composeapp.generated.resources.live_racer_blink_left
import schneaggchatv3mp.composeapp.generated.resources.live_racer_blink_right
import schneaggchatv3mp.composeapp.generated.resources.live_racer_boost
import schneaggchatv3mp.composeapp.generated.resources.live_racer_handbrake
import schneaggchatv3mp.composeapp.generated.resources.live_racer_hazard_lights
import schneaggchatv3mp.composeapp.generated.resources.live_racer_chaser
import schneaggchatv3mp.composeapp.generated.resources.live_racer_ends_in
import schneaggchatv3mp.composeapp.generated.resources.live_racer_jam_ahead
import schneaggchatv3mp.composeapp.generated.resources.live_racer_wrong_way
import schneaggchatv3mp.composeapp.generated.resources.live_racer_keys
import schneaggchatv3mp.composeapp.generated.resources.live_racer_light_horn
import schneaggchatv3mp.composeapp.generated.resources.live_racer_look_back
import schneaggchatv3mp.composeapp.generated.resources.live_racer_more_controls
import schneaggchatv3mp.composeapp.generated.resources.live_racer_quality
import schneaggchatv3mp.composeapp.generated.resources.live_racer_sharp_bend_ahead
import schneaggchatv3mp.composeapp.generated.resources.live_racer_steer_by_tilt
import schneaggchatv3mp.composeapp.generated.resources.live_racer_steer_by_touch
import schneaggchatv3mp.composeapp.generated.resources.live_racer_steer_here
import schneaggchatv3mp.composeapp.generated.resources.live_racer_trick
import schneaggchatv3mp.composeapp.generated.resources.live_runner_metres
import kotlin.time.Duration.Companion.milliseconds

private val DIAL_SIZE = 132.dp

/** On the screen of a computer it is farther away from the eyes. */
private val LARGE_DIAL_SIZE = 190.dp
private val BUTTON_SIZE = 68.dp
private val HANDBRAKE_SIZE = 80.dp
private val PAD_HEIGHT = 120.dp

private val BLINKER_SIZE = 48.dp
private val BLINKER_GAP = 10.dp

/** Upright the dial or the pad to steer needs its room beside the brake. */
private val WIDE_BRAKE = 132.dp
private val UPRIGHT_BRAKE = 108.dp
private val BRAKE_BESIDE_PAD = 88.dp

/** Upright there is room for this much beside the pedals. */
private val PAD_WIDTH = 164.dp

/**
 * A short warning over the picture, [metres] says how far away it is.
 * Keywords: warning, card, hud, icon, text, metres
 */
@Composable
private fun RaceWarning(text: String, icon: ImageVector, modifier: Modifier = Modifier, metres: Int? = null) = HudSurface(modifier = modifier) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
        Icon(imageVector = icon, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(26.dp))
        Text(text = text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
        if (metres != null) Text(text = stringResource(Res.string.live_runner_metres, metres), style = MaterialTheme.typography.titleMedium)
    }
}

/**
 * Everything the driver has to know at once, the most important first.
 * Keywords: warnings, wrong way, line, countdown, jam, bend
 */
@Composable
internal fun RaceWarnings(numbers: RacerNumbers) {
    if (numbers.isWrongWay) RaceWarning(stringResource(Res.string.live_racer_wrong_way), Icons.Default.UTurnLeft)
    numbers.chaserMetres?.let { RaceWarning(stringResource(Res.string.live_racer_chaser), Icons.Default.Warning, metres = it) }
    numbers.endsInSeconds?.let { HudText(text = stringResource(Res.string.live_racer_ends_in, it), style = MaterialTheme.typography.titleMedium) }
    AnimatedVisibility(visible = numbers.isJamAhead) { RaceWarning(stringResource(Res.string.live_racer_jam_ahead), Icons.Default.Warning) }
    numbers.sharpBend?.let { RaceWarning(stringResource(Res.string.live_racer_sharp_bend_ahead), if (it.isRight) RightBlinkerIcon else LeftBlinkerIcon, metres = it.metres) }
}

/**
 * Everything for the thumbs. Whoever steers with a finger has both pedals to the right. Beside the buttons the whole screen is a pedal, see [driveWithHalves].
 * [hasDrift]: there is a handbrake, always under the thumb that does not give gas.
 * Keywords: controls, pedals, buttons, dial, brake, gas, horn, handbrake
 */
@Composable
internal fun BoxScope.DrivingControls(
    steering: RacerSteering,
    onPictureClick: () -> Unit,
    numbers: RacerNumbers,
    needle: State<Float>,
    isWide: Boolean,
    hasDrift: Boolean,
    onAction: (RacerLiveAction) -> Unit,
) {
    val hasPad = steering.way == SteeringWay.TOUCH
    val brakeWidth = if (isWide) WIDE_BRAKE else if (hasPad) BRAKE_BESIDE_PAD else UPRIGHT_BRAKE
    val brake = @Composable { BrakePedal(brakeWidth, isPressed = steering.isBrakePressed, onChange = { steering.hasBrake = it }) }
    val handbrake = @Composable { if (hasDrift) HandbrakeButton(steering) }
    Column(horizontalAlignment = Alignment.Start, verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.align(Alignment.BottomStart).padding(16.dp)) {
        SignalButtons(steering, onPictureClick, numbers, isWide, onAction)
        if (!hasPad && !isWide) handbrake()
        if (hasPad) SteeringPad(steering, modifier = Modifier.size(PAD_WIDTH, PAD_HEIGHT)) else {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                brake()
                if (isWide) handbrake()
            }
        }
    }
    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)) {
        numbers.canTrick?.let { TrickButton(isPossible = it, onClick = { onAction(RacerLiveAction.OnTrick) }) }
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            if (hasPad) handbrake()
            if (numbers.canChangeCar) NextCarButton(onClick = { onAction(RacerLiveAction.OnNextCar) })
            if (numbers.isStuck) BackOnRoadButton(onClick = { onAction(RacerLiveAction.OnBackOnRoad) })
            BoostButton(fill = numbers.boostFill, isBoosting = numbers.isBoosting, onClick = { onAction(RacerLiveAction.OnBoost) })
        }
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.Bottom) {
            if (isWide) Dial(numbers, needle)
            if (hasPad) brake()
            GasPedal(isPressed = steering.isGasPressed, onChange = { steering.hasGas = it })
        }
    }
    if (!isWide) {
        // Between the round buttons, or between the pedals if there is nothing else
        val above = if (hasPad) PAD_HEIGHT + 12.dp else 0.dp
        Box(modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp + above)) { Dial(numbers, needle) }
    }
}

/** Everything that has a key too, but the pedals and the wheel. It also shows how full the boost is. The [KeyGuide] is there as long as [isGuideOpen]. */
@Composable
internal fun BoxScope.KeyboardControls(steering: RacerSteering, onPictureClick: () -> Unit, numbers: RacerNumbers, needle: State<Float>, isWide: Boolean, hasDrift: Boolean, onAction: (RacerLiveAction) -> Unit) {
    var isGuideOpen by rememberSaveable { mutableStateOf(true) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.align(Alignment.BottomStart).padding(16.dp)) {
        AnimatedVisibility(visible = isGuideOpen) { KeyGuide(hasDrift, hasTricks = numbers.canTrick != null) }
        Row(horizontalArrangement = Arrangement.spacedBy(BLINKER_GAP), verticalAlignment = Alignment.Bottom) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { SignalButtons(steering, onPictureClick, numbers, isWide, onAction) }
            KeyGuideButton(onPress = { isGuideOpen = !isGuideOpen })
        }
    }
    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)) {
        if (numbers.canChangeCar) NextCarButton(onClick = { onAction(RacerLiveAction.OnNextCar) })
        if (numbers.isStuck) BackOnRoadButton(onClick = { onAction(RacerLiveAction.OnBackOnRoad) })
        numbers.canTrick?.let { TrickButton(isPossible = it, onClick = { onAction(RacerLiveAction.OnTrick) }) }
        BoostButton(fill = numbers.boostFill, isBoosting = numbers.isBoosting, onClick = { onAction(RacerLiveAction.OnBoost) })
        Dial(numbers, needle, size = LARGE_DIAL_SIZE)
    }
}

/**
 * Locks the rear wheels as long as it is held.
 * Keywords: handbrake, e-brake, drift, button, hold, rear
 */
@Composable
private fun HandbrakeButton(steering: RacerSteering) = RoundButton(
    label = stringResource(Res.string.live_racer_handbrake),
    color = MaterialTheme.colorScheme.tertiaryContainer,
    size = HANDBRAKE_SIZE,
    onPress = { steering.hasHandbrake = true },
    onRelease = { steering.hasHandbrake = false },
) {
    Icon(imageVector = Icons.Default.LocalParking, contentDescription = null, modifier = Modifier.size(40.dp))
}

/** Shows and hides the [KeyGuide]. */
@Composable
private fun KeyGuideButton(onPress: () -> Unit) = RoundButton(
    label = stringResource(Res.string.live_racer_keys),
    color = MaterialTheme.colorScheme.surface,
    size = BLINKER_SIZE,
    onPress = onPress,
) {
    Icon(imageVector = Icons.Default.Keyboard, contentDescription = null, modifier = Modifier.size(26.dp))
}

/** The light horn, and beside it a button that folds out everything one rarely needs: blinkers, look back, the way of steering and the quality of the picture. */
@Composable
private fun SignalButtons(steering: RacerSteering, onPictureClick: () -> Unit, numbers: RacerNumbers, isWide: Boolean, onAction: (RacerLiveAction) -> Unit) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    val isLit by rememberBlinking(numbers.blinker)
    val blinker = @Composable { side: BlinkerSide -> BlinkerButton(side, numbers.blinker, isLit, onPress = { onAction(RacerLiveAction.OnBlinkerPress(it)) }) }
    val rarelyUsed = listOfNotNull<@Composable () -> Unit>(
        { blinker(BlinkerSide.LEFT) },
        { blinker(BlinkerSide.RIGHT) },
        { blinker(BlinkerSide.HAZARD) },
        { LookBackButton(steering) },
        { PictureButton(onPress = onPictureClick) },
        if (steering.canTilt) { { SteeringSwitch(steering) } } else null,
    )
    AnimatedVisibility(visible = isOpen) {
        // The dial is beside them, so upright they are no wider than two
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            rarelyUsed.chunked(if (isWide) rarelyUsed.size else 2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(BLINKER_GAP), verticalAlignment = Alignment.CenterVertically) { row.forEach { it() } }
            }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(BLINKER_GAP), verticalAlignment = Alignment.CenterVertically) {
        LightHornButton(onHold = { onAction(RacerLiveAction.OnLightHornHold(it)) })
        MoreButton(isOpen, numbers.blinker, isLit, onPress = { isOpen = !isOpen })
    }
}

/**
 * Opens and closes the choice of the picture quality, see [PictureQualityCard].
 * Keywords: button, picture, quality, open, settings
 */
@Composable
private fun PictureButton(onPress: () -> Unit) = RoundButton(
    label = stringResource(Res.string.live_racer_quality),
    color = MaterialTheme.colorScheme.surface,
    size = BLINKER_SIZE,
    onPress = onPress,
) {
    Icon(imageVector = Icons.Default.Landscape, contentDescription = null, modifier = Modifier.size(26.dp))
}

/** While the others are folded in, it shows a blinker that was left on. */
@Composable
private fun MoreButton(isOpen: Boolean, blinker: BlinkerSide, isLit: Boolean, onPress: () -> Unit) {
    val hiddenBlinker = blinker.takeIf { !isOpen }
    val icon = when {
        isOpen -> Icons.Default.KeyboardArrowDown
        else -> hiddenBlinker?.icon ?: Icons.Default.MoreHoriz
    }
    RoundButton(
        label = stringResource(Res.string.live_racer_more_controls),
        color = blinkerColor(isOn = hiddenBlinker?.icon != null, isLit = isLit),
        size = BLINKER_SIZE,
        onPress = onPress,
    ) { Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(26.dp)) }
}

/** For who only watches: nothing to press. */
@Composable
internal fun BoxScope.DialOnly(numbers: RacerNumbers, needle: State<Float>) = Box(modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)) { Dial(numbers, needle) }

@Composable
private fun Dial(numbers: RacerNumbers, needle: State<Float>, size: Dp = DIAL_SIZE) = Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
    if (numbers.wheelie > 0f) WheelieBalance(angle = numbers.wheelie)
    SpeedDial(kmh = numbers.kmh, topKmh = numbers.topKmh, needleKmh = needle, boostFill = numbers.boostFill, isBoosting = numbers.isBoosting, size = size)
}

@Composable
private fun SteeringSwitch(steering: RacerSteering) {
    val isTilting = steering.way == SteeringWay.TILT
    HudSurface(shape = CircleShape) {
        IconButton(onClick = { steering.change(if (isTilting) SteeringWay.TOUCH else SteeringWay.TILT) }) {
            Icon(
                imageVector = if (isTilting) Icons.Default.Swipe else Icons.Default.ScreenRotation,
                contentDescription = stringResource(if (isTilting) Res.string.live_racer_steer_by_touch else Res.string.live_racer_steer_by_tilt),
            )
        }
    }
}

@Composable
private fun SteeringPad(steering: RacerSteering, modifier: Modifier = Modifier) {
    HudSurface(shape = MaterialTheme.shapes.extraLarge, modifier = modifier.steerWithFinger(steering)) {
        Box(contentAlignment = Alignment.Center) {
            val knob = MaterialTheme.colorScheme.primary
            Canvas(modifier = Modifier.fillMaxSize()) { drawCircle(knob, radius = size.height * 0.2f, center = center + Offset(steering.finger * size.width * 0.3f, 0f)) }
            Icon(
                imageVector = Icons.Default.SwapHoriz,
                contentDescription = stringResource(Res.string.live_racer_steer_here),
                modifier = Modifier.align(Alignment.TopCenter).padding(8.dp).size(24.dp),
            )
        }
    }
}

private val BlinkerSide.icon: ImageVector?
    get() = when (this) {
        BlinkerSide.LEFT -> LeftBlinkerIcon
        BlinkerSide.RIGHT -> RightBlinkerIcon
        BlinkerSide.HAZARD -> HazardLightsIcon
        BlinkerSide.OFF -> null
    }

private val BlinkerSide.label: StringResource
    get() = when (this) {
        BlinkerSide.LEFT -> Res.string.live_racer_blink_left
        BlinkerSide.RIGHT -> Res.string.live_racer_blink_right
        BlinkerSide.HAZARD, BlinkerSide.OFF -> Res.string.live_racer_hazard_lights
    }

/** The one that is on pulses like the lamps of the car, wherever the buttons are. */
@Composable
private fun blinkerColor(isOn: Boolean, isLit: Boolean): Color = when {
    !isOn -> MaterialTheme.colorScheme.surface
    isLit -> MaterialTheme.colorScheme.primary
    else -> MaterialTheme.colorScheme.primaryContainer
}

@Composable
private fun BlinkerButton(side: BlinkerSide, chosen: BlinkerSide, isLit: Boolean, onPress: (BlinkerSide) -> Unit) {
    val icon = side.icon ?: return
    RoundButton(label = stringResource(side.label), color = blinkerColor(isOn = side == chosen, isLit = isLit), size = BLINKER_SIZE, onPress = { onPress(side) }) {
        Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(26.dp))
    }
}

@Composable
private fun rememberBlinking(chosen: BlinkerSide): State<Boolean> = produceState(initialValue = true, chosen) {
    value = true
    while (chosen != BlinkerSide.OFF) {
        delay(SIGNAL_BLINK_MILLIS.milliseconds)
        value = !value
    }
}

@Composable
private fun LightHornButton(onHold: (isHeld: Boolean) -> Unit) {
    val label = stringResource(Res.string.live_racer_light_horn)
    RoundButton(label = label, color = MaterialTheme.colorScheme.secondaryContainer, size = BUTTON_SIZE, onPress = { onHold(true) }, onRelease = { onHold(false) }) {
        Icon(imageVector = HighBeamIcon, contentDescription = null, modifier = Modifier.size(34.dp))
    }
}

/** As long as it is held one sees the road behind and the own car from the front. */
@Composable
private fun LookBackButton(steering: RacerSteering) = RoundButton(
    label = stringResource(Res.string.live_racer_look_back),
    color = MaterialTheme.colorScheme.surface,
    size = BLINKER_SIZE,
    onPress = { steering.looksBack = true },
    onRelease = { steering.looksBack = false },
) {
    Icon(imageVector = Icons.Default.Cameraswitch, contentDescription = null, modifier = Modifier.size(26.dp))
}

/**
 * For a motorcycle, lit as soon as it is high enough in the air. The wheel and the brake choose the trick.
 * Keywords: trick, button, air, flip, spin, motorcycle
 */
@Composable
private fun TrickButton(isPossible: Boolean, onClick: () -> Unit) {
    val color = if (isPossible) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
    ProgressButton(stringResource(Res.string.live_racer_trick), color, progress = if (isPossible) 1f else 0f, onClick) {
        Icon(imageVector = Icons.Default.Autorenew, contentDescription = null, modifier = Modifier.size(34.dp))
    }
}

@Preview
@Composable
private fun TrickButtonPreview() {
    SchneaggchatTheme { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf(false, true).forEach { TrickButton(isPossible = it, onClick = {}) } } }
}

@Composable
private fun BoostButton(fill: Float, isBoosting: Boolean, onClick: () -> Unit) {
    val isReady = fill >= 1f || isBoosting
    val color = if (isReady) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
    ProgressButton(stringResource(Res.string.live_racer_boost), color, progress = if (isReady) 0f else fill, onClick) {
        Icon(imageVector = Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(36.dp))
    }
}

/** Only on a free ride. */
@Composable
private fun NextCarButton(onClick: () -> Unit) {
    ProgressButton(stringResource(Res.string.live_racer_next_car), MaterialTheme.colorScheme.surface, progress = 0f, onClick) {
        Icon(imageVector = Icons.Default.DirectionsCar, contentDescription = null, modifier = Modifier.size(36.dp))
    }
}

/** Only while the car is stuck off the road. */
@Composable
private fun BackOnRoadButton(onClick: () -> Unit) {
    ProgressButton(stringResource(Res.string.live_racer_back_on_road), MaterialTheme.colorScheme.primary, progress = 0f, onClick) {
        Icon(imageVector = Icons.Default.Replay, contentDescription = null, modifier = Modifier.size(36.dp))
    }
}

/** [progress]: a ring from 0 to 1 along its edge. */
@Composable
private fun ProgressButton(label: String, color: Color, progress: Float, onClick: () -> Unit, icon: @Composable () -> Unit) {
    RoundButton(label = label, color = color, size = BUTTON_SIZE, onPress = onClick) {
        CircularProgressIndicator(
            progress = { progress },
            color = contentColorFor(color),
            trackColor = Color.Transparent,
            strokeWidth = 5.dp,
            modifier = Modifier.fillMaxSize(),
        )
        icon()
    }
}

@Preview
@Composable
private fun BackOnRoadButtonPreview() {
    SchneaggchatTheme { BackOnRoadButton(onClick = {}) }
}

@Preview
@Composable
private fun NextCarButtonPreview() {
    SchneaggchatTheme { NextCarButton(onClick = {}) }
}

@Preview
@Composable
private fun RaceWarningsPreview() {
    val numbers = RacerNumbers(isWrongWay = true, chaserMetres = 120, endsInSeconds = 42, isJamAhead = true, sharpBend = SharpBendAhead(isRight = true, metres = 120))
    SchneaggchatTheme { Column { RaceWarnings(numbers) } }
}
