package org.lerchenflo.schneaggchatv3mp.games.presentation

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty
import org.lerchenflo.schneaggchatv3mp.games.domain.GameHighscoreRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.GameId

/** Sends the finished runs of one game to the leaderboard. */
class GameScoreSubmitter(
    private val game: GameId,
    private val repository: GameHighscoreRepository,
    private val scope: CoroutineScope,
) {
    fun submit(difficulty: GameDifficulty, score: Long, timeMillis: Long) {
        scope.launch {
            repository.submitScore(game = game, difficulty = difficulty, score = score, timeMillis = timeMillis)
        }
    }

    /** For a friend who rode along in the player's run. */
    fun submitFriend(difficulty: GameDifficulty, friendId: String, score: Long, timeMillis: Long) {
        scope.launch {
            repository.submitFriendScore(
                game = game,
                difficulty = difficulty,
                friendId = friendId,
                score = score,
                timeMillis = timeMillis,
            )
        }
    }
}
