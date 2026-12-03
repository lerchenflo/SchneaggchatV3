@file:OptIn(ExperimentalLayoutApi::class)

package org.lerchenflo.schneaggchatv3mp.sharedUi.pickers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.settings.domain.LanguageSetting
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.currentAppLanguage
import org.lerchenflo.schneaggchatv3mp.tags.domain.Tag
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagPickerContent
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.chat_tag_filter_clear
import schneaggchatv3mp.composeapp.generated.resources.chat_tag_filter_title
import schneaggchatv3mp.composeapp.generated.resources.tag_filter_and
import schneaggchatv3mp.composeapp.generated.resources.tag_filter_group_hint
import schneaggchatv3mp.composeapp.generated.resources.tag_filter_or
import schneaggchatv3mp.composeapp.generated.resources.tag_filter_remove

/**
 * The active tag filters (user, 2026-12-03), each removable, and below them what they find
 * when there is more than one: "(Fußball or Tennis) and Weiblich". [groups]: one list per tag
 * group, as [org.lerchenflo.schneaggchatv3mp.tags.domain.tagFilterGroups] builds them.
 */
@Composable
fun TagFilterSummary(
    groups: List<List<Tag>>,
    onRemove: (tagId: String) -> Unit,
    modifier: Modifier = Modifier,
    /** Shown first in the same row, e.g. the chip that opens the filter. */
    leading: (@Composable () -> Unit)? = null,
) {
    if (groups.isEmpty() && leading == null) return
    val language = currentAppLanguage()
    Column(modifier = modifier) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            leading?.invoke()
            groups.flatten().forEach { tag ->
                InputChip(
                    selected = true,
                    onClick = { onRemove(tag.id) },
                    label = { Text(text = tag.names.nameFor(language)) },
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(Res.string.tag_filter_remove, tag.names.nameFor(language)),
                            modifier = Modifier.size(18.dp)
                        )
                    },
                )
            }
        }
        if (groups.flatten().size > 1) {
            Text(
                text = filterRule(groups, language),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** "(A or B) and C": the tags of one group joined with "or", the groups with "and". */
@Composable
private fun filterRule(groups: List<List<Tag>>, language: LanguageSetting): String {
    val or = stringResource(Res.string.tag_filter_or)
    val and = stringResource(Res.string.tag_filter_and)
    return groups.joinToString(separator = " $and ") { group ->
        val names = group.joinToString(separator = " $or ") { it.names.nameFor(language) }
        if (group.size > 1 && groups.size > 1) "($names)" else names
    }
}

/**
 * The full-screen picker as a tag filter: chips toggle a filter (several at once, a whole group
 * too), the active ones show on top with "remove all", and [applyText] closes it.
 */
@Composable
fun TagFilterPicker(
    content: TagPickerContent,
    filterGroups: List<List<Tag>>,
    quickPicksTitle: String,
    applyText: String,
    onQueryChange: (String) -> Unit,
    onGroupSelect: (String?) -> Unit,
    onToggle: (tagId: String) -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit,
    showCounts: Boolean = true,
    emptyText: String? = null,
) {
    TagPicker(
        content = content,
        title = stringResource(Res.string.chat_tag_filter_title),
        quickPicksTitle = quickPicksTitle,
        onQueryChange = onQueryChange,
        onGroupSelect = onGroupSelect,
        onTagClick = { onToggle(it.id) },
        onDismiss = onDismiss,
        groupHint = stringResource(Res.string.tag_filter_group_hint),
        showCounts = showCounts,
        emptyText = emptyText,
        header = if (filterGroups.isEmpty()) null else {
            {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    TagFilterSummary(groups = filterGroups, onRemove = onToggle)
                    TextButton(onClick = onClearAll) { Text(text = stringResource(Res.string.chat_tag_filter_clear)) }
                }
            }
        },
        bottomBar = {
            Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                Text(text = applyText)
            }
        },
    )
}
