package org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggrodeo.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.KeyboardDoubleArrowUp
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggrodeo.SchneaggRodeoAction
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggrodeo.SchneaggRodeoState
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggrodeo.engine.SNAILS_PER_SUPER_JUMP
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggrodeo.vehicles.RodeoVehicleKind
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggrodeo.vehicles.carriage.SNAILS_PER_CARRIAGE
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggrodeo.vehicles.rocket.SNAILS_PER_ROCKET
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.NormalButton
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.game_restart
import schneaggchatv3mp.composeapp.generated.resources.games_schneaggrodeo_catch_horse
import schneaggchatv3mp.composeapp.generated.resources.games_schneaggrodeo_golden_carriage_button
import schneaggchatv3mp.composeapp.generated.resources.games_schneaggrodeo_jump
import schneaggchatv3mp.composeapp.generated.resources.games_schneaggrodeo_lasso
import schneaggchatv3mp.composeapp.generated.resources.games_schneaggrodeo_on_foot_hint
import schneaggchatv3mp.composeapp.generated.resources.games_schneaggrodeo_on_foot_hint_keys
import schneaggchatv3mp.composeapp.generated.resources.games_schneaggrodeo_rocket
import schneaggchatv3mp.composeapp.generated.resources.games_schneaggrodeo_super_jump
import schneaggchatv3mp.composeapp.generated.resources.icon_schneagg_alternative

/** Big enough to hit with a thumb without looking. */
private val BUTTON_MIN_HEIGHT = 56.dp
private val BUTTON_PADDING = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
/** The round buttons for what the snails buy, on the right. */
private val POWER_BUTTON_SIZE = 44.dp
private val POWER_ICON_SIZE = 22.dp
private val COST_SNAIL_SIZE = 12.dp
/**
 * The lasso button sits in the bottom right corner, under the right thumb (like the punch button
 * of Rayman Jungle Run): far from the rider on the left, and out of the way of the left thumb
 * jumping. Over the track it stays a bit see-through so the way ahead shows behind it.
 */
private const val LASSO_BUTTON_ALPHA_ON_TRACK = 0.8f
private val LASSO_BUTTON_HEIGHT = 56.dp
private val LASSO_BUTTON_MIN_WIDTH = 96.dp
/** The two big pads under the track. */
private val PAD_HEIGHT = 180.dp
private val PAD_SHAPE = RoundedCornerShape(28.dp)
private val PAD_ICON_SIZE = 48.dp
private val LASSO_BUTTON_PADDING = PaddingValues(horizontal = 20.dp, vertical = 8.dp)
/** How long a hint on how to play stays before it fades away. */
private const val HINT_VISIBLE_MILLIS = 3_000L

/**
 * The buttons: jump and lasso, and small round ones for what the caught snails buy (super jump,
 * rocket, golden carriage), each with its price. Taps that miss them fall through to the play area
 * and jump. [onTrack]: they float on the picture; otherwise two big pads take the room under it.
 * Thrown off, the lasso button becomes the one that catches the horse - it is the only way back up.
 */
@Composable
internal fun RodeoControls(
    state: SchneaggRodeoState,
    showKeyHints: Boolean,
    onTrack: Boolean,
    onAction: (SchneaggRodeoAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val enabled = state.isPlaying && !state.isPaused
    Box(modifier = modifier, contentAlignment = Alignment.BottomCenter) {
        when {
            // The ravens carry him off: the next run can start right away
            state.isEnding -> NormalButton(
                text = stringResource(Res.string.game_restart),
                onClick = { onAction(SchneaggRodeoAction.RestartGame) },
            )
            onTrack -> ButtonsOnTrack(state, showKeyHints, enabled, onAction)
            else -> PadsUnderTrack(state, showKeyHints, enabled, onAction)
        }
    }
}

/** Riding a vehicle the buttons would swallow the taps; a hint on how to ride it takes their place. */
@Composable
private fun ButtonsOnTrack(
    state: SchneaggRodeoState,
    showKeyHints: Boolean,
    enabled: Boolean,
    onAction: (SchneaggRodeoAction) -> Unit,
) {
    val ride = state.ride
    if (state.isOnFoot) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OnFootHint(showKeyHints)
            CatchHorseButton(state.canCatchHorse, showKeyHints, enabled, onAction, Modifier.heightIn(min = BUTTON_MIN_HEIGHT))
        }
        return
    }
    Box(modifier = Modifier.fillMaxSize()) {
        if (ride != null) {
            RodeoRideHint(ride, showKeyHints, Modifier.align(Alignment.BottomCenter))
        } else {
            RodeoPowerButtons(state, showKeyHints, enabled, onAction, Modifier.align(Alignment.BottomCenter))
        }
        if (ride == null || ride.keepsButtons) {
            RodeoLassoButton(
                ride = ride,
                showKeyHints = showKeyHints,
                enabled = enabled,
                alpha = LASSO_BUTTON_ALPHA_ON_TRACK,
                shape = ButtonDefaults.filledTonalShape,
                onAction = onAction,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .height(LASSO_BUTTON_HEIGHT)
                    .widthIn(min = LASSO_BUTTON_MIN_WIDTH)
            )
        }
    }
}

/**
 * Jump under the left thumb, the lasso under the right one. The jump pad only shows where to press:
 * the play area around it takes the press all the same. On a vehicle it tells how to ride it, or the
 * pads are up and down.
 */
@Composable
private fun PadsUnderTrack(
    state: SchneaggRodeoState,
    showKeyHints: Boolean,
    enabled: Boolean,
    onAction: (SchneaggRodeoAction) -> Unit,
) {
    val ride = state.ride
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        when {
            state.isOnFoot -> OnFootHint(showKeyHints)
            ride == null -> RodeoPowerButtons(state, showKeyHints, enabled, onAction, Modifier.align(Alignment.End))
            state.steers -> RodeoRideHint(ride, showKeyHints)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(PAD_HEIGHT),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val pad = Modifier
                .weight(1f)
                .fillMaxHeight()
            RodeoPad(modifier = pad) {
                if (state.steers) {
                    Icon(Icons.Default.KeyboardArrowUp, contentDescription = null, modifier = Modifier.size(PAD_ICON_SIZE))
                } else {
                    Text(
                        text = when {
                            ride == null -> stringResource(Res.string.games_schneaggrodeo_jump)
                            showKeyHints -> stringResource(ride.rideHintKeys)
                            else -> stringResource(ride.rideHint)
                        },
                        style = MaterialTheme.typography.titleLarge,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }
            }
            when {
                state.isOnFoot -> CatchHorseButton(state.canCatchHorse, showKeyHints, enabled, onAction, pad, PAD_SHAPE)
                ride == null || ride.keepsButtons -> RodeoLassoButton(
                    ride = ride,
                    showKeyHints = showKeyHints,
                    enabled = enabled,
                    alpha = 1f,
                    shape = PAD_SHAPE,
                    onAction = onAction,
                    modifier = pad
                )
                state.steers -> RodeoPad(modifier = pad) {
                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(PAD_ICON_SIZE))
                }
            }
        }
    }
}

/** Marks a part of the play area; the press itself goes to the play area. */
@Composable
private fun RodeoPad(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant) {
        Box(
            modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant, PAD_SHAPE),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}

/** What the caught snails buy; each button only shows while it can be used. */
@Composable
private fun RodeoPowerButtons(
    state: SchneaggRodeoState,
    showKeyHints: Boolean,
    enabled: Boolean,
    onAction: (SchneaggRodeoAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        PowerButtonVisibility(visible = state.superJumpCharges > 0 && state.superJumpAllowed) {
            RodeoPowerButton(
                icon = Icons.Default.KeyboardDoubleArrowUp,
                label = stringResource(Res.string.games_schneaggrodeo_super_jump, state.superJumpCharges),
                cost = SNAILS_PER_SUPER_JUMP,
                charges = state.superJumpCharges,
                key = keyHint("J", showKeyHints),
                enabled = enabled,
                onClick = { onAction(SchneaggRodeoAction.OnSuperJumpClick) },
            )
        }
        // Easter egg: shows up once enough snails are saved up instead of spent on super jumps
        PowerButtonVisibility(visible = state.rocketReady) {
            RodeoPowerButton(
                icon = Icons.Default.RocketLaunch,
                label = stringResource(Res.string.games_schneaggrodeo_rocket),
                cost = SNAILS_PER_ROCKET,
                key = keyHint("R", showKeyHints),
                enabled = enabled,
                onClick = { onAction(SchneaggRodeoAction.OnRocketClick) },
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.tertiary,
                    contentColor = MaterialTheme.colorScheme.onTertiary
                ),
            )
        }
        // Even more snails saved up: the golden carriage
        PowerButtonVisibility(visible = state.carriageReady) {
            RodeoPowerButton(
                icon = Icons.Default.EmojiEvents,
                label = stringResource(Res.string.games_schneaggrodeo_golden_carriage_button),
                cost = SNAILS_PER_CARRIAGE,
                key = keyHint("G", showKeyHints),
                enabled = enabled,
                onClick = { onAction(SchneaggRodeoAction.OnCarriageClick) },
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary
                ),
            )
        }
    }
}

@Composable
private fun RowScope.PowerButtonVisibility(visible: Boolean, content: @Composable () -> Unit) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + expandHorizontally(),
        exit = fadeOut() + shrinkHorizontally()
    ) {
        content()
    }
}

/** The lasso button, while riding the horse or a vehicle that keeps it (see RodeoVehicleKind.keepsButtons). */
@Composable
private fun RodeoLassoButton(
    ride: RodeoVehicleKind?,
    showKeyHints: Boolean,
    enabled: Boolean,
    alpha: Float,
    shape: Shape,
    onAction: (SchneaggRodeoAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    FilledTonalButton(
        onClick = { onAction(SchneaggRodeoAction.OnLassoClick) },
        enabled = enabled,
        shape = shape,
        contentPadding = LASSO_BUTTON_PADDING,
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = colors.secondaryContainer.copy(alpha = alpha),
            contentColor = colors.onSecondaryContainer,
            disabledContainerColor = colors.onSurface.copy(alpha = alpha * 0.12f),
        ),
        // Keeps keyboard focus on the play area so space / L keep working after a click
        modifier = modifier.focusProperties { canFocus = false }
    ) {
        Text(
            text = stringResource(ride?.lassoLabel ?: Res.string.games_schneaggrodeo_lasso) + keyHint("L", showKeyHints),
            style = MaterialTheme.typography.titleLarge
        )
    }
}

/** Thrown off: the lasso is the way back into the saddle. Throwable any time, it pulses once the horse is [inReach]. */
@Composable
private fun CatchHorseButton(
    inReach: Boolean,
    showKeyHints: Boolean,
    enabled: Boolean,
    onAction: (SchneaggRodeoAction) -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = ButtonDefaults.shape,
) {
    val pulse by rememberInfiniteTransition(label = "lassoPulse").animateFloat(
        initialValue = 1f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(450), RepeatMode.Reverse),
        label = "lassoPulseScale"
    )
    Button(
        onClick = { onAction(SchneaggRodeoAction.OnLassoClick) },
        enabled = enabled,
        shape = shape,
        contentPadding = BUTTON_PADDING,
        modifier = modifier
            .graphicsLayer {
                val scale = if (inReach) pulse else 1f
                scaleX = scale
                scaleY = scale
            }
            .focusProperties { canFocus = false }
    ) {
        Text(
            text = stringResource(Res.string.games_schneaggrodeo_catch_horse) + keyHint("L", showKeyHints),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun OnFootHint(showKeyHints: Boolean) {
    RodeoHint(
        text = stringResource(
            if (showKeyHints) Res.string.games_schneaggrodeo_on_foot_hint_keys else Res.string.games_schneaggrodeo_on_foot_hint
        )
    )
}

/**
 * A small round button for something the snails buy: [icon] with the [charges] bought (if more
 * than one) in a badge, and its price in snails under it. [label] is read out by screen readers.
 */
@Composable
private fun RodeoPowerButton(
    icon: ImageVector,
    label: String,
    cost: Int,
    key: String,
    enabled: Boolean,
    onClick: () -> Unit,
    charges: Int = 1,
    colors: IconButtonColors = IconButtonDefaults.filledIconButtonColors(),
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        BadgedBox(
            badge = {
                if (charges > 1) Badge { Text(text = "$charges") }
            }
        ) {
            FilledIconButton(
                onClick = onClick,
                enabled = enabled,
                colors = colors,
                modifier = Modifier
                    .size(POWER_BUTTON_SIZE)
                    .focusProperties { canFocus = false }
            ) {
                Icon(imageVector = icon, contentDescription = label, modifier = Modifier.size(POWER_ICON_SIZE))
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .padding(top = 2.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f), RoundedCornerShape(8.dp))
                .padding(horizontal = 4.dp, vertical = 1.dp)
        ) {
            Text(
                text = "$cost",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Image(
                painter = painterResource(Res.drawable.icon_schneagg_alternative),
                contentDescription = null,
                modifier = Modifier
                    .padding(start = 2.dp)
                    .size(COST_SNAIL_SIZE)
            )
            if (key.isNotEmpty()) {
                Text(
                    text = key,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** Tells how to ride the current vehicle, in place of (or next to) the buttons. */
@Composable
private fun RodeoRideHint(ride: RodeoVehicleKind, showKeyHints: Boolean, modifier: Modifier = Modifier) {
    RodeoHint(text = stringResource(if (showKeyHints) ride.rideHintKeys else ride.rideHint), modifier = modifier)
}

/** A short hint on how to play, in a small box over the track; fades away after a few seconds. */
@Composable
private fun RodeoHint(text: String, modifier: Modifier = Modifier) {
    var visible by remember(text) { mutableStateOf(true) }
    LaunchedEffect(text) {
        delay(HINT_VISIBLE_MILLIS)
        visible = false
    }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f), RoundedCornerShape(8.dp))
                .padding(horizontal = 6.dp, vertical = 2.dp),
            textAlign = TextAlign.Center
        )
    }
}

/** Key name appended to a button label on desktop, e.g. "Lasso [L]". */
private fun keyHint(key: String, show: Boolean): String = if (show) " [$key]" else ""
