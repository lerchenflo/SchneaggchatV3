package org.lerchenflo.schneaggchatv3mp.games.presentation.live.wordle

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveAvatar
import org.lerchenflo.schneaggchatv3mp.games.presentation.wordle.tileColors
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_total_points

/** The others while the own word is still open: small, so the own board keeps its space. */
@Composable
internal fun WordleRacerStrip(racers: List<WordleRacer>, users: Map<String, UserIdentity>, modifier: Modifier = Modifier) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(horizontal = 16.dp),
        modifier = modifier,
    ) {
        items(racers, key = { it.userId }) { racer ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.animateItem(),
            ) {
                LiveAvatar(user = users[racer.userId], size = 32.dp)
                RacerRows(rows = racer.rows, tileSize = 7.dp)
            }
        }
    }
}

/** Every racer's board, for who watches or is done with the word. */
@Composable
internal fun WordleRacerGrid(racers: List<WordleRacer>, users: Map<String, UserIdentity>, modifier: Modifier = Modifier) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 130.dp),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        items(racers, key = { it.userId }) { racer ->
            val user = users[racer.userId]
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.animateItem(),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    LiveAvatar(user = user, size = 28.dp)
                    Column {
                        Text(
                            text = user?.name.text(),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = stringResource(Res.string.schneaggguess_total_points, racer.points),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                RacerRows(rows = racer.rows, tileSize = 20.dp)
            }
        }
    }
}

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
