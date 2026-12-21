package org.lerchenflo.schneaggchatv3mp.games.domain.jasscounter

/** All card points of one deck plus the 5 for the last trick. */
const val JASS_ROUND_POINTS_PER_DECK = 157

/** A team that takes every trick of one deck gets this instead of [JASS_ROUND_POINTS_PER_DECK]. */
const val JASS_MATCH_POINTS_PER_DECK = 257

/** King and Ober of trump in one hand. */
const val JASS_STOECK_POINTS = 20

const val JASS_MIN_TEAMS = 2

const val JASS_MIN_DECKS = 1

/** Weis values the round entry offers as quick buttons; a free value is possible too. */
val JASS_WEIS_PRESETS = listOf(20, 50, 100, 150, 200)

/** Target scores the setup offers; a free value is possible too. */
val JASS_TARGET_PRESETS = listOf(1000, 1500, 2500, 3000)

const val JASS_DEFAULT_TARGET = 1000
