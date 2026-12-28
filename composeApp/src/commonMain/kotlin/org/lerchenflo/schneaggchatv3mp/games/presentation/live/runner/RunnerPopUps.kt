package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.BackHand
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.HeartBroken
import androidx.compose.material.icons.filled.PriorityHigh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.PushSide
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerMode
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.PUSH_POINTS
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerHappening
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerItem
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerRace
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveAvatar
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud.ArcadeIcon
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud.ArcadeText
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud.HudColors
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud.PopsUp
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_racer_crash
import schneaggchatv3mp.composeapp.generated.resources.live_runner_pushed
import schneaggchatv3mp.composeapp.generated.resources.live_runner_pushed_you
import schneaggchatv3mp.composeapp.generated.resources.live_runner_saved
import schneaggchatv3mp.composeapp.generated.resources.live_runner_your_place

private val ICON_SIZE = 56.dp
private val SIGN_ICON_SIZE = 32.dp

/** A crash that a push led to must not hide who it was. Of the race. */
private const val PUSHER_IS_SEEN_MILLIS = 600L

/** With the own last fall the road is no longer in need of a look. */
private const val PLACE_STAYS_MILLIS = 1_500L

/** What just happened to the own runner, as an icon for a moment. [RunnerPopUpIcon] draws it. */
@Immutable
internal sealed interface RunnerPopUp {
    /** Flew to the [side]. */
    data class PushedBy(val userId: String, val side: PushSide) : RunnerPopUp

    data object LifeLost : RunnerPopUp

    data object PointsLost : RunnerPopUp

    data object ShieldUsed : RunnerPopUp

    /** The own push hit somebody. [points] null: they don't count in this match. */
    data class PushedSomebody(val points: Int?) : RunnerPopUp

    data class GotItem(val item: RunnerItem) : RunnerPopUp
}

/** The [popUp] and when it came, in the time of the race. [number] tells two equal ones apart. */
@Immutable
internal data class NumberedPopUp(val number: Int, val at: Long, val popUp: RunnerPopUp)

/**
 * The newest one of the own runner, so there are never two at once.
 * Keywords: pop up, icon, happening, race, newest, own runner
 */
@Composable
internal fun rememberRunnerPopUp(race: RunnerRace, ownUserId: String, mode: RunnerMode): NumberedPopUp? {
    var shown by remember(race) { mutableStateOf<NumberedPopUp?>(null) }
    LaunchedEffect(race, ownUserId, mode) {
        val happenings = race.happenings.reader()
        val listen = { happening: RunnerHappening ->
            val next = popUpFor(happening, ownUserId, mode)
            if (next != null && !shown.keepsPusherFrom(next, race.now)) shown = NumberedPopUp((shown?.number ?: 0) + 1, race.now, next)
        }
        while (true) withFrameNanos { happenings.readNew(listen) }
    }
    return shown
}

/**
 * Whether the pusher has to be seen a little longer before the [next] one comes. [now] of the race.
 * Keywords: pop up, pusher, crash, wait, order
 */
private fun NumberedPopUp?.keepsPusherFrom(next: RunnerPopUp, now: Long): Boolean =
    this?.popUp is RunnerPopUp.PushedBy && next !is RunnerPopUp.PushedBy && now - at < PUSHER_IS_SEEN_MILLIS

/**
 * Null for everything that is only felt or seen in the picture.
 * Keywords: pop up, icon, happening, crash, push, item, shield
 */
private fun popUpFor(happening: RunnerHappening, ownUserId: String, mode: RunnerMode): RunnerPopUp? = when (happening) {
    is RunnerHappening.Pickup -> happening.thing.item?.let(RunnerPopUp::GotItem)
    is RunnerHappening.Crash -> when {
        happening.userId != ownUserId -> null
        happening.isSaved -> RunnerPopUp.ShieldUsed
        mode == RunnerMode.POINTS -> RunnerPopUp.PointsLost
        else -> RunnerPopUp.LifeLost
    }
    is RunnerHappening.Push -> popUpForPush(happening, ownUserId, mode)
    else -> null
}

/**
 * Only for who pushed and who was hit.
 * Keywords: pop up, push, pushed, pusher, points
 */
private fun popUpForPush(push: RunnerHappening.Push, ownUserId: String, mode: RunnerMode): RunnerPopUp? = when {
    push.toId == ownUserId -> if (push.isBlocked) RunnerPopUp.ShieldUsed else RunnerPopUp.PushedBy(push.fromId, push.side)
    push.fromId == ownUserId && push.toId != null && !push.isBlocked -> RunnerPopUp.PushedSomebody(PUSH_POINTS.takeIf { mode == RunnerMode.POINTS })
    else -> null
}

/**
 * Shows the [shown] one for well under a second.
 * Keywords: pop up, icon, show, race
 */
@Composable
internal fun RunnerPopUpIcon(shown: NumberedPopUp, users: Map<String, UserIdentity>, modifier: Modifier = Modifier) = PopsUp(number = shown.number, modifier = modifier) {
    when (val popUp = shown.popUp) {
        is RunnerPopUp.PushedBy -> PusherSign(users[popUp.userId], popUp.side)
        RunnerPopUp.LifeLost -> ArcadeIcon(Icons.Default.HeartBroken, stringResource(Res.string.live_racer_crash), HudColors.life, ICON_SIZE)
        RunnerPopUp.PointsLost -> ArcadeIcon(Icons.Default.PriorityHigh, stringResource(Res.string.live_racer_crash), HudColors.life, ICON_SIZE)
        RunnerPopUp.ShieldUsed -> ArcadeIcon(Icons.Default.Shield, stringResource(Res.string.live_runner_saved), HudColors.number, ICON_SIZE)
        is RunnerPopUp.PushedSomebody -> IconWithNumber(Icons.Default.BackHand, stringResource(Res.string.live_runner_pushed), HudColors.number, popUp.points?.let { "+$it" })
        is RunnerPopUp.GotItem -> ArcadeIcon(popUp.item.icon, stringResource(popUp.item.title), HudColors.number, ICON_SIZE)
    }
}

/**
 * The picture of the pusher on a red sign, with an arrow on the [side] to which the own runner flew.
 * Keywords: pusher, picture, sign, arrow, side, pushed
 */
@Composable
private fun PusherSign(pusher: UserIdentity?, side: PushSide) {
    val description = stringResource(Res.string.live_runner_pushed_you, pusher?.name.text())
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .clearAndSetSemantics { contentDescription = description }
            .background(HudColors.warningSign, CircleShape)
            .border(3.dp, HudColors.number, CircleShape)
            .padding(8.dp),
    ) {
        if (side == PushSide.LEFT) ArcadeIcon(Icons.AutoMirrored.Filled.ArrowBack, null, HudColors.number, SIGN_ICON_SIZE)
        LiveAvatar(pusher, size = 44.dp)
        if (side == PushSide.RIGHT) ArcadeIcon(Icons.AutoMirrored.Filled.ArrowForward, null, HudColors.number, SIGN_ICON_SIZE)
    }
}

/**
 * An icon and what it brought, side by side.
 * Keywords: icon, number, points, place, medal
 */
@Composable
private fun IconWithNumber(icon: ImageVector, description: String, tint: Color, number: String?) =
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.clearAndSetSemantics { contentDescription = description }) {
        ArcadeIcon(icon, null, tint, ICON_SIZE)
        if (number != null) ArcadeText(text = number, style = MaterialTheme.typography.headlineMedium)
    }

/**
 * The [place] of who is out, on a medal. Only for a moment, the standings go on showing it.
 * Keywords: place, medal, out, rank, pop up
 */
@Composable
internal fun OwnPlace(place: Int) = PopsUp(number = place, staysMillis = PLACE_STAYS_MILLIS) {
    IconWithNumber(Icons.Default.EmojiEvents, stringResource(Res.string.live_runner_your_place, place), HudColors.healthMiddle, place.toString())
}

@Preview
@Composable
private fun RunnerPopUpsPreview() {
    val all = listOf(
        RunnerPopUp.PushedBy("ben", PushSide.LEFT), RunnerPopUp.PushedBy("clara", PushSide.RIGHT), RunnerPopUp.LifeLost, RunnerPopUp.PointsLost,
        RunnerPopUp.ShieldUsed, RunnerPopUp.PushedSomebody(PUSH_POINTS), RunnerPopUp.GotItem(RunnerItem.MAGNET),
    )
    SchneaggchatTheme {
        Row(modifier = Modifier.size(560.dp, 80.dp)) { all.forEachIndexed { index, popUp -> RunnerPopUpIcon(NumberedPopUp(index, 0, popUp), previewRunnerState().users) } }
    }
}
