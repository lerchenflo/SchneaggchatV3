package org.lerchenflo.schneaggchatv3mp.games.data.live

import io.ktor.client.HttpClient
import io.ktor.client.plugins.websocket.WebSocketException
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.url
import io.ktor.websocket.DefaultWebSocketSession
import io.ktor.websocket.Frame
import io.ktor.websocket.WebSocketSession
import io.ktor.websocket.close
import io.ktor.websocket.readText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.SendChannel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.consumeAsFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.dropWhile
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.io.IOException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import org.lerchenflo.schneaggchatv3mp.app.AppLifecycleManager
import org.lerchenflo.schneaggchatv3mp.app.domain.Logger
import org.lerchenflo.schneaggchatv3mp.datasource.network.auth.AuthSessionManager
import org.lerchenflo.schneaggchatv3mp.datasource.network.auth.JwtUtils
import org.lerchenflo.schneaggchatv3mp.datasource.network.auth.RefreshReason
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveConnectionState
import org.lerchenflo.schneaggchatv3mp.settings.domain.SettingsRepository
import kotlin.concurrent.Volatile
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

private const val CLOSE_SERVER_RESTARTS = 1012
private const val CLOSE_REPLACED = 4000
private const val CLOSE_PROTOCOL_MISMATCH = 4001
private const val CLOSE_SIGN_IN_AGAIN = 4004
/** A newer connection of the same user came in before this one was greeted, mostly a late one of this phone. */
private const val CLOSE_REPLACED_BEFORE_WELCOME = 4005

private val FIRST_RETRY_DELAY = 1.seconds
private const val MAX_RETRY_DOUBLINGS = 5

/** In a lobby or match, a phone that only checks a message keeps its connection, one that is put away doesn't. */
private val LOBBY_BACKGROUND_GRACE = 60.seconds

/** Without a lobby there is no seat to keep: once the connection is gone, the server sends invites as a push. */
private val LIST_BACKGROUND_GRACE = 1.seconds

/** A dead network must not keep the closed connection around. */
private val FAREWELL_TIMEOUT = 1.seconds

/** A few questions at once find a quick answer soon. After that they mostly tell whether anybody still answers. */
private const val FIRST_TIME_QUESTIONS = 5
private val FIRST_TIME_QUESTION_INTERVAL = 300.milliseconds
private val TIME_QUESTION_INTERVAL = 5.seconds

/** From the login to the server's greeting. Whoever waits longer for the games is told that something is wrong. */
private val ATTEMPT_TIMEOUT = 10.seconds

/** Far below the ping timeout, so a tap into a dead connection doesn't go unnoticed. */
private val ANSWER_TIMEOUT = 5.seconds

/** Reads and writes the frames of the live games; each frame class names its own type field. */
val LiveJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}

/**
 * The connection to the server's live games (`/gamews`), apart from the chat's socket. From [open]
 * to [close] it says hello, keeps reading and gets back after every loss.
 *
 * @param keepAliveInBackground true on desktop, where another window in front doesn't mean the player left.
 */
class LiveGameSocket(
    private val httpClient: HttpClient,
    private val authSession: AuthSessionManager,
    private val settingsRepository: SettingsRepository,
    private val logger: Logger,
    private val scope: CoroutineScope,
    private val keepAliveInBackground: Boolean,
) {
    private val _state = MutableStateFlow(LiveConnectionState.CLOSED)
    val state: StateFlow<LiveConnectionState> = _state.asStateFlow()

    val clock = ServerClock()

    /** The user doesn't want to wait any longer, not even for the attempt that runs. */
    private val retryTaps = Channel<Unit>(Channel.CONFLATED)

    /** The user is back in the app: a good moment for the next attempt, but none that runs is given up for it. */
    private val appReturns = Channel<Unit>(Channel.CONFLATED)

    private val _silences = Channel<Unit>(Channel.CONFLATED)
    /** The server didn't answer after a request, which is lost with the connection. */
    val silences: Flow<Unit> = _silences.receiveAsFlow()

    private val answerChecks = Channel<Unit>(Channel.CONFLATED)
    private val lastAnsweredQuestion = MutableStateFlow(0)

    @Volatile
    private var isServerTellingTime = false

    private var connectionJob: Job? = null

    @Volatile
    private var session: WebSocketSession? = null

    /** Where the frames for the server go in; null without a connection. */
    @Volatile
    private var outbox: SendChannel<Frame>? = null

    /**
     * [onFrame] gets every frame in the order the server sent them. While [isInLobby], the connection
     * outlives a short trip to another app. [onServerRestart]: nothing the server knew is left.
     */
    fun open(isInLobby: Flow<Boolean>, onServerRestart: () -> Unit, onFrame: suspend (LiveServerFrame) -> Unit) {
        val previousJob = connectionJob
        connectionJob = scope.launch {
            previousJob?.join()
            launch { AppLifecycleManager.appResumedEvent.collect { onAppResumed() } }
            isWanted(isInLobby).collectLatest { isWanted ->
                if (isWanted) keepConnected(onServerRestart, onFrame)
                else if (_state.value == LiveConnectionState.CONNECTED) _state.value = LiveConnectionState.RECONNECTING
            }
        }
    }

    /** Sends [lastFrame] before it hangs up, unless the connection is lost anyway. */
    fun close(lastFrame: LiveClientFrame? = null) {
        val job = connectionJob ?: return
        _state.value = LiveConnectionState.CLOSED
        scope.launch {
            withTimeoutOrNull(FAREWELL_TIMEOUT) {
                if (lastFrame != null) send(lastFrame)
                session?.close()
            }
            job.cancelAndJoin()
            // Its last steps may have changed the state once more, unless the area is open again
            if (connectionJob === job) _state.value = LiveConnectionState.CLOSED
        }
    }

    fun retry() {
        retryTaps.trySend(Unit)
    }

    /** Not after another device took over: only the user may take the match back, not a mere app switch. */
    private fun onAppResumed() {
        val state = _state.value
        if (state == LiveConnectionState.RECONNECTING || state == LiveConnectionState.UNAVAILABLE) appReturns.trySend(Unit)
    }

    /** False when there is no connection to send it on. */
    suspend fun send(frame: LiveClientFrame): Boolean {
        val openOutbox = outbox ?: return false
        return try {
            openOutbox.send(Frame.Text(LiveJson.encodeToString(LiveClientFrame.serializer(), frame)))
            true
        } catch (e: Exception) {
            // The reading side notices the loss and reconnects
            currentCoroutineContext().ensureActive()
            false
        }
    }

    /** [send] for what the user tapped: notices soon when the connection is dead. */
    suspend fun sendRequest(frame: LiveClientFrame): Boolean {
        val isSent = send(frame)
        if (isSent && isServerTellingTime) answerChecks.trySend(Unit)
        return isSent
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun isWanted(isInLobby: Flow<Boolean>): Flow<Boolean> {
        if (keepAliveInBackground) return flowOf(true)
        // The user has just opened the area, so the app is in front, even if it was not reported yet
        val isInFront = AppLifecycleManager.isAppInForegroundFlow.dropWhile { !it }.onStart { emit(true) }
        return combine(isInFront, isInLobby) { isInForeground, inLobby -> backgroundGrace(isInForeground, inLobby) }
            .distinctUntilChanged()
            .transformLatest { grace ->
                if (grace != null) delay(grace)
                emit(grace == null)
            }
            .distinctUntilChanged()
    }

    /** How long the connection stays from now on, null in the foreground: as long as the user does. */
    private fun backgroundGrace(isInForeground: Boolean, isInLobby: Boolean): Duration? = when {
        isInForeground -> null
        isInLobby -> LOBBY_BACKGROUND_GRACE
        else -> LIST_BACKGROUND_GRACE
    }

    private suspend fun keepConnected(onServerRestart: () -> Unit, onFrame: suspend (LiveServerFrame) -> Unit) {
        // Back from another app: that is no reason to take the match away from the other device
        if (_state.value.waitsForUser) waitForUser(_state.value)
        retryTaps.tryReceive()
        var failedAttempts = 0
        var lastEnd: ConnectionEnd? = null
        while (true) {
            if (_state.value != LiveConnectionState.UNAVAILABLE) {
                _state.value = if (_state.value.wasConnected) LiveConnectionState.RECONNECTING else LiveConnectionState.CONNECTING
            }
            // Where the refused login can't be told from other failures, the second one in a row can be a token only the server knows to be dead
            val end = connectOnce(isRejectedToken = lastEnd?.isLoginRefused == true && failedAttempts == 1 || failedAttempts == 2, onFrame = onFrame)
            if (_state.value == LiveConnectionState.CLOSED) return
            failedAttempts = if (end.wasWelcomed || end.isGivenUpByUser) 0 else failedAttempts + 1
            val isWorthAnotherAttemptNow = end.isWorthAnotherAttemptNow(previous = lastEnd)
            lastEnd = end

            if (end.closeCode == CLOSE_SERVER_RESTARTS) onServerRestart()
            when {
                end.isGivenUpByUser -> showNewAttempt()
                isWorthAnotherAttemptNow -> Unit
                end.closeCode == CLOSE_REPLACED -> waitForUser(LiveConnectionState.REPLACED)
                end.closeCode == CLOSE_PROTOCOL_MISMATCH -> waitForUser(LiveConnectionState.UPDATE_REQUIRED)
                end.closeCode == CLOSE_SIGN_IN_AGAIN -> _state.value = LiveConnectionState.RECONNECTING
                else -> {
                    _state.value = if (end.wasWelcomed || _state.value == LiveConnectionState.RECONNECTING) {
                        LiveConnectionState.RECONNECTING
                    } else {
                        LiveConnectionState.UNAVAILABLE
                    }
                    val isTapped = waitForRetry(retryDelay(failedAttempts))
                    if (isTapped) {
                        failedAttempts = 0
                        showNewAttempt()
                    }
                }
            }
        }
    }

    /** Only after a tap: what the app tries by itself doesn't take the note away. */
    private fun showNewAttempt() {
        if (_state.value == LiveConnectionState.UNAVAILABLE) _state.value = LiveConnectionState.CONNECTING
    }

    private fun retryDelay(failedAttempts: Int): Duration =
        FIRST_RETRY_DELAY * (1 shl (failedAttempts - 1).coerceIn(0, MAX_RETRY_DOUBLINGS))

    /** True when the user didn't want to wait. */
    private suspend fun waitForRetry(maxWait: Duration): Boolean {
        appReturns.tryReceive()
        return withTimeoutOrNull(maxWait) {
            select {
                retryTaps.onReceive { true }
                appReturns.onReceive { false }
            }
        } ?: false
    }

    private suspend fun waitForUser(state: LiveConnectionState) {
        _state.value = state
        retryTaps.tryReceive()
        retryTaps.receive()
        _state.value = LiveConnectionState.CONNECTING
    }

    private suspend fun refreshTokenIfNeeded(isRejectedToken: Boolean) {
        val tokens = authSession.currentTokens() ?: return
        if (isRejectedToken || !JwtUtils.isTokenDateValid(tokens.accessToken)) {
            authSession.refresh(RefreshReason.SocketHandshake, presentedRefreshToken = tokens.refreshToken)
        }
    }

    /** Returns when the connection is over, whatever ended it. */
    private suspend fun connectOnce(isRejectedToken: Boolean, onFrame: suspend (LiveServerFrame) -> Unit): ConnectionEnd {
        val steps = AttemptSteps()
        var closeCode: Int? = null
        isServerTellingTime = false
        var failure: Exception? = null
        try {
            withHelpers {
                val attemptWatch = launch { giveUpWithoutWelcome() }
                refreshTokenIfNeeded(isRejectedToken)
                steps.hasToken()
                val socketUrl = liveSocketUrl(settingsRepository.getServerUrl())
                val accessToken = authSession.currentTokens()?.accessToken
                val isSlow = settingsRepository.getSlowGameConnectionFlow().first()
                httpClient.webSocket(
                    request = {
                        url(socketUrl)
                        accessToken?.let { bearerAuth(it) }
                    }
                ) {
                    steps.hasSocket()
                    session = this
                    readFrames(isSlow = isSlow, onFrame = onFrame) {
                        attemptWatch.cancel()
                        steps.isWelcomed()
                        logger.logInfo("Live games: connected after $steps")
                    }
                    closeCode = closeCodeOrNull()
                }
            }
        } catch (e: Exception) {
            currentCoroutineContext().ensureActive()
            failure = e
        } finally {
            session = null
            outbox = null
        }
        logger.logInfo("Live games: connection ended after $steps, close code $closeCode, ${failure?.message ?: "no error"}")
        return ConnectionEnd(
            wasWelcomed = steps.wasWelcomed,
            closeCode = closeCode,
            isLoginRefused = failure is WebSocketException,
            isGivenUpByUser = failure is RetryTapped,
        )
    }

    /** Says hello and reads until the connection is over. */
    private suspend fun DefaultWebSocketSession.readFrames(
        isSlow: Boolean,
        onFrame: suspend (LiveServerFrame) -> Unit,
        onWelcome: suspend () -> Unit,
    ) = withHelpers {
        outbox = if (isSlow) slowOutbox(outgoing) else outgoing
        this@LiveGameSocket.send(LiveClientFrame.Hello())
        val messages = incoming.consumeAsFlow().let { if (isSlow) it.deliveredLate() else it }
        collectUntilSilence(messages) { message ->
            val frame = (message as? Frame.Text)?.let { parse(it.readText()) } ?: return@collectUntilSilence
            // The player has left, what still comes in would show up on the next visit
            if (_state.value == LiveConnectionState.CLOSED) return@collectUntilSilence
            if (frame is LiveServerFrame.Time) {
                clock.onAnswer(frame.id, frame.serverTime)
                lastAnsweredQuestion.value = frame.id
                return@collectUntilSilence
            }
            if (frame is LiveServerFrame.Welcome) {
                onWelcome()
                clock.restart(frame.serverTime)
                isServerTellingTime = FEATURE_TIME in frame.features
                if (isServerTellingTime) launch { keepAskingForTheTime() }
            }
            onFrame(frame)
            if (frame is LiveServerFrame.Welcome) _state.value = LiveConnectionState.CONNECTED
        }
    }

    /** What [block] launches ends with it: launched in the session itself, the connection would wait for it and never be over. */
    private suspend fun withHelpers(block: suspend CoroutineScope.() -> Unit) = coroutineScope {
        block()
        coroutineContext.cancelChildren()
    }

    private suspend fun collectUntilSilence(messages: Flow<Frame>, onMessage: suspend (Frame) -> Unit) = coroutineScope {
        val silenceWatch = launch { failOnSilence() }
        messages.collect { onMessage(it) }
        silenceWatch.cancel()
    }

    private suspend fun giveUpWithoutWelcome() {
        val isTapped = withTimeoutOrNull(ATTEMPT_TIMEOUT) { retryTaps.receive() } != null
        throw if (isTapped) RetryTapped() else IOException("no welcome")
    }

    private suspend fun failOnSilence() {
        for (check in answerChecks) {
            if (isAnswering()) continue
            _silences.trySend(Unit)
            giveUpConnection()
        }
    }

    private suspend fun isAnswering(): Boolean {
        val questionId = clock.ask()
        send(LiveClientFrame.Time(questionId))
        return withTimeoutOrNull(ANSWER_TIMEOUT) { lastAnsweredQuestion.first { it >= questionId } } != null
    }

    private fun giveUpConnection(): Nothing {
        // Hanging up can take a while on a dead connection
        outbox = null
        if (_state.value == LiveConnectionState.CONNECTED) _state.value = LiveConnectionState.RECONNECTING
        throw IOException("no answer")
    }

    private fun CoroutineScope.slowOutbox(outgoing: SendChannel<Frame>): SendChannel<Frame> {
        val frames = Channel<Frame>(Channel.UNLIMITED)
        launch { frames.receiveAsFlow().deliveredLate().collect { outgoing.send(it) } }
        return frames
    }

    private suspend fun keepAskingForTheTime() {
        repeat(FIRST_TIME_QUESTIONS) {
            send(LiveClientFrame.Time(clock.ask()))
            delay(FIRST_TIME_QUESTION_INTERVAL)
        }
        while (true) {
            delay(TIME_QUESTION_INTERVAL)
            // Who only drives or watches asks for nothing else. The first silence can also be a pause of the app itself
            if (!isAnswering() && !isAnswering()) giveUpConnection()
        }
    }

    private suspend fun DefaultWebSocketSession.closeCodeOrNull(): Int? =
        withTimeoutOrNull(500.milliseconds) { closeReason.await() }?.code?.toInt()

    /** Null for a frame this app version doesn't know. */
    private suspend fun parse(text: String): LiveServerFrame? = try {
        LiveJson.decodeFromString(LiveServerFrame.serializer(), text)
    } catch (e: SerializationException) {
        logger.logWarning("Live games: frame skipped (${e.message?.take(200)})")
        null
    } catch (e: IllegalArgumentException) {
        logger.logWarning("Live games: frame skipped (${e.message?.take(200)})")
        null
    }

    private class RetryTapped : Exception("the user tapped retry")

    private class ConnectionEnd(
        val wasWelcomed: Boolean,
        val closeCode: Int?,
        val isLoginRefused: Boolean,
        val isGivenUpByUser: Boolean,
    ) {
        /** Older servers close with the same code when another device takes over, but never before the greeting. */
        private val wasReplacedBeforeWelcome = !wasWelcomed && (closeCode == CLOSE_REPLACED_BEFORE_WELCOME || closeCode == CLOSE_REPLACED)

        /** Once each, a second time in a row it is no coincidence. */
        fun isWorthAnotherAttemptNow(previous: ConnectionEnd?): Boolean =
            (isLoginRefused && previous?.isLoginRefused != true) ||
                (wasReplacedBeforeWelcome && previous?.wasReplacedBeforeWelcome != true)
    }

    /** How far an attempt came and how long each step took, for the log. */
    private class AttemptSteps {
        private val start = TimeSource.Monotonic.markNow()
        private val steps = mutableListOf<String>()
        var wasWelcomed = false
            private set

        fun hasToken() = add("token")
        fun hasSocket() = add("handshake")
        fun isWelcomed() {
            wasWelcomed = true
            add("welcome")
        }

        private fun add(step: String) {
            steps += "$step at ${start.elapsedNow().inWholeMilliseconds} ms"
        }

        override fun toString() = "${start.elapsedNow().inWholeMilliseconds} ms (${steps.joinToString()})"
    }
}

private fun liveSocketUrl(serverUrl: String): String =
    serverUrl.trimEnd('/').replaceFirst("http", "ws") + "/gamews"
