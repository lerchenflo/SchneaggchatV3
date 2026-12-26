package org.lerchenflo.schneaggchatv3mp.games.presentation.live.blackjack

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.em
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackCard
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackRank
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackSuit
import schneaggchatv3mp.composeapp.generated.resources.live_blackjack_hidden_card
import schneaggchatv3mp.composeapp.generated.resources.Res

/** Width to height. */
internal const val BLACKJACK_CARD_RATIO = 0.7f

private const val CORNER_SHARE = 0.1f
private const val RANK_SHARE = 0.36f
private const val SMALL_SUIT_SHARE = 0.24f
private const val PIP_SHARE = 0.2f

/** Below this width there is only room for the rank and the suit, as large as they go. */
private val TINY_CARD_WIDTH = 40.dp
private const val TINY_RANK_SHARE = 0.56f
private const val TINY_SUIT_SHARE = 0.42f

/** In a fan the next card covers the right half, so the rank and the suit stand at the top left. */
@Composable
internal fun BlackjackCardFace(card: BlackjackCard, width: Dp, modifier: Modifier = Modifier) {
    val name = "${stringResource(card.suit.title)} ${card.rank.sign}"
    CardPaper(width = width, color = cardPaperColor, edge = cardEdgeColor, modifier = modifier.clearAndSetSemantics { contentDescription = name }) {
        if (width < TINY_CARD_WIDTH) {
            CardCorner(card = card, rankSize = width * TINY_RANK_SHARE, suitSize = width * TINY_SUIT_SHARE)
        } else {
            Canvas(modifier = Modifier.matchParentSize()) { drawMiddle(card) }
            CardCorner(card = card, rankSize = width * RANK_SHARE, suitSize = width * SMALL_SUIT_SHARE)
        }
    }
}

/** A card from behind, with the snail. */
@Composable
internal fun BlackjackCardBack(width: Dp, modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme.primary
    val onColor = MaterialTheme.colorScheme.onPrimary
    val name = stringResource(Res.string.live_blackjack_hidden_card)
    CardPaper(width = width, color = cardPaperColor, edge = cardEdgeColor, modifier = modifier.clearAndSetSemantics { contentDescription = name }) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val margin = size.width * 0.07f
            val field = Size(size.width - margin * 2, size.height - margin * 2)
            val corner = CornerRadius(size.width * 0.06f)
            drawRoundRect(color, Offset(margin, margin), field, corner)
            val frame = margin * 1.8f
            drawRoundRect(onColor, Offset(frame, frame), Size(size.width - frame * 2, size.height - frame * 2), corner, style = Stroke(size.width * 0.025f))
            val unit = size.width * 0.5f
            drawCardSnail(middle = center, unit = unit, color = onColor, shell = color)
            drawShellSpiral(middle = center, unit = unit, color = onColor)
        }
    }
}

@Composable
private fun CardPaper(width: Dp, color: Color, edge: Color, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val shape = RoundedCornerShape(width * CORNER_SHARE)
    Box(modifier = modifier.width(width).aspectRatio(BLACKJACK_CARD_RATIO).clip(shape).background(color).border(1.dp, edge, shape), content = content)
}

@Composable
private fun BoxScope.CardCorner(card: BlackjackCard, rankSize: Dp, suitSize: Dp) {
    // The card doesn't grow with the font size of the device, so its text must not either
    val fontSize = with(LocalDensity.current) { rankSize.toSp() }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.align(Alignment.TopStart).padding(start = rankSize * 0.12f, top = rankSize * 0.08f),
    ) {
        Text(
            text = card.rank.sign,
            color = card.suit.ink,
            fontSize = fontSize,
            lineHeight = fontSize,
            fontWeight = FontWeight.Black,
            // Else the only rank with two signs would be wider than what a fan leaves free
            letterSpacing = if (card.rank == BlackjackRank.TEN) (-0.12f).em else 0.em,
            maxLines = 1,
            softWrap = false,
        )
        Canvas(modifier = Modifier.size(suitSize)) { drawSuit(card.suit, center, size.height) }
    }
}

private fun DrawScope.drawMiddle(card: BlackjackCard) = when (card.rank) {
    BlackjackRank.ACE -> drawSuit(card.suit, Offset(size.width * 0.58f, size.height * 0.6f), size.width * 0.56f)
    BlackjackRank.JACK, BlackjackRank.QUEEN, BlackjackRank.KING -> drawPicture(card)
    else -> card.rank.pips.forEach { (x, y) ->
        drawSuit(card.suit, Offset(size.width * x, size.height * y), size.width * PIP_SHARE, isUpsideDown = y > PIP_MIDDLE)
    }
}

// The pips stand right of the corner: a real card would have them in its middle, but there the rank is small

private const val PIP_LEFT = 0.46f
private const val PIP_CENTER = 0.65f
private const val PIP_RIGHT = 0.84f
private const val PIP_MIDDLE = 0.5f

private fun column(x: Float, vararg heights: Float): List<Pair<Float, Float>> = heights.map { x to it }

private fun bothSides(vararg heights: Float): List<Pair<Float, Float>> = column(PIP_LEFT, *heights) + column(PIP_RIGHT, *heights)

/** Shares of the card's width and height, as on real cards. */
private val BlackjackRank.pips: List<Pair<Float, Float>>
    get() = when (this) {
        BlackjackRank.TWO -> column(PIP_CENTER, 0.16f, 0.84f)
        BlackjackRank.THREE -> column(PIP_CENTER, 0.16f, 0.5f, 0.84f)
        BlackjackRank.FOUR -> bothSides(0.16f, 0.84f)
        BlackjackRank.FIVE -> bothSides(0.16f, 0.84f) + column(PIP_CENTER, 0.5f)
        BlackjackRank.SIX -> bothSides(0.16f, 0.5f, 0.84f)
        BlackjackRank.SEVEN -> bothSides(0.16f, 0.5f, 0.84f) + column(PIP_CENTER, 0.33f)
        BlackjackRank.EIGHT -> bothSides(0.16f, 0.5f, 0.84f) + column(PIP_CENTER, 0.33f, 0.67f)
        BlackjackRank.NINE -> bothSides(0.14f, 0.38f, 0.62f, 0.86f) + column(PIP_CENTER, 0.5f)
        BlackjackRank.TEN -> bothSides(0.14f, 0.38f, 0.62f, 0.86f) + column(PIP_CENTER, 0.26f, 0.74f)
        BlackjackRank.JACK, BlackjackRank.QUEEN, BlackjackRank.KING, BlackjackRank.ACE -> emptyList()
    }

/** The court of this deck are snails, their hats tell who they are. */
private fun DrawScope.drawPicture(card: BlackjackCard) {
    val ink = card.suit.ink
    val unit = size.width * 0.5f
    val middle = Offset(size.width * 0.58f, size.height * 0.68f)
    val field = Offset(size.width * 0.24f, size.height * 0.36f)
    drawRoundRect(lerp(cardPaperColor, ink, 0.1f), field, Size(size.width * 0.69f, size.height * 0.57f), CornerRadius(size.width * 0.06f))
    val head = drawCardSnail(middle = middle, unit = unit, color = ink, shell = cardPaperColor)
    drawSuit(card.suit, shellCenter(middle, unit), unit * 0.4f)
    drawHat(card.rank, head, unit, ink)
}

private fun shellCenter(middle: Offset, unit: Float) = middle + Offset(-unit * 0.12f, -unit * 0.06f)

/** Foot, neck, feelers and a round [shell] in its own color. Returns where the head is. [unit] is about its height. */
private fun DrawScope.drawCardSnail(middle: Offset, unit: Float, color: Color, shell: Color): Offset {
    val footY = middle.y + unit * 0.4f
    val stroke = unit * 0.16f
    val neck = Offset(middle.x + unit * 0.46f, footY)
    val head = Offset(middle.x + unit * 0.56f, middle.y - unit * 0.1f)
    drawLine(color, Offset(middle.x - unit * 0.6f, footY), neck, strokeWidth = stroke, cap = StrokeCap.Round)
    drawLine(color, neck, head, strokeWidth = stroke, cap = StrokeCap.Round)
    listOf(-0.08f, 0.1f).forEach { side ->
        val tip = head + Offset(unit * side, -unit * 0.22f)
        drawLine(color, head, tip, strokeWidth = unit * 0.05f, cap = StrokeCap.Round)
        drawCircle(color, unit * 0.045f, tip)
    }
    val shellMiddle = shellCenter(middle, unit)
    val radius = unit * 0.4f
    drawCircle(color, radius, shellMiddle)
    drawCircle(shell, radius * 0.8f, shellMiddle)
    return head
}

private fun DrawScope.drawShellSpiral(middle: Offset, unit: Float, color: Color) {
    val radius = unit * 0.18f
    drawArc(
        color = color,
        startAngle = 20f,
        sweepAngle = 290f,
        useCenter = false,
        topLeft = shellCenter(middle, unit) - Offset(radius, radius),
        size = Size(radius * 2, radius * 2),
        style = Stroke(unit * 0.07f, cap = StrokeCap.Round),
    )
}

/** A crown with three spikes, one with pearls, or a cap with a feather. */
private fun DrawScope.drawHat(rank: BlackjackRank, head: Offset, unit: Float, color: Color) {
    val foot = head - Offset(0f, unit * 0.26f)
    val half = unit * 0.2f
    val height = unit * 0.24f
    if (rank == BlackjackRank.JACK) {
        drawLine(color, foot - Offset(half, 0f), foot + Offset(half, 0f), strokeWidth = unit * 0.12f, cap = StrokeCap.Round)
        drawLine(color, foot + Offset(half * 0.6f, 0f), foot + Offset(-half * 0.6f, -height * 1.3f), strokeWidth = unit * 0.06f, cap = StrokeCap.Round)
        return
    }
    val spikes = listOf(-1f, 0f, 1f).map { foot + Offset(half * it, -height) }
    val crown = Path().apply {
        moveTo(foot.x - half, foot.y)
        lineTo(spikes[0].x, spikes[0].y)
        lineTo(foot.x - half * 0.45f, foot.y - height * 0.45f)
        lineTo(spikes[1].x, spikes[1].y)
        lineTo(foot.x + half * 0.45f, foot.y - height * 0.45f)
        lineTo(spikes[2].x, spikes[2].y)
        lineTo(foot.x + half, foot.y)
        close()
    }
    drawPath(crown, color)
    if (rank == BlackjackRank.QUEEN) spikes.forEach { drawCircle(color, unit * 0.06f, it) }
}

@Preview
@Composable
private fun BlackjackCardsPreview() {
    SchneaggchatTheme {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            BlackjackRank.entries.forEach { rank ->
                BlackjackCardFace(card = BlackjackCard(id = 0, suit = BlackjackSuit.entries[rank.ordinal % 4], rank = rank), width = 72.dp)
            }
            BlackjackCardBack(width = 72.dp)
        }
    }
}

@Preview
@Composable
private fun BlackjackSmallCardsPreview() {
    SchneaggchatTheme {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf(24.dp, 40.dp).forEach { width ->
                BlackjackSuit.entries.forEach { BlackjackCardFace(card = BlackjackCard(id = 0, suit = it, rank = BlackjackRank.TEN), width = width) }
                BlackjackCardFace(card = BlackjackCard(id = 0, suit = BlackjackSuit.HEARTS, rank = BlackjackRank.QUEEN), width = width)
                BlackjackCardBack(width = width)
            }
        }
    }
}
