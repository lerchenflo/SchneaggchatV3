package org.lerchenflo.schneaggchatv3mp.games.presentation.live.rodeo

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MAX_RODEO_CHARGES
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RodeoMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RodeoRider
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LIVE_CONTENT_MAX_WIDTH
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveAvatar
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LivePlayerLine
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveTimer
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveWatchingNote
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_blockfall_out
import schneaggchatv3mp.composeapp.generated.resources.live_rodeo_incoming
import schneaggchatv3mp.composeapp.generated.resources.live_rodeo_lead
import schneaggchatv3mp.composeapp.generated.resources.live_rodeo_out
import schneaggchatv3mp.composeapp.generated.resources.live_rodeo_send

private const val OUT_ALPHA = 0.4f
/** More would cover the track. */
private const val MAX_RIDERS_OUT_OF_SIGHT = 3

/** Everybody with points and hits left. A tap on somebody sends them the own ravens. */
@Composable
internal fun RodeoRanking(state: RodeoLiveState, match: RodeoMatch, onTargetClick: (userId: String) -> Unit, modifier: Modifier = Modifier) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = modifier) {
        // Without keys: the row would follow whoever falls back and hide the first places
        items(match.ranking) { rider ->
            val isOwn = rider.userId == state.ownUserId
            RiderChip(
                rider = rider,
                user = state.users[rider.userId],
                // The own points are here before the server has them
                score = if (isOwn) state.run?.score ?: rider.score else rider.score,
                isOwn = isOwn,
                onClick = { onTargetClick(rider.userId) }.takeIf { !isOwn && !rider.isOut && state.canSendRavens },
            )
        }
    }
}

@Composable
private fun RiderChip(rider: RodeoRider, user: UserIdentity?, score: Int, isOwn: Boolean, onClick: (() -> Unit)?) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick ?: {},
        enabled = onClick != null,
        shape = MaterialTheme.shapes.medium,
        color = if (isOwn) scheme.primaryContainer else scheme.surfaceVariant,
        contentColor = if (isOwn) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
        modifier = Modifier
            .alpha(if (rider.isOut) OUT_ALPHA else 1f)
            .then(if (onClick != null) Modifier.border(2.dp, scheme.primary, MaterialTheme.shapes.medium) else Modifier),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
            LiveAvatar(user = user, size = 32.dp)
            Column {
                Text(
                    text = user?.name.text(),
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 72.dp),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(text = score.toString(), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    HitsLeft(rider)
                }
            }
        }
    }
}

@Composable
private fun HitsLeft(rider: RodeoRider) {
    if (rider.isOut) {
        Text(text = stringResource(Res.string.live_blockfall_out), style = MaterialTheme.typography.labelSmall)
        return
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(imageVector = Icons.Default.Favorite, contentDescription = null, modifier = Modifier.size(12.dp))
        Text(text = rider.hitsLeft.toString(), style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
internal fun SendRavensButton(charges: Int, isEnabled: Boolean, onClick: () -> Unit) {
    Button(onClick = onClick, enabled = isEnabled) {
        Text(text = "${stringResource(Res.string.live_rodeo_send)} $charges/$MAX_RODEO_CHARGES", textAlign = TextAlign.Center)
    }
}

@Composable
internal fun IncomingRavensBanner(senderName: String) {
    val scheme = MaterialTheme.colorScheme
    Surface(shape = MaterialTheme.shapes.medium, color = scheme.errorContainer, contentColor = scheme.onErrorContainer) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
            Icon(imageVector = Icons.Default.Warning, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(text = stringResource(Res.string.live_rodeo_incoming, senderName), style = MaterialTheme.typography.titleSmall)
        }
    }
}

/** An arrow with the lead for the closest riders that are not in the picture. */
@Composable
internal fun RidersOutOfSight(state: RodeoLiveState) {
    val riders = state.ridersOutOfSight.take(MAX_RIDERS_OUT_OF_SIGHT)
    if (riders.isEmpty()) return
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        riders.forEach { (rider, lead) ->
            Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onSurfaceVariant) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)) {
                    if (lead < 0) Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(14.dp))
                    Text(
                        text = "${state.users[rider.userId]?.name.text()} ${stringResource(Res.string.live_rodeo_lead, if (lead < 0) -lead else lead)}",
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 110.dp),
                    )
                    if (lead > 0) Icon(imageVector = Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(14.dp))
                }
            }
        }
    }
}

/** For who is out or only looks on. */
@Composable
internal fun RodeoWatching(state: RodeoLiveState, match: RodeoMatch, serverNow: () -> Long, modifier: Modifier = Modifier) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = modifier.widthIn(max = LIVE_CONTENT_MAX_WIDTH).fillMaxSize().padding(horizontal = 16.dp)) {
        item { LiveTimer(endsAt = match.endsAt, serverNow = serverNow, startsAt = match.startsAt) }
        item {
            if (state.ownRider == null) {
                LiveWatchingNote()
            } else {
                Text(
                    text = stringResource(Res.string.live_rodeo_out),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 16.dp),
                )
            }
        }
        itemsIndexed(match.ranking, key = { _, rider -> rider.userId }) { index, rider ->
            val user = state.users[rider.userId]
            LivePlayerLine(
                place = index + 1,
                user = user,
                name = user?.name.text(),
                isOwn = rider.userId == state.ownUserId,
                detail = if (rider.isOut) stringResource(Res.string.live_blockfall_out) else "❤️ ${rider.hitsLeft}",
            ) {
                Text(text = rider.score.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}
