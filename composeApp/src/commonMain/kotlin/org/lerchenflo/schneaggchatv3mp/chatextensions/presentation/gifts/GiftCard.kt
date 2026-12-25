package org.lerchenflo.schneaggchatv3mp.chatextensions.presentation.gifts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PriorityHigh
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.delete
import schneaggchatv3mp.composeapp.generated.resources.gifts_added_by
import schneaggchatv3mp.composeapp.generated.resources.gifts_bought
import schneaggchatv3mp.composeapp.generated.resources.gifts_bought_by
import schneaggchatv3mp.composeapp.generated.resources.gifts_bought_undo
import schneaggchatv3mp.composeapp.generated.resources.gifts_edit
import schneaggchatv3mp.composeapp.generated.resources.gifts_important
import schneaggchatv3mp.composeapp.generated.resources.gifts_join
import schneaggchatv3mp.composeapp.generated.resources.gifts_open_link
import schneaggchatv3mp.composeapp.generated.resources.gifts_participant_count
import schneaggchatv3mp.composeapp.generated.resources.gifts_share

@Composable
internal fun GiftCard(gift: GiftUi, isBusy: Boolean, onAction: (GiftListAction) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            contentColor = MaterialTheme.colorScheme.onSurface
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            GiftTitle(gift = gift, isBusy = isBusy, onAction = onAction)
            if (gift.isImportant) IconLine(icon = Icons.Default.PriorityHigh, text = stringResource(Res.string.gifts_important))
            GiftPrice(gift = gift)
            Text(
                text = pluralStringResource(Res.plurals.gifts_participant_count, gift.participantCount, gift.participantCount),
                style = MaterialTheme.typography.bodyMedium
            )
            gift.link?.let { LinkButton(link = it) }
            gift.givers?.let { GiversArea(giftId = gift.itemId, givers = it, isBusy = isBusy, onAction = onAction) }
        }
    }
}

@Composable
private fun GiftTitle(gift: GiftUi, isBusy: Boolean, onAction: (GiftListAction) -> Unit) {
    Row(verticalAlignment = Alignment.Top) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = gift.title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = stringResource(Res.string.gifts_added_by, gift.addedByName),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (gift.canEdit) {
            IconButton(onClick = { onAction(GiftListAction.OnEditClick(gift.itemId)) }, enabled = !isBusy) {
                Icon(Icons.Default.Edit, contentDescription = stringResource(Res.string.gifts_edit))
            }
        }
        if (gift.canDelete) {
            IconButton(onClick = { onAction(GiftListAction.OnDeleteClick(gift.itemId)) }, enabled = !isBusy) {
                Icon(Icons.Default.Delete, contentDescription = stringResource(Res.string.delete))
            }
        }
    }
}

@Composable
private fun GiftPrice(gift: GiftUi) {
    val share = gift.givers?.shareText?.let { stringResource(Res.string.gifts_share, it) }
    val text = listOfNotNull(gift.priceText, share).joinToString(" · ")
    if (text.isNotEmpty()) Text(text = text, style = MaterialTheme.typography.titleSmall)
}

@Composable
private fun LinkButton(link: String) {
    val uriHandler = LocalUriHandler.current
    TextButton(onClick = { runCatching { uriHandler.openUri(link) } }) {
        IconLine(icon = Icons.Default.Link, text = stringResource(Res.string.gifts_open_link))
    }
}

/** Everything the birthday person must not see. */
@Composable
private fun GiversArea(giftId: String, givers: GiftGiversUi, isBusy: Boolean, onAction: (GiftListAction) -> Unit) {
    if (givers.names.isNotEmpty()) {
        Text(
            text = givers.names.joinToString(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    if (givers.boughtByName != null) {
        IconLine(icon = Icons.Default.ShoppingBag, text = stringResource(Res.string.gifts_bought_by, givers.boughtByName))
    }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.CenterVertically
    ) {
        FilterChip(
            selected = givers.isIn,
            // Leaving would also take back that it was bought
            enabled = !isBusy && !givers.isBoughtByMe,
            onClick = { onAction(GiftListAction.OnParticipateClick(giftId)) },
            label = { Text(stringResource(Res.string.gifts_join)) }
        )
        when {
            givers.isBoughtByMe -> TextButton(onClick = { onAction(GiftListAction.OnBoughtUndoClick(giftId)) }, enabled = !isBusy) {
                Text(stringResource(Res.string.gifts_bought_undo))
            }
            givers.boughtByName == null -> TextButton(onClick = { onAction(GiftListAction.OnBoughtClick(giftId)) }, enabled = !isBusy) {
                Text(stringResource(Res.string.gifts_bought))
            }
        }
    }
}

@Composable
private fun IconLine(icon: ImageVector, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}
