package org.lerchenflo.schneaggchatv3mp.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.getAndUpdate

/**
 * Manages app lifecycle state to determine if the app is in foreground/background
 */
object AppLifecycleManager {
    // A StateFlow (not Compose mutableStateOf) on purpose: this is read from plain coroutines
    // outside any Composable (e.g. GlobalViewModel's polling loop), and Compose snapshot state
    // read from outside the snapshot system can throw "Reading a state that was created after
    // the snapshot was taken".
    private val _isAppInForeground = MutableStateFlow(false)

    private val _appResumedEvent = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    private val _appBackgroundedEvent = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    val appResumedEvent: SharedFlow<Unit> = _appResumedEvent.asSharedFlow()
    val appBackgroundedEvent: SharedFlow<Unit> = _appBackgroundedEvent.asSharedFlow()

    /**
     * Whether the app is currently in foreground (visible to user)
     */
    val isAppInForeground: Boolean
        get() = _isAppInForeground.value

    /** [isAppInForeground] as a flow, for code that reacts to the app coming to the front. */
    val isAppInForegroundFlow: StateFlow<Boolean> = _isAppInForeground.asStateFlow()

    /**
     * Update the app foreground state
     */
    internal fun updateAppForegroundState(isInForeground: Boolean) {
        _isAppInForeground.value = isInForeground
    }

    /**
     * Notify that the app has resumed
     */
    internal fun notifyAppResumed() {
        _appResumedEvent.tryEmit(Unit)
    }
    
    internal fun notifyAppBackgrounded() {
        _appBackgroundedEvent.tryEmit(Unit)
    }

    // Desktop only: the system's sleep and wake (macOS, Windows; Java has no such event on Linux)
    private val _isSystemAsleep = MutableStateFlow(false)
    private val _systemSleepEvent = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    private val _systemWakeEvent = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    val systemSleepEvent: SharedFlow<Unit> = _systemSleepEvent.asSharedFlow()
    val systemWakeEvent: SharedFlow<Unit> = _systemWakeEvent.asSharedFlow()

    /** True between the system's sleep and wake events; no socket may connect meanwhile. */
    val isSystemAsleep: Boolean
        get() = _isSystemAsleep.value

    internal fun notifySystemSleep() {
        _isSystemAsleep.value = true
        _systemSleepEvent.tryEmit(Unit)
    }

    internal fun notifySystemWake() {
        _isSystemAsleep.value = false
        _systemWakeEvent.tryEmit(Unit)
    }

    data class NotificationOpenData(
        /** The chat of the tapped notification. */
        val chatId: String? = null,
        val mapEntryId: String? = null,
        val eventId: String? = null,
        /** Lobby of a live game to join. */
        val liveLobbyId: String? = null,
    )

    // A StateFlow (not a SharedFlow) on purpose: notification taps can arrive before any
    // collector exists yet (cold app start), and a SharedFlow with no subscribers just drops
    // the emission. Holding the latest value until it is explicitly consumed makes the request
    // durable across that startup race.
    private val _pendingNotificationOpen = MutableStateFlow<NotificationOpenData?>(null)
    val pendingNotificationOpen: StateFlow<NotificationOpenData?> = _pendingNotificationOpen.asStateFlow()

    fun notifyNotificationOpened(
        chatId: String? = null,
        mapEntryId: String? = null,
        eventId: String? = null,
        liveLobbyId: String? = null,
    ) {
        _pendingNotificationOpen.value =
            NotificationOpenData(chatId = chatId, mapEntryId = mapEntryId, eventId = eventId, liveLobbyId = liveLobbyId)
    }

    /** Atomically reads and clears the pending request so it is only acted on once. */
    fun consumePendingNotificationOpen(): NotificationOpenData? {
        return _pendingNotificationOpen.getAndUpdate { null }
    }

    // Flips once the auth-gated startup navigation (auto-login / email-verify check) has run,
    // so a pending notification-open request is not wiped out by that navigation resetting the
    // backstack afterwards.
    private val _startupRoutingDone = MutableStateFlow(false)
    val startupRoutingDone: StateFlow<Boolean> = _startupRoutingDone.asStateFlow()

    fun notifyStartupRoutingDone() {
        _startupRoutingDone.value = true
    }

    /** Test-only: puts [startupRoutingDone] back to its initial `false`. Never call it from app code. */
    internal fun resetStartupRoutingDoneForTest() {
        _startupRoutingDone.value = false
    }

    /**
     * Check if app is open (in foreground) when receiving notifications
     * @return true if app is in foreground, false if app is in background
     */
    fun isAppOpen(): Boolean {
        return isAppInForeground
    }
}

/**
 * Composable that tracks app lifecycle and updates AppLifecycleManager
 * Should be called at the root of your app (e.g., in App.kt)
 */
@Composable
fun AppLifecycleTracker() {
    val lifecycleOwner = LocalLifecycleOwner.current
    var lifecycleState by remember { mutableStateOf(Lifecycle.State.INITIALIZED) }
    
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_CREATE -> {
                    lifecycleState = Lifecycle.State.CREATED
                    AppLifecycleManager.updateAppForegroundState(false)
                }

                Lifecycle.Event.ON_START -> {
                    lifecycleState = Lifecycle.State.STARTED
                    AppLifecycleManager.updateAppForegroundState(true)
                }

                Lifecycle.Event.ON_RESUME -> {
                    lifecycleState = Lifecycle.State.RESUMED
                    AppLifecycleManager.updateAppForegroundState(true)
                    AppLifecycleManager.notifyAppResumed()
                    println("App Resumed")
                }

                Lifecycle.Event.ON_PAUSE -> {
                    lifecycleState = Lifecycle.State.CREATED
                    AppLifecycleManager.updateAppForegroundState(false)
                    println("App paused")
                }

                Lifecycle.Event.ON_STOP -> {
                    lifecycleState = Lifecycle.State.CREATED
                    AppLifecycleManager.updateAppForegroundState(false)
                    AppLifecycleManager.notifyAppBackgrounded()
                }

                Lifecycle.Event.ON_DESTROY -> {
                    lifecycleState = Lifecycle.State.DESTROYED
                    AppLifecycleManager.updateAppForegroundState(false)
                }

                else -> { /* Handle other events if needed */
                }
            }
        }
        
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
}
