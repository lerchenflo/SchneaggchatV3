package org.lerchenflo.schneaggchatv3mp.games.presentation.live.whowroteit

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.WhoPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.WhoRevealedText
import org.lerchenflo.schneaggchatv3mp.games.domain.live.WhoText
import org.lerchenflo.schneaggchatv3mp.games.domain.live.WhoWroteItMatch
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LIVE_CONTENT_MAX_WIDTH
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveAvatar
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveNextRoundButton
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LivePartyNextGameButton
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveWatchingNote
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LocalLiveParty
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.rememberIsKeyboardLeavingNoRoom
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.NormalButton
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_guess_waiting
import schneaggchatv3mp.composeapp.generated.resources.live_who_assign
import schneaggchatv3mp.composeapp.generated.resources.live_who_assign_hint
import schneaggchatv3mp.composeapp.generated.resources.live_who_change
import schneaggchatv3mp.composeapp.generated.resources.live_who_done
import schneaggchatv3mp.composeapp.generated.resources.live_who_found
import schneaggchatv3mp.composeapp.generated.resources.live_who_found_none
import schneaggchatv3mp.composeapp.generated.resources.live_who_gained
import schneaggchatv3mp.composeapp.generated.resources.live_who_right
import schneaggchatv3mp.composeapp.generated.resources.live_who_send
import schneaggchatv3mp.composeapp.generated.resources.live_who_to_result
import schneaggchatv3mp.composeapp.generated.resources.live_who_unknown
import schneaggchatv3mp.composeapp.generated.resources.live_who_write
import schneaggchatv3mp.composeapp.generated.resources.live_who_write_hint
import schneaggchatv3mp.composeapp.generated.resources.live_who_wrong
import schneaggchatv3mp.composeapp.generated.resources.live_who_your_text

/** The own text, until everybody has one. */
@Composable
internal fun WhoWriting(state: WhoWroteItState, onAction: (WhoWroteItAction) -> Unit, modifier: Modifier = Modifier) {
    val sentText = state.sentText
    val isKeyboardLeavingNoRoom by rememberIsKeyboardLeavingNoRoom()
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
    ) {
        if (!isKeyboardLeavingNoRoom) Title(stringResource(if (sentText == null) Res.string.live_who_write else Res.string.live_guess_waiting))
        if (sentText == null) {
            if (!isKeyboardLeavingNoRoom) Hint(stringResource(Res.string.live_who_write_hint))
            OutlinedTextField(
                value = state.typed,
                onValueChange = { onAction(WhoWroteItAction.OnTextChange(it)) },
                minLines = 3,
                maxLines = 6,
                supportingText = {
                    Text(text = "${state.typed.length}/$WHO_TEXT_MAX_LENGTH", textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth())
                },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
            )
            NormalButton(
                text = stringResource(Res.string.live_who_send),
                onClick = { onAction(WhoWroteItAction.OnSendTextClick) },
                disabled = state.typed.isBlank(),
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            TextCard(text = sentText)
            NormalButton(
                text = stringResource(Res.string.live_who_change),
                onClick = { onAction(WhoWroteItAction.OnChangeTextClick) },
                primary = false,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** All texts; a tap on one shows the players who can have written it. */
@Composable
internal fun WhoGuessing(state: WhoWroteItState, onAction: (WhoWroteItAction) -> Unit, modifier: Modifier = Modifier) {
    val listState = rememberLazyListState()
    val openIndex = state.foreignTexts.indexOfFirst { it.id == state.openTextId }
    // The title is the first item
    LaunchedEffect(openIndex) { if (openIndex >= 0) listState.animateScrollToItem(openIndex + 1) }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp), modifier = modifier) {
        LazyColumn(state = listState, verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
            item(key = "title") {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Title(stringResource(if (state.isDone) Res.string.live_guess_waiting else Res.string.live_who_assign))
                    if (state.canAssign) Hint(stringResource(Res.string.live_who_assign_hint))
                }
            }
            items(state.foreignTexts, key = { it.id }) { text -> GuessCard(state = state, text = text, onAction = onAction) }
            state.match?.texts?.find { it.id == state.match.ownTextId }?.let { ownText ->
                item(key = "own") { TextCard(text = ownText.text) { AuthorLine(user = state.users[state.ownUserId], name = stringResource(Res.string.live_who_your_text)) } }
            }
        }
        when {
            !state.isPlayer -> LiveWatchingNote()
            state.isDone -> NormalButton(
                text = stringResource(Res.string.live_who_change),
                onClick = { onAction(WhoWroteItAction.OnDoneClick(isDone = false)) },
                primary = false,
                modifier = Modifier.fillMaxWidth(),
            )
            else -> NormalButton(
                text = stringResource(Res.string.live_who_done),
                onClick = { onAction(WhoWroteItAction.OnDoneClick(isDone = true)) },
                disabled = !state.isAllAssigned,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GuessCard(state: WhoWroteItState, text: WhoText, onAction: (WhoWroteItAction) -> Unit) {
    val guessedId = state.guesses[text.id]
    val isOpen = state.canAssign && text.id == state.openTextId
    TextCard(text = text.text, isMarked = isOpen, onClick = { onAction(WhoWroteItAction.OnTextCardClick(text.id)) }.takeIf { state.canAssign }) {
        if (guessedId != null) {
            AuthorLine(user = state.users[guessedId], name = state.users[guessedId]?.name.text())
        } else if (state.isPlayer && !isOpen) {
            Hint(stringResource(Res.string.live_who_unknown))
        }
        if (isOpen) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                state.candidateIds.forEach { userId ->
                    AuthorChip(
                        user = state.users[userId],
                        isChosen = userId == guessedId,
                        isTaken = userId in state.guesses.values,
                        onClick = { onAction(WhoWroteItAction.OnAuthorClick(text.id, userId)) },
                    )
                }
            }
        }
    }
}

/** [isTaken]: already on a text; choosing the same person again moves them. */
@Composable
private fun AuthorChip(user: UserIdentity?, isChosen: Boolean, isTaken: Boolean, onClick: () -> Unit) {
    InputChip(
        selected = isChosen,
        onClick = onClick,
        label = { Text(text = user?.name.text(), color = if (isTaken && !isChosen) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface) },
        avatar = { LiveAvatar(user = user, size = 24.dp) },
        trailingIcon = if (isTaken) {
            { Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp)) }
        } else {
            null
        },
    )
}

/** Whose text was whose, and who knew it. */
@Composable
internal fun WhoSolution(state: WhoWroteItState, match: WhoWroteItMatch, serverNow: () -> Long, onAction: (WhoWroteItAction) -> Unit) {
    val reveal = match.reveal ?: return
    val gained = match.scores.find { it.userId == state.ownUserId }?.gained
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.widthIn(max = LIVE_CONTENT_MAX_WIDTH).fillMaxSize().padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
    ) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(vertical = 8.dp), modifier = Modifier.weight(1f)) {
            if (gained != null) {
                item(key = "gained") { Title(pluralStringResource(Res.plurals.live_who_gained, gained, gained), modifier = Modifier.fillMaxWidth()) }
            }
            items(reveal.texts, key = { it.id }) { text -> SolutionCard(state = state, text = text) }
        }
        val nextAt = reveal.nextAt
        val partyAccess = LocalLiveParty.current?.takeIf { match.end != null && state.isPlayer && it.party.nextAt != null }
        if (partyAccess != null) {
            LivePartyNextGameButton(
                access = partyAccess,
                hasContinued = state.ownUserId in state.lobby?.rematchUserIds.orEmpty(),
                onClick = { onAction(WhoWroteItAction.OnPlayAgainClick) },
            )
        }
        when {
            match.end != null || nextAt == null -> NormalButton(
                text = stringResource(Res.string.live_who_to_result),
                onClick = { onAction(WhoWroteItAction.OnNextClick) },
                primary = partyAccess == null,
                modifier = Modifier.fillMaxWidth(),
            )
            else -> LiveNextRoundButton(nextAt = nextAt, hasContinued = !state.isHost, serverNow = serverNow, onClick = { onAction(WhoWroteItAction.OnNextClick) })
        }
    }
}

@Composable
private fun SolutionCard(state: WhoWroteItState, text: WhoRevealedText) {
    val author = state.users[text.authorId]
    val isOwn = text.authorId == state.ownUserId
    val finders = text.rightUserIds.map { state.users[it]?.name.text() }
    TextCard(text = text.text) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AuthorLine(user = author, name = if (isOwn) stringResource(Res.string.live_who_your_text) else author?.name.text(), modifier = Modifier.weight(1f))
            if (state.isPlayer && !isOwn) RightOrWrong(isRight = state.ownUserId in text.rightUserIds)
        }
        Hint(if (finders.isEmpty()) stringResource(Res.string.live_who_found_none) else stringResource(Res.string.live_who_found, finders.joinToString()))
    }
}

@Composable
private fun RightOrWrong(isRight: Boolean) {
    Icon(
        imageVector = if (isRight) Icons.Default.CheckCircle else Icons.Default.Cancel,
        contentDescription = stringResource(if (isRight) Res.string.live_who_right else Res.string.live_who_wrong),
        tint = if (isRight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
        modifier = Modifier.size(28.dp),
    )
}

@Composable
private fun Title(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
        modifier = modifier,
    )
}

@Composable
private fun Hint(text: String) {
    Text(text = text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** What somebody has written; [isMarked] while it is the one to deal with. */
@Composable
private fun TextCard(text: String, isMarked: Boolean = false, onClick: (() -> Unit)? = null, details: @Composable () -> Unit = {}) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        border = if (isMarked) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = (if (onClick == null) Modifier else Modifier.clickable(onClick = onClick)).heightIn(min = 56.dp).padding(16.dp),
        ) {
            Text(text = text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            details()
        }
    }
}

@Composable
private fun AuthorLine(user: UserIdentity?, name: String, modifier: Modifier = Modifier) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        LiveAvatar(user = user, size = 28.dp)
        Text(text = name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Preview
@Composable
private fun WhoWritingSentPreview() {
    SchneaggchatTheme { WhoWriting(state = previewWhoState().copy(sentText = "I can say the alphabet backwards."), onAction = {}) }
}

@Preview
@Composable
private fun WhoSolutionPreview() {
    val state = previewWhoState(WhoPhase.REVEAL)
    val match = state.match ?: return
    SchneaggchatTheme { WhoSolution(state = state, match = match, serverNow = { 1_000L }, onAction = {}) }
}
