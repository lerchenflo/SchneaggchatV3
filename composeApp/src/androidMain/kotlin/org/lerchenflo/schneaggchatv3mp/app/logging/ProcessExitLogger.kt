package org.lerchenflo.schneaggchatv3mp.app.logging

import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.content.Context
import android.os.Build
import android.system.OsConstants
import androidx.annotation.RequiresApi
import kotlinx.coroutines.launch
import org.koin.mp.KoinPlatform
import org.lerchenflo.schneaggchatv3mp.app.ApplicationScope
import org.lerchenflo.schneaggchatv3mp.app.domain.Logger
import java.io.File
import java.time.Instant

private const val EXIT_LOG_PREFIX = "Previous app process ended abnormally"

/** The log cuts an entry at 8000 chars (longer ones crashed the log viewer), so a long trace gets several. */
private const val LOG_PART_LENGTH = 7_500
private const val MAX_LOG_PARTS = 4

/** The log keeps 50 entries: older exits than this would only push out everything else. */
private const val MAX_LOGGED_EXITS = 5
private const val MAX_KEPT_TOMBSTONES = 3
private const val TOMBSTONE_PREFIX = "tombstone_"

private const val PREFS_NAME = "process_exit_logger"
private const val KEY_LAST_CHECKED_EXIT = "last_checked_exit"

/**
 * Logs into the app log (Settings log viewer) how the app processes since the last check ended,
 * when that end was not a normal one (crash, native crash, ANR, kill by the system). The uncaught
 * exception handler only sees Kotlin/Java crashes; native crashes, ANRs and kills leave no log
 * behind otherwise. Android 11+.
 */
fun logAbnormalExits(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
    val koin = KoinPlatform.getKoin()
    koin.get<ApplicationScope>().launch {
        val logger = koin.get<Logger>()
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val newExits = exitsSince(prefs.getLong(KEY_LAST_CHECKED_EXIT, 0L), context)

        newExits.filterNot { it.isNormal() }.take(MAX_LOGGED_EXITS).reversed().forEach { exit ->
            exit.logMessages(context).forEach { logger.log(it, exit.logType()) }
        }
        // Only now: when the app crashes again before this, the next start still logs them
        newExits.maxOfOrNull { it.timestamp }?.let { prefs.edit().putLong(KEY_LAST_CHECKED_EXIT, it).apply() }
    }
}

/** The exits of this app the system recorded after [timestamp], newest first. */
@RequiresApi(Build.VERSION_CODES.R)
private fun exitsSince(timestamp: Long, context: Context): List<ApplicationExitInfo> {
    val activityManager = context.getSystemService(ActivityManager::class.java) ?: return emptyList()
    // 0, 0 = any process of the app, as many as the system kept
    return activityManager.getHistoricalProcessExitReasons(context.packageName, 0, 0)
        .filter { it.timestamp > timestamp }
}

@RequiresApi(Build.VERSION_CODES.R)
private fun ApplicationExitInfo.isNormal(): Boolean = when (reason) {
    ApplicationExitInfo.REASON_EXIT_SELF -> status == 0
    ApplicationExitInfo.REASON_USER_REQUESTED,
    ApplicationExitInfo.REASON_USER_STOPPED,
    ApplicationExitInfo.REASON_PACKAGE_UPDATED,
    ApplicationExitInfo.REASON_PACKAGE_STATE_CHANGE,
    ApplicationExitInfo.REASON_PERMISSION_CHANGE -> true
    else -> false
}

@RequiresApi(Build.VERSION_CODES.R)
private fun ApplicationExitInfo.logType(): LogType = when (reason) {
    ApplicationExitInfo.REASON_CRASH,
    ApplicationExitInfo.REASON_CRASH_NATIVE,
    ApplicationExitInfo.REASON_ANR,
    ApplicationExitInfo.REASON_INITIALIZATION_FAILURE -> LogType.ERROR
    // The status is the signal: SIGKILL is the system ending the app, every other one a crash
    ApplicationExitInfo.REASON_SIGNALED -> if (status == OsConstants.SIGKILL) LogType.WARNING else LogType.ERROR
    else -> LogType.WARNING
}

/** First line of every log entry of this exit. */
@RequiresApi(Build.VERSION_CODES.R)
private fun ApplicationExitInfo.headline(): String =
    "$EXIT_LOG_PREFIX: ${reasonName()} at ${Instant.ofEpochMilli(timestamp)}"

/** The log entries for this exit: one, or several numbered ones when the trace is long. */
@RequiresApi(Build.VERSION_CODES.R)
private fun ApplicationExitInfo.logMessages(context: Context): List<String> {
    val parts = describe(context).chunked(LOG_PART_LENGTH).take(MAX_LOG_PARTS)
    if (parts.size == 1) return parts
    return parts.mapIndexed { index, part -> "${headline()} (part ${index + 1}/${parts.size})\n$part" }
}

@RequiresApi(Build.VERSION_CODES.R)
private fun ApplicationExitInfo.describe(context: Context): String = buildString {
    append(headline())
    append(" (process $processName, importance $importance, status $status")
    append(", pss ${pss / 1024} MB, rss ${rss / 1024} MB)")
    description?.let { append(": $it") }
    anrTrace()?.let { append("\n\nANR trace:\n$it") }
    nativeTrace(context)?.let { append("\n\nNative trace:\n$it") }
}

/** The thread dump of an ANR, the main thread first: that's where an ANR blocks. */
@RequiresApi(Build.VERSION_CODES.R)
private fun ApplicationExitInfo.anrTrace(): String? {
    if (reason != ApplicationExitInfo.REASON_ANR) return null
    return runCatching {
        val dump = traceInputStream?.bufferedReader()?.use { it.readText() } ?: return@runCatching "no trace stream available"
        val (mainThread, rest) = dump.split("\n\n").partition { it.trimStart().startsWith("\"main\"") }
        (mainThread + rest).joinToString("\n\n")
    }.getOrElse { "reading the trace failed: $it" }
}

/**
 * The stacks of a native crash, and where its raw tombstone was saved: that one also has registers
 * and memory. Null when the process did not end by a native crash or a signal.
 */
@RequiresApi(Build.VERSION_CODES.R)
private fun ApplicationExitInfo.nativeTrace(context: Context): String? {
    if (reason != ApplicationExitInfo.REASON_CRASH_NATIVE &&
        reason != ApplicationExitInfo.REASON_SIGNALED) return null
    return runCatching {
        val bytes = traceInputStream?.use { it.readBytes() } ?: return@runCatching "no trace stream available"
        val saved = runCatching { saveTombstone(context, bytes, timestamp) }.getOrElse { "saving the tombstone failed: $it" }
        val stacks = runCatching { tombstoneText(bytes) }.getOrElse { "decoding the tombstone failed: $it" }
        "$saved\n$stacks"
    }.getOrElse { "reading the trace failed: $it" }
}

/**
 * Keeps the raw [bytes] and only the newest [MAX_KEPT_TOMBSTONES] files. Not in the backed up
 * files folder: a tombstone has pieces of the app's memory in it.
 */
private fun saveTombstone(context: Context, bytes: ByteArray, crashTime: Long): String {
    val folder = context.noBackupFilesDir
    val file = File(folder, "$TOMBSTONE_PREFIX$crashTime.pb")
    file.writeBytes(bytes)
    folder.listFiles { candidate -> candidate.name.startsWith(TOMBSTONE_PREFIX) }.orEmpty()
        .sortedByDescending { it.name }
        .drop(MAX_KEPT_TOMBSTONES)
        .forEach { it.delete() }
    return "tombstone saved: ${file.name} (${bytes.size} bytes)"
}

@RequiresApi(Build.VERSION_CODES.R)
private fun ApplicationExitInfo.reasonName(): String = when (reason) {
    ApplicationExitInfo.REASON_EXIT_SELF -> "EXIT_SELF"
    ApplicationExitInfo.REASON_SIGNALED -> "SIGNALED"
    ApplicationExitInfo.REASON_LOW_MEMORY -> "LOW_MEMORY"
    ApplicationExitInfo.REASON_CRASH -> "CRASH"
    ApplicationExitInfo.REASON_CRASH_NATIVE -> "CRASH_NATIVE"
    ApplicationExitInfo.REASON_ANR -> "ANR"
    ApplicationExitInfo.REASON_INITIALIZATION_FAILURE -> "INITIALIZATION_FAILURE"
    ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE -> "EXCESSIVE_RESOURCE_USAGE"
    ApplicationExitInfo.REASON_DEPENDENCY_DIED -> "DEPENDENCY_DIED"
    ApplicationExitInfo.REASON_FREEZER -> "FREEZER"
    ApplicationExitInfo.REASON_OTHER -> "OTHER"
    else -> "UNKNOWN($reason)"
}
