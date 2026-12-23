package org.lerchenflo.schneaggchatv3mp.games.presentation.live

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobby
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveMember
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveRole
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ListSectionHeader
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_bots_added
import schneaggchatv3mp.composeapp.generated.resources.live_host
import schneaggchatv3mp.composeapp.generated.resources.live_invite
import schneaggchatv3mp.composeapp.generated.resources.live_invite_declined
import schneaggchatv3mp.composeapp.generated.resources.live_invite_pending
import schneaggchatv3mp.composeapp.generated.resources.live_kick
import schneaggchatv3mp.composeapp.generated.resources.live_member_not_ready
import schneaggchatv3mp.composeapp.generated.resources.live_member_offline
import schneaggchatv3mp.composeapp.generated.resources.live_member_ready
import schneaggchatv3mp.composeapp.generated.resources.live_player_count
import schneaggchatv3mp.composeapp.generated.resources.live_spectators
import schneaggchatv3mp.composeapp.generated.resources.live_team
import schneaggchatv3mp.composeapp.generated.resources.live_team_any
import schneaggchatv3mp.composeapp.generated.resources.live_your_team

private const val DEFAULT_TEAM_COUNT = 2

internal val SEAT_MIN_WIDTH = 88.dp
private val SNAIL_HEIGHT = 60.dp

/** How far outside its seat a newcomer starts, in widths of the seat. */
private const val ENTRANCE_DISTANCE = 1.2f

/** In a bigger lobby newcomers are just there. */
private const val MAX_CRAWLING_MEMBERS = 12

/**
 * Everyone in the lobby on a seat of their own. [knownUserIds] were here when the lobby opened;
 * whoever comes later crawls in, unless so many do that it would only stutter.
 */
internal fun LazyGridScope.lobbySeats(
    state: LiveGamesState,
    lobby: LiveLobby,
    knownUserIds: Set<String>,
    onAction: (LiveGamesAction) -> Unit,
) {
    fun isNewcomer(member: LiveMember) = member.userId !in knownUserIds && lobby.members.size <= MAX_CRAWLING_MEMBERS
    fullWidthItem("players_header") {
        ListSectionHeader(stringResource(Res.string.live_player_count, lobby.players.size, state.lobbyGame?.maxPlayers ?: lobby.players.size))
    }
    if (lobby.playersPickTeams && state.ownMember?.role == LiveRole.PLAYER) {
        fullWidthItem("own_team") {
            TeamPicker(teamCount = lobby.teamCount, ownTeam = state.ownMember?.team, onPick = { onAction(LiveGamesAction.OnTeamPick(it)) })
        }
    }
    items(lobby.players, key = { it.userId }) { member ->
        MemberSeat(state, lobby, member, isNewcomer = isNewcomer(member), onAction = onAction, modifier = Modifier.animateItem())
    }
    items(lobby.invites, key = { "invited_${it.userId}" }) { invite ->
        Seat(
            user = state.users[invite.userId],
            detail = stringResource(if (invite.declined) Res.string.live_invite_declined else Res.string.live_invite_pending),
            isOut = false,
            isFaded = true,
            modifier = Modifier.animateItem(),
        )
    }
    item(key = "invite") {
        InviteSeat(onClick = { onAction(LiveGamesAction.OnSheetOpen(LiveSheet.INVITE)) }, modifier = Modifier.animateItem())
    }
    if (lobby.botCount > 0) {
        fullWidthItem("bots") {
            Text(
                text = pluralStringResource(Res.plurals.live_bots_added, lobby.botCount, lobby.botCount),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    if (lobby.spectators.isNotEmpty()) {
        fullWidthItem("spectators_header") { ListSectionHeader(stringResource(Res.string.live_spectators)) }
        items(lobby.spectators, key = { it.userId }) { member ->
            MemberSeat(state, lobby, member, isNewcomer = isNewcomer(member), onAction = onAction, modifier = Modifier.animateItem())
        }
    }
}

internal fun LazyGridScope.fullWidthItem(key: String, content: @Composable LazyGridItemScope.() -> Unit) =
    item(key = key, span = { GridItemSpan(maxLineSpan) }, content = content)

private val LiveLobby.playersPickTeams: Boolean
    get() = settings["teamAssignment"] == "PICK" && settings["mode"] == "TEAMS"

/** AUTO stands for the server's usual two teams. */
private val LiveLobby.teamCount: Int get() = settings["teamCount"]?.toIntOrNull() ?: DEFAULT_TEAM_COUNT

@Composable
private fun TeamPicker(teamCount: Int, ownTeam: Int?, onPick: (Int?) -> Unit) {
    Column {
        Text(text = stringResource(Res.string.live_your_team), style = MaterialTheme.typography.bodyLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = ownTeam == null,
                onClick = { onPick(null) },
                label = { Text(stringResource(Res.string.live_team_any)) },
            )
            repeat(teamCount) { team ->
                FilterChip(
                    selected = ownTeam == team,
                    onClick = { onPick(team) },
                    label = { Text(stringResource(Res.string.live_team, team + 1)) },
                )
            }
        }
    }
}

/** The host taps someone's seat to send them away. */
@Composable
private fun MemberSeat(
    state: LiveGamesState,
    lobby: LiveLobby,
    member: LiveMember,
    isNewcomer: Boolean,
    onAction: (LiveGamesAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isMemberHost = member.userId == lobby.hostId
    val isPlayer = member.role == LiveRole.PLAYER
    val isReady = lobby.isReady(member)
    val teamName = member.team?.takeIf { lobby.playersPickTeams }?.let { stringResource(Res.string.live_team, it + 1) }
    val status = when {
        !member.connected -> stringResource(Res.string.live_member_offline)
        isMemberHost -> stringResource(Res.string.live_host)
        !isPlayer -> null
        isReady -> stringResource(Res.string.live_member_ready)
        else -> stringResource(Res.string.live_member_not_ready)
    }
    var isMenuOpen by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        Seat(
            user = state.users[member.userId],
            detail = listOfNotNull(teamName, status).joinToString("\n").ifEmpty { null },
            isOut = member.connected && (isReady || !isPlayer),
            isFaded = !member.connected,
            isHighlighted = isReady && isPlayer,
            isNewcomer = isNewcomer,
            onClick = { isMenuOpen = true }.takeIf { state.isHost && !isMemberHost },
        )
        DropdownMenu(expanded = isMenuOpen, onDismissRequest = { isMenuOpen = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.live_kick), color = MaterialTheme.colorScheme.error) },
                leadingIcon = { Icon(Icons.Default.PersonRemove, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                onClick = {
                    isMenuOpen = false
                    onAction(LiveGamesAction.OnKickClick(member.userId))
                },
            )
        }
    }
}

/** A snail with its name and how it is doing. */
@Composable
private fun Seat(
    user: UserIdentity?,
    detail: String?,
    isOut: Boolean,
    modifier: Modifier = Modifier,
    isFaded: Boolean = false,
    isHighlighted: Boolean = false,
    isNewcomer: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    // Saved, so a seat scrolled away and back doesn't crawl in again
    var hasArrived by rememberSaveable { mutableStateOf(!isNewcomer) }
    val distance = remember { Animatable(if (hasArrived) 0f else 1f) }
    LaunchedEffect(Unit) {
        distance.animateTo(0f, spring(stiffness = Spring.StiffnessVeryLow))
        hasArrived = true
    }
    SeatFrame(
        name = user?.name.text(),
        detail = detail,
        isHighlighted = isHighlighted,
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
        LiveSnail(
            user = user,
            isOut = isOut,
            height = SNAIL_HEIGHT,
            isFaded = isFaded,
            modifier = Modifier.graphicsLayer {
                translationX = -size.width * ENTRANCE_DISTANCE * distance.value
                alpha = 1f - distance.value
            },
        )
    }
}

/** An empty shell that waits for a friend. */
@Composable
private fun InviteSeat(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme.primary
    SeatFrame(
        name = stringResource(Res.string.live_invite),
        detail = null,
        isHighlighted = false,
        modifier = modifier.clip(MaterialTheme.shapes.medium).clickable(role = Role.Button, onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(SNAIL_HEIGHT)) {
            Canvas(modifier = Modifier.size(SNAIL_HEIGHT * 0.8f)) {
                val dash = 6.dp.toPx()
                drawCircle(color, style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash))))
            }
            Icon(Icons.Default.Add, contentDescription = null, tint = color)
        }
    }
}

@Composable
private fun SeatFrame(
    name: String,
    detail: String?,
    isHighlighted: Boolean,
    modifier: Modifier = Modifier,
    snail: @Composable () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        snail()
        Text(
            text = name,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp),
        )
        if (detail != null) {
            Text(
                text = detail,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (isHighlighted) FontWeight.Bold else null,
                color = if (isHighlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Preview
@Composable
private fun SeatPreview() {
    SchneaggchatTheme {
        Row {
            Seat(user = previewUser("a", "Anna"), detail = "Host", isOut = true, isHighlighted = true, modifier = Modifier.weight(1f))
            Seat(user = previewUser("b", "Ben"), detail = "Not ready yet", isOut = false, modifier = Modifier.weight(1f))
            InviteSeat(onClick = {}, modifier = Modifier.weight(1f))
        }
    }
}

@Preview
@Composable
private fun TeamPickerPreview() {
    SchneaggchatTheme { TeamPicker(teamCount = 3, ownTeam = 1, onPick = {}) }
}
