package org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards

import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material.icons.Icons
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveAvatar
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.moveMillis
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.rememberShareOfTimeLeft
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.jass_back
import schneaggchatv3mp.composeapp.generated.resources.live_jass_computer
import schneaggchatv3mp.composeapp.generated.resources.live_member_offline
import schneaggchatv3mp.composeapp.generated.resources.Res

private val AVATAR_SIZE = 44.dp
private val RING_SIZE = 54.dp
private val SEAT_MAX_WIDTH = 104.dp
private val BACK_WIDTH = 16.dp
private const val BACK_RATIO = 200f / 360f
private const val FADED_ALPHA = 0.5f

/** With five players two of them sit at the same side. */
private val LEFT_CORNERS = setOf(CardPlace.TOP_LEFT, CardPlace.LOW_LEFT)
private val RIGHT_CORNERS = setOf(CardPlace.TOP_RIGHT, CardPlace.LOW_RIGHT)

/** Another player or the running trick is right below them. */
private val PLACES_WITH_LITTLE_ROOM = LEFT_CORNERS + RIGHT_CORNERS + CardPlace.TOP

/** Who sits at the table; [user] null for a computer player. */
internal class CardPlayer(
    val name: String,
    val user: UserIdentity?,
    val isComputer: Boolean,
    val isConnected: Boolean,
    /** The computer plays for this person until they are back. */
    val isAway: Boolean,
    /** Null for the own seat: these cards lie open below the table. */
    val hiddenCards: Int?,
    /** Null while it is not their turn. */
    val turnEndsAt: Long?,
)

/**
 * A player at the table, and what they said: below them, for the seats at the top and bottom beside them, because their card lies there.
 * On a low table only the picture and the name are above each other, everything else is beside them.
 */
@Composable
internal fun CardSeat(
    player: CardPlayer,
    place: CardPlace,
    moveMillis: Long,
    serverNow: () -> Long,
    modifier: Modifier = Modifier,
    /** At the corner of the picture. */
    badge: (@Composable () -> Unit)? = null,
    bubbles: @Composable () -> Unit = {},
) {
    val hasCardsBeside = LocalIsCardTableLow.current && place in PLACES_WITH_LITTLE_ROOM
    val seated = @Composable { SeatedPlayer(player = player, moveMillis = moveMillis, serverNow = serverNow, badge = badge, hasCards = !hasCardsBeside) }
    val beside = @Composable { besideModifier: Modifier ->
        Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = besideModifier) {
            if (hasCardsBeside && player.hiddenCards != null) CardBacks(count = player.hiddenCards)
            bubbles()
        }
    }
    when {
        place == CardPlace.BOTTOM || place == CardPlace.TOP -> {
            Row(verticalAlignment = if (place == CardPlace.TOP) Alignment.Top else Alignment.Bottom, modifier = modifier.fillMaxWidth()) {
                Spacer(modifier = Modifier.weight(1f))
                seated()
                beside(Modifier.weight(1f).padding(start = 8.dp))
            }
        }
        hasCardsBeside -> {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = modifier) {
                if (place in RIGHT_CORNERS) beside(Modifier)
                seated()
                if (place in LEFT_CORNERS) beside(Modifier)
            }
        }
        else -> {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp), modifier = modifier) {
                seated()
                bubbles()
            }
        }
    }
}

/** Picture with the time left around it, name and cards left. */
@Composable
private fun SeatedPlayer(player: CardPlayer, moveMillis: Long, serverNow: () -> Long, badge: (@Composable () -> Unit)?, hasCards: Boolean) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier.widthIn(max = SEAT_MAX_WIDTH),
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (player.turnEndsAt != null) {
                val timeLeft = rememberShareOfTimeLeft(player.turnEndsAt, moveMillis, serverNow)
                CircularProgressIndicator(progress = { timeLeft.value }, modifier = Modifier.size(RING_SIZE))
            }
            SeatPicture(player = player, modifier = Modifier.padding((RING_SIZE - AVATAR_SIZE) / 2))
            if (badge != null) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.align(Alignment.BottomEnd).offset(x = 4.dp, y = 4.dp),
                ) {
                    Box(modifier = Modifier.padding(3.dp)) { badge() }
                }
            }
        }
        Text(
            text = player.name,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold.takeIf { player.turnEndsAt != null },
            color = onCardTableColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (hasCards && player.hiddenCards != null) CardBacks(count = player.hiddenCards)
    }
}

@Composable
internal fun SeatPicture(player: CardPlayer, modifier: Modifier = Modifier, size: Dp = AVATAR_SIZE) {
    if (player.isComputer) {
        LiveAvatar(user = player.user, isBot = true, size = size, modifier = modifier)
        return
    }
    Box(contentAlignment = Alignment.Center, modifier = modifier) {
        val isThere = player.isConnected && !player.isAway
        LiveAvatar(user = player.user, size = size, modifier = Modifier.alpha(if (isThere) 1f else FADED_ALPHA))
        if (!isThere) {
            Icon(
                imageVector = if (player.isConnected) Icons.Default.SmartToy else Icons.Default.WifiOff,
                contentDescription = stringResource(if (player.isConnected) Res.string.live_jass_computer else Res.string.live_member_offline),
                tint = onCardTableColor,
            )
        }
    }
}

@Composable
private fun CardBacks(count: Int) {
    // As high without cards, so the player doesn't move after the last trick
    Row(horizontalArrangement = Arrangement.spacedBy(-BACK_WIDTH * 0.6f), modifier = Modifier.height(BACK_WIDTH / BACK_RATIO)) {
        repeat(count) { CardBack(width = BACK_WIDTH) }
    }
}

/** The back every deck has here. */
@Composable
internal fun CardBack(width: Dp, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(Res.drawable.jass_back),
        contentDescription = null,
        modifier = modifier.width(width).aspectRatio(BACK_RATIO),
    )
}

/** What a player has said in the bidding, [isHighest] for the bid to beat. */
@Composable
internal fun CardBid(text: String, isHighest: Boolean) {    Text(
        text = text,
        style = if (isHighest) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold.takeIf { isHighest },
        color = if (isHighest) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .background(if (isHighest) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface, MaterialTheme.shapes.medium)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}
