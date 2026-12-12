package org.lerchenflo.schneaggchatv3mp.events.presentation.invites

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lerchenflo.schneaggchatv3mp.events.domain.newEvent
import org.lerchenflo.schneaggchatv3mp.events.presentation.uielements.EventItem
import org.lerchenflo.schneaggchatv3mp.sharedUi.answerwall.AnswerWall
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.event_accept
import schneaggchatv3mp.composeapp.generated.resources.event_join
import schneaggchatv3mp.composeapp.generated.resources.event_not_interested
import schneaggchatv3mp.composeapp.generated.resources.event_participation_maybe

/** The event section of the answer wall (`AnswerWall`): one card per open invite. */
@Composable
fun EventInvitesRoot(
    modifier: Modifier = Modifier,
    viewModel: EventInvitesViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    EventInvitesScreen(state = state, onAction = viewModel::onAction, modifier = modifier)
}

/** Draws nothing without open invites, so the wall takes no space. */
@Composable
fun EventInvitesScreen(
    state: EventInvitesState,
    onAction: (EventInvitesAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.invites.isEmpty()) return

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        state.invites.forEach { invite ->
            key(invite.event.id) {
                EventInviteItem(
                    invite = invite,
                    isAnswering = invite.event.id in state.answeringEventIds,
                    onAction = onAction,
                )
            }
        }
    }
}

@Composable
private fun EventInviteItem(
    invite: EventInviteCard,
    isAnswering: Boolean,
    onAction: (EventInvitesAction) -> Unit,
) {
    val eventId = invite.event.id
    EventItem(
        event = invite.event,
        creatorProfilePictureUrl = invite.creatorProfilePictureUrl,
        isOwnEvent = false,
        onClick = { onAction(EventInvitesAction.OnInviteClick(eventId)) },
        isUnseen = invite.isUnseen,
        goingCount = invite.goingCount,
        descriptionMaxLines = 2,
        bottomContent = {
            // Wraps instead of squeezing when the three texts don't fit (long translations, small phones)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            ) {
                TextButton(
                    onClick = { onAction(EventInvitesAction.OnNotInterestedClick(eventId)) },
                    enabled = !isAnswering,
                ) {
                    Text(text = stringResource(Res.string.event_not_interested))
                }
                if (invite.canAnswerMaybe) {
                    OutlinedButton(
                        onClick = { onAction(EventInvitesAction.OnMaybeClick(eventId)) },
                        enabled = !isAnswering,
                    ) {
                        Text(text = stringResource(Res.string.event_participation_maybe))
                    }
                }
                Button(
                    onClick = { onAction(EventInvitesAction.OnJoinClick(eventId)) },
                    enabled = !isAnswering,
                ) {
                    // A group event is joined through its chat, one without a group is just accepted
                    Text(text = stringResource(if (invite.event.chatId != null) Res.string.event_join else Res.string.event_accept))
                }
            }
        },
    )
}

@Preview
@Composable
private fun EventInvitesScreenPreview() {
    val event = newEvent(creatorId = "creator").copy(
        id = "event",
        title = "Lisa's birthday",
        description = "Bring something to drink, we start with pizza and then go bowling at the lake.",
        invitedUsers = listOf("me"),
    )
    AnswerWall {
        EventInvitesScreen(
            state = EventInvitesState(
                invites = listOf(
                    EventInviteCard(event = event, creatorProfilePictureUrl = null, isUnseen = true, goingCount = 3, canAnswerMaybe = true),
                    EventInviteCard(event = event.copy(id = "event2", title = "Volleyball", chatId = "chat"), creatorProfilePictureUrl = null, isUnseen = false, goingCount = 0, canAnswerMaybe = false),
                ),
            ),
            onAction = {},
        )
    }
}
