package org.lerchenflo.schneaggchatv3mp.games.domain.live

private const val MAX_KEPT = 64

/** Whoever didn't look for this long, e.g. with the app in the background, has missed it. */
private const val MISSED_AFTER_MILLIS = 1_000L

/** Everybody who wants to know what happened has an own reader and goes on where it was. */
class HappeningLog<T>(private val now: () -> Long) {
    private class Entry<T>(val at: Long, val happening: T)

    private val last = ArrayDeque<Entry<T>>()
    private var count = 0

    internal fun add(happening: T) {
        last.addLast(Entry(now(), happening))
        if (last.size > MAX_KEPT) last.removeFirst()
        count++
    }

    fun reader() = Reader()

    inner class Reader internal constructor() {
        private var read = count

        fun readNew(show: (T) -> Unit) {
            val unread = (count - read).coerceAtMost(last.size)
            read = count
            for (index in last.size - unread until last.size) {
                val entry = last[index]
                if (now() - entry.at <= MISSED_AFTER_MILLIS) show(entry.happening)
            }
        }
    }
}
