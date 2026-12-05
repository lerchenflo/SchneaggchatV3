package org.lerchenflo.schneaggchatv3mp.chatextensions.presentation

import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.ChatExtension
import org.lerchenflo.schneaggchatv3mp.sharedUi.popups.ErrorMessage

data class ChatExtensionState(
    // Null once loaded means the extension was deleted (or never synced)
    val extension: ChatExtension? = null,
    val isLoading: Boolean = true,
    // Creator of the extension or a group admin; renaming is open to every member
    val canDelete: Boolean = false,
    val dialog: ChatExtensionDialog? = null,
    val renameError: ErrorMessage? = null,
)

enum class ChatExtensionDialog { RENAME, DELETE }

sealed interface ChatExtensionAction {
    data object OnBackClick : ChatExtensionAction
    data object OnRenameClick : ChatExtensionAction
    data class OnRenameConfirm(val title: String) : ChatExtensionAction
    data object OnDeleteClick : ChatExtensionAction
    data object OnDeleteConfirm : ChatExtensionAction
    data object OnDialogDismiss : ChatExtensionAction
}
