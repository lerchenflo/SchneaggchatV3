package org.lerchenflo.schneaggchatv3mp.games.presentation.live.blackjack

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameId
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveAvatar
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveEndLine
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveMatchEnd
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.live_blackjack_chips
import schneaggchatv3mp.composeapp.generated.resources.live_blackjack_curve
import schneaggchatv3mp.composeapp.generated.resources.live_blackjack_end_detail
import schneaggchatv3mp.composeapp.generated.resources.Res

private val CURVE_HEIGHT = 180.dp
private val CURVE_AVATAR_SIZE = 20.dp
private val CURVE_INSET = 12.dp
private const val CURVE_MILLIS = 1_200

/** Two values at least make a line. */
private const val MIN_ROUNDS = 2

/** Who won, how many chips everybody is up or down, and how that went. */
@Composable
internal fun BlackjackEndView(state: BlackjackState, end: BlackjackEnd, onAction: (BlackjackAction) -> Unit) {
    val curves = chipCurves(state, end)
    val startChips = state.table?.startChips
    LiveMatchEnd(
        gameId = LiveGameId.BLACKJACK_LIVE,
        lines = end.standings.map { standing ->
            val user = state.users[standing.userId]
            LiveEndLine(
                place = standing.place,
                user = user,
                name = user?.name.text(),
                isOwn = standing.userId == state.ownUserId,
                // Without the table, right after a new connection, the start is not known
                score = if (startChips == null) standing.chips.toString() else signed(standing.chips - startChips),
                detail = stringResource(
                    Res.string.live_blackjack_end_detail,
                    pluralStringResource(Res.plurals.live_blackjack_chips, standing.chips, standing.chips),
                    standing.blackjacks,
                ),
            )
        },
        winnerNames = end.winnerIds.map { state.users[it]?.name.text() },
        isOwnWin = state.ownUserId in end.winnerIds,
        lobby = state.lobby,
        ownUserId = state.ownUserId,
        users = state.users,
        onPlayAgainClick = { onAction(BlackjackAction.OnPlayAgainClick) },
        onBackToLobbyClick = { onAction(BlackjackAction.OnBackToLobbyClick) },
        extra = if (curves.isEmpty()) null else { { ChipCurves(state = state, curves = curves) } },
    )
}

/** What everybody owes each other at the end, if they want to settle it. */
private fun signed(chips: Int): String = if (chips > 0) "+$chips" else chips.toString()

/** Somebody's chips after the finished rounds, by round. */
private class ChipCurve(val userId: String, val chipsByRound: Map<Int, Int>)

/** Empty when this device has seen too little of the match. */
@Composable
private fun chipCurves(state: BlackjackState, end: BlackjackEnd): List<ChipCurve> {
    val chipsByRound = state.match?.chipsByRound.orEmpty()
    return remember(chipsByRound, end) {
        if (chipsByRound.size < MIN_ROUNDS) return@remember emptyList()
        end.standings.map { standing ->
            ChipCurve(standing.userId, chipsByRound.mapNotNull { (round, chips) -> chips[standing.userId]?.let { round to it } }.toMap())
        }.filter { it.chipsByRound.size >= MIN_ROUNDS }
    }
}

/** Every line ends at the picture of its player, the own one is the thickest. */
@Composable
private fun ChipCurves(state: BlackjackState, curves: List<ChipCurve>) {
    val drawn = remember { Animatable(0f) }
    LaunchedEffect(Unit) { drawn.animateTo(1f, tween(CURVE_MILLIS)) }
    val colors = curveColors()
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val scale = remember(curves) { CurveScale(curves) }
    val ownUserId = state.ownUserId
    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
        Text(text = stringResource(Res.string.live_blackjack_curve), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
        Text(
            text = pluralStringResource(Res.plurals.live_blackjack_chips, scale.highest, scale.highest),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        BoxWithConstraints(modifier = Modifier.fillMaxWidth().height(CURVE_HEIGHT)) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val area = CurveArea(left = 0f, top = CURVE_INSET.toPx(), right = size.width - CURVE_AVATAR_SIZE.toPx() * 1.5f, bottom = size.height - CURVE_INSET.toPx())
                drawLine(gridColor, Offset(area.left, area.top), Offset(area.right, area.top), strokeWidth = 1.dp.toPx())
                drawLine(gridColor, Offset(area.left, area.bottom), Offset(area.right, area.bottom), strokeWidth = 1.dp.toPx())
                clipRect(right = area.right * drawn.value + CURVE_INSET.toPx()) {
                    // The own one last, on top of the others
                    curves.withIndex().sortedBy { (_, curve) -> curve.userId == ownUserId }.forEach { (index, curve) ->
                        val isOwn = curve.userId == ownUserId
                        drawCurve(curve, scale, area, color = if (isOwn) colors.own else colors.others[index % colors.others.size], width = if (isOwn) 4.dp.toPx() else 2.dp.toPx())
                    }
                }
            }
            val middles = pictureMiddles(curves, scale)
            curves.zip(middles).forEach { (curve, middle) ->
                LiveAvatar(
                    user = state.users[curve.userId],
                    size = CURVE_AVATAR_SIZE,
                    modifier = Modifier.offset(x = maxWidth - CURVE_AVATAR_SIZE, y = CURVE_INSET + (CURVE_HEIGHT - CURVE_INSET * 2) * middle - CURVE_AVATAR_SIZE / 2),
                )
            }
        }
    }
}

private class CurveColors(val own: Color, val others: List<Color>)

@Composable
private fun curveColors(): CurveColors {
    val scheme = MaterialTheme.colorScheme
    return CurveColors(own = scheme.primary, others = listOf(scheme.tertiary, scheme.secondary, scheme.error, scheme.onSurfaceVariant, scheme.outline))
}

private class CurveArea(val left: Float, val top: Float, val right: Float, val bottom: Float)

/** Where a round and a number of chips lie, from 0 to 1; 0 is the left and the upper edge. */
private class CurveScale(curves: List<ChipCurve>) {
    private val rounds = curves.flatMap { it.chipsByRound.keys }
    private val firstRound = rounds.min()
    private val lastRound = rounds.max()
    val highest: Int = curves.maxOf { it.chipsByRound.values.max() }.coerceAtLeast(1)

    fun across(round: Int): Float = (round - firstRound) / (lastRound - firstRound).coerceAtLeast(1).toFloat()
    fun down(chips: Int): Float = 1f - chips / highest.toFloat()
}

private fun DrawScope.drawCurve(curve: ChipCurve, scale: CurveScale, area: CurveArea, color: Color, width: Float) {
    val points = curve.chipsByRound.entries.sortedBy { it.key }.map { (round, chips) ->
        Offset(area.left + (area.right - area.left) * scale.across(round), area.top + (area.bottom - area.top) * scale.down(chips))
    }
    val line = Path().apply {
        moveTo(points.first().x, points.first().y)
        points.drop(1).forEach { lineTo(it.x, it.y) }
    }
    drawPath(line, color, style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawCircle(color, radius = width * 1.2f, center = points.last())
}

/** Beside the end of each line, but moved apart where several end at the same height. As shares of the height, in the order of [curves]. */
private fun pictureMiddles(curves: List<ChipCurve>, scale: CurveScale): List<Float> {
    val gap = (CURVE_AVATAR_SIZE / (CURVE_HEIGHT - CURVE_INSET * 2)).coerceAtMost(1f / curves.size)
    val fromTop = curves.indices.sortedBy { index -> scale.down(curves[index].lastChips) }
    val middles = FloatArray(curves.size)
    var free = 0f
    fromTop.forEach { index ->
        middles[index] = scale.down(curves[index].lastChips).coerceAtLeast(free)
        free = middles[index] + gap
    }
    // What was pushed below the lower edge goes back up
    var limit = 1f
    fromTop.asReversed().forEach { index ->
        middles[index] = middles[index].coerceAtMost(limit)
        limit = middles[index] - gap
    }
    return middles.toList()
}

private val ChipCurve.lastChips: Int get() = chipsByRound.maxBy { it.key }.value
