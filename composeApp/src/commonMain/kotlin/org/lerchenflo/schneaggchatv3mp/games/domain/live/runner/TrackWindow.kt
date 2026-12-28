package org.lerchenflo.schneaggchatv3mp.games.domain.live.runner

private const val BEHIND = 25.0
private const val AHEAD = 40.0

/** The window is only moved on after this many meters, asking for it in between costs nothing. */
private const val STRIDE = 8.0

/** What lies around the runners. */
class TrackWindow {
    private var all: List<RunnerObject> = emptyList()
    private var middle = Double.NEGATIVE_INFINITY

    var things: List<RunnerObject> = emptyList()
        private set

    /** Those that carry somebody. */
    var grounds: List<RunnerObject> = emptyList()
        private set

    fun follow(objects: List<RunnerObject>) {
        if (objects === all) return
        all = objects
        fill()
    }

    fun moveTo(distance: Double) {
        if (distance - middle < STRIDE) return
        middle = distance
        fill()
    }

    fun find(id: Int): RunnerObject? = all.find { it.id == id }

    private fun fill() {
        things = all.filter { it.at + (it.length ?: 0.0) > middle - BEHIND && it.at < middle + AHEAD }
        grounds = things.filter { it.kind == ObjectKind.RAMP || it.kind == ObjectKind.PLATFORM || it.kind in Obstacles }
    }
}
