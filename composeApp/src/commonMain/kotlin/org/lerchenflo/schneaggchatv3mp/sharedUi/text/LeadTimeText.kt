package org.lerchenflo.schneaggchatv3mp.sharedUi.text

import androidx.compose.runtime.Composable
import kotlinx.datetime.daysUntil
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.utilities.format.millisToLocalDate
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.birthday_tomorrow
import schneaggchatv3mp.composeapp.generated.resources.event_lead_days
import schneaggchatv3mp.composeapp.generated.resources.event_lead_hours
import schneaggchatv3mp.composeapp.generated.resources.event_lead_minutes
import schneaggchatv3mp.composeapp.generated.resources.time_left_days_short
import schneaggchatv3mp.composeapp.generated.resources.schneaggmap_datetime_now
import kotlin.math.roundToInt

private const val MINUTES_PER_DAY = 24 * 60

private data class LeadTimeParts(val days: Int, val hours: Int, val minutes: Int)

private fun splitLeadTime(totalMinutes: Int) = LeadTimeParts(
    days = totalMinutes / MINUTES_PER_DAY,
    hours = (totalMinutes % MINUTES_PER_DAY) / 60,
    minutes = totalMinutes % 60,
)

/** A lead time in minutes as "1 day 2 h 30 min"; zero parts are left out. */
@Composable
fun leadTimeText(totalMinutes: Int): String {
    val parts = splitLeadTime(totalMinutes)
    val texts = mutableListOf<String>()
    if (parts.days > 0) texts += pluralStringResource(Res.plurals.event_lead_days, parts.days, parts.days)
    if (parts.hours > 0) texts += stringResource(Res.string.event_lead_hours, parts.hours)
    if (parts.minutes > 0 || texts.isEmpty()) texts += stringResource(Res.string.event_lead_minutes, parts.minutes)
    return texts.joinToString(" ")
}

/** Same as [leadTimeText], outside of composition (notifications). */
suspend fun leadTimeTextOf(totalMinutes: Int): String {
    val parts = splitLeadTime(totalMinutes)
    val texts = mutableListOf<String>()
    if (parts.days > 0) texts += getPluralString(Res.plurals.event_lead_days, parts.days, parts.days)
    if (parts.hours > 0) texts += getString(Res.string.event_lead_hours, parts.hours)
    if (parts.minutes > 0 || texts.isEmpty()) texts += getString(Res.string.event_lead_minutes, parts.minutes)
    return texts.joinToString(" ")
}

/**
 * How soon [startMillis] is, in one word or number: "9 days", "tomorrow", "3 h", "20 min", and "now"
 * once it is reached. Less than 12 hours ahead the hours say more than "tomorrow".
 */
@Composable
fun timeUntilText(startMillis: Long, nowMillis: Long): String {
    val minutes = ((startMillis - nowMillis) / 60_000.0).roundToInt()
    val days = millisToLocalDate(nowMillis).daysUntil(millisToLocalDate(startMillis))
    return when {
        startMillis <= nowMillis -> stringResource(Res.string.schneaggmap_datetime_now)
        days > 1 -> leadTimeText(days * MINUTES_PER_DAY)
        days == 1 && minutes >= 12 * 60 -> stringResource(Res.string.birthday_tomorrow)
        minutes >= 60 -> leadTimeText((minutes / 60.0).roundToInt() * 60)
        else -> leadTimeText(minutes.coerceAtLeast(1))
    }
}

/**
 * [millisLeft] as one very short text for small labels, rounded: "5 d", on the last day "7 h", in the
 * last hour "20 min" (at least 1).
 * Keywords: time left, remaining, countdown, short, label, days, hours, minutes
 */
@Composable
fun shortTimeLeftText(millisLeft: Long): String {
    val minutes = (millisLeft / 60_000.0).roundToInt()
    return when {
        minutes >= MINUTES_PER_DAY -> stringResource(Res.string.time_left_days_short, (minutes / MINUTES_PER_DAY.toDouble()).roundToInt())
        minutes >= 60 -> stringResource(Res.string.event_lead_hours, (minutes / 60.0).roundToInt())
        else -> stringResource(Res.string.event_lead_minutes, minutes.coerceAtLeast(1))
    }
}
