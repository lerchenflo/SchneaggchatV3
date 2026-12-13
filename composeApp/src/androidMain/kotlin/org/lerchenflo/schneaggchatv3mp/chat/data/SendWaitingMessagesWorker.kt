package org.lerchenflo.schneaggchatv3mp.chat.data

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.launch
import org.koin.mp.KoinPlatform
import org.lerchenflo.schneaggchatv3mp.app.ApplicationScope
import java.util.concurrent.TimeUnit

private const val SEND_WORK_NAME = "send_waiting_messages"

/** The shortest interval Android allows. */
private const val SEND_INTERVAL_MINUTES = 15L

/**
 * Keeps one WorkManager job alive exactly as long as messages or offline changes are waiting: it runs as soon as there
 * is internet, then every [SEND_INTERVAL_MINUTES] minutes. WorkManager stores it, so it also runs
 * after the app was closed or the phone restarted. Called once per process start.
 */
fun startBackgroundSending(context: Context) {
    val koin = KoinPlatform.getKoin()
    val sender = koin.get<BackgroundSender>()
    val workManager = WorkManager.getInstance(context)

    koin.get<ApplicationScope>().launch {
        sender.hasWaitingChanges.collect { waiting ->
            if (waiting) workManager.enqueueSendWork() else workManager.cancelUniqueWork(SEND_WORK_NAME)
        }
    }
}

private fun WorkManager.enqueueSendWork() {
    val request = PeriodicWorkRequestBuilder<SendWaitingMessagesWorker>(SEND_INTERVAL_MINUTES, TimeUnit.MINUTES)
        .setConstraints(Constraints(requiredNetworkType = NetworkType.CONNECTED))
        .build()
    // KEEP: after a restart of the app the job of the last run goes on
    enqueueUniquePeriodicWork(SEND_WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
}

/** Created by WorkManager, so it gets the sender from Koin directly. Not renamed: WorkManager stores jobs by class name. */
class SendWaitingMessagesWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        KoinPlatform.getKoin().get<BackgroundSender>().sendWaitingChanges()
        // Also when something is left: the job runs again after the interval
        return Result.success()
    }
}
