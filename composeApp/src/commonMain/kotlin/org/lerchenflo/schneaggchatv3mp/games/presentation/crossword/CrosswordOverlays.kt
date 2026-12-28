package org.lerchenflo.schneaggchatv3mp.games.presentation.crossword

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.crossword.CrosswordClue
import org.lerchenflo.schneaggchatv3mp.games.domain.crossword.CrosswordDirection
import org.lerchenflo.schneaggchatv3mp.games.domain.crossword.CrosswordGame
import org.lerchenflo.schneaggchatv3mp.games.domain.crossword.CrosswordLanguage
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.NormalButton
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.cancel
import schneaggchatv3mp.composeapp.generated.resources.games_crossword_all_clues
import schneaggchatv3mp.composeapp.generated.resources.games_crossword_filled_in
import schneaggchatv3mp.composeapp.generated.resources.games_crossword_new_puzzle
import schneaggchatv3mp.composeapp.generated.resources.games_crossword_new_puzzle_message
import schneaggchatv3mp.composeapp.generated.resources.games_crossword_restart
import schneaggchatv3mp.composeapp.generated.resources.games_crossword_restart_message

/** What lies above the puzzle, if anything. */
@Composable
internal fun CrosswordOverlays(overlay: CrosswordOverlay?, game: CrosswordGame, onAction: (CrosswordAction) -> Unit) {
    when (overlay) {
        CrosswordOverlay.ALL_CLUES -> AllCluesSheet(game = game, onAction = onAction)
        CrosswordOverlay.NEW_PUZZLE -> NewPuzzleDialog(hasLetters = game.entries.any { it != null } && !game.isSolved, onAction = onAction)
        CrosswordOverlay.RESTART -> RestartDialog(onAction = onAction)
        null -> Unit
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AllCluesSheet(game: CrosswordGame, onAction: (CrosswordAction) -> Unit) {
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = game.puzzle.clues.indexOf(game.currentClue).coerceAtLeast(0))
    ModalBottomSheet(
        onDismissRequest = { onAction(CrosswordAction.CloseOverlay) },
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded), // no half-open state
        ),
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        Text(
            text = stringResource(Res.string.games_crossword_all_clues),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
        LazyColumn(state = listState, contentPadding = PaddingValues(bottom = 24.dp)) {
            items(game.puzzle.clues) { clue ->
                ClueRow(
                    clue = clue,
                    isCurrent = clue == game.currentClue,
                    isFilled = game.isFilled(clue),
                    onClick = { onAction(CrosswordAction.ClueTapped(clue)) },
                )
            }
        }
    }
}

@Composable
private fun ClueRow(clue: CrosswordClue, isCurrent: Boolean, isFilled: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val textColor = when {
        isCurrent -> scheme.onSecondaryContainer
        isFilled -> scheme.onSurfaceVariant
        else -> scheme.onBackground
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .background(if (isCurrent) scheme.secondaryContainer else scheme.background)
            .heightIn(min = 48.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        ClueDirectionIcon(clue, tint = textColor)
        Text(text = clue.textWithLength, style = MaterialTheme.typography.bodyLarge, color = textColor, modifier = Modifier.weight(1f))
        if (isFilled) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = stringResource(Res.string.games_crossword_filled_in),
                tint = if (isCurrent) scheme.onSecondaryContainer else scheme.primary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
internal fun ClueDirectionIcon(clue: CrosswordClue, tint: Color = LocalContentColor.current) {
    Icon(
        imageVector = if (clue.direction == CrosswordDirection.ACROSS) Icons.AutoMirrored.Filled.ArrowForward else Icons.Default.ArrowDownward,
        contentDescription = null,
        tint = tint,
        modifier = Modifier.size(18.dp),
    )
}

internal val CrosswordClue.textWithLength: String
    get() = (if (number != 0) "$number  " else "") + "$text (${cells.size})"

@Composable
private fun NewPuzzleDialog(hasLetters: Boolean, onAction: (CrosswordAction) -> Unit) {
    AlertDialog(
        onDismissRequest = { onAction(CrosswordAction.CloseOverlay) },
        title = { Text(stringResource(Res.string.games_crossword_new_puzzle)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (hasLetters) Text(stringResource(Res.string.games_crossword_new_puzzle_message), modifier = Modifier.padding(bottom = 8.dp))
                CrosswordLanguageButtons(onSelect = { onAction(CrosswordAction.NewPuzzle(it)) })
            }
        },
        confirmButton = {},
        dismissButton = {
            NormalButton(text = stringResource(Res.string.cancel), onClick = { onAction(CrosswordAction.CloseOverlay) }, primary = false)
        },
    )
}

@Composable
private fun RestartDialog(onAction: (CrosswordAction) -> Unit) {
    AlertDialog(
        onDismissRequest = { onAction(CrosswordAction.CloseOverlay) },
        title = { Text(stringResource(Res.string.games_crossword_restart)) },
        text = { Text(stringResource(Res.string.games_crossword_restart_message)) },
        confirmButton = {
            NormalButton(text = stringResource(Res.string.games_crossword_restart), onClick = { onAction(CrosswordAction.RestartGame) }, destructive = true)
        },
        dismissButton = {
            NormalButton(text = stringResource(Res.string.cancel), onClick = { onAction(CrosswordAction.CloseOverlay) }, primary = false)
        },
    )
}

@Preview
@Composable
private fun NewPuzzleDialogPreview() {
    SchneaggchatTheme { NewPuzzleDialog(hasLetters = true, onAction = {}) }
}

@Preview
@Composable
private fun RestartDialogPreview() {
    SchneaggchatTheme { RestartDialog(onAction = {}) }
}
