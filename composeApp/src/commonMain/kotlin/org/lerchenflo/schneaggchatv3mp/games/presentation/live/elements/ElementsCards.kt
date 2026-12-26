package org.lerchenflo.schneaggchatv3mp.games.presentation.live.elements

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ElementsMode
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ElementsStage
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ElementsStageEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.ElementsElement
import org.lerchenflo.schneaggchatv3mp.games.presentation.formatGameTime
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.HudSurface
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.rememberSecondsUntil
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.NormalButton
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_elements_again
import schneaggchatv3mp.composeapp.generated.resources.live_elements_continue
import schneaggchatv3mp.composeapp.generated.resources.live_elements_earth
import schneaggchatv3mp.composeapp.generated.resources.live_elements_everybody
import schneaggchatv3mp.composeapp.generated.resources.live_elements_everybody_race
import schneaggchatv3mp.composeapp.generated.resources.live_elements_skip
import schneaggchatv3mp.composeapp.generated.resources.live_elements_fire
import schneaggchatv3mp.composeapp.generated.resources.live_elements_gems
import schneaggchatv3mp.composeapp.generated.resources.live_elements_give_up
import schneaggchatv3mp.composeapp.generated.resources.live_elements_how_to
import schneaggchatv3mp.composeapp.generated.resources.live_elements_how_to_keys
import schneaggchatv3mp.composeapp.generated.resources.live_elements_level
import schneaggchatv3mp.composeapp.generated.resources.live_elements_lightning
import schneaggchatv3mp.composeapp.generated.resources.live_elements_next_level
import schneaggchatv3mp.composeapp.generated.resources.live_elements_pause
import schneaggchatv3mp.composeapp.generated.resources.live_elements_stars
import schneaggchatv3mp.composeapp.generated.resources.live_elements_take_back
import schneaggchatv3mp.composeapp.generated.resources.live_elements_time
import schneaggchatv3mp.composeapp.generated.resources.live_elements_wanted_by
import schneaggchatv3mp.composeapp.generated.resources.live_elements_water
import schneaggchatv3mp.composeapp.generated.resources.live_elements_you_are
import schneaggchatv3mp.composeapp.generated.resources.live_leave

private val CARD_MAX_WIDTH = 380.dp
private const val STARS_PER_LEVEL = 3
private const val STAR_EVERY_MILLIS = 280L
private const val STAR_FALLS_FROM = 2.6f
private val END_STAR_SIZE = 56.dp

internal val ElementsElement.title: StringResource
    get() = when (this) {
        ElementsElement.FIRE -> Res.string.live_elements_fire
        ElementsElement.WATER -> Res.string.live_elements_water
        ElementsElement.EARTH -> Res.string.live_elements_earth
        ElementsElement.LIGHTNING -> Res.string.live_elements_lightning
    }

/** Before a new level: which one it is and who one is in it. The first one also explains the controls. */
@Composable
internal fun LevelIntro(stage: ElementsStage, ownElement: ElementsElement?, seconds: Int, hasKeyboard: Boolean, modifier: Modifier = Modifier) {
    HudSurface(shape = MaterialTheme.shapes.extraLarge, modifier = modifier.widthIn(max = CARD_MAX_WIDTH)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp)) {
            Text(text = stringResource(Res.string.live_elements_level, stage.number, stage.count), style = MaterialTheme.typography.labelLarge)
            Text(text = stage.name.localized(), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
            if (ownElement != null) {
                Text(
                    text = stringResource(Res.string.live_elements_you_are, stringResource(ownElement.title)),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                if (stage.number == 1) {
                    Text(
                        text = stringResource(if (hasKeyboard) Res.string.live_elements_how_to_keys else Res.string.live_elements_how_to),
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            Text(text = seconds.toString(), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
        }
    }
}

/** Over the finished level until the next one comes by itself. */
@Composable
internal fun LevelEndCard(stage: ElementsStage, end: ElementsStageEnd, serverNow: () -> Long, modifier: Modifier = Modifier) {
    HudSurface(shape = MaterialTheme.shapes.extraLarge, modifier = modifier.widthIn(max = CARD_MAX_WIDTH)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(horizontal = 28.dp, vertical = 16.dp)) {
            Text(text = stage.name.localized(), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
            LevelStars(stars = end.stars, size = END_STAR_SIZE, isFalling = true)
            Text(text = stringResource(Res.string.live_elements_time, formatGameTime(end.millis), formatGameTime(stage.targetSeconds * 1000L)), style = MaterialTheme.typography.bodyLarge)
            Text(text = stringResource(Res.string.live_elements_gems, end.gems, stage.level.gems.size), style = MaterialTheme.typography.bodyLarge)
            if (end.nextAt != null) {
                val seconds by rememberSecondsUntil(end.nextAt, serverNow)
                Text(text = stringResource(Res.string.live_elements_next_level, seconds), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

/** [isFalling]: one after the other falls into its place. */
@Composable
internal fun LevelStars(stars: Int, size: Dp, modifier: Modifier = Modifier, isFalling: Boolean = false) {
    val description = stringResource(Res.string.live_elements_stars, stars, STARS_PER_LEVEL)
    Row(modifier = modifier.semantics(mergeDescendants = true) { contentDescription = description }) {
        repeat(STARS_PER_LEVEL) { index -> LevelStar(isReached = index < stars, fallsAfterMillis = if (isFalling) STAR_EVERY_MILLIS * (index + 1) else null, size = size) }
    }
}

@Composable
private fun LevelStar(isReached: Boolean, fallsAfterMillis: Long?, size: Dp) {
    val wait = fallsAfterMillis?.takeIf { isReached }
    val scale = remember { Animatable(if (wait != null) 0f else 1f) }
    LaunchedEffect(Unit) {
        delay(wait ?: return@LaunchedEffect)
        scale.snapTo(STAR_FALLS_FROM)
        scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow))
    }
    Icon(
        imageVector = if (isReached) Icons.Default.Star else Icons.Default.StarBorder,
        contentDescription = null,
        tint = if (isReached) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(size).graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
        },
    )
}

/** The level goes on behind it. Starting again and giving up wait until the whole team wants it. */
@Composable
internal fun ElementsPauseMenu(state: ElementsState, onAction: (ElementsAction) -> Unit, onLeaveClick: () -> Unit, onDismiss: () -> Unit) {
    val match = state.match ?: return
    val isSkipLate = state.isTeamIncomplete && match.mode == ElementsMode.RACE
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surface, contentColor = MaterialTheme.colorScheme.onSurface, modifier = Modifier.widthIn(max = CARD_MAX_WIDTH)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState()).padding(20.dp)) {
                Text(text = match.stage?.name?.localized() ?: stringResource(Res.string.live_elements_pause), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                NormalButton(text = stringResource(Res.string.live_elements_continue), onClick = onDismiss, modifier = Modifier.fillMaxWidth())
                if (!state.isWatching) {
                    TeamWish(Res.string.live_elements_again, state.wantsAgain, match.wantAgainIds.map { state.users[it] }) { onAction(ElementsAction.OnAgainClick(it)) }
                    TeamWish(if (state.isTeamIncomplete) Res.string.live_elements_skip else Res.string.live_elements_give_up, state.wantsToGiveUp, match.giveUpIds.map { state.users[it] }) { onAction(ElementsAction.OnGiveUpClick(it)) }
                    Text(text = stringResource(if (isSkipLate) Res.string.live_elements_everybody_race else Res.string.live_elements_everybody), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                }
                NormalButton(text = stringResource(Res.string.live_leave), onClick = onLeaveClick, primary = false, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

/** [wantedBy]: who has already tapped it. */
@Composable
private fun TeamWish(title: StringResource, isWanted: Boolean, wantedBy: List<UserIdentity?>, onChange: (Boolean) -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        NormalButton(
            text = if (isWanted) stringResource(Res.string.live_elements_take_back, stringResource(title)) else stringResource(title),
            onClick = { onChange(!isWanted) },
            primary = false,
            modifier = Modifier.fillMaxWidth(),
        )
        if (wantedBy.isNotEmpty()) {
            Text(
                text = stringResource(Res.string.live_elements_wanted_by, wantedBy.map { it?.name.text() }.joinToString()),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Preview
@Composable
private fun LevelCardsPreview() {
    val stage = previewElementsMatch().stage ?: return
    SchneaggchatTheme {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            LevelIntro(stage = stage, ownElement = ElementsElement.FIRE, seconds = 3, hasKeyboard = false)
            LevelEndCard(stage = stage, end = ElementsStageEnd(stars = 2, millis = 41_000, gems = 6, nextAt = 5_000), serverNow = { 0L })
        }
    }
}
