package org.lerchenflo.schneaggchatv3mp.games.domain

import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlin.time.Clock

/**
 * Hardcoded recap season: the chat selector button shows from mid December until New Year
 * (user, 2026-12-18). Outside that, the recap is only reachable from the developer settings.
 */
object RecapAvailability {

    private const val SEASON_START_DAY = 15

    fun today(): LocalDate = Clock.System.todayIn(TimeZone.currentSystemDefault())

    /** 15 Dec - 31 Dec, gone on 1 Jan */
    fun isChatSelectorButtonVisible(date: LocalDate = today()): Boolean =
        date.month == Month.DECEMBER && date.day >= SEASON_START_DAY

    /**
     * The year the recap covers. In January and February that is still the past year (developer
     * settings) - the server would otherwise default to the new, almost empty year.
     */
    fun recapYear(date: LocalDate = today()): Int =
        if (date.month == Month.JANUARY || date.month == Month.FEBRUARY) date.year - 1 else date.year
}
