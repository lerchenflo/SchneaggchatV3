package org.lerchenflo.schneaggchatv3mp.games.presentation.cchallenge

import org.lerchenflo.schneaggchatv3mp.games.domain.cchallenge.CChallengeGame
import org.lerchenflo.schneaggchatv3mp.games.domain.cchallenge.CChallengeMove
import org.lerchenflo.schneaggchatv3mp.games.domain.cchallenge.CChallengeStreak

sealed interface CChallengeAction {
    /** The player starts today's challenge or answers it. */
    data class Play(val move: CChallengeMove) : CChallengeAction
    /** Screen is leaving (back, rotation, tab switch): keep the progress for the next visit. */
    data object Leave : CChallengeAction
    /** The screen noticed a possible day change (midnight passed or app resumed). */
    data object CheckDayChanged : CChallengeAction
}

data class CChallengeState(
    val game: CChallengeGame,
    val elapsedMillis: Long = 0L,
    val streak: CChallengeStreak = CChallengeStreak(),
)
