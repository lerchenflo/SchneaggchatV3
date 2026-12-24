package org.lerchenflo.schneaggchatv3mp.games.presentation.morse

import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty
import org.lerchenflo.schneaggchatv3mp.games.domain.GameId
import org.lerchenflo.schneaggchatv3mp.games.domain.morse.MORSE_MAX_ERRORS
import org.lerchenflo.schneaggchatv3mp.games.domain.morse.MorseChallenge
import org.lerchenflo.schneaggchatv3mp.games.domain.morse.MorseGame
import org.lerchenflo.schneaggchatv3mp.games.presentation.CommonGameAction
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameHud
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameOverOverlay
import org.lerchenflo.schneaggchatv3mp.games.presentation.GamePauseOverlay
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameStartOverlay
import org.lerchenflo.schneaggchatv3mp.settings.domain.LanguageSetting
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ActivityTitle
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.games_morse_clear
import schneaggchatv3mp.composeapp.generated.resources.games_morse_instructions
import schneaggchatv3mp.composeapp.generated.resources.games_morse_title
import schneaggchatv3mp.composeapp.generated.resources.morse_challenge_correct
import schneaggchatv3mp.composeapp.generated.resources.morse_challenge_start
import schneaggchatv3mp.composeapp.generated.resources.morse_challenge_type_text
import kotlin.time.TimeSource
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.NormalButton

@Composable
fun MorseScreenRoot(onBackClick: () -> Unit) {
    val viewModel: MorseViewModel = koinViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val restoreChecked by viewModel.restoreChecked.collectAsStateWithLifecycle()

    // Leaving the screen silences the tone, and pauses and keeps a running challenge
    DisposableEffect(viewModel) {
        viewModel.onAction(MorseAction.PrepareTone)
        onDispose { viewModel.onAction(MorseAction.Common(CommonGameAction.Leave)) }
    }

    MorseScreen(
        state = state,
        restoreChecked = restoreChecked,
        onAction = viewModel::onAction,
        onBackClick = onBackClick,
    )
}

@Composable
private fun MorseScreen(
    state: MorseState,
    restoreChecked: Boolean,
    onAction: (MorseAction) -> Unit,
    onBackClick: () -> Unit,
) {
    var explanationDismissed by rememberSaveable { mutableStateOf(false) }
    val game = state.game
    val challenge = game.challenge
    val onCommonAction = { action: CommonGameAction -> onAction(MorseAction.Common(action)) }

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.weight(1f)) {
                ActivityTitle(
                    title = stringResource(Res.string.games_morse_title),
                    onBackClick = onBackClick
                )
            }

            IconButton(
                onClick = { onAction(MorseAction.ClearCode) },
                modifier = Modifier.padding(end = 8.dp)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = stringResource(Res.string.games_morse_clear))
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (challenge == null) {
                    NormalButton(
                        text = stringResource(Res.string.morse_challenge_start),
                        onClick = { onCommonAction(CommonGameAction.Start) },
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                } else {
                    GameHud(
                        score = challenge.score.toLong(),
                        timeMillis = challenge.elapsedMillis,
                        onStop = { onCommonAction(CommonGameAction.Stop) },
                        isPaused = challenge.isPaused,
                        onTogglePause = { onCommonAction(CommonGameAction.TogglePause) },
                        modifier = Modifier.align(Alignment.End)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    ChallengeHeader(challenge = challenge)

                    Spacer(modifier = Modifier.height(8.dp))
                }

                CodeDisplay(game = game)

                Spacer(modifier = Modifier.height(8.dp))

                if (challenge == null) {
                    HistoryRow(history = game.history)

                    Spacer(modifier = Modifier.height(8.dp))
                }

                MorseTreeView(
                    currentCode = game.currentCode,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )

                Spacer(modifier = Modifier.height(8.dp))

                PressButton(onAction = onAction)

                Spacer(modifier = Modifier.height(8.dp))
            }

            if (challenge?.isGameOver == true) {
                GameOverOverlay(
                    game = GameId.MORSE,
                    finalScore = challenge.score.toLong(),
                    finalTimeMillis = challenge.elapsedMillis,
                    playedDifficulty = challenge.difficulty,
                    onRestart = { onCommonAction(CommonGameAction.Restart) },
                    onExit = {
                        onCommonAction(CommonGameAction.Stop)
                        onBackClick()
                    }
                )
            }

            // Wait for the saved-run check so a restored challenge is not covered by the explanation
            if (restoreChecked && !explanationDismissed && challenge == null) {
                GameStartOverlay(
                    title = stringResource(Res.string.games_morse_title),
                    explanation = stringResource(Res.string.games_morse_instructions),
                    onStart = {
                        explanationDismissed = true
                        onCommonAction(CommonGameAction.Start)
                    }
                )
            } else if (challenge?.isPaused == true) {
                GamePauseOverlay(onResume = { onCommonAction(CommonGameAction.TogglePause) })
            }
        }
    }
}

@Composable
private fun ChallengeHeader(
    challenge: MorseChallenge
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(Res.string.morse_challenge_type_text),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )

                Text(
                    text = "♥".repeat((MORSE_MAX_ERRORS - challenge.errors).coerceAtLeast(0)),
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 20.sp
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            val timerProgress = (challenge.charTimeRemainingMs.toFloat() / challenge.charTimeLimitMs.coerceAtLeast(1L))
                .coerceIn(0f, 1f)
            val timerColor = if (timerProgress < 0.25f) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary

            LinearProgressIndicator(
                progress = { timerProgress },
                modifier = Modifier.fillMaxWidth().height(6.dp),
                color = timerColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )

            Spacer(modifier = Modifier.height(8.dp))

            val startIndex = (challenge.currentIndex - 8).coerceAtLeast(0)
            val endIndex = (challenge.currentIndex + 16).coerceAtMost(challenge.targetText.length)

            Text(
                text = buildAnnotatedString {
                    for (index in startIndex until endIndex) {
                        val char = challenge.targetText[index]
                        when {
                            index < challenge.currentIndex -> withStyle(
                                SpanStyle(
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            ) { append(char) }

                            index == challenge.currentIndex -> withStyle(
                                SpanStyle(
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    background = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.ExtraBold,
                                    textDecoration = TextDecoration.Underline
                                )
                            ) { append(char) }

                            else -> withStyle(
                                SpanStyle(color = MaterialTheme.colorScheme.onSurfaceVariant)
                            ) { append(char) }
                        }
                    }
                },
                fontSize = 22.sp,
                letterSpacing = 3.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip
            )
        }
    }
}

@Composable
private fun CodeDisplay(game: MorseGame) {
    Row(
        modifier = Modifier.fillMaxWidth().height(48.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        val confirmedChar = game.confirmedChar
        if (confirmedChar != null && game.currentCode.isEmpty()) {
            CorrectCharConfirmation(char = confirmedChar)
            return@Row
        }

        val displayCode = game.currentCode
            .replace(".", "·")
            .replace("-", "−")

        Text(
            text = if (game.invalid) "?" else displayCode.ifEmpty { "—" },
            fontSize = 26.sp,
            fontWeight = FontWeight.SemiBold,
            color = when {
                game.invalid -> MaterialTheme.colorScheme.error
                else -> MaterialTheme.colorScheme.onSurface
            },
            letterSpacing = 6.sp
        )

        Spacer(modifier = Modifier.width(20.dp))

        Text(
            text = game.currentChar?.toString() ?: "",
            fontSize = 40.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center
        )
    }
}

/** Challenge: the character just typed correctly; the next press replaces it with the new code. */
@Composable
private fun CorrectCharConfirmation(char: Char) {
    Icon(
        imageVector = Icons.Default.Check,
        contentDescription = stringResource(Res.string.morse_challenge_correct),
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(36.dp)
    )

    Spacer(modifier = Modifier.width(20.dp))

    Text(
        text = char.toString(),
        fontSize = 40.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        textAlign = TextAlign.Center
    )
}

@Composable
private fun HistoryRow(history: List<Char>) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center
    ) {
        Text(
            text = history.joinToString(" "),
            fontSize = 18.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Medium,
            letterSpacing = 4.sp
        )
    }
}

@Composable
private fun PressButton(onAction: (MorseAction) -> Unit) {
    val currentOnAction by rememberUpdatedState(onAction)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(80.dp)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = { _ ->
                        val pressedAt = TimeSource.Monotonic.markNow()
                        currentOnAction(MorseAction.KeyDown)
                        val released = try {
                            tryAwaitRelease()
                        } finally {
                            currentOnAction(MorseAction.KeyUp)
                        }
                        if (released) {
                            currentOnAction(MorseAction.KeyPressed(pressedAt.elapsedNow().inWholeMilliseconds))
                        }
                    }
                )
            },
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primary,
        shadowElevation = 4.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = "·  /  −",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimary,
                letterSpacing = 4.sp
            )
        }
    }
}

@Preview
@Composable
private fun MorseScreenPreview() {
    MorseScreen(
        state = MorseState(
            game = MorseGame(
                currentCode = ".-",
                currentChar = 'A',
                challenge = MorseChallenge(
                    targetText = "RADIO SIGNAL TOWER",
                    difficulty = GameDifficulty.MEDIUM,
                    language = LanguageSetting.ENGLISH,
                    charTimeLimitMs = 7000L,
                    charTimeRemainingMs = 4200L,
                    currentIndex = 1,
                    errors = 1,
                    score = 10,
                ),
            ),
        ),
        restoreChecked = true,
        onAction = {},
        onBackClick = {},
    )
}
