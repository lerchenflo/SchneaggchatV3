package org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles

/** A smooth curve through some points, flat beyond the first and the last one. */
internal class Profile(private vararg val points: Pair<Float, Float>) {
    fun at(place: Float): Float {
        val next = points.indexOfFirst { it.first >= place }
        if (next == -1) return points.last().second
        if (next == 0) return points.first().second
        val (from, start) = points[next - 1]
        val (to, end) = points[next]
        val share = (place - from) / (to - from)
        val leaves = slopeAt(next - 1) * (to - from)
        val arrives = slopeAt(next) * (to - from)
        val square = share * share
        val cube = square * share
        return start * (2 * cube - 3 * square + 1) + leaves * (cube - 2 * square + share) + end * (3 * square - 2 * cube) + arrives * (cube - square)
    }

    private fun slopeAt(index: Int): Float {
        if (index == 0 || index == points.lastIndex) return 0f
        val (before, low) = points[index - 1]
        val (after, high) = points[index + 1]
        return (high - low) / (after - before)
    }
}
