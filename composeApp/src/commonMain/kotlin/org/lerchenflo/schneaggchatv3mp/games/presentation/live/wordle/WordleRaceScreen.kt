package org.lerchenflo.schneaggchatv3mp.games.presentation.live.wordle

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameId
import org.lerchenflo.schneaggchatv3mp.games.domain.live.WordleRaceMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.WordleRacer
import org.lerchenflo.schneaggchatv3mp.games.domain.live.WordleRound
import org.lerchenflo.schneaggchatv3mp.games.domain.live.WordleSharedLetters
import org.lerchenflo.schneaggchatv3mp.games.domain.wordle.keyStates
import org.lerchenflo.schneaggchatv3mp.games.presentation.formatGameTime
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveBoardLayout
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveEndLine
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveGameTitle
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveMatchEnd
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveRoundCountdown
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveStatusBar
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveTimeCutAlarm
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud.keepGameKeys
import org.lerchenflo.schneaggchatv3mp.games.presentation.wordle.WordleBoard
import org.lerchenflo.schneaggchatv3mp.games.presentation.wordle.WordleKeyboard
import org.lerchenflo.schneaggchatv3mp.games.presentation.wordle.rememberRevealedGuessCount
import org.lerchenflo.schneaggchatv3mp.games.presentation.wordle.wordleKeyInput
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.games_wordle_title
import schneaggchatv3mp.composeapp.generated.resources.live_guess_waiting
import schneaggchatv3mp.composeapp.generated.resources.live_points
import schneaggchatv3mp.composeapp.generated.resources.live_watching
import schneaggchatv3mp.composeapp.generated.resources.live_wordle_found
import schneaggchatv3mp.composeapp.generated.resources.live_wordle_found_count
import schneaggchatv3mp.composeapp.generated.resources.live_wordle_last_word
import schneaggchatv3mp.composeapp.generated.resources.live_wordle_no_tries
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_round

/** [onBackClick] asks before it leaves a running match. */
@Composable
fun WordleRaceRoot(onBackClick: () -> Unit, viewModel: WordleRaceViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    WordleRaceScreen(state = state, serverNow = viewModel::serverNow, onAction = viewModel::onAction, onBackClick = onBackClick)
}

/** The own board with the others above it, the word after each round, and the winners at the end. */
@Composable
internal fun WordleRaceScreen(
    state: WordleRaceState,
    serverNow: () -> Long,
    onAction: (WordleRaceAction) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val match = state.match
    val round = match?.round
    val ownGuesses = match?.ownGuesses.orEmpty()
    val revealedCount = rememberRevealedGuessCount(round?.number ?: 0, ownGuesses)
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier.fillMaxSize()) {
        LiveGameTitle(title = raceTitle(match), onBackClick = onBackClick)
        when {
            // Opened after the end: the server only tells the result then, no round
            match?.winnerIds != null && round == null -> RaceEnd(state, match, match.winnerIds, onAction)
            match == null || round == null -> Loading()
            // The own last row turns around before anything else takes its place
            revealedCount < ownGuesses.size || match.result == null && match.winnerIds == null ->
                RunningRound(state, round, revealedCount, serverNow, onAction)
            match.winnerIds != null -> RaceEnd(state, match, match.winnerIds, onAction)
            match.result != null -> WordleRaceRoundResult(state = state, result = match.result, serverNow = serverNow)
        }
    }
}

@Composable
private fun raceTitle(match: WordleRaceMatch?): String {
    val round = match?.round?.takeIf { match.winnerIds == null }
    val roundText = round?.let { stringResource(Res.string.schneaggguess_round, it.number, it.count) }
    return listOfNotNull(stringResource(Res.string.games_wordle_title), roundText).joinToString(" · ")
}

@Composable
private fun Loading() {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) { CircularProgressIndicator() }
}

@Composable
private fun RunningRound(
    state: WordleRaceState,
    round: WordleRound,
    revealedCount: Int,
    serverNow: () -> Long,
    onAction: (WordleRaceAction) -> Unit,
) {
    val racer = state.ownRacer
    Box(modifier = Modifier.fillMaxSize()) {
        if (racer == null) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxSize()) {
                RoundStatus(state = state, round = round, serverNow = serverNow)
                Text(
                    text = stringResource(Res.string.live_watching),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                state.match?.let { WordleSharedLetterRow(letters = it.letters, solverId = it.firstSolverId, users = state.users) }
                WordleRacerGrid(racers = state.otherRacers, users = state.users)
            }
        } else {
            OwnBoard(state = state, racer = racer, revealedCount = revealedCount, onAction = onAction) {
                RoundStatus(state = state, round = round, serverNow = serverNow)
                WordleRacerStrip(racers = state.otherRacers, users = state.users, modifier = Modifier.padding(vertical = 8.dp))
            }
        }
        LiveTimeCutAlarm(round = round.number, endsAt = round.endsAt, serverNow = serverNow, isAffected = racer?.isDone == false)
        LiveRoundCountdown(startsAt = round.startsAt, serverNow = serverNow)
    }
}

@Composable
private fun RoundStatus(state: WordleRaceState, round: WordleRound, serverNow: () -> Long) {
    val racerCount = state.match?.racers.orEmpty().size
    LiveStatusBar(
        endsAt = round.endsAt,
        serverNow = serverNow,
        startsAt = round.startsAt,
        playersIcon = Icons.Default.HowToReg,
        playersDescription = stringResource(Res.string.live_wordle_found_count, state.solvedCount, racerCount),
        playersText = "${state.solvedCount}/$racerCount",
        ownPoints = state.ownRacer?.points,
    )
}

@Composable
private fun OwnBoard(
    state: WordleRaceState,
    racer: WordleRacer,
    revealedCount: Int,
    onAction: (WordleRaceAction) -> Unit,
    header: @Composable ColumnScope.() -> Unit,
) {
    val guesses = state.match?.ownGuesses.orEmpty()
    val letters = (state.match?.letters ?: WordleSharedLetters()).let { if (revealedCount < guesses.size) it.without(state.ownUserId) else it }
    val keyStates = remember(guesses, revealedCount, letters) { letters.keyStates(own = guesses.take(revealedCount).keyStates()) }
    LiveBoardLayout(
        header = header,
        controls = {
            if (racer.isDone && revealedCount == guesses.size) {
                DoneNote(racer)
            } else {
                WordleSharedLetterRow(letters = letters, solverId = state.match?.firstSolverId, users = state.users)
                WordleKeyboard(
                    language = state.language,
                    keyStates = keyStates,
                    onLetterClick = { onAction(WordleRaceAction.OnLetterClick(it)) },
                    onBackspaceClick = { onAction(WordleRaceAction.OnBackspaceClick) },
                )
            }
        },
        contentPadding = PaddingValues(start = 8.dp, end = 8.dp, bottom = 8.dp),
        spacing = 0.dp,
        modifier = Modifier
            .wordleKeyInput(
                onLetter = { onAction(WordleRaceAction.OnLetterClick(it)) },
                onBackspace = { onAction(WordleRaceAction.OnBackspaceClick) },
            )
            .keepGameKeys(),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().padding(vertical = 8.dp)) {
            WordleBoard(guesses = guesses, currentInput = state.typed, errorNonce = 0, revealedGuessCount = revealedCount)
        }
    }
}

/** Where the keyboard was: done with this word, the others are still typing. */
@Composable
private fun DoneNote(racer: WordleRacer) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        modifier = Modifier.fillMaxWidth().heightIn(min = 156.dp),
    ) {
        val tries = racer.rows.size
        Text(
            text = if (racer.isSolved) pluralStringResource(Res.plurals.live_wordle_found, tries, tries) else stringResource(Res.string.live_wordle_no_tries),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(Res.string.live_guess_waiting),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun RaceEnd(state: WordleRaceState, match: WordleRaceMatch, winnerIds: Set<String>, onAction: (WordleRaceAction) -> Unit) {
    LiveMatchEnd(
        gameId = LiveGameId.WORDLE_LIVE,
        lines = match.standings.map { standing ->
            val user = state.users[standing.userId]
            LiveEndLine(
                place = standing.place,
                user = user,
                name = user?.name.text(),
                isOwn = standing.userId == state.ownUserId,
                score = pluralStringResource(Res.plurals.live_points, standing.points, standing.points),
                detail = formatGameTime(standing.totalMillis),
            )
        },
        winnerNames = winnerIds.map { state.users[it]?.name.text() },
        isOwnWin = state.ownUserId in winnerIds,
        lobby = state.lobby,
        ownUserId = state.ownUserId,
        users = state.users,
        onPlayAgainClick = { onAction(WordleRaceAction.OnPlayAgainClick) },
        onBackToLobbyClick = { onAction(WordleRaceAction.OnBackToLobbyClick) },
        note = match.result?.let { stringResource(Res.string.live_wordle_last_word, it.solution) },
    )
}

@Preview
@Composable
private fun WordleRaceScreenPreview() {
    SchneaggchatTheme { WordleRaceScreen(state = previewWordleRaceState(), serverNow = { 1L }, onAction = {}, onBackClick = {}) }
}

@Preview
@Composable
private fun WordleRaceScreenWatchingPreview() {
    SchneaggchatTheme {
        WordleRaceScreen(state = previewWordleRaceState(ownUserId = "emma"), serverNow = { 1L }, onAction = {}, onBackClick = {})
    }
}

@Preview
@Composable
private fun WordleRaceEndPreview() {
    val state = previewWordleRaceState()
    SchneaggchatTheme {
        WordleRaceScreen(state = state.copy(match = state.match?.copy(winnerIds = setOf("ben"))), serverNow = { 1L }, onAction = {}, onBackClick = {})
    }
}

@Preview
@Composable
private fun WordleRaceOpenedAfterEndPreview() {
    val state = previewWordleRaceState()
    SchneaggchatTheme {
        WordleRaceScreen(
            state = state.copy(match = WordleRaceMatch(winnerIds = setOf("ben"), standings = state.match?.standings.orEmpty())),
            serverNow = { 1L },
            onAction = {},
            onBackClick = {},
        )
    }
}
