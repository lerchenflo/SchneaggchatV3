package org.lerchenflo.schneaggchatv3mp.games.presentation.live

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.HowToVote
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_send
import schneaggchatv3mp.composeapp.generated.resources.live_undercover_has_voted

private val MIN_ROOM_ABOVE_KEYBOARD = 280.dp

private val SNAIL_HEIGHT = 44.dp

/** Somebody everybody can vote for; who is out hides in the shell. [onClick] null: can't be chosen. */
@Composable
internal fun LivePlayerChoice(
    user: UserIdentity?,
    isOut: Boolean,
    isFaded: Boolean,
    color: Color,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    /** Null: the one of the theme. */
    snailColor: Color? = null,
    end: @Composable () -> Unit = {},
    content: @Composable () -> Unit,
) {
    Surface(
        onClick = onClick ?: {},
        enabled = onClick != null,
        shape = MaterialTheme.shapes.medium,
        color = color,
        contentColor = contentColorFor(color),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            LiveSnail(
                user = user,
                isOut = !isOut,
                isFaded = isFaded,
                height = SNAIL_HEIGHT,
                color = snailColor ?: MaterialTheme.colorScheme.primary,
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) { content() }
            end()
        }
    }
}

/** In the vote only that somebody has voted, afterwards who voted for them. */
@Composable
internal fun LiveVotes(hasVoted: Boolean, voters: List<UserIdentity?>) {
    if (hasVoted) Icon(imageVector = Icons.Default.HowToVote, contentDescription = stringResource(Res.string.live_undercover_has_voted))
    if (voters.isEmpty()) return
    FlowRow(horizontalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.widthIn(max = 100.dp)) {
        voters.forEach { LiveAvatar(user = it, size = 24.dp) }
    }
}

@Composable
internal fun rememberIsKeyboardOpen(): State<Boolean> {
    val keyboard = WindowInsets.ime
    val density = LocalDensity.current
    return remember(keyboard, density) { derivedStateOf { keyboard.getBottom(density) > 0 } }
}

/** On a phone held sideways: the text field needs all the room above the keyboard. */
@Composable
internal fun rememberIsKeyboardLeavingNoRoom(): State<Boolean> {
    val keyboard = WindowInsets.ime
    val density = LocalDensity.current
    val windowHeight = LocalWindowInfo.current.containerSize.height
    return remember(keyboard, density, windowHeight) {
        derivedStateOf {
            val keyboardHeight = keyboard.getBottom(density)
            keyboardHeight > 0 && windowHeight - keyboardHeight < with(density) { MIN_ROOM_ABOVE_KEYBOARD.roundToPx() }
        }
    }
}

/** One line to say something to everybody. */
@Composable
internal fun LiveTextInput(typed: String, onChange: (String) -> Unit, onSend: () -> Unit, fieldModifier: Modifier = Modifier, placeholder: String? = null) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = typed,
            onValueChange = onChange,
            singleLine = true,
            placeholder = placeholder?.let { { Text(text = it, maxLines = 1, overflow = TextOverflow.Ellipsis) } },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { onSend() }),
            shape = MaterialTheme.shapes.medium,
            modifier = fieldModifier.weight(1f),
        )
        FilledIconButton(onClick = onSend, enabled = typed.isNotBlank()) {
            Icon(imageVector = Icons.AutoMirrored.Filled.Send, contentDescription = stringResource(Res.string.live_send))
        }
    }
}

@Preview
@Composable
private fun LivePlayerChoicePreview() {
    val anna = previewUsers["anna"]
    SchneaggchatTheme {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            LivePlayerChoice(user = anna, isOut = false, isFaded = false, color = MaterialTheme.colorScheme.primaryContainer, onClick = {}, end = { LiveVotes(hasVoted = true, voters = emptyList()) }) { Text("Anna") }
            LivePlayerChoice(user = anna, isOut = true, isFaded = true, color = MaterialTheme.colorScheme.surface, onClick = null, end = { LiveVotes(hasVoted = false, voters = listOf(anna, anna)) }) { Text("Ben") }
            LiveTextInput(typed = "", onChange = {}, onSend = {}, placeholder = "Say something")
        }
    }
}
