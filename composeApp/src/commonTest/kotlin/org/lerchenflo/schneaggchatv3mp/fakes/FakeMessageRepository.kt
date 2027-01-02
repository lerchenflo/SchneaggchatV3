package org.lerchenflo.schneaggchatv3mp.fakes

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.io.RawSource
import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.domain.DataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.EmptyDataResult
import org.lerchenflo.schneaggchatv3mp.chat.domain.MarkReadGuard
import org.lerchenflo.schneaggchatv3mp.chat.domain.Message
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageContent
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageRepository
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageType
import org.lerchenflo.schneaggchatv3mp.chat.domain.NewPoll
import org.lerchenflo.schneaggchatv3mp.chat.domain.PollMessage
import org.lerchenflo.schneaggchatv3mp.chat.domain.PollVote
import org.lerchenflo.schneaggchatv3mp.utilities.notifications.DecodedNotification

/**
 * In-memory [MessageRepository]. The reads serve [messages]; every write is only recorded (it
 * does not change [messages]), so a test sets up exactly the list it wants to see.
 *
 * The suspending sync/send entry points run an `on…` hook, which a test can replace to make the
 * call suspend (e.g. on a `CompletableDeferred`) or fail.
 */
class FakeMessageRepository : MessageRepository {

    data class SendCall(
        val ownId: String,
        val messageId: String?,
        val chatId: String,
        val content: MessageContent,
        val answerId: String?,
        val localPk: Long,
        val clientMessageId: String?,
    )

    data class SendVoiceCall(
        val ownId: String,
        val chatId: String,
        val recordingPath: String,
        val answerid: String?,
    )
    data class EditCall(val message: Message, val newContent: String)
    data class ReactCall(val messageId: String, val content: String)
    data class VotePollCall(val ownId: String, val pollVote: PollVote)
    data class DeletePollOptionCall(val ownId: String, val messageId: String, val optionId: String)
    data class MarkReadCall(val chatId: String, val timestamp: String)

    /** [newestMessageId] is what the caller's `readNewestMessageId` returned at call time. */
    data class MarkReadInBackgroundCall(
        val chatId: String,
        val guard: MarkReadGuard,
        val newestMessageId: String?,
    )

    /** What the reads return. Messages of one chat are found by their chat id. */
    val messages = MutableStateFlow<List<Message>>(emptyList())

    val sendCalls = CallLog<SendCall>()
    val sendVoiceCalls = CallLog<SendVoiceCall>()
    val sendOfflineCalls = CallLog<String>()
    val syncCalls = CallLog<Boolean>()
    val editCalls = CallLog<EditCall>()
    val deleteLocalCalls = CallLog<Long>()
    val deleteCalls = CallLog<String>()
    val reactCalls = CallLog<ReactCall>()
    val votePollCalls = CallLog<VotePollCall>()
    val deletePollOptionCalls = CallLog<DeletePollOptionCall>()
    val pushMessages = CallLog<DecodedNotification.Message>()
    val markReadCalls = CallLog<MarkReadCall>()
    val markReadInBackgroundCalls = CallLog<MarkReadInBackgroundCall>()
    val deletedChatMessages = CallLog<List<String>>()
    val loadOlderCalls = CallLog<String>()
    val pictureRequests = CallLog<List<String>>()
    val audioRequests = CallLog<List<String>>()
    val fileRequests = CallLog<List<String>>()
    val fetchMissingMediaCalls = CallLog<Unit>()
    val loadFullHistoryCalls = CallLog<Unit>()

    /** What [loadOlderMessages] answers. */
    var loadOlderResult: EmptyDataResult<DataError> = DataResult.Success(Unit)

    /** What [isChatHistoryCompleteFlow] serves for every chat. */
    val historyComplete = MutableStateFlow(false)

    override val fileProgress = MutableStateFlow<Map<String, Float>>(emptyMap())

    /** What [sendMessage], [sendVoiceMessage] and [sendFile] answer. */
    var sendResult: EmptyDataResult<DataError> = DataResult.Success(Unit)

    /** What [sendOfflineMessages] reports to its callback. */
    var offlineQueueErrors: List<DataError> = emptyList()

    var onSendMessage: suspend (SendCall) -> Unit = {}
    var onSendOfflineMessages: suspend (ownId: String) -> Unit = {}
    var onSyncMessages: suspend (fetchMedia: Boolean) -> Unit = {}
    var onFetchMissingMessageMedia: suspend () -> Unit = {}

    /** What [setAllChatMessagesRead] answers. */
    var markReadAccepted: Boolean = true

    // ─── Reads ────────────────────────────────────────────────────────────────

    override fun getMessagesByChatIdFlow(chatId: String, limit: Int): Flow<List<Message>> =
        messages.map { list -> list.inChat(chatId).take(limit) }

    override suspend fun getMessageCountSince(chatId: String, sinceMillis: Long): Int =
        messages.value.inChat(chatId).count { it.getSendDateAsLong() >= sinceMillis }

    override suspend fun getOldestUnreadSendDate(chatId: String): Long? =
        messages.value.inChat(chatId)
            .filter { !it.myMessage && !it.readByMe }
            .minOfOrNull { it.getSendDateAsLong() }

    override suspend fun getMessageById(id: String): Message? = messages.value.firstOrNull { it.id == id }

    override suspend fun getMessagesByIds(ids: List<String>): List<Message> =
        messages.value.filter { it.id in ids }

    override fun getImageMessagesForChatFlow(chatId: String): Flow<List<Message>> =
        getMessagesOfTypeForChatFlow(chatId, MessageType.IMAGE)

    override fun getMessagesOfTypeForChatFlow(chatId: String, type: MessageType): Flow<List<Message>> =
        messages.map { list -> list.inChat(chatId).filter { it.msgType == type } }

    override fun getMessageCountForChatFlow(chatId: String): Flow<Int> =
        messages.map { list -> list.inChat(chatId).size }

    override fun getLinkCandidateMessagesForChatFlow(chatId: String): Flow<List<Message>> =
        messages.map { list -> list.inChat(chatId).filter { it.content.contains("http") } }

    // ─── Media / cleanup ──────────────────────────────────────────────────────

    override suspend fun getPicturesForMessageIds(ids: List<String>) = pictureRequests.record(ids)

    override suspend fun getAudiosForMessageIds(ids: List<String>) = audioRequests.record(ids)

    override suspend fun getFilesForMessageIds(ids: List<String>) = fileRequests.record(ids)

    override suspend fun openViewOnce(messageId: String, stillWanted: () -> Boolean): DataResult<Message?, DataError> = DataResult.Success(null)

    override fun closeViewOnce(opened: Collection<Message>) = Unit

    override suspend fun keepViewOncePicture(messageId: String): DataResult<Boolean, DataError> = DataResult.Success(true)

    override suspend fun markHeard(messageId: String) = Unit

    override suspend fun fetchMissingMessageMedia() {
        fetchMissingMediaCalls.record(Unit)
        onFetchMissingMessageMedia()
    }

    override suspend fun deleteMessagesForChats(chatIds: List<String>) = deletedChatMessages.record(chatIds)

    override suspend fun loadOlderMessages(chatId: String): EmptyDataResult<DataError> {
        loadOlderCalls.record(chatId)
        return loadOlderResult
    }

    override fun isChatHistoryCompleteFlow(chatId: String): Flow<Boolean> = historyComplete

    override suspend fun loadFullHistory(mayContinue: () -> Boolean) = loadFullHistoryCalls.record(Unit)

    // ─── Writes ───────────────────────────────────────────────────────────────

    /** What [editMessage] answers - false like a failed (e.g. offline) edit. */
    var editSucceeds = true

    override suspend fun editMessage(message: Message, newContent: String): EmptyDataResult<DataError> {
        editCalls.record(EditCall(message, newContent))
        return editSucceeds.toFakeResult()
    }

    override suspend fun deleteLocalMessage(localpk: Long) = deleteLocalCalls.record(localpk)

    override suspend fun deleteMessage(messageId: String): EmptyDataResult<DataError> {
        deleteCalls.record(messageId)
        return DataResult.Success(Unit)
    }

    override suspend fun reactToMessage(messageId: String, content: String): EmptyDataResult<DataError> {
        reactCalls.record(ReactCall(messageId, content))
        return DataResult.Success(Unit)
    }

    override suspend fun votePoll(ownId: String, pollVote: PollVote): EmptyDataResult<DataError> {
        votePollCalls.record(VotePollCall(ownId, pollVote))
        return DataResult.Success(Unit)
    }

    override suspend fun deletePollOption(ownId: String, messageId: String, optionId: String): EmptyDataResult<DataError> {
        deletePollOptionCalls.record(DeletePollOptionCall(ownId, messageId, optionId))
        return DataResult.Success(Unit)
    }

    override suspend fun editPoll(ownId: String, messageId: String, original: PollMessage, edited: NewPoll): EmptyDataResult<DataError> =
        DataResult.Success(Unit)

    // ─── Send / offline queue / sync ──────────────────────────────────────────

    override suspend fun sendMessage(
        ownId: String,
        messageId: String?,
        chatId: String,
        content: MessageContent,
        answerid: String?,
        localpk: Long,
        clientMessageId: String?,
    ): EmptyDataResult<DataError> {
        val call = SendCall(ownId, messageId, chatId, content, answerid, localpk, clientMessageId)
        sendCalls.record(call)
        onSendMessage(call)
        return sendResult
    }

    override suspend fun sendFile(
        ownId: String,
        chatId: String,
        fileName: String,
        text: String,
        answerid: String?,
        viewOnce: Boolean,
        open: () -> RawSource,
    ): EmptyDataResult<DataError> = sendResult

    override suspend fun sendVoiceMessage(
        ownId: String,
        chatId: String,
        recordingPath: String,
        answerid: String?,
        viewOnce: Boolean,
    ): EmptyDataResult<DataError> {
        sendVoiceCalls.record(SendVoiceCall(ownId, chatId, recordingPath, answerid))
        return sendResult
    }

    override suspend fun sendOfflineMessages(ownId: String, waitForFiles: Boolean, onError: suspend (DataError) -> Unit) {
        sendOfflineCalls.record(ownId)
        onSendOfflineMessages(ownId)
        offlineQueueErrors.forEach { onError(it) }
    }

    override suspend fun syncMessages(fetchMedia: Boolean): EmptyDataResult<DataError> {
        syncCalls.record(fetchMedia)
        onSyncMessages(fetchMedia)
        return DataResult.Success(Unit)
    }

    // ─── Push apply / mark read ───────────────────────────────────────────────

    override suspend fun applyPushMessage(decoded: DecodedNotification.Message) = pushMessages.record(decoded)

    override suspend fun setAllChatMessagesRead(chatId: String, timestamp: String): Boolean {
        markReadCalls.record(MarkReadCall(chatId, timestamp))
        return markReadAccepted
    }

    override fun markChatReadInBackground(
        chatId: String,
        guard: MarkReadGuard,
        readNewestMessageId: () -> String?,
    ) {
        markReadInBackgroundCalls.record(MarkReadInBackgroundCall(chatId, guard, readNewestMessageId()))
    }

    /** The messages of one chat, newest first (the order `MessageDao` uses). */
    private fun List<Message>.inChat(chatId: String): List<Message> =
        filter { it.chatId == chatId }.sortedByDescending { it.getSendDateAsLong() }
}
