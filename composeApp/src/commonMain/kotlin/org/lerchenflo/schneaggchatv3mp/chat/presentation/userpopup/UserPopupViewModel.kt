package org.lerchenflo.schneaggchatv3mp.chat.presentation.userpopup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.lerchenflo.schneaggchatv3mp.app.ApplicationScope
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.app.domain.ErrorChannel
import org.lerchenflo.schneaggchatv3mp.app.domain.getOrNull
import org.lerchenflo.schneaggchatv3mp.app.domain.onSuccess
import org.lerchenflo.schneaggchatv3mp.app.domain.reportErrorTo
import org.lerchenflo.schneaggchatv3mp.app.launchOnMain
import org.lerchenflo.schneaggchatv3mp.app.navigation.Navigator
import org.lerchenflo.schneaggchatv3mp.app.navigation.Route
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatRepository
import org.lerchenflo.schneaggchatv3mp.chat.domain.FriendRequestState
import org.lerchenflo.schneaggchatv3mp.chat.domain.FriendshipStatus
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentityName
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentityRepository
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserRepository
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagRepository
import org.lerchenflo.schneaggchatv3mp.tags.domain.UserTag
import org.lerchenflo.schneaggchatv3mp.tags.domain.profileTagsFlow
import org.lerchenflo.schneaggchatv3mp.utilities.device.ShareUtils
import org.lerchenflo.schneaggchatv3mp.utilities.ui.SnackbarManager
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.friend_request_sent

/**
 * The popup for one user ([Route.UserPopup]), like WhatsApp's: a friend gets Message, Call (with
 * a shared phone number) and Info; anyone else sends or accepts a friend request; the own user
 * only sees picture and name. A blocked user closes it again. Opened from anywhere by navigating to the route.
 */
class UserPopupViewModel(
    private val route: Route.UserPopup,
    private val userRepository: UserRepository,
    private val chatRepository: ChatRepository,
    private val userIdentityRepository: UserIdentityRepository,
    private val tagRepository: TagRepository,
    private val navigator: Navigator,
    private val errorChannel: ErrorChannel,
    private val applicationScope: ApplicationScope,
    private val shareUtils: ShareUtils,
) : ViewModel() {

    private val _state = MutableStateFlow(
        UserPopupState(
            // The caller's name (e.g. from the search) shows until the one path knows the user
            name = route.name?.let { UserIdentityName.Known(it) } ?: UserIdentityName.Unknown,
            commonFriendCount = route.commonFriendCount,
        )
    )
    val state = _state.asStateFlow()

    init {
        viewModelScope.launch { load() }
        // Name and picture through the one path; a user this device does not know is looked up
        viewModelScope.launch {
            userIdentityRepository.observeUser(route.userId).collect { identity ->
                _state.update {
                    it.copy(
                        name = identity.name.takeIf { name -> name != UserIdentityName.Unknown } ?: it.name,
                        profilePictureFilePath = identity.profilePictureUrl,
                    )
                }
            }
        }
    }

    fun onAction(action: UserPopupAction) {
        when (action) {
            UserPopupAction.OnSendRequestClick -> sendRequest()
            UserPopupAction.OnMessageClick -> openDirectChatInsteadOfPopup { chatId -> Route.Chat(chatId = chatId) }
            UserPopupAction.OnInfoClick -> openDirectChatInsteadOfPopup { chatId -> Route.ChatDetails(chatId = chatId) }
            UserPopupAction.OnCallClick -> state.value.phoneNumber?.let { shareUtils.openPhoneDialer(it) }
            UserPopupAction.OnDismissClick -> viewModelScope.launch { navigator.navigateBack() }
            UserPopupAction.OnShowAllTagsClick -> _state.update { it.copy(showAllTags = true) }
            is UserPopupAction.OnPartnerClick -> viewModelScope.launch {
                navigator.navigate(Route.UserPopup(userId = action.partner.userId, name = action.partner.name))
            }
        }
    }

    private suspend fun load() {
        val ownId = SessionCache.requireLoggedIn()?.userId
        if (ownId == null) {
            navigator.navigateBack()
            return
        }
        if (route.userId == ownId) {
            _state.update { it.copy(isOwnUser = true) }
            return
        }

        val user = userRepository.getUserById(route.userId)
        val requestState = FriendRequestState.of(user, ownId)
        when {
            requestState != null -> _state.update { it.copy(requestState = requestState) }

            user?.friendshipStatus == FriendshipStatus.ACCEPTED -> _state.update {
                it.copy(
                    isFriend = true,
                    status = user.status?.takeIf { status -> status.isNotBlank() },
                    phoneNumber = user.phoneNumber?.takeIf { number -> number.isNotBlank() },
                )
            }

            // Blocked: nothing to offer
            else -> {
                navigator.navigateBack()
                return
            }
        }
        observeTags(ownId = ownId, storedLocally = user != null)
    }

    /**
     * The user's tags, shared ones marked against the own user's. A user this device stores
     * comes with the user sync; anyone else is fetched once. A failed fetch only leaves the
     * tags out: they are an extra here, not worth an error popup.
     */
    private fun observeTags(ownId: String, storedLocally: Boolean) {
        val userTags: Flow<List<UserTag>> = if (storedLocally) {
            userRepository.getUserByIdFlow(route.userId).map { it?.tags.orEmpty() }
        } else {
            flow { emit(tagRepository.fetchUserTags(route.userId).getOrNull().orEmpty()) }
        }
        profileTagsFlow(
            ownerId = route.userId,
            userTags = userTags,
            viewer = userRepository.getUserByIdFlow(ownId),
            catalog = tagRepository.getAllTagsFlow(),
            userById = userRepository::getUserByIdFlow,
        )
            .onEach { tags -> _state.update { it.copy(tags = tags) } }
            .launchIn(viewModelScope)
    }

    /**
     * Replaces the popup with a screen of the DIRECT chat with this user, so back goes to where
     * the popup was opened. Nothing happens while the friend's chat is not synced yet.
     */
    private fun openDirectChatInsteadOfPopup(destination: (chatId: String) -> Route) {
        viewModelScope.launch {
            val chatId = chatRepository.getDirectChatIdForUser(route.userId) ?: return@launch
            navigator.navigate(
                destination(chatId),
                Navigator.NavigationOptions(removeAllScreensByClass = listOf(Route.UserPopup::class))
            )
        }
    }

    private fun sendRequest() {
        // In the app scope: the request must go out even though the popup closes right away
        applicationScope.launchOnMain {
            userRepository.sendFriendRequest(route.userId).reportErrorTo(errorChannel).onSuccess {
                SnackbarManager.showMessage(getString(Res.string.friend_request_sent))
            }
        }
        viewModelScope.launch { navigator.navigateBack() }
    }
}
