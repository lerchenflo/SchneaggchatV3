package org.lerchenflo.schneaggchatv3mp.games.domain.live.runner

/** A coin the server hasn't counted by then was too far away for it. */
private const val COUNTED_WITHIN_MILLIS = 2_000L

/** The server takes no more at once. */
private const val MOST_TOLD_AT_ONCE = 60

/** Collected coins show at once, but only the ones the server counts stay. */
internal class OwnCoins(private var counted: Int) {
    private val untold = mutableListOf<Int>()
    private val toldAt = ArrayDeque<Long>()

    val count: Int get() = counted + untold.size + toldAt.size
    val hasUntold: Boolean get() = untold.isNotEmpty()

    fun add(coinId: Int) {
        untold += coinId
    }

    fun tell(now: Long): List<Int> {
        val told = untold.take(MOST_TOLD_AT_ONCE)
        untold.subList(0, told.size).clear()
        repeat(told.size) { toldAt += now }
        return told
    }

    /** They never left this phone. */
    fun onLost(coinIds: List<Int>) {
        untold.addAll(0, coinIds)
        repeat(minOf(coinIds.size, toldAt.size)) { toldAt.removeLast() }
    }

    fun follow(serverCount: Int, now: Long) {
        repeat(minOf(serverCount - counted, toldAt.size)) { toldAt.removeFirst() }
        counted = serverCount
        while (toldAt.isNotEmpty() && now - toldAt.first() > COUNTED_WITHIN_MILLIS) toldAt.removeFirst()
    }

    /** After a new connection: what is still on its way won't arrive. */
    fun restart(serverCount: Int) {
        counted = serverCount
        toldAt.clear()
    }
}
