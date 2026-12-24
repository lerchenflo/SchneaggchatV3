package org.lerchenflo.schneaggchatv3mp.games.presentation.honeycomb

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty
import org.lerchenflo.schneaggchatv3mp.games.domain.GameId
import org.lerchenflo.schneaggchatv3mp.games.domain.honeycomb.HoneycombBoard
import org.lerchenflo.schneaggchatv3mp.games.domain.honeycomb.allHaveNote
import org.lerchenflo.schneaggchatv3mp.games.presentation.CommonGameAction
import org.lerchenflo.schneaggchatv3mp.games.presentation.DifficultySelector
import org.lerchenflo.schneaggchatv3mp.games.presentation.GamePauseOverlay
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameStartOverlay
import org.lerchenflo.schneaggchatv3mp.games.presentation.HighscoresDialog
import org.lerchenflo.schneaggchatv3mp.games.presentation.formatGameTime
import org.lerchenflo.schneaggchatv3mp.games.presentation.rememberGameRun
import org.lerchenflo.schneaggchatv3mp.games.presentation.stringRes
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.NormalButton
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ActivityTitle
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.game_exit
import schneaggchatv3mp.composeapp.generated.resources.game_over_final_time
import schneaggchatv3mp.composeapp.generated.resources.game_pause
import schneaggchatv3mp.composeapp.generated.resources.game_stop
import schneaggchatv3mp.composeapp.generated.resources.games_honeycomb_instructions
import schneaggchatv3mp.composeapp.generated.resources.games_honeycomb_title
import schneaggchatv3mp.composeapp.generated.resources.highscores_title
import schneaggchatv3mp.composeapp.generated.resources.honeycomb_clear
import schneaggchatv3mp.composeapp.generated.resources.honeycomb_generating
import schneaggchatv3mp.composeapp.generated.resources.honeycomb_hint
import schneaggchatv3mp.composeapp.generated.resources.honeycomb_hint_penalty
import schneaggchatv3mp.composeapp.generated.resources.honeycomb_hints_used
import schneaggchatv3mp.composeapp.generated.resources.honeycomb_new_puzzle
import schneaggchatv3mp.composeapp.generated.resources.honeycomb_row_maybe
import schneaggchatv3mp.composeapp.generated.resources.honeycomb_row_not_here
import schneaggchatv3mp.composeapp.generated.resources.honeycomb_row_number
import schneaggchatv3mp.composeapp.generated.resources.honeycomb_solved_title
import schneaggchatv3mp.composeapp.generated.resources.honeycomb_total_time
import schneaggchatv3mp.composeapp.generated.resources.honeycomb_undo

@Composable
fun HoneycombScreenRoot(
    onBackClick: () -> Unit,
) {
    val viewModel = koinViewModel<HoneycombViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val restoreChecked by viewModel.restoreChecked.collectAsStateWithLifecycle()
    val run = rememberGameRun(
        restoreChecked = restoreChecked,
        isStarted = state.isGameStarted || state.isGenerating,
        onAction = { viewModel.onAction(HoneycombAction.Common(it)) },
    )

    HoneycombScreen(
        state = state,
        showStart = run.showStartOverlay,
        onAction = { action ->
            if (action is HoneycombAction.Common) run.onAction(action.action) else viewModel.onAction(action)
        },
        onBackClick = onBackClick,
    )
}

@Composable
fun HoneycombScreen(
    state: HoneycombState,
    showStart: Boolean,
    onAction: (HoneycombAction) -> Unit,
    onBackClick: () -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(state.isGameStarted) {
        if (state.isGameStarted) runCatching { focusRequester.requestFocus() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .focusRequester(focusRequester)
            .focusable()
            .onKeyEvent { event -> event.type == KeyEventType.KeyDown && handleKey(event.key, onAction) }
    ) {
        ActivityTitle(
            title = stringResource(Res.string.games_honeycomb_title),
            onBackClick = onBackClick,
        )
        Box(modifier = Modifier.fillMaxSize().weight(1f)) {
            val board = state.board
            if (board != null) {
                HoneycombPlayArea(state = state, board = board, onAction = onAction)
            }
            when {
                showStart -> GameStartOverlay(
                    title = stringResource(Res.string.games_honeycomb_title),
                    explanation = stringResource(Res.string.games_honeycomb_instructions),
                    onStart = { onAction(HoneycombAction.Common(CommonGameAction.Start)) },
                    options = {
                        LevelStartButtons(
                            selected = state.selectedDifficulty,
                            onLevelClick = { level ->
                                onAction(HoneycombAction.SelectDifficulty(level))
                                onAction(HoneycombAction.Common(CommonGameAction.Start))
                            },
                        )
                    },
                )
                state.isGenerating -> GeneratingOverlay()
                state.isSolved -> SolvedOverlay(
                    state = state,
                    onSelectDifficulty = { onAction(HoneycombAction.SelectDifficulty(it)) },
                    onNewPuzzle = { onAction(HoneycombAction.Common(CommonGameAction.Start)) },
                    onExit = {
                        onAction(HoneycombAction.Common(CommonGameAction.Stop))
                        onBackClick()
                    },
                )
                state.isPaused -> GamePauseOverlay(onResume = { onAction(HoneycombAction.Common(CommonGameAction.TogglePause)) })
            }
        }
    }
}

/** One start button per level: picks the level and starts at once (the overlay has no tap-to-start then). */
@Composable
private fun LevelStartButtons(
    selected: GameDifficulty,
    onLevelClick: (GameDifficulty) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        GameDifficulty.entries.forEach { difficulty ->
            val modifier = Modifier.width(220.dp)
            val start = { onLevelClick(difficulty) }
            if (difficulty == selected) {
                NormalButton(
                    text = stringResource(difficulty.stringRes()),
                    onClick = start,
                    modifier = modifier,
                )
            } else {
                NormalButton(
                    text = stringResource(difficulty.stringRes()),
                    onClick = start,
                    primary = false,
                    modifier = modifier,
                )
            }
        }
    }
}

/** Digits enter a number, Backspace / Delete empties the cell (desktop and hardware keyboards). */
private fun handleKey(key: Key, onAction: (HoneycombAction) -> Unit): Boolean {
    val number = when (key) {
        Key.One, Key.NumPad1 -> 1
        Key.Two, Key.NumPad2 -> 2
        Key.Three, Key.NumPad3 -> 3
        Key.Four, Key.NumPad4 -> 4
        Key.Five, Key.NumPad5 -> 5
        else -> null
    }
    when {
        number != null -> onAction(HoneycombAction.EnterNumber(number))
        key == Key.Backspace || key == Key.Delete -> onAction(HoneycombAction.ClearCells)
        else -> return false
    }
    return true
}

@Composable
private fun HoneycombPlayArea(
    state: HoneycombState,
    board: HoneycombBoard,
    onAction: (HoneycombAction) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        HoneycombHud(state = state, onAction = onAction)
        HoneycombBoardView(
            board = board,
            selectedCells = state.selectedCells,
            onCellTap = { onAction(HoneycombAction.SelectCell(it)) },
            onCellsPaint = { onAction(HoneycombAction.PaintCells(it)) },
            modifier = Modifier.fillMaxWidth().weight(1f).padding(vertical = 8.dp),
        )
        NumberPad(state = state, board = board, onAction = onAction)
        ActionRow(state = state, onAction = onAction)
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun HoneycombHud(state: HoneycombState, onAction: (HoneycombAction) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = formatGameTime(state.totalMillis),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.width(12.dp))
        if (state.hintsUsed > 0) {
            Text(
                text = stringResource(Res.string.honeycomb_hints_used, state.hintsUsed),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.weight(1f))
        IconButton(onClick = { onAction(HoneycombAction.Common(CommonGameAction.TogglePause)) }, enabled = !state.isSolved) {
            Icon(Icons.Default.Pause, contentDescription = stringResource(Res.string.game_pause))
        }
        IconButton(onClick = { onAction(HoneycombAction.Common(CommonGameAction.Stop)) }) {
            Icon(Icons.Default.Stop, contentDescription = stringResource(Res.string.game_stop))
        }
    }
}

/** The kind of input one number row makes. */
private enum class PadRow { NUMBER, MAYBE, NOT_HERE }

/** Three rows of 1..largest area: the number itself (one cell only), "maybe" notes, red "not here" notes. */
@Composable
private fun NumberPad(state: HoneycombState, board: HoneycombBoard, onAction: (HoneycombAction) -> Unit) {
    val highestNumber = board.puzzle.areas.maxOf { it.size }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        PadRow.entries.forEach { row ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = stringResource(row.label()),
                    style = MaterialTheme.typography.labelMedium,
                    color = row.color(),
                    modifier = Modifier.width(72.dp),
                )
                for (number in 1..highestNumber) {
                    val active = board.isActive(row, state.selectedCells, number)
                    PadButton(
                        number = number,
                        row = row,
                        active = active,
                        enabled = if (row == PadRow.NUMBER) state.canEnterNumber(number) else state.canNote(number),
                        onClick = { onAction(row.action(number)) },
                    )
                }
            }
        }
    }
}

private fun PadRow.label() = when (this) {
    PadRow.NUMBER -> Res.string.honeycomb_row_number
    PadRow.MAYBE -> Res.string.honeycomb_row_maybe
    PadRow.NOT_HERE -> Res.string.honeycomb_row_not_here
}

private fun PadRow.action(number: Int): HoneycombAction = when (this) {
    PadRow.NUMBER -> HoneycombAction.EnterNumber(number)
    PadRow.MAYBE -> HoneycombAction.ToggleMaybe(number)
    PadRow.NOT_HERE -> HoneycombAction.ToggleNotHere(number)
}

@Composable
private fun PadRow.color(): Color = when (this) {
    PadRow.NUMBER -> MaterialTheme.colorScheme.primary
    PadRow.MAYBE -> MaterialTheme.colorScheme.secondary
    PadRow.NOT_HERE -> MaterialTheme.colorScheme.error
}

/** Whether the [row] shows [number] as set: the number of the only selected cell, or a note all of [cells] have. */
private fun HoneycombBoard.isActive(row: PadRow, cells: Set<Int>, number: Int): Boolean = when (row) {
    PadRow.NUMBER -> cells.singleOrNull()?.let { numbers[it] } == number
    PadRow.MAYBE -> maybeNotes.allHaveNote(cellsForNote(cells, number), number)
    PadRow.NOT_HERE -> notHereNotes.allHaveNote(cellsForNote(cells, number), number)
}

@Composable
private fun PadButton(number: Int, row: PadRow, active: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val color = row.color()
    val shape = RoundedCornerShape(12.dp)
    val modifier = Modifier.size(width = 48.dp, height = 44.dp)
    val text: @Composable () -> Unit = {
        Text(
            text = number.toString(),
            fontWeight = FontWeight.Bold,
            textDecoration = if (row == PadRow.NOT_HERE) TextDecoration.LineThrough else null,
        )
    }
    if (active || row == PadRow.NUMBER) {
        Button(
            onClick = onClick,
            enabled = enabled,
            shape = shape,
            modifier = modifier,
            contentPadding = ButtonDefaults.TextButtonContentPadding,
            colors = if (active) {
                ButtonDefaults.buttonColors(containerColor = color, contentColor = MaterialTheme.colorScheme.contentColorFor(color))
            } else {
                ButtonDefaults.filledTonalButtonColors()
            },
        ) { text() }
    } else {
        OutlinedButton(
            onClick = onClick,
            enabled = enabled,
            shape = shape,
            modifier = modifier,
            contentPadding = ButtonDefaults.TextButtonContentPadding,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = color),
        ) { text() }
    }
}

@Composable
private fun ActionRow(state: HoneycombState, onAction: (HoneycombAction) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
        NormalButton(
            text = stringResource(Res.string.honeycomb_undo),
            onClick = { onAction(HoneycombAction.Undo) },
            disabled = !state.isPlaying || !state.canUndo,
            primary = false,
            leadingIcon = {
                Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null)
                Spacer(Modifier.width(4.dp))
            },
        )
        NormalButton(
            text = stringResource(Res.string.honeycomb_clear),
            onClick = { onAction(HoneycombAction.ClearCells) },
            disabled = !state.canClearSelected,
            primary = false,
            leadingIcon = {
                Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = null)
                Spacer(Modifier.width(4.dp))
            },
        )
        NormalButton(
            text = stringResource(Res.string.honeycomb_hint),
            onClick = { onAction(HoneycombAction.Hint) },
            disabled = !state.isPlaying,
            primary = false,
            leadingIcon = {
                Icon(Icons.Default.Lightbulb, contentDescription = null)
                Spacer(Modifier.width(4.dp))
            },
        )
    }
}

@Composable
private fun GeneratingOverlay() {
    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background.copy(alpha = 0.9f)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        CircularProgressIndicator()
        Spacer(Modifier.height(12.dp))
        Text(stringResource(Res.string.honeycomb_generating), style = MaterialTheme.typography.bodyLarge)
    }
}

/** Shown when the puzzle is solved: time, hint penalty, total; next puzzle (with the difficulty), highscores or exit. */
@Composable
private fun SolvedOverlay(
    state: HoneycombState,
    onSelectDifficulty: (GameDifficulty) -> Unit,
    onNewPuzzle: () -> Unit,
    onExit: () -> Unit,
) {
    var showHighscores by remember { mutableStateOf(false) }
    if (showHighscores) {
        HighscoresDialog(game = GameId.HONEYCOMB, initialDifficulty = state.difficulty, onDismiss = { showHighscores = false })
    }
    Box(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background.copy(alpha = 0.6f)),
        contentAlignment = Alignment.Center,
    ) {
        Card(modifier = Modifier.padding(24.dp)) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(Res.string.honeycomb_solved_title),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(stringResource(Res.string.game_over_final_time, formatGameTime(state.elapsedMillis)))
                if (state.hintsUsed > 0) {
                    Text(stringResource(Res.string.honeycomb_hint_penalty, formatGameTime(state.totalMillis - state.elapsedMillis)))
                    Text(
                        text = stringResource(Res.string.honeycomb_total_time, formatGameTime(state.totalMillis)),
                        fontWeight = FontWeight.Bold,
                    )
                }
                DifficultySelector(
                    selected = state.selectedDifficulty,
                    onSelect = onSelectDifficulty,
                )
                NormalButton(
                    text = stringResource(Res.string.honeycomb_new_puzzle),
                    onClick = onNewPuzzle,
                    modifier = Modifier.fillMaxWidth(),
                )
                NormalButton(
                    text = stringResource(Res.string.highscores_title),
                    onClick = { showHighscores = true },
                    primary = false,
                    modifier = Modifier.fillMaxWidth(),
                )
                NormalButton(
                    text = stringResource(Res.string.game_exit),
                    onClick = onExit,
                    primary = false,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Preview
@Composable
private fun HoneycombScreenPreview() {
    SchneaggchatTheme {
        HoneycombScreen(state = HoneycombState(), showStart = true, onAction = {}, onBackClick = {})
    }
}
