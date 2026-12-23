package org.lerchenflo.schneaggchatv3mp.games.presentation.live.blockfall

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlockfallFighter
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveAvatar
import org.lerchenflo.schneaggchatv3mp.games.presentation.tetris.TetrisBoardPicture
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_blockfall_out
import schneaggchatv3mp.composeapp.generated.resources.live_points

private const val OUT_ALPHA = 0.35f

/** The fields of the others while the own one is running: small, so the own one keeps its space. */
@Composable
internal fun BlockfallOpponentStrip(fighters: List<BlockfallFighter>, users: Map<String, UserIdentity>, modifier: Modifier = Modifier) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp), contentPadding = PaddingValues(horizontal = 16.dp), modifier = modifier) {
        items(fighters, key = { it.userId }) { fighter ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.animateItem().alpha(if (fighter.isOut) OUT_ALPHA else 1f),
            ) {
                LiveAvatar(user = users[fighter.userId], size = 28.dp)
                TetrisBoardPicture(board = fighter.board, modifier = Modifier.height(76.dp))
            }
        }
    }
}

/** Every field, for who watches or is already out. */
@Composable
internal fun BlockfallFighterGrid(fighters: List<BlockfallFighter>, users: Map<String, UserIdentity>, modifier: Modifier = Modifier) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 140.dp),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        items(fighters, key = { it.userId }) { fighter ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.animateItem().alpha(if (fighter.isOut) OUT_ALPHA else 1f),
            ) {
                FighterName(fighter = fighter, user = users[fighter.userId])
                TetrisBoardPicture(board = fighter.board, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun FighterName(fighter: BlockfallFighter, user: UserIdentity?) {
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
                text = if (fighter.isOut) stringResource(Res.string.live_blockfall_out) else pluralStringResource(Res.plurals.live_points, fighter.score, fighter.score),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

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
