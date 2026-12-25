package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.BackHand
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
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
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveStatusValue
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.rememberSecondsUntil
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.rememberShareOfTimeLeft
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.BackButton
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_option_points
import schneaggchatv3mp.composeapp.generated.resources.live_runner_coins
import schneaggchatv3mp.composeapp.generated.resources.live_runner_lives
import schneaggchatv3mp.composeapp.generated.resources.live_runner_metres
import schneaggchatv3mp.composeapp.generated.resources.live_runner_push
import schneaggchatv3mp.composeapp.generated.resources.live_runner_throw_slime

private const val START_LIVES = 3
private const val MAX_SHOWN_STANDINGS = 4
private const val LOW_TIME_SECONDS = 10
private const val OUT_ALPHA = 0.5f
private val STANDINGS_WIDTH = 176.dp

/** Of an icon with four digits, so nothing moves while the numbers grow. */
private val NUMBERS_WIDTH = 68.dp
private val STANDING_PLACE_WIDTH = 14.dp
private val STANDING_POINTS_WIDTH = 32.dp
private val STANDING_LIVES_WIDTH = 10.dp
private val PUSH_BUTTON_SIZE = 96.dp
private val ITEM_BUTTON_SIZE = 72.dp
private val EFFECT_SIZE = 44.dp

/** The ring stays full as long as an effect lasts longer than this. */
private const val EFFECT_RING_MILLIS = 8_000L

/** The way out and the own numbers to the left, how far it is in the middle, the others to the right. */
@Composable
internal fun RunnerTopBar(
    state: RunnerLiveState,
    match: RunnerMatch,
    numbers: RunnerNumbers,
    serverNow: () -> Long,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
            HudSurface(shape = CircleShape) { BackButton(onBackClick = onBackClick, contentPadding = PaddingValues(0.dp)) }
            FollowedNumbers(mode = match.mode, numbers = numbers)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (match.mode == RunnerMode.POINTS && match.endsAt != null) TimeLeft(startsAt = match.startsAt, endsAt = match.endsAt, serverNow = serverNow)
            Metres(metres = numbers.metres)
        }
        Box(contentAlignment = Alignment.TopEnd, modifier = Modifier.weight(1f)) {
            RunnerStandings(standings = state.standings, mode = match.mode, users = state.users, ownUserId = state.ownUserId)
        }
    }
}

@Composable
private fun FollowedNumbers(mode: RunnerMode, numbers: RunnerNumbers) {
    HudSurface {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
            when (mode) {
                RunnerMode.LAST_RUNNER -> Hearts(lives = numbers.lives)
                RunnerMode.POINTS -> LiveStatusValue(
                    icon = Icons.Default.Star,
                    description = stringResource(Res.string.live_option_points),
                    text = numbers.points.toString(),
                    modifier = Modifier.widthIn(min = NUMBERS_WIDTH),
                )
            }
            LiveStatusValue(
                icon = SnailCoinIcon,
                description = stringResource(Res.string.live_runner_coins),
                text = numbers.coins.toString(),
                modifier = Modifier.widthIn(min = NUMBERS_WIDTH),
            )
        }
    }
}

@Composable
private fun Hearts(lives: Int) {
    val description = stringResource(Res.string.live_runner_lives)
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        repeat(maxOf(START_LIVES, lives)) { index ->
            Icon(
                imageVector = if (index < lives) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                contentDescription = if (index == 0) "$description: $lives" else null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun TimeLeft(startsAt: Long, endsAt: Long, serverNow: () -> Long) {
    // The clock waits for the start, the countdown is no part of the time
    val seconds by rememberSecondsUntil(endsAt, serverNow = { maxOf(serverNow(), startsAt) })
    HudSurface {
        Text(
            text = formatGameTime(seconds * 1000L),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = if (seconds <= LOW_TIME_SECONDS) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun Metres(metres: Int) {
    HudSurface {
        Text(
            text = stringResource(Res.string.live_runner_metres, metres),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
        )
    }
}

/** The best ones, and the own runner also when it is further down. */
@Composable
private fun RunnerStandings(standings: List<RunnerStatus>, mode: RunnerMode, users: Map<String, UserIdentity>, ownUserId: String) {
    if (standings.size < 2) return
    val ownIndex = standings.indexOfFirst { it.userId == ownUserId }
    val lastOfTop = if (ownIndex < MAX_SHOWN_STANDINGS) MAX_SHOWN_STANDINGS else MAX_SHOWN_STANDINGS - 1
    HudSurface {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.widthIn(max = STANDINGS_WIDTH).fillMaxWidth().padding(6.dp)) {
            standings.forEachIndexed { index, runner ->
                if (index >= lastOfTop && index != ownIndex) return@forEachIndexed
                StandingLine(place = index + 1, runner = runner, mode = mode, user = users[runner.userId], isOwn = index == ownIndex)
            }
        }
    }
}

@Composable
private fun StandingLine(place: Int, runner: RunnerStatus, mode: RunnerMode, user: UserIdentity?, isOwn: Boolean) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.alpha(if (runner.outAt == null) 1f else OUT_ALPHA),
    ) {
        val weight = if (isOwn) FontWeight.Black else null
        Text(text = "$place.", style = MaterialTheme.typography.labelMedium, fontWeight = weight, maxLines = 1, modifier = Modifier.width(STANDING_PLACE_WIDTH))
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
        if (mode == RunnerMode.LAST_RUNNER) {
            Icon(imageVector = Icons.Default.Favorite, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(12.dp))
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
    RoundButton(color = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(ITEM_BUTTON_SIZE).pressAtOnce(label, onClick)) {
        Icon(imageVector = RunnerItem.SLIME.icon, contentDescription = label, modifier = Modifier.size(36.dp))
    }
}

/** Lit up with an arrow while somebody can be hit, [side] is where they would fly. */
@Composable
private fun PushButton(side: PushSide?, isStrong: Boolean, readyAt: Long, serverNow: () -> Long, onClick: () -> Unit) {
    val pauseLeft by rememberShareOfTimeLeft(endsAt = readyAt, wholeMillis = PUSH_PAUSE_MS, serverNow = serverNow)
    val color = if (side == null) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primary
    val label = stringResource(Res.string.live_runner_push)
    RoundButton(color = color, modifier = Modifier.size(PUSH_BUTTON_SIZE).pressAtOnce(label, onClick)) {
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

@Composable
private fun RoundButton(color: Color, modifier: Modifier, content: @Composable () -> Unit) {
    Surface(shape = CircleShape, color = color.copy(alpha = HUD_ALPHA), contentColor = contentColorFor(color), modifier = modifier) {
        Box(contentAlignment = Alignment.Center) { content() }
    }
}

/** What works at the moment, each in a ring of the time left. */
@Composable
internal fun RunnerEffects(effects: List<RunnerEffect>, serverNow: () -> Long, modifier: Modifier = Modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = modifier) {
        effects.forEach { effect ->
            val shareLeft by rememberShareOfTimeLeft(endsAt = effect.endsAt, wholeMillis = EFFECT_RING_MILLIS, serverNow = serverNow)
            HudSurface(shape = CircleShape, modifier = Modifier.size(EFFECT_SIZE)) {
                Box(contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(progress = { shareLeft }, trackColor = Color.Transparent, modifier = Modifier.fillMaxSize())
                    Icon(imageVector = effect.item.icon, contentDescription = stringResource(effect.item.title), modifier = Modifier.size(24.dp))
                }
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
