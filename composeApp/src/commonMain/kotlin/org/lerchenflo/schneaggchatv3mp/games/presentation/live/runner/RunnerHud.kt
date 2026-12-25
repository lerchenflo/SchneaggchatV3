package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.BackHand
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.PushSide
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerMode
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerStatus
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.PUSH_PAUSE_MS
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerItem
import org.lerchenflo.schneaggchatv3mp.games.presentation.formatGameTime
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.HUD_ALPHA
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.HudSurface
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveAvatar
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.rememberSecondsUntil
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.rememberShareOfTimeLeft
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.COIN_FLIGHT_SECONDS
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.WorldColors
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.BackButton
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_option_points
import schneaggchatv3mp.composeapp.generated.resources.live_runner_coins
import schneaggchatv3mp.composeapp.generated.resources.live_runner_lives
import schneaggchatv3mp.composeapp.generated.resources.live_runner_metres
import schneaggchatv3mp.composeapp.generated.resources.live_runner_push
import schneaggchatv3mp.composeapp.generated.resources.live_runner_throw_slime
import schneaggchatv3mp.composeapp.generated.resources.live_runner_your_place

private const val START_LIVES = 3
private const val MAX_SHOWN_STANDINGS = 3
private const val JUMP_SCALE = 1.35f
private const val LOW_TIME_SECONDS = 10
private const val OUT_ALPHA = 0.5f
private val STANDINGS_WIDTH = 176.dp
private val STANDING_PLACE_WIDTH = 14.dp
private val STANDING_POINTS_WIDTH = 32.dp
private val STANDING_LIVES_WIDTH = 10.dp

/** Of the way out and a gap. */
private val NUMBERS_BELOW = 56.dp
private val COUNT_DISC_SIZE = 34.dp
private val HEART_SIZE = 38.dp
private const val LOST_HEART_SCALE = 0.7f

/** Of its height. */
private const val SIGNPOST_TIP_SHARE = 0.36f
private val PUSH_BUTTON_SIZE = 96.dp
private val BUTTON_THICKNESS = 7.dp
private const val BUTTON_EDGE_DARKNESS = 0.35f
private val ITEM_BUTTON_SIZE = 72.dp
private val EFFECT_SIZE = 44.dp
private val EFFECT_BAR_LENGTH = 112.dp
private val EFFECT_BAR_HEIGHT = 18.dp
private const val LOW_EFFECT_SHARE = 0.25f

/** The bar stays full as long as an effect lasts longer than this. */
private const val EFFECT_BAR_MILLIS = 8_000L
private const val OWN_PLACE_MILLIS = 3_000L

/** The way out and below it the own numbers to the left, how far it is in the middle, the others to the right. */
@Composable
internal fun RunnerTopBar(
    state: RunnerLiveState,
    match: RunnerMatch,
    numbers: RunnerNumbers,
    serverNow: () -> Long,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(modifier = Modifier.weight(1f)) {
                HudSurface(shape = CircleShape) { BackButton(onBackClick = onBackClick, contentPadding = PaddingValues(0.dp)) }
            }
            HowFar(match = match, metres = numbers.metres, serverNow = serverNow)
            Box(contentAlignment = Alignment.TopEnd, modifier = Modifier.weight(1f)) {
                RunnerStandings(standings = state.standings, mode = match.mode, users = state.users, ownUserId = state.ownUserId)
            }
        }
        // They grow, so they may be wider than the way out
        FollowedNumbers(mode = match.mode, numbers = numbers, modifier = Modifier.padding(start = 4.dp, top = NUMBERS_BELOW))
    }
}

/** The time that is left, if there is one, and the metres. */
@Composable
private fun HowFar(match: RunnerMatch, metres: Int, serverNow: () -> Long) {
    val secondsLeft = match.endsAt?.takeIf { match.mode == RunnerMode.POINTS }?.let { secondsLeft(match.startsAt, endsAt = it, serverNow) }
    Signpost(isUrgent = secondsLeft != null && secondsLeft <= LOW_TIME_SECONDS) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (secondsLeft != null) TimeLeft(secondsLeft)
            Metres(metres = metres, isMain = secondsLeft == null)
        }
    }
}

/** Like those of the hiking trails: with a tip to where it goes on. */
@Composable
private fun Signpost(isUrgent: Boolean, content: @Composable () -> Unit) {
    val color = if (isUrgent) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    Surface(shape = SignpostShape, color = color, contentColor = contentColorFor(color)) {
        Box(modifier = Modifier.padding(start = 14.dp, end = 24.dp, top = 4.dp, bottom = 4.dp)) { content() }
    }
}

private val SignpostShape = GenericShape { size, _ ->
    val tipStartsAt = size.width - size.height * SIGNPOST_TIP_SHARE
    lineTo(tipStartsAt, 0f)
    lineTo(size.width, size.height / 2)
    lineTo(tipStartsAt, size.height)
    lineTo(0f, size.height)
    close()
}

@Composable
private fun FollowedNumbers(mode: RunnerMode, numbers: RunnerNumbers, modifier: Modifier = Modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = modifier) {
        when (mode) {
            RunnerMode.LAST_RUNNER -> Hearts(lives = numbers.lives)
            RunnerMode.POINTS -> CountedValue(
                icon = Icons.Default.Star,
                disc = MaterialTheme.colorScheme.primary,
                onDisc = MaterialTheme.colorScheme.onPrimary,
                description = stringResource(Res.string.live_option_points),
                count = numbers.points,
                style = MaterialTheme.typography.displaySmall,
            )
        }
        CountedValue(
            icon = SnailCoinIcon,
            disc = WorldColors.coin,
            onDisc = WorldColors.coinDark,
            description = stringResource(Res.string.live_runner_coins),
            count = rememberArrivedCoins(numbers.coins),
            style = MaterialTheme.typography.headlineMedium,
        )
    }
}

/** On a round disc, as coins look on the road. The number jumps when it grows. */
@Composable
private fun CountedValue(icon: ImageVector, disc: Color, onDisc: Color, description: String, count: Int, style: TextStyle) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.semantics(mergeDescendants = true) {},
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(COUNT_DISC_SIZE).background(disc, CircleShape).border(2.dp, WorldColors.numberEdge, CircleShape)) {
            Icon(imageVector = icon, contentDescription = description, tint = onDisc, modifier = Modifier.size(COUNT_DISC_SIZE - 10.dp))
        }
        val scale by rememberJump(count)
        ArcadeText(
            text = count.toString(),
            style = style,
            modifier = Modifier.graphicsLayer {
                scaleX = scale
                scaleY = scale
                transformOrigin = TransformOrigin(0f, 0.5f)
            },
        )
    }
}

/** A coin first flies to its number. */
@Composable
private fun rememberArrivedCoins(coins: Int): Int {
    val latest by rememberUpdatedState(coins)
    var arrived by remember { mutableIntStateOf(coins) }
    LaunchedEffect(Unit) {
        snapshotFlow { latest }.collect { taken ->
            launch {
                delay((COIN_FLIGHT_SECONDS * 1000).toLong())
                arrived = taken
            }
        }
    }
    return arrived
}

@Composable
private fun rememberJump(count: Int): State<Float> {
    val scale = remember { Animatable(1f) }
    var before by remember { mutableIntStateOf(count) }
    LaunchedEffect(count) {
        val hasGrown = count > before
        before = count
        if (hasGrown) scale.snapTo(JUMP_SCALE)
        scale.animateTo(1f)
    }
    return scale.asState()
}

@Composable
internal fun Hearts(lives: Int) {
    val description = stringResource(Res.string.live_runner_lives)
    Row {
        repeat(maxOf(START_LIVES, lives)) { index ->
            Heart(isLeft = index < lives, contentDescription = if (index == 0) "$description: $lives" else null)
        }
    }
}

@Composable
private fun Heart(isLeft: Boolean, contentDescription: String?) {
    val size by animateFloatAsState(if (isLeft) 1f else LOST_HEART_SCALE, spring(dampingRatio = Spring.DampingRatioHighBouncy, stiffness = Spring.StiffnessMediumLow))
    ArcadeIcon(
        icon = Icons.Default.Favorite,
        contentDescription = contentDescription,
        tint = if (isLeft) WorldColors.life else WorldColors.lostLife,
        size = HEART_SIZE,
        modifier = Modifier.graphicsLayer {
            scaleX = size
            scaleY = size
        },
    )
}

/** The clock waits for the start, the countdown is no part of the time. */
@Composable
private fun secondsLeft(startsAt: Long, endsAt: Long, serverNow: () -> Long): Int {
    val seconds by rememberSecondsUntil(endsAt, serverNow = { maxOf(serverNow(), startsAt) })
    return seconds
}

/** The last seconds jump. */
@Composable
private fun TimeLeft(seconds: Int) {
    val scale by rememberJump(count = (LOW_TIME_SECONDS - seconds).coerceAtLeast(0))
    Text(
        text = formatGameTime(seconds * 1000L),
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Black,
        modifier = Modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        },
    )
}

@Composable
private fun Metres(metres: Int, isMain: Boolean) {
    Text(
        text = stringResource(Res.string.live_runner_metres, metres),
        style = if (isMain) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleSmall,
        fontWeight = if (isMain) FontWeight.Black else FontWeight.Bold,
    )
}

/** Only for a moment, the standings go on showing it. */
@Composable
internal fun OwnPlace(place: Int) {
    var isShown by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        delay(OWN_PLACE_MILLIS)
        isShown = false
    }
    AnimatedVisibility(visible = isShown, exit = fadeOut()) {
        Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary) {
            Text(
                text = stringResource(Res.string.live_runner_your_place, place),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            )
        }
    }
}

/** The best ones, and the own runner also when it is further down. */
@Composable
private fun RunnerStandings(standings: List<RunnerStatus>, mode: RunnerMode, users: Map<String, UserIdentity>, ownUserId: String) {
    if (standings.size < 2) return
    val ownIndex = standings.indexOfFirst { it.userId == ownUserId }
    val lastOfTop = if (ownIndex < MAX_SHOWN_STANDINGS) MAX_SHOWN_STANDINGS else MAX_SHOWN_STANDINGS - 1
    HudSurface(shape = MaterialTheme.shapes.large) {
        Column(modifier = Modifier.widthIn(max = STANDINGS_WIDTH).fillMaxWidth().padding(4.dp)) {
            standings.forEachIndexed { index, runner ->
                if (index >= lastOfTop && index != ownIndex) return@forEachIndexed
                StandingLine(place = index + 1, runner = runner, mode = mode, user = users[runner.userId], isOwn = index == ownIndex)
            }
        }
    }
}

@Composable
private fun StandingLine(place: Int, runner: RunnerStatus, mode: RunnerMode, user: UserIdentity?, isOwn: Boolean) {
    val weight = if (isOwn) FontWeight.Black else null
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (isOwn) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        contentColor = if (isOwn) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.alpha(if (runner.outAt == null) 1f else OUT_ALPHA),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
        ) {
            Text(text = "$place", style = MaterialTheme.typography.labelLarge, fontWeight = weight, maxLines = 1, modifier = Modifier.width(STANDING_PLACE_WIDTH))
            LiveAvatar(user = user, size = 20.dp)
            Text(
                text = user?.name?.text().orEmpty(),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = weight,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            val hasPoints = mode == RunnerMode.POINTS
            Text(
                text = (if (hasPoints) runner.points else runner.lives).toString(),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.End,
                maxLines = 1,
                modifier = Modifier.widthIn(min = if (hasPoints) STANDING_POINTS_WIDTH else STANDING_LIVES_WIDTH),
            )
            if (!hasPoints) {
                Icon(
                    imageVector = Icons.Default.Favorite,
                    contentDescription = null,
                    tint = if (isOwn) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(12.dp),
                )
            }
        }
    }
}

/** For the thumb that steers: pushing, and above it what is thrown. */
@Composable
internal fun RunnerButtons(numbers: RunnerNumbers, serverNow: () -> Long, onAction: (RunnerLiveAction) -> Unit, modifier: Modifier = Modifier) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp), modifier = modifier) {
        if (numbers.held == RunnerItem.SLIME) SlimeButton(onClick = { onAction(RunnerLiveAction.OnThrowSlime) })
        PushButton(
            side = numbers.pushSide,
            isStrong = numbers.held == RunnerItem.STRONG_PUSH,
            readyAt = numbers.pushReadyAt,
            serverNow = serverNow,
            onClick = { onAction(RunnerLiveAction.OnPush) },
        )
    }
}

@Composable
private fun SlimeButton(onClick: () -> Unit) {
    val label = stringResource(Res.string.live_runner_throw_slime)
    RoundButton(label = label, color = MaterialTheme.colorScheme.tertiary, size = ITEM_BUTTON_SIZE, onPress = onClick) {
        Icon(imageVector = RunnerItem.SLIME.icon, contentDescription = null, modifier = Modifier.size(36.dp))
    }
}

/** Lit up with an arrow while somebody can be hit, [side] is where they would fly. */
@Composable
private fun PushButton(side: PushSide?, isStrong: Boolean, readyAt: Long, serverNow: () -> Long, onClick: () -> Unit) {
    val pauseLeft by rememberShareOfTimeLeft(endsAt = readyAt, wholeMillis = PUSH_PAUSE_MS, serverNow = serverNow)
    val color = if (side == null) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primary
    val label = stringResource(Res.string.live_runner_push)
    RoundButton(label = label, color = color, size = PUSH_BUTTON_SIZE, onPress = onClick) {
        CircularProgressIndicator(
            progress = { pauseLeft },
            color = contentColorFor(color),
            trackColor = Color.Transparent,
            strokeWidth = 6.dp,
            modifier = Modifier.fillMaxSize(),
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SideArrow(icon = Icons.AutoMirrored.Filled.ArrowBack, isShown = side == PushSide.LEFT)
                Icon(
                    imageVector = if (isStrong) RunnerItem.STRONG_PUSH.icon else Icons.Default.BackHand,
                    contentDescription = null,
                    modifier = Modifier.size(32.dp),
                )
                SideArrow(icon = Icons.AutoMirrored.Filled.ArrowForward, isShown = side == PushSide.RIGHT)
            }
            Text(text = label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
        }
    }
}

/** Keeps its place, so the hand between the arrows stays where it is. */
@Composable
private fun SideArrow(icon: ImageVector, isShown: Boolean) {
    Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(20.dp).alpha(if (isShown) 1f else 0f))
}

/** Thick like those of an arcade machine, and it goes down when it is pressed. */
@Composable
internal fun RoundButton(label: String, color: Color, size: Dp, onPress: () -> Unit, content: @Composable () -> Unit) {
    val scope = rememberCoroutineScope()
    val pressedShare = remember { Animatable(0f) }
    val press = {
        onPress()
        scope.launch {
            pressedShare.snapTo(1f)
            pressedShare.animateTo(0f)
        }
        Unit
    }
    Box(modifier = Modifier.size(width = size, height = size + BUTTON_THICKNESS).pressAtOnce(label, press)) {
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

/** What works at the moment, each with a bar that runs down. */
@Composable
internal fun RunnerEffects(effects: List<RunnerEffect>, serverNow: () -> Long, modifier: Modifier = Modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = modifier) {
        effects.forEach { EffectBar(effect = it, serverNow = serverNow) }
    }
}

@Composable
private fun EffectBar(effect: RunnerEffect, serverNow: () -> Long) {
    val shareLeft by rememberShareOfTimeLeft(endsAt = effect.endsAt, wholeMillis = EFFECT_BAR_MILLIS, serverNow = serverNow)
    val color = if (shareLeft > LOW_EFFECT_SHARE) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
    Box(contentAlignment = Alignment.CenterStart) {
        HudSurface(shape = CircleShape, modifier = Modifier.padding(start = EFFECT_SIZE / 2).size(EFFECT_BAR_LENGTH, EFFECT_BAR_HEIGHT)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = shareLeft
                        transformOrigin = TransformOrigin(0f, 0.5f)
                    }
                    .background(color)
            )
        }
        Surface(shape = CircleShape, color = color, contentColor = contentColorFor(color), modifier = Modifier.size(EFFECT_SIZE)) {
            Box(contentAlignment = Alignment.Center) {
                Icon(imageVector = effect.item.icon, contentDescription = stringResource(effect.item.title), modifier = Modifier.size(24.dp))
            }
        }
    }
}

@Preview
@Composable
private fun RunnerTopBarPreview() {
    val state = previewRunnerState()
    val match = state.match ?: return
    SchneaggchatTheme {
        Box(modifier = Modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest).padding(8.dp)) {
            RunnerTopBar(state = state, match = match, numbers = previewRunnerNumbers, serverNow = { 30_000L }, onBackClick = {})
        }
    }
}

@Preview
@Composable
private fun RunnerButtonsPreview() {
    SchneaggchatTheme {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.Bottom) {
            RunnerEffects(effects = previewRunnerNumbers.effects, serverNow = { 30_000L })
            RunnerButtons(numbers = previewRunnerNumbers, serverNow = { 30_000L }, onAction = {})
            RunnerButtons(numbers = RunnerNumbers(), serverNow = { 30_000L }, onAction = {})
        }
    }
}
