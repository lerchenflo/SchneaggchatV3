@file:OptIn(ExperimentalLayoutApi::class)

package org.lerchenflo.schneaggchatv3mp.sharedUi.pickers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.settings.domain.LanguageSetting
import org.lerchenflo.schneaggchatv3mp.sharedUi.badges.label
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ActivityTitle
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.currentAppLanguage
import org.lerchenflo.schneaggchatv3mp.tags.domain.Tag
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagBranch
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagCategoryGroup
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagNames
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagPickerContent
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagSelection
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagSuggestion
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.about_me_search_hint
import schneaggchatv3mp.composeapp.generated.resources.tag_picker_all_groups
import schneaggchatv3mp.composeapp.generated.resources.tag_picker_clear_search
import schneaggchatv3mp.composeapp.generated.resources.tag_picker_create
import schneaggchatv3mp.composeapp.generated.resources.tag_picker_no_results
import schneaggchatv3mp.composeapp.generated.resources.tag_picker_one_answer
import schneaggchatv3mp.composeapp.generated.resources.tag_picker_own_tag
import schneaggchatv3mp.composeapp.generated.resources.tag_picker_tag_count
import schneaggchatv3mp.composeapp.generated.resources.tag_picker_whole_branch
import schneaggchatv3mp.composeapp.generated.resources.tag_picker_whole_group

/**
 * The full-screen tag picker (user, 2026-12-06: mock-up "start like A, group like D"). Search on
 * top; the start page shows the quick picks and every group as a tile, a tapped tile opens the
 * group: its tags as chips, a big group split into branch sections. While searching, the matches
 * of every group show instead. Selected tags are checked (with their level). Back from a group
 * returns to the start page, back from there closes it; whatever was picked is already saved by
 * the caller.
 *
 * [onCreateClick] set: an own tag can be added ("Eigenes Tag" at the end of a group or branch,
 * "Add X" in a search); it gets the id of that group or branch as the parent, null from a search. [groupHint] shows above a group's chips.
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
    onCreateClick: ((parentId: String?) -> Unit)? = null,
    groupHint: String? = null,
    header: (@Composable () -> Unit)? = null,
    bottomBar: (@Composable () -> Unit)? = null,
    showCounts: Boolean = true,
    emptyText: String? = null,
    hasGroupContent: (TagCategoryGroup) -> Boolean = { false },
    groupContent: @Composable (TagCategoryGroup) -> Unit = {},
) {
    val openGroup = content.selectedGroup?.takeIf { !content.isSearch }
    // Back leaves an open group first, then the picker
    val onBack = { if (openGroup != null) onGroupSelect(null) else onDismiss() }
    Dialog(onDismissRequest = onBack, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(modifier = Modifier.fillMaxSize()) {
                ActivityTitle(title = openGroup?.category?.names?.nameFor(currentAppLanguage()) ?: title, onBackClick = onBack)
                header?.invoke()
                SearchField(query = content.query, onQueryChange = onQueryChange)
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
                            selectedGroup == null -> StartPage(content, quickPicksTitle, showCounts, emptyText, onTagClick, onGroupSelect)
                            hasGroupContent(selectedGroup) -> groupContent(selectedGroup)
                            else -> GroupPage(selectedGroup, groupHint, onTagClick, onCreateClick)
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
/** Quick picks, then every group as a tile. */
@Composable
private fun StartPage(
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
        GroupTiles(groups = content.groups, onGroupSelect = onGroupSelect)
    }
}

private const val TILES_PER_ROW = 3

@Composable
private fun GroupTiles(groups: List<TagCategoryGroup>, onGroupSelect: (String?) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        groups.chunked(TILES_PER_ROW).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.height(IntrinsicSize.Min)) {
                row.forEach { group ->
                    GroupTile(group = group, onClick = { onGroupSelect(group.category.id) }, modifier = Modifier.weight(1f).fillMaxHeight())
                }
                // A short last row keeps the tile width
                repeat(TILES_PER_ROW - row.size) { Spacer(modifier = Modifier.weight(1f)) }
            }
        }
    }
}

/** A group: its name, how many tags it offers ("one answer" for a one-choice group) and how many are picked. */
@Composable
private fun GroupTile(group: TagCategoryGroup, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val language = currentAppLanguage()
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = modifier.heightIn(min = 76.dp),
    ) {
        Box(modifier = Modifier.fillMaxSize().padding(10.dp)) {
            Column(verticalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxSize().padding(end = if (group.selectedCount > 0) 20.dp else 0.dp)) {
                Column {
                    Text(text = group.category.names.nameFor(language), style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    GermanTagHint(names = group.category.names, language = language)
                }
                Text(
                    text = if (group.category.group?.selection == TagSelection.ONE) {
                        stringResource(Res.string.tag_picker_one_answer)
                    } else {
                        pluralStringResource(Res.plurals.tag_picker_tag_count, group.entries.size, group.entries.size)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (group.selectedCount > 0) {
                Badge(modifier = Modifier.align(Alignment.TopEnd)) { Text(text = group.selectedCount.toString()) }
            }
        }
    }
}

/** An open group: "whole group", its loose tags, then one section per branch. */
@Composable
private fun GroupPage(
    group: TagCategoryGroup,
    hint: String?,
    onTagClick: (Tag) -> Unit,
    onCreateClick: ((String?) -> Unit)?,
) {
    val language = currentAppLanguage()
    // Only where users may add tags (never relationship, looking for or gender)
    val canCreate = onCreateClick != null && group.category.group?.userCreatable != false
    if (hint != null) {
        Text(text = hint, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    val hasLooseRow = group.categoryOption != null || group.looseEntries.isNotEmpty() || group.branches.isEmpty()
    if (hasLooseRow) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            group.categoryOption?.let { WholeChip(tag = group.category, option = it, label = Res.string.tag_picker_whole_group, language = language, onTagClick = onTagClick) }
            group.looseEntries.forEach { option -> TagChip(option = option, language = language, onClick = { onTagClick(option.tag) }) }
            if (canCreate && (group.looseEntries.isNotEmpty() || group.branches.isEmpty())) {
                AddOwnChip(text = stringResource(Res.string.tag_picker_own_tag), onClick = { onCreateClick.invoke(group.category.id) })
            }
        }
    }
    group.branches.forEach { branch ->
        BranchSection(
            branch = branch,
            language = language,
            onTagClick = onTagClick,
            onCreateClick = if (canCreate) onCreateClick else null,
        )
    }
}

/** A branch: its name with the picked count and "all of it", then its tags. */
@Composable
private fun BranchSection(
    branch: TagBranch,
    language: LanguageSetting,
    onTagClick: (Tag) -> Unit,
    onCreateClick: ((String?) -> Unit)?,
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
        Column {
            Text(text = branch.branch.names.nameFor(language), style = MaterialTheme.typography.titleSmall)
            GermanTagHint(names = branch.branch.names, language = language)
        }
        if (branch.selectedCount > 0) {
            Spacer(modifier = Modifier.width(6.dp))
            Badge { Text(text = branch.selectedCount.toString()) }
        }
        Spacer(modifier = Modifier.weight(1f))
        branch.branchOption?.let {
            WholeChip(tag = branch.branch, option = it, label = Res.string.tag_picker_whole_branch, language = language, onTagClick = onTagClick)
        }
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        branch.entries.forEach { option -> TagChip(option = option, language = language, onClick = { onTagClick(option.tag) }) }
        if (onCreateClick != null) {
            AddOwnChip(text = stringResource(Res.string.tag_picker_own_tag), onClick = { onCreateClick(branch.branch.id) })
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
        Column {
            SectionLabel(text = highlighted(group.category.names.nameFor(language), query, MaterialTheme.colorScheme.primary), muted = true)
            GermanTagHint(names = group.category.names, language = language, query = query)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            group.categoryOption?.let { WholeChip(tag = group.category, option = it, label = Res.string.tag_picker_whole_group, language = language, onTagClick = onTagClick) }
            // A tag in a branch names it: "Skiing · Winter sports"
            group.entries.forEach { option ->
                TagChip(
                    option = option,
                    language = language,
                    onClick = { onTagClick(option.tag) },
                    query = query,
                    suffix = group.branchOf(option.tag.id)?.names?.nameFor(language),
                )
            }
        }
    }
    if (content.canCreate && onCreateClick != null) {
        AddOwnChip(text = stringResource(Res.string.tag_picker_create, query), onClick = { onCreateClick(null) })
    }
}

/** A tag; selected ones are checked and show their level, [suffix] adds e.g. a friend count. In Vori its German name is below. */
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
            // The padding only shows on two-line chips, one line fits the chip's minimum height
            Column(modifier = Modifier.padding(vertical = 2.dp)) {
                Text(text = buildAnnotatedString {
                    append(highlighted(option.tag.names.nameFor(language), query, MaterialTheme.colorScheme.primary))
                    if (extra.isNotEmpty()) {
                        withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurfaceVariant)) { append(" · " + extra.joinToString(" · ")) }
                    }
                })
                GermanTagHint(names = option.tag.names, language = language, query = query, color = LocalContentColor.current)
            }
        },
        leadingIcon = if (option.selected) {
            { Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }
        } else null,
    )
}

/**
 * The German name in small text, for below a Vori tag name. Shows nothing in other languages or
 * when both names are the same. The match of [query] is highlighted.
 */
@Composable
internal fun GermanTagHint(
    names: TagNames,
    language: LanguageSetting,
    modifier: Modifier = Modifier,
    query: String = "",
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    val german = names.germanHintFor(language) ?: return
    Text(
        text = highlighted(german, query, MaterialTheme.colorScheme.primary),
        style = MaterialTheme.typography.labelSmall,
        color = color,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

/** Picks a whole group (filters only) or branch: everything below it. */
@Composable
private fun WholeChip(tag: Tag, option: TagSuggestion, label: StringResource, language: LanguageSetting, onTagClick: (Tag) -> Unit) {
    FilterChip(
        selected = option.selected,
        onClick = { onTagClick(tag) },
        label = { Text(text = stringResource(label, tag.names.nameFor(language))) },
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
