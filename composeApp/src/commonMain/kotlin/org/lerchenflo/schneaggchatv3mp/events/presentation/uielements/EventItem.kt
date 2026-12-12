package org.lerchenflo.schneaggchatv3mp.events.presentation.uielements

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Badge
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.events.domain.Event
import org.lerchenflo.schneaggchatv3mp.events.domain.EventCategories
import org.lerchenflo.schneaggchatv3mp.events.domain.EventParticipationStatus
import org.lerchenflo.schneaggchatv3mp.events.domain.EventTagInfo
import org.lerchenflo.schneaggchatv3mp.events.domain.icon
import org.lerchenflo.schneaggchatv3mp.events.domain.isFree
import org.lerchenflo.schneaggchatv3mp.events.domain.isSignupClosed
import org.lerchenflo.schneaggchatv3mp.events.domain.labelRes
import org.lerchenflo.schneaggchatv3mp.sharedUi.picture.ProfilePictureView
import org.lerchenflo.schneaggchatv3mp.utilities.format.millisToString
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.event_ended
import schneaggchatv3mp.composeapp.generated.resources.event_going_count
import schneaggchatv3mp.composeapp.generated.resources.event_going_count_of_max
import schneaggchatv3mp.composeapp.generated.resources.event_new_badge
import schneaggchatv3mp.composeapp.generated.resources.event_signup_until
import schneaggchatv3mp.composeapp.generated.resources.event_started
import schneaggchatv3mp.composeapp.generated.resources.event_starts_in
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun EventItem(
    event: Event,
    creatorProfilePictureUrl: String?,
    isOwnEvent: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    ownStatus: EventParticipationStatus? = null,
    isUnseen: Boolean = false,
    goingCount: Int = 0,
    /** The event's tags and the own tag it fits, null without tags. */
    tagInfo: EventTagInfo? = null,
    descriptionMaxLines: Int = Int.MAX_VALUE,
    /** Full-width row under the card's content, e.g. the answer wall's buttons. */
    bottomContent: (@Composable ColumnScope.() -> Unit)? = null,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            // Dismissed events stay in the list but step back visually
            .alpha(if (ownStatus == EventParticipationStatus.DISMISSED) DISMISSED_CARD_ALPHA else 1f)
            .clickable(onClick = onClick),
        colors = if (isOwnEvent) {
            CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        } else {
            CardDefaults.cardColors()
        },
        border = if (isOwnEvent) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
        } else {
            null
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        color = if (isOwnEvent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = EventCategories.icon(event.categoryId),
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                    tint = if (isOwnEvent) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = event.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isOwnEvent) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )

                    if (isUnseen) {
                        Badge(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ) {
                            Text(
                                text = stringResource(Res.string.event_new_badge),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                    }

                    if (ownStatus == EventParticipationStatus.ACCEPTED || ownStatus == EventParticipationStatus.MAYBE) {
                        Icon(
                            imageVector = ownStatus.icon(),
                            contentDescription = stringResource(ownStatus.labelRes()),
                            tint = if (isOwnEvent) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }

                    Icon(
                        imageVector = event.visibility.icon(),
                        contentDescription = stringResource(event.visibility.labelRes()),
                        tint = if (isOwnEvent) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )

                    if (!creatorProfilePictureUrl.isNullOrBlank()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        ProfilePictureView(
                            filepath = creatorProfilePictureUrl,
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                        )
                    }
                }
                if (event.description.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = event.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isOwnEvent) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = descriptionMaxLines,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                val secondaryTextColor = if (isOwnEvent) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = millisToString(event.startDate, "dd.MM.yyyy HH:mm"),
                        style = MaterialTheme.typography.bodySmall,
                        color = secondaryTextColor,
                        maxLines = 1,
                        softWrap = false
                    )
                    val maxUsers = event.maxUsers
                    // With a cap the count always shows, so a full event is visible before opening it
                    if (goingCount > 0 || maxUsers != null) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (maxUsers != null) {
                                stringResource(Res.string.event_going_count_of_max, goingCount, maxUsers)
                            } else {
                                stringResource(Res.string.event_going_count, goingCount)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = secondaryTextColor,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    if (!event.isFree()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = event.entryFeeText(),
                            style = MaterialTheme.typography.bodySmall,
                            color = secondaryTextColor,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                EventStartCountdownTimer(
                    startDate = event.startDate,
                    closeDate = event.closeDate,
                    textColor = secondaryTextColor
                )
                // Only while it still matters; after it the people going don't need it anymore
                event.signupDeadline?.takeIf { !event.isSignupClosed(Clock.System.now().toEpochMilliseconds()) }?.let { deadline ->
                    Text(
                        text = stringResource(Res.string.event_signup_until, millisToString(deadline, "dd.MM.yyyy HH:mm")),
                        style = MaterialTheme.typography.bodySmall,
                        color = secondaryTextColor
                    )
                }
                tagInfo?.let { EventTagLine(info = it, textColor = secondaryTextColor) }
            }
        }
        if (bottomContent != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                content = bottomContent
            )
        }
    }
}

private const val DISMISSED_CARD_ALPHA = 0.5f

@Composable
private fun EventStartCountdownTimer(
    startDate: Long,
    closeDate: Long?,
    textColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    modifier: Modifier = Modifier
) {
    var nowMillis by remember { mutableStateOf(Clock.System.now().toEpochMilliseconds()) }

    // Only tick while something is actually counting down. Once the event has started and either
    // has no close date or has already ended, the rendered text is constant - a per-row 1s loop
    // would recompose every visible list item forever for no visible change.
    val needsTicking = nowMillis < startDate || (closeDate != null && nowMillis < closeDate)

    LaunchedEffect(startDate, closeDate, needsTicking) {
        while (needsTicking) {
            delay(1000L.milliseconds)
            nowMillis = Clock.System.now().toEpochMilliseconds()
        }
    }

    val timeRemaining = (startDate - nowMillis).coerceAtLeast(0L)

    val text = when {
        timeRemaining > 0 -> {
            val d = timeRemaining / (24 * 60 * 60 * 1000)
            val h = ((timeRemaining / (60 * 60 * 1000)) % 24).toString().padStart(2, '0')
            val m = ((timeRemaining / (60 * 1000)) % 60).toString().padStart(2, '0')
            val s = ((timeRemaining / 1000) % 60).toString().padStart(2, '0')

            val formattedTime = if (d > 0) {
                "${d}d $h:$m:$s"
            } else {
                "$h:$m:$s"
            }
            stringResource(Res.string.event_starts_in, formattedTime)
        }
        closeDate != null && nowMillis >= closeDate -> {
            stringResource(Res.string.event_ended)
        }
        else -> {
            stringResource(Res.string.event_started)
        }
    }

    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = textColor,
        maxLines = 1,
        softWrap = false,
        modifier = modifier
    )
}

