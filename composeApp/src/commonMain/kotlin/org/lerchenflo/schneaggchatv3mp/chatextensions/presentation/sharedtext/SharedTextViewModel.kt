package org.lerchenflo.schneaggchatv3mp.chatextensions.presentation.sharedtext

import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.text.TextRange
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.jetbrains.compose.resources.getString
import org.lerchenflo.schneaggchatv3mp.app.ApplicationScope
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.domain.DataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.ErrorChannel
import org.lerchenflo.schneaggchatv3mp.app.domain.reportLastingErrorTo
import org.lerchenflo.schneaggchatv3mp.app.launchOnMain
import org.lerchenflo.schneaggchatv3mp.app.navigation.Navigator
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatRepository
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentityRepository
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.ChatExtension
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.ChatExtensionRepository
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.ExtensionItemData.SharedText
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.sharedtext.AuthoredText
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.sharedtext.mergeTextEdits
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.sharedtext.textChange
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.userIdentityNameText
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.you_with_brackets

/** Wait after the last keystroke before the text is saved. */
private const val SAVE_DELAY_MS = 1_000L

/**
 * Backs the shared text editor: the group writes one document together, each part highlighted in
 * its writer's name color. Edits are saved shortly after the last keystroke; the server keeps the
 * whole text (last save wins) and works out who wrote what. Changes of others that arrive while
 * the user types are merged into the editor ([mergeTextEdits]), so the own unsaved edits stay.
 *
 * The editor's text lives only in [SharedTextState.editor]. [takeTypedText] reads it right before
 * anything is merged or saved (all on the main thread, like typing), so no keystroke falls between.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SharedTextViewModel(
    private val errorChannel: ErrorChannel,
    private val chatExtensionRepository: ChatExtensionRepository,
    private val chatRepository: ChatRepository,
    private val userIdentityRepository: UserIdentityRepository,
    private val applicationScope: ApplicationScope,
    private val navigator: Navigator,

    private val extensionId: String,
) : ViewModel() {

    private val _state = MutableStateFlow(SharedTextState())
    val state = _state.asStateFlow()

    private val ownId = SessionCache.requireLoggedIn()?.userId.orEmpty()

    private val editor get() = _state.value.editor

    /** The server version the own edits are based on. */
    private var base = AuthoredText.EMPTY

    /** `updatedAt` of the extension [base] comes from; anything older is outdated. */
    private var baseUpdatedAt = 0L

    /** What the editor shows, with its writers: [base] plus the own unsaved edits. */
    private var local = AuthoredText.EMPTY

    /** The text of the last save. Coming back from the server it is no change of someone else. */
    private var lastSent: AuthoredText? = null

    /**
     * While a save is on its way nothing is merged: a version arriving now can be from before or after
     * that save, and merging it on the wrong base removes or doubles what was just typed.
     */
    private var isSaving = false

    /** The item holding the text, null until the first save created it. */
    private var itemId: String? = null

    private var pendingSave: Job? = null
    private val saveMutex = Mutex()

    /** Everyone who wrote a part of [local], for the author list. */
    private val writerIds = MutableStateFlow<Set<String>>(emptySet())

    init {
        observeExtension()
        observeEditor()
        observeAuthors()
    }

    fun onAction(action: SharedTextAction) {
        when (action) {
            SharedTextAction.OnBackClick -> viewModelScope.launch {
                navigator.navigateBack()
            }

            SharedTextAction.OnToggleAuthorColors ->
                _state.update { it.copy(showAuthorColors = !it.showAuthorColors) }
        }
    }

    override fun onCleared() {
        // Leaving the screen must not drop the last keystrokes still waiting for the save delay
        takeTypedText()
        if (local.text != base.text) save()
    }

    // ─── Editing ──────────────────────────────────────────────────────────────

    private fun observeEditor() {
        viewModelScope.launch {
            snapshotFlow { editor.text.toString() }.collect {
                if (takeTypedText()) scheduleSave()
            }
        }
    }

    /** Brings [local] up to what the editor shows. Returns false when nothing was typed since. */
    private fun takeTypedText(): Boolean {
        val typed = editor.text.toString()
        if (typed == local.text) return false

        showWriters(local.edit(typed, ownId))
        return true
    }

    private fun showWriters(newLocal: AuthoredText) {
        local = newLocal
        writerIds.value = newLocal.writerIds
        _state.update { it.copy(writerRuns = newLocal.runs) }
    }

    private fun scheduleSave() {
        pendingSave?.cancel()
        pendingSave = viewModelScope.launch {
            delay(SAVE_DELAY_MS)
            save()
        }
    }

    /** Sends the editor text. Runs in the app scope, so a save also finishes after the screen is left. */
    private fun save(): Job = applicationScope.launchOnMain {
        saveMutex.withLock {
            takeTypedText()
            if (local.text != base.text) sendLocalText()
        }
    }

    /** Sends [local] to the server; only called under [saveMutex], so saves never overlap. */
    private suspend fun sendLocalText() {
        val sent = local
        lastSent = sent
        isSaving = true
        val stored = try {
            when (val result = chatExtensionRepository.upsertItem(extensionId, itemId, SharedText(sent.text))) {
                is DataResult.Success -> base = sent
                // Someone else created the text item at the same time: load theirs, the merge saves again
                is DataResult.Error if result.error is DataError.Conflict -> chatExtensionRepository.syncChatExtensions()
                is DataResult.Error -> result.reportLastingErrorTo(errorChannel)
            }
            // The answer of this save (with the new itemId), or what arrived while it was on its way
            chatExtensionRepository.getExtensionFlow(extensionId).first()
        } finally {
            isSaving = false
        }
        stored?.let(::applyServerVersion)
    }

    // ─── Server state ─────────────────────────────────────────────────────────

    private fun observeExtension() {
        viewModelScope.launch {
            chatExtensionRepository.getExtensionFlow(extensionId).collect { extension ->
                if (extension == null) {
                    _state.update { it.copy(isLoading = false, extensionMissing = true) }
                } else {
                    _state.update { it.copy(title = extension.title, isLoading = false, extensionMissing = false) }
                    applyServerVersion(extension)
                }
            }
        }
    }

    /** Takes over the server's text, keeping the own unsaved edits on top of it. */
    private fun applyServerVersion(extension: ChatExtension) {
        if (isSaving || extension.updatedAt < baseUpdatedAt) return
        baseUpdatedAt = extension.updatedAt

        val item = extension.items.firstOrNull { it.data is SharedText }
        val sharedText = item?.data as? SharedText
        val remote = sharedText?.let { AuthoredText.fromServer(it.text, it.writers) } ?: AuthoredText.EMPTY
        if (item != null) itemId = item.id
        if (remote == base) return

        takeTypedText()
        // The last save can have reached the server although its answer got lost
        val mergeBase = lastSent?.takeIf { it.text == remote.text } ?: base
        val merged = mergeTextEdits(base = mergeBase, local = local, remote = remote)
        base = remote
        showText(merged)
        if (merged.text != remote.text) scheduleSave()
    }

    /** Puts [newLocal] into the editor; only the changed part is replaced and the cursor stays at its place in the text. */
    private fun showText(newLocal: AuthoredText) {
        val change = textChange(local.text, newLocal.text)
        showWriters(newLocal)
        if (change == null) return

        editor.edit {
            val cursor = selection
            replace(change.start, change.oldEnd, newLocal.text.substring(change.start, change.newEnd))
            selection = TextRange(change.mapOffset(cursor.start), change.mapOffset(cursor.end))
        }
    }

    // ─── Authors ──────────────────────────────────────────────────────────────

    private fun observeAuthors() {
        viewModelScope.launch {
            val nameText = userIdentityNameText()
            val ownSuffix = getString(Res.string.you_with_brackets)

            combine(
                memberColorsFlow(),
                writerIds.flatMapLatest { ids ->
                    userIdentityRepository.observeUsers(ids).map { users -> ids to users }
                },
            ) { colors, (ids, users) ->
                ids.map { userId ->
                    val isMe = userId == ownId
                    val name = nameText(users[userId]?.name)
                    SharedTextAuthorUi(
                        userId = userId,
                        name = if (isMe) name + ownSuffix else name,
                        color = colors[userId] ?: 0,
                        isMe = isMe,
                    )
                }.sortedWith(compareByDescending<SharedTextAuthorUi> { it.isMe }.thenBy { it.name.lowercase() })
            }.collect { authors ->
                _state.update { it.copy(authors = authors) }
            }
        }
    }

    /** Name color per userId of the group owning the extension; former members have none. */
    private fun memberColorsFlow(): Flow<Map<String, Int>> =
        chatExtensionRepository.getExtensionFlow(extensionId)
            .map { it?.chatId }
            .distinctUntilChanged()
            .flatMapLatest { groupId ->
                if (groupId == null) {
                    flowOf(emptyMap())
                } else {
                    chatRepository.getChatByIdFlow(groupId).map { group ->
                        group?.members.orEmpty().associate { it.userId to it.color }
                    }
                }
            }
}
