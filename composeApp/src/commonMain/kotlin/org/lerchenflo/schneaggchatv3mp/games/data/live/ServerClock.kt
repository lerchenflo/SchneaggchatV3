package org.lerchenflo.schneaggchatv3mp.games.data.live

import kotlin.concurrent.Volatile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.lerchenflo.schneaggchatv3mp.utilities.format.getCurrentTimeMillisLong

/** Old answers go, so a clock that was set anew or a slower network is noticed after a while. */
private const val ANSWERS_KEPT = 8

/**
 * The time of the server, going by how long its answers to "how late is it?" took: the quicker one came
 * back, the closer it is to the truth.
 */
class ServerClock(private val deviceNow: () -> Long = ::getCurrentTimeMillisLong) {

    private class Answer(val roundTripMillis: Long, val offset: Long)

    @Volatile
    private var offset = 0L

    private val answers = ArrayDeque<Answer>()
    private val askedAt = mutableMapOf<Int, Long>()
    private var lastQuestionId = 0

    private val _pingMillis = MutableStateFlow<Int?>(null)
    /** How long the last answer took, there and back. Null until the first one of a connection. */
    val pingMillis: StateFlow<Int?> = _pingMillis.asStateFlow()

    fun now(): Long = deviceNow() + offset

    /** A new connection: a first rough guess until the answers come, too late by the way of the greeting. */
    fun restart(serverTime: Long) {
        answers.clear()
        askedAt.clear()
        _pingMillis.value = null
        offset = serverTime - deviceNow()
    }

    /** Id of the question to send right now. */
    fun ask(): Int {
        lastQuestionId++
        askedAt[lastQuestionId] = deviceNow()
        return lastQuestionId
    }

    fun onAnswer(questionId: Int, serverTime: Long) {
        val sentAt = askedAt.remove(questionId) ?: return
        val receivedAt = deviceNow()
        _pingMillis.value = (receivedAt - sentAt).toInt().coerceAtLeast(0)
        // The answer was written about halfway between the two
        answers.addLast(Answer(roundTripMillis = receivedAt - sentAt, offset = serverTime - (sentAt + receivedAt) / 2))
        if (answers.size > ANSWERS_KEPT) answers.removeFirst()
        offset = answers.minBy { it.roundTripMillis }.offset
    }
}
