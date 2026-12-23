package org.lerchenflo.schneaggchatv3mp.games.presentation.wordle

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.wordle.WORDLE_MAX_GUESSES
import org.lerchenflo.schneaggchatv3mp.games.domain.wordle.WORDLE_WORD_LENGTH
import org.lerchenflo.schneaggchatv3mp.games.domain.wordle.WordleGuess
import org.lerchenflo.schneaggchatv3mp.games.domain.wordle.WordleLetterState

/** How far the active row travels sideways when a guess is rejected. */
private const val SHAKE_DISTANCE = 12f

/** Duration of one tile's full flip (to 90° and back). */
private const val TILE_FLIP_MILLIS = 500
/** Delay between the flips of neighboring tiles, left to right. */
private const val TILE_FLIP_STAGGER_MILLIS = 280
/** Until the last tile of a submitted row has finished flipping. */
private const val WORDLE_ROW_REVEAL_MILLIS =
    (TILE_FLIP_STAGGER_MILLIS * (WORDLE_WORD_LENGTH - 1) + TILE_FLIP_MILLIS).toLong()

/**
 * How many [guesses] have finished their flip. The ones present when the board first appears
 * (restored game, returning to the screen) count at once, so only rows submitted from now on
 * animate. A new [puzzle] starts from a clean slate.
 */
@Composable
internal fun rememberRevealedGuessCount(puzzle: Any, guesses: List<WordleGuess>): Int {
    var revealedGuessCount by remember(puzzle) { mutableIntStateOf(guesses.size) }
    LaunchedEffect(puzzle, guesses.size) {
        if (guesses.size > revealedGuessCount) delay(WORDLE_ROW_REVEAL_MILLIS)
        revealedGuessCount = guesses.size
    }
    return revealedGuessCount
}

/** All rows of one word: the guesses with their colors, the one being typed and the empty ones. */
@Composable
internal fun WordleBoard(
    guesses: List<WordleGuess>,
    /** Typed into the row below [guesses]. */
    currentInput: String,
    /** Every new number shakes the active row. */
    errorNonce: Int,
    /** See [rememberRevealedGuessCount]. */
    revealedGuessCount: Int,
) {
    val shake = remember { Animatable(0f) }
    LaunchedEffect(errorNonce) {
        if (errorNonce == 0) return@LaunchedEffect
        shake.snapTo(0f)
        shake.animateTo(
            targetValue = 0f,
            animationSpec = keyframes {
                durationMillis = 300
                0f at 0
                -SHAKE_DISTANCE at 50
                SHAKE_DISTANCE at 100
                -SHAKE_DISTANCE at 150
                SHAKE_DISTANCE at 200
                0f at 300
            }
        )
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        // Square tiles that fit both the remaining height and the width; the lower
        // bound keeps the size valid if the board is squeezed into almost no space
        val spacing = 4.dp
        val tileSize = minOf(
            (maxWidth - spacing * (WORDLE_WORD_LENGTH - 1)) / WORDLE_WORD_LENGTH,
            (maxHeight - spacing * (WORDLE_MAX_GUESSES - 1)) / WORDLE_MAX_GUESSES,
        ).coerceIn(16.dp, 64.dp)

        Column(
            verticalArrangement = Arrangement.spacedBy(spacing),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            repeat(WORDLE_MAX_GUESSES) { rowIndex ->
                val guess = guesses.getOrNull(rowIndex)
                val isActiveRow = guess == null && rowIndex == guesses.size

                Row(
                    horizontalArrangement = Arrangement.spacedBy(spacing),
                    modifier = if (isActiveRow) {
                        Modifier.offset { IntOffset(shake.value.roundToInt(), 0) }
                    } else {
                        Modifier
                    }
                ) {
                    repeat(WORDLE_WORD_LENGTH) { column ->
                        val letter = when {
                            guess != null -> guess.word.getOrNull(column)
                            isActiveRow -> currentInput.getOrNull(column)
                            else -> null
                        }
                        WordleTile(
                            letter = letter,
                            letterState = guess?.states?.getOrNull(column),
                            size = tileSize,
                            animateReveal = guess != null && rowIndex >= revealedGuessCount,
                            revealDelayMillis = (column * TILE_FLIP_STAGGER_MILLIS).toLong(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WordleTile(
    letter: Char?,
    letterState: WordleLetterState?,
    size: Dp,
    animateReveal: Boolean,
    revealDelayMillis: Long,
) {
    // Whether the feedback color is shown yet. A tile that already has feedback when it
    // first appears (earlier guess, restored game) starts revealed and never flips.
    var showResult by remember { mutableStateOf(letterState != null && !animateReveal) }
    val rotation = remember { Animatable(0f) }
    LaunchedEffect(letterState, animateReveal) {
        when {
            letterState == null -> {
                showResult = false
                rotation.snapTo(0f)
            }

            !animateReveal -> {
                showResult = true
                rotation.snapTo(0f)
            }

            // Neutral look on the way to edge-on, feedback color from 90° back to flat
            !showResult -> {
                delay(revealDelayMillis)
                rotation.animateTo(90f, tween(TILE_FLIP_MILLIS / 2, easing = FastOutLinearInEasing))
                showResult = true
                rotation.animateTo(0f, tween(TILE_FLIP_MILLIS / 2, easing = LinearOutSlowInEasing))
            }
        }
    }

    // Small bump when a letter is typed into an empty tile of the active row
    val pop = remember { Animatable(1f) }
    var previousLetter by remember { mutableStateOf(letter) }
    LaunchedEffect(letter) {
        if (letter != null && previousLetter == null && letterState == null) {
            pop.snapTo(1f)
            pop.animateTo(1f, keyframes {
                durationMillis = 100
                1.1f at 50
            })
        }
        previousLetter = letter
    }

    val displayedState = if (showResult) letterState else null
    val colors = displayedState.tileColors()
    // An unrevealed tile is only outlined, a revealed one is filled
    val borderColor = if (displayedState == null) {
        if (letter == null) MaterialTheme.colorScheme.outlineVariant else MaterialTheme.colorScheme.outline
    } else {
        Color.Transparent
    }

    Box(
        modifier = Modifier
            .size(size)
            // Animated values are read here in the draw phase, so frames do not recompose
            .graphicsLayer {
                rotationX = rotation.value
                scaleX = pop.value
                scaleY = pop.value
                // A distant camera keeps the flip from ballooning towards the viewer
                cameraDistance = 12f * density
            }
            .clip(RoundedCornerShape(4.dp))
            .background(colors.background)
            .border(2.dp, borderColor, RoundedCornerShape(4.dp)),
        contentAlignment = Alignment.Center
    ) {
        letter?.let {
            Text(
                text = it.toString(),
                color = colors.content,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.5f).sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

internal val previewWordleGuess = WordleGuess(
    word = "ALARM",
    states = listOf(
        WordleLetterState.CORRECT,
        WordleLetterState.PRESENT,
        WordleLetterState.ABSENT,
        WordleLetterState.ABSENT,
        WordleLetterState.ABSENT,
    ),
)

@Preview
@Composable
private fun WordleBoardPreview() {
    SchneaggchatTheme {
        WordleBoard(guesses = listOf(previewWordleGuess), currentInput = "APP", errorNonce = 0, revealedGuessCount = 1)
    }
}
