@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package org.lerchenflo.schneaggchatv3mp.sharedUi.badges

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.filled.Interests
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RichTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.tags.domain.Tag
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagLevel
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagNames
import org.lerchenflo.schneaggchatv3mp.tags.domain.ProfileTag
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.currentAppLanguage
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.tag_badges_show_all
import schneaggchatv3mp.composeapp.generated.resources.tag_has_note
import schneaggchatv3mp.composeapp.generated.resources.tag_level_advanced
import schneaggchatv3mp.composeapp.generated.resources.tag_level_beginner
import schneaggchatv3mp.composeapp.generated.resources.tag_level_interested
import schneaggchatv3mp.composeapp.generated.resources.tag_level_pro
import schneaggchatv3mp.composeapp.generated.resources.tag_level_wants_to_learn
import schneaggchatv3mp.composeapp.generated.resources.tag_list_title

/** Shown name of a [TagLevel]. */
@Composable
fun TagLevel.label(): String = stringResource(
    when (this) {
        TagLevel.PRO -> Res.string.tag_level_pro
        TagLevel.ADVANCED -> Res.string.tag_level_advanced
        TagLevel.BEGINNER -> Res.string.tag_level_beginner
        TagLevel.WANTS_TO_LEARN -> Res.string.tag_level_wants_to_learn
        TagLevel.INTERESTED -> Res.string.tag_level_interested
    }
)

/**
 * One tag as a two-part badge: name | level, looking-for entry | linked tags, or group | name in a
 * group without levels (e.g. "Beziehung | Vergeben"). A starred tag has a star, a tag the viewer has too is green. A note shows as a small icon; tapping the badge opens it in a tooltip, so the row
 * stays short.
 */
@Composable
fun TagBadge(
    profileTag: ProfileTag,
    modifier: Modifier = Modifier,
) {
    val name = profileTag.tag.names.nameFor(currentAppLanguage())
    val (label, value) = profileTag.badgeTexts()
    val icon = if (profileTag.favourite) Icons.Default.Star else Icons.Default.Interests
    val valueColor = if (profileTag.sharedWithViewer) BadgeColor.GREEN else BadgeColor.SKY
    val note = profileTag.note

    if (note == null) {
        InfoBadge(
            icon = icon,
            label = label,
            value = value,
            valueColor = valueColor,
            onClick = null,
            modifier = modifier,
        )
        return
    }

    val tooltipState = rememberTooltipState(isPersistent = true)
    val scope = rememberCoroutineScope()
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
            positioning = TooltipAnchorPosition.Above,
            spacingBetweenTooltipAndAnchor = 8.dp
        ),
        tooltip = {
            RichTooltip(title = { Text(text = name) }) {
                Text(text = note)
            }
        },
        state = tooltipState,
        modifier = modifier,
    ) {
        InfoBadge(
            icon = icon,
            label = label,
            value = value,
            valueColor = valueColor,
            onClick = {
                scope.launch {
                    if (tooltipState.isVisible) tooltipState.dismiss() else tooltipState.show()
                }
            },
            trailingIcon = Icons.AutoMirrored.Filled.Notes,
            trailingIconDescription = stringResource(Res.string.tag_has_note),
        )
    }
}

/** The "+N" badge after the shown tags; opens the full list. */
@Composable
fun MoreTagsBadge(
    moreCount: Int,
    totalCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val description = stringResource(Res.string.tag_badges_show_all, totalCount)
    Box(
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick)
            .semantics { contentDescription = description }
            .padding(horizontal = 8.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "+$moreCount",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Every tag of a profile in a bottom sheet, opened from [MoreTagsBadge]. */
@Composable
fun TagListSheet(
    tags: List<ProfileTag>,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Text(
            text = stringResource(Res.string.tag_list_title),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tags.forEach { TagBadge(profileTag = it) }
        }
    }
}

/**
 * Left and right text of a [TagBadge]: tag and level, a looking-for entry and its linked tags, or
 * group and tag otherwise.
 */
@Composable
private fun ProfileTag.badgeTexts(): Pair<String, String> {
    val language = currentAppLanguage()
    val name = tag.names.nameFor(language)
    return when {
        level != null -> name to level.label()
        // A looking-for entry with what it is about: "Sportpartner | Skifahren, Weiblich"
        linkedTags.isNotEmpty() -> name to linkedTags.joinToString(", ") { it.names.nameFor(language) }
        group != null -> group.names.nameFor(language) to name
        else -> name to ""
    }
}

@Preview(showBackground = true)
@Composable
private fun TagBadgesPreview() {
    fun profileTag(name: String, level: TagLevel, note: String? = null, favourite: Boolean = false, shared: Boolean = false) =
        ProfileTag(
            tag = Tag(id = name, parentId = "sport", names = TagNames(name, null, null, null), group = null),
            group = null,
            level = level,
            note = note,
            favourite = favourite,
            sharedWithViewer = shared,
        )
    SchneaggchatTheme {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            TagBadge(profileTag("Motorcycling", TagLevel.BEGINNER, note = "only supermoto", favourite = true, shared = true))
            TagBadge(profileTag("Skiing", TagLevel.PRO))
            TagBadge(profileTag("Chess", TagLevel.WANTS_TO_LEARN))
            MoreTagsBadge(moreCount = 4, totalCount = 11, onClick = {})
        }
    }
}
