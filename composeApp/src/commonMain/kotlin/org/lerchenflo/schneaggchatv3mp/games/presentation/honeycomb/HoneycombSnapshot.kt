package org.lerchenflo.schneaggchatv3mp.games.presentation.honeycomb

import kotlinx.serialization.Serializable
import org.lerchenflo.schneaggchatv3mp.games.domain.honeycomb.HoneycombBoard
import org.lerchenflo.schneaggchatv3mp.games.domain.honeycomb.HoneycombPuzzle

const val HONEYCOMB_SNAPSHOT_VERSION = 1

/** Persisted unfinished puzzle; the undo history is not kept. */
@Serializable
data class HoneycombSnapshot(
    val radius: Int,
    val areaOf: List<Int>,
    val solution: List<Int>,
    val givens: List<Int>,
    val areaColors: List<Int>,
    val numbers: List<Int>,
    val maybeNotes: List<Int>,
    val notHereNotes: List<Int>,
    val hintedCells: List<Int>,
    val hintsUsed: Int,
    val elapsedMillis: Long,
) {
    fun toBoard(): HoneycombBoard = HoneycombBoard(
        puzzle = HoneycombPuzzle(radius, areaOf, solution, givens, areaColors),
        numbers = numbers,
        maybeNotes = maybeNotes,
        notHereNotes = notHereNotes,
        hintedCells = hintedCells.toSet(),
    )

    companion object {
        fun of(board: HoneycombBoard, hintsUsed: Int, elapsedMillis: Long): HoneycombSnapshot = HoneycombSnapshot(
            radius = board.puzzle.radius,
            areaOf = board.puzzle.areaOf,
            solution = board.puzzle.solution,
            givens = board.puzzle.givens,
            areaColors = board.puzzle.areaColors,
            numbers = board.numbers,
            maybeNotes = board.maybeNotes,
            notHereNotes = board.notHereNotes,
            hintedCells = board.hintedCells.sorted(),
            hintsUsed = hintsUsed,
            elapsedMillis = elapsedMillis,
        )
    }
}
