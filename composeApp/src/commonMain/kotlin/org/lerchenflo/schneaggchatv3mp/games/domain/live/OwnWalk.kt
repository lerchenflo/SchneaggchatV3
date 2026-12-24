package org.lerchenflo.schneaggchatv3mp.games.domain.live

/** The server says where the own snail is; it may walk from [at] on. Only moves with the newest [number] count. */
data class SnailPut(val number: Int, val x: Float, val y: Float, val at: Long)

/** Where the own snail has walked to since the [put] with this number. */
data class SnailMove(val x: Float, val y: Float, val put: Int) : LiveMove

/** The way of a game to walk: where somebody is who goes in one direction for some time. */
fun interface Walking<D> {
    fun from(place: MazePosition, direction: D, millis: Long): MazePosition
}

/** The own snail walks on the device itself: at [place] since [since], and from then on in [direction]. Null: it stands. */
data class OwnWalk<D : Any>(val put: SnailPut, val place: MazePosition, val since: Long, val direction: D?) {
    fun at(now: Long, walking: Walking<D>): MazePosition =
        if (direction == null || now <= since) place else walking.from(place, direction, now - since)

    fun continuedAt(now: Long, walking: Walking<D>): OwnWalk<D> = if (now <= since) this else copy(place = at(now, walking), since = now)

    fun turnedTo(direction: D?, now: Long, walking: Walking<D>): OwnWalk<D> = continuedAt(now, walking).copy(direction = direction)
}
