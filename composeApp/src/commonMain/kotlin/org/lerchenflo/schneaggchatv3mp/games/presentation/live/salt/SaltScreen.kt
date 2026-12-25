package org.lerchenflo.schneaggchatv3mp.games.presentation.live.salt

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlin.math.PI
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameId
import org.lerchenflo.schneaggchatv3mp.games.domain.live.Maze
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SaltEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SaltFarm
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SaltMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SaltSabotage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.CenteredProgress
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LIVE_CONTENT_MAX_WIDTH
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveEndLine
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveGameTitle
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveMatchEnd
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveRoundCountdown
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveWatchingNote
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.isLowAndWide
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.rememberSecondsUntil
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggio.steerWithKeys
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggio.steerWithTouch
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.NormalButton
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_game_salt_title
import schneaggchatv3mp.composeapp.generated.resources.live_salt_act_bell
import schneaggchatv3mp.composeapp.generated.resources.live_salt_act_report
import schneaggchatv3mp.composeapp.generated.resources.live_salt_act_salt
import schneaggchatv3mp.composeapp.generated.resources.live_salt_act_salt_wait
import schneaggchatv3mp.composeapp.generated.resources.live_salt_act_task
import schneaggchatv3mp.composeapp.generated.resources.live_salt_dark
import schneaggchatv3mp.composeapp.generated.resources.live_salt_impostor
import schneaggchatv3mp.composeapp.generated.resources.live_salt_impostor_task
import schneaggchatv3mp.composeapp.generated.resources.live_salt_map
import schneaggchatv3mp.composeapp.generated.resources.live_salt_mirror
import schneaggchatv3mp.composeapp.generated.resources.live_salt_same
import schneaggchatv3mp.composeapp.generated.resources.live_salt_snail_task
import schneaggchatv3mp.composeapp.generated.resources.live_salt_tasks
import schneaggchatv3mp.composeapp.generated.resources.live_salt_you_are_out

private const val ANGLE_STEP = PI / 45

/** On a phone held sideways, so that the own snail stays in sight between the panels. */
private val SIDE_PANEL_WIDTH = 260.dp
private const val SABOTAGES_PER_ROW = 3
private const val SABOTAGES_PER_ROW_ASIDE = 2

/** [onBackClick] asks before it leaves a running match. */
@Composable
fun SaltRoot(onBackClick: () -> Unit, viewModel: SaltViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SaltScreen(state = state, serverNow = viewModel::serverNow, onAction = viewModel::onAction, onBackClick = onBackClick)
}

/** The farm with everybody in sight, the meetings in between, and who it was in the end. */
@Composable
internal fun SaltScreen(
    state: SaltState,
    serverNow: () -> Long,
    onAction: (SaltAction) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val match = state.match
    val map = match?.map
    val meeting = match?.meeting
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier.fillMaxSize()) {
        LiveGameTitle(title = stringResource(Res.string.live_game_salt_title), onBackClick = onBackClick)
        when {
            match?.end != null -> SaltEndView(state = state, end = match.end, onAction = onAction)
            match != null && meeting != null -> SaltMeetingView(state = state, match = match, meeting = meeting, serverNow = serverNow, onAction = onAction)
            match != null && map != null -> Box {
                Farm(state = state, match = match, map = map, serverNow = serverNow, onAction = onAction)
                LiveRoundCountdown(startsAt = match.startsAt, serverNow = serverNow) { Role(state = state, match = match) }
            }
            else -> CenteredProgress()
        }
    }
}

@Composable
private fun Farm(state: SaltState, match: SaltMatch, map: Maze, serverNow: () -> Long, onAction: (SaltAction) -> Unit) {
    var isMapOpen by remember { mutableStateOf(false) }
    val farm = remember(map) { SaltFarm(map) }
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isSideways = isLowAndWide
        SaltBoard(state = state, match = match, farm = farm, serverNow = serverNow, modifier = Modifier.walkable(isEnabled = state.ownPlayer != null && state.openTask == null && match.hiding == null, onAction = onAction))
        Todo(state = state, match = match, area = state.ownTile?.let(farm.areas::get), modifier = if (isSideways) Modifier.align(Alignment.TopStart).width(SIDE_PANEL_WIDTH) else Modifier.align(Alignment.TopCenter))
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = when {
                isSideways -> Modifier.align(Alignment.BottomEnd).width(SIDE_PANEL_WIDTH)
                else -> Modifier.align(Alignment.BottomCenter).widthIn(max = LIVE_CONTENT_MAX_WIDTH).fillMaxWidth()
            }.padding(16.dp),
        ) {
            when {
                state.ownPlayer == null -> LiveWatchingNote()
                match.hiding != null -> VentChoice(hiding = match.hiding, farm = farm, serverNow = serverNow, onChoose = { onAction(SaltAction.OnVentChosen(it)) })
                else -> Actions(state = state, match = match, hasSabotages = !isSideways, serverNow = serverNow, onAction = onAction, onMapClick = { isMapOpen = true })
            }
        }
        if (isSideways && state.isActiveImpostor && match.hiding == null) {
            ActionPanel(modifier = Modifier.align(Alignment.BottomStart).width(SIDE_PANEL_WIDTH).padding(16.dp)) {
                SabotageButtons(match = match, perRow = SABOTAGES_PER_ROW_ASIDE, serverNow = serverNow, onAction = onAction)
            }
        }
        if (isMapOpen) {
            Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).pointerInput(Unit) { detectTapGestures { isMapOpen = false } }) {
                SaltBoard(state = state, match = match, farm = farm, serverNow = serverNow, isWholeMap = true)
            }
        }
        state.openTask?.let { station ->
            SaltTaskPanel(
                station = station,
                onDone = { onAction(SaltAction.OnTaskDone) },
                onClose = { onAction(SaltAction.OnTaskClose) },
                isSideways = isSideways,
                modifier = Modifier.align(Alignment.Center).widthIn(max = LIVE_CONTENT_MAX_WIDTH).padding(if (isSideways) 8.dp else 16.dp),
            )
        }
    }
}

/** Walks as long as the finger or the key is down. */
@Composable
private fun Modifier.walkable(isEnabled: Boolean, onAction: (SaltAction) -> Unit): Modifier {
    if (!isEnabled) return this
    val onSteer = remember(onAction) { { angle: Double -> onAction(SaltAction.OnWalk(angle.inFineSteps())) } }
    val onRelease = remember(onAction) { { onAction(SaltAction.OnWalk(null)) } }
    return steerWithTouch(onSteer = onSteer, onRelease = onRelease).steerWithKeys(onSteer = onSteer, onRelease = onRelease)
}

/** A trembling finger is no new direction. */
private fun Double.inFineSteps(): Double = (this / ANGLE_STEP).roundToInt() * ANGLE_STEP

/** What all snails have done so far, what is left for the own one, and the [area] it is in. */
@Composable
private fun Todo(state: SaltState, match: SaltMatch, area: Int?, modifier: Modifier = Modifier) {
    Surface(color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.medium, shadowElevation = 4.dp, modifier = modifier.widthIn(max = LIVE_CONTENT_MAX_WIDTH).padding(horizontal = 16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth().padding(12.dp)) {
            LinearProgressIndicator(
                progress = { if (match.total == 0) 0f else match.done / match.total.toFloat() },
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth().height(8.dp),
            )
            if (match.isImpostor || state.isOut) {
                Text(
                    text = stringResource(if (state.isOut) Res.string.live_salt_you_are_out else Res.string.live_salt_impostor),
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Bold,
                )
            }
            if (match.tasks.isNotEmpty()) {
                val signs = match.tasks.joinToString("  ") { STATION_SIGNS[it.station - 1] + if (it.isDone) "✅" else "" }
                Text(text = stringResource(Res.string.live_salt_tasks, signs), color = MaterialTheme.colorScheme.onSurface)
            }
            area?.let {
                Text(text = stringResource(saltAreaTitle(it)), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun Actions(state: SaltState, match: SaltMatch, hasSabotages: Boolean, serverNow: () -> Long, onAction: (SaltAction) -> Unit, onMapClick: () -> Unit) {
    if (state.canReport) ActionButton(stringResource(Res.string.live_salt_act_report)) { onAction(SaltAction.OnReportClick) }
    if (state.canRingBell) ActionButton(stringResource(Res.string.live_salt_act_bell)) { onAction(SaltAction.OnBellClick) }
    state.taskHere?.let { station -> ActionButton(stringResource(Res.string.live_salt_act_task) + " " + STATION_SIGNS[station - 1]) { onAction(SaltAction.OnTaskClick) } }
    if (state.isActiveImpostor) ImpostorActions(state = state, match = match, hasSabotages = hasSabotages, serverNow = serverNow, onAction = onAction)
    NormalButton(text = stringResource(Res.string.live_salt_map), onClick = onMapClick, primary = false, modifier = Modifier.fillMaxWidth())
}

@Composable
private fun ActionButton(text: String, onClick: () -> Unit) {
    NormalButton(text = text, onClick = onClick, modifier = Modifier.fillMaxWidth())
}

@Composable
private fun ImpostorActions(state: SaltState, match: SaltMatch, hasSabotages: Boolean, serverNow: () -> Long, onAction: (SaltAction) -> Unit) {
    val saltSeconds by rememberSecondsUntil(match.saltAt, serverNow)
    val target = state.saltTarget
    ActionPanel {
        if (state.isOnVent && match.ventAt != null) VentButton(ventAt = match.ventAt, serverNow = serverNow) { onAction(SaltAction.OnVentClick) }
        NormalButton(
            text = when {
                saltSeconds > 0 -> stringResource(Res.string.live_salt_act_salt_wait, saltSeconds)
                else -> stringResource(Res.string.live_salt_act_salt, target?.let { state.userOf(it.id)?.name.text() } ?: "…")
            },
            onClick = { target?.let { onAction(SaltAction.OnSaltClick(it.id)) } },
            disabled = target == null || saltSeconds > 0,
            modifier = Modifier.fillMaxWidth(),
        )
        if (hasSabotages) SabotageButtons(match = match, perRow = SABOTAGES_PER_ROW, serverNow = serverNow, onAction = onAction)
    }
}

/** Blocked buttons are see-through and could not be read on the map without it. */
@Composable
private fun ActionPanel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface, modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(8.dp), content = content)
    }
}

@Composable
private fun SabotageButtons(match: SaltMatch, perRow: Int, serverNow: () -> Long, onAction: (SaltAction) -> Unit) {
    val seconds by rememberSecondsUntil(match.sabotageAt, serverNow)
    val texts = listOf(SaltSabotage.DARK to Res.string.live_salt_dark, SaltSabotage.MIRROR to Res.string.live_salt_mirror, SaltSabotage.SAME to Res.string.live_salt_same)
    texts.chunked(perRow).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { (kind, text) ->
                NormalButton(
                    text = stringResource(text),
                    onClick = { onAction(SaltAction.OnSabotageClick(kind)) },
                    disabled = seconds > 0,
                    primary = false,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun Role(state: SaltState, match: SaltMatch) {
    if (state.ownPlayer == null) return
    Text(
        text = stringResource(if (match.isImpostor) Res.string.live_salt_impostor_task else Res.string.live_salt_snail_task),
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = if (match.isImpostor) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onBackground,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(horizontal = 24.dp),
    )
}

@Composable
private fun SaltEndView(state: SaltState, end: SaltEnd, onAction: (SaltAction) -> Unit) {
    LiveMatchEnd(
        gameId = LiveGameId.SALT_LIVE,
        lines = end.standings.map { standing ->
            val user = state.users[standing.userId]
            LiveEndLine(
                place = standing.place,
                user = user,
                name = user?.name.text(),
                isOwn = standing.userId == state.ownUserId,
                score = if (standing.isImpostor) "🧂 ${standing.salted}" else "✅ ${standing.tasks}",
                detail = if (standing.isImpostor) stringResource(Res.string.live_salt_impostor) else null,
            )
        },
        winnerNames = end.winnerIds.map { state.users[it]?.name.text() },
        isOwnWin = state.ownUserId in end.winnerIds,
        lobby = state.lobby,
        ownUserId = state.ownUserId,
        users = state.users,
        onPlayAgainClick = { onAction(SaltAction.OnPlayAgainClick) },
        onBackToLobbyClick = { onAction(SaltAction.OnBackToLobbyClick) },
    )
}

@Preview
@Composable
private fun SaltSnailPreview() = SaltPreview(previewSaltState())

@Preview
@Composable
private fun SaltImpostorPreview() = SaltPreview(previewSaltState(isImpostor = true))

@Preview(widthDp = 880, heightDp = 400)
@Composable
private fun SaltImpostorSidewaysPreview() = SaltPreview(previewSaltState(isImpostor = true))

@Preview
@Composable
private fun SaltHidingPreview() {
    val state = previewSaltState(isImpostor = true)
    SaltPreview(state.copy(match = state.match?.copy(hiding = previewSaltHiding)))
}

@Preview
@Composable
private fun SaltEndPreview() {
    val state = previewSaltState()
    SaltPreview(state.copy(match = state.match?.copy(end = previewSaltEnd)))
}

@Composable
private fun SaltPreview(state: SaltState) {
    SchneaggchatTheme { SaltScreen(state = state, serverNow = { 1_000L }, onAction = {}, onBackClick = {}) }
}
