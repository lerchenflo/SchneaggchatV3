package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.currentStateAsState
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CarLook
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameId
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.carOf
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.HudSurface
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.HudText
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveScenery
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.ROUND_SCENERY_SHAPE
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world.DriverCars
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world.DriverPaints
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world.HandTurn
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world.color
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_racer_strength_enduro
import schneaggchatv3mp.composeapp.generated.resources.live_racer_strength_supermoto
import schneaggchatv3mp.composeapp.generated.resources.live_racer_car_enduro
import schneaggchatv3mp.composeapp.generated.resources.live_racer_car_supermoto
import schneaggchatv3mp.composeapp.generated.resources.live_racer_car_big_van
import schneaggchatv3mp.composeapp.generated.resources.live_racer_car_convertible
import schneaggchatv3mp.composeapp.generated.resources.live_racer_car_estate
import schneaggchatv3mp.composeapp.generated.resources.live_racer_car_off_roader
import schneaggchatv3mp.composeapp.generated.resources.live_racer_car_pickup
import schneaggchatv3mp.composeapp.generated.resources.live_racer_car_sports
import schneaggchatv3mp.composeapp.generated.resources.live_racer_car_tractor
import schneaggchatv3mp.composeapp.generated.resources.live_racer_next_car
import schneaggchatv3mp.composeapp.generated.resources.live_racer_paint
import schneaggchatv3mp.composeapp.generated.resources.live_racer_previous_car
import schneaggchatv3mp.composeapp.generated.resources.live_racer_strength_big_van
import schneaggchatv3mp.composeapp.generated.resources.live_racer_strength_convertible
import schneaggchatv3mp.composeapp.generated.resources.live_racer_strength_estate
import schneaggchatv3mp.composeapp.generated.resources.live_racer_strength_off_roader
import schneaggchatv3mp.composeapp.generated.resources.live_racer_strength_pickup
import schneaggchatv3mp.composeapp.generated.resources.live_racer_strength_sports
import schneaggchatv3mp.composeapp.generated.resources.live_racer_strength_tractor
import kotlin.math.PI

private val PAINT_SIZE = 24.dp
private val PAINT_TOUCH_SIZE = 48.dp
private val CHOSEN_RING = 3.dp
private val OTHER_PAINT_SIZE = 14.dp
private const val OTHER_CARS_IN_ROW = 2

/** In radians, for a finger that goes over the whole picture. */
private const val TURN_OVER_WIDTH = 1.2f * PI.toFloat()

private class CarText(val name: StringResource, val strength: StringResource)

/** In the order of [DriverCars]. */
private val CarTexts = listOf(
    CarText(Res.string.live_racer_car_sports, Res.string.live_racer_strength_sports),
    CarText(Res.string.live_racer_car_convertible, Res.string.live_racer_strength_convertible),
    CarText(Res.string.live_racer_car_estate, Res.string.live_racer_strength_estate),
    CarText(Res.string.live_racer_car_off_roader, Res.string.live_racer_strength_off_roader),
    CarText(Res.string.live_racer_car_pickup, Res.string.live_racer_strength_pickup),
    CarText(Res.string.live_racer_car_big_van, Res.string.live_racer_strength_big_van),
    CarText(Res.string.live_racer_car_tractor, Res.string.live_racer_strength_tractor),
    CarText(Res.string.live_racer_car_supermoto, Res.string.live_racer_strength_supermoto),
    CarText(Res.string.live_racer_car_enduro, Res.string.live_racer_strength_enduro),
)

/** In the lobby instead of the scenery of the game: the own car for the next race. [modifier] is for its picture. */
@Composable
internal fun RacerGarage(modifier: Modifier = Modifier, viewModel: RacerLiveViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    GarageContent(state = state, onAction = viewModel::onAction, modifier = modifier)
}

/**
 * The own car with its paints, the cars of the others and the picture quality. [modifier] is for the picture of the car.
 * Keywords: garage, car, paint, choose, lobby, quality
 */
@Composable
private fun GarageContent(state: RacerLiveState, onAction: (RacerLiveAction) -> Unit, modifier: Modifier = Modifier) {
    val onChoose = { car: CarLook -> onAction(RacerLiveAction.OnCarChoose(car)) }
    val car = state.ownCar
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(contentAlignment = Alignment.Center, modifier = modifier.clip(ROUND_SCENERY_SHAPE)) {
            CarPicture(car)
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth().padding(8.dp)) {
                ModelButton(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(Res.string.live_racer_previous_car), onClick = { onChoose(state.carAfter(steps = -1)) })
                ModelButton(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(Res.string.live_racer_next_car), onClick = { onChoose(state.carAfter(steps = 1)) })
            }
            HudText(
                text = car.name(),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.align(Alignment.BottomCenter).padding(8.dp),
            )
        }
        CarStrengths(values = carOf(car.model), summary = stringResource(car.text.strength))
        Paints(chosen = car.color, onChoose = { onChoose(car.copy(paint = it)) })
        OtherCars(cars = state.otherCars, users = state.users)
        PictureQualityPicker(state.picture, onAction)
    }
}

/** Turns the car with the finger, only sideways: up and down scrolls the lobby. */
internal fun Modifier.turnByHand(hand: HandTurn): Modifier = pointerInput(hand) {
    detectHorizontalDragGestures { change, amount ->
        change.consume()
        hand.turnBy(-amount / size.width * TURN_OVER_WIDTH)
    }
}

/** The scenery stays until the 3D picture is there, and on devices that can't show it. In the background nothing is drawn. */
@Composable
private fun CarPicture(car: CarLook) {
    var isShown by remember { mutableStateOf(false) }
    var canShow3d by remember { mutableStateOf(true) }
    val hand = remember { HandTurn() }
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    if (canShow3d && lifecycle.isAtLeast(Lifecycle.State.STARTED)) {
        GarageScene(car = car, hand = hand, onShown = { isShown = true }, onFailed = { canShow3d = false }, modifier = Modifier.fillMaxSize().turnByHand(hand))
        DisposableEffect(Unit) { onDispose { isShown = false } }
    }
    AnimatedVisibility(visible = !isShown, enter = EnterTransition.None, exit = fadeOut()) {
        LiveScenery(gameId = LiveGameId.RACER_LIVE, modifier = Modifier.fillMaxSize())
    }
}

@Composable
private fun ModelButton(icon: ImageVector, label: String, onClick: () -> Unit) = HudSurface(shape = CircleShape) {
    IconButton(onClick = onClick) { Icon(imageVector = icon, contentDescription = label) }
}

@Composable
private fun Paints(chosen: Color, onChoose: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth().selectableGroup()) {
        DriverPaints.forEachIndexed { number, color ->
            PaintDot(color = color, label = stringResource(Res.string.live_racer_paint, number + 1), isChosen = color == chosen, onClick = { onChoose(number) }, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun PaintDot(color: Color, label: String, isChosen: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val ring = if (isChosen) MaterialTheme.colorScheme.primary else Color.Transparent
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(PAINT_TOUCH_SIZE)
            .selectable(selected = isChosen, role = Role.RadioButton, interactionSource = null, indication = null, onClick = onClick)
            .semantics { contentDescription = label },
    ) {
        Box(
            modifier = Modifier
                .size(PAINT_SIZE + CHOSEN_RING * 4)
                .border(CHOSEN_RING, ring, CircleShape)
                .padding(CHOSEN_RING * 2)
                .paintDot(color),
        )
    }
}

/** What the others are going to drive. As high whatever they choose, or the lobby below would jump. */
@Composable
private fun OtherCars(cars: Map<String, CarLook?>, users: Map<String, UserIdentity>) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        cars.entries.chunked(OTHER_CARS_IN_ROW).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                row.forEach { (userId, car) -> OtherCar(car = car, driverName = users[userId]?.name.text(), modifier = Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun OtherCar(car: CarLook?, driverName: String, modifier: Modifier = Modifier) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), modifier = modifier) {
        Box(modifier = Modifier.size(OTHER_PAINT_SIZE).paintDot(car?.color ?: Color.Transparent))
        Column(modifier = Modifier.weight(1f, fill = false)) {
            Text(text = driverName, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                text = car?.name().orEmpty(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun CarLook.name(): String = stringResource(text.name)

private val CarLook.text: CarText get() = CarTexts[model.mod(CarTexts.size)]

@Composable
private fun Modifier.paintDot(color: Color): Modifier = clip(CircleShape).background(color).border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)

@Preview
@Composable
private fun RacerGaragePreview() {
    SchneaggchatTheme { GarageContent(state = previewGarageState(), onAction = {}, modifier = Modifier.fillMaxWidth().height(170.dp)) }
}
