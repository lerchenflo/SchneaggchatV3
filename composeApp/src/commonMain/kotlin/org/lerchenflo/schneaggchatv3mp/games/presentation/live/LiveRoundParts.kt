package org.lerchenflo.schneaggchatv3mp.games.presentation.live

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobby
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.NormalButton
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_get_ready
import schneaggchatv3mp.composeapp.generated.resources.live_guess_next_in
import schneaggchatv3mp.composeapp.generated.resources.live_guess_waiting_next
import schneaggchatv3mp.composeapp.generated.resources.live_points
import schneaggchatv3mp.composeapp.generated.resources.live_watching


// What the rounds of different live games have in common

/** Setting of the lobby with the time per move. */
private const val MOVE_SECONDS_SETTING = "moveSeconds"
private const val DEFAULT_MOVE_SECONDS = 30

internal val LiveLobby?.moveMillis: Long
    get() = (this?.settings?.get(MOVE_SECONDS_SETTING)?.toIntOrNull() ?: DEFAULT_MOVE_SECONDS) * 1000L

/** Whether the round that begins at [startsAt] is running. Known anew for every round, else the next one flashes up before its time. */
@Composable
internal fun rememberHasStarted(startsAt: Long, serverNow: () -> Long): State<Boolean> = key(startsAt) {
    produceState(initialValue = serverNow() >= startsAt) {
        while (!value) withFrameMillis { value = serverNow() >= startsAt }
    }
}

/** 1 at the start of a move, 0 when its time is up. */
@Composable
internal fun rememberShareOfTimeLeft(endsAt: Long, wholeMillis: Long, serverNow: () -> Long): State<Float> =
    produceState(initialValue = 1f, endsAt, wholeMillis) {
        while (true) {
            withFrameMillis { value = ((endsAt - serverNow()).toFloat() / wholeMillis).coerceIn(0f, 1f) }
        }
    }

/** Whose turn it is or how the round ended, and below it a [note] or other [details]. Keeps its height, so nothing below it jumps. */
@Composable
internal fun LiveStatusText(
    title: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurface,
    note: String? = null,
    noteColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    details: @Composable () -> Unit = {},
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier.fillMaxWidth().heightIn(min = STATUS_MIN_HEIGHT)) {
        Text(text = title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = color, textAlign = TextAlign.Center)
        if (note != null) Text(text = note, style = MaterialTheme.typography.bodyMedium, color = noteColor, textAlign = TextAlign.Center)
        details()
    }
}

/** What the player has to do now, in sight until it is done. Empty: nothing. */
@Composable
internal fun LiveTurnHint(text: String, modifier: Modifier = Modifier) {
    // Still readable while it fades out
    var shownText by remember { mutableStateOf(text) }
    LaunchedEffect(text) { if (text.isNotEmpty()) shownText = text }
    AnimatedVisibility(visible = text.isNotEmpty(), enter = fadeIn(), exit = fadeOut(), modifier = modifier) {
        Text(
            text = shownText,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
    }
}

/** One number over the game, such as the time left. */
@Composable
internal fun LiveStatusValue(icon: ImageVector, description: String, text: String, modifier: Modifier = Modifier, isWarning: Boolean = false) {
    val color = if (isWarning) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        Icon(imageVector = icon, contentDescription = description, tint = color, modifier = Modifier.size(20.dp))
        Text(text = text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color, maxLines = 1)
    }
}

/** Time left, how many players reached or still have something, and the own points; null for who watches. */
@Composable
internal fun LiveStatusBar(
    endsAt: Long,
    serverNow: () -> Long,
    startsAt: Long,
    playersIcon: ImageVector,
    playersDescription: String,
    playersText: String,
    ownPoints: Int?,
    modifier: Modifier = Modifier,
) {
    LiveTimer(
        endsAt = endsAt,
        serverNow = serverNow,
        startsAt = startsAt,
        modifier = modifier.widthIn(max = LIVE_CONTENT_MAX_WIDTH).padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        LiveStatusValue(icon = playersIcon, description = playersDescription, text = playersText)
        if (ownPoints != null) {
            Text(
                text = pluralStringResource(Res.plurals.live_points, ownPoints, ownPoints),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

/** What a player has reached on an own [board], small enough to be shown beside the others. */
internal data class LivePlayerBoard<T>(val userId: String, val detail: String, val board: T, val isOut: Boolean = false)

/** The boards of the others in one row above the own one. */
@Composable
internal fun <T> LiveBoardStrip(
    players: List<LivePlayerBoard<T>>,
    users: Map<String, UserIdentity>,
    modifier: Modifier = Modifier,
    board: @Composable (T) -> Unit,
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp), contentPadding = PaddingValues(horizontal = 16.dp), modifier = modifier) {
        items(players, key = { it.userId }) { player ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.animateItem().alpha(if (player.isOut) OUT_ALPHA else 1f),
            ) {
                LiveAvatar(user = users[player.userId], size = 28.dp)
                board(player.board)
            }
        }
    }
}

/** Every board with the name of its player, for who watches or is done. */
@Composable
internal fun <T> LiveBoardGrid(
    players: List<LivePlayerBoard<T>>,
    users: Map<String, UserIdentity>,
    modifier: Modifier = Modifier,
    board: @Composable (T) -> Unit,
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 140.dp),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        items(players, key = { it.userId }) { player ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.animateItem().alpha(if (player.isOut) OUT_ALPHA else 1f),
            ) {
                BoardOwner(user = users[player.userId], detail = player.detail)
                board(player.board)
            }
        }
    }
}

@Composable
private fun BoardOwner(user: UserIdentity?, detail: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        LiveAvatar(user = user, size = 28.dp)
        Column {
            Text(
                text = user?.name.text(),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(text = detail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Covers the screen until [startsAt], so everyone sees the round at the same time. */
@Composable
internal fun LiveRoundCountdown(
    startsAt: Long,
    serverNow: () -> Long,
    modifier: Modifier = Modifier,
    /** Below the seconds. */
    details: @Composable () -> Unit = {},
) {
    val seconds by rememberSecondsUntil(startsAt, serverNow)
    if (seconds <= 0) return
    Surface(color = MaterialTheme.colorScheme.background, modifier = modifier.fillMaxSize().pointerInput(Unit) { }) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        ) {
            LiveGetReady(seconds)
            details()
        }
    }
}

/** "Get ready" and the [seconds] that are left. */
@Composable
internal fun LiveGetReady(seconds: Int, modifier: Modifier = Modifier) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        Text(text = stringResource(Res.string.live_get_ready), style = MaterialTheme.typography.titleLarge)
        Text(
            text = seconds.toString(),
            style = MaterialTheme.typography.displayLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

/** Goes on before the break is over; after the tap, and for who watches, it only counts down. */
@Composable
internal fun LiveNextRoundButton(
    nextAt: Long,
    hasContinued: Boolean,
    serverNow: () -> Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    /** Both with the seconds left. */
    text: StringResource = Res.string.live_guess_next_in,
    waitingText: StringResource = Res.string.live_guess_waiting_next,
) {
    val seconds by rememberSecondsUntil(nextAt, serverNow)
    NormalButton(
        text = stringResource(if (hasContinued) waitingText else text, seconds),
        onClick = { if (!hasContinued) onClick() },
        primary = !hasContinued,
        modifier = modifier.fillMaxWidth(),
    )
}

/** Where the players have their controls. */
@Composable
internal fun LiveWatchingNote(modifier: Modifier = Modifier) {
    Text(
        text = stringResource(Res.string.live_watching),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = modifier.fillMaxWidth().padding(24.dp),
    )
}

/** Room for the title and one line below it. */
private val STATUS_MIN_HEIGHT = 52.dp

/** Players who are out stay visible, but step back. */
private const val OUT_ALPHA = 0.35f

/** Everybody of a match in one line, whoever is out faded. [badge] sits on the corner of the avatar. */
@Composable
internal fun LivePlayerStrip(
    userIds: List<String>,
    users: Map<String, UserIdentity>,
    isOut: (String) -> Boolean,
    modifier: Modifier = Modifier,
    /** Whose turn it is. */
    activeUserId: String? = null,
    badge: @Composable BoxScope.(String) -> Unit,
) {
    val listState = rememberLazyListState()
    LaunchedEffect(activeUserId) {
        val index = userIds.indexOf(activeUserId)
        if (index >= 0) listState.animateScrollToItem(index)
    }
    LazyRow(state = listState, horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 4.dp), modifier = modifier) {
        items(userIds, key = { it }) { userId ->
            val isActive = userId == activeUserId
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(52.dp)) {
                Box {
                    LiveAvatar(
                        user = users[userId],
                        size = 36.dp,
                        modifier = Modifier
                            .alpha(if (isOut(userId)) OUT_ALPHA else 1f)
                            .then(if (isActive) Modifier.border(3.dp, MaterialTheme.colorScheme.primary, CircleShape) else Modifier),
                    )
                    badge(userId)
                }
                Text(
                    text = users[userId]?.name.text(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isActive) FontWeight.Bold else null,
                    color = if (isActive) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** On an avatar of [LivePlayerStrip]: nobody has to wait for them any more. */
@Composable
internal fun BoxScope.LiveDoneBadge(description: String) {
    Icon(
        imageVector = Icons.Default.CheckCircle,
        contentDescription = description,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.align(Alignment.BottomEnd).offset(x = 4.dp, y = 2.dp).background(MaterialTheme.colorScheme.background, CircleShape).size(18.dp),
    )
}

/** Below this height a wide screen has no room for anything above and below the board. */
private val LOW_SCREEN_HEIGHT = 480.dp

/** A phone held sideways. */
internal val BoxWithConstraintsScope.isLowAndWide: Boolean get() = maxWidth > maxHeight && maxHeight < LOW_SCREEN_HEIGHT

/** The same for the whole window: stays as it is when the keyboard opens, else the text field would lose the keyboard it has just opened. */
@Composable
internal fun isWindowLowAndWide(): Boolean {
    val window = LocalWindowInfo.current.containerSize
    return window.width > window.height && window.height < with(LocalDensity.current) { LOW_SCREEN_HEIGHT.roundToPx() }
}

/**
 * [header], board and [controls] below each other. On a phone held sideways the board stands beside
 * the other two, nothing would be left of it otherwise.
 */
@Composable
internal fun LiveBoardLayout(
    header: @Composable ColumnScope.() -> Unit,
    controls: @Composable ColumnScope.() -> Unit,
    modifier: Modifier = Modifier,
    /** Of the column, when everything is below each other. */
    columnMaxWidth: Dp = LIVE_CONTENT_MAX_WIDTH,
    contentPadding: PaddingValues = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
    spacing: Dp = 12.dp,
    /** Of the width, when header and controls stand beside the board. */
    boardShare: Float = 0.5f,
    /** False when something is pulled from the [controls] onto the board: the edge of a scrolling column would cut it off. */
    isScrollable: Boolean = true,
    board: @Composable BoxScope.() -> Unit,
) {
    BoxWithConstraints(contentAlignment = Alignment.TopCenter, modifier = modifier.fillMaxSize().padding(contentPadding)) {
        if (isLowAndWide) {
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(boardShare).fillMaxHeight(), content = board)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(spacing),
                    modifier = Modifier.weight(1f - boardShare).then(if (isScrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier),
                ) {
                    header()
                    controls()
                }
            }
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(spacing),
                modifier = Modifier.widthIn(max = columnMaxWidth).fillMaxSize(),
            ) {
                header()
                Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).fillMaxWidth(), content = board)
                controls()
            }
        }
    }
}

@Preview
@Composable
private fun LiveStatusTextPreview() {
    SchneaggchatTheme { LiveStatusText(title = "Your turn", note = "Check!", noteColor = MaterialTheme.colorScheme.error) }
}

@Preview
@Composable
private fun LiveTurnHintPreview() {
    SchneaggchatTheme { LiveTurnHint(text = "Your turn") }
}

@Preview
@Composable
private fun LiveStatusValuePreview() {
    SchneaggchatTheme { LiveStatusValue(icon = Icons.Default.Timer, description = "", text = "9 s", isWarning = true) }
}

@Preview
@Composable
private fun LiveStatusBarPreview() {
    SchneaggchatTheme {
        LiveStatusBar(endsAt = 74_000, serverNow = { 0L }, startsAt = 0, playersIcon = Icons.Default.Groups, playersDescription = "", playersText = "3/4", ownPoints = 700)
    }
}

@Preview
@Composable
private fun LiveBoardGridPreview() {
    val players = previewUsers.keys.mapIndexed { index, userId -> LivePlayerBoard(userId, detail = "7", board = index, isOut = index == 1) }
    SchneaggchatTheme {
        Column {
            LiveBoardStrip(players = players, users = previewUsers) { Text("$it") }
            LiveBoardGrid(players = players, users = previewUsers) { Text("$it") }
        }
    }
}

@Preview
@Composable
private fun LiveRoundCountdownPreview() {
    SchneaggchatTheme { LiveRoundCountdown(startsAt = 3_000, serverNow = { 0L }) }
}

@Preview
@Composable
private fun LiveGetReadyPreview() {
    SchneaggchatTheme { LiveGetReady(seconds = 3) }
}

@Preview
@Composable
private fun LiveNextRoundButtonPreview() {
    SchneaggchatTheme { LiveNextRoundButton(nextAt = 6_000, hasContinued = false, serverNow = { 0L }, onClick = {}) }
}

@Preview
@Composable
private fun LiveWatchingNotePreview() {
    SchneaggchatTheme { LiveWatchingNote() }
}

@Preview(widthDp = 800, heightDp = 360)
@Composable
private fun LiveBoardLayoutSidewaysPreview() {
    SchneaggchatTheme {
        LiveBoardLayout(
            header = { Text(text = "Header", color = MaterialTheme.colorScheme.onSurface) },
            controls = { LiveWatchingNote() },
        ) {
            Box(modifier = Modifier.fillMaxHeight().aspectRatio(1f).background(MaterialTheme.colorScheme.surfaceContainer))
        }
    }
}
