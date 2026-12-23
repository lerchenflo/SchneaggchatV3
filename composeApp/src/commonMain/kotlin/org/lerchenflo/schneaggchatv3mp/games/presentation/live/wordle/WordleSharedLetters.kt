package org.lerchenflo.schneaggchatv3mp.games.presentation.live.wordle

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.WordleSharedLetters
import org.lerchenflo.schneaggchatv3mp.games.domain.wordle.WORDLE_WORD_LENGTH
import org.lerchenflo.schneaggchatv3mp.games.domain.wordle.WordleLetterState
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveAvatar
import org.lerchenflo.schneaggchatv3mp.games.presentation.wordle.tileColors
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_wordle_hurry
import schneaggchatv3mp.composeapp.generated.resources.live_wordle_shared_letters

private val TILE_SIZE = 38.dp
private val FINDER_SIZE = 18.dp

/** One place of the row; [finderId] had the letter first. */
private data class LetterSlot(val letter: Char?, val finderId: String?)

/**
 * The letters that are in the word, outside the board because nobody is told where they belong. All of
 * them out of order once [solverId] has the word. Always takes its space, so the board doesn't jump.
 */
@Composable
internal fun WordleSharedLetterRow(
    letters: WordleSharedLetters,
    solverId: String?,
    users: Map<String, UserIdentity>,
    modifier: Modifier = Modifier,
) {
    val mixed = letters.mixed
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier.fillMaxWidth().padding(bottom = 8.dp),
    ) {
        Text(
            text = if (mixed != null && solverId != null) {
                stringResource(Res.string.live_wordle_hurry, users[solverId]?.name.text())
            } else {
                stringResource(Res.string.live_wordle_shared_letters)
            },
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (mixed != null) FontWeight.Bold else null,
            color = if (mixed != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            repeat(WORDLE_WORD_LENGTH) { index ->
                val slot = if (mixed != null) {
                    LetterSlot(mixed.getOrNull(index), finderId = null)
                } else {
                    letters.found.getOrNull(index).let { LetterSlot(it?.letter, it?.userId) }
                }
                AnimatedContent(
                    targetState = slot,
                    transitionSpec = { scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) togetherWith ExitTransition.None },
                ) { SharedLetterTile(slot = it, finder = users[it.finderId]) }
            }
        }
    }
}

@Composable
private fun SharedLetterTile(slot: LetterSlot, finder: UserIdentity?) {
    val shape = MaterialTheme.shapes.small
    if (slot.letter == null) {
        Box(modifier = Modifier.size(TILE_SIZE).border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape))
        return
    }
    val colors = WordleLetterState.PRESENT.tileColors()
    Box {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(TILE_SIZE).background(colors.background, shape)) {
            Text(text = slot.letter.toString(), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = colors.content)
        }
        if (slot.finderId != null) {
            LiveAvatar(user = finder, size = FINDER_SIZE, modifier = Modifier.align(Alignment.BottomEnd).offset(x = 6.dp, y = 4.dp))
        }
    }
}

@Preview
@Composable
private fun WordleSharedLetterRowPreview() {
    val state = previewWordleRaceState()
    SchneaggchatTheme {
        Column {
            WordleSharedLetterRow(letters = previewSharedLetters, solverId = null, users = state.users)
            WordleSharedLetterRow(letters = previewSharedLetters.copy(mixed = "ZKEAT"), solverId = "ben", users = state.users)
        }
    }
}
