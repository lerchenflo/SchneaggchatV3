package org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitVerticalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.zIndex
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** Share of its height a card has to be pulled up to be out of the hand. */
private const val DETACH_SHARE = 0.5f

/** Per second. A quick throw counts over a shorter way too. */
private val THROW_SPEED = 600.dp
private const val WAIT_FOR_TABLE_MILLIS = 1_000L

/** Where a card is while a finger pulls it out of the hand: first only upwards, once it is detached anywhere. */
private class CardPull(private val scope: CoroutineScope) {
    private val place = Animatable(Offset.Zero, Offset.VectorConverter)
    /** Ahead of [offset] by the moves that are not drawn yet. */
    var target = Offset.Zero
        private set
    private var isDetached = false

    val offset: Offset get() = place.value

    fun start() {
        target = place.value
        isDetached = false
    }

    fun moveBy(change: Offset, cardHeight: Int) {
        val moved = target + change
        target = if (isDetached) moved else Offset(target.x, moved.y.coerceAtMost(0f))
        if (isAboveHand(cardHeight)) isDetached = true
        val newPlace = target
        scope.launch { place.snapTo(newPlace) }
    }

    fun isAboveHand(cardHeight: Int): Boolean = -target.y >= cardHeight * DETACH_SHARE

    suspend fun fallBack() {
        place.animateTo(Offset.Zero)
    }
}

/**
 * The card follows the finger. Let go above the hand or thrown upwards it is played, brought back or not played it falls back.
 * [isAsking]: a question about this card is open, so it doesn't wait in front of it.
 */
@Composable
internal fun Modifier.pullOutOfHand(card: Any, isAsking: Boolean, onPlay: (() -> Unit)?): Modifier {
    val scope = rememberCoroutineScope()
    val drop = LocalCardDrop.current
    val pull = remember { CardPull(scope) }
    var spotInHand by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var isHeld by remember { mutableStateOf(false) }
    val isInFront by remember { derivedStateOf { isHeld || pull.offset != Offset.Zero } }
    val currentIsAsking by rememberUpdatedState(isAsking)
    val currentOnPlay by rememberUpdatedState(onPlay)

    // Not in the scope of the gesture: that one is cancelled when the turn ends, and the card would hang in the air
    fun letGo(isPlayed: Boolean) = scope.launch {
        // Then the card has left the hand, unless the move was refused
        if (isPlayed) withTimeoutOrNull(WAIT_FOR_TABLE_MILLIS) { snapshotFlow { currentIsAsking }.first { it } }
        drop.take(card)
        pull.fallBack()
    }

    return this
        .zIndex(if (isInFront) 1f else 0f)
        .onPlaced { spotInHand = it }
        // Before the layer that moves, so the finger is measured against something that stands still
        .pointerInput(onPlay != null) {
            if (currentOnPlay == null) return@pointerInput
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val velocity = VelocityTracker().apply { addPointerInputChange(down) }
                fun follow(change: PointerInputChange) {
                    velocity.addPointerInputChange(change)
                    pull.moveBy(change.positionChange(), size.height)
                    change.consume()
                }

                val firstMove = awaitVerticalTouchSlopOrCancellation(down.id) { change, _ -> change.consume() } ?: return@awaitEachGesture
                var isPlayed = false
                isHeld = true
                pull.start()
                try {
                    val isReleased = drag(firstMove.id, ::follow)
                    val isThrown = velocity.calculateVelocity().y <= -THROW_SPEED.toPx()
                    isPlayed = isReleased && (pull.isAboveHand(size.height) || isThrown)
                    if (isPlayed) {
                        spotInHand?.let { drop.letGo(card, Rect(it.localToRoot(Offset.Zero) + pull.target, it.size.toSize())) }
                        currentOnPlay?.invoke()
                    }
                } finally {
                    isHeld = false
                    letGo(isPlayed)
                }
            }
        }
        .graphicsLayer {
            translationX = pull.offset.x
            translationY = pull.offset.y
        }
}
