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
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.Hobby
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.HobbyLevel
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.HobbyNames
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.ProfileHobby
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.currentAppLanguage
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.hobby_badges_show_all
import schneaggchatv3mp.composeapp.generated.resources.hobby_has_note
import schneaggchatv3mp.composeapp.generated.resources.hobby_level_advanced
import schneaggchatv3mp.composeapp.generated.resources.hobby_level_beginner
import schneaggchatv3mp.composeapp.generated.resources.hobby_level_interested
import schneaggchatv3mp.composeapp.generated.resources.hobby_level_pro
import schneaggchatv3mp.composeapp.generated.resources.hobby_level_wants_to_learn
import schneaggchatv3mp.composeapp.generated.resources.hobby_list_title

/** Shown name of a [HobbyLevel]. */
@Composable
fun HobbyLevel.label(): String = stringResource(
    when (this) {
        HobbyLevel.PRO -> Res.string.hobby_level_pro
        HobbyLevel.ADVANCED -> Res.string.hobby_level_advanced
        HobbyLevel.BEGINNER -> Res.string.hobby_level_beginner
        HobbyLevel.WANTS_TO_LEARN -> Res.string.hobby_level_wants_to_learn
        HobbyLevel.INTERESTED -> Res.string.hobby_level_interested
    }
)

/**
 * One hobby as a two-part badge: name | level. A starred hobby has a star, a hobby the viewer has
 * too is green. A note shows as a small icon; tapping the badge opens it in a tooltip, so the row
 * stays short.
 */
@Composable
fun HobbyBadge(
    profileHobby: ProfileHobby,
    modifier: Modifier = Modifier,
) {
    val name = profileHobby.hobby.names.nameFor(currentAppLanguage())
    val icon = if (profileHobby.favourite) Icons.Default.Star else Icons.Default.Interests
    val valueColor = if (profileHobby.sharedWithViewer) BadgeColor.GREEN else BadgeColor.SKY
    val note = profileHobby.note

    if (note == null) {
        InfoBadge(
            icon = icon,
            label = name,
            value = profileHobby.level.label(),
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
            label = name,
            value = profileHobby.level.label(),
            valueColor = valueColor,
            onClick = {
                scope.launch {
                    if (tooltipState.isVisible) tooltipState.dismiss() else tooltipState.show()
                }
            },
            trailingIcon = Icons.AutoMirrored.Filled.Notes,
            trailingIconDescription = stringResource(Res.string.hobby_has_note),
        )
    }
}

/** The "+N" badge after the shown hobbies; opens the full list. */
@Composable
fun MoreHobbiesBadge(
    moreCount: Int,
    totalCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val description = stringResource(Res.string.hobby_badges_show_all, totalCount)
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

/** Every hobby of a profile in a bottom sheet, opened from [MoreHobbiesBadge]. */
@Composable
fun HobbyListSheet(
    hobbies: List<ProfileHobby>,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Text(
            text = stringResource(Res.string.hobby_list_title),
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
            hobbies.forEach { HobbyBadge(profileHobby = it) }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HobbyBadgesPreview() {
    fun profileHobby(name: String, level: HobbyLevel, note: String? = null, favourite: Boolean = false, shared: Boolean = false) =
        ProfileHobby(
            hobby = Hobby(id = name, parentId = "sport", names = HobbyNames(name, null, null, null), forHobbies = null, forEvents = null),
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
            HobbyBadge(profileHobby("Motorcycling", HobbyLevel.BEGINNER, note = "only supermoto", favourite = true, shared = true))
            HobbyBadge(profileHobby("Skiing", HobbyLevel.PRO))
            HobbyBadge(profileHobby("Chess", HobbyLevel.WANTS_TO_LEARN))
            MoreHobbiesBadge(moreCount = 4, totalCount = 11, onClick = {})
        }
    }
}
