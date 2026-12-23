package org.lerchenflo.schneaggchatv3mp.games.presentation.wordle

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.utf16CodePoint
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.wordle.WordleLanguage
import org.lerchenflo.schneaggchatv3mp.games.domain.wordle.WordleLetterState
import org.lerchenflo.schneaggchatv3mp.games.domain.wordle.keyStates
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.games_wordle_delete

/** QWERTZ for German, QWERTY for English — only rows 1 and 3 differ. */
private fun keyboardRows(language: WordleLanguage): List<String> {
    val topRow = if (language == WordleLanguage.GERMAN) "QWERTZUIOP" else "QWERTYUIOP"
    val bottomRow = if (language == WordleLanguage.GERMAN) "YXCVBNM" else "ZXCVBNM"
    return listOf(topRow, "ASDFGHJKL", bottomRow)
}

@Composable
internal fun WordleKeyboard(
    language: WordleLanguage,
    keyStates: Map<Char, WordleLetterState>,
    onLetterClick: (Char) -> Unit,
    onBackspaceClick: () -> Unit,
) {
    val rows = remember(language) { keyboardRows(language) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        rows.forEachIndexed { rowIndex, row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // A full row checks itself, so the last row only needs backspace —
                // the empty slot opposite keeps its letters aligned with the rows above
                if (rowIndex == rows.lastIndex) {
                    Spacer(modifier = Modifier.weight(1.8f))
                }

                row.forEach { letter ->
                    WordleLetterKey(
                        letter = letter,
                        letterState = keyStates[letter] ?: WordleLetterState.UNUSED,
                        onClick = { onLetterClick(letter) },
                        modifier = Modifier.weight(1f),
                    )
                }

                if (rowIndex == rows.lastIndex) {
                    WordleBackspaceKey(
                        onClick = onBackspaceClick,
                        modifier = Modifier.weight(1.8f),
                    )
                }
            }
        }
    }
}

@Composable
private fun WordleLetterKey(
    letter: Char,
    letterState: WordleLetterState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val target = letterState.tileColors()
    val background by animateColorAsState(
        targetValue = target.background,
        animationSpec = tween(durationMillis = 250)
    )

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(6.dp),
        color = background,
        contentColor = target.content,
        modifier = modifier.height(48.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = letter.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun WordleBackspaceKey(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = modifier.height(48.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Backspace,
                contentDescription = stringResource(Res.string.games_wordle_delete),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/** Hardware keyboards (desktop) type straight into the board; the node has to have the focus. */
internal fun Modifier.wordleKeyInput(onLetter: (Char) -> Unit, onBackspace: () -> Unit, onEnter: () -> Unit = {}): Modifier =
    onKeyEvent { event ->
        if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
        when (event.key) {
            Key.Enter, Key.NumPadEnter -> onEnter()
            Key.Backspace -> onBackspace()
            else -> {
                val char = event.utf16CodePoint.toChar()
                if (!char.isLetter()) return@onKeyEvent false
                onLetter(char)
            }
        }
        true
    }

@Preview
@Composable
private fun WordleKeyboardPreview() {
    SchneaggchatTheme {
        WordleKeyboard(
            language = WordleLanguage.GERMAN,
            keyStates = listOf(previewWordleGuess).keyStates(),
            onLetterClick = {},
            onBackspaceClick = {},
        )
    }
}
