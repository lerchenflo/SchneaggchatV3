package org.lerchenflo.schneaggchatv3mp.games.presentation.live.drawguess

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.games.domain.drawing.DrawingKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.DrawGuessMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.DrawGuessNews
import org.lerchenflo.schneaggchatv3mp.games.domain.live.DrawGuessPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.DrawTurnEndReason
import org.lerchenflo.schneaggchatv3mp.games.domain.live.DrawTwist
import org.lerchenflo.schneaggchatv3mp.games.domain.live.DrawWordChoice
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LikedDrawing
import org.lerchenflo.schneaggchatv3mp.games.presentation.drawing.DrawingCanvas
import org.lerchenflo.schneaggchatv3mp.games.presentation.drawing.DrawingPad
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveDoneBadge
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LivePlayerLine
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LivePlayerStrip
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveTimer
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.NormalButton
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_draw_all_guessed
import schneaggchatv3mp.composeapp.generated.resources.live_draw_choose
import schneaggchatv3mp.composeapp.generated.resources.live_draw_choosing
import schneaggchatv3mp.composeapp.generated.resources.live_draw_close
import schneaggchatv3mp.composeapp.generated.resources.live_draw_drawer_left
import schneaggchatv3mp.composeapp.generated.resources.live_draw_has_guessed
import schneaggchatv3mp.composeapp.generated.resources.live_draw_like
import schneaggchatv3mp.composeapp.generated.resources.live_draw_most_liked
import schneaggchatv3mp.composeapp.generated.resources.live_draw_time_up
import schneaggchatv3mp.composeapp.generated.resources.live_draw_twist_fading
import schneaggchatv3mp.composeapp.generated.resources.live_draw_twist_fading_text
import schneaggchatv3mp.composeapp.generated.resources.live_draw_twist_mirror
import schneaggchatv3mp.composeapp.generated.resources.live_draw_twist_mirror_text
import schneaggchatv3mp.composeapp.generated.resources.live_draw_twist_one_color
import schneaggchatv3mp.composeapp.generated.resources.live_draw_twist_one_color_text
import schneaggchatv3mp.composeapp.generated.resources.live_draw_twist_one_line
import schneaggchatv3mp.composeapp.generated.resources.live_draw_twist_one_line_text
import schneaggchatv3mp.composeapp.generated.resources.live_draw_word_by

/** With the twist that lets drawings fade. */
private const val FADES_AFTER_MILLIS = 6_000L

private const val TWIST_SHOWN_MILLIS = 2_000L
private const val REPLAY_MILLIS = 6_000
private const val REPLAY_BREAK_MILLIS = 2_500L

/** Time, everybody, and the word as far as the own player knows it. */
@Composable
internal fun DrawGuessHeader(state: DrawGuessState, match: DrawGuessMatch, hasPlayers: Boolean, serverNow: () -> Long, onAction: (DrawGuessAction) -> Unit) {
    val endsAt = if (match.phase == DrawGuessPhase.REVEAL) match.result?.nextAt else match.endsAt
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (endsAt != null) LiveTimer(endsAt = endsAt, serverNow = serverNow, startsAt = match.startsAt.takeIf { match.phase == DrawGuessPhase.DRAW }, canWarn = state.canGuess || state.isDrawer && match.phase != DrawGuessPhase.REVEAL)
        if (hasPlayers) {
            LivePlayerStrip(userIds = state.playerIds, users = state.users, isOut = { false }, activeUserId = match.drawerId) { userId ->
                if (userId in match.guessedIds) LiveDoneBadge(description = stringResource(Res.string.live_draw_has_guessed))
            }
        }
        if (match.phase != DrawGuessPhase.CHOOSE) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                WordLine(match = match, modifier = Modifier.weight(1f))
                LikeButton(likes = match.likedIds.size, hasLiked = state.ownUserId in match.likedIds, onClick = { onAction(DrawGuessAction.OnLikeClick) }.takeIf { state.canLike })
            }
        }
    }
}

/** The word, or its letters as far as they are uncovered, and how it is to be drawn. */
@Composable
internal fun WordLine(match: DrawGuessMatch, modifier: Modifier = Modifier, hasLevel: Boolean = true) {
    Column(modifier = modifier) {
        Text(
            text = match.word ?: match.mask.spaced(),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = 26.sp),
            modifier = Modifier.fillMaxWidth(),
        )
        if (hasLevel) {
            val twist = match.twist.title?.let { stringResource(it) }
            Text(
                text = listOfNotNull("★".repeat(match.level), twist).joinToString("  ·  "),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** "_ _ A _": every hidden letter can be counted. */
private fun String.spaced(): String = map { if (it == ' ') "  " else it.toString() }.joinToString(" ")

@Composable
private fun LikeButton(likes: Int, hasLiked: Boolean, onClick: (() -> Unit)?) {
    Surface(
        onClick = onClick ?: {},
        enabled = onClick != null,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Icon(imageVector = if (hasLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder, contentDescription = stringResource(Res.string.live_draw_like))
            Text(text = likes.toString(), style = MaterialTheme.typography.titleMedium)
        }
    }
}

/** The sheet itself, and on top of it what has to be known right now. */
@Composable
internal fun DrawGuessPaper(state: DrawGuessState, match: DrawGuessMatch, serverNow: () -> Long, onAction: (DrawGuessAction) -> Unit, onPenHoldChange: (Boolean) -> Unit) {
    val fadesAfter = FADES_AFTER_MILLIS.takeIf { match.twist == DrawTwist.FADING && match.phase == DrawGuessPhase.DRAW }
    Box(contentAlignment = Alignment.Center) {
        if (state.canDraw) {
            DrawingPad(
                drawing = match.drawing,
                tool = state.tool.let { if (state.isOneLine) it.switchedTo(kind = DrawingKind.PEN) else it },
                onPiece = { onAction(DrawGuessAction.OnPieceDrawn(it)) },
                isMirrored = match.twist == DrawTwist.MIRROR,
                canBegin = state.canBeginElement,
                fadesAfterMillis = fadesAfter,
                onHoldChange = onPenHoldChange,
            )
        } else {
            DrawingCanvas(drawing = match.drawing, fadesAfterMillis = fadesAfter)
        }
        when (match.phase) {
            DrawGuessPhase.CHOOSE -> if (match.choices.isNotEmpty()) WordChoices(choices = match.choices, onAction = onAction) else SomebodyChooses(name = state.users[match.drawerId]?.name.text())
            DrawGuessPhase.DRAW -> TwistAnnouncement(match = match, serverNow = serverNow)
            DrawGuessPhase.REVEAL -> Unit
        }
    }
}

@Composable
private fun WordChoices(choices: List<DrawWordChoice>, onAction: (DrawGuessAction) -> Unit) {
    PaperPanel {
        Text(text = stringResource(Res.string.live_draw_choose), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        choices.forEachIndexed { index, choice ->
            NormalButton(text = "${choice.word}  ${"★".repeat(choice.level)}", onClick = { onAction(DrawGuessAction.OnWordClick(index)) }, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun SomebodyChooses(name: String) {
    PaperPanel {
        Icon(imageVector = Icons.Default.Brush, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(text = stringResource(Res.string.live_draw_choosing, name), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
    }
}

@Composable
private fun PaperPanel(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface, shadowElevation = 6.dp, modifier = modifier.padding(16.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(16.dp)) { content() }
    }
}

/** Jumps up big when the turn begins, and gets out of the way again. */
@Composable
private fun TwistAnnouncement(match: DrawGuessMatch, serverNow: () -> Long) {
    val title = match.twist.title ?: return
    val text = match.twist.text ?: return
    var isShown by remember(match.turn) { mutableStateOf(serverNow() < match.startsAt + TWIST_SHOWN_MILLIS) }
    val scale = remember(match.turn) { Animatable(0.3f) }
    LaunchedEffect(match.turn) {
        scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
        delay(match.startsAt + TWIST_SHOWN_MILLIS - serverNow())
        isShown = false
    }
    if (!isShown) return
    PaperPanel(
        modifier = Modifier.graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
        },
    ) {
        Text(text = stringResource(title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.Center)
        Text(text = stringResource(text), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
    }
}

private val DrawTwist.title: StringResource?
    get() = when (this) {
        DrawTwist.NONE -> null
        DrawTwist.ONE_COLOR -> Res.string.live_draw_twist_one_color
        DrawTwist.ONE_LINE -> Res.string.live_draw_twist_one_line
        DrawTwist.MIRROR -> Res.string.live_draw_twist_mirror
        DrawTwist.FADING -> Res.string.live_draw_twist_fading
    }

private val DrawTwist.text: StringResource?
    get() = when (this) {
        DrawTwist.NONE -> null
        DrawTwist.ONE_COLOR -> Res.string.live_draw_twist_one_color_text
        DrawTwist.ONE_LINE -> Res.string.live_draw_twist_one_line_text
        DrawTwist.MIRROR -> Res.string.live_draw_twist_mirror_text
        DrawTwist.FADING -> Res.string.live_draw_twist_fading_text
    }

/** The guesses while the turn runs, afterwards what it brought everybody. */
@Composable
internal fun TurnNews(state: DrawGuessState, match: DrawGuessMatch, modifier: Modifier = Modifier) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = modifier.fillMaxWidth()) {
        if (match.phase == DrawGuessPhase.REVEAL) {
            match.result?.let { item { Text(text = stringResource(it.reason.title), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface) } }
            itemsIndexed(match.scores.sortedByDescending { it.points }) { index, score ->
                val user = state.users[score.userId]
                LivePlayerLine(place = index + 1, user = user, name = user?.name.text(), isOwn = score.userId == state.ownUserId, detail = "+${score.gained}".takeIf { score.gained > 0 }) {
                    Text(text = score.points.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        } else {
            items(match.news.asReversed()) { NewsBubble(news = it, name = state.users[it.userId]?.name.text()) }
        }
    }
}

/** [TurnNews] while the keyboard takes the room. */
@Composable
internal fun NewsLine(state: DrawGuessState, match: DrawGuessMatch) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
        items(match.news.asReversed()) { NewsBubble(news = it, name = state.users[it.userId]?.name.text()) }
    }
}

private val DrawTurnEndReason.title: StringResource
    get() = when (this) {
        DrawTurnEndReason.ALL_GUESSED -> Res.string.live_draw_all_guessed
        DrawTurnEndReason.TIME -> Res.string.live_draw_time_up
        DrawTurnEndReason.DRAWER_LEFT -> Res.string.live_draw_drawer_left
    }

@Composable
private fun NewsBubble(news: DrawGuessNews, name: String) {
    val scheme = MaterialTheme.colorScheme
    val (background, content) = when (news) {
        is DrawGuessNews.WrongGuess -> scheme.surfaceVariant to scheme.onSurfaceVariant
        is DrawGuessNews.CloseGuess -> scheme.tertiaryContainer to scheme.onTertiaryContainer
        is DrawGuessNews.RightGuess -> scheme.primaryContainer to scheme.onPrimaryContainer
    }
    Surface(shape = MaterialTheme.shapes.medium, color = background, contentColor = content) {
        Text(
            text = when (news) {
                is DrawGuessNews.WrongGuess -> "$name: ${news.text}"
                is DrawGuessNews.CloseGuess -> stringResource(Res.string.live_draw_close, news.text)
                is DrawGuessNews.RightGuess -> "✅ $name +${news.points}"
            },
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold.takeIf { news !is DrawGuessNews.WrongGuess },
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

/** Draws it stroke by stroke, again and again. */
@Composable
internal fun MostLikedDrawing(liked: LikedDrawing, drawerName: String, modifier: Modifier = Modifier) {
    val pointCount = liked.drawing.pointCount
    val drawn = remember(liked) { Animatable(0f) }
    LaunchedEffect(liked) {
        while (true) {
            drawn.snapTo(0f)
            drawn.animateTo(1f, tween(REPLAY_MILLIS, easing = LinearEasing))
            delay(REPLAY_BREAK_MILLIS)
        }
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp), modifier = modifier.fillMaxWidth().padding(top = 16.dp)) {
        Text(text = stringResource(Res.string.live_draw_most_liked, liked.likes), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        DrawingCanvas(drawing = liked.drawing.afterPoints((pointCount * drawn.value).toInt()))
        Text(text = stringResource(Res.string.live_draw_word_by, liked.word, drawerName), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
    }
}
