package org.lerchenflo.schneaggchatv3mp.games.presentation.live.blockfall

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlockfallFighter
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveBoardGrid
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveBoardStrip
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LivePlayerBoard
import org.lerchenflo.schneaggchatv3mp.games.presentation.tetris.TetrisBoardPicture
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_blockfall_out
import schneaggchatv3mp.composeapp.generated.resources.live_points

/** The fields of the others while the own one is running: small, so the own one keeps its space. */
@Composable
internal fun BlockfallOpponentStrip(fighters: List<BlockfallFighter>, users: Map<String, UserIdentity>, modifier: Modifier = Modifier) {
    LiveBoardStrip(players = fighters.map { it.toPlayerBoard() }, users = users, modifier = modifier) { board ->
        TetrisBoardPicture(board = board, modifier = Modifier.height(76.dp))
    }
}

/** Every field, for who watches or is already out. */
@Composable
internal fun BlockfallFighterGrid(fighters: List<BlockfallFighter>, users: Map<String, UserIdentity>, modifier: Modifier = Modifier) {
    LiveBoardGrid(players = fighters.map { it.toPlayerBoard() }, users = users, modifier = modifier) { board ->
        TetrisBoardPicture(board = board, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun BlockfallFighter.toPlayerBoard() = LivePlayerBoard(
    userId = userId,
    detail = if (isOut) stringResource(Res.string.live_blockfall_out) else pluralStringResource(Res.plurals.live_points, score, score),
    board = board,
    isOut = isOut,
)

@Preview
@Composable
private fun BlockfallOpponentStripPreview() {
    val state = previewBlockfallState()
    SchneaggchatTheme { BlockfallOpponentStrip(fighters = state.opponents, users = state.users) }
}

@Preview
@Composable
private fun BlockfallFighterGridPreview() {
    val state = previewBlockfallState()
    SchneaggchatTheme { BlockfallFighterGrid(fighters = state.opponents, users = state.users) }
}
