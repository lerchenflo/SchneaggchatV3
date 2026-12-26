package org.lerchenflo.schneaggchatv3mp.games.presentation.live.elements

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.KeyboardDoubleArrowUp
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.ElementsInput
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_elements_jump
import schneaggchatv3mp.composeapp.generated.resources.live_elements_walk

private val WALK_BUTTON_SIZE = 76.dp
private val JUMP_BUTTON_SIZE = 88.dp

/** Fingers land beside the buttons too. */
private val TOUCH_MARGIN = 16.dp
private val TOUCH_MARGIN_OVER_PICTURE = 8.dp
private val WALK_BUTTON_GAP = 10.dp
private const val RESTING_ALPHA = 0.55f

/** Over the picture a figure behind a button has to stay visible. */
private const val RESTING_FILL_OVER_PICTURE = 0.12f

/** What fingers and keys want together. [onSteer] hears of every change at once. */
@Stable
internal class ElementsSteering(private val onSteer: (ElementsInput) -> Unit) {
    /** -1 to the left, 1 to the right. */
    var direction by mutableIntStateOf(0)
        private set
    var isJumpPressed by mutableStateOf(false)
        private set

    fun walk(direction: Int) = change(direction, isJumpPressed)

    fun jump(isPressed: Boolean) = change(direction, isPressed)

    fun release() = change(direction = 0, isJumpPressed = false)

    private fun change(direction: Int, isJumpPressed: Boolean) {
        if (direction == this.direction && isJumpPressed == this.isJumpPressed) return
        this.direction = direction
        this.isJumpPressed = isJumpPressed
        onSteer(ElementsInput(direction, isJumpPressed))
    }
}

@Composable
internal fun rememberElementsSteering(onAction: (ElementsAction) -> Unit): ElementsSteering {
    val steering = remember(onAction) { ElementsSteering { onAction(ElementsAction.OnSteer(it)) } }
    DisposableEffect(steering) { onDispose { steering.release() } }
    return steering
}

private fun touchMargin(isOverPicture: Boolean): Dp = if (isOverPicture) TOUCH_MARGIN_OVER_PICTURE else TOUCH_MARGIN

/** Left and right for one thumb, which can slide from one to the other. */
@Composable
internal fun WalkButtons(steering: ElementsSteering, isOverPicture: Boolean, modifier: Modifier = Modifier) {
    val description = stringResource(Res.string.live_elements_walk)
    Row(
        horizontalArrangement = Arrangement.spacedBy(WALK_BUTTON_GAP),
        modifier = modifier
            .semantics { contentDescription = description }
            .holdToWalk(steering)
            .padding(touchMargin(isOverPicture)),
    ) {
        HoldButton(icon = Icons.Default.ChevronLeft, isPressed = steering.direction < 0, isOverPicture = isOverPicture, size = WALK_BUTTON_SIZE)
        HoldButton(icon = Icons.Default.ChevronRight, isPressed = steering.direction > 0, isOverPicture = isOverPicture, size = WALK_BUTTON_SIZE)
    }
}

@Composable
internal fun JumpButton(steering: ElementsSteering, isOverPicture: Boolean, modifier: Modifier = Modifier) {
    val description = stringResource(Res.string.live_elements_jump)
    Box(
        modifier = modifier
            .semantics { contentDescription = description }
            .holdToJump(steering)
            .padding(touchMargin(isOverPicture)),
    ) { HoldButton(icon = Icons.Default.KeyboardDoubleArrowUp, isPressed = steering.isJumpPressed, isOverPicture = isOverPicture, size = JUMP_BUTTON_SIZE) }
}

/** The level shines through until a finger is on it. */
@Composable
private fun HoldButton(icon: ImageVector, isPressed: Boolean, isOverPicture: Boolean, size: Dp) {
    val fillAlpha = if (isOverPicture && !isPressed) RESTING_FILL_OVER_PICTURE else 1f
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .alpha(if (isPressed) 1f else RESTING_ALPHA)
            .background(if (isPressed) ElementsColors.lightIron else ElementsColors.iron.copy(alpha = fillAlpha), CircleShape)
            .border(2.dp, ElementsColors.stoneEdge, CircleShape),
    ) { Icon(imageVector = icon, contentDescription = null, tint = ElementsColors.glass, modifier = Modifier.size(size * 0.6f)) }
}

/** The finger that came last counts, also when it leaves the buttons. */
private fun Modifier.holdToWalk(steering: ElementsSteering): Modifier = pointerInput(steering) {
    awaitPointerEventScope {
        var finger: PointerId? = null
        while (true) {
            val event = awaitPointerEvent()
            finger = event.changes.firstOrNull { it.changedToDown() }?.id ?: finger
            val change = event.changes.find { it.id == finger && it.pressed } ?: event.changes.find { it.pressed }
            finger = change?.id
            event.takeAll()
            steering.walk(if (change == null) 0 else if (change.position.x < size.width / 2) -1 else 1)
        }
    }
}

private fun Modifier.holdToJump(steering: ElementsSteering): Modifier = pointerInput(steering) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent()
            steering.jump(isPressed = event.changes.any { it.pressed })
            event.takeAll()
        }
    }
}

private fun PointerEvent.takeAll() = changes.forEach { it.consume() }

/** Arrow keys or WASD, space jumps too. [isActive] false while something else has the keys. */
@Composable
internal fun Modifier.steerElementsWithKeys(steering: ElementsSteering, isActive: Boolean): Modifier {
    val focusRequester = remember { FocusRequester() }
    val held = remember { mutableListOf<Key>() }
    LaunchedEffect(focusRequester, isActive) { if (isActive) focusRequester.requestFocus() }
    fun tell() {
        steering.walk(held.lastOrNull { it.direction != 0 }?.direction ?: 0)
        steering.jump(isPressed = held.any { it.isJump })
    }
    return this
        .onFocusChanged { focus ->
            if (!focus.hasFocus && held.isNotEmpty()) {
                held.clear()
                tell()
            }
        }
        .focusRequester(focusRequester)
        .onPreviewKeyEvent { event ->
            val key = event.key
            if (!isActive || key.direction == 0 && !key.isJump) return@onPreviewKeyEvent false
            if (event.type == KeyEventType.KeyUp) held -= key else if (key !in held) held += key
            tell()
            true
        }
        .focusable()
}

private val Key.direction: Int
    get() = when (this) {
        Key.DirectionLeft, Key.A -> -1
        Key.DirectionRight, Key.D -> 1
        else -> 0
    }

private val Key.isJump: Boolean get() = this == Key.DirectionUp || this == Key.W || this == Key.Spacebar

@Preview
@Composable
private fun SteeringPreview() {
    SchneaggchatTheme {
        val steering = remember { ElementsSteering {}.apply { walk(1) } }
        Row {
            WalkButtons(steering, isOverPicture = false)
            JumpButton(steering, isOverPicture = true)
        }
    }
}
