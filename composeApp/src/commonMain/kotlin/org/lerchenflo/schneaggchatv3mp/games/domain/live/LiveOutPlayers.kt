package org.lerchenflo.schneaggchatv3mp.games.domain.live

/** Here whoever is out knows secrets the others still have to find out. */
private val GAMES_WITH_SECRETS = setOf(LiveGameId.UNDERCOVER_LIVE, LiveGameId.SALT_LIVE)

val LiveLobby.hidesChatOfOut: Boolean get() = phase == LiveLobbyPhase.RUNNING && gameId in GAMES_WITH_SECRETS

/** Out of a match of a game with secrets, but still in the lobby. */
fun LiveMatch?.isOut(userId: String): Boolean = when (this) {
    is UndercoverMatch -> players.any { it.userId == userId && !it.isAlive }
    is SaltMatch -> players.any { it.userId == userId && it.id in outIds }
    else -> false
}
