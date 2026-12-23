package org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggio

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoFeedEvent
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoFeedType
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoRound
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoTile
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.rememberSecondsUntil
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_io_feed_cut
import schneaggchatv3mp.composeapp.generated.resources.live_io_feed_saved
import schneaggchatv3mp.composeapp.generated.resources.live_io_feed_self
import schneaggchatv3mp.composeapp.generated.resources.live_io_feed_zone
import schneaggchatv3mp.composeapp.generated.resources.live_io_zone_warning
import schneaggchatv3mp.composeapp.generated.resources.live_round

private const val HUD_ALPHA = 0.85f
private const val MAX_SHOWN_STANDINGS = 4
private const val MAX_SHOWN_EVENTS = 3
private const val LOW_TIME_SECONDS = 10
private val EVENT_SHOWN_FOR = 4.seconds

@Composable
internal fun IoTimeLeft(round: IoRound, serverNow: () -> Long, modifier: Modifier = Modifier) {
    val seconds by rememberSecondsUntil(round.endsAt, serverNow)
    HudSurface(modifier = modifier) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
            if (round.roundsToWin > 1) Text(text = stringResource(Res.string.live_round, round.round), style = MaterialTheme.typography.labelMedium)
            Text(
                text = "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = if (seconds <= LOW_TIME_SECONDS) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

/** The best ones, and the own line also when it is further down. */
@Composable
internal fun IoStandings(
    standings: List<IoStanding>,
    colors: IoColors,
    names: Map<Int, String>,
    modifier: Modifier = Modifier,
) {
    val shown = standings.withIndex().filter { (index, standing) -> index < MAX_SHOWN_STANDINGS || standing.isOwn }
    HudSurface(modifier = modifier) {
        Column(modifier = Modifier.padding(8.dp).widthIn(max = 150.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            shown.forEach { (index, standing) ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(10.dp).background(colors.snail(standing.slots.first().slot), CircleShape))
                    Text(
                        text = "${index + 1}. " + standing.slots.mapNotNull { names[it.slot] }.joinToString(),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (standing.isOwn) FontWeight.Bold else null,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Text(text = standing.points.toString(), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/** What just happened, newest at the bottom; it goes away again after [EVENT_SHOWN_FOR]. */
@Composable
internal fun IoFeed(feed: List<IoFeedEvent>, names: Map<Int, String>, modifier: Modifier = Modifier) {
    var lastGoneId by remember { mutableLongStateOf(0L) }
    // A new match starts to count at 1 again
    val newestId = feed.lastOrNull()?.id ?: 0
    LaunchedEffect(newestId) {
        lastGoneId = minOf(lastGoneId, newestId)
        delay(EVENT_SHOWN_FOR)
        lastGoneId = newestId
    }
    val texts = feed.filter { it.id > lastGoneId }.mapNotNull { event -> feedText(event, names)?.let { event to it } }.takeLast(MAX_SHOWN_EVENTS)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        texts.forEach { (event, text) ->
            HudSurface {
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (event.type == IoFeedType.ZONE_WARNING) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
    }
}

/** Null for what everyone sees on the board anyway. */
@Composable
private fun feedText(event: IoFeedEvent, names: Map<Int, String>): String? {
    val name = event.slot?.let { names[it] }.orEmpty()
    return when (event.type) {
        IoFeedType.TRAIL_CUT -> stringResource(Res.string.live_io_feed_cut, event.by?.let { names[it] }.orEmpty(), name)
        IoFeedType.EXTRA_SAVED -> stringResource(Res.string.live_io_feed_saved, name)
        IoFeedType.SELF_CRASH -> stringResource(Res.string.live_io_feed_self, name)
        IoFeedType.ZONE_DEATH -> stringResource(Res.string.live_io_feed_zone, name)
        IoFeedType.ZONE_WARNING -> stringResource(Res.string.live_io_zone_warning)
        IoFeedType.ZONE_PHASE, IoFeedType.REGION_TAKEN, IoFeedType.TEAM_OUT, IoFeedType.NEW_HOME, IoFeedType.RESPAWN -> null
    }
}

/** The whole board: who owns what, where everyone is, and the zone. */
@Composable
internal fun IoMinimap(
    match: IoMatch,
    ground: IoGroundOutlines,
    land: Map<Int, List<IoOutline>>,
    colors: IoColors,
    ownSlot: Int?,
    serverNow: () -> Long,
    modifier: Modifier = Modifier,
) {
    val round = match.round ?: return
    val ownColor = MaterialTheme.colorScheme.onSurface
    Box(modifier = modifier.clip(CircleShape).background(colors.background.copy(alpha = HUD_ALPHA))) {
        MinimapLand(boardSize = round.map.size, ground = ground, land = land, colors = colors)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val tile = size.minDimension / round.map.size
            round.zoneRadiusAt(serverNow())?.let {
                drawCircle(colors.zone, (it * tile).toFloat(), style = Stroke(1.5.dp.toPx()))
            }
            round.nextZoneRadiusAt(serverNow())?.let { drawNextZone(Rect(center, (it * tile).toFloat()), colors.zone) }
            match.snails.forEach { snail ->
                val spot = Offset((snail.x * tile).toFloat(), (snail.y * tile).toFloat())
                if (snail.slot == ownSlot) drawCircle(ownColor, 5.dp.toPx(), spot)
                drawCircle(colors.snail(snail.slot), 3.5.dp.toPx(), spot)
            }
        }
    }
}

/** On its own, so it is only drawn again when land changes hands and not with every step of a snail. */
@Composable
private fun MinimapLand(boardSize: Int, ground: IoGroundOutlines, land: Map<Int, List<IoOutline>>, colors: IoColors) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        scale(size.minDimension / boardSize, pivot = Offset.Zero) {
            ground.island.forEach { drawPath(it.path, colors.groundTop) }
            ground.of(IoTile.WATER).forEach { drawPath(it.path, colors.water) }
            land.forEach { (slot, outlines) -> outlines.forEach { drawPath(it.path, colors.snail(slot)) } }
            ground.of(IoTile.MOUNTAIN).forEach { drawPath(it.path, colors.mountain) }
        }
    }
}

@Composable
internal fun HudSurface(modifier: Modifier = Modifier, shape: Shape = MaterialTheme.shapes.medium, content: @Composable () -> Unit) {
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = HUD_ALPHA),
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = modifier,
        content = content,
    )
}

@Preview
@Composable
private fun IoStandingsPreview() {
    val state = previewIoState()
    SchneaggchatTheme {
        IoStandings(state.standings, rememberIoColors(state.match?.round?.slots.orEmpty(), ownTeam = 0), names = previewIoNames)
    }
}

@Preview
@Composable
private fun IoFeedPreview() {
    SchneaggchatTheme { IoFeed(previewIoState().match?.feed.orEmpty(), names = previewIoNames) }
}

@Preview
@Composable
private fun IoMinimapPreview() {
    val match = previewIoState().match ?: return
    val map = match.round?.map ?: return
    SchneaggchatTheme {
        IoMinimap(
            match = match,
            ground = IoGroundOutlines(map),
            land = IoLandOutlines(map.size).of(match.land),
            colors = rememberIoColors(match.round.slots, ownTeam = 0),
            ownSlot = 0,
            serverNow = { 60_000L },
            modifier = Modifier.size(120.dp),
        )
    }
}
