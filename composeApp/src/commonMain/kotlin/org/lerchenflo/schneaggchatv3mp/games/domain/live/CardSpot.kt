package org.lerchenflo.schneaggchatv3mp.games.domain.live

/** Where the middle of a dropped card lies, seen from the middle of the table: -1 is the left or upper edge, 1 the right or lower one. */
data class CardSpot(val x: Float, val y: Float)

/** A lobby setting of the card games: a dropped card stays where it was let go, for everybody. */
val LiveLobby?.hasMessyPile: Boolean get() = this?.settings?.get("messyPile") == "true"
