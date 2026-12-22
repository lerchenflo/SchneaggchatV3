package org.lerchenflo.schneaggchatv3mp.games.domain.cchallenge

import org.lerchenflo.schneaggchatv3mp.games.domain.engine.ScoredGameRules

private const val MAX_TRIES = 3

/** Points for solving on the first, second and third try. */
private val POINTS_BY_TRY = listOf(100, 60, 30)

/** The player's progress on the challenge of [epochDay]. */
data class CChallengeGame(
    val epochDay: Long,
    val challenge: CChallenge,
    val isStarted: Boolean = false,
    val isFinished: Boolean = false,
    val solved: Boolean = false,
    val triesUsed: Int = 0,
    /** Wrong answers so far: option indices, or code line indices for FIX_SYNTAX. */
    val wrongPicks: Set<Int> = emptySet(),
    /** ORDER_LINES: pool indices in the order the player placed them. */
    val orderPicked: List<Int> = emptyList(),
    /** ORDER_LINES: how many lines of the last wrong submission were in the right place. */
    val orderCorrectCount: Int? = null,
    val score: Int = 0,
) {
    val triesLeft: Int get() = MAX_TRIES - triesUsed
}

sealed interface CChallengeMove {
    data object Start : CChallengeMove

    /** FILL_BLANK / PREDICT_OUTPUT: an answer option was picked. */
    data class SelectOption(val index: Int) : CChallengeMove

    /** FIX_SYNTAX: a code line was tapped. */
    data class SelectLine(val index: Int) : CChallengeMove

    /** ORDER_LINES: a pool line was appended to the answer. */
    data class PickOrderLine(val poolIndex: Int) : CChallengeMove

    /** ORDER_LINES: an answer line was put back into the pool. */
    data class RemoveOrderLine(val position: Int) : CChallengeMove
    data object SubmitOrder : CChallengeMove
}

/** Rules of the daily challenge. No randomness of its own: the challenge follows from the day. */
class CChallengeEngine : ScoredGameRules<CChallengeGame, CChallengeMove> {

    /** The untouched challenge of [epochDay]; the same day always gives the same one. */
    fun newGame(epochDay: Long): CChallengeGame =
        CChallengeGame(epochDay = epochDay, challenge = generateDailyCChallenge(epochDay))

    fun restore(epochDay: Long, saved: CChallengeSnapshot): CChallengeGame {
        val game = newGame(epochDay)
        return game.copy(
            isStarted = !saved.isFinished,
            isFinished = saved.isFinished,
            solved = saved.solved,
            triesUsed = saved.triesUsed,
            wrongPicks = saved.wrongPicks,
            // Drop picks that do not fit the regenerated challenge (e.g. after the pool changed in an update)
            orderPicked = saved.orderPicked.filter { it in game.challenge.orderPool.indices }.distinct(),
            orderCorrectCount = saved.orderCorrectCount,
            score = saved.score,
        )
    }

    override fun apply(state: CChallengeGame, move: CChallengeMove): CChallengeGame {
        if (state.isFinished || (!state.isStarted && move != CChallengeMove.Start)) return state
        return when (move) {
            CChallengeMove.Start -> state.copy(isStarted = true)
            is CChallengeMove.SelectOption -> selectOption(state, move.index)
            is CChallengeMove.SelectLine -> selectLine(state, move.index)
            is CChallengeMove.PickOrderLine -> pickOrderLine(state, move.poolIndex)
            is CChallengeMove.RemoveOrderLine -> removeOrderLine(state, move.position)
            CChallengeMove.SubmitOrder -> submitOrder(state)
        }
    }

    override fun isOver(state: CChallengeGame): Boolean = state.isFinished

    override fun score(state: CChallengeGame): Long = state.score.toLong()

    private fun selectOption(state: CChallengeGame, index: Int): CChallengeGame {
        if (index in state.wrongPicks || index !in state.challenge.options.indices) return state
        return evaluate(state, correct = index == state.challenge.correctOption, pick = index)
    }

    private fun selectLine(state: CChallengeGame, index: Int): CChallengeGame {
        val challenge = state.challenge
        if (challenge.type != CChallengeType.FIX_SYNTAX) return state
        if (index in state.wrongPicks || challenge.codeLines.getOrNull(index).isNullOrBlank()) return state
        return evaluate(state, correct = index == challenge.highlightLine, pick = index)
    }

    private fun pickOrderLine(state: CChallengeGame, poolIndex: Int): CChallengeGame =
        if (poolIndex in state.orderPicked || poolIndex !in state.challenge.orderPool.indices) state
        else state.copy(orderPicked = state.orderPicked + poolIndex)

    private fun removeOrderLine(state: CChallengeGame, position: Int): CChallengeGame =
        if (position !in state.orderPicked.indices) state
        else state.copy(orderPicked = state.orderPicked.filterIndexed { index, _ -> index != position })

    private fun submitOrder(state: CChallengeGame): CChallengeGame {
        val challenge = state.challenge
        if (state.orderPicked.size != challenge.orderPool.size) return state
        // Compared without indentation: two identical "}" lines are interchangeable
        val answer = state.orderPicked.map { challenge.orderPool[it].trim() }
        val solution = challenge.orderSolution
        val correctCount = answer.indices.count { answer[it] == solution[it] }
        return evaluate(
            state.copy(orderCorrectCount = correctCount),
            correct = correctCount == solution.size,
            pick = null,
        )
    }

    /** Uses up one try; the challenge is over once it is solved or no try is left. */
    private fun evaluate(state: CChallengeGame, correct: Boolean, pick: Int?): CChallengeGame {
        val triesUsed = state.triesUsed + 1
        val answered = state.copy(triesUsed = triesUsed, wrongPicks = state.wrongPicks + listOfNotNull(pick))
        if (!correct && triesUsed < MAX_TRIES) return answered
        return answered.copy(
            isStarted = false,
            isFinished = true,
            solved = correct,
            score = if (correct) POINTS_BY_TRY[triesUsed - 1] else 0,
        )
    }
}
