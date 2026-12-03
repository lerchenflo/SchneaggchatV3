package org.lerchenflo.schneaggchatv3mp.sharedUi.pickers

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.tags.domain.Tag
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagCategoryGroup
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagSuggestion
import org.lerchenflo.schneaggchatv3mp.settings.domain.LanguageSetting
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.currentAppLanguage
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.tag_category_collapse
import schneaggchatv3mp.composeapp.generated.resources.tag_category_expand
import schneaggchatv3mp.composeapp.generated.resources.about_me_friend_count

/**
 * Tag picker list with collapsible categories (user, 2026-12-01): an open block of [topEntries]
 * under [topTitle] (the friends' tags), then one row per category, closed until tapped.
 * [expandAll] opens every category (while searching). With [onCategorySelect] the category name
 * picks the whole category and only the arrow opens it; without it the whole row opens it.
 * [showCount] shows each option's friend count when it is above 0.
 */
@Composable
fun TagCategoryList(
    groups: List<TagCategoryGroup>,
    onSelect: (Tag) -> Unit,
    modifier: Modifier = Modifier,
    topTitle: String? = null,
    topEntries: List<TagSuggestion> = emptyList(),
    expandAll: Boolean = false,
    onCategorySelect: ((Tag) -> Unit)? = null,
    showCount: Boolean = true,
) {
    val language = currentAppLanguage()
    // Which categories are open is view state like a scroll position; it ends with the picker
    var expandedIds by remember { mutableStateOf(emptySet<String>()) }

    LazyColumn(modifier = modifier) {
        if (topEntries.isNotEmpty()) {
            if (topTitle != null) {
                item(key = "top_title") {
                    Text(
                        text = topTitle,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
            }
            items(topEntries, key = { "top_${it.tag.id}" }) { option ->
                OptionRow(option = option, language = language, showCount = showCount, indented = false, onClick = { onSelect(option.tag) })
            }
            item(key = "top_divider") { HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp)) }
        }

        groups.forEach { group ->
            val categoryId = group.category.id
            val expanded = expandAll || categoryId in expandedIds
            item(key = "category_$categoryId") {
                CategoryRow(
                    group = group,
                    language = language,
                    showCount = showCount,
                    expanded = expanded,
                    // While searching every category is open, so there is nothing to toggle
                    onToggle = if (expandAll) null else {
                        { expandedIds = if (expanded) expandedIds - categoryId else expandedIds + categoryId }
                    },
                    onSelect = onCategorySelect?.let { select -> { select(group.category) } },
                )
            }
            if (expanded) {
                items(group.entries, key = { "${categoryId}_${it.tag.id}" }) { option ->
                    OptionRow(option = option, language = language, showCount = showCount, indented = true, onClick = { onSelect(option.tag) })
                }
            }
        }
    }
}

/** A category: [onSelect] null = the whole row toggles; else the name picks it and the arrow toggles. */
@Composable
private fun CategoryRow(
    group: TagCategoryGroup,
    language: LanguageSetting,
    showCount: Boolean,
    expanded: Boolean,
    onToggle: (() -> Unit)?,
    onSelect: (() -> Unit)?,
) {
    val toggle = onToggle?.takeIf { group.entries.isNotEmpty() }
    val rowClick = onSelect ?: toggle
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (rowClick != null) Modifier.clickable(onClick = rowClick) else Modifier)
            .padding(vertical = 4.dp)
    ) {
        Text(
            text = group.category.names.nameFor(language),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f).padding(vertical = 8.dp)
        )
        group.categoryOption?.let { FriendCount(it, showCount) }
        if (toggle != null) {
            IconButton(onClick = toggle) {
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = stringResource(if (expanded) Res.string.tag_category_collapse else Res.string.tag_category_expand),
                )
            }
        }
    }
}

@Composable
private fun OptionRow(
    option: TagSuggestion,
    language: LanguageSetting,
    showCount: Boolean,
    indented: Boolean,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = if (indented) 16.dp else 0.dp, top = 12.dp, bottom = 12.dp)
    ) {
        Text(
            text = option.tag.names.nameFor(language),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f)
        )
        FriendCount(option, showCount)
    }
}

@Composable
private fun FriendCount(option: TagSuggestion, showCount: Boolean) {
    if (showCount && option.friendCount > 0) {
        Text(
            text = stringResource(Res.string.about_me_friend_count, option.friendCount),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
