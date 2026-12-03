@file:OptIn(ExperimentalLayoutApi::class)

package org.lerchenflo.schneaggchatv3mp.tags.presentation.aboutme

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Link
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.sharedUi.pickers.TagPicker
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.currentAppLanguage
import org.lerchenflo.schneaggchatv3mp.tags.domain.LookingForStatus
import org.lerchenflo.schneaggchatv3mp.tags.domain.ProfileTag
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagLimits
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.tag_filter_done
import schneaggchatv3mp.composeapp.generated.resources.tag_filter_remove
import schneaggchatv3mp.composeapp.generated.resources.tag_link_add
import schneaggchatv3mp.composeapp.generated.resources.tag_link_count
import schneaggchatv3mp.composeapp.generated.resources.tag_link_full
import schneaggchatv3mp.composeapp.generated.resources.tag_link_info
import schneaggchatv3mp.composeapp.generated.resources.tag_link_suggestions
import schneaggchatv3mp.composeapp.generated.resources.tag_link_title
import schneaggchatv3mp.composeapp.generated.resources.tag_looking_for_days_left
import schneaggchatv3mp.composeapp.generated.resources.tag_looking_for_expired
import schneaggchatv3mp.composeapp.generated.resources.tag_looking_for_renew

/**
 * The extra lines of an own looking-for entry (user, 2026-12-03): its linked tags (tap to change)
 * and how long others still see it, with "renew" (30 days from now).
 */
@Composable
internal fun LookingForLines(
    row: ProfileTag,
    status: LookingForStatus?,
    onAction: (AboutMeAction) -> Unit,
) {
    val language = currentAppLanguage()
    val tagId = row.tag.id
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onAction(AboutMeAction.OnLinkedTagsClick(tagId)) }
            .padding(vertical = 4.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Link,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp).padding(end = 4.dp)
        )
        Text(
            text = if (row.linkedTags.isEmpty()) stringResource(Res.string.tag_link_add)
            else row.linkedTags.joinToString(", ") { it.names.nameFor(language) },
            style = MaterialTheme.typography.bodySmall,
            color = if (row.linkedTags.isEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
    status ?: return
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = if (status.expired) stringResource(Res.string.tag_looking_for_expired)
            else pluralStringResource(Res.plurals.tag_looking_for_days_left, status.daysLeft, status.daysLeft),
            style = MaterialTheme.typography.bodySmall,
            color = if (status.expired) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f, fill = false)
        )
        TextButton(onClick = { onAction(AboutMeAction.OnRenewClick(tagId)) }) {
            Text(text = stringResource(Res.string.tag_looking_for_renew))
        }
    }
}

/**
 * The full-screen picker for a looking-for entry's linked tags: tags of normal groups and the
 * genders, own tags and genders as suggestions, the linked ones on top (tap to remove), at most
 * [TagLimits.MAX_LINKED_TAGS]. Every tap is saved at once, "done" just closes it.
 */
@Composable
internal fun LinkTagPicker(
    linkPicker: LinkPicker,
    onAction: (AboutMeAction) -> Unit,
) {
    val language = currentAppLanguage()
    val close = { onAction(AboutMeAction.OnLinkPickerDismiss) }
    TagPicker(
        content = linkPicker.content,
        title = stringResource(Res.string.tag_link_title, linkPicker.entry.names.nameFor(language)),
        quickPicksTitle = stringResource(Res.string.tag_link_suggestions),
        onQueryChange = { onAction(AboutMeAction.OnLinkQueryChange(it)) },
        onGroupSelect = { onAction(AboutMeAction.OnLinkGroupSelect(it)) },
        onTagClick = { onAction(AboutMeAction.OnLinkToggle(it.id)) },
        onDismiss = close,
        showCounts = false,
        header = {
            Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                // What linking is for, on every tab (young users read no help pages)
                Text(
                    text = stringResource(Res.string.tag_link_info, TagLimits.MAX_LINKED_TAGS),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = if (linkPicker.canLinkMore) {
                        stringResource(Res.string.tag_link_count, linkPicker.linked.size, TagLimits.MAX_LINKED_TAGS)
                    } else {
                        stringResource(Res.string.tag_link_full, TagLimits.MAX_LINKED_TAGS)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (linkPicker.linked.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        linkPicker.linked.forEach { tag ->
                            val name = tag.names.nameFor(language)
                            InputChip(
                                selected = true,
                                onClick = { onAction(AboutMeAction.OnLinkToggle(tag.id)) },
                                label = { Text(text = name) },
                                trailingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = stringResource(Res.string.tag_filter_remove, name),
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                            )
                        }
                    }
                }
            }
        },
        bottomBar = {
            Button(onClick = close, modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                Text(text = stringResource(Res.string.tag_filter_done))
            }
        },
    )
}
