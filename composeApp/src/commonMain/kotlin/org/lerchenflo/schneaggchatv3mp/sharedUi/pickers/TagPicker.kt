@file:OptIn(ExperimentalLayoutApi::class)

package org.lerchenflo.schneaggchatv3mp.sharedUi.pickers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Badge
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.settings.domain.LanguageSetting
import org.lerchenflo.schneaggchatv3mp.sharedUi.badges.label
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ActivityTitle
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.currentAppLanguage
import org.lerchenflo.schneaggchatv3mp.tags.domain.Tag
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagCategoryGroup
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagPickerContent
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagSuggestion
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.about_me_search_hint
import schneaggchatv3mp.composeapp.generated.resources.tag_picker_all_groups
import schneaggchatv3mp.composeapp.generated.resources.tag_picker_clear_search
import schneaggchatv3mp.composeapp.generated.resources.tag_picker_create
import schneaggchatv3mp.composeapp.generated.resources.tag_picker_for_you
import schneaggchatv3mp.composeapp.generated.resources.tag_picker_no_results
import schneaggchatv3mp.composeapp.generated.resources.tag_picker_own_tag
import schneaggchatv3mp.composeapp.generated.resources.tag_picker_whole_group

/**
 * The full-screen tag picker (user, 2026-12-03: its own screen with one tab per group). Search on
 * top, then "for you" and the groups as scrollable tabs, the open tab's tags as chips below; while
 * searching, the matches of every group show instead. Selected tags are checked (with their level).
 * Back closes it; whatever was picked is already saved by the caller.
 *
 * [onCreateClick] set: an own tag can be added ("Eigenes Tag" at the end of a group, "Add X" in a
 * search); it gets the open group's id, null from a search. [groupHint] shows above a group's chips.
 * [header] shows under the title (e.g. the active filters), [bottomBar] below the chips (e.g. apply).
 * [showCounts]: friend counts on the quick picks. [emptyText] shows when there is nothing to pick.
 * A group for which [hasGroupContent] is true shows [groupContent] instead of its chips.
 */
@Composable
fun TagPicker(
    content: TagPickerContent,
    title: String,
    quickPicksTitle: String,
    onQueryChange: (String) -> Unit,
    onGroupSelect: (groupId: String?) -> Unit,
    onTagClick: (Tag) -> Unit,
    onDismiss: () -> Unit,
    onCreateClick: ((groupId: String?) -> Unit)? = null,
    groupHint: String? = null,
    header: (@Composable () -> Unit)? = null,
    bottomBar: (@Composable () -> Unit)? = null,
    showCounts: Boolean = true,
    emptyText: String? = null,
    hasGroupContent: (TagCategoryGroup) -> Boolean = { false },
    groupContent: @Composable (TagCategoryGroup) -> Unit = {},
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(modifier = Modifier.fillMaxSize()) {
                ActivityTitle(title = title, onBackClick = onDismiss)
                header?.invoke()
                SearchField(query = content.query, onQueryChange = onQueryChange)
                if (!content.isSearch) {
                    GroupTabs(content = content, onGroupSelect = onGroupSelect)
                }
                // A new tab or a new search starts at the top
                key(content.selectedGroupId, content.isSearch) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        val selectedGroup = content.selectedGroup
                        when {
                            content.isSearch -> SearchResults(content, onTagClick, onCreateClick)
                            selectedGroup == null -> ForYou(content, quickPicksTitle, showCounts, emptyText, onTagClick, onGroupSelect)
                            hasGroupContent(selectedGroup) -> groupContent(selectedGroup)
                            else -> GroupChips(selectedGroup, groupHint, onTagClick, onCreateClick)
                        }
                    }
                }
                bottomBar?.invoke()
            }
        }
    }
}

@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = { Text(text = stringResource(Res.string.about_me_search_hint)) },
        leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = null) },
        trailingIcon = if (query.isEmpty()) null else {
            {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = stringResource(Res.string.tag_picker_clear_search))
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(28.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
    )
}

/** "For you" first, then every group; a group's number is how many of its tags are selected. */
@Composable
private fun GroupTabs(content: TagPickerContent, onGroupSelect: (String?) -> Unit) {
    val language = currentAppLanguage()
    val selectedIndex = content.groups.indexOfFirst { it.category.id == content.selectedGroupId } + 1
    PrimaryScrollableTabRow(selectedTabIndex = selectedIndex, edgePadding = 8.dp) {
        Tab(
            selected = content.selectedGroupId == null,
            onClick = { onGroupSelect(null) },
            text = { Text(text = stringResource(Res.string.tag_picker_for_you)) },
        )
        content.groups.forEach { group ->
            Tab(
                selected = group.category.id == content.selectedGroupId,
                onClick = { onGroupSelect(group.category.id) },
                text = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = group.category.names.nameFor(language))
                        if (group.selectedCount > 0) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Badge { Text(text = group.selectedCount.toString()) }
                        }
                    }
                },
            )
        }
    }
}

@Composable
private fun ForYou(
    content: TagPickerContent,
    quickPicksTitle: String,
    showCounts: Boolean,
    emptyText: String?,
    onTagClick: (Tag) -> Unit,
    onGroupSelect: (String?) -> Unit,
) {
    val language = currentAppLanguage()
    if (content.groups.isEmpty() && emptyText != null) {
        Text(text = emptyText, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    if (content.quickPicks.isNotEmpty()) {
        SectionLabel(text = quickPicksTitle)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            content.quickPicks.forEach { option ->
                TagChip(option = option, language = language, onClick = { onTagClick(option.tag) }, suffix = option.friendCount.takeIf { showCounts }?.toString())
            }
        }
    }
    if (content.groups.isNotEmpty()) {
        SectionLabel(text = stringResource(Res.string.tag_picker_all_groups))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            content.groups.forEach { group ->
                AssistChip(
                    onClick = { onGroupSelect(group.category.id) },
                    label = { Text(text = group.category.names.nameFor(language)) },
                )
            }
        }
    }
}

@Composable
private fun GroupChips(
    group: TagCategoryGroup,
    hint: String?,
    onTagClick: (Tag) -> Unit,
    onCreateClick: ((String?) -> Unit)?,
) {
    val language = currentAppLanguage()
    if (hint != null) {
        Text(text = hint, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        group.categoryOption?.let { WholeGroupChip(group = group, option = it, language = language, onTagClick = onTagClick) }
        group.entries.forEach { option -> TagChip(option = option, language = language, onClick = { onTagClick(option.tag) }) }
        // Only where users may add tags (never relationship, looking for or gender)
        if (onCreateClick != null && group.category.group?.userCreatable != false) {
            AddOwnChip(text = stringResource(Res.string.tag_picker_own_tag), onClick = { onCreateClick(group.category.id) })
        }
    }
}

@Composable
private fun SearchResults(
    content: TagPickerContent,
    onTagClick: (Tag) -> Unit,
    onCreateClick: ((String?) -> Unit)?,
) {
    val language = currentAppLanguage()
    val query = content.query.trim()
    if (content.searchResults.isEmpty()) {
        Text(
            text = stringResource(Res.string.tag_picker_no_results, query),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 16.dp)
        )
    }
    content.searchResults.forEach { group ->
        SectionLabel(text = highlighted(group.category.names.nameFor(language), query, MaterialTheme.colorScheme.primary), muted = true)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            group.categoryOption?.let { WholeGroupChip(group = group, option = it, language = language, onTagClick = onTagClick) }
            group.entries.forEach { option -> TagChip(option = option, language = language, onClick = { onTagClick(option.tag) }, query = query) }
        }
    }
    if (content.canCreate && onCreateClick != null) {
        AddOwnChip(text = stringResource(Res.string.tag_picker_create, query), onClick = { onCreateClick(null) })
    }
}

/** A tag; selected ones are checked and show their level, [suffix] adds e.g. a friend count. */
@Composable
private fun TagChip(
    option: TagSuggestion,
    language: LanguageSetting,
    onClick: () -> Unit,
    query: String = "",
    suffix: String? = null,
) {
    val extra = listOfNotNull(option.level?.takeIf { option.selected }?.label(), suffix)
    FilterChip(
        selected = option.selected,
        onClick = onClick,
        label = {
            Text(text = buildAnnotatedString {
                append(highlighted(option.tag.names.nameFor(language), query, MaterialTheme.colorScheme.primary))
                if (extra.isNotEmpty()) {
                    withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurfaceVariant)) { append(" · " + extra.joinToString(" · ")) }
                }
            })
        },
        leadingIcon = if (option.selected) {
            { Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }
        } else null,
    )
}

/** Picks the whole group (filters only): everyone with any tag in it. */
@Composable
private fun WholeGroupChip(group: TagCategoryGroup, option: TagSuggestion, language: LanguageSetting, onTagClick: (Tag) -> Unit) {
    FilterChip(
        selected = option.selected,
        onClick = { onTagClick(group.category) },
        label = { Text(text = stringResource(Res.string.tag_picker_whole_group, group.category.names.nameFor(language))) },
        leadingIcon = { Icon(imageVector = if (option.selected) Icons.Default.Check else Icons.Default.DoneAll, contentDescription = null, modifier = Modifier.size(18.dp)) },
    )
}

@Composable
private fun AddOwnChip(text: String, onClick: () -> Unit) {
    AssistChip(
        onClick = onClick,
        label = { Text(text = text) },
        leadingIcon = { Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(AssistChipDefaults.IconSize)) },
    )
}

@Composable
private fun SectionLabel(text: String, muted: Boolean = false) = SectionLabel(text = AnnotatedString(text), muted = muted)

@Composable
private fun SectionLabel(text: AnnotatedString, muted: Boolean = false) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = if (muted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 8.dp)
    )
}

/** [name] with the first match of [query] in bold [color] (case-insensitive). */
private fun highlighted(name: String, query: String, color: Color): AnnotatedString = buildAnnotatedString {
    val start = if (query.isBlank()) -1 else name.lowercase().indexOf(query.lowercase())
    if (start < 0) {
        append(name)
        return@buildAnnotatedString
    }
    append(name.substring(0, start))
    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = color)) { append(name.substring(start, start + query.length)) }
    append(name.substring(start + query.length))
}
