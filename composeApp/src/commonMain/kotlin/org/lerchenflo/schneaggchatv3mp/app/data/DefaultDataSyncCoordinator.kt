package org.lerchenflo.schneaggchatv3mp.app.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.lerchenflo.schneaggchatv3mp.app.AppLifecycleManager
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.domain.DataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.DataSyncCoordinator
import org.lerchenflo.schneaggchatv3mp.app.domain.DataSyncJobStatus
import org.lerchenflo.schneaggchatv3mp.app.domain.DataSyncJobType
import org.lerchenflo.schneaggchatv3mp.app.domain.DataSyncJobType.EVENTS
import org.lerchenflo.schneaggchatv3mp.app.domain.DataSyncJobType.GROUPS
import org.lerchenflo.schneaggchatv3mp.app.domain.DataSyncJobType.MAP
import org.lerchenflo.schneaggchatv3mp.app.domain.DataSyncJobType.MEDIA
import org.lerchenflo.schneaggchatv3mp.app.domain.DataSyncJobType.MESSAGES
import org.lerchenflo.schneaggchatv3mp.app.domain.DataSyncJobType.USERS
import org.lerchenflo.schneaggchatv3mp.app.domain.DataSyncState
import org.lerchenflo.schneaggchatv3mp.app.domain.EmptyDataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.Logger
import org.lerchenflo.schneaggchatv3mp.app.domain.asEmptyDataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.isNetworkerror
import org.lerchenflo.schneaggchatv3mp.app.domain.onError
import org.lerchenflo.schneaggchatv3mp.app.domain.onSuccess
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatRepository
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageRepository
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentityRepository
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserRepository
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.ChatExtensionRepository
import org.lerchenflo.schneaggchatv3mp.events.domain.EventRepository
import org.lerchenflo.schneaggchatv3mp.feedback.domain.FeedbackRepository
import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.MapRepository
import org.lerchenflo.schneaggchatv3mp.settings.domain.SettingsRepository
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagRepository
import org.lerchenflo.schneaggchatv3mp.utilities.device.AppVersion

/**
 * [DataSyncCoordinator] running the repositories' own syncs. Moved verbatim from AppRepository
 * (dataSync, dataSyncLock, dataSyncState, and getMissingPics as the MEDIA job).
 *
 * @param externalScope app-wide scope (Koin passes `ApplicationScope`) that [dataSync] runs in,
 * so a sync finishes even when its caller (e.g. a screen that navigates away) is cancelled
 *. Tests pass `backgroundScope`.
 */
class DefaultDataSyncCoordinator(
    private val userRepository: UserRepository,
    private val chatRepository: ChatRepository,
    private val messageRepository: MessageRepository,
    private val mapRepository: MapRepository,
    private val eventRepository: EventRepository,
    private val chatExtensionRepository: ChatExtensionRepository,
    private val feedbackRepository: FeedbackRepository,
    private val tagRepository: TagRepository,
    private val userIdentityRepository: UserIdentityRepository,
    private val settingsRepository: SettingsRepository,
    private val loggingRepository: Logger,
    private val appVersion: AppVersion,
    private val externalScope: CoroutineScope,
) : DataSyncCoordinator {

    private val dataSyncLock = Mutex()

    // The background load of every chat's whole history; only touched under dataSyncLock
    private var historyLoadJob: Job? = null

    private fun updateSyncJob(type: DataSyncJobType, status: DataSyncJobStatus, error: DataError? = null) {
        _dataSyncState.update { current ->
            current.copy(
                jobs = current.jobs.map { if (it.type == type) it.copy(status = status, error = error) else it },
                exitedWithErrors = current.exitedWithErrors || (error != null && !error.isNetworkerror())
            )
        }
    }

    private val _dataSyncState = MutableStateFlow(DataSyncState())
    override val dataSyncState: StateFlow<DataSyncState> = _dataSyncState.asStateFlow()

    override suspend fun dataSync(reason: String) {

        // externalScope: started before the first suspension point, so the sync
        // finishes even when the caller (e.g. a screen that navigates away) is cancelled meanwhile.
        externalScope.async {
            SessionCache.requireLoggedIn() ?: return@async

            // tryLock instead of isLocked + withLock: two calls that both passed an isLocked check
            // before either took the lock would run two full syncs back to back
            if (!dataSyncLock.tryLock()) {
                println("Datasync started but already running (reason: $reason)")
                dataSyncLock.withLock {  } //Awaiting finish and return to apply normal data sync await logic
                return@async
            }

            try {
                _dataSyncState.update {
                    it.copy(
                        isSyncing = true,
                        exitedWithErrors = false, //Reset error when synching again
                        // Reset stale statuses from the previous run, otherwise a job that hasn't
                        // started yet (e.g. MEDIA, which runs last) would still show its old
                        // SUCCESS/FAILED status while other jobs are already RUNNING.
                        jobs = it.jobs.map { job -> job.copy(status = DataSyncJobStatus.IDLE, error = null) }
                    )
                }
                println("Starting datasync (reason: $reason)")

                try {
                    coroutineScope {
                        // Chats deleted this sync - purged again after awaitAll below, since a
                        // message write could re-insert rows right after the chat sync's own
                        // delete (ChatResponseWriter.delete) ran.
                        val removedChatIds = mutableListOf<String>()

                        // Launch all sync operations concurrently
                        val userJob = async {
                            runSyncJob(USERS, "User") {
                                userRepository.syncUsers().onSuccess { settingsRepository.syncSeenState() }
                            }
                        }

                        // First: the message job needs every chat (initial load edges, unknown-chat rule)
                        val chatJob = async {
                            runSyncJob(GROUPS, "Chat") {
                                chatRepository.syncChats()
                                    .onSuccess { removedChatIds += it }
                                    .asEmptyDataResult()
                            }
                        }

                        val messageJob = async {
                            chatJob.join()
                            runSyncJob(MESSAGES, "Message") {
                                // Media is fetched afterwards as part of the MEDIA job so its
                                // progress indicator covers the actual download work.
                                messageRepository.syncMessages(fetchMedia = false)
                            }
                        }

                        val mapJob = async {
                            runSyncJob(MAP, "Map") { mapRepository.syncMapEntries() }
                        }

                        val eventJob = async {
                            runSyncJob(EVENTS, "Event") { eventRepository.syncEvents() }
                        }

                        // No line of their own in the sync progress: a failure is only logged
                        val chatExtensionJob = async {
                            runQuietSync("Chat extension") { chatExtensionRepository.syncChatExtensions() }
                        }
                        val feedbackJob = async {
                            runQuietSync("Feedback") { feedbackRepository.syncFeedback() }
                        }
                        val tagCatalogJob = async {
                            runQuietSync("Tag catalog") { tagRepository.syncCatalog() }
                        }

                        // Wait for all to complete (errors are already handled)
                        awaitAll(userJob, messageJob, chatJob, mapJob, eventJob, chatExtensionJob, feedbackJob, tagCatalogJob)

                        // A message write may have re-inserted rows just after the chat sync's
                        // own delete ran, so repeat it once everything has settled.
                        messageRepository.deleteMessagesForChats(removedChatIds)
                        chatExtensionRepository.deleteExtensionsForChats(removedChatIds)

                        runSyncJob(MEDIA, "Media") {
                            getMissingPics()
                            DataResult.Success(Unit)
                        }
                    }

                    println("Data sync finished, started from $reason")
                    startHistoryLoad()
                } finally {
                    _dataSyncState.update {
                        it.copy(
                            isSyncing = false
                        )
                    }
                }
            } finally {
                dataSyncLock.unlock()
            }
        }.await()
    }

    /**
     * Runs the job [type] and shows its progress and result in [dataSyncState]. An error [sync]
     * returns was already logged where it happened; an exception is logged here.
     */
    private suspend fun runSyncJob(
        type: DataSyncJobType,
        name: String,
        sync: suspend () -> EmptyDataResult<DataError>,
    ) {
        updateSyncJob(type, DataSyncJobStatus.RUNNING)
        try {
            sync()
                .onSuccess { updateSyncJob(type, DataSyncJobStatus.SUCCESS) }
                .onError { error -> updateSyncJob(type, DataSyncJobStatus.FAILED, error) }
        } catch (e: Exception) {
            currentCoroutineContext().ensureActive()
            updateSyncJob(type, DataSyncJobStatus.FAILED, DataError.Unknown(message = e.message))
            loggingRepository.logWarning("$name sync failed: ${e.message}")
        }
    }

    /**
     * Starts loading every chat's whole history (user, 2026-12-21), unless a run is still going.
     * Not awaited: long chats take minutes and must not hold up the sync. Runs only while
     * [mayLoadHistory]; the next sync goes on where it stopped.
     */
    private fun startHistoryLoad() {
        if (historyLoadJob?.isActive == true) return
        historyLoadJob = externalScope.launch {
            runQuietSync("History") { messageRepository.loadFullHistory(::mayLoadHistory) }
        }
    }

    /** Logged in, online, in the foreground and on Wi-Fi (user, 2026-12-21: even the texts only on Wi-Fi). */
    private fun mayLoadHistory(): Boolean =
        SessionCache.isLoggedIn() && SessionCache.isOnline() &&
            AppLifecycleManager.isAppInForeground && appVersion.isOnWifi()

    /** Runs a sync that has no line in [dataSyncState]: a failure is only logged. */
    private suspend fun runQuietSync(name: String, sync: suspend () -> Unit) {
        try {
            sync()
        } catch (e: Exception) {
            currentCoroutineContext().ensureActive()
            loggingRepository.logWarning("$name sync failed: ${e.message}")
        }
    }

    /**
     * Get missing profile pics (On ios after update installation, there are no more pictures)
     */
    private suspend fun getMissingPics() = coroutineScope {
        // Check user profile pics (UserRepository), in parallel with the parts below
        launch { userRepository.fetchMissingProfilePictures() }

        // Check group chat pictures (ChatRepository), in parallel with the parts below
        launch { chatRepository.fetchMissingChatPictures() }

        // Check image and audio messages (MessageRepository), in parallel with the parts above
        launch { messageRepository.fetchMissingMessageMedia() }

        // Drop looked-up users (and pictures) not fetched for five days, forget lost picture files
        launch { userIdentityRepository.cleanUp() }
    }
}
