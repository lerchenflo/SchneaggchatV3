package org.lerchenflo.schneaggchatv3mp.sharedUi

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp

@Composable
fun Modifier.clearFocusOnTap() : Modifier {
    val focusManager = LocalFocusManager.current
    // IOSKEYBOARDFIX: on iOS clearFocus() alone does not always resign the first responder,
    // so the keyboard stays up. Every dialog in this app already pairs it with hide().
    val keyboardController = LocalSoftwareKeyboardController.current
    return this.pointerInput(Unit) {
        detectTapGestures {
            keyboardController?.hide() // IOSKEYBOARDFIX
            focusManager.clearFocus()
        }
    }
}

/** Nothing inside reacts to touches while [isEnabled] is false. It is asked at every touch, not only when the screen is drawn again. */
@Composable
fun Modifier.touchableWhile(isEnabled: () -> Boolean): Modifier {
    val currentIsEnabled by rememberUpdatedState(isEnabled)

    return this.pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                // Initial: before anything inside gets the touch
                val event = awaitPointerEvent(PointerEventPass.Initial)
                if (!currentIsEnabled()) event.changes.forEach { it.consume() }
            }
        }
    }
}

/**
 * [onRightClick] for the right mouse button, e.g. for a menu that opens with a long press on a phone.
 * Compose's tap and long press detection only knows the left button on desktop.
 */
@Composable
fun Modifier.onRightClick(onRightClick: () -> Unit): Modifier {
    val currentOnRightClick by rememberUpdatedState(onRightClick)

    return this.pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent()
                val isRightClick = event.type == PointerEventType.Press && event.buttons.isSecondaryPressed
                // Consumed: something inside has its own right click, e.g. the copy menu of a text field
                if (isRightClick && event.changes.none { it.isConsumed }) {
                    event.changes.forEach { it.consume() }
                    currentOnRightClick()
                }
            }
        }
    }
}

/**
 * Empty space below the last item of a scrolling page. It scrolls with the content, so the last item
 * can be moved above a floating button or whatever else covers the bottom edge (56 dp button plus
 * 16 dp on both sides). The chat list and every settings page use it; for a `LazyColumn` it goes
 * into `contentPadding`.
 */
val ScrollBottomSpace = 88.dp

/** For a `Column` with `verticalScroll`: put it after `verticalScroll`, so the space scrolls with the content. */
fun Modifier.scrollBottomSpace(): Modifier = padding(bottom = ScrollBottomSpace)

// Desktop mouse wheels only report scroll input on the y axis, but a row that scrolls sideways only
// reacts to its own (x) axis - so without this, it can't be scrolled with a mouse wheel on desktop,
// only by dragging.
private val MOUSE_WHEEL_SCROLL_STEP = 48.dp

/**
 * Drop-in replacement for [Modifier.horizontalScroll] that also reacts to a desktop mouse
 * wheel by forwarding its (vertical) scroll delta into [state].
 */
@Composable
fun Modifier.horizontalScrollWithMouseWheel(state: ScrollState = rememberScrollState()): Modifier =
    horizontalScroll(state).mouseWheelScrollsSideways(state)

/**
 * A desktop mouse wheel scrolls [state] sideways, [step] per notch. With [passOnAtEnd] the wheel goes
 * on to the page around it once [state] is at its end; needed for a row inside a list that scrolls itself.
 */
@Composable
fun Modifier.mouseWheelScrollsSideways(
    state: ScrollableState,
    step: Dp = MOUSE_WHEEL_SCROLL_STEP,
    passOnAtEnd: Boolean = false,
): Modifier {
    val stepPx = with(LocalDensity.current) { step.toPx() }

    return this.pointerInput(state, stepPx, passOnAtEnd) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent()
                if (event.type == PointerEventType.Scroll) {
                    val scrollDelta = event.changes.firstOrNull()?.scrollDelta?.y ?: 0f
                    if (scrollDelta != 0f) {
                        val scrolled = state.dispatchRawDelta(scrollDelta * stepPx)
                        if (scrolled != 0f || !passOnAtEnd) event.changes.forEach { it.consume() }
                    }
                }
            }
        }
    }
}

private const val MOUSE_WHEEL_ZOOM_IN = 1.1f
private const val MOUSE_WHEEL_ZOOM_OUT = 0.9f

/**
 * Hoisted zoom/pan state for [Modifier.zoomable]. Hoisted so callers can react to [scale]
 * (e.g. morphing a clip shape while zooming).
 *
 * @param clampToBounds keep the zoomed content covering its own layout bounds while panning.
 * When false the content can be panned freely, partly off screen.
 */
@Stable
class ZoomState(
    private val maxScale: Float = 5f,
    private val clampToBounds: Boolean = true
) {
    var scale by mutableFloatStateOf(1f)
        private set
    var offset by mutableStateOf(Offset.Zero)
        private set

    internal var size: IntSize = IntSize.Zero

    // Applies a zoom change centered on `centroid` (in the content's own, pre-transform local
    // coordinates), plus an optional pan delta. This keeps the point under the fingers/cursor
    // stationary while zooming, instead of always zooming around the content center.
    internal fun applyZoom(centroid: Offset, zoomChange: Float, panChange: Offset = Offset.Zero) {
        val newScale = (scale * zoomChange).coerceIn(1f, maxScale)

        // Vector from content center to the zoom centroid.
        val centroidX = centroid.x - size.width / 2f
        val centroidY = centroid.y - size.height / 2f

        var newOffsetX = centroidX - newScale * (centroidX - offset.x) / scale + panChange.x
        var newOffsetY = centroidY - newScale * (centroidY - offset.y) / scale + panChange.y

        if (newScale <= 1f) {
            newOffsetX = 0f
            newOffsetY = 0f
        } else if (clampToBounds) {
            val maxOffsetX = size.width * (newScale - 1f) / 2f
            val maxOffsetY = size.height * (newScale - 1f) / 2f
            newOffsetX = newOffsetX.coerceIn(-maxOffsetX, maxOffsetX)
            newOffsetY = newOffsetY.coerceIn(-maxOffsetY, maxOffsetY)
        }

        scale = newScale
        offset = Offset(newOffsetX, newOffsetY)
    }
}

@Composable
fun rememberZoomState(maxScale: Float = 5f, clampToBounds: Boolean = true): ZoomState =
    remember(maxScale, clampToBounds) { ZoomState(maxScale, clampToBounds) }

/**
 * Pinch-to-zoom + pan on touch, and mouse wheel zoom on desktop. Zooms around the
 * finger/cursor position.
 *
 * Modifiers chained after this one live inside the zoomed layer, so e.g. a clipping
 * `graphicsLayer { shape = ...; clip = true }` scales along with the content.
 */
fun Modifier.zoomable(state: ZoomState): Modifier = this
    .onSizeChanged { state.size = it }
    .pointerInput(state) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false)
            do {
                val event = awaitPointerEvent()
                // One finger on an unzoomed picture does nothing here: the drag is left to a parent
                // (e.g. the pager of the image viewer)
                val transforming = event.changes.count { it.pressed } > 1 || state.scale > 1f
                if (transforming) {
                    val zoom = event.calculateZoom()
                    val pan = event.calculatePan()
                    if (zoom != 1f || pan != Offset.Zero) {
                        state.applyZoom(event.calculateCentroid(useCurrent = false), zoom, pan)
                        event.changes.forEach { if (it.positionChanged()) it.consume() }
                    }
                }
            } while (event.changes.any { it.pressed })
        }
    }
    .pointerInput(state) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent()
                if (event.type == PointerEventType.Scroll) {
                    val change = event.changes.firstOrNull() ?: continue
                    val scrollDelta = change.scrollDelta.y
                    if (scrollDelta != 0f) {
                        val zoomFactor = if (scrollDelta < 0) MOUSE_WHEEL_ZOOM_IN else MOUSE_WHEEL_ZOOM_OUT
                        state.applyZoom(change.position, zoomFactor)
                        event.changes.forEach { it.consume() }
                    }
                }
            }
        }
    }
    .graphicsLayer {
        scaleX = state.scale
        scaleY = state.scale
        translationX = state.offset.x
        translationY = state.offset.y
    }
