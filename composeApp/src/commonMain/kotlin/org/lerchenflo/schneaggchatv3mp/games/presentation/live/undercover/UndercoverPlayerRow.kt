package org.lerchenflo.schneaggchatv3mp.games.presentation.live.undercover

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.HowToVote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.UndercoverClue
import org.lerchenflo.schneaggchatv3mp.games.domain.live.UndercoverLivePhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.UndercoverLivePlayer
import org.lerchenflo.schneaggchatv3mp.games.domain.live.UndercoverMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.undercover.UndercoverRole
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveAvatar
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveSnail
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_member_offline
import schneaggchatv3mp.composeapp.generated.resources.live_undercover_has_voted
import schneaggchatv3mp.composeapp.generated.resources.live_undercover_no_clue
import schneaggchatv3mp.composeapp.generated.resources.undercover_role_civilian
import schneaggchatv3mp.composeapp.generated.resources.undercover_role_mr_white
import schneaggchatv3mp.composeapp.generated.resources.undercover_role_undercover

private val SNAIL_HEIGHT = 44.dp

internal val UndercoverRole.label: StringResource
    get() = when (this) {
        UndercoverRole.CIVILIAN -> Res.string.undercover_role_civilian
        UndercoverRole.UNDERCOVER -> Res.string.undercover_role_undercover
        UndercoverRole.MR_WHITE -> Res.string.undercover_role_mr_white
    }

/** A player with all their clues, to compare them; in the vote a tap picks them. Who is out hides in the shell. */
@Composable
internal fun UndercoverPlayerRow(
    state: UndercoverLiveState,
    match: UndercoverMatch,
    player: UndercoverLivePlayer,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isVoteOption = state.canVote && player.isAlive && player.userId != state.ownUserId
    val isHighlighted = player.userId == state.chosenUserId || player.userId == match.currentPlayerId
    val background = when (player.userId) {
        state.chosenUserId -> MaterialTheme.colorScheme.primaryContainer
        match.currentPlayerId -> MaterialTheme.colorScheme.secondaryContainer
        state.ownUserId -> MaterialTheme.colorScheme.surfaceVariant
        else -> MaterialTheme.colorScheme.surface
    }
    Surface(
        onClick = onClick,
        enabled = isVoteOption,
        shape = MaterialTheme.shapes.medium,
        color = background,
        contentColor = contentColorFor(background),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            LiveSnail(
                user = state.users[player.userId],
                isOut = player.isAlive,
                isFaded = !player.isAlive || player.isGone,
                height = SNAIL_HEIGHT,
                color = if (isHighlighted) contentColorFor(background) else MaterialTheme.colorScheme.primary,
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                PlayerName(state = state, player = player)
                Clues(clues = match.cluesOf(player.userId), round = match.round)
            }
            Votes(state = state, match = match, userId = player.userId)
        }
    }
}

@Composable
private fun PlayerName(state: UndercoverLiveState, player: UndercoverLivePlayer) {
    val note = when {
        player.role != null -> stringResource(player.role.label)
        player.isGone -> stringResource(Res.string.live_member_offline)
        else -> null
    }
    Text(
        text = listOfNotNull(state.users[player.userId]?.name.text(), note).joinToString(" · "),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = if (player.userId == state.ownUserId) FontWeight.Bold else null,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/** Oldest first; the one of the running [round] stands out. */
@Composable
private fun Clues(clues: List<UndercoverClue>, round: Int) {
    if (clues.isEmpty()) return
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        clues.forEach { clue ->
            Surface(color = MaterialTheme.colorScheme.surfaceContainerHighest, shape = MaterialTheme.shapes.small) {
                Text(
                    text = clue.text ?: stringResource(Res.string.live_undercover_no_clue),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (clue.round == round) FontWeight.Bold else null,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
    }
}

/** While the vote runs only who has voted, afterwards who voted for this player. */
@Composable
private fun Votes(state: UndercoverLiveState, match: UndercoverMatch, userId: String) {
    when (match.phase) {
        UndercoverLivePhase.VOTING -> if (userId in match.votedUserIds) {
            Icon(imageVector = Icons.Default.HowToVote, contentDescription = stringResource(Res.string.live_undercover_has_voted))
        }
        UndercoverLivePhase.VOTE_RESULT, UndercoverLivePhase.MR_WHITE_GUESS -> {
            val voterIds = match.lastVote?.ballots.orEmpty().filter { it.targetId == userId }.map { it.userId }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.widthIn(max = 100.dp)) {
                voterIds.forEach { LiveAvatar(user = state.users[it], size = 24.dp) }
            }
        }
        UndercoverLivePhase.READ_WORD, UndercoverLivePhase.CLUES -> Unit
    }
}

@Preview
@Composable
private fun UndercoverPlayerRowPreview() {
    val state = previewUndercoverState(UndercoverLivePhase.VOTE_RESULT)
    val match = state.match ?: return
    SchneaggchatTheme {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            match.players.forEach { UndercoverPlayerRow(state = state, match = match, player = it, onClick = {}) }
        }
    }
}
