package org.lerchenflo.schneaggchatv3mp.games.presentation.wordle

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.wordle.WORDLE_MAX_GUESSES
import org.lerchenflo.schneaggchatv3mp.games.domain.wordle.WordleGame
import org.lerchenflo.schneaggchatv3mp.games.domain.wordle.WordleLanguage
import org.lerchenflo.schneaggchatv3mp.games.domain.wordle.WordlePuzzle
import org.lerchenflo.schneaggchatv3mp.games.domain.wordle.keyStates
import org.lerchenflo.schneaggchatv3mp.games.presentation.formatGameTime
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.NormalButton
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ActivityTitle
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.games_wordle_failed
import schneaggchatv3mp.composeapp.generated.resources.games_wordle_guess_counter
import schneaggchatv3mp.composeapp.generated.resources.games_wordle_instructions
import schneaggchatv3mp.composeapp.generated.resources.games_wordle_language_english
import schneaggchatv3mp.composeapp.generated.resources.games_wordle_language_german
import schneaggchatv3mp.composeapp.generated.resources.games_wordle_language_question
import schneaggchatv3mp.composeapp.generated.resources.games_wordle_new_word
import schneaggchatv3mp.composeapp.generated.resources.games_wordle_solved
import schneaggchatv3mp.composeapp.generated.resources.games_wordle_title
import schneaggchatv3mp.composeapp.generated.resources.games_wordle_too_short

@Composable
fun WordleScreenRoot(
    onBackClick: () -> Unit,
) {
    val viewmodel = koinViewModel<WordleViewModel>()
    val state by viewmodel.state.collectAsStateWithLifecycle()
    val restoreChecked by viewmodel.restoreChecked.collectAsStateWithLifecycle()

    // Leaving the screen persists the progress so it can be picked up again later
    DisposableEffect(Unit) {
        viewmodel.onAction(WordleAction.EnterGame)
        onDispose { viewmodel.onAction(WordleAction.LeaveGame) }
    }

    WordleScreen(
        state = state,
        restoreChecked = restoreChecked,
        onAction = viewmodel::onAction,
        onBackClick = onBackClick,
    )
}

@Composable
fun WordleScreen(
    state: WordleState,
    restoreChecked: Boolean,
    onAction: (WordleAction) -> Unit,
    onBackClick: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        ActivityTitle(
            title = stringResource(Res.string.games_wordle_title),
            onBackClick = onBackClick
        )

        when {
            // Checked first so a restored game is not preceded by a flash of the language chooser
            !restoreChecked -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }

            state.game == null -> LanguageSelection(
                onSelect = { onAction(WordleAction.SelectLanguage(it)) }
            )

            else -> WordleContent(
                state = state,
                game = state.game,
                onAction = onAction,
            )
        }
    }
}

@Composable
private fun LanguageSelection(
    onSelect: (WordleLanguage) -> Unit,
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
            text = "🔤",
            fontSize = 48.sp
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = stringResource(Res.string.games_wordle_title),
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
                text = stringResource(Res.string.games_wordle_instructions),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                lineHeight = 20.sp,
                modifier = Modifier.padding(24.dp)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = stringResource(Res.string.games_wordle_language_question),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(16.dp))

        NormalButton(
            text = stringResource(Res.string.games_wordle_language_english),
            onClick = { onSelect(WordleLanguage.ENGLISH) },
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(8.dp))

        NormalButton(
            text = stringResource(Res.string.games_wordle_language_german),
            onClick = { onSelect(WordleLanguage.GERMAN) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun WordleContent(
    state: WordleState,
    game: WordleGame,
    onAction: (WordleAction) -> Unit,
) {
    val puzzle = game.puzzle
    val focusRequester = remember { FocusRequester() }

    val revealedGuessCount = rememberRevealedGuessCount(puzzle, game.guesses)
    val isRevealing = revealedGuessCount < game.guesses.size

    // Only revealed guesses color the keys, so the keyboard never spoils a row mid-flip
    val keyStates = remember(game.guesses, revealedGuessCount) {
        game.guesses.take(revealedGuessCount).keyStates()
    }

    // Hardware keyboards (desktop) type straight into the board
    LaunchedEffect(game.isFinished) {
        if (!game.isFinished) focusRequester.requestFocus()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp)
            .wordleKeyInput(
                onLetter = { onAction(WordleAction.KeyPressed(it)) },
                onBackspace = { onAction(WordleAction.Backspace) },
                onEnter = { onAction(WordleAction.SubmitGuess) },
            )
            .focusRequester(focusRequester)
            .focusable(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = formatGameTime(state.elapsedMillis),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 8.dp)
            )

            Spacer(modifier = Modifier.weight(1f))

            Text(
                text = stringResource(
                    Res.string.games_wordle_guess_counter,
                    game.guesses.size,
                    WORDLE_MAX_GUESSES
                ),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            IconButton(onClick = { onAction(WordleAction.NewWord) }) {
                Icon(
                    imageVector = Icons.Default.SkipNext,
                    contentDescription = stringResource(Res.string.games_wordle_new_word),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }

        // Fixed slot so the board does not jump when a message appears
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp),
            contentAlignment = Alignment.Center
        ) {
            state.inputError?.let { error ->
                Text(
                    text = when (error) {
                        WordleInputError.TOO_SHORT -> stringResource(Res.string.games_wordle_too_short)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            WordleBoard(
                guesses = game.guesses,
                currentInput = game.currentInput,
                errorNonce = state.errorNonce,
                revealedGuessCount = revealedGuessCount,
            )
        }

        puzzle.sourceInfo?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }

        // The result takes the keyboard's place so the finished board stays visible;
        // it waits for the last row's reveal so it does not give the answer away early
        if (game.isFinished && !isRevealing) {
            ResultCard(
                game = game,
                elapsedMillis = state.elapsedMillis,
            )
        } else {
            WordleKeyboard(
                language = puzzle.language,
                keyStates = keyStates,
                onLetterClick = { onAction(WordleAction.KeyPressed(it)) },
                onBackspaceClick = { onAction(WordleAction.Backspace) },
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun ResultCard(
    game: WordleGame,
    elapsedMillis: Long,
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (game.isSolved) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.errorContainer
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (game.isSolved) "🎉" else "😵",
                fontSize = 40.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (game.isSolved) {
                    stringResource(
                        Res.string.games_wordle_solved,
                        game.guesses.size,
                        WORDLE_MAX_GUESSES,
                        formatGameTime(elapsedMillis)
                    )
                } else {
                    stringResource(Res.string.games_wordle_failed, game.puzzle.solution)
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (game.isSolved) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onErrorContainer
                },
                textAlign = TextAlign.Center
            )
        }
    }
}

@Preview
@Composable
private fun WordleScreenPreview() {
    SchneaggchatTheme {
        WordleScreen(
            state = WordleState(
                game = WordleGame(
                    puzzle = WordlePuzzle(language = WordleLanguage.ENGLISH, solution = "APPLE"),
                    guesses = listOf(previewWordleGuess),
                    currentInput = "APP",
                ),
                elapsedMillis = 42_000,
            ),
            restoreChecked = true,
            onAction = {},
            onBackClick = {},
        )
    }
}
