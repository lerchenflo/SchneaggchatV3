package org.lerchenflo.androidApp

import android.content.Intent
import android.content.LocusId
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.content.IntentCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.UpdateAvailability
import kotlinx.coroutines.launch
import org.koin.mp.KoinPlatform
import org.lerchenflo.schneaggchatv3mp.app.App
import org.lerchenflo.schneaggchatv3mp.app.AppLifecycleManager
import org.lerchenflo.schneaggchatv3mp.app.OpenChatTracker
import org.lerchenflo.schneaggchatv3mp.utilities.device.ActivityHolder
import org.lerchenflo.schneaggchatv3mp.utilities.device.IncomingDataManager
import org.lerchenflo.schneaggchatv3mp.utilities.device.PermissionManager
import org.lerchenflo.schneaggchatv3mp.utilities.notifications.EXTRA_CHAT_ID
import org.lerchenflo.schneaggchatv3mp.utilities.notifications.EXTRA_EVENT_ID
import org.lerchenflo.schneaggchatv3mp.utilities.notifications.EXTRA_FROM_NOTIFICATION
import org.lerchenflo.schneaggchatv3mp.utilities.notifications.EXTRA_LIVE_LOBBY_ID
import org.lerchenflo.schneaggchatv3mp.utilities.notifications.EXTRA_MAP_ENTRY_ID
import org.lerchenflo.schneaggchatv3mp.utilities.notifications.chatShortcutId

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        //A recreated activity (dark mode, language, app killed in the background) and a start from the
        //recent apps get the old intent again. Its shared text was taken the first time: taking it
        //again would put it into the next chat that is opened.
        val isOldIntent = savedInstanceState != null || intent.isFromRecentApps()
        if (!isOldIntent) takeSharedContent(intent)
        //The same for a game invite: it was answered or is long over, and must not open the games again
        if (!isOldIntent || !intent.hasExtra(EXTRA_LIVE_LOBBY_ID)) openNotificationTarget(intent)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        val appUpdateManager = AppUpdateManagerFactory.create(this)
        appUpdateManager.appUpdateInfo.addOnSuccessListener { appUpdateInfo ->
            if (appUpdateInfo.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE &&
                appUpdateInfo.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)
            ) {
                try {
                    appUpdateManager.startUpdateFlow(
                        appUpdateInfo,
                        this@MainActivity,
                        AppUpdateOptions.newBuilder(AppUpdateType.IMMEDIATE).build()
                    )
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }

        ActivityHolder.set(this)

        //Reports the open chat with the LocusId of its conversation shortcut, so Android also ranks
        //conversations by in-app use (as the conversation notification docs recommend)
        lifecycleScope.launch {
            OpenChatTracker.current.collect { chat ->
                runCatching { setLocusContext(chat?.let { LocusId(chatShortcutId(it.chatId)) }, null) }
            }
        }

        lifecycleScope.launch {
            KoinPlatform.getKoin().get<PermissionManager>().requestNotificationPermission()
        }

        setContent {
            App()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        takeSharedContent(intent)
        openNotificationTarget(intent)
    }

    override fun onDestroy() {
        super.onDestroy()
        ActivityHolder.clear()
    }

    private fun Intent.isFromRecentApps(): Boolean = flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0

    /** Hands text or pictures shared from another app to the chat the user picks next. */
    private fun takeSharedContent(intent: Intent) {
        when (intent.action) {
            Intent.ACTION_SEND if intent.type == "text/plain" -> {
                val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
                IncomingDataManager.updateText(sharedText)
            }
            Intent.ACTION_SEND if intent.type?.startsWith("image/") == true -> {
                val imageUri = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                imageUri?.let { uri ->
                    readBytesFromUri(uri)?.let { bytes ->
                        IncomingDataManager.updateImages(listOf(bytes))
                    }
                }
            }
            Intent.ACTION_SEND_MULTIPLE if intent.type?.startsWith("image/") == true -> {
                val imageUris = IntentCompat.getParcelableArrayListExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                imageUris?.let { uris ->
                    val bytesList = uris.mapNotNull { readBytesFromUri(it) }
                    if (bytesList.isNotEmpty()) {
                        IncomingDataManager.updateImages(bytesList)
                    }
                }
            }
        }
    }

    /** Opens the chat, map entry, event or live game of a tapped notification. */
    private fun openNotificationTarget(intent: Intent) {
        if (intent.getBooleanExtra(EXTRA_FROM_NOTIFICATION, false)) {
            val chatId = intent.getStringExtra(EXTRA_CHAT_ID)
            val mapEntryId = intent.getStringExtra(EXTRA_MAP_ENTRY_ID)
            val eventId = intent.getStringExtra(EXTRA_EVENT_ID)
            AppLifecycleManager.notifyNotificationOpened(
                chatId = chatId,
                mapEntryId = mapEntryId,
                eventId = eventId,
                liveLobbyId = intent.getStringExtra(EXTRA_LIVE_LOBBY_ID),
            )

            // Clear the marker so an activity recreation (rotation, process restore) that
            // replays this same Intent does not re-trigger the chat navigation.
            intent.removeExtra(EXTRA_FROM_NOTIFICATION)
            setIntent(intent)
        }
    }

    private fun readBytesFromUri(uri: Uri): ByteArray? {
        return try {
            contentResolver.openInputStream(uri)?.use { it.readBytes() }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
