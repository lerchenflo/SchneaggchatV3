package org.lerchenflo.schneaggchatv3mp.chat.data

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import org.koin.mp.KoinPlatform
import org.lerchenflo.schneaggchatv3mp.app.ApplicationScope
import org.lerchenflo.schneaggchatv3mp.app.launchOnMain
import org.lerchenflo.schneaggchatv3mp.di.initKoin
import platform.BackgroundTasks.BGAppRefreshTaskRequest
import platform.BackgroundTasks.BGTask
import platform.BackgroundTasks.BGTaskScheduler
import platform.Foundation.NSDate
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.Foundation.dateWithTimeIntervalSinceNow
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationDidEnterBackgroundNotification
import platform.UIKit.UIBackgroundTaskInvalid
import platform.darwin.dispatch_get_main_queue

/** Also in `BGTaskSchedulerPermittedIdentifiers` (Info.plist); registering an id that is missing there crashes. */
private const val SEND_TASK_ID = "org.lerchenflo.schneaggchatv3mp.SchneaggchatV3mp.sendWaitingMessages"

/** The earliest next try. iOS decides when it really runs, often much later. */
private const val SEND_INTERVAL_SECONDS = 15 * 60.0

/**
 * Sends waiting messages and offline changes after the user left the app. iOS gives the app about 30 seconds then, and
 * later a background start (a refresh task) when iOS finds it suitable. After the user swiped the app
 * away, iOS starts nothing until the app is opened again. Everything here runs on the main thread.
 */
object IosBackgroundSending {

    /** Called from the AppDelegate: iOS only accepts the task's handler while the app launches. */
    fun start() {
        BGTaskScheduler.sharedScheduler.registerForTaskWithIdentifier(SEND_TASK_ID, dispatch_get_main_queue()) { task ->
            task?.let(::runRefreshTask)
        }
        NSNotificationCenter.defaultCenter.addObserverForName(
            name = UIApplicationDidEnterBackgroundNotification,
            `object` = null,
            queue = NSOperationQueue.mainQueue,
        ) { stayAwakeWhileSending() }
    }

    /** The app was just left. It keeps sending on its own, iOS only has to keep it awake until all is sent. */
    private fun stayAwakeWhileSending() {
        val application = UIApplication.sharedApplication
        var sending: Job? = null
        var awakeId = UIBackgroundTaskInvalid
        fun letSleep() {
            if (awakeId != UIBackgroundTaskInvalid) application.endBackgroundTask(awakeId)
            awakeId = UIBackgroundTaskInvalid
        }
        awakeId = application.beginBackgroundTaskWithName("sendWaitingMessages") {
            sending?.cancel()
            letSleep()
        }
        sending = applicationScope().launchOnMain {
            val sender = sender()
            if (sender.hasWaitingChanges.first()) {
                requestRefreshTask()
                sender.hasWaitingChanges.first { waiting -> !waiting }
                cancelRefreshTask()
            }
            letSleep()
        }
    }

    /** iOS started the app in the background, possibly as a new process without a screen. */
    private fun runRefreshTask(task: BGTask) {
        initKoin()
        requestRefreshTask()
        val sending = applicationScope().launchOnMain {
            val sender = sender()
            sender.sendWaitingChanges()
            if (!sender.hasWaitingChanges.first()) cancelRefreshTask()
        }
        task.expirationHandler = { sending.cancel() }
        sending.invokeOnCompletion { error -> task.setTaskCompletedWithSuccess(error == null) }
    }

    @OptIn(ExperimentalForeignApi::class)
    private fun requestRefreshTask() {
        val request = BGAppRefreshTaskRequest(SEND_TASK_ID)
        request.earliestBeginDate = NSDate.dateWithTimeIntervalSinceNow(SEND_INTERVAL_SECONDS)
        // False when the user turned background refresh off: the messages go out on the next start then
        BGTaskScheduler.sharedScheduler.submitTaskRequest(request, error = null)
    }

    private fun cancelRefreshTask() {
        BGTaskScheduler.sharedScheduler.cancelTaskRequestWithIdentifier(SEND_TASK_ID)
    }

    private fun applicationScope(): ApplicationScope = KoinPlatform.getKoin().get()

    private fun sender(): BackgroundSender = KoinPlatform.getKoin().get()
}
