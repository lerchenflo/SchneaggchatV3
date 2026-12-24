package org.lerchenflo.schneaggchatv3mp.games.domain.yatzi

import org.lerchenflo.schneaggchatv3mp.games.domain.GamePlayer
import org.lerchenflo.schneaggchatv3mp.games.domain.engine.SharedDeviceGameRules
import kotlin.random.Random

private const val DICE_COUNT = 5
internal const val YATZI_ROLLS_PER_TURN = 3
private const val BONUS_THRESHOLD = 63
private const val BONUS_POINTS = 35

/** One row of the scorecard. [face] is the number that counts in the upper section, null in the lower one. */
enum class YatziCategory(val face: Int? = null) {
    ONES(1),
    TWOS(2),
    THREES(3),
    FOURS(4),
    FIVES(5),
    SIXES(6),
    ONE_PAIR,
    TWO_PAIRS,
    THREE_OF_A_KIND,
    FOUR_OF_A_KIND,
    SMALL_STRAIGHT,
    LARGE_STRAIGHT,
    FULL_HOUSE,
    CHANCE,
    YAHTZEE;

    val isUpper: Boolean get() = face != null

    /** Upper section: three of the number, what every row needs on average to reach the bonus. */
    val bonusPaceScore: Int? get() = face?.let { it * 3 }
}

data class YatziDie(
    val value: Int = 1,
    val isKept: Boolean = false,
)

data class YatziPlayer(
    val player: GamePlayer,
    val scores: Map<YatziCategory, Int> = emptyMap(),
) {
    val upperScore: Int get() = scores.filterKeys { it.isUpper }.values.sum()
    val bonus: Int get() = if (upperScore >= BONUS_THRESHOLD) BONUS_POINTS else 0
    val lowerScore: Int get() = scores.filterKeys { !it.isUpper }.values.sum()
    val totalScore: Int get() = upperScore + bonus + lowerScore
}

data class YatziGame(
    val players: List<YatziPlayer>,
    val currentPlayerIndex: Int = 0,
    /** 0 means the current player has not rolled yet. */
    val currentRollCount: Int = 0,
    val dice: List<YatziDie> = List(DICE_COUNT) { YatziDie() },
) {
    val rollsLeft: Int get() = YATZI_ROLLS_PER_TURN - currentRollCount

    /** Everybody has filled every category. */
    val isOver: Boolean get() = players.all { it.scores.size == YatziCategory.entries.size }

    /** The best player, or all of them after a tie; empty while the game runs. */
    val winners: List<YatziPlayer>
        get() {
            if (!isOver) return emptyList()
            val bestScore = players.maxOfOrNull { it.totalScore }
            return players.filter { it.totalScore == bestScore }
        }

    val canRoll: Boolean get() = rollsLeft > 0 && !isOver
    val canScore: Boolean get() = currentRollCount > 0 && !isOver

    /** What the dice on the table are worth in [category]. */
    fun potentialScore(category: YatziCategory): Int = scoreDice(category, dice.map { it.value })
}

sealed interface YatziMove {
    data object RollDice : YatziMove
    data class ToggleDie(val index: Int) : YatziMove
    data class SelectCategory(val category: YatziCategory) : YatziMove
}

class YatziEngine(
    private val random: Random = Random.Default,
) : SharedDeviceGameRules<YatziGame, YatziMove> {

    fun newGame(players: List<GamePlayer>) = YatziGame(players = players.map { YatziPlayer(it) })

    override fun apply(state: YatziGame, move: YatziMove): YatziGame = when (move) {
        YatziMove.RollDice -> rollDice(state)
        is YatziMove.ToggleDie -> toggleDie(state, move.index)
        is YatziMove.SelectCategory -> selectCategory(state, move.category)
    }

    override fun isOver(state: YatziGame): Boolean = state.isOver

    override fun results(state: YatziGame): List<Pair<GamePlayer, Long>> =
        state.players.map { it.player to it.totalScore.toLong() }

    private fun rollDice(game: YatziGame): YatziGame {
        if (!game.canRoll) return game
        return game.copy(
            dice = game.dice.map { die -> if (die.isKept) die else die.copy(value = random.nextInt(1, 7)) },
            currentRollCount = game.currentRollCount + 1,
        )
    }

    /** All dice are rolled first, so none can be kept before the first roll. */
    private fun toggleDie(game: YatziGame, index: Int): YatziGame {
        if (game.currentRollCount == 0) return game
        return game.copy(
            dice = game.dice.mapIndexed { i, die -> if (i == index) die.copy(isKept = !die.isKept) else die },
        )
    }

    /** Scores the dice for the current player and hands over to the next one with fresh dice. */
    private fun selectCategory(game: YatziGame, category: YatziCategory): YatziGame {
        val current = game.players.getOrNull(game.currentPlayerIndex) ?: return game
        if (category in current.scores || game.currentRollCount == 0) return game

        val scored = current.copy(scores = current.scores + (category to game.potentialScore(category)))
        return YatziGame(
            players = game.players.mapIndexed { i, player -> if (i == game.currentPlayerIndex) scored else player },
            currentPlayerIndex = (game.currentPlayerIndex + 1) % game.players.size,
        )
    }
}

private fun scoreDice(category: YatziCategory, values: List<Int>): Int {
    val sum = values.sum()
    // How often each number was rolled, most frequent first
    val counts = values.groupingBy { it }.eachCount().values.sortedDescending()
    val mostFrequent = counts.firstOrNull() ?: 0
    val secondMostFrequent = counts.getOrNull(1) ?: 0

    return when (category) {
        YatziCategory.ONES,
        YatziCategory.TWOS,
        YatziCategory.THREES,
        YatziCategory.FOURS,
        YatziCategory.FIVES,
        YatziCategory.SIXES -> values.filter { it == category.face }.sum()

        YatziCategory.ONE_PAIR -> if (mostFrequent >= 2) 10 else 0
        YatziCategory.TWO_PAIRS -> if (secondMostFrequent >= 2) 20 else 0
        YatziCategory.THREE_OF_A_KIND -> if (mostFrequent >= 3) sum else 0
        YatziCategory.FOUR_OF_A_KIND -> if (mostFrequent >= 4) sum else 0
        YatziCategory.FULL_HOUSE -> if (mostFrequent >= 3 && secondMostFrequent >= 2) 25 else 0
        YatziCategory.SMALL_STRAIGHT -> if (hasStraight(values, length = 4)) 30 else 0
        YatziCategory.LARGE_STRAIGHT -> if (hasStraight(values, length = 5)) 40 else 0
        YatziCategory.CHANCE -> sum
        YatziCategory.YAHTZEE -> if (mostFrequent == DICE_COUNT) 50 + sum else 0
    }
}

private fun hasStraight(values: List<Int>, length: Int): Boolean =
    (1..7 - length).any { start -> (start until start + length).all { it in values } }
