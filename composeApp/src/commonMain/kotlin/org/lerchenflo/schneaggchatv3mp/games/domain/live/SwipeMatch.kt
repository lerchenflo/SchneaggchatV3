package org.lerchenflo.schneaggchatv3mp.games.domain.live

/** Swipe where the arrow points, the other way, or not at all. */
enum class SwipeRule { ALONG, AGAINST, DONT }

/** [turnsFrom]: points there at first and has turned to [points] after half of the round, which is what counts. */
data class SwipeArrow(val points: MazeDirection, val rule: SwipeRule, val turnsFrom: MazeDirection?)

/** Everybody sees the same [arrows] from [startsAt] on, in server time; they are swiped from the first to the last. */
data class SwipeRound(val number: Int, val arrows: List<SwipeArrow>, val startsAt: Long, val endsAt: Long) {
    /** An arrow not to swipe is only wrong when somebody does. */
    val swipesNeeded: Int get() = arrows.count { it.rule != SwipeRule.DONT }.coerceAtLeast(1)

    val isOnlyWaiting: Boolean get() = arrows.all { it.rule == SwipeRule.DONT }
}

/** [wasEverybodyWrong]: nobody is out then. */
data class SwipeRoundEnd(val round: Int, val outIds: Set<String>, val wasEverybodyWrong: Boolean, val fastestId: String?, val fastestMillis: Long?)

/** [rounds] they got right; out in the same round is the same place. */
data class SwipeStanding(val userId: String, val place: Int, val rounds: Int, val bestReactionMillis: Long?)

/** Swipe: the same arrow for everybody, whoever gets it wrong is out, and the last one left wins. */
data class SwipeMatch(
    /** Null only when the user came back into a lobby whose match is already over. */
    val round: SwipeRound? = null,
    /** Everybody who has played, in the order of the first round. */
    val playerIds: List<String> = emptyList(),
    val aliveIds: Set<String> = emptySet(),
    /** Have swiped in this round, right or wrong. */
    val answeredIds: Set<String> = emptySet(),
    /** Set while the round is over. */
    val roundEnd: SwipeRoundEnd? = null,
    /** Set when the match is over. */
    val end: SwipeEnd? = null,
) : LiveMatch

data class SwipeEnd(val winnerIds: Set<String>, val standings: List<SwipeStanding>)

/** All swipes of [round] at once, there is only one answer. [reactionMillis] counts from the moment this device showed the arrow. */
data class SwipeAnswer(val round: Int, val directions: List<MazeDirection>, val reactionMillis: Long) : LiveMove
