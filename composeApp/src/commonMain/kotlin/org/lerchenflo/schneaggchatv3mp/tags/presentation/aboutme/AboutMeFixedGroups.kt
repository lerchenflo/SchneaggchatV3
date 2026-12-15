package org.lerchenflo.schneaggchatv3mp.tags.presentation.aboutme

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Link
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.sharedUi.pickers.GermanTagHint
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.currentAppLanguage
import org.lerchenflo.schneaggchatv3mp.tags.domain.RELATIONSHIP_SINGLE_ID
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagCategoryGroup
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagGroupKind
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.tag_no_answer
import schneaggchatv3mp.composeapp.generated.resources.tag_one_choice_hint
import schneaggchatv3mp.composeapp.generated.resources.tag_partner_link
import schneaggchatv3mp.composeapp.generated.resources.tag_partner_link_info
import schneaggchatv3mp.composeapp.generated.resources.tag_partner_mutual
import schneaggchatv3mp.composeapp.generated.resources.tag_partner_title
import schneaggchatv3mp.composeapp.generated.resources.tag_partner_unlink
import schneaggchatv3mp.composeapp.generated.resources.tag_partner_waiting

/**
 * A one-choice group in the picker (relationship, gender; user, 2026-12-03): its tags as radio
 * buttons plus "no answer"; a relationship other than "single" can link a friend as [partner].
 */
@Composable
internal fun OneChoiceContent(
    group: TagCategoryGroup,
    partner: PartnerInfo?,
    onAction: (AboutMeAction) -> Unit,
) {
    val language = currentAppLanguage()
    val groupId = group.category.id
    val selectedId = group.entries.firstOrNull { it.selected }?.tag?.id

    Text(
        text = stringResource(Res.string.tag_one_choice_hint),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    group.entries.forEach { option ->
        ChoiceRow(
            text = option.tag.names.nameFor(language),
            selected = option.selected,
            onClick = { onAction(AboutMeAction.OnOneChoiceSelect(groupId, option.tag.id)) },
            hint = { GermanTagHint(names = option.tag.names, language = language) },
        )
    }
    ChoiceRow(
        text = stringResource(Res.string.tag_no_answer),
        selected = selectedId == null,
        onClick = { onAction(AboutMeAction.OnOneChoiceSelect(groupId, null)) },
    )

    val canHavePartner = group.category.group?.kind == TagGroupKind.RELATIONSHIP && selectedId != null && selectedId != RELATIONSHIP_SINGLE_ID
    if (canHavePartner) {
        PartnerCard(partner = partner, onAction = onAction)
    }
}

@Composable
private fun ChoiceRow(text: String, selected: Boolean, onClick: () -> Unit, hint: @Composable () -> Unit = {}) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Column {
            Text(text = text, style = MaterialTheme.typography.bodyLarge)
            hint()
        }
    }
}

/** The linked partner with whether it is mutual, or the way to link one (friends only). */
@Composable
private fun PartnerCard(partner: PartnerInfo?, onAction: (AboutMeAction) -> Unit) {
    Text(
        text = stringResource(Res.string.tag_partner_title),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 8.dp)
    )
    if (partner == null) {
        OutlinedCard(modifier = Modifier.fillMaxWidth().clickable { onAction(AboutMeAction.OnPartnerPickClick) }) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(16.dp)) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = stringResource(Res.string.tag_partner_link), style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = stringResource(Res.string.tag_partner_link_info),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(imageVector = Icons.Default.Link, contentDescription = null)
            }
        }
        return
    }
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 4.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = partner.name, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = if (partner.mutual) stringResource(Res.string.tag_partner_mutual)
                    else stringResource(Res.string.tag_partner_waiting, partner.name),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = { onAction(AboutMeAction.OnPartnerUnlink) }) {
                Text(text = stringResource(Res.string.tag_partner_unlink))
            }
        }
    }
}
