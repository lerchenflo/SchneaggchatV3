package org.lerchenflo.schneaggchatv3mp.chatextensions.presentation.quotes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.lerchenflo.schneaggchatv3mp.app.theme.LocalFloatingButtonContentColor
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.quotes.QuotePerson
import org.lerchenflo.schneaggchatv3mp.chatextensions.presentation.CenteredMessage
import org.lerchenflo.schneaggchatv3mp.chatextensions.presentation.DeleteEntryDialog
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ActivityTitle
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.TitleMenuItem
import org.lerchenflo.schneaggchatv3mp.sharedUi.horizontalScrollWithMouseWheel
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.about_quote
import schneaggchatv3mp.composeapp.generated.resources.group_extension_not_found
import schneaggchatv3mp.composeapp.generated.resources.quotes_add
import schneaggchatv3mp.composeapp.generated.resources.quotes_delete_message
import schneaggchatv3mp.composeapp.generated.resources.quotes_delete_title
import schneaggchatv3mp.composeapp.generated.resources.quotes_empty
import schneaggchatv3mp.composeapp.generated.resources.quotes_filter_all
import schneaggchatv3mp.composeapp.generated.resources.quotes_random

@Composable
fun QuotesScreenRoot(
    extensionId: String,
    topBarMenuItems: List<TitleMenuItem> = emptyList(),
) {
    val viewModel = koinViewModel<QuotesViewModel> {
        parametersOf(extensionId)
    }
    val state by viewModel.state.collectAsStateWithLifecycle()

    QuotesScreen(
        state = state,
        onAction = viewModel::onAction,
        topBarMenuItems = topBarMenuItems
    )
}

/** Quotes of the chat, newest first, filtered by who said them. A tap on one opens it for editing. */
@Composable
fun QuotesScreen(
    state: QuotesState,
    onAction: (QuotesAction) -> Unit,
    topBarMenuItems: List<TitleMenuItem> = emptyList(),
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        // The app's root Scaffold already pads for system bars and keyboard
        contentWindowInsets = WindowInsets(0),
        topBar = {
            ActivityTitle(
                title = state.title,
                onBackClick = { onAction(QuotesAction.OnBackClick) },
                actions = { if (state.quotes.isNotEmpty()) RandomQuoteButton(onClick = { onAction(QuotesAction.OnRandomClick) }) },
                menuItems = topBarMenuItems
            )
        },
        floatingActionButton = {
            if (!state.isLoading && !state.extensionMissing) {
                ExtendedFloatingActionButton(
                    onClick = { onAction(QuotesAction.OnAddClick) },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text(stringResource(Res.string.quotes_add)) },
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
                state.quotes.isEmpty() -> CenteredMessage(
                    text = stringResource(Res.string.quotes_empty),
                    icon = Icons.Default.FormatQuote
                )
                else -> Column {
                    PersonFilter(
                        people = state.people,
                        selected = state.selectedPerson,
                        onSelect = { onAction(QuotesAction.OnPersonSelect(it)) }
                    )
                    QuoteList(
                        quotes = state.shownQuotes,
                        onQuoteClick = { onAction(QuotesAction.OnQuoteClick(it)) }
                    )
                }
            }
        }
    }

    QuotesDialogs(state = state, onAction = onAction)
}

@Composable
private fun QuotesDialogs(state: QuotesState, onAction: (QuotesAction) -> Unit) {
    state.draft?.let { draft ->
        QuoteEditorDialog(draft = draft, members = state.members, savedName = state.nameOfEditedMember, onAction = onAction)
    }
    if (state.isDeleteDialogVisible) {
        DeleteEntryDialog(
            title = stringResource(Res.string.quotes_delete_title),
            message = stringResource(Res.string.quotes_delete_message),
            onConfirm = { onAction(QuotesAction.OnDeleteConfirm) },
            onDismiss = { onAction(QuotesAction.OnDeleteDismiss) }
        )
    }
    state.randomQuote?.let { quote ->
        RandomQuoteDialog(
            quote = quote,
            hasOthers = state.shownQuotes.size > 1,
            onNextClick = { onAction(QuotesAction.OnRandomClick) },
            onDismiss = { onAction(QuotesAction.OnRandomDismiss) }
        )
    }
}

@Composable
private fun RandomQuoteButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(imageVector = Icons.Default.Shuffle, contentDescription = stringResource(Res.string.quotes_random))
    }
}

@Composable
private fun PersonFilter(
    people: List<QuotedPersonUi>,
    selected: QuotePerson?,
    onSelect: (QuotePerson?) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScrollWithMouseWheel()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterChip(
            selected = selected == null,
            onClick = { onSelect(null) },
            label = { Text(stringResource(Res.string.quotes_filter_all)) }
        )
        people.forEach { person ->
            FilterChip(
                selected = selected == person.person,
                onClick = { onSelect(person.person) },
                label = { Text("${person.name} · ${person.quoteCount}") }
            )
        }
    }
}

@Composable
private fun QuoteList(
    quotes: List<QuoteUi>,
    onQuoteClick: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        // Room for the extended FAB below the last card
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(items = quotes, key = { it.itemId }) { quote ->
            QuoteCard(quote = quote, onClick = { onQuoteClick(quote.itemId) })
        }
    }
}

@Composable
private fun QuoteCard(quote: QuoteUi, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            contentColor = MaterialTheme.colorScheme.onSurface
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = stringResource(Res.string.about_quote, quote.text),
                style = MaterialTheme.typography.bodyLarge,
                fontStyle = FontStyle.Italic
            )
            QuoteSource(quote = quote)
        }
    }
}

/** Who said it, in which situation and when. */
@Composable
internal fun QuoteSource(quote: QuoteUi, horizontalAlignment: Alignment.Horizontal = Alignment.Start) {
    Column(horizontalAlignment = horizontalAlignment) {
        Text(text = quote.personName, style = MaterialTheme.typography.titleSmall)
        if (quote.context != null) {
            Text(
                text = quote.context,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = quote.dateText,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// ─── Previews ─────────────────────────────────────────────────────────────────

internal val previewQuotes = listOf(
    QuoteUi(
        itemId = "1",
        text = "I bin nid z spot, ihr sind z früah.",
        person = QuotePerson.Member("anna"),
        personName = "Anna",
        context = "Skitag",
        dateText = "20.12.2026 09:41",
    ),
    QuoteUi(
        itemId = "2",
        text = "Des goht scho.",
        person = QuotePerson.Named("oma"),
        personName = "Oma",
        context = null,
        dateText = "02.11.2026 18:05",
    ),
)

@Preview(showBackground = true)
@Composable
private fun QuotesScreenPreview() {
    SchneaggchatTheme {
        QuotesScreen(
            state = QuotesState(
                title = "Zitate",
                quotes = previewQuotes,
                people = previewQuotes.map { QuotedPersonUi(it.person, it.personName, quoteCount = 1) },
                isLoading = false,
            ),
            onAction = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun QuotesScreenEmptyPreview() {
    SchneaggchatTheme {
        QuotesScreen(state = QuotesState(title = "Zitate", isLoading = false), onAction = {})
    }
}
