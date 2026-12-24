package org.lerchenflo.schneaggchatv3mp.games.domain.drawing

/** The paper's grid: the same on every screen, points are whole numbers on it from 0 to these. */
const val PAPER_WIDTH = 1000
const val PAPER_HEIGHT = 750

/** Places in the palette, see `DRAWING_COLORS`. */
const val BLACK_INK = 0
const val WHITE_INK = 1

/** Of an element only: always the current color of the paper, so what is erased stays erased when the paper changes. */
const val PAPER_INK = 12

const val MAX_DRAWING_ELEMENTS = 400
const val MAX_DRAWING_POINTS = 8_000

/** What was undone before coming back to a drawing is not known, its ids must not be used again. */
private const val ID_ROOM_FOR_UNDONE = 1_000

enum class DrawingKind { PEN, LINE, RECT, OVAL }

/** [points]: x, y, x, y, ... of a pen stroke, start and end of everything else. */
data class DrawingElement(
    val id: Int,
    val kind: DrawingKind,
    val color: Int,
    val width: Int,
    val isFilled: Boolean = false,
    val points: List<Int>,
) {
    val pointCount: Int get() = points.size / 2
}

/** Everything on a sheet of paper, the newest on top. */
data class Drawing(
    val paper: Int = WHITE_INK,
    val elements: List<DrawingElement> = emptyList(),
    /** Every new element needs a higher one, also after an undo. */
    val lastId: Int = 0,
) {
    val isEmpty: Boolean get() = elements.isEmpty() && paper == WHITE_INK

    val pointCount: Int get() = elements.sumOf { it.pointCount }

    val isFull: Boolean get() = elements.size >= MAX_DRAWING_ELEMENTS || pointCount >= MAX_DRAWING_POINTS

    /** With a new element, or more points for the last pen stroke. */
    fun with(piece: DrawingElement): Drawing {
        val last = elements.lastOrNull()
        val isMoreOfLast = last != null && last.id == piece.id && last.kind == DrawingKind.PEN
        val drawn = if (isMoreOfLast) elements.dropLast(1) + last.copy(points = last.points + piece.points) else elements + piece
        return copy(elements = drawn, lastId = maxOf(lastId, piece.id))
    }

    fun withoutLast(): Drawing = copy(elements = elements.dropLast(1))

    fun cleared(): Drawing = Drawing(lastId = lastId)

    /** As it looked after the first [count] points, to draw it once more. */
    fun afterPoints(count: Int): Drawing {
        var left = count
        val shown = elements.mapNotNull { element ->
            val shownPoints = minOf(left, element.pointCount)
            left -= shownPoints
            when {
                shownPoints <= 0 -> null
                element.kind != DrawingKind.PEN -> element
                else -> element.copy(points = element.points.take(shownPoints * 2))
            }
        }
        return copy(elements = shown)
    }

    companion object {
        /** One that others have begun, or the own one after coming back. */
        fun resumed(paper: Int, elements: List<DrawingElement>) =
            Drawing(paper = paper, elements = elements, lastId = (elements.maxOfOrNull { it.id } ?: 0) + ID_ROOM_FOR_UNDONE)
    }
}
