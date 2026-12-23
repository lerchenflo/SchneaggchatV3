package org.lerchenflo.schneaggchatv3mp.games.domain.live

/** The time part of an id: no real user is that old. */
private const val COMPUTER_ID_PREFIX = "0000000000000000000000"

/** Number of the computer player with this user id, counted from 1; null for a person. */
fun computerNumberOf(userId: String): Int? =
    userId.takeIf { it.startsWith(COMPUTER_ID_PREFIX) }?.removePrefix(COMPUTER_ID_PREFIX)?.toIntOrNull(radix = 16)
