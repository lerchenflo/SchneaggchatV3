package org.lerchenflo.schneaggchatv3mp.games.domain.live.runner

// The server decides by these, this phone needs them to show things at once and to say beforehand what will happen.

/** After a crash nothing and nobody can harm a runner for this long. */
const val PROTECTED_MS = 2_000L

const val PUSH_PAUSE_MS = 1_500L
const val PUSH_REACH = 4.0
const val STRONG_PUSH_REACH = 6.0

/** Nobody gets pushed by somebody they can't see. */
const val PUSH_FARTHEST_AHEAD = 5.0

/** The server would allow more, but further back somebody is out of the picture. */
const val PUSH_FARTHEST_BEHIND = 1.5

/** Straight behind somebody would hide the own runner, so they are gone from the picture even sooner. */
const val PUSH_FARTHEST_BEHIND_IN_LANE = 0.9

const val COIN_POINTS = 10
const val PUSH_POINTS = 50

/** For whose slime somebody else slipped on. */
const val SLIME_POINTS = 30
