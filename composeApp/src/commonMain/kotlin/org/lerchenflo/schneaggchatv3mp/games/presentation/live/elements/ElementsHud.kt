package org.lerchenflo.schneaggchatv3mp.games.presentation.live.elements

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ElementsMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ElementsMode
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ElementsStage
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.ElementsSpot
import org.lerchenflo.schneaggchatv3mp.games.presentation.formatGameTime
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.HudSpectatorCount
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.HudSurface
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LocalLiveChat
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.OpenChatButton
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_elements_gems
import schneaggchatv3mp.composeapp.generated.resources.live_elements_in_time
import schneaggchatv3mp.composeapp.generated.resources.live_elements_pause
import schneaggchatv3mp.composeapp.generated.resources.live_elements_penalty
import schneaggchatv3mp.composeapp.generated.resources.live_team

private const val CLOCK_INTERVAL_MILLIS = 100L
private const val PENALTY_MILLIS = 1_600
private const val MISSING_ALPHA = 0.3f
private val GEM_SIZE = 18.dp
private val StoneShape = RoundedCornerShape(10.dp)

/** Pause to the left, the time in the middle, chat to the right. The gems and in a race both teams stand below it, in a wide picture beside it: there the level begins right below. */
@Composable
internal fun ElementsTopBar(match: ElementsMatch, stage: ElementsStage, isWide: Boolean, serverNow: () -> Long, onPauseClick: () -> Unit, modifier: Modifier = Modifier) {
    val isRace = match.mode == ElementsMode.RACE
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp), modifier = modifier.fillMaxWidth().padding(8.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                HudSurface(shape = CircleShape) {
                    IconButton(onClick = onPauseClick) { Icon(imageVector = Icons.Default.Pause, contentDescription = stringResource(Res.string.live_elements_pause)) }
                }
                if (isRace && isWide) RaceLine(match = match, stage = stage)
            }
            LevelTime(match = match, stage = stage, serverNow = serverNow)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                if (isWide) GemRow(gems = stage.level.gems, takenGems = match.takenGems.keys, modifier = Modifier.padding(start = 8.dp))
                Spacer(modifier = Modifier.weight(1f))
                HudSpectatorCount()
                LocalLiveChat.current?.let { chat -> HudSurface(shape = CircleShape) { OpenChatButton(chat) } }
            }
        }
        if (!isWide) GemRow(gems = stage.level.gems, takenGems = match.takenGems.keys)
        if (isRace && !isWide) RaceLine(match = match, stage = stage)
    }
}

/** In a frame of stone, with a star that goes out once the time for it is over. */
@Composable
private fun LevelTime(match: ElementsMatch, stage: ElementsStage, serverNow: () -> Long) {
    val seconds = levelMillis(match, stage, serverNow) / 1000
    val isInTime = stage.targetSeconds == 0 || seconds <= stage.targetSeconds
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(shape = StoneShape, color = ElementsColors.mortar, contentColor = ElementsColors.glass, border = BorderStroke(3.dp, ElementsColors.stoneEdge)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)) {
                Text(text = formatGameTime(seconds * 1000), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = stringResource(Res.string.live_elements_in_time, stage.targetSeconds).takeIf { isInTime },
                    tint = if (isInTime) ElementsColors.torch else ElementsColors.iron,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        PenaltyNote(penaltyMillis = match.penaltyMillis, epoch = stage.epoch)
    }
}

/** Stands still before the start and after the end. */
@Composable
private fun levelMillis(match: ElementsMatch, stage: ElementsStage, serverNow: () -> Long): Long {
    val now by produceState(initialValue = serverNow(), stage.epoch) {
        while (true) {
            value = serverNow()
            delay(CLOCK_INTERVAL_MILLIS)
        }
    }
    return match.stageEnd?.millis ?: ((now - stage.startsAt).coerceAtLeast(0) + match.penaltyMillis)
}

/** What a death has just added, falls away from the time. It takes no room, so nothing below it moves. */
@Composable
private fun PenaltyNote(penaltyMillis: Long, epoch: Int) {
    var shownMillis by remember(epoch) { mutableStateOf(penaltyMillis) }
    var addedSeconds by remember(epoch) { mutableStateOf(0L) }
    val way = remember(epoch) { Animatable(1f) }
    LaunchedEffect(epoch, penaltyMillis) {
        if (penaltyMillis <= shownMillis) return@LaunchedEffect
        addedSeconds = (penaltyMillis - shownMillis) / 1000
        shownMillis = penaltyMillis
        way.snapTo(0f)
        way.animateTo(1f, tween(PENALTY_MILLIS))
    }
    if (addedSeconds == 0L || way.value >= 1f) return
    HudSurface(
        modifier = Modifier.withoutHeight().graphicsLayer {
            alpha = 1f - way.value * way.value
            translationY = way.value * 18.dp.toPx()
        },
    ) {
        Text(
            text = stringResource(Res.string.live_elements_penalty, addedSeconds),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
        )
    }
}

private fun Modifier.withoutHeight(): Modifier = layout { measurable, constraints ->
    val note = measurable.measure(constraints)
    layout(note.width, height = 0) { note.place(0, 0) }
}

@Composable
private fun GemRow(gems: List<ElementsSpot>, takenGems: Set<Int>, modifier: Modifier = Modifier) {
    if (gems.isEmpty()) return
    val description = stringResource(Res.string.live_elements_gems, takenGems.size, gems.size)
    val painter = remember { ElementsGemPainter() }
    Surface(shape = CircleShape, color = ElementsColors.shadow.copy(alpha = 0.55f), modifier = modifier.semantics { contentDescription = description }) {
        Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)) {
            // One color beside the other, whoever still misses one sees it
            gems.withIndex().sortedBy { (_, gem) -> gem.element?.ordinal ?: Int.MAX_VALUE }.forEach { (index, gem) ->
                Canvas(modifier = Modifier.size(GEM_SIZE).graphicsLayer { alpha = if (index in takenGems) 1f else MISSING_ALPHA }) {
                    scale(size.width, pivot = Offset.Zero) { painter.draw(this, gem.element, center = Offset(0.5f, 0.5f), seconds = 0f) }
                }
            }
        }
    }
}

/** How far both teams are, the own one in bold. */
@Composable
private fun RaceLine(match: ElementsMatch, stage: ElementsStage) {
    HudSurface {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
            stage.players.map { it.team }.distinct().sorted().forEach { team ->
                val isOwn = team == stage.team
                val finished = match.progress.find { it.team == team }?.number ?: 0
                Text(
                    text = "${stringResource(Res.string.live_team, team + 1)}: $finished/${stage.count}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (isOwn) FontWeight.Black else FontWeight.Normal,
                    color = if (isOwn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Preview(widthDp = 360)
@Composable
private fun ElementsTopBarPreview() {
    val match = previewElementsMatch(ElementsMode.RACE)
    SchneaggchatTheme { match.stage?.let { ElementsTopBar(match = match, stage = it, isWide = false, serverNow = { 43_000L }, onPauseClick = {}) } }
}
