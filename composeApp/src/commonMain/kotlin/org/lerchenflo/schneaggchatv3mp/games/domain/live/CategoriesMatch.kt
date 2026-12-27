package org.lerchenflo.schneaggchatv3mp.games.domain.live

const val FEWEST_CATEGORIES = 3
const val MOST_CATEGORIES = 10
const val CATEGORY_MAX_LENGTH = 30
const val ANSWER_MAX_LENGTH = 40

enum class CategoriesPhase { PICK, WRITE, VOTE, REVEAL }

/** The categories the app has a name for in every language. */
enum class CategoryPreset { CITY, COUNTRY, RIVER, NAME, ANIMAL, JOB, PLANT, FOOD, BRAND, SPORT }

/** Without a [preset] a player has written it: [text]. */
data class AnswerCategory(val id: String, val preset: CategoryPreset?, val text: String)

/** A word only one player had, the others vote on it. */
data class VotedWord(val id: String, val categoryId: String, val text: String, val authorId: String)

enum class AnswerState { EMPTY, WRONG_LETTER, REFUSED, SHARED, UNIQUE, ONLY }

/** [yes] and [no] are the votes, both 0 when there were none. */
data class RatedAnswer(
    val categoryId: String,
    val userId: String,
    val text: String,
    val state: AnswerState,
    val points: Int,
    val yes: Int,
    val no: Int,
)

/** [gained] in the last round, already part of [points]. */
data class CategoriesScore(val userId: String, val points: Int, val gained: Int)

data class CategoriesReveal(val round: Int, val letter: String, val answers: List<RatedAnswer>, val nextAt: Long?)

data class CategoriesStanding(val userId: String, val place: Int, val points: Int, val uniqueWords: Int)

data class CategoriesEnd(val winnerIds: List<String>, val standings: List<CategoriesStanding>)

sealed interface CategoriesMove : LiveMove {
    data class AddPreset(val preset: CategoryPreset) : CategoriesMove
    data class AddOwn(val text: String) : CategoriesMove
    data class Remove(val categoryId: String) : CategoriesMove

    /** Only the host's counts. */
    data object Start : CategoriesMove

    /** All answers so far, category id to text. */
    data class Answer(val round: Int, val answers: Map<String, String>, val isDone: Boolean) : CategoriesMove

    /** All votes so far, word id to yes or no. */
    data class Vote(val round: Int, val votes: Map<String, Boolean>, val isDone: Boolean) : CategoriesMove

    /** Only the host's counts. */
    data class Next(val round: Int) : CategoriesMove
}

/** Stadt-Land-Fluss: everybody finds a word with the same letter for each category, words of only one player are voted on. */
data class CategoriesMatch(
    val phase: CategoriesPhase = CategoriesPhase.PICK,
    val round: Int = 1,
    val rounds: Int = 1,
    val letter: String = "",
    /** Of the current phase. */
    val startsAt: Long = 0,
    val endsAt: Long = 0,
    val playerIds: List<String> = emptyList(),
    val categories: List<AnswerCategory> = emptyList(),
    /** Of the current phase. */
    val doneUserIds: Set<String> = emptySet(),
    /** Who was done first and leaves the others only a few seconds. */
    val hurryingUserId: String? = null,
    val words: List<VotedWord> = emptyList(),
    /** What the server has of the own input, only after coming back. */
    val ownAnswers: Map<String, String> = emptyMap(),
    val ownVotes: Map<String, Boolean> = emptyMap(),
    val reveal: CategoriesReveal? = null,
    val scores: List<CategoriesScore> = emptyList(),
    /** Set when the match is over. */
    val end: CategoriesEnd? = null,
) : LiveMatch

private val LETTERS_WITH_ACCENTS = mapOf(
    'A' to "ÀÁÂÃÄÅĄ", 'C' to "ÇČĆ", 'E' to "ÈÉÊËĘ", 'I' to "ÌÍÎÏ", 'L' to "Ł", 'N' to "ÑŃ",
    'O' to "ÒÓÔÕÖØ", 'S' to "ŠŚ", 'U' to "ÙÚÛÜ", 'Y' to "Ý", 'Z' to "ŽŹŻ",
)

/** Accents and case make no difference, as on the server. */
fun String.beginsWith(letter: String): Boolean {
    val first = trimStart().firstOrNull()?.uppercaseChar() ?: return false
    val wanted = letter.firstOrNull()?.uppercaseChar() ?: return true
    return first == wanted || first in LETTERS_WITH_ACCENTS[wanted].orEmpty()
}
