package org.lerchenflo.schneaggchatv3mp.games.domain.engine

import org.lerchenflo.schneaggchatv3mp.games.domain.GamePlayer

/**
 * Pure rules of one game. No Compose, coroutines, Koin, clock or platform types:
 * randomness comes in through the constructor (kotlin.random.Random), time as millis.
 */
interface GameRules<State, Move> {
    /** The state after [move]; returns [state] unchanged when the move is not allowed. */
    fun apply(state: State, move: Move): State

    fun isOver(state: State): Boolean
}

/** Single-player game with a leaderboard score. */
interface ScoredGameRules<State, Move> : GameRules<State, Move> {
    /** Score submitted to the leaderboard once [isOver]. */
    fun score(state: State): Long
}

/** Game that also advances on its own (falling pieces, countdowns, swinging blocks). */
interface RealtimeGameRules<State, Move> : ScoredGameRules<State, Move> {
    fun tick(state: State, deltaMillis: Long): State
}

/** Shared-device game: every player gets a result at the end. */
interface SharedDeviceGameRules<State, Move> : GameRules<State, Move> {
    fun results(state: State): List<Pair<GamePlayer, Long>>
}

/** The wins of a match, one count per player or team, after a round that [winner] won; null: a draw or not over yet. */
fun List<Int>.withWinOf(winner: Int?): List<Int> =
    mapIndexed { index, wins -> if (index == winner) wins + 1 else wins }
