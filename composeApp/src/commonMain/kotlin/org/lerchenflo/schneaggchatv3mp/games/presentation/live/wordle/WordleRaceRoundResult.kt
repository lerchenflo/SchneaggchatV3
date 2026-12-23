package org.lerchenflo.schneaggchatv3mp.games.presentation.live.wordle

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.WordleRacerResult
import org.lerchenflo.schneaggchatv3mp.games.domain.live.WordleRoundResult
import org.lerchenflo.schneaggchatv3mp.games.domain.wordle.WordleLetterState
import org.lerchenflo.schneaggchatv3mp.games.presentation.formatGameTime
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LIVE_CONTENT_MAX_WIDTH
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LivePlayerLine
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.rememberSecondsUntil
import org.lerchenflo.schneaggchatv3mp.games.presentation.wordle.tileColors
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_guess_waiting_next
import schneaggchatv3mp.composeapp.generated.resources.live_points
import schneaggchatv3mp.composeapp.generated.resources.live_wordle_letters_found
import schneaggchatv3mp.composeapp.generated.resources.live_wordle_not_found
import schneaggchatv3mp.composeapp.generated.resources.live_wordle_solution
import schneaggchatv3mp.composeapp.generated.resources.live_wordle_tries

/** The word, and what everyone got for it. */
@Composable
internal fun WordleRaceRoundResult(
    state: WordleRaceState,
    result: WordleRoundResult,
    serverNow: () -> Long,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.widthIn(max = LIVE_CONTENT_MAX_WIDTH).fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.weight(1f),
        ) {
            item(key = "solution") { Solution(word = result.solution) }
            itemsIndexed(result.results, key = { _, line -> line.userId }) { index, line ->
                ResultLine(state = state, position = index + 1, result = line)
            }
        }
        if (result.nextAt != null) NextRoundNote(nextAt = result.nextAt, serverNow = serverNow)
    }
}

@Composable
private fun Solution(word: String) {
    val colors = WordleLetterState.CORRECT.tileColors()
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
    ) {
        Text(
            text = stringResource(Res.string.live_wordle_solution),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            word.forEach { letter ->
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(52.dp).background(colors.background, MaterialTheme.shapes.extraSmall),
                ) {
                    Text(
                        text = letter.toString(),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.content,
                    )
                }
            }
        }
    }
}

@Composable
private fun ResultLine(state: WordleRaceState, position: Int, result: WordleRacerResult) {
    val user = state.users[result.userId]
    val total = state.match?.standings?.find { it.userId == result.userId }?.points ?: 0
    LivePlayerLine(
        place = position,
        user = user,
        name = user?.name.text(),
        isOwn = result.userId == state.ownUserId,
        detail = result.detail(),
    ) {
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = "+${result.points}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = pluralStringResource(Res.plurals.live_points, total, total),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun WordleRacerResult.detail(): String {
    val letters = foundLetters.takeIf { it > 0 }?.let { pluralStringResource(Res.plurals.live_wordle_letters_found, it, it) }
    val solved = tries?.let { pluralStringResource(Res.plurals.live_wordle_tries, it, it) } ?: stringResource(Res.string.live_wordle_not_found)
    return listOfNotNull(solved, solvedMillis?.let(::formatGameTime), letters).joinToString(" · ")
}

@Composable
private fun NextRoundNote(nextAt: Long, serverNow: () -> Long) {
    val seconds by rememberSecondsUntil(nextAt, serverNow)
    Text(
        text = stringResource(Res.string.live_guess_waiting_next, seconds),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(24.dp),
    )
}

@Preview
@Composable
private fun WordleRaceRoundResultPreview() {
    SchneaggchatTheme {
        WordleRaceRoundResult(state = previewWordleRaceState(), result = previewWordleRoundResult, serverNow = { 0L })
    }
}
