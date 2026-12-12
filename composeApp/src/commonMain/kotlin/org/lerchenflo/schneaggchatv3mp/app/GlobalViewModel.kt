package org.lerchenflo.schneaggchatv3mp.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.lerchenflo.schneaggchatv3mp.app.domain.AppInfoRepository
import org.lerchenflo.schneaggchatv3mp.app.domain.DataSyncCoordinator
import org.lerchenflo.schneaggchatv3mp.app.domain.ErrorChannel
import org.lerchenflo.schneaggchatv3mp.app.domain.sendError
import org.lerchenflo.schneaggchatv3mp.app.navigation.NavigationBadgeCounts
import org.lerchenflo.schneaggchatv3mp.app.navigation.Navigator
import org.lerchenflo.schneaggchatv3mp.app.navigation.Route
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatListRepository
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatRepository
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageRepository
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserRepository
import org.lerchenflo.schneaggchatv3mp.datasource.network.AppJson
import org.lerchenflo.schneaggchatv3mp.datasource.network.socket.SocketConnectionManager
import org.lerchenflo.schneaggchatv3mp.datasource.network.socket.SocketConnectionMessage
import org.lerchenflo.schneaggchatv3mp.events.domain.EventRepository
import org.lerchenflo.schneaggchatv3mp.events.domain.hasEnded
import org.lerchenflo.schneaggchatv3mp.events.domain.isUnseenBy
import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.OwnLocationSendRule
import org.lerchenflo.schneaggchatv3mp.settings.domain.SettingsRepository
import org.lerchenflo.schneaggchatv3mp.utilities.battery.BatteryService
import org.lerchenflo.schneaggchatv3mp.utilities.device.AppVersion
import org.lerchenflo.schneaggchatv3mp.utilities.device.IncomingDataManager
import org.lerchenflo.schneaggchatv3mp.utilities.device.PermissionState
import org.lerchenflo.schneaggchatv3mp.utilities.location.DeviceLocation
import org.lerchenflo.schneaggchatv3mp.utilities.location.LocationService
import org.lerchenflo.schneaggchatv3mp.utilities.notifications.NotificationManager
import org.lerchenflo.schneaggchatv3mp.utilities.notifications.Notifier
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes


@OptIn(ExperimentalCoroutinesApi::class)
class GlobalViewModel(
    private val errorChannel: ErrorChannel,
    private val dataSyncCoordinator: DataSyncCoordinator,
    private val chatListRepository: ChatListRepository,
    private val chatRepository: ChatRepository,
    private val messageRepository: MessageRepository,
    private val userRepository: UserRepository,
    private val eventRepository: EventRepository,
    private val appInfoRepository: AppInfoRepository,
    private val settingsRepository: SettingsRepository,
    private val socketConnectionManager: SocketConnectionManager,
    private val navigator: Navigator,
    private val locationService: LocationService,
    private val batteryService: BatteryService,
    private val appVersion: AppVersion,
    private val notifier: Notifier,
): ViewModel() {

    /** Guards the app-resume handler so overlapping resume events are dropped instead of queued. */
    private var appResumeJob: Job? = null
    private var systemWakeJob: Job? = null

    // Events fall out of the badge as they end, which no database write announces - so the count
    // is re-evaluated on a slow tick as well as on every data change. A minute is far below the
    // resolution anyone reads a badge at, and each tick only re-counts an in-memory list.
    private val badgeClock = flow {
        while (true) {
            emit(Clock.System.now().toEpochMilliseconds())
            delay(1.minutes)
        }
    }

    /** Unread/unseen counts behind the bottom navigation bar's badges. */
    val navigationBadgeCounts: StateFlow<NavigationBadgeCounts> = combine(
        SessionCache.authState,
        chatListRepository.getUnreadChatCountFlow(),
        eventRepository.getAllEventsFlow(),
        badgeClock,
    ) { authState, unreadChats, events, nowMillis ->
        // Logged out there is nobody to count for, and the local database still holds the previous
        // session's rows until it is cleared - badging those would leak them into the login screen.
        val ownUserId = (authState as? SessionCache.AuthState.LoggedIn)?.userId

        if (ownUserId == null) {
            NavigationBadgeCounts()
        } else {
            NavigationBadgeCounts(
                unreadChats = unreadChats,
                unseenEvents = events.count { it.isUnseenBy(ownUserId) && !it.hasEnded(nowMillis) }
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = NavigationBadgeCounts()
    )

    init {

        NotificationManager.initialize()
        clearPreChatNotificationsOnce()

        //A chat on screen - just opened, or the app came back with it open - has its notifications
        //dismissed, messages and reactions alike. Deliberately not tied to marking it read: a chat
        //read on another device has nothing unread here, but its notification must still go.
        viewModelScope.launch {
            combine(OpenChatTracker.current, AppLifecycleManager.isAppInForegroundFlow) { chat, foreground ->
                chat.takeIf { foreground }
            }
                .distinctUntilChanged()
                .filterNotNull()
                .collect { chat -> notifier.cancelChatNotifications(chat.chatId) }
        }

        //The app on screen shows what the generic "new messages" notification announces. Not part of
        //the resume block below: that one waits for the sync and also re-runs for token and online
        //changes in the background, where it would remove a notification nobody has seen yet.
        viewModelScope.launch {
            AppLifecycleManager.isAppInForegroundFlow
                .filter { foreground -> foreground }
                .collect { notifier.cancelNotification(NotificationManager.NotiIdType.GENERIC_MESSAGES.baseId) }
        }


        viewModelScope.launch {
            AppLifecycleManager.appResumedEvent
                .combine(SessionCache.onlineFlow.asFlow()) { event, online ->
                    if (online) event else null
                }
                .filterNotNull()
                .combine(SessionCache.authState.asFlow()) { event, loggedin ->
                    if (loggedin is SessionCache.AuthState.LoggedIn) event else null
                }
                .filterNotNull()
                .collect {
                    //App resumed event, only if the user is logged in and online

                    // Discard resume events that arrive while a previous one is still being
                    // handled. The collector must not block: appResumedEvent has an
                    // extraBufferCapacity of 1, so suspending here would park an event that
                    // immediately re-triggers a full sync once we return.
                    if (appResumeJob?.isActive == true) return@collect

                    val ownId = SessionCache.requireLoggedIn()?.userId ?: return@collect

                    if (SessionCache.isLoggedIn()) {

                        appResumeJob = viewModelScope.launch {
                            startSocketConnection()
                            updateLocationTracking()

                            //println("App resumed and logged in, triggering sync...")
                            messageRepository.sendOfflineMessages(ownId) { errorChannel.sendError(it) }
                            dataSyncCoordinator.dataSync(reason = "appResumed")

                            //println("Incoming Data from app resume: ${IncomingDataManager.sharedText.value}")
                            if(IncomingDataManager.isNewDataAvailable()){
                                navigator.navigate(Route.MessageChatSelector)
                            }
                        }
                    }
                }
        }


















        viewModelScope.launch {
            while (true) {

                if (SessionCache.isOnline()) {
                    // After a drop the manager's own backoff loop owns reconnection; only step in
                    // when nothing is pending (first connect, or after that loop gave up).
                    if (!socketConnectionManager.isConnectedNow() && !socketConnectionManager.isReconnectPending()) {

                        if (appVersion.isDesktop()) { //On desktop always try to hold the socket connection for notifications
                            startSocketConnection()
                        } else { //On Mobile only connect if the app is active
                            if (AppLifecycleManager.isAppInForeground) {
                                startSocketConnection()
                            }
                        }
                    }

                    // Session (re)establishment is owned by AuthSessionManager's own scheduler;
                    // raising a Login action from here every 5 s is what produced the refresh storm.
                    SessionCache.requireLoggedIn()?.userId?.let {
                        messageRepository.sendOfflineMessages(it) { error -> errorChannel.sendError(error) }
                    }

                } else {
                    //Offline
                    appInfoRepository.testServer(settingsRepository.getServerUrl())

                }

                delay(5000.milliseconds)
            }
        }

        viewModelScope.launch {
            // Plain collect (not collectLatest): a close in progress must never be cancelled by
            // a follow-up lifecycle event, or the socket could survive into the background.
            AppLifecycleManager.appBackgroundedEvent.collect {
                // Mobile: drop the socket the moment the app leaves the foreground (home, app
                // switch, screen lock), so the server switches this user to FCM/APNs delivery.
                // Desktop: the socket is the only notification channel, so it stays up while the
                // window is minimized; the manager reconnects it on its own if it drops.
                if (!appVersion.isDesktop()) {
                    socketConnectionManager.close()
                    println("Socket connection closed on mobile")

                }
                stopLocationTracking()
            }
        }

        viewModelScope.launch {
            // Plain collect, like the background close: a close in progress must not be cancelled
            AppLifecycleManager.systemSleepEvent.collect {
                // Desktop: close before the system sleeps, so the server marks this user offline at
                // once instead of after its keepalive sweep (up to 75 s)
                systemWakeJob?.cancel()
                socketConnectionManager.close()
            }
        }

        viewModelScope.launch {
            AppLifecycleManager.systemWakeEvent.collect {
                systemWakeJob?.cancel()
                systemWakeJob = viewModelScope.launch { reconnectAndSyncAfterWake() }
            }
        }

        // Handles a notification tap requesting a chat or map entry be opened. AppLifecycleManager holds the
        // request as a StateFlow (not a one-shot event) so a tap that arrives before this
        // collector exists - e.g. a cold app start - is not silently dropped, and only acted on
        // once the user is logged in AND the auth-gated startup navigation is done (otherwise
        // that navigation's own backstack reset would immediately undo it).
        viewModelScope.launch {
            combine(
                AppLifecycleManager.pendingNotificationOpen,
                SessionCache.authState,
                AppLifecycleManager.startupRoutingDone,
            ) { pending, authState, routingDone -> Triple(pending, authState, routingDone) }
                // Plain collect (not collectLatest): consuming the request below writes null back
                // into pendingNotificationOpen, which re-emits through the combine - collectLatest
                // took that as "newer value" and cancelled this very block at its next suspension
                // point, so the navigation could be dropped halfway and the sync never ran at all.
                .collect { (pending, authState, routingDone) ->
                    if (pending == null || !routingDone) return@collect
                    val ownId = (authState as? SessionCache.AuthState.LoggedIn)?.userId ?: return@collect

                    val data = AppLifecycleManager.consumePendingNotificationOpen() ?: return@collect
                    println("App started from notification, synching data")

                    // Its own coroutine: the navigate() calls below park until the app is STARTED
                    // again (ObserveAsEvents only collects from then on), and the sync that brings
                    // the chat up to date must not queue behind that.
                    viewModelScope.launch {
                        messageRepository.sendOfflineMessages(ownId) { errorChannel.sendError(it) }
                        dataSyncCoordinator.dataSync(reason = "notificationOpened")
                    }

                    // Navigate to the chat that the notification belongs to. Clear the chat tab
                    // first, else the chat lands on top of whatever is open there (e.g. Feedback
                    // with a dialog) and back returns to it instead of to the chat list.
                    data.chatId?.let { notifiedId ->
                        navigator.navigate(
                            Route.ChatSelector,
                            Navigator.NavigationOptions(exitAllPreviousScreens = true)
                        )
                        // Unknown chat (not synced yet, or an old notification with a user id): the chat list stays
                        resolveNotifiedChatId(notifiedId)?.let { chatId -> navigator.navigate(Route.Chat(chatId = chatId)) }
                    }

                    data.mapEntryId?.let { entryId ->
                        navigator.navigate(
                            Route.Schneaggmap(
                                initialEntryId = entryId,
                                openRequestId = Clock.System.now().toEpochMilliseconds()
                            )
                        )
                    }

                    // Events tab first, like the chat tab for chats, then the event on top
                    data.eventId?.let { eventId ->
                        navigator.navigate(Route.Events())
                        navigator.navigate(Route.EventDetail(eventId = eventId))
                    }
                }
        }

        // Track the own user's "share my location" setting reactively and (re-)evaluate
        // location tracking whenever the login state or that setting changes.
        viewModelScope.launch {
            SessionCache.authState.flatMapLatest { authState ->
                if (authState is SessionCache.AuthState.LoggedIn) {
                    userRepository.getUserByIdFlow(authState.userId)
                } else {
                    flowOf(null)
                }
            }.collectLatest { ownUser ->
                ownLocationShared = ownUser?.locationShared ?: false
                updateLocationTracking()
            }
        }
    }

    private var ownLocationShared = false

    /** Re-evaluates login state, foreground state, and the share setting, then starts/stops tracking. */
    private fun updateLocationTracking() {
        if (SessionCache.isLoggedIn() && AppLifecycleManager.isAppInForeground && ownLocationShared) {
            startLocationTracking()
        } else {
            stopLocationTracking()
        }
    }


    fun startSocketConnection() {
        viewModelScope.launch {
            if (!socketConnectionManager.isConnectedNow() && SessionCache.isLoggedIn()){
                val serverurl = SocketConnectionManager.getSocketUrl(settingsRepository.getServerUrl())
                socketConnectionManager.connect(
                    serverUrl = serverurl,
                    onError = {
                        //startSocketConnection()
                        if (!socketConnectionManager.isConnectedNow()) {
                            //SessionCache.updateOnline(false)
                        }
                    },
                    onClose = {}
                )
            }
        }
    }

    /**
     * Desktop after the system woke up: reconnect, then sync once the socket is back (the network
     * often needs a few seconds; the manager's backoff keeps trying), so messages from the sleep
     * show up even while the window stays hidden.
     */
    private suspend fun reconnectAndSyncAfterWake() {
        if (!SessionCache.isLoggedIn()) return
        startSocketConnection()
        socketConnectionManager.isConnected.first { it }
        dataSyncCoordinator.dataSync(reason = "systemWake")
    }

    private var permissionRequestJob: Job? = null
    private var locationTrackingJob: Job? = null

    private fun startLocationTracking() {
        // Desktop has no GPS and can't request the permission - never touch location tracking
        // (or the synced "share my location" setting) from here on non-mobile platforms, so a
        // desktop session never disables location sharing for the user's phone.
        if (!appVersion.isMobile()) return
        if (locationTrackingJob != null || permissionRequestJob != null) return // Already tracking or requesting
        if (!ownLocationShared) return // Sharing disabled - don't even ask for permission

        // Requesting the permission shows a system dialog, which briefly pauses/backgrounds
        // our activity. That must NOT cancel this in-flight request (stopLocationTracking()
        // only cancels locationTrackingJob), otherwise we'd lose the result and re-prompt
        // again on every resume.
        permissionRequestJob = viewModelScope.launch {
            val permission = locationService.requestLocationPermission()
            permissionRequestJob = null

            if (permission == PermissionState.DENIED) {
                // User explicitly denied the permission - turn sharing back off so we
                // don't prompt again on every resume/sync; they can re-enable it manually.
                println("Location tracking: Permission denied, disabling location sharing")
                ownLocationShared = false
                // No popup: this runs on its own after the permission prompt, the user can't act on it
                userRepository.disableLocationSharingForAllFriends()
            }

            if (permission != PermissionState.GRANTED) {
                println("Location tracking: Permission not granted")
                return@launch
            }

            locationTrackingJob = viewModelScope.launch {
                val sendRule = OwnLocationSendRule()

                locationService.getLocationFlow()
                    .filterNotNull() //filter location for not null
                    .combine(socketConnectionManager.connectedFlow) { location, connected ->
                        if (connected) location else null
                    }
                    .filterNotNull() //filter for connected
                    .collect { fix ->
                        val location = sendRule.locationToSend(fix, Clock.System.now()) ?: return@collect
                        // A failed send isn't reported: the next fix tries again
                        if (sendOwnLocation(location)) sendRule.onSent(location, Clock.System.now())
                    }
            }
        }
    }

    /** False when the location did not get out. */
    private suspend fun sendOwnLocation(location: DeviceLocation): Boolean {
        // Speed and heading are sent if any user in the friends list has shareSpeedHeading enabled
        val shareSpeedHeading = userRepository.getFriends("").any { it.shareSpeedHeading }
        val update = SocketConnectionMessage.LocationUpdate(
            lat = location.coordinates.lat,
            long = location.coordinates.long,
            speed = if (shareSpeedHeading) location.speed else null,
            heading = if (shareSpeedHeading) location.heading?.toDouble() else null,
            altitude = location.altitude?.toDouble(),
            batteryLevel = batteryService.getBatteryLevel(),
        )
        return socketConnectionManager.sendMessage(AppJson.instance.encodeToString(update as SocketConnectionMessage))
    }

    private fun stopLocationTracking() {
        locationTrackingJob?.cancel()
        locationTrackingJob = null
    }

    /**
     * The chat a tapped notification belongs to. Notifications posted before the chat migration
     * carry the partner's user id: that one maps to the DIRECT chat. Null when neither is stored.
     */
    /**
     * Notifications posted before the chat migration carry user ids: their reply and mark-as-read
     * would hit the wrong id, and a new message of the same chat would post a second one. Cleared
     * once on the first start after the update. A failure only leaves them showing.
     */
    private fun clearPreChatNotificationsOnce() {
        viewModelScope.launch {
            try {
                if (settingsRepository.isPreChatNotificationsCleared()) return@launch
                notifier.cancelAllNotifications()
                settingsRepository.setPreChatNotificationsCleared()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                println("[GlobalViewModel] Clearing notifications from before the chat migration failed: $e")
            }
        }
    }

    private suspend fun resolveNotifiedChatId(notifiedId: String): String? =
        chatRepository.getChatById(notifiedId)?.id ?: chatRepository.getDirectChatIdForUser(notifiedId)
}