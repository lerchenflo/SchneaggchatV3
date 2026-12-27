package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.HudSurface
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud.ArcadeIcon
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud.ArcadeText
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud.HudColors
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.BackButton
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_racer_rank
import schneaggchatv3mp.composeapp.generated.resources.live_runner_metres

private val ROUTE_HEIGHT = 20.dp
private val HEALTH_HEIGHT = 14.dp

/** On a wide screen the road should not be covered from edge to edge. */
private val WIDEST_STATUS = 380.dp
private const val DONE_ALPHA = 0.4f

/** Side by side two cars change places all the time: only what lasts this long counts. */
private const val RANK_SETTLES_MILLIS = 600L
private const val RANK_CHANGE_STAYS_MILLIS = 1_100L
private const val RANK_CHANGE_FADES_MILLIS = 300
private const val RANK_CHANGE_JUMPS_MILLIS = 160

/** The way out, and in one block the own rank, where everybody is on the way and what the car can still take. */
@Composable
internal fun RacerTopBar(numbers: RacerNumbers, followedId: String?, onBackClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        HudSurface(shape = CircleShape) { BackButton(onBackClick = onBackClick, contentPadding = PaddingValues(0.dp)) }
        HudSurface(shape = MaterialTheme.shapes.large, modifier = Modifier.weight(1f, fill = false).widthIn(max = WIDEST_STATUS)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                ArcadeText(text = stringResource(Res.string.live_racer_rank, numbers.rank, numbers.drivers), style = MaterialTheme.typography.headlineLarge)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Route(dots = numbers.route, followedId = followedId, modifier = Modifier.weight(1f).height(ROUTE_HEIGHT))
                        Text(
                            text = stringResource(Res.string.live_runner_metres, numbers.metres),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                        )
                    }
                    CarHealthBar(health = numbers.health, modifier = Modifier.fillMaxWidth().height(HEALTH_HEIGHT))
                }
            }
        }
    }
}

/** A dot in the color of its car for everybody. */
@Composable
private fun Route(dots: List<RouteDot>, followedId: String?, modifier: Modifier = Modifier) {
    val line = MaterialTheme.colorScheme.outline
    val rim = MaterialTheme.colorScheme.onSurface
    Canvas(modifier = modifier) {
        val thickness = size.height * 0.16f
        drawLine(line, Offset(0f, center.y), Offset(size.width, center.y), strokeWidth = thickness, cap = StrokeCap.Round)
        drawLine(rim, Offset(size.width, size.height * 0.15f), Offset(size.width, size.height * 0.85f), strokeWidth = thickness, cap = StrokeCap.Round)
        dots.sortedBy { it.userId == followedId }.forEach { drawDot(it, isFollowed = it.userId == followedId, rim) }
    }
}

private fun DrawScope.drawDot(dot: RouteDot, isFollowed: Boolean, rim: Color) {
    val radius = size.height * if (isFollowed) 0.4f else 0.27f
    val place = Offset(size.width * dot.share, center.y)
    val alpha = if (dot.isOut) DONE_ALPHA else 1f
    drawCircle(rim, radius, place, alpha = alpha)
    drawCircle(dot.color, radius * 0.74f, place, alpha = alpha)
}

/** [number] tells two equal ones apart. */
@Immutable
internal data class RankChange(val number: Int, val rank: Int, val isBetter: Boolean)

/** The last time the car of [followedId] overtook somebody or was overtaken. Not while [isSorting], when all start at once. */
@Composable
internal fun rememberRankChange(rank: Int, followedId: String?, isSorting: () -> Boolean): RankChange? {
    var settledRank by remember(followedId) { mutableStateOf(rank) }
    var change by remember(followedId) { mutableStateOf<RankChange?>(null) }
    val currentIsSorting by rememberUpdatedState(isSorting)
    LaunchedEffect(followedId, rank) {
        delay(RANK_SETTLES_MILLIS)
        if (rank != settledRank && !currentIsSorting()) change = RankChange((change?.number ?: 0) + 1, rank, isBetter = rank < settledRank)
        settledRank = rank
    }
    return change
}

/** The new rank with an arrow, for a moment. */
@Composable
internal fun RankChangeText(change: RankChange, drivers: Int, modifier: Modifier = Modifier) = key(change.number) {
    val shown = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        shown.animateTo(1f, tween(RANK_CHANGE_JUMPS_MILLIS))
        delay(RANK_CHANGE_STAYS_MILLIS)
        shown.animateTo(0f, tween(RANK_CHANGE_FADES_MILLIS))
    }
    val color = if (change.isBetter) HudColors.healthGood else HudColors.life
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.graphicsLayer {
            alpha = shown.value
            scaleX = 0.6f + 0.4f * shown.value
            scaleY = scaleX
        },
    ) {
        ArcadeIcon(if (change.isBetter) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward, contentDescription = null, tint = color, size = 34.dp)
        ArcadeText(text = stringResource(Res.string.live_racer_rank, change.rank, drivers), style = MaterialTheme.typography.headlineMedium, color = color)
    }
}
