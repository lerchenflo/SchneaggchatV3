package org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.game

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloseFullscreen
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud.requestFocusUntilSafe
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.ProminentButton
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_guess
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_guess_map
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_map_keep_open
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_map_larger
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_map_smaller
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_place_pin

/** Width of the map while the mouse is elsewhere: small, so the photo stays in view. */
private val IDLE_MAP_WIDTH = 340.dp

/** The same for every size, so the small map is an exact miniature of the opened one. */
private const val MAP_ASPECT_RATIO = 1.5f
private const val OPEN_ANIMATION_MILLIS = 150

private val PANEL_MARGIN = 16.dp
private val PANEL_SPACING = 8.dp
private val MAP_CONTROL_SIZE = 36.dp
private val GUESS_BUTTON_HEIGHT = 56.dp

/** What the opened panel needs above and below the map. */
private val PANEL_HEIGHT_WITHOUT_MAP = MAP_CONTROL_SIZE + GUESS_BUTTON_HEIGHT + PANEL_SPACING * 2 + PANEL_MARGIN * 2

/** Widths the opened map can have; a small window limits them further. */
private enum class GuessMapSize(val width: Dp) {
    SMALL(440.dp),
    MEDIUM(560.dp),
    LARGE(700.dp),
    HUGE(880.dp),
}

/** How the player set up the guess map. Remembered above the rounds, so it stays for the whole game. */
@Stable
class DesktopGuessMapState {
    private var size by mutableStateOf(GuessMapSize.MEDIUM)

    /** Stays open without the mouse on it, until it is switched off again. */
    var isKeptOpen by mutableStateOf(false)

    fun openWidth(maxWidth: Dp): Dp = minOf(size.width, maxWidth)

    fun canEnlarge(maxWidth: Dp): Boolean = openWidth(maxWidth) < maxWidth && size != GuessMapSize.entries.last()

    fun canShrink(maxWidth: Dp): Boolean = nextSmaller(maxWidth) != null

    fun enlarge() {
        size = GuessMapSize.entries.getOrNull(size.ordinal + 1) ?: return
    }

    fun shrink(maxWidth: Dp) {
        size = nextSmaller(maxWidth) ?: return
    }

    // Compared with the width on screen: in a small window the next size down may look the same
    private fun nextSmaller(maxWidth: Dp): GuessMapSize? =
        GuessMapSize.entries.lastOrNull { it.width < openWidth(maxWidth) }
}

/**
 * The guess map of the desktop app, modeled after GeoGuessr (plan decision 76): a small map in the
 * bottom right corner that opens to a fixed size while the mouse is over it, buttons above it for
 * a bigger or smaller map and to keep it open, and the Guess button below it.
 */
@Composable
fun DesktopGuessPanel(
    mapState: DesktopGuessMapState,
    map: @Composable () -> Unit,
    guessButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hoverSource = remember { MutableInteractionSource() }
    val isOpen = rememberHoverOpen(hoverSource) || mapState.isKeptOpen

    BoxWithConstraints(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.BottomEnd) {
        val maxMapWidth = minOf(
            maxWidth - PANEL_MARGIN * 2,
            (maxHeight - PANEL_HEIGHT_WITHOUT_MAP) * MAP_ASPECT_RATIO,
        ).coerceAtLeast(1.dp)
        val openWidth = mapState.openWidth(maxMapWidth)
        val shownWidth by animateDpAsState(
            targetValue = if (isOpen) openWidth else minOf(IDLE_MAP_WIDTH, openWidth),
            animationSpec = tween(OPEN_ANIMATION_MILLIS),
        )

        Column(
            verticalArrangement = Arrangement.spacedBy(PANEL_SPACING),
            modifier = Modifier.padding(PANEL_MARGIN).width(shownWidth).hoverable(hoverSource),
        ) {
            if (isOpen) MapControls(mapState = mapState, maxMapWidth = maxMapWidth)
            GuessMapFrame(shownWidth = shownWidth, openWidth = openWidth) {
                map()
                // Touch screens have no hover: the first tap opens the map instead of placing a guess
                if (!isOpen) OpenMapTapArea(onClick = { mapState.isKeptOpen = true })
            }
            guessButton()
        }
    }
}

/**
 * Lays [content] out at the opened size and only scales it to [shownWidth]: the small map shows the
 * same area as the opened one, and the map isn't drawn anew in every step of the animation.
 */
@Composable
private fun GuessMapFrame(shownWidth: Dp, openWidth: Dp, content: @Composable () -> Unit) {
    val shape = MaterialTheme.shapes.medium
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(width = shownWidth, height = shownWidth / MAP_ASPECT_RATIO)
            .clip(shape)
            .border(2.dp, MaterialTheme.colorScheme.surface, shape),
    ) {
        Box(
            modifier = Modifier
                .requiredSize(width = openWidth, height = openWidth / MAP_ASPECT_RATIO)
                .graphicsLayer {
                    scaleX = shownWidth / openWidth
                    scaleY = shownWidth / openWidth
                },
        ) {
            content()
        }
    }
}

@Composable
private fun OpenMapTapArea(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                onClickLabel = stringResource(Res.string.schneaggguess_guess_map),
                role = Role.Button,
                onClick = onClick,
            )
    )
}

@Composable
private fun MapControls(mapState: DesktopGuessMapState, maxMapWidth: Dp) {
    Row(horizontalArrangement = Arrangement.spacedBy(PANEL_SPACING)) {
        val largerLabel = stringResource(Res.string.schneaggguess_map_larger)
        WithTooltip(largerLabel) {
            FilledTonalIconButton(
                onClick = mapState::enlarge,
                enabled = mapState.canEnlarge(maxMapWidth),
                modifier = Modifier.size(MAP_CONTROL_SIZE),
            ) {
                Icon(Icons.Default.OpenInFull, contentDescription = largerLabel, modifier = Modifier.size(18.dp))
            }
        }
        val smallerLabel = stringResource(Res.string.schneaggguess_map_smaller)
        WithTooltip(smallerLabel) {
            FilledTonalIconButton(
                onClick = { mapState.shrink(maxMapWidth) },
                enabled = mapState.canShrink(maxMapWidth),
                modifier = Modifier.size(MAP_CONTROL_SIZE),
            ) {
                Icon(Icons.Default.CloseFullscreen, contentDescription = smallerLabel, modifier = Modifier.size(18.dp))
            }
        }
        val keepOpenLabel = stringResource(Res.string.schneaggguess_map_keep_open)
        WithTooltip(keepOpenLabel) {
            FilledTonalIconToggleButton(
                checked = mapState.isKeptOpen,
                onCheckedChange = { mapState.isKeptOpen = it },
                modifier = Modifier.size(MAP_CONTROL_SIZE),
            ) {
                Icon(
                    imageVector = if (mapState.isKeptOpen) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                    contentDescription = keepOpenLabel,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WithTooltip(text: String, content: @Composable () -> Unit) {
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        tooltip = { PlainTooltip { Text(text) } },
        state = rememberTooltipState(),
        content = content,
    )
}

/** As wide as the map. Says what to do as long as no guess is placed, then becomes the Guess button. */
@Composable
internal fun DesktopGuessButton(state: SchneaggguessGameState, onGuessClick: () -> Unit) {
    if (state.pendingGuess == null) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.fillMaxWidth().height(GUESS_BUTTON_HEIGHT),
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                Text(
                    text = stringResource(Res.string.schneaggguess_place_pin),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    } else {
        ProminentButton(
            text = stringResource(Res.string.schneaggguess_guess),
            onClick = onGuessClick,
            enabled = !state.photoLoadFailed,
            isLoading = !state.isPhotoLoaded && !state.photoLoadFailed,
            modifier = Modifier.fillMaxWidth().height(GUESS_BUTTON_HEIGHT),
        )
    }
}

/**
 * Space confirms the placed guess and goes on after a round's result, like in GeoGuessr. Takes the
 * focus again on every step, because the button that had it may be gone.
 */
@Composable
fun Modifier.playWithSpaceKey(
    state: SchneaggguessGameState,
    onAction: (SchneaggguessGameAction) -> Unit,
): Modifier {
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    LaunchedEffect(state.game?.currentRound, state.resultRound) { focusRequester.requestFocusUntilSafe(focusManager) }

    return focusRequester(focusRequester)
        .onPreviewKeyEvent { event ->
            val action = spaceKeyAction(state)
            if (event.key != Key.Spacebar || action == null) return@onPreviewKeyEvent false
            if (event.type == KeyEventType.KeyUp) onAction(action)
            true
        }
        .focusable()
}

private fun spaceKeyAction(state: SchneaggguessGameState): SchneaggguessGameAction? = when {
    state.isGameOver -> null
    state.resultRound != null -> SchneaggguessGameAction.OnNextRoundClick
    state.canGuess -> SchneaggguessGameAction.OnGuessClick
    else -> null
}
