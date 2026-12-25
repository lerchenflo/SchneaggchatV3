package org.lerchenflo.schneaggchatv3mp.chatextensions.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.ChatExtension
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.ChatExtensionType
import org.lerchenflo.schneaggchatv3mp.chatextensions.presentation.gifts.GiftListScreenRoot
import org.lerchenflo.schneaggchatv3mp.chatextensions.presentation.quotes.QuotesScreenRoot
import org.lerchenflo.schneaggchatv3mp.chatextensions.presentation.route.RouteScreenRoot
import org.lerchenflo.schneaggchatv3mp.chatextensions.presentation.sharedtext.SharedTextScreenRoot
import org.lerchenflo.schneaggchatv3mp.chatextensions.presentation.split.SplitScreenRoot
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ActivityTitle
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.TitleMenuItem
import org.lerchenflo.schneaggchatv3mp.sharedUi.popups.ChangeStringDialog
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.group_extension_not_found
import schneaggchatv3mp.composeapp.generated.resources.group_extension_rename
import schneaggchatv3mp.composeapp.generated.resources.group_extension_title_label
import schneaggchatv3mp.composeapp.generated.resources.group_extension_under_construction

@Composable
fun ChatExtensionScreenRoot(
    extensionId: String,
) {
    val viewModel = koinViewModel<ChatExtensionViewModel> {
        parametersOf(extensionId)
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val onAction = viewModel::onAction

    // Rename / delete live in the ⋮ of every type's screen
    val topBarMenuItems = if (state.extension == null) {
        emptyList()
    } else {
        extensionMenuItems(
            canDelete = state.canDelete,
            onRenameClick = { onAction(ChatExtensionAction.OnRenameClick) },
            onDeleteClick = { onAction(ChatExtensionAction.OnDeleteClick) }
        )
    }

    // Types with their own screen take over once the container is loaded
    when (state.extension?.type) {
        ChatExtensionType.SPLIT -> SplitScreenRoot(
            extensionId = extensionId,
            topBarMenuItems = topBarMenuItems
        )
        ChatExtensionType.SHARED_TEXT -> SharedTextScreenRoot(
            extensionId = extensionId,
            topBarMenuItems = topBarMenuItems
        )
        ChatExtensionType.ROUTE_PLANNER -> RouteScreenRoot(
            extensionId = extensionId,
            topBarMenuItems = topBarMenuItems
        )
        ChatExtensionType.QUOTES -> QuotesScreenRoot(
            extensionId = extensionId,
            topBarMenuItems = topBarMenuItems
        )
        ChatExtensionType.GIFT_LIST -> GiftListScreenRoot(
            extensionId = extensionId,
            topBarMenuItems = topBarMenuItems
        )
        else -> ChatExtensionScreen(
            state = state,
            onAction = onAction,
            topBarMenuItems = topBarMenuItems
        )
    }

    val extension = state.extension ?: return
    when (state.dialog) {
        ChatExtensionDialog.RENAME -> ChangeStringDialog(
            title = stringResource(Res.string.group_extension_rename),
            oldString = extension.title,
            maxLines = 1,
            placeholder = stringResource(Res.string.group_extension_title_label),
            errorMessage = state.renameError?.toUiText(),
            onDismiss = { onAction(ChatExtensionAction.OnDialogDismiss) },
            updateString = { title -> onAction(ChatExtensionAction.OnRenameConfirm(title)) }
        )
        ChatExtensionDialog.DELETE -> DeleteExtensionDialog(
            title = extension.title,
            onConfirm = { onAction(ChatExtensionAction.OnDeleteConfirm) },
            onDismiss = { onAction(ChatExtensionAction.OnDialogDismiss) }
        )
        null -> Unit
    }
}

@Composable
fun ChatExtensionScreen(
    state: ChatExtensionState,
    onAction: (ChatExtensionAction) -> Unit,
    topBarMenuItems: List<TitleMenuItem> = emptyList(),
) {
    Column(modifier = Modifier.fillMaxSize()) {
        ActivityTitle(
            title = state.extension?.title.orEmpty(),
            onBackClick = { onAction(ChatExtensionAction.OnBackClick) },
            menuItems = topBarMenuItems
        )

        HorizontalDivider()

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            when {
                state.isLoading -> CircularProgressIndicator()
                state.extension == null -> Text(stringResource(Res.string.group_extension_not_found))
                else -> Text(
                    stringResource(
                        Res.string.group_extension_under_construction,
                        state.extension.type.toUiText().asString()
                    )
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ChatExtensionScreenPreview() {
    SchneaggchatTheme {
        ChatExtensionScreen(
            state = ChatExtensionState(
                extension = ChatExtension(
                    id = "preview",
                    chatId = "group",
                    type = ChatExtensionType.SPLIT,
                    title = "Italien 2026",
                    createdBy = "user",
                    createdAt = 0L,
                    updatedBy = "user",
                    updatedAt = 0L,
                ),
                isLoading = false,
            ),
            onAction = {}
        )
    }
}
