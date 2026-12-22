package org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess

import kotlin.math.exp

const val SCHNEAGGGUESS_ROUNDS = 5

const val SCHNEAGGGUESS_MAX_ROUND_POINTS = 5000

const val SCHNEAGGGUESS_MAX_GAME_POINTS = SCHNEAGGGUESS_ROUNDS * SCHNEAGGGUESS_MAX_ROUND_POINTS

private const val PERFECT_RADIUS_METERS = 25.0

private const val DISTANCE_DECAY = 10.0

/**
 * GeoGuessr-style falloff: full points within [PERFECT_RADIUS_METERS], beyond that
 * 5000 · e^(−10 · d / D) with D the region's diagonal.
 */
fun roundPoints(distanceMeters: Double, diagonalMeters: Long): Int {
    if (distanceMeters <= PERFECT_RADIUS_METERS) return SCHNEAGGGUESS_MAX_ROUND_POINTS
    if (diagonalMeters <= 0) return 0
    // Rounded down, so a guess just outside the perfect radius in a huge region never reaches 5000
    return (SCHNEAGGGUESS_MAX_ROUND_POINTS * exp(-DISTANCE_DECAY * distanceMeters / diagonalMeters)).toInt()
}

fun isPerfectRound(points: Int): Boolean = points == SCHNEAGGGUESS_MAX_ROUND_POINTS

/** Outline colour of a region on the selector map, from the player's place on its all-time board. */
enum class ConquestTier {
    NOT_PLAYED,
    LAST,
    PLAYED,
    BRONZE,
    SILVER,
    GOLD;

    companion object {
        /** [rank] is null without a game there, or from a server that doesn't send it. */
        fun of(rank: Int?, playerCount: Int): ConquestTier = when (rank) {
            null -> NOT_PLAYED
            1 -> GOLD
            2 -> SILVER
            3 -> BRONZE
            else -> if (rank >= playerCount) LAST else PLAYED
        }
    }
}
