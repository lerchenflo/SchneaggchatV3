package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner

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
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.abs

/** A swipe counts as soon as the finger has come this far, not only when it lifts. */
private val SWIPE_LENGTH = 24.dp

/** A fast finger that clearly goes in one direction means it, so it counts much earlier. */
private val FLICK_LENGTH = 9.dp
private val FLICK_LENGTH_PER_MILLI = 0.35.dp
private const val FLICK_CLEARNESS = 1.7f

/** After a rest this long the same finger can swipe in the same direction again. */
private const val REST_MILLIS = 90L

private val LANE_LEFT = RunnerLiveAction.OnChangeLane(-1)
private val LANE_RIGHT = RunnerLiveAction.OnChangeLane(1)

/** Swipes anywhere outside of buttons, with every finger on its own. Without lifting it, a finger can go on in another direction. */
internal fun Modifier.steerWithSwipes(onAction: (RunnerLiveAction) -> Unit): Modifier = pointerInput(onAction) {
    val fingers = HashMap<PointerId, Finger>()
    val lengths = SwipeLengths(swipe = SWIPE_LENGTH.toPx(), flick = FLICK_LENGTH.toPx(), flickPerMilli = FLICK_LENGTH_PER_MILLI.toPx())
    awaitPointerEventScope {
        while (true) {
            awaitPointerEvent().changes.forEach { change ->
                if (change.changedToDown()) fingers[change.id] = Finger(change)
                fingers[change.id]?.move(change, lengths)?.let(onAction)
                if (!change.pressed) fingers -= change.id
            }
        }
    }
}

/** A button that acts when the finger comes down, in a race nobody waits until it lifts. */
internal fun Modifier.pressAtOnce(label: String, onPress: () -> Unit): Modifier = this
    .pointerInput(onPress) {
        awaitEachGesture {
            awaitFirstDown().consume()
            onPress()
        }
    }
    .semantics {
        role = Role.Button
        onClick(label) {
            onPress()
            true
        }
    }

/** In pixels. */
private class SwipeLengths(private val swipe: Float, private val flick: Float, private val flickPerMilli: Float) {
    fun areReachedBy(way: Offset, lengthPerMilli: Float): Boolean {
        val along = maxOf(abs(way.x), abs(way.y))
        val across = minOf(abs(way.x), abs(way.y))
        val isFlick = along >= flick && lengthPerMilli >= flickPerMilli && along >= across * FLICK_CLEARNESS
        return isFlick || along >= swipe
    }
}

private class Finger(down: PointerInputChange) {
    /** Where the next swipe is measured from. */
    private var start = down.position
    private var last = down.position
    private var movedAt = down.uptimeMillis

    /** What the finger already did, a long swipe is still only one. */
    private var done: RunnerLiveAction? = null

    /** The action of a swipe that has just become long enough. */
    fun move(change: PointerInputChange, lengths: SwipeLengths): RunnerLiveAction? {
        val passedMillis = change.uptimeMillis - movedAt
        if (passedMillis > REST_MILLIS) {
            done = null
            start = last
        }
        val lengthPerMilli = if (passedMillis > 0) (change.position - last).getDistance() / passedMillis else 0f
        if (change.position != last) movedAt = change.uptimeMillis
        last = change.position
        val way = last - start
        val action = directionOf(way)
        // The start comes along, so turning back is as short as the first swipe
        if (action == done) start = last
        if (action == done || !lengths.areReachedBy(way, lengthPerMilli)) return null
        done = action
        start = last
        return action
    }
}

private fun directionOf(way: Offset): RunnerLiveAction = when {
    abs(way.x) >= abs(way.y) -> if (way.x < 0) LANE_LEFT else LANE_RIGHT
    way.y < 0 -> RunnerLiveAction.OnJump
    else -> RunnerLiveAction.OnDuck
}

/** Arrow keys or WASD, space to push and E for the slime. A key that is held counts once. */
@Composable
internal fun Modifier.steerRunnerWithKeys(onAction: (RunnerLiveAction) -> Unit): Modifier {
    val focusRequester = remember { FocusRequester() }
    val held = remember { mutableSetOf<Key>() }
    LaunchedEffect(focusRequester) { focusRequester.requestFocus() }
    return focusRequester(focusRequester)
        .onPreviewKeyEvent { event ->
            val action = actionOf(event.key) ?: return@onPreviewKeyEvent false
            if (event.type == KeyEventType.KeyUp) held -= event.key else if (held.add(event.key)) onAction(action)
            true
        }
        .focusable()
}

private fun actionOf(key: Key): RunnerLiveAction? = when (key) {
    Key.DirectionLeft, Key.A -> LANE_LEFT
    Key.DirectionRight, Key.D -> LANE_RIGHT
    Key.DirectionUp, Key.W -> RunnerLiveAction.OnJump
    Key.DirectionDown, Key.S -> RunnerLiveAction.OnDuck
    Key.Spacebar -> RunnerLiveAction.OnPush
    Key.E, Key.Enter -> RunnerLiveAction.OnThrowSlime
    else -> null
}
