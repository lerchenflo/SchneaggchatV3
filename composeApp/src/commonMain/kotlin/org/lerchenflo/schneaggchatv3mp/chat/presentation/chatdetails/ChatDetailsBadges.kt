package org.lerchenflo.schneaggchatv3mp.chat.presentation.chatdetails

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.sharedUi.badges.BadgeColor
import org.lerchenflo.schneaggchatv3mp.sharedUi.badges.InfoBadge
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.formatCountdown
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.rememberCountdownMillis
import org.lerchenflo.schneaggchatv3mp.utilities.format.isBirthdayToday
import org.lerchenflo.schneaggchatv3mp.utilities.format.iso8601DateFormatter
import org.lerchenflo.schneaggchatv3mp.utilities.format.millisToString
import org.lerchenflo.schneaggchatv3mp.utilities.ui.SnackbarManager
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.birthday_label
import schneaggchatv3mp.composeapp.generated.resources.group_expired
import schneaggchatv3mp.composeapp.generated.resources.group_expires_at
import schneaggchatv3mp.composeapp.generated.resources.group_timer_label
import kotlin.time.Clock
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.ProfileHobbies
import org.lerchenflo.schneaggchatv3mp.sharedUi.badges.HobbyBadge
import org.lerchenflo.schneaggchatv3mp.sharedUi.badges.MoreHobbiesBadge

/**
 * The facts of a chat as small two-part badges (label | value, like the badges of a GitHub readme)
 * in one centered row under the profile picture, wrapping onto more lines: the group's delete
 * timer, the friend's birthday and the user's hobbies (the shown ones, then "+N" for the full
 * list). Nothing is drawn while there is nothing to show.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChatDetailsBadgeRow(
    groupExpiresAt: Long?,
    birthDate: String?,
    hobbies: ProfileHobbies,
    onBirthdayClick: () -> Unit,
    onShowAllHobbiesClick: () -> Unit,
    modifier: Modifier = Modifier,
    timerModifier: Modifier = Modifier,
) {
    if (groupExpiresAt == null && birthDate == null && hobbies.all.isEmpty()) return

    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        groupExpiresAt?.let { GroupTimerBadge(expiresAt = it, modifier = timerModifier) }

        birthDate?.let { BirthdayBadge(birthDate = it, onClick = onBirthdayClick) }

        hobbies.shown.forEach { HobbyBadge(profileHobby = it) }

        if (hobbies.moreCount > 0) {
            MoreHobbiesBadge(
                moreCount = hobbies.moreCount,
                totalCount = hobbies.all.size,
                onClick = onShowAllHobbiesClick
            )
        }

    }
}

/**
 * Countdown of a group's delete timer, shown to every member; a tap tells the exact time. Admins
 * change the timer through the ⋮ of the chat details.
 */
@Composable
private fun GroupTimerBadge(
    expiresAt: Long,
    modifier: Modifier = Modifier,
) {
    val timeRemaining = rememberCountdownMillis(key = expiresAt) {
        expiresAt - Clock.System.now().toEpochMilliseconds()
    }
    val exactTime = stringResource(
        Res.string.group_expires_at,
        millisToString(expiresAt, format = "dd.MM.yyyy HH:mm")
    )

    InfoBadge(
        icon = Icons.Default.Schedule,
        label = stringResource(Res.string.group_timer_label),
        value = if (timeRemaining > 0) formatCountdown(timeRemaining) else stringResource(Res.string.group_expired),
        valueColor = BadgeColor.CORAL,
        onClick = { SnackbarManager.showMessage(exactTime) },
        modifier = modifier
    )
}

/** A friend's birthday ([birthDate] in ISO 8601), highlighted on the day itself. */
@Composable
private fun BirthdayBadge(
    birthDate: String,
    onClick: () -> Unit,
) {
    val isToday = remember(birthDate) { isBirthdayToday(birthDate) }
    val date = iso8601DateFormatter(iso8601Format = birthDate, format = "dd.MM.")

    InfoBadge(
        icon = Icons.Default.Cake,
        label = stringResource(Res.string.birthday_label),
        value = if (isToday) "$date 🎂" else date,
        valueColor = if (isToday) BadgeColor.PINK else BadgeColor.SKY,
        onClick = onClick
    )
}
