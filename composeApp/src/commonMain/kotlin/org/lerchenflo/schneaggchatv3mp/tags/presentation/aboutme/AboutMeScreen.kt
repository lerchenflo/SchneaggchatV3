package org.lerchenflo.schneaggchatv3mp.tags.presentation.aboutme

import schneaggchatv3mp.composeapp.generated.resources.about_me_findable_switch
import schneaggchatv3mp.composeapp.generated.resources.about_me_findable_hint
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Switch
import androidx.compose.material3.Surface
import androidx.compose.material.icons.filled.Edit
import schneaggchatv3mp.composeapp.generated.resources.edit
import schneaggchatv3mp.composeapp.generated.resources.tag_picker_group_hint_plain
import schneaggchatv3mp.composeapp.generated.resources.tag_picker_looking_for_hint
import schneaggchatv3mp.composeapp.generated.resources.tag_partner_waiting
import schneaggchatv3mp.composeapp.generated.resources.tag_partner_with
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material.icons.filled.Visibility
import org.lerchenflo.schneaggchatv3mp.sharedUi.popups.labelResource
import org.lerchenflo.schneaggchatv3mp.settings.domain.ProfilePicVisibility
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagSelection
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagGroupRules
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagGroupKind
import org.lerchenflo.schneaggchatv3mp.tags.domain.ProfileTagSection
import org.lerchenflo.schneaggchatv3mp.tags.domain.LookingForStatus
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.tags.domain.Tag
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagLevel
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagLimits
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagNames
import org.lerchenflo.schneaggchatv3mp.tags.domain.OwnTags
import org.lerchenflo.schneaggchatv3mp.tags.domain.ProfileTag
import org.lerchenflo.schneaggchatv3mp.tags.domain.UserTag
import org.lerchenflo.schneaggchatv3mp.sharedUi.badges.label
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ActivityTitle
import org.lerchenflo.schneaggchatv3mp.sharedUi.pickers.TagPicker
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.currentAppLanguage
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.about_me_add
import schneaggchatv3mp.composeapp.generated.resources.about_me_add_note
import schneaggchatv3mp.composeapp.generated.resources.about_me_empty
import schneaggchatv3mp.composeapp.generated.resources.about_me_limit_reached
import schneaggchatv3mp.composeapp.generated.resources.about_me_star
import schneaggchatv3mp.composeapp.generated.resources.about_me_star_limit
import schneaggchatv3mp.composeapp.generated.resources.about_me_title
import schneaggchatv3mp.composeapp.generated.resources.tag_picker_friends_title
import schneaggchatv3mp.composeapp.generated.resources.tag_picker_group_hint
import schneaggchatv3mp.composeapp.generated.resources.about_me_unstar
import schneaggchatv3mp.composeapp.generated.resources.remove

@Composable
fun AboutMeRoot(
    viewModel: AboutMeViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    AboutMeScreen(state = state, onAction = viewModel::onAction)
}

@Composable
fun AboutMeScreen(
    state: AboutMeState,
    onAction: (AboutMeAction) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        ActivityTitle(
            title = stringResource(Res.string.about_me_title),
            onBackClick = { onAction(AboutMeAction.OnBackClick) },
        )
        HorizontalDivider()

        when {
            state.isLoading -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }

            else -> LazyColumn(modifier = Modifier.weight(1f)) {
                item {
                    AddTagButton(canAddMore = state.canAddMore, onClick = { onAction(AboutMeAction.OnAddClick) })
                }
                if (state.sections.isEmpty()) {
                    item {
                        Text(
                            text = stringResource(Res.string.about_me_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(24.dp)
                        )
                    }
                }
                state.sections.forEach { section ->
                    item(key = "group_${section.group.id}") {
                        GroupHeader(section = section, canAddMore = state.canAddMore, onAction = onAction)
                    }
                    val kind = section.group.group?.kind
                    if (kind == TagGroupKind.LOOKING_FOR && state.showFindableHint) {
                        item(key = "findable_hint") {
                            FindableHint(onShowToEveryone = { onAction(AboutMeAction.OnMakeFindableClick) })
                        }
                    }
                    items(section.tags, key = { it.tag.id }) { row ->
                        MyTagRow(
                            row = row,
                            kind = kind,
                            partner = state.partner.takeIf { kind == TagGroupKind.RELATIONSHIP },
                            lookingFor = state.lookingFor[row.tag.id],
                            canStarMore = state.canStarMore,
                            onAction = onAction,
                        )
                        HorizontalDivider()
                    }
                }
            }
        }
    }

    AboutMeOverlays(state = state, onAction = onAction)
}

/**
 * The tag picker, the link picker and the dialogs of the About me screen; also shown by the
 * privacy setup's tags card, so adding a tag works the same in both.
 */
@Composable
internal fun AboutMeOverlays(state: AboutMeState, onAction: (AboutMeAction) -> Unit) {
    state.picker?.let { picker ->
        TagPicker(
            content = picker,
            title = stringResource(Res.string.about_me_add),
            quickPicksTitle = stringResource(Res.string.tag_picker_friends_title),
            groupHint = picker.selectedGroup?.category?.group?.let { rules ->
                stringResource(
                    when {
                        rules.kind == TagGroupKind.LOOKING_FOR -> Res.string.tag_picker_looking_for_hint
                        rules.levels -> Res.string.tag_picker_group_hint
                        else -> Res.string.tag_picker_group_hint_plain
                    }
                )
            },
            onQueryChange = { onAction(AboutMeAction.OnQueryChange(it)) },
            onGroupSelect = { onAction(AboutMeAction.OnGroupSelect(it)) },
            onTagClick = { onAction(AboutMeAction.OnPickerTagClick(it)) },
            onDismiss = { onAction(AboutMeAction.OnPickerDismiss) },
            onCreateClick = { onAction(AboutMeAction.OnCreateClick(it)) },
            hasGroupContent = { it.category.group?.selection == TagSelection.ONE },
            groupContent = { group -> OneChoiceContent(group = group, partner = state.partner, onAction = onAction) },
        )
    }
    state.linkPicker?.let { LinkTagPicker(linkPicker = it, onAction = onAction) }
    // After the pickers, so their dialogs show on top of them
    AboutMeDialogs(state = state, onAction = onAction)
}

@Composable
internal fun AddTagButton(canAddMore: Boolean, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth().padding(16.dp)
    ) {
        Button(onClick = onClick, enabled = canAddMore) {
            Icon(imageVector = Icons.Default.Add, contentDescription = null)
            Text(text = stringResource(Res.string.about_me_add), modifier = Modifier.padding(start = 8.dp))
        }
        if (!canAddMore) {
            Text(
                text = stringResource(Res.string.about_me_limit_reached, TagLimits.MAX_TAGS),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

/**
 * One own tag: star (normal groups), name, level (tap to change), note (tap to edit; not for
 * gender) and remove; a relationship shows its [partner], a looking-for entry its linked tags
 * and end ([lookingFor]).
 */
@Composable
private fun MyTagRow(
    row: ProfileTag,
    kind: TagGroupKind?,
    partner: PartnerInfo?,
    lookingFor: LookingForStatus?,
    canStarMore: Boolean,
    onAction: (AboutMeAction) -> Unit,
) {
    val tagId = row.tag.id
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 8.dp)
    ) {
        if (kind == TagGroupKind.NORMAL) {
            StarButton(
                favourite = row.favourite,
                enabled = row.favourite || canStarMore,
                onClick = { onAction(AboutMeAction.OnFavouriteToggle(tagId)) }
            )
        } else {
            Spacer(modifier = Modifier.width(12.dp))
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = row.tag.names.nameFor(currentAppLanguage()),
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            partner?.let {
                Text(
                    text = stringResource(Res.string.tag_partner_with, it.name) +
                        if (it.mutual) "" else " · " + stringResource(Res.string.tag_partner_waiting, it.name),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            row.level?.let { level ->
                AssistChip(
                    onClick = { onAction(AboutMeAction.OnLevelClick(tagId)) },
                    label = { Text(text = level.label()) },
                )
            }
            if (kind == TagGroupKind.LOOKING_FOR) {
                LookingForLines(row = row, status = lookingFor, onAction = onAction)
            }
            if (kind != TagGroupKind.GENDER) Text(
                text = row.note ?: stringResource(Res.string.about_me_add_note),
                style = MaterialTheme.typography.bodySmall,
                color = if (row.note == null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().clickable { onAction(AboutMeAction.OnNoteClick(tagId)) }.padding(vertical = 4.dp)
            )
        }

        IconButton(onClick = { onAction(AboutMeAction.OnRemoveClick(tagId)) }) {
            Icon(imageVector = Icons.Default.Close, contentDescription = stringResource(Res.string.remove))
        }
    }
}

/** Star toggle; a tag can't be starred once [TagLimits.MAX_FAVOURITES] are. */
/** A group's name, who sees it (tap to change) and "+" to add more of its tags, or edit for a one-choice group. */
/** Dating entries are only found once "looking for" and the profile picture are public; one switch does both. */
@Composable
private fun FindableHint(onShowToEveryone: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = stringResource(Res.string.about_me_findable_hint),
                style = MaterialTheme.typography.bodyMedium,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(value = false, role = Role.Switch, onValueChange = { onShowToEveryone() })
                    .padding(top = 8.dp)
            ) {
                Text(
                    text = stringResource(Res.string.about_me_findable_switch),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.weight(1f)
                )
                Switch(checked = false, onCheckedChange = null)
            }
        }
    }
}

@Composable
private fun GroupHeader(section: ProfileTagSection, canAddMore: Boolean, onAction: (AboutMeAction) -> Unit) {
    val groupId = section.group.id
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 12.dp)
    ) {
        Text(
            text = section.group.names.nameFor(currentAppLanguage()),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f)
        )
        AssistChip(
            onClick = { onAction(AboutMeAction.OnGroupVisibilityClick(groupId)) },
            label = { Text(text = stringResource(section.visibility.labelResource())) },
            leadingIcon = { Icon(imageVector = Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(AssistChipDefaults.IconSize)) },
        )
        when (section.group.group?.selection) {
            TagSelection.MANY -> IconButton(onClick = { onAction(AboutMeAction.OnGroupAddClick(groupId)) }, enabled = canAddMore) {
                Icon(imageVector = Icons.Default.Add, contentDescription = stringResource(Res.string.about_me_add))
            }
            // Relationship and gender: change the one choice on its tab
            TagSelection.ONE -> IconButton(onClick = { onAction(AboutMeAction.OnGroupAddClick(groupId)) }) {
                Icon(imageVector = Icons.Default.Edit, contentDescription = stringResource(Res.string.edit))
            }
            null -> Spacer(modifier = Modifier.width(12.dp))
        }
    }
}

@Composable
internal fun StarButton(favourite: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val description = when {
        favourite -> stringResource(Res.string.about_me_unstar)
        enabled -> stringResource(Res.string.about_me_star)
        else -> stringResource(Res.string.about_me_star_limit, TagLimits.MAX_FAVOURITES)
    }
    IconButton(onClick = onClick, enabled = enabled) {
        Icon(
            imageVector = if (favourite) Icons.Default.Star else Icons.Default.StarBorder,
            contentDescription = description,
            tint = if (favourite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun AboutMeScreenPreview() {
    val sport = Tag(
        id = "sport",
        parentId = null,
        names = TagNames("Sport", null, null, null),
        group = TagGroupRules(TagGroupKind.NORMAL, TagSelection.MANY, levels = true, userCreatable = true,
            defaultVisibility = ProfilePicVisibility.PUBLIC, forProfile = true, forEvents = true),
    )
    fun tag(id: String, name: String) =
        Tag(id = id, parentId = "sport", names = TagNames(name, null, null, null), group = null)
    val motorcycling = UserTag("motorcycling", TagLevel.BEGINNER, note = "only supermoto", favourite = true)
    val skiing = UserTag("skiing", TagLevel.PRO, note = null, favourite = false)
    SchneaggchatTheme {
        AboutMeScreen(
            state = AboutMeState(
                ownTags = OwnTags(listOf(motorcycling, skiing)),
                sections = listOf(
                    ProfileTagSection(
                        group = sport,
                        visibility = ProfilePicVisibility.PUBLIC,
                        tags = listOf(
                            ProfileTag(tag("motorcycling", "Motorcycling"), sport, motorcycling.level, motorcycling.note, favourite = true, sharedWithViewer = false),
                            ProfileTag(tag("skiing", "Skiing"), sport, skiing.level, skiing.note, favourite = false, sharedWithViewer = false),
                        ),
                    )
                ),
                isLoading = false,
            ),
            onAction = {},
        )
    }
}
