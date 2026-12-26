package org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

private val BUTTON_THICKNESS = 7.dp
private const val BUTTON_EDGE_DARKNESS = 0.35f

/**
 * Thick like those of an arcade machine, and it goes down when it is pressed. [isSwipedOver]: swipes may begin on it,
 * so it acts when the finger lifts, and not at all if whoever listens for swipes has taken that one. It stays down until [onRelease].
 */
@Composable
internal fun RoundButton(label: String, color: Color, size: Dp, onPress: () -> Unit, onRelease: () -> Unit = {}, isSwipedOver: Boolean = false, content: @Composable () -> Unit) {
    val scope = rememberCoroutineScope()
    val pressedShare = remember { Animatable(0f) }
    // A new picture of the button may not end what a finger holds
    val currentOnPress by rememberUpdatedState(onPress)
    val currentOnRelease by rememberUpdatedState(onRelease)
    val press = remember(scope) {
        {
            currentOnPress()
            scope.launch { pressedShare.snapTo(1f) }
            Unit
        }
    }
    val release = remember(scope) {
        {
            currentOnRelease()
            scope.launch {
                pressedShare.snapTo(1f)
                pressedShare.animateTo(0f)
            }
            Unit
        }
    }
    val pressing = if (isSwipedOver) {
        Modifier.clickable(interactionSource = null, indication = null, onClickLabel = label, role = Role.Button) {
            press()
            release()
        }
    } else {
        Modifier.pressAtOnce(label, press, release)
    }
    Box(modifier = Modifier.size(width = size, height = size + BUTTON_THICKNESS).then(pressing)) {
        Surface(shape = CircleShape, color = lerp(color, MaterialTheme.colorScheme.scrim, BUTTON_EDGE_DARKNESS), modifier = Modifier.padding(top = BUTTON_THICKNESS).size(size)) {}
        Surface(
            shape = CircleShape,
            color = color,
            contentColor = contentColorFor(color),
            modifier = Modifier.size(size).graphicsLayer { translationY = BUTTON_THICKNESS.toPx() * pressedShare.value },
        ) {
            Box(contentAlignment = Alignment.Center) { content() }
        }
    }
}

/** A button that acts when the finger comes down, in a race nobody waits until it lifts. */
private fun Modifier.pressAtOnce(label: String, onPress: () -> Unit, onRelease: () -> Unit): Modifier = this
    .pointerInput(onPress, onRelease) {
        awaitEachGesture {
            awaitFirstDown().consume()
            onPress()
            try {
                do {
                    val event = awaitPointerEvent()
                } while (event.changes.any { it.pressed })
            } finally {
                onRelease()
            }
        }
    }
    .semantics {
        role = Role.Button
        onClick(label) {
            onPress()
            onRelease()
            true
        }
    }
