package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Swipe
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
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlinkerSide
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RacerMode
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.HudSurface
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud.ArcadeText
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud.RoundButton
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world.SIGNAL_BLINK_MILLIS
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.BackButton
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_racer_blink_left
import schneaggchatv3mp.composeapp.generated.resources.live_racer_blink_right
import schneaggchatv3mp.composeapp.generated.resources.live_racer_boost
import schneaggchatv3mp.composeapp.generated.resources.live_racer_hazard_lights
import schneaggchatv3mp.composeapp.generated.resources.live_racer_jam_ahead
import schneaggchatv3mp.composeapp.generated.resources.live_racer_light_horn
import schneaggchatv3mp.composeapp.generated.resources.live_racer_look_back
import schneaggchatv3mp.composeapp.generated.resources.live_racer_metres_left
import schneaggchatv3mp.composeapp.generated.resources.live_racer_rank
import schneaggchatv3mp.composeapp.generated.resources.live_racer_steer_by_tilt
import schneaggchatv3mp.composeapp.generated.resources.live_racer_steer_by_touch
import schneaggchatv3mp.composeapp.generated.resources.live_racer_steer_here
import schneaggchatv3mp.composeapp.generated.resources.live_runner_metres

private val DIAL_SIZE = 132.dp
private val BUTTON_SIZE = 68.dp
private val ROUTE_HEIGHT = 22.dp
private val PAD_HEIGHT = 120.dp

private val BLINKER_SIZE = 48.dp
private val BLINKER_GAP = 10.dp

/** Upright there is room for this much beside the pedals. */
private val PAD_WIDTH = 164.dp
private const val DONE_ALPHA = 0.4f

/** The way out and the own rank to the left, in the middle where everybody is on the way, how far it still is to the right. */
@Composable
internal fun RacerTopBar(numbers: RacerNumbers, followedId: String?, mode: RacerMode, onBackClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically, modifier = modifier.fillMaxWidth()) {
        HudSurface(shape = CircleShape) { BackButton(onBackClick = onBackClick, contentPadding = PaddingValues(0.dp)) }
        ArcadeText(text = stringResource(Res.string.live_racer_rank, numbers.rank, numbers.drivers), style = MaterialTheme.typography.headlineMedium)
        HudSurface(shape = CircleShape, modifier = Modifier.weight(1f)) {
            Route(dots = numbers.route, followedId = followedId, modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp).height(ROUTE_HEIGHT))
        }
        HudSurface {
            Text(
                text = stringResource(if (mode == RacerMode.FINISH) Res.string.live_racer_metres_left else Res.string.live_runner_metres, numbers.metres),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
internal fun JamWarning(modifier: Modifier = Modifier) = HudSurface(modifier = modifier) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
        Icon(imageVector = Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(24.dp))
        Text(text = stringResource(Res.string.live_racer_jam_ahead), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
    }
}

/** A dot in the color of its car for everybody. */
@Composable
private fun Route(dots: List<RouteDot>, followedId: String?, modifier: Modifier = Modifier) {
    val line = MaterialTheme.colorScheme.outline
    val rim = MaterialTheme.colorScheme.onSurface
    Canvas(modifier = modifier) {
        val thickness = size.height * 0.16f
        drawLine(line, Offset(0f, center.y), Offset(size.width, center.y), strokeWidth = thickness, cap = StrokeCap.Round)
        drawLine(rim, Offset(size.width, size.height * 0.15f), Offset(size.width, size.height * 0.85f), strokeWidth = thickness, cap = StrokeCap.Round)
        dots.sortedBy { it.userId == followedId }.forEach { drawDot(it, isFollowed = it.userId == followedId, rim) }
    }
}

private fun DrawScope.drawDot(dot: RouteDot, isFollowed: Boolean, rim: Color) {
    val radius = size.height * if (isFollowed) 0.4f else 0.27f
    val place = Offset(size.width * dot.share, center.y)
    val alpha = if (dot.isOut) DONE_ALPHA else 1f
    drawCircle(rim, radius, place, alpha = alpha)
    drawCircle(dot.color, radius * 0.74f, place, alpha = alpha)
}

/** Everything for the thumbs. Whoever steers with a finger has both pedals to the right. */
@Composable
internal fun BoxScope.DrivingControls(
    steering: RacerSteering,
    numbers: RacerNumbers,
    needle: State<Float>,
    isWide: Boolean,
    onAction: (RacerLiveAction) -> Unit,
) {
    val hasPad = steering.way == SteeringWay.TOUCH
    val brake = @Composable { BrakePedal(isPressed = steering.hasBrake, onChange = { steering.hasBrake = it }) }
    Column(horizontalAlignment = Alignment.Start, verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.align(Alignment.BottomStart).padding(16.dp)) {
        if (isWide && steering.canTilt) SteeringSwitch(steering)
        SignalButtons(steering, numbers, isWide, onAction)
        if (hasPad) SteeringPad(steering, modifier = Modifier.size(PAD_WIDTH, PAD_HEIGHT)) else brake()
    }
    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)) {
        if (!isWide && steering.canTilt) SteeringSwitch(steering)
        BoostButton(fill = numbers.boostFill, isBoosting = numbers.isBoosting, onClick = { onAction(RacerLiveAction.OnBoost) })
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.Bottom) {
            if (isWide) Dial(numbers, needle)
            if (hasPad) brake()
            GasPedal(isPressed = steering.hasGas, onChange = { steering.hasGas = it })
        }
    }
    if (!isWide) {
        // Between the round buttons, or between the pedals if there is nothing else
        val above = if (hasPad) PAD_HEIGHT + 12.dp else 0.dp
        Box(modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp + above)) { Dial(numbers, needle) }
    }
}

/** Everything that has a key too, but the pedals and the wheel. It also shows how full the boost is. */
@Composable
internal fun BoxScope.KeyboardControls(steering: RacerSteering, numbers: RacerNumbers, needle: State<Float>, isWide: Boolean, onAction: (RacerLiveAction) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.align(Alignment.BottomStart).padding(16.dp)) {
        SignalButtons(steering, numbers, isWide, onAction)
    }
    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)) {
        BoostButton(fill = numbers.boostFill, isBoosting = numbers.isBoosting, onClick = { onAction(RacerLiveAction.OnBoost) })
        Dial(numbers, needle)
    }
}

/** Light horn, blinkers and the look back: in one row, or no wider than two of them, because the dial is beside it. */
@Composable
private fun SignalButtons(steering: RacerSteering, numbers: RacerNumbers, isWide: Boolean, onAction: (RacerLiveAction) -> Unit) {
    val lightHorn = @Composable { LightHornButton(onHold = { onAction(RacerLiveAction.OnLightHornHold(it)) }) }
    val blinker = rememberBlinkerButton(chosen = numbers.blinker, onPress = { onAction(RacerLiveAction.OnBlinkerPress(it)) })
    if (isWide) {
        Row(horizontalArrangement = Arrangement.spacedBy(BLINKER_GAP), verticalAlignment = Alignment.Bottom) {
            lightHorn()
            listOf(BlinkerSide.LEFT, BlinkerSide.HAZARD, BlinkerSide.RIGHT).forEach { blinker(it) }
            LookBackButton(steering)
        }
        return
    }
    Row(horizontalArrangement = Arrangement.spacedBy(BLINKER_GAP), verticalAlignment = Alignment.CenterVertically) {
        blinker(BlinkerSide.HAZARD)
        LookBackButton(steering)
    }
    lightHorn()
    Row(horizontalArrangement = Arrangement.spacedBy(BLINKER_GAP)) {
        blinker(BlinkerSide.LEFT)
        blinker(BlinkerSide.RIGHT)
    }
}

/** For who only watches: nothing to press. */
@Composable
internal fun BoxScope.DialOnly(numbers: RacerNumbers, needle: State<Float>) = Box(modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)) { Dial(numbers, needle) }

@Composable
private fun Dial(numbers: RacerNumbers, needle: State<Float>) =
    SpeedDial(kmh = numbers.kmh, topKmh = numbers.topKmh, needleKmh = needle, boostFill = numbers.boostFill, isBoosting = numbers.isBoosting, size = DIAL_SIZE)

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

/** The one that is on pulses like the lamps of the car, wherever the buttons are. */
@Composable
private fun rememberBlinkerButton(chosen: BlinkerSide, onPress: (BlinkerSide) -> Unit): @Composable (BlinkerSide) -> Unit {
    val isLit by rememberBlinking(chosen)
    return { side ->
        when (side) {
            BlinkerSide.LEFT -> BlinkerButton(LeftBlinkerIcon, Res.string.live_racer_blink_left, side, chosen, isLit, onPress)
            BlinkerSide.RIGHT -> BlinkerButton(RightBlinkerIcon, Res.string.live_racer_blink_right, side, chosen, isLit, onPress)
            BlinkerSide.HAZARD -> BlinkerButton(HazardLightsIcon, Res.string.live_racer_hazard_lights, side, chosen, isLit, onPress)
            BlinkerSide.OFF -> Unit
        }
    }
}

@Composable
private fun BlinkerButton(icon: ImageVector, label: StringResource, button: BlinkerSide, chosen: BlinkerSide, isLit: Boolean, onPress: (BlinkerSide) -> Unit) {
    val color = when {
        button != chosen -> MaterialTheme.colorScheme.surface
        isLit -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.primaryContainer
    }
    RoundButton(label = stringResource(label), color = color, size = BLINKER_SIZE, onPress = { onPress(button) }) {
        Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(26.dp))
    }
}

@Composable
private fun rememberBlinking(chosen: BlinkerSide): State<Boolean> = produceState(initialValue = true, chosen) {
    value = true
    while (chosen != BlinkerSide.OFF) {
        delay(SIGNAL_BLINK_MILLIS)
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

@Composable
private fun BoostButton(fill: Float, isBoosting: Boolean, onClick: () -> Unit) {
    val isReady = fill >= 1f || isBoosting
    val color = if (isReady) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
    ProgressButton(stringResource(Res.string.live_racer_boost), color, progress = if (isReady) 0f else fill, onClick) {
        Icon(imageVector = Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(36.dp))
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
