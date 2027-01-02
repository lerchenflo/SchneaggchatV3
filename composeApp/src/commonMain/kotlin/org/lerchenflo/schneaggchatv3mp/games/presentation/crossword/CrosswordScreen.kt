package org.lerchenflo.schneaggchatv3mp.games.presentation.crossword

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Spellcheck
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOutMap
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.crossword.CrosswordClue
import org.lerchenflo.schneaggchatv3mp.games.domain.crossword.CrosswordDirection
import org.lerchenflo.schneaggchatv3mp.games.domain.crossword.CrosswordGame
import org.lerchenflo.schneaggchatv3mp.games.domain.crossword.CrosswordLanguage
import org.lerchenflo.schneaggchatv3mp.games.domain.crossword.CrosswordPuzzle
import org.lerchenflo.schneaggchatv3mp.games.domain.music.GameTrack
import org.lerchenflo.schneaggchatv3mp.games.domain.wordle.WordleLanguage
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameMusicButton
import org.lerchenflo.schneaggchatv3mp.games.presentation.PlayGameMusic
import org.lerchenflo.schneaggchatv3mp.games.presentation.formatGameTime
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveBoardLayout
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud.keepGameKeys
import org.lerchenflo.schneaggchatv3mp.games.presentation.wordle.WordleKeyboard
import org.lerchenflo.schneaggchatv3mp.games.presentation.wordle.wordleKeyInput
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.NormalButton
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ActivityTitle
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ConfettiBurst
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.TitleMenuItem
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.games_crossword_all_clues
import schneaggchatv3mp.composeapp.generated.resources.games_crossword_check
import schneaggchatv3mp.composeapp.generated.resources.games_crossword_creating
import schneaggchatv3mp.composeapp.generated.resources.games_crossword_instructions
import schneaggchatv3mp.composeapp.generated.resources.games_crossword_language_english
import schneaggchatv3mp.composeapp.generated.resources.games_crossword_language_german
import schneaggchatv3mp.composeapp.generated.resources.games_crossword_language_question
import schneaggchatv3mp.composeapp.generated.resources.games_crossword_new_puzzle
import schneaggchatv3mp.composeapp.generated.resources.games_crossword_next_clue
import schneaggchatv3mp.composeapp.generated.resources.games_crossword_previous_clue
import schneaggchatv3mp.composeapp.generated.resources.games_crossword_restart
import schneaggchatv3mp.composeapp.generated.resources.games_crossword_solved
import schneaggchatv3mp.composeapp.generated.resources.games_crossword_title
import schneaggchatv3mp.composeapp.generated.resources.games_crossword_whole_grid
import schneaggchatv3mp.composeapp.generated.resources.games_crossword_zoom_in

/** The clues in the grid can be read from this size on. */
private val READABLE_CELL_SIZE = 66.dp
private val GRID_MAX_WIDTH = 1000.dp
private val KEYBOARD_MAX_WIDTH = 560.dp

@Composable
fun CrosswordScreenRoot(
    onBackClick: () -> Unit,
) {
    val viewmodel = koinViewModel<CrosswordViewmodel>()
    val state by viewmodel.state.collectAsStateWithLifecycle()
    PlayGameMusic(GameTrack.WORDS)
    val restoreChecked by viewmodel.restoreChecked.collectAsStateWithLifecycle()

    // Leaving the screen persists the progress so it can be picked up again later
    DisposableEffect(Unit) {
        viewmodel.onAction(CrosswordAction.EnterGame)
        onDispose { viewmodel.onAction(CrosswordAction.LeaveGame) }
    }

    CrosswordScreen(
        state = state,
        restoreChecked = restoreChecked,
        onAction = viewmodel::onAction,
        onBackClick = onBackClick,
    )
}

@Composable
fun CrosswordScreen(
    state: CrosswordState,
    restoreChecked: Boolean,
    onAction: (CrosswordAction) -> Unit,
    onBackClick: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        val game = state.game
        ActivityTitle(
            title = stringResource(Res.string.games_crossword_title),
            onBackClick = onBackClick,
            actions = {
                GameMusicButton()
                if (game != null && !state.isCreatingPuzzle) PuzzleActions(state = state, onAction = onAction)
            },
            menuItems = if (game != null && !state.isCreatingPuzzle) puzzleMenuItems(onAction) else emptyList(),
        )

        when {
            // Checked first so a restored puzzle is not preceded by a flash of the language chooser
            !restoreChecked -> Loading()
            state.isCreatingPuzzle -> Loading(text = stringResource(Res.string.games_crossword_creating))
            game == null -> LanguageSelection(onSelect = { onAction(CrosswordAction.NewPuzzle(it)) })
            else -> {
                CrosswordContent(game = game, elapsedMillis = state.elapsedMillis, onAction = onAction)
                CrosswordOverlays(overlay = state.overlay, game = game, onAction = onAction)
            }
        }
    }
}

@Composable
private fun Loading(text: String? = null) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        CircularProgressIndicator()
        if (text != null) Text(text = text, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun PuzzleActions(state: CrosswordState, onAction: (CrosswordAction) -> Unit) {
    Text(text = formatGameTime(state.elapsedMillis), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    IconButton(onClick = { onAction(CrosswordAction.Open(CrosswordOverlay.ALL_CLUES)) }) {
        Icon(imageVector = Icons.AutoMirrored.Filled.List, contentDescription = stringResource(Res.string.games_crossword_all_clues))
    }
    IconButton(onClick = { onAction(CrosswordAction.CheckPuzzle) }) {
        Icon(imageVector = Icons.Default.Spellcheck, contentDescription = stringResource(Res.string.games_crossword_check))
    }
}

@Composable
private fun puzzleMenuItems(onAction: (CrosswordAction) -> Unit) = listOf(
    TitleMenuItem(
        text = stringResource(Res.string.games_crossword_new_puzzle),
        icon = Icons.Default.SkipNext,
        onClick = { onAction(CrosswordAction.Open(CrosswordOverlay.NEW_PUZZLE)) },
    ),
    TitleMenuItem(
        text = stringResource(Res.string.games_crossword_restart),
        icon = Icons.Default.Refresh,
        onClick = { onAction(CrosswordAction.Open(CrosswordOverlay.RESTART)) },
    ),
)

@Composable
private fun LanguageSelection(
    onSelect: (CrosswordLanguage) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "🧩",
            fontSize = 48.sp
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = stringResource(Res.string.games_crossword_title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Text(
                text = stringResource(Res.string.games_crossword_instructions),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                lineHeight = 20.sp,
                modifier = Modifier.padding(24.dp)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = stringResource(Res.string.games_crossword_language_question),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(16.dp))

        CrosswordLanguageButtons(onSelect = onSelect)
    }
}

@Composable
internal fun CrosswordLanguageButtons(onSelect: (CrosswordLanguage) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        NormalButton(
            text = stringResource(Res.string.games_crossword_language_english),
            onClick = { onSelect(CrosswordLanguage.ENGLISH) },
            modifier = Modifier.fillMaxWidth(),
        )
        NormalButton(
            text = stringResource(Res.string.games_crossword_language_german),
            onClick = { onSelect(CrosswordLanguage.GERMAN) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun CrosswordContent(
    game: CrosswordGame,
    elapsedMillis: Long,
    onAction: (CrosswordAction) -> Unit,
) {
    val readableCellSize = with(LocalDensity.current) { READABLE_CELL_SIZE.toPx() }
    val viewport = remember(game.puzzle) { CrosswordViewport(game.puzzle, readableCellSize) }
    val wasAlreadySolved = remember(game.puzzle) { game.isSolved }

    LaunchedEffect(viewport, viewport.viewSize, game.selectedCell, game.direction, game.isSolved) {
        if (game.isSolved) viewport.showWholeGrid() else viewport.showCurrentWord(game)
    }

    LiveBoardLayout(
        header = { game.puzzle.sourceInfo?.let { Text(text = it, style = MaterialTheme.typography.labelSmall) } },
        controls = {
            if (game.isSolved) {
                SolvedControls(elapsedMillis = elapsedMillis, onAction = onAction)
            } else {
                ClueBar(game = game, onAction = onAction)
                Box(modifier = Modifier.widthIn(max = KEYBOARD_MAX_WIDTH)) {
                    WordleKeyboard(
                        language = if (game.language == CrosswordLanguage.GERMAN) WordleLanguage.GERMAN else WordleLanguage.ENGLISH,
                        keyStates = emptyMap(),
                        onLetterClick = { onAction(CrosswordAction.KeyPressed(it)) },
                        onBackspaceClick = { onAction(CrosswordAction.Backspace) },
                    )
                }
            }
        },
        columnMaxWidth = GRID_MAX_WIDTH,
        contentPadding = PaddingValues(start = 8.dp, end = 8.dp, bottom = 8.dp),
        spacing = 8.dp,
        modifier = Modifier
            .wordleKeyInput(
                onLetter = { onAction(CrosswordAction.KeyPressed(it)) },
                onBackspace = { onAction(CrosswordAction.Backspace) },
                onEnter = { onAction(CrosswordAction.NextClue) },
            )
            .keepGameKeys(isActive = !game.isSolved),
    ) {
        CrosswordGrid(
            game = game,
            viewport = viewport,
            onCellTapped = { onAction(CrosswordAction.CellTapped(it)) },
            modifier = Modifier.fillMaxSize(),
        )
        ZoomButton(viewport = viewport, game = game, modifier = Modifier.align(Alignment.BottomEnd))
        if (game.isSolved && !wasAlreadySolved) ConfettiBurst(key = game.puzzle, modifier = Modifier.fillMaxSize())
    }
}

/** Changes between the whole grid and a size in which the clues can be read. */
@Composable
private fun ZoomButton(viewport: CrosswordViewport, game: CrosswordGame, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    val isWholeGridShown by remember(viewport) { derivedStateOf { viewport.isWholeGridShown } }
    FilledTonalIconButton(
        onClick = { scope.launch { if (isWholeGridShown) viewport.zoomIn(game) else viewport.showWholeGrid() } },
        modifier = modifier,
    ) {
        Icon(
            imageVector = if (isWholeGridShown) Icons.Default.ZoomIn else Icons.Default.ZoomOutMap,
            contentDescription = stringResource(if (isWholeGridShown) Res.string.games_crossword_zoom_in else Res.string.games_crossword_whole_grid),
        )
    }
}

@Composable
private fun ClueBar(
    game: CrosswordGame,
    onAction: (CrosswordAction) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = { onAction(CrosswordAction.PreviousClue) }) {
            Icon(
                imageVector = Icons.Default.ChevronLeft,
                contentDescription = stringResource(Res.string.games_crossword_previous_clue)
            )
        }

        Surface(
            onClick = { onAction(CrosswordAction.Open(CrosswordOverlay.ALL_CLUES)) },
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.weight(1f),
        ) {
            // Always as high as two lines, so the grid keeps its size from clue to clue
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.heightIn(min = 52.dp).padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                game.currentClue?.let { clue ->
                    ClueDirectionIcon(clue)
                    Text(text = clue.textWithLength, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        IconButton(onClick = { onAction(CrosswordAction.NextClue) }) {
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = stringResource(Res.string.games_crossword_next_clue)
            )
        }
    }
}

@Composable
private fun SolvedControls(
    elapsedMillis: Long,
    onAction: (CrosswordAction) -> Unit,
) {
    Text(
        text = stringResource(Res.string.games_crossword_solved, formatGameTime(elapsedMillis)),
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(vertical = 8.dp),
    )
    NormalButton(
        text = stringResource(Res.string.games_crossword_new_puzzle),
        onClick = { onAction(CrosswordAction.Open(CrosswordOverlay.NEW_PUZZLE)) },
        modifier = Modifier.widthIn(max = KEYBOARD_MAX_WIDTH).fillMaxWidth(),
    )
}

@Preview
@Composable
private fun CrosswordScreenPreview() {
    SchneaggchatTheme {
        CrosswordScreen(
            state = CrosswordState(
                game = CrosswordGame(
                    language = CrosswordLanguage.ENGLISH,
                    puzzle = CrosswordPuzzle(
                        rows = 4,
                        cols = 4,
                        solution = listOf(null, null, null, null, null, 'T', 'I', 'P', null, 'E', null, null, null, 'A', null, null),
                        cellNumbers = List(16) { 0 },
                        clues = listOf(
                            CrosswordClue(0, CrosswordDirection.DOWN, "Hot drink", listOf(5, 9, 13), clueCell = 1, cellText = "Hot drink"),
                            CrosswordClue(0, CrosswordDirection.ACROSS, "Extra money for service", listOf(5, 6, 7), clueCell = 4, cellText = "Extra money for service"),
                        ),
                    ),
                    entries = List(16) { if (it == 5) 'T' else null },
                    selectedCell = 6,
                    direction = CrosswordDirection.ACROSS,
                ),
                elapsedMillis = 42_000,
            ),
            restoreChecked = true,
            onAction = {},
            onBackClick = {},
        )
    }
}
