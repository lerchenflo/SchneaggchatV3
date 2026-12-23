package org.lerchenflo.schneaggchatv3mp.games.presentation.live.wordle

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.WordleRacer
import org.lerchenflo.schneaggchatv3mp.games.domain.wordle.WORDLE_MAX_GUESSES
import org.lerchenflo.schneaggchatv3mp.games.domain.wordle.WORDLE_WORD_LENGTH
import org.lerchenflo.schneaggchatv3mp.games.domain.wordle.WordleLetterState
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveBoardGrid
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveBoardStrip
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LivePlayerBoard
import org.lerchenflo.schneaggchatv3mp.games.presentation.wordle.tileColors
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_total_points

/** How far the others are while the own word is not found: small, so the own board keeps its space. */
@Composable
internal fun WordleRacerStrip(racers: List<WordleRacer>, users: Map<String, UserIdentity>, modifier: Modifier = Modifier) {
    LiveBoardStrip(players = racers.map { it.toPlayerBoard() }, users = users, modifier = modifier) { rows -> RacerRows(rows = rows, tileSize = 7.dp) }
}

/** Every racer's board, for who watches or is done with the word. */
@Composable
internal fun WordleRacerGrid(racers: List<WordleRacer>, users: Map<String, UserIdentity>, modifier: Modifier = Modifier) {
    LiveBoardGrid(players = racers.map { it.toPlayerBoard() }, users = users, modifier = modifier) { rows -> RacerRows(rows = rows, tileSize = 20.dp) }
}

@Composable
private fun WordleRacer.toPlayerBoard() =
    LivePlayerBoard(userId = userId, detail = stringResource(Res.string.schneaggguess_total_points, points), board = rows)

/** Only colors: the letters of the others would give the word away. */
@Composable
private fun RacerRows(rows: List<List<WordleLetterState>>, tileSize: Dp) {
    val gap = tileSize / 7
    val shape = RoundedCornerShape(tileSize / 6)
    Column(verticalArrangement = Arrangement.spacedBy(gap)) {
        repeat(WORDLE_MAX_GUESSES) { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                repeat(WORDLE_WORD_LENGTH) { column ->
                    val letterState = rows.getOrNull(row)?.getOrNull(column)
                    Box(
                        modifier = Modifier
                            .size(tileSize)
                            .background(letterState.tileColors().background, shape)
                            .then(if (letterState == null) Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape) else Modifier),
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun WordleRacerStripPreview() {
    val state = previewWordleRaceState()
    SchneaggchatTheme { WordleRacerStrip(racers = state.otherRacers, users = state.users) }
}

@Preview
@Composable
private fun WordleRacerGridPreview() {
    val state = previewWordleRaceState()
    SchneaggchatTheme { WordleRacerGrid(racers = state.otherRacers, users = state.users) }
}
