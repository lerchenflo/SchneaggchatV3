package org.lerchenflo.schneaggchatv3mp.games.data.live

import kotlin.random.Random
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.map

/** One way of a bad mobile network: always some delay, now and then a lot more. */
private const val USUAL_DELAY_MILLIS = 120L
private const val USUAL_JITTER_MILLIS = 60L
private const val HICCUP_MILLIS = 400L
private const val HICCUP_CHANCE = 0.03

private class Late<T>(val item: T, val dueAt: TimeMark)

/** For testing: everything arrives in order, but late and in bursts, like over a bad mobile network. */
fun <T> Flow<T>.deliveredLate(): Flow<T> =
    map { Late(it, dueAt = TimeSource.Monotonic.markNow() + randomDelayMillis().milliseconds) }
        .buffer(Channel.UNLIMITED)
        .map { late ->
            delay(-late.dueAt.elapsedNow())
            late.item
        }

private fun randomDelayMillis(): Long {
    val hiccup = if (Random.nextDouble() < HICCUP_CHANCE) HICCUP_MILLIS else 0
    return USUAL_DELAY_MILLIS + Random.nextLong(USUAL_JITTER_MILLIS) + hiccup
}
