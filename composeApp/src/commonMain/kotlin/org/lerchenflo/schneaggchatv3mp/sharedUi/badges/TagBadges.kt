@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package org.lerchenflo.schneaggchatv3mp.sharedUi.badges

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Interests
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.settings.domain.ProfilePicVisibility
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.currentAppLanguage
import org.lerchenflo.schneaggchatv3mp.tags.domain.LinkedPartner
import org.lerchenflo.schneaggchatv3mp.tags.domain.ProfileTag
import org.lerchenflo.schneaggchatv3mp.tags.domain.ProfileTagList
import org.lerchenflo.schneaggchatv3mp.tags.domain.ProfileTags
import org.lerchenflo.schneaggchatv3mp.tags.domain.Tag
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagGroupKind
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagGroupRules
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagLevel
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagNames
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagSelection
import org.lerchenflo.schneaggchatv3mp.tags.domain.isInCommon
import org.lerchenflo.schneaggchatv3mp.tags.domain.isLookingFor
import org.lerchenflo.schneaggchatv3mp.tags.domain.isRelationship
import org.lerchenflo.schneaggchatv3mp.tags.domain.toList
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.tag_badge_looking_for
import schneaggchatv3mp.composeapp.generated.resources.tag_badges_in_common
import schneaggchatv3mp.composeapp.generated.resources.tag_badges_show_all
import schneaggchatv3mp.composeapp.generated.resources.tag_has_note
import schneaggchatv3mp.composeapp.generated.resources.tag_level_advanced
import schneaggchatv3mp.composeapp.generated.resources.tag_level_beginner
import schneaggchatv3mp.composeapp.generated.resources.tag_level_interested
import schneaggchatv3mp.composeapp.generated.resources.tag_level_pro
import schneaggchatv3mp.composeapp.generated.resources.tag_level_wants_to_learn
import schneaggchatv3mp.composeapp.generated.resources.tag_list_title
import schneaggchatv3mp.composeapp.generated.resources.tag_partner_with
import schneaggchatv3mp.composeapp.generated.resources.tag_partner_with_you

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
 * One tag as a badge (user, 2026-12-03): name | level, "Sucht Sportpartner | Klettern, Bouldern"
 * in yellow for a looking-for entry, group | name in a fixed group ("Beziehung | Vergeben"), only
 * the name for a tag without a level ("Kaffee"). One tag in common is green with a check, the
 * relationship pink with a heart, a starred one has a star. [compact] (the short row) names only the first linked tags of a
 * looking-for entry, "+N" for the rest. A linked partner stands in small text below ("mit Anna",
 * user, 2026-12-27): a tap opens their profile ([onPartnerClick]), also on the badge while it has no
 * note.
 */
@Composable
fun TagBadge(
    profileTag: ProfileTag,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    onPartnerClick: (LinkedPartner) -> Unit = {},
) {
    val partner = profileTag.partner
    if (partner == null) {
        TagPill(profileTag = profileTag, compact = compact, onClick = null, modifier = modifier)
        return
    }

    val openPartner = if (partner.isViewer) null else ({ onPartnerClick(partner) })
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        TagPill(profileTag = profileTag, compact = compact, onClick = openPartner)
        Text(
            text = if (partner.isViewer) stringResource(Res.string.tag_partner_with_you)
            else stringResource(Res.string.tag_partner_with, partner.name),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .then(if (openPartner != null) Modifier.clickable(onClick = openPartner) else Modifier)
                .padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}

/**
 * The pill of a [TagBadge]. A note shows as a small icon; tapping the pill opens it in a tooltip,
 * so the row stays short. Without a note a tap runs [onClick].
 */
@Composable
private fun TagPill(
    profileTag: ProfileTag,
    compact: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val name = profileTag.tag.names.nameFor(currentAppLanguage())
    val (label, value) = profileTag.badgeTexts(compact)
    val icon = when {
        profileTag.isInCommon -> Icons.Default.Check
        profileTag.isRelationship -> Icons.Default.Favorite
        profileTag.isLookingFor -> Icons.Default.Search
        profileTag.favourite -> Icons.Default.Star
        else -> Icons.Default.Interests
    }
    val valueColor = when {
        profileTag.isLookingFor -> BadgeColor.AMBER
        profileTag.isRelationship -> BadgeColor.PINK
        profileTag.isInCommon -> BadgeColor.GREEN
        else -> BadgeColor.SKY
    }
    val note = profileTag.note

    if (note == null) {
        InfoBadge(
            icon = icon,
            label = label,
            value = value,
            valueColor = valueColor,
            onClick = onClick,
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

/**
 * A profile's tags in the short form (chat details; user, 2026-12-03), each block centered with
 * room between them: [CommonTagBadges] on top, then [OtherTagBadges].
 */
@Composable
fun ProfileTagBadges(
    tags: ProfileTags,
    onShowAllClick: () -> Unit,
    onPartnerClick: (LinkedPartner) -> Unit,
    modifier: Modifier = Modifier,
    facts: (@Composable FlowRowScope.() -> Unit)? = null,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(BLOCK_SPACING),
    ) {
        CommonTagBadges(tags = tags)
        OtherTagBadges(tags = tags, onShowAllClick = onShowAllClick, onPartnerClick = onPartnerClick, facts = facts)
    }
}

/** The tags the viewer has too, under "In common"; nothing while there are none. */
@Composable
fun CommonTagBadges(
    tags: ProfileTags,
    modifier: Modifier = Modifier,
) {
    if (tags.shownShared.isEmpty()) return
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = stringResource(Res.string.tag_badges_in_common),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(6.dp))
        CenteredBadgeRow { tags.shownShared.forEach { TagBadge(profileTag = it) } }
    }
}

/**
 * Everything below the tags in common: the [facts] (e.g. the birthday; pass them only when they
 * show something) with the relationship in their own row, then the looking-for entries, the
 * starred tags, the rest and "+N" ([onShowAllClick]). Nothing while there is nothing to show.
 */
@Composable
fun OtherTagBadges(
    tags: ProfileTags,
    onShowAllClick: () -> Unit,
    onPartnerClick: (LinkedPartner) -> Unit,
    modifier: Modifier = Modifier,
    facts: (@Composable FlowRowScope.() -> Unit)? = null,
) {
    val relationship = tags.relationship
    if (facts == null && !tags.hasOthers) return
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(BLOCK_SPACING),
    ) {
        if (facts != null || relationship != null) {
            CenteredBadgeRow {
                facts?.invoke(this)
                relationship?.let { TagBadge(profileTag = it, onPartnerClick = onPartnerClick) }
            }
        }
        if (tags.shownOthers.isNotEmpty() || tags.moreCount > 0) {
            CenteredBadgeRow {
                tags.shownOthers.forEach { TagBadge(profileTag = it, compact = true) }
                if (tags.moreCount > 0) {
                    MoreTagsBadge(moreCount = tags.moreCount, totalCount = tags.all.size, onClick = onShowAllClick)
                }
            }
        }
    }
}

/** Room between the blocks of [ProfileTagBadges] and [OtherTagBadges], more than between two badge lines (8 dp). */
private val BLOCK_SPACING = 24.dp

@Composable
private fun CenteredBadgeRow(content: @Composable FlowRowScope.() -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}

/**
 * Every tag of a profile: the ones in common first ([includeCommon]), then one section per group
 * with its name (fixed groups first, then A-Z). Used by [TagListSheet] and the user popup's full
 * list, which shows the ones in common above already.
 */
@Composable
fun ProfileTagSections(
    tags: ProfileTags,
    onPartnerClick: (LinkedPartner) -> Unit,
    modifier: Modifier = Modifier,
    includeCommon: Boolean = true,
) {
    val language = currentAppLanguage()
    val list: ProfileTagList = remember(tags, language) { tags.toList(language) }
    Column(modifier = modifier) {
        if (includeCommon && list.shared.isNotEmpty()) {
            TagSection(title = stringResource(Res.string.tag_badges_in_common), tags = list.shared, onPartnerClick = onPartnerClick)
        }
        list.groups.forEach { group ->
            TagSection(title = group.group.names.nameFor(language), tags = group.tags, onPartnerClick = onPartnerClick)
        }
    }
}

@Composable
private fun TagSection(title: String, tags: List<ProfileTag>, onPartnerClick: (LinkedPartner) -> Unit) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        tags.forEach { TagBadge(profileTag = it, onPartnerClick = onPartnerClick) }
    }
}

/** Every tag of a profile in a bottom sheet, opened from [MoreTagsBadge]. */
@Composable
fun TagListSheet(
    tags: ProfileTags,
    onPartnerClick: (LinkedPartner) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Text(
            text = stringResource(Res.string.tag_list_title),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        ProfileTagSections(
            tags = tags,
            onPartnerClick = onPartnerClick,
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 24.dp)
        )
    }
}

/** Linked tags named in the short row of a looking-for entry; the rest shows as "+N". */
private const val COMPACT_LINKED_TAGS = 2

/**
 * Left and right text of a [TagBadge]; an empty right text gives a single-part badge.
 */
@Composable
private fun ProfileTag.badgeTexts(compact: Boolean): Pair<String, String> {
    val language = currentAppLanguage()
    val name = tag.names.nameFor(language)
    return when {
        isLookingFor -> {
            val linked = linkedTags.map { it.names.nameFor(language) }
            val shown = if (compact) linked.take(COMPACT_LINKED_TAGS) else linked
            val rest = linked.size - shown.size
            stringResource(Res.string.tag_badge_looking_for, name) to
                (shown.joinToString(", ") + if (rest > 0) " +$rest" else "")
        }
        level != null -> name to level.label()
        group?.group?.kind == TagGroupKind.NORMAL || group == null -> name to ""
        else -> (group.names.nameFor(language)) to name // Relationship, gender: "Beziehung | Vergeben"
    }
}

@Preview(showBackground = true)
@Composable
private fun TagBadgesPreview() {
    fun group(id: String, kind: TagGroupKind) = Tag(
        id = id, parentId = null, names = TagNames(id, null, null, null),
        group = TagGroupRules(kind, TagSelection.MANY, levels = kind == TagGroupKind.NORMAL, userCreatable = false,
            defaultVisibility = ProfilePicVisibility.PUBLIC, forProfile = true, forEvents = false),
    )
    val sport = group("Sport", TagGroupKind.NORMAL)
    fun tag(name: String) = Tag(id = name, parentId = sport.id, names = TagNames(name, null, null, null), group = null)
    fun profileTag(name: String, level: TagLevel?, note: String? = null, favourite: Boolean = false, shared: Boolean = false) =
        ProfileTag(tag = tag(name), group = sport, level = level, note = note, favourite = favourite, sharedWithViewer = shared)
    val tags = ProfileTags(
        all = listOf(
            profileTag("Climbing", TagLevel.BEGINNER, shared = true),
            ProfileTag(
                tag = tag("Sports partner"), group = group("Looking for", TagGroupKind.LOOKING_FOR), level = null, note = null,
                favourite = false, sharedWithViewer = false, linkedTags = listOf(tag("Climbing"), tag("Bouldering"), tag("Hiking")),
            ),
            profileTag("Motorcycling", TagLevel.ADVANCED, note = "only supermoto", favourite = true),
            profileTag("Skiing", TagLevel.PRO),
            profileTag("Coffee", null),
            ProfileTag(
                tag = tag("Married"), group = group("Relationship", TagGroupKind.RELATIONSHIP), level = null, note = null,
                favourite = false, sharedWithViewer = false, partner = LinkedPartner(userId = "1", name = "Anna", isViewer = false),
            ),
        )
    )
    SchneaggchatTheme {
        ProfileTagBadges(tags = tags, onShowAllClick = {}, onPartnerClick = {}, modifier = Modifier.padding(16.dp))
    }
}
