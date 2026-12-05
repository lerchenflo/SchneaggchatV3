package org.lerchenflo.schneaggchatv3mp.chat.presentation.chatdetails.birthdays

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.app.navigation.Navigator
import org.lerchenflo.schneaggchatv3mp.app.navigation.directChatRoute
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatRepository
import org.lerchenflo.schneaggchatv3mp.app.navigation.Route
import org.lerchenflo.schneaggchatv3mp.chat.domain.User
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserRepository
import org.lerchenflo.schneaggchatv3mp.utilities.format.ageOnNextBirthday
import org.lerchenflo.schneaggchatv3mp.utilities.format.daysUntilNextBirthday
import org.lerchenflo.schneaggchatv3mp.utilities.format.isBirthdayToday
import org.lerchenflo.schneaggchatv3mp.utilities.format.nextBirthdayMonth

class BirthdaysViewModel(
    private val userRepository: UserRepository,
    private val chatRepository: ChatRepository,
    private val navigator: Navigator,
) : ViewModel() {

    private val _state = MutableStateFlow(BirthdaysState())
    val state = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val ownId = SessionCache.requireLoggedIn()?.userId
            val ownUserFlow = if (ownId != null) userRepository.getUserByIdFlow(ownId) else flowOf(null)
            val friendsFlow = userRepository.getFriendsFlow("")

            ownUserFlow.combine(friendsFlow) { ownUser, friends ->
                buildList {
                    ownUser?.let { add(it to true) }
                    friends.forEach { add(it to false) }
                }
            }.collectLatest { usersWithOwnFlag ->
                val entries = usersWithOwnFlag
                    .mapNotNull { (user, isOwn) -> user.toBirthdayEntry(isOwn) }
                    .sortedWith(compareBy({ it.daysUntil }, { it.user.displayName }))

                _state.update { it.copy(entries = entries, isLoading = false) }
            }
        }
    }

    private fun User.toBirthdayEntry(isOwn: Boolean): BirthdayEntry? {
        val daysUntil = daysUntilNextBirthday(birthDate) ?: return null
        val month = nextBirthdayMonth(birthDate) ?: return null
        return BirthdayEntry(
            user = this,
            daysUntil = daysUntil,
            nextBirthdayMonth = month,
            turningAge = ageOnNextBirthday(birthDate),
            isToday = isBirthdayToday(birthDate),
            isOwn = isOwn,
        )
    }

    fun onAction(action: BirthdaysAction) {
        when (action) {
            is BirthdaysAction.OnEntryClick -> onEntryClick(action.entry)
            BirthdaysAction.OnBackClick -> onBackClick()
        }
    }

    private fun onEntryClick(entry: BirthdayEntry) {
        if (entry.isOwn) return
        viewModelScope.launch {
            navigator.navigate(chatRepository.directChatRoute(entry.user.id, entry.user.displayName))
        }
    }

    private fun onBackClick() {
        viewModelScope.launch {
            navigator.navigateBack()
        }
    }
}
