package org.lerchenflo.schneaggchatv3mp.feedback.presentation

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.lerchenflo.taptarget.tapTarget
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.lerchenflo.schneaggchatv3mp.app.theme.LocalFloatingButtonContentColor
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.feedback.domain.FeedbackEntry
import org.lerchenflo.schneaggchatv3mp.feedback.domain.FeedbackMark
import org.lerchenflo.schneaggchatv3mp.feedback.domain.FeedbackSection
import org.lerchenflo.schneaggchatv3mp.feedback.domain.FeedbackStatus
import org.lerchenflo.schneaggchatv3mp.feedback.domain.FeedbackTab
import org.lerchenflo.schneaggchatv3mp.feedback.domain.FeedbackTag
import org.lerchenflo.schneaggchatv3mp.feedback.domain.FeedbackVote
import org.lerchenflo.schneaggchatv3mp.feedback.presentation.uielements.FeedbackCreateDialog
import org.lerchenflo.schneaggchatv3mp.feedback.presentation.uielements.FeedbackDetailDialog
import org.lerchenflo.schneaggchatv3mp.feedback.presentation.uielements.FeedbackEditDialog
import org.lerchenflo.schneaggchatv3mp.feedback.presentation.uielements.FeedbackRow
import org.lerchenflo.schneaggchatv3mp.feedback.presentation.uielements.previewFeedbackEntry
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.CountSegmentedSwitch
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ActivityTitle
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ListSectionHeader
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.featurequiz_title
import schneaggchatv3mp.composeapp.generated.resources.featurequiz_title_with_count
import schneaggchatv3mp.composeapp.generated.resources.feedback_create
import schneaggchatv3mp.composeapp.generated.resources.feedback_empty
import schneaggchatv3mp.composeapp.generated.resources.feedback_filter_all_statuses
import schneaggchatv3mp.composeapp.generated.resources.feedback_filter_all_tags
import schneaggchatv3mp.composeapp.generated.resources.feedback_filter_mine
import schneaggchatv3mp.composeapp.generated.resources.feedback_filter_status
import schneaggchatv3mp.composeapp.generated.resources.feedback_filter_tag
import schneaggchatv3mp.composeapp.generated.resources.feedback_load_error
import schneaggchatv3mp.composeapp.generated.resources.feedback_retry
import schneaggchatv3mp.composeapp.generated.resources.feedback_section_most_liked
import schneaggchatv3mp.composeapp.generated.resources.feedback_section_new
import schneaggchatv3mp.composeapp.generated.resources.feedback_title

@Composable
fun FeedbackScreenRoot(openEntryId: String? = null) {
    val viewModel = koinViewModel<FeedbackViewModel> { parametersOf(openEntryId) }
    val state by viewModel.state.collectAsStateWithLifecycle()

    FeedbackScreen(
        state = state,
        onAction = viewModel::onAction
    )
}

/**
 * Scrolls to [FeedbackState.scrollToEntryId] once the list shows it. Needed because the keyed list
 * keeps its first visible row in place, so a new row above it stays off screen.
 */
@Composable
private fun ScrollToEntryEffect(
    state: FeedbackState,
    listState: LazyListState,
    onAction: (FeedbackAction) -> Unit,
) {
    val listIndex = state.scrollToEntryId
        ?.let { id -> state.visibleEntries.indexOfFirst { it.id == id } }
        ?.takeIf { it >= 0 }
        // The first entry scrolls to the very top, so the "New" header above it shows too
        ?.let { entryIndex -> if (entryIndex == 0) 0 else state.listIndexOf(entryIndex) }
    LaunchedEffect(listIndex) {
        if (listIndex == null) return@LaunchedEffect
        listState.animateScrollToItem(listIndex)
        onAction(FeedbackAction.OnScrolledToEntry)
    }
}

/** Top sort with new and older entries: "New" above the pinned ones, "Most liked" above the rest. */
private val FeedbackState.showsSectionHeaders: Boolean
    get() = pinnedEntryCount in 1 until visibleEntries.size

/** Position of the entry at [entryIndex] of [FeedbackState.visibleEntries] in the list, headers included. */
private fun FeedbackState.listIndexOf(entryIndex: Int): Int = when {
    !showsSectionHeaders -> entryIndex
    entryIndex < pinnedEntryCount -> entryIndex + 1
    else -> entryIndex + 2
}

/**
 * Space below the last entry, so it can be scrolled above the two buttons (quiz and create: 56 dp each,
 * 12 dp between them, 16 dp above and below).
 */
private val EntryListBottomSpace = 156.dp

@Composable
private fun FeedbackEntryList(
    state: FeedbackState,
    listState: LazyListState,
    onAction: (FeedbackAction) -> Unit,
) {
    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = EntryListBottomSpace),
        modifier = Modifier.fillMaxSize()
    ) {
        if (state.showsSectionHeaders) {
            val entries = state.visibleEntries
            sectionHeader(key = "header_new", text = Res.string.feedback_section_new)
            entryRows(entries.subList(0, state.pinnedEntryCount), state, onAction)
            sectionHeader(key = "header_most_liked", text = Res.string.feedback_section_most_liked, hasBarAbove = true)
            entryRows(entries.subList(state.pinnedEntryCount, entries.size), state, onAction)
        } else {
            entryRows(state.visibleEntries, state, onAction)
        }
    }
}

/** [key] must not look like an entry id, the rows use those as keys. [hasBarAbove] splits it from the section before. */
private fun LazyListScope.sectionHeader(key: String, text: StringResource, hasBarAbove: Boolean = false) {
    item(key = key, contentType = "header") {
        Column(modifier = Modifier.animateItem()) {
            if (hasBarAbove) HorizontalDivider(modifier = Modifier.padding(top = 8.dp), thickness = 4.dp)
            ListSectionHeader(text = stringResource(text))
        }
    }
}

private fun LazyListScope.entryRows(
    entries: List<FeedbackEntry>,
    state: FeedbackState,
    onAction: (FeedbackAction) -> Unit,
) {
    itemsIndexed(entries, key = { _, entry -> entry.id }, contentType = { _, _ -> "entry" }) { index, entry ->
        Column(modifier = Modifier.animateItem()) {
            if (index > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
            FeedbackRow(
                entry = entry,
                mark = entry.boardMark(state),
                userNames = state.userNames,
                onClick = { onAction(FeedbackAction.OnEntryClick(entry)) },
                onVoteClick = { vote -> onAction(FeedbackAction.OnVoteClick(entry.id, vote)) },
            )
        }
    }
}

@Composable
fun FeedbackScreen(
    state: FeedbackState,
    onAction: (FeedbackAction) -> Unit,
) {
    val listState = rememberLazyListState()
    ScrollToEntryEffect(state = state, listState = listState, onAction = onAction)

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            ActivityTitle(
                title = stringResource(Res.string.feedback_title),
                onBackClick = { onAction(FeedbackAction.OnBackClick) }
            )

            HorizontalDivider()

            CountSegmentedSwitch(
                options = FeedbackTab.entries,
                selected = state.selectedTab,
                label = { stringResource(it.labelRes()) },
                count = { tab -> if (state.isLoading) null else state.tabCounts[tab] ?: 0 },
                badge = { tab -> state.tabBadges[tab]?.takeIf { it > 0 } },
                onSelect = { onAction(FeedbackAction.OnTabSelected(it)) },
                // Four labels with counts: the check icon would not fit on a phone
                showLeadingIcon = false,
                optionModifier = { tab ->
                    if (tab == FeedbackTab.REQUESTS) Modifier.tapTarget("feedback_requests_tab") else Modifier
                },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )

            if (state.selectedTab == FeedbackTab.GAMES) {
                GamesSectionChips(state = state, onAction = onAction)
            }

            FilterBar(state = state, onAction = onAction)

            // weight: the list takes what is left below the title, switch and chips. fillMaxWidth so
            // the centered spinner and messages sit in the middle, not at the left edge
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when {
                    state.isLoading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))

                    state.loadFailed -> CenteredMessage(text = stringResource(Res.string.feedback_load_error)) {
                        Button(onClick = { onAction(FeedbackAction.OnRetryClick) }) {
                            Text(stringResource(Res.string.feedback_retry))
                        }
                    }

                    state.visibleEntries.isEmpty() -> CenteredMessage(text = stringResource(Res.string.feedback_empty))

                    else -> FeedbackEntryList(state = state, listState = listState, onAction = onAction)
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        ) {
            // Always shown: the quiz plays from the stored board, and the tour points at it
            ExtendedFloatingActionButton(
                onClick = { onAction(FeedbackAction.OnFeatureQuizClick) },
                icon = { Icon(Icons.Default.Psychology, contentDescription = null) },
                text = {
                    Text(
                        if (state.unvotedFeatureCount > 0) {
                            stringResource(Res.string.featurequiz_title_with_count, state.unvotedFeatureCount)
                        } else {
                            stringResource(Res.string.featurequiz_title)
                        }
                    )
                },
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.tapTarget("feedback_feature_quiz_button")
            )

            if (!state.isLoading && !state.loadFailed) {
                ExtendedFloatingActionButton(
                    onClick = { onAction(FeedbackAction.OnCreateClick) },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text(stringResource(Res.string.feedback_create)) },
                    contentColor = LocalFloatingButtonContentColor.current,
                    modifier = Modifier.tapTarget("feedback_create_button")
                )
            }
        }
    }

    state.detail?.let { detail ->
        FeedbackDetailDialog(
            detailState = detail,
            viewerIsAdmin = state.viewerIsAdmin,
            userNames = state.userNames,
            onAction = onAction,
        )
        // On top of the detail dialog; opens only once the details are loaded
        val loadedDetail = detail.detail
        if (detail.isEditDialogOpen && loadedDetail != null) {
            FeedbackEditDialog(
                detail = loadedDetail,
                isSubmitting = detail.isSavingEdit,
                onSubmit = { onAction(FeedbackAction.OnEditEntrySubmit(it)) },
                onDismiss = { onAction(FeedbackAction.OnEditEntryDismiss) },
            )
        }
    }

    if (state.isCreateDialogOpen) {
        FeedbackCreateDialog(
            initialType = state.section.createType,
            isSubmitting = state.isCreating,
            onSubmit = { onAction(FeedbackAction.OnCreateSubmit(it)) },
            onDismiss = { onAction(FeedbackAction.OnCreateDismiss) },
            // From the Games tab the new entry should land there again
            initialTags = if (state.selectedTab == FeedbackTab.GAMES) listOf(FeedbackTag.GAMES) else emptyList(),
        )
    }
}

/**
 * New / Updated label of a row: news since the last visit, and own entries younger than two days
 * (pinned on top in the Top sort) count as new too.
 */
private fun FeedbackEntry.boardMark(state: FeedbackState): FeedbackMark? =
    state.tabLastSeenBeforeVisit?.let { lastSeen -> markSince(lastSeen.getValue(FeedbackTab.of(this))) }
        ?: FeedbackMark.NEW.takeIf { state.sort == FeedbackSort.TOP && isPinned(state.nowMillis) }

/** Order of the chips on the Games tab. */
private val GAMES_SECTIONS = listOf(FeedbackSection.IMPLEMENTED, FeedbackSection.REQUESTS, FeedbackSection.BUGS)

/** Single-choice chips of the Games tab: implemented games, game wishes or game bugs. */
@Composable
private fun GamesSectionChips(
    state: FeedbackState,
    onAction: (FeedbackAction) -> Unit,
) {
    Row(
        modifier = Modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        GAMES_SECTIONS.forEach { section ->
            val label = stringResource(section.labelRes())
            val count = state.gamesSectionCounts[section]
            FilterChip(
                selected = section == state.gamesSection,
                onClick = { onAction(FeedbackAction.OnGamesSectionSelected(section)) },
                label = { Text(if (state.isLoading || count == null) label else "$label ($count)") },
            )
        }
    }
}

/**
 * GitHub-like row of dropdown filters: sort, status (not on Implemented), tag (not on Games, where
 * every entry is tagged GAMES), and "mine".
 */
@Composable
private fun FilterBar(
    state: FeedbackState,
    onAction: (FeedbackAction) -> Unit,
) {
    Row(
        modifier = Modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DropdownFilterChip(
            options = FeedbackSort.entries,
            selected = state.sort,
            // Always a sort, so the chip always looks selected
            isActive = true,
            chipLabel = { stringResource(state.sort.labelRes()) },
            optionLabel = { stringResource(it.labelRes()) },
            leadingIcon = { Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) },
            onSelect = { it?.let { sort -> onAction(FeedbackAction.OnSortSelected(sort)) } },
        )

        if (state.section.filterStatuses.isNotEmpty()) {
            DropdownFilterChip(
                options = state.section.filterStatuses,
                selected = state.statusFilter,
                isActive = state.statusFilter != null,
                chipLabel = { it?.let { status -> stringResource(status.labelRes()) } ?: stringResource(Res.string.feedback_filter_status) },
                optionLabel = { stringResource(it.labelRes()) },
                allLabel = stringResource(Res.string.feedback_filter_all_statuses),
                onSelect = { onAction(FeedbackAction.OnStatusFilterSelected(it)) },
            )
        }

        if (state.selectedTab != FeedbackTab.GAMES) {
            DropdownFilterChip(
                options = state.tagFilterOptions,
                selected = state.activeTagFilter,
                isActive = state.activeTagFilter != null,
                chipLabel = { it?.let { filter -> stringResource(filter.labelRes()) } ?: stringResource(Res.string.feedback_filter_tag) },
                optionLabel = { stringResource(it.labelRes()) },
                allLabel = stringResource(Res.string.feedback_filter_all_tags),
                onSelect = { onAction(FeedbackAction.OnTagFilterSelected(it)) },
            )
        }

        FilterChip(
            selected = state.onlyMine,
            onClick = { onAction(FeedbackAction.OnOnlyMineToggle) },
            label = { Text(stringResource(Res.string.feedback_filter_mine)) },
        )
    }
}

/**
 * Filter chip that opens a menu of [options]. With [allLabel] the menu starts with an entry that
 * clears the filter (selects null). The current choice is marked with a check.
 */
@Composable
private fun <T : Any> DropdownFilterChip(
    options: List<T>,
    selected: T?,
    isActive: Boolean,
    chipLabel: @Composable (T?) -> String,
    optionLabel: @Composable (T) -> String,
    onSelect: (T?) -> Unit,
    allLabel: String? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
) {
    var menuOpen by remember { mutableStateOf(false) }

    Box {
        FilterChip(
            selected = isActive,
            onClick = { menuOpen = true },
            label = { Text(chipLabel(selected)) },
            leadingIcon = leadingIcon,
            trailingIcon = { Icon(Icons.Default.ArrowDropDown, contentDescription = null) },
        )
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            allLabel?.let { label ->
                DropdownMenuItem(
                    text = { Text(label) },
                    trailingIcon = { if (selected == null) Icon(Icons.Default.Check, contentDescription = null) },
                    onClick = {
                        menuOpen = false
                        onSelect(null)
                    }
                )
            }
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(optionLabel(option)) },
                    trailingIcon = { if (option == selected) Icon(Icons.Default.Check, contentDescription = null) },
                    onClick = {
                        menuOpen = false
                        onSelect(option)
                    }
                )
            }
        }
    }
}

@Composable
private fun CenteredMessage(
    text: String,
    action: (@Composable () -> Unit)? = null,
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
        action?.invoke()
    }
}

@Preview
@Composable
private fun FeedbackScreenPreview() {
    val now = 1_798_000_000_000L
    val lastWeek = now - 7 * 24 * 60 * 60 * 1000L
    val new = listOf("Send several photos as one album" to 2, "Mute a group until tomorrow" to 0).mapIndexed { index, (title, upvotes) ->
        previewFeedbackEntry.copy(
            id = "new_$index",
            title = title,
            status = FeedbackStatus.REQUESTED,
            upvotes = upvotes,
            downvotes = 0,
            myVote = FeedbackVote.NONE,
            commentCount = index,
            latestDevComment = null,
            createdAt = now,
        )
    }
    val liked = listOf(
        "Share your live location" to 30,
        "Dark mode for the map" to 24,
        "Search inside a chat" to 17,
        "Repeat an event every week" to 11,
        "More reactions" to 8,
        "Bigger text in chats" to 5,
    ).mapIndexed { index, (title, upvotes) ->
        previewFeedbackEntry.copy(
            id = "liked_$index",
            title = title,
            status = if (index == 0) FeedbackStatus.PLANNED else FeedbackStatus.REQUESTED,
            upvotes = upvotes,
            latestDevComment = previewFeedbackEntry.latestDevComment.takeIf { index == 0 },
            isPremium = index == 0,
            createdAt = lastWeek,
        )
    }
    SchneaggchatTheme {
        FeedbackScreen(
            state = FeedbackState(
                entries = new + liked,
                visibleEntries = new + liked,
                pinnedEntryCount = new.size,
                tabCounts = mapOf(FeedbackTab.REQUESTS to new.size + liked.size),
                isLoading = false,
                nowMillis = now,
                tabLastSeenBeforeVisit = FeedbackTab.entries.associateWith { lastWeek },
            ),
            onAction = {}
        )
    }
}
