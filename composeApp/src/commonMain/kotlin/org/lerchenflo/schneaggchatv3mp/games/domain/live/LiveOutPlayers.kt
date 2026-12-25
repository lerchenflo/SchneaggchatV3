package org.lerchenflo.schneaggchatv3mp.games.domain.live

/** Here some know secrets the others still have to find out: whoever is out, or has the word. */
private val GAMES_WITH_SECRETS = setOf(LiveGameId.UNDERCOVER_LIVE, LiveGameId.SALT_LIVE, LiveGameId.DRAW_GUESS_LIVE)

val LiveLobby.hidesChatOfOut: Boolean get() = phase == LiveLobbyPhase.RUNNING && gameId in GAMES_WITH_SECRETS

/** Out of a match of a game with secrets, or knowing its secret, but still in the lobby. */
fun LiveMatch?.isOut(userId: String): Boolean = when (this) {
    is UndercoverMatch -> players.any { it.userId == userId && !it.isAlive }
    is SaltMatch -> players.any { it.userId == userId && it.id in outIds }
    is DrawGuessMatch -> knowsWord(userId)
    else -> false
}
