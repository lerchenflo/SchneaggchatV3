package org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggo

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.KeyboardDoubleArrowLeft
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoCard
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoColor
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoKind
import schneaggchatv3mp.composeapp.generated.resources.live_schneaggo_all_draw
import schneaggchatv3mp.composeapp.generated.resources.live_schneaggo_hunt
import schneaggchatv3mp.composeapp.generated.resources.live_schneaggo_jump
import schneaggchatv3mp.composeapp.generated.resources.live_schneaggo_pass_on
import schneaggchatv3mp.composeapp.generated.resources.live_schneaggo_reverse
import schneaggchatv3mp.composeapp.generated.resources.live_schneaggo_skip
import schneaggchatv3mp.composeapp.generated.resources.live_schneaggo_wish
import schneaggchatv3mp.composeapp.generated.resources.Res

/** Width to height. */
internal const val SCHNEAGGO_CARD_RATIO = 0.64f

private const val CORNER_SHARE = 0.12f
private const val EDGE_SHARE = 0.03f
private const val PADDING_SHARE = 0.08f
private const val BIG_SIGN_SHARE = 0.56f
private const val SMALL_SIGN_SHARE = 0.26f
private const val CHIP_SHARE = 0.66f
private const val CHIP_SIGN_SHARE = 0.42f

/** 6 and 9 are the same upside down. */
private val UNDERLINED_NUMBERS = setOf(6, 9)

/** Drawn in code. The sign is also at the top left: in a full hand the next card covers the right side. [shade] from 0 to 1 takes the light off. */
@Composable
internal fun SchneaggoCardFace(card: SchneaggoCard, width: Dp, modifier: Modifier = Modifier, shade: Float = 0f) {
    val name = cardName(card)
    val look = card.look
    CardBase(width = width, colors = look.background.map { it.shaded(shade) }, edge = look.edge.shaded(shade), modifier = modifier.clearAndSetSemantics { contentDescription = name }) {
        if (card.kind == SchneaggoKind.DRAW_TWO && card.color != null) {
            DrawTwoSigns(card = card, color = card.color, width = width, shade = shade)
        } else {
            val ink = look.ink.shaded(shade)
            CardSign(card = card, size = width * SMALL_SIGN_SHARE, color = ink, modifier = Modifier.align(Alignment.TopStart).padding(width * PADDING_SHARE))
            CardSign(card = card, size = width * BIG_SIGN_SHARE, color = ink, modifier = Modifier.align(Alignment.Center))
        }
        if (card.color == null) FourColors(dotSize = width * 0.13f, shade = shade, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = width * PADDING_SHARE))
    }
}

/** More than one color in [background] runs from the top left to the bottom right. */
private class CardLook(val background: List<Color>, val edge: Color, val ink: Color)

private val SchneaggoCard.look: CardLook
    get() = when {
        kind.isSchneaggCard -> CardLook(background = goldCardColors, edge = onGoldCardColor, ink = onGoldCardColor)
        color == null -> CardLook(background = listOf(blackCardColor), edge = onBlackCardColor, ink = onBlackCardColor)
        kind == SchneaggoKind.DRAW_TWO -> CardLook(background = listOf(blackCardColor), edge = color.cardColor, ink = color.onCardColor)
        else -> CardLook(background = listOf(color.cardColor), edge = color.onCardColor, ink = color.onCardColor)
    }

/** The card is black, so both signs lie on its [color]. */
@Composable
private fun BoxScope.DrawTwoSigns(card: SchneaggoCard, color: SchneaggoColor, width: Dp, shade: Float) {
    val chip = Modifier.background(color.cardColor.shaded(shade), RoundedCornerShape(width * CORNER_SHARE))
    val ink = color.onCardColor.shaded(shade)
    CardSign(
        card = card,
        size = width * SMALL_SIGN_SHARE,
        color = ink,
        modifier = Modifier.align(Alignment.TopStart).padding(width * PADDING_SHARE).then(chip).padding(horizontal = width * 0.04f),
    )
    Box(contentAlignment = Alignment.Center, modifier = Modifier.align(Alignment.Center).size(width * CHIP_SHARE).then(chip)) {
        CardSign(card = card, size = width * CHIP_SIGN_SHARE, color = ink)
    }
}

/** A card from behind. */
@Composable
internal fun SchneaggoCardBack(width: Dp, modifier: Modifier = Modifier) {
    CardBase(width = width, colors = listOf(blackCardColor), edge = onBlackCardColor, modifier = modifier) {
        FourColors(dotSize = width * 0.16f, shade = 0f, modifier = Modifier.align(Alignment.Center))
    }
}

@Composable
private fun CardBase(width: Dp, colors: List<Color>, edge: Color, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val shape = RoundedCornerShape(width * CORNER_SHARE)
    Box(
        modifier = modifier
            .width(width)
            .aspectRatio(SCHNEAGGO_CARD_RATIO)
            .clip(shape)
            .background(if (colors.size > 1) Brush.linearGradient(colors) else SolidColor(colors.single()))
            .border(width * EDGE_SHARE, edge, shape),
        content = content,
    )
}

@Composable
private fun FourColors(dotSize: Dp, shade: Float, modifier: Modifier = Modifier) {
    Row(horizontalArrangement = Arrangement.spacedBy(dotSize * 0.25f), modifier = modifier) {
        SchneaggoColor.entries.forEach { Box(modifier = Modifier.size(dotSize).background(it.cardColor.shaded(shade), CircleShape)) }
    }
}

@Composable
private fun CardSign(card: SchneaggoCard, size: Dp, color: Color, modifier: Modifier = Modifier) {
    val icon = card.kind.icon
    if (icon != null) {
        Icon(imageVector = icon, contentDescription = null, tint = color, modifier = modifier.size(size))
        return
    }
    // The card doesn't grow with the font size of the device, so its text must not either
    val fontSize = with(LocalDensity.current) { size.toSp() }
    Text(
        text = card.label.orEmpty(),
        fontSize = fontSize,
        lineHeight = fontSize,
        fontWeight = FontWeight.Black,
        textDecoration = TextDecoration.Underline.takeIf { card.number in UNDERLINED_NUMBERS },
        color = color,
        maxLines = 1,
        softWrap = false,
        modifier = modifier,
    )
}

private fun Color.shaded(shade: Float): Color = lerp(this, Color.Black, shade)

/** Null for a card with a text. */
internal val SchneaggoKind.icon: ImageVector?
    get() = when (this) {
        SchneaggoKind.NUMBER, SchneaggoKind.DRAW_TWO, SchneaggoKind.DRAW_FOUR -> null
        SchneaggoKind.SKIP -> Icons.Default.Block
        SchneaggoKind.REVERSE -> Icons.Default.Autorenew
        SchneaggoKind.WISH -> Icons.Default.Palette
        SchneaggoKind.ALL_DRAW -> Icons.Default.Groups
        SchneaggoKind.PASS_ON -> Icons.Default.KeyboardDoubleArrowLeft
        SchneaggoKind.JUMP -> Icons.Default.MyLocation
        SchneaggoKind.HUNT -> Icons.Default.Search
    }

/** Null for a card with an icon. */
private val SchneaggoCard.label: String?
    get() = when (kind) {
        SchneaggoKind.NUMBER -> number?.toString()
        SchneaggoKind.DRAW_TWO -> "+2"
        SchneaggoKind.DRAW_FOUR -> "+4"
        else -> null
    }

private val SchneaggoKind.title: StringResource?
    get() = when (this) {
        SchneaggoKind.NUMBER, SchneaggoKind.DRAW_TWO, SchneaggoKind.DRAW_FOUR -> null
        SchneaggoKind.SKIP -> Res.string.live_schneaggo_skip
        SchneaggoKind.REVERSE -> Res.string.live_schneaggo_reverse
        SchneaggoKind.WISH -> Res.string.live_schneaggo_wish
        SchneaggoKind.ALL_DRAW -> Res.string.live_schneaggo_all_draw
        SchneaggoKind.PASS_ON -> Res.string.live_schneaggo_pass_on
        SchneaggoKind.JUMP -> Res.string.live_schneaggo_jump
        SchneaggoKind.HUNT -> Res.string.live_schneaggo_hunt
    }

/** For screen readers, like "Pink 7". */
@Composable
private fun cardName(card: SchneaggoCard): String =
    listOfNotNull(card.color?.let { stringResource(it.title) }, card.label ?: card.kind.title?.let { stringResource(it) }).joinToString(" ")

@OptIn(ExperimentalLayoutApi::class)
@Preview
@Composable
private fun SchneaggoCardsPreview() {
    SchneaggchatTheme {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            previewSchneaggoCards.forEach { SchneaggoCardFace(card = it, width = 68.dp) }
            SchneaggoCardFace(card = previewSchneaggoCards.first(), width = 68.dp, shade = 0.45f)
            SchneaggoCardBack(width = 68.dp)
        }
    }
}
