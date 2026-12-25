package org.lerchenflo.schneaggchatv3mp.chatextensions.presentation.gifts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import org.lerchenflo.schneaggchatv3mp.app.theme.LocalFloatingButtonContentColor
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.chatextensions.presentation.CenteredMessage
import org.lerchenflo.schneaggchatv3mp.chatextensions.presentation.DeleteEntryDialog
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ActivityTitle
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.TitleMenuItem
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.gifts_add
import schneaggchatv3mp.composeapp.generated.resources.gifts_delete_title
import schneaggchatv3mp.composeapp.generated.resources.gifts_empty
import schneaggchatv3mp.composeapp.generated.resources.gifts_for
import schneaggchatv3mp.composeapp.generated.resources.gifts_for_me
import schneaggchatv3mp.composeapp.generated.resources.group_extension_not_found
import schneaggchatv3mp.composeapp.generated.resources.quotes_delete_message

@Composable
fun GiftListScreenRoot(
    extensionId: String,
    topBarMenuItems: List<TitleMenuItem> = emptyList(),
) {
    val viewModel = koinViewModel<GiftListViewModel> {
        parametersOf(extensionId)
    }
    val state by viewModel.state.collectAsStateWithLifecycle()

    GiftListScreen(
        state = state,
        onAction = viewModel::onAction,
        topBarMenuItems = topBarMenuItems
    )
}

/** Ideas for one person's birthday. That person sees them too, but not who gives what. */
@Composable
fun GiftListScreen(
    state: GiftListState,
    onAction: (GiftListAction) -> Unit,
    topBarMenuItems: List<TitleMenuItem> = emptyList(),
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        // The app's root Scaffold already pads for system bars and keyboard
        contentWindowInsets = WindowInsets(0),
        topBar = {
            ActivityTitle(
                title = state.title,
                onBackClick = { onAction(GiftListAction.OnBackClick) },
                menuItems = topBarMenuItems
            )
        },
        floatingActionButton = {
            if (!state.isLoading && !state.extensionMissing) {
                ExtendedFloatingActionButton(
                    onClick = { onAction(GiftListAction.OnAddClick) },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text(stringResource(Res.string.gifts_add)) },
                    contentColor = LocalFloatingButtonContentColor.current,
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when {
                state.isLoading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                state.extensionMissing -> CenteredMessage(text = stringResource(Res.string.group_extension_not_found))
                state.gifts.isEmpty() -> CenteredMessage(
                    text = "${birthdayText(state)}\n\n${stringResource(Res.string.gifts_empty)}",
                    icon = Icons.Default.CardGiftcard
                )
                else -> GiftCards(state = state, onAction = onAction)
            }
        }
    }

    GiftListDialogs(state = state, onAction = onAction)
}

@Composable
private fun birthdayText(state: GiftListState): String =
    if (state.isBirthdayPerson) stringResource(Res.string.gifts_for_me) else stringResource(Res.string.gifts_for, state.birthdayPersonName)

@Composable
private fun GiftCards(state: GiftListState, onAction: (GiftListAction) -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        // Room for the extended FAB below the last card
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item(key = "birthday_person") {
            Text(
                text = birthdayText(state),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        items(items = state.gifts, key = { it.itemId }) { gift ->
            GiftCard(gift = gift, isBusy = gift.itemId in state.busyGiftIds, onAction = onAction)
        }
    }
}

@Composable
private fun GiftListDialogs(state: GiftListState, onAction: (GiftListAction) -> Unit) {
    state.draft?.let { draft ->
        GiftEditorDialog(
            draft = draft,
            currencySymbol = state.currencySymbol,
            canMarkImportant = state.isBirthdayPerson,
            onAction = onAction
        )
    }
    state.purchase?.let { purchase ->
        GiftPurchaseDialog(purchase = purchase, currencySymbol = state.currencySymbol, onAction = onAction)
    }
    if (state.giftIdToDelete != null) {
        DeleteEntryDialog(
            title = stringResource(Res.string.gifts_delete_title),
            message = stringResource(Res.string.quotes_delete_message),
            onConfirm = { onAction(GiftListAction.OnDeleteConfirm) },
            onDismiss = { onAction(GiftListAction.OnDeleteDismiss) }
        )
    }
}

// ─── Previews ─────────────────────────────────────────────────────────────────

private val previewGifts = listOf(
    GiftUi(
        itemId = "1",
        title = "Kletterseil",
        addedByName = "Anna",
        priceText = "50,00 €",
        link = "https://example.com/seil",
        isImportant = true,
        participantCount = 2,
        canEdit = false,
        canDelete = false,
        givers = GiftGiversUi(names = listOf("Ben (Du)", "Clara"), shareText = "25,00 €", isIn = true, boughtByName = "Clara", isBoughtByMe = false),
    ),
    GiftUi(
        itemId = "2",
        title = "Kochbuch",
        addedByName = "Ben (Du)",
        priceText = null,
        link = null,
        isImportant = false,
        participantCount = 0,
        canEdit = true,
        canDelete = true,
        givers = GiftGiversUi(names = emptyList(), shareText = null, isIn = false, boughtByName = null, isBoughtByMe = false),
    ),
)

@Preview(showBackground = true)
@Composable
private fun GiftListScreenPreview() {
    SchneaggchatTheme {
        GiftListScreen(
            state = GiftListState(title = "Anna wird 30", birthdayPersonName = "Anna", gifts = previewGifts, isLoading = false),
            onAction = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun GiftListScreenBirthdayPersonPreview() {
    SchneaggchatTheme {
        GiftListScreen(
            state = GiftListState(
                title = "Anna wird 30",
                isBirthdayPerson = true,
                gifts = previewGifts.map { it.copy(givers = null) },
                isLoading = false,
            ),
            onAction = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun GiftListScreenEmptyPreview() {
    SchneaggchatTheme {
        GiftListScreen(state = GiftListState(title = "Anna wird 30", birthdayPersonName = "Anna", isLoading = false), onAction = {})
    }
}
