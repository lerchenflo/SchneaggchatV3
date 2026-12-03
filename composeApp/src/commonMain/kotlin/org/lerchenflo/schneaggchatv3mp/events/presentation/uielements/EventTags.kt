@file:OptIn(ExperimentalLayoutApi::class)

package org.lerchenflo.schneaggchatv3mp.events.presentation.uielements

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Interests
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.events.domain.EVENT_TAGS_MAX
import org.lerchenflo.schneaggchatv3mp.events.domain.EventTagInfo
import org.lerchenflo.schneaggchatv3mp.events.domain.eventTagOptions
import org.lerchenflo.schneaggchatv3mp.sharedUi.badges.label
import org.lerchenflo.schneaggchatv3mp.sharedUi.pickers.TagPicker
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.currentAppLanguage
import org.lerchenflo.schneaggchatv3mp.tags.domain.Tag
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagLevel
import org.lerchenflo.schneaggchatv3mp.tags.domain.tagPickerContent
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.event_tags_add
import schneaggchatv3mp.composeapp.generated.resources.event_tags_count
import schneaggchatv3mp.composeapp.generated.resources.event_tags_edit
import schneaggchatv3mp.composeapp.generated.resources.event_tags_info
import schneaggchatv3mp.composeapp.generated.resources.event_tags_label
import schneaggchatv3mp.composeapp.generated.resources.event_tags_match
import schneaggchatv3mp.composeapp.generated.resources.event_tags_picker_title
import schneaggchatv3mp.composeapp.generated.resources.event_target_levels_info
import schneaggchatv3mp.composeapp.generated.resources.event_target_levels_label
import schneaggchatv3mp.composeapp.generated.resources.tag_filter_done
import schneaggchatv3mp.composeapp.generated.resources.tag_filter_remove
import schneaggchatv3mp.composeapp.generated.resources.tag_picker_own_tags_title

/**
 * An event's tags in one line, and above it "fits you: Skifahren" when the event fits one of
 * the own tags (user, 2026-11-29).
 */
@Composable
fun EventTagLine(info: EventTagInfo, textColor: Color, modifier: Modifier = Modifier) {
    val language = currentAppLanguage()
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        info.match?.let { match ->
            Spacer(modifier = Modifier.height(2.dp))
            EventMatchBadge(match = match)
        }
        if (info.tags.isNotEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(imageVector = Icons.Default.Interests, contentDescription = null, tint = textColor, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = info.tags.joinToString(", ") { it.names.nameFor(language) },
                    style = MaterialTheme.typography.bodySmall,
                    color = textColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** "Fits you: Skifahren": an event fits one of the own tags. Strong colors, it is the reason to look. */
@Composable
fun EventMatchBadge(match: Tag, modifier: Modifier = Modifier) {
    Surface(color = MaterialTheme.colorScheme.primary, shape = MaterialTheme.shapes.small, modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)) {
            Icon(
                imageVector = Icons.Default.ThumbUp,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = stringResource(Res.string.event_tags_match, match.names.nameFor(currentAppLanguage())),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimary,
            )
        }
    }
}

/**
 * The tags part of the event create / edit popup: the chosen tags (tap to remove) and a button
 * that opens the full-screen picker (own tags as suggestions, whole groups pickable, at most
 * [EVENT_TAGS_MAX]). The popup keeps the draft, so the picker's search and tab live here.
 */
@Composable
fun EventTagsEditor(
    tagIds: List<String>,
    catalog: List<Tag>,
    ownTagIds: Set<String>,
    onTagIdsChange: (List<String>) -> Unit,
) {
    val language = currentAppLanguage()
    var pickerOpen by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var groupId by remember { mutableStateOf<String?>(null) }
    val byId = remember(catalog) { catalog.associateBy { it.id } }
    val chosen = tagIds.mapNotNull { byId[it] }

    fun toggle(id: String) = when {
        id in tagIds -> onTagIdsChange(tagIds - id)
        tagIds.size < EVENT_TAGS_MAX -> onTagIdsChange(tagIds + id)
        else -> Unit
    }

    Text(
        text = stringResource(Res.string.event_tags_label),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium
    )
    Spacer(modifier = Modifier.height(4.dp))
    if (chosen.isNotEmpty()) {
        ChosenTags(tags = chosen, onRemove = ::toggle)
    }
    OutlinedButton(onClick = { pickerOpen = true }, modifier = Modifier.fillMaxWidth()) {
        Icon(imageVector = Icons.Default.Interests, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = stringResource(if (chosen.isEmpty()) Res.string.event_tags_add else Res.string.event_tags_edit),
            modifier = Modifier.weight(1f)
        )
    }

    if (pickerOpen) {
        val content = remember(catalog, tagIds, query, groupId, language, ownTagIds) {
            tagPickerContent(eventTagOptions(catalog, tagIds, language), catalog, language, query, groupId, quickPickIds = ownTagIds)
        }
        TagPicker(
            content = content,
            title = stringResource(Res.string.event_tags_picker_title),
            quickPicksTitle = stringResource(Res.string.tag_picker_own_tags_title),
            onQueryChange = { query = it },
            onGroupSelect = { groupId = it },
            onTagClick = { toggle(it.id) },
            onDismiss = { pickerOpen = false },
            groupHint = stringResource(Res.string.event_tags_info, EVENT_TAGS_MAX),
            showCounts = false,
            header = {
                Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(Res.string.event_tags_count, chosen.size, EVENT_TAGS_MAX),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (chosen.isNotEmpty()) ChosenTags(tags = chosen, onRemove = ::toggle)
                }
            },
            bottomBar = {
                Button(onClick = { pickerOpen = false }, modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                    Text(text = stringResource(Res.string.tag_filter_done))
                }
            },
        )
    }
}

@Composable
private fun ChosenTags(tags: List<Tag>, onRemove: (String) -> Unit) {
    val language = currentAppLanguage()
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        tags.forEach { tag ->
            val name = tag.names.nameFor(language)
            InputChip(
                selected = true,
                onClick = { onRemove(tag.id) },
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

/**
 * Who gets the tag notification of a public event with tags, by level (all by default, at least
 * one stays picked). Shown right below the visibility, since only public events send it.
 */
@Composable
fun EventTargetLevels(
    targetLevels: List<TagLevel>,
    onTargetLevelsChange: (List<TagLevel>) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text = stringResource(Res.string.event_target_levels_label), style = MaterialTheme.typography.titleSmall)
        Text(
            text = stringResource(Res.string.event_target_levels_info),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TagLevel.entries.forEach { level ->
                val selected = level in targetLevels
                FilterChip(
                    selected = selected,
                    onClick = {
                        when {
                            !selected -> onTargetLevelsChange(TagLevel.entries.filter { it in targetLevels || it == level })
                            targetLevels.size > 1 -> onTargetLevelsChange(targetLevels - level) // One always stays
                        }
                    },
                    label = { Text(text = level.label()) },
                )
            }
        }
    }
}
