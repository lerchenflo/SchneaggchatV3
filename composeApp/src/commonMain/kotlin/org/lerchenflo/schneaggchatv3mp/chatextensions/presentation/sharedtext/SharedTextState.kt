package org.lerchenflo.schneaggchatv3mp.chatextensions.presentation.sharedtext

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Stable
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.TextWriterRun

@Stable
data class SharedTextState(
    val title: String = "",
    /** The editor's text. Typing goes straight into it, so there is no second copy that could be older. */
    val editor: TextFieldState = TextFieldState(),
    /** Who wrote which part of the text, as consecutive runs covering it */
    val writerRuns: List<TextWriterRun> = emptyList(),
    /** Everyone who wrote a part of the text, the own user first */
    val authors: List<SharedTextAuthorUi> = emptyList(),
    val showAuthorColors: Boolean = true,
    val isLoading: Boolean = true,
    /** Loaded, but the extension is gone (deleted or never synced) */
    val extensionMissing: Boolean = false,
)

data class SharedTextAuthorUi(
    val userId: String,
    val name: String,
    /** The member's name color in the group as ARGB, 0 = none set */
    val color: Int,
    val isMe: Boolean,
)

sealed interface SharedTextAction {
    data object OnBackClick : SharedTextAction
    data object OnToggleAuthorColors : SharedTextAction
}
