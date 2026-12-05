package org.lerchenflo.schneaggchatv3mp.app.data

import kotlinx.coroutines.CoroutineScope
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
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.app.domain.DataSyncCoordinator
import org.lerchenflo.schneaggchatv3mp.app.domain.DataSyncJobStatus
import org.lerchenflo.schneaggchatv3mp.app.domain.DataSyncJobType
import org.lerchenflo.schneaggchatv3mp.app.domain.DataSyncJobType.EVENTS
import org.lerchenflo.schneaggchatv3mp.app.domain.DataSyncJobType.GROUPS
import org.lerchenflo.schneaggchatv3mp.app.domain.DataSyncJobType.MAP
import org.lerchenflo.schneaggchatv3mp.app.domain.DataSyncJobType.MESSAGES
import org.lerchenflo.schneaggchatv3mp.app.domain.DataSyncJobType.USERS
import org.lerchenflo.schneaggchatv3mp.app.domain.DataSyncState
import org.lerchenflo.schneaggchatv3mp.app.domain.Logger
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatRepository
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageRepository
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentityRepository
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserRepository
import org.lerchenflo.schneaggchatv3mp.events.domain.EventRepository
import org.lerchenflo.schneaggchatv3mp.feedback.domain.FeedbackRepository
import org.lerchenflo.schneaggchatv3mp.groupextensions.domain.GroupExtensionRepository
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagRepository
import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.MapRepository

/**
 * [DataSyncCoordinator] running the repositories' own syncs. Moved verbatim from AppRepository
 * (dataSync, dataSyncLock, dataSyncState, and getMissingPics as the MEDIA job).
 *
 * @param externalScope app-wide scope (Koin passes `ApplicationScope`) that [dataSync] runs in,
 * so a sync finishes even when its caller (e.g. a screen that navigates away) is cancelled
 * (plan R2). Tests pass `backgroundScope`.
 */
class DefaultDataSyncCoordinator(
    private val userRepository: UserRepository,
    private val chatRepository: ChatRepository,
    private val messageRepository: MessageRepository,
    private val mapRepository: MapRepository,
    private val eventRepository: EventRepository,
    private val groupExtensionRepository: GroupExtensionRepository,
    private val feedbackRepository: FeedbackRepository,
    private val tagRepository: TagRepository,
    private val userIdentityRepository: UserIdentityRepository,
    private val loggingRepository: Logger,
    private val externalScope: CoroutineScope,
) : DataSyncCoordinator {

    private val dataSyncLock = Mutex()

    private fun updateSyncJob(type: DataSyncJobType, status: DataSyncJobStatus, error: String? = null) {
        _dataSyncState.update { current ->
            current.copy(
                jobs = current.jobs.map {
                    if (it.type == type) {
                        it.copy(
                            status = status, error = error
                        )
                    } else it
                },
                exitedWithErrors = if (current.exitedWithErrors) true else error != null //Keep error if one is set
            )
        }
    }

    private val _dataSyncState = MutableStateFlow(DataSyncState())
    override val dataSyncState: StateFlow<DataSyncState> = _dataSyncState.asStateFlow()

    override suspend fun dataSync(reason: String) {

        // externalScope (plan R2): started before the first suspension point, so the sync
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
                            try {
                                updateSyncJob(
                                    type = USERS,
                                    status = DataSyncJobStatus.RUNNING,
                                    error = null
                                )
                                userRepository.syncUsers()
                                updateSyncJob(
                                    type = USERS,
                                    status = DataSyncJobStatus.SUCCESS,
                                    error = null
                                )
                                //println("User sync completed successfully")
                            } catch (e: Exception) {
                                ensureActive()
                                updateSyncJob(
                                    type = USERS,
                                    status = DataSyncJobStatus.FAILED,
                                    error = e.message
                                )
                                loggingRepository.logWarning("User sync failed: ${e.message}")
                            }
                        }

                        // First: the message job needs every chat (initial load edges, unknown-chat rule)
                        val chatJob = async {
                            try {
                                updateSyncJob(
                                    type = GROUPS,
                                    status = DataSyncJobStatus.RUNNING,
                                    error = null
                                )
                                removedChatIds += chatRepository.syncChats()
                                updateSyncJob(
                                    type = GROUPS,
                                    status = DataSyncJobStatus.SUCCESS,
                                    error = null
                                )
                                                            } catch (e: Exception) {
                                ensureActive()
                                updateSyncJob(
                                    type = GROUPS,
                                    status = DataSyncJobStatus.FAILED,
                                    error = e.message
                                )
                                loggingRepository.logWarning("Chat sync failed: ${e.message}")
                            }
                        }

                        val messageJob = async {
                            chatJob.join()
                            try {
                                updateSyncJob(
                                    type = MESSAGES,
                                    status = DataSyncJobStatus.RUNNING,
                                    error = null
                                )
                                // Media is fetched afterwards as part of the MEDIA job so its
                                // progress indicator covers the actual download work.
                                messageRepository.syncMessages(fetchMedia = false)
                                updateSyncJob(
                                    type = MESSAGES,
                                    status = DataSyncJobStatus.SUCCESS,
                                    error = null
                                )
                                //println("Message sync completed successfully")
                            } catch (e: Exception) {
                                ensureActive()
                                updateSyncJob(
                                    type = MESSAGES,
                                    status = DataSyncJobStatus.FAILED,
                                    error = e.message
                                )
                                loggingRepository.logWarning("Message sync failed: ${e.message}")
                            }
                        }

                        val mapJob = async {
                            try {
                                updateSyncJob(
                                    type = MAP,
                                    status = DataSyncJobStatus.RUNNING,
                                    error = null
                                )
                                mapRepository.syncMapEntries()
                                updateSyncJob(
                                    type = MAP,
                                    status = DataSyncJobStatus.SUCCESS,
                                    error = null
                                )
                                //println("Map sync completed successfully")
                            } catch (e: Exception) {
                                ensureActive()
                                updateSyncJob(
                                    type = MAP,
                                    status = DataSyncJobStatus.FAILED,
                                    error = e.message
                                )
                                loggingRepository.logWarning("Map sync failed: ${e.message}")
                            }
                        }

                        val eventJob = async {
                            try {
                                updateSyncJob(
                                    type = EVENTS,
                                    status = DataSyncJobStatus.RUNNING,
                                    error = null
                                )
                                eventRepository.syncEvents()
                                updateSyncJob(
                                    type = EVENTS,
                                    status = DataSyncJobStatus.SUCCESS,
                                    error = null
                                )
                            } catch (e: Exception) {
                                ensureActive()
                                updateSyncJob(
                                    type = EVENTS,
                                    status = DataSyncJobStatus.FAILED,
                                    error = e.message
                                )
                                loggingRepository.logWarning("Event sync failed: ${e.message}")
                            }
                        }

                        // No line of their own in the sync progress: a failure is only logged
                        val groupExtensionJob = async {
                            runQuietSync("Group extension") { groupExtensionRepository.syncGroupExtensions() }
                        }
                        val feedbackJob = async {
                            runQuietSync("Feedback") { feedbackRepository.syncFeedback() }
                        }
                        val tagCatalogJob = async {
                            runQuietSync("Tag catalog") { tagRepository.syncCatalog() }
                        }

                        // Wait for all to complete (errors are already handled)
                        awaitAll(userJob, messageJob, chatJob, mapJob, eventJob, groupExtensionJob, feedbackJob, tagCatalogJob)

                        // A message write may have re-inserted rows just after the chat sync's
                        // own delete ran, so repeat it once everything has settled.
                        messageRepository.deleteMessagesForChats(removedChatIds)
                        groupExtensionRepository.deleteExtensionsForGroups(removedChatIds)

                        try {
                            updateSyncJob(
                                type = DataSyncJobType.MEDIA,
                                status = DataSyncJobStatus.RUNNING,
                                error = null
                            )
                            getMissingPics()
                            updateSyncJob(
                                type = DataSyncJobType.MEDIA,
                                status = DataSyncJobStatus.SUCCESS,
                                error = null
                            )
                        } catch (e: Exception) {
                            currentCoroutineContext().ensureActive()
                            updateSyncJob(
                                type = DataSyncJobType.MEDIA,
                                status = DataSyncJobStatus.FAILED,
                                error = e.message
                            )
                            loggingRepository.logWarning("Media sync failed: ${e.message}")
                        }
                    }

                    println("Data sync finished, started from $reason")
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
