package org.lerchenflo.schneaggchatv3mp.app.logging

import java.nio.ByteBuffer
import java.nio.ByteOrder

// Reads the tombstone Android keeps of a native crash (API 31+). Field numbers are from AOSP
// system/core/debuggerd/proto/tombstone.proto.

/**
 * The readable part of the tombstone [bytes]: signal, abort message, causes and the stack of every
 * thread, the crashed one first. Same line format as Android's own text tombstones, so `ndk-stack`
 * can add the source lines. Throws when [bytes] is no tombstone.
 */
internal fun tombstoneText(bytes: ByteArray): String {
    val tombstone = ProtoMessage(bytes)
    val crashedThreadId = tombstone.number(6)
    // A protobuf map: entries of key (1) and value (2)
    val threads = tombstone.messages(16).flatMap { it.messages(2) }
    val (crashed, others) = threads.partition { it.number(1) == crashedThreadId }

    return buildString {
        appendLine("*** *** *** *** *** *** *** *** *** *** *** *** *** *** *** ***")
        appendLine("Build fingerprint: '${tombstone.text(2)}'")
        tombstone.messages(10).forEach { appendLine(signalLine(it)) }
        tombstone.text(14).takeIf { it.isNotBlank() }?.let { appendLine("Abort message: '$it'") }
        tombstone.messages(15).forEach { appendLine("Cause: ${it.text(1)}") }
        crashed.forEach { appendThread(it, title = "Crashed thread") }
        others.forEach { appendThread(it, title = "Thread") }
    }
}

private fun signalLine(signal: ProtoMessage): String {
    val faultAddress = if (signal.number(8) != 0L) "0x${signal.number(9).toHex()}" else "--------"
    return "signal ${signal.number(1)} (${signal.text(2)}), code ${signal.number(3).toInt()} (${signal.text(4)}), fault addr $faultAddress"
}

private fun StringBuilder.appendThread(thread: ProtoMessage, title: String) {
    appendLine()
    appendLine("$title ${thread.number(1)} (${thread.text(2)})")
    appendLine("backtrace:")
    thread.messages(4).forEachIndexed { index, frame -> appendLine(frameLine(index, frame)) }
}

private fun frameLine(index: Int, frame: ProtoMessage): String = buildString {
    append("      #${index.toString().padStart(2, '0')} pc ${frame.number(1).toHex().padStart(16, '0')}  ${frame.text(6)}")
    frame.text(4).takeIf { it.isNotBlank() }?.let { append(" ($it+${frame.number(5)})") }
    frame.text(8).takeIf { it.isNotBlank() }?.let { append(" (BuildId: $it)") }
}

private fun Long.toHex(): String = toULong().toString(16)

/** The fields of one protobuf message by field number. Absent fields read as 0, "" or empty. */
private class ProtoMessage(bytes: ByteArray) {
    private val fields = mutableMapOf<Int, MutableList<Any>>()

    init {
        val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        while (buffer.hasRemaining()) {
            val tag = buffer.readVarint()
            val value: Any = when (val wireType = (tag and 0x7).toInt()) {
                0 -> buffer.readVarint()
                1 -> buffer.getLong()
                2 -> buffer.readBytes(buffer.readVarint())
                5 -> buffer.getInt().toLong()
                else -> error("Unknown protobuf wire type $wireType")
            }
            fields.getOrPut((tag ushr 3).toInt()) { mutableListOf() }.add(value)
        }
    }

    fun number(field: Int): Long = fields[field]?.lastOrNull() as? Long ?: 0L

    fun text(field: Int): String = (fields[field]?.lastOrNull() as? ByteArray)?.decodeToString().orEmpty()

    fun messages(field: Int): List<ProtoMessage> =
        fields[field].orEmpty().filterIsInstance<ByteArray>().map { ProtoMessage(it) }
}

private fun ByteBuffer.readBytes(count: Long): ByteArray {
    require(count in 0..remaining()) { "Broken protobuf: field of $count bytes, ${remaining()} left" }
    return ByteArray(count.toInt()).also { get(it) }
}

/** 7 bits per byte, lowest first; the top bit says that another byte follows. */
private fun ByteBuffer.readVarint(): Long {
    var result = 0L
    var shift = 0
    while (true) {
        val byte = get().toLong()
        result = result or ((byte and 0x7F) shl shift)
        if (byte and 0x80 == 0L) return result
        shift += 7
    }
}
