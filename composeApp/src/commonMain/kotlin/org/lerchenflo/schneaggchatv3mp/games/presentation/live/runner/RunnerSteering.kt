package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner

import androidx.compose.foundation.focusable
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
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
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

/** Whoever stays longer only rests the finger. */
private const val LONGEST_TAP_MILLIS = 200L

private val LANE_LEFT = RunnerLiveAction.OnChangeLane(-1)
private val LANE_RIGHT = RunnerLiveAction.OnChangeLane(1)

/**
 * Swipes everywhere, with every finger on its own. Without lifting it, a finger can go on in another direction.
 * Also swipes that begin on a button: they are taken before the button hears of them. A tap is what no button took.
 */
internal fun Modifier.steerWithFingers(onAction: (RunnerLiveAction) -> Unit): Modifier = pointerInput(onAction) {
    val fingers = HashMap<PointerId, Finger>()
    val lengths = SwipeLengths(swipe = SWIPE_LENGTH.toPx(), flick = FLICK_LENGTH.toPx(), flickPerMilli = FLICK_LENGTH_PER_MILLI.toPx())
    awaitPointerEventScope {
        while (true) {
            awaitPointerEvent(PointerEventPass.Initial).changes.forEach { change ->
                if (change.changedToDown()) fingers[change.id] = Finger(change.position, change.uptimeMillis, lengths)
                fingers[change.id]?.move(change.position, change.uptimeMillis)?.let { swipe ->
                    change.consume()
                    onAction(swipe)
                }
            }
            awaitPointerEvent(PointerEventPass.Main).changes.forEach { change ->
                val finger = fingers[change.id] ?: return@forEach
                if (change.isConsumed) finger.isTaken = true
                if (change.pressed) return@forEach
                fingers -= change.id
                if (finger.isTap(liftedAt = change.uptimeMillis)) onAction(RunnerLiveAction.OnRoadTap)
            }
        }
    }
}

/** In pixels. */
internal class SwipeLengths(private val swipe: Float, private val flick: Float, private val flickPerMilli: Float) {
    fun areReachedBy(way: Offset, lengthPerMilli: Float): Boolean {
        val along = maxOf(abs(way.x), abs(way.y))
        val across = minOf(abs(way.x), abs(way.y))
        val isFlick = along >= flick && lengthPerMilli >= flickPerMilli && along >= across * FLICK_CLEARNESS
        return isFlick || along >= swipe
    }

    fun isStill(way: Offset): Boolean = way.getDistance() < flick
}

/** From the moment on in which it comes down. */
internal class Finger(private val downPosition: Offset, private val downAt: Long, private val lengths: SwipeLengths) {
    /** Where the next swipe is measured from. */
    private var start = downPosition
    private var last = downPosition
    private var movedAt = downAt

    /** What the finger already did, a long swipe is still only one. */
    private var done: RunnerLiveAction? = null

    /** By a button or for a swipe, then it is no tap any more. */
    var isTaken = false

    /** The action of a swipe that has just become long enough. */
    fun move(position: Offset, now: Long): RunnerLiveAction? {
        if (!lengths.isStill(position - downPosition)) isTaken = true
        val passedMillis = now - movedAt
        if (passedMillis > REST_MILLIS) {
            done = null
            start = last
        }
        val lengthPerMilli = if (passedMillis > 0) (position - last).getDistance() / passedMillis else 0f
        if (position != last) movedAt = now
        last = position
        val way = last - start
        val action = directionOf(way)
        // The start comes along, so turning back is as short as the first swipe
        if (action == done) start = last
        if (action == done || !lengths.areReachedBy(way, lengthPerMilli)) return null
        done = action
        start = last
        return action
    }

    fun isTap(liftedAt: Long): Boolean = !isTaken && liftedAt - downAt <= LONGEST_TAP_MILLIS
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
