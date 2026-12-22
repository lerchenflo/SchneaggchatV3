package org.lerchenflo.schneaggchatv3mp.games.presentation.recap

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lerchenflo.schneaggchatv3mp.app.domain.onError
import org.lerchenflo.schneaggchatv3mp.app.domain.onSuccess
import org.lerchenflo.schneaggchatv3mp.app.errorCodeToUiText
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatRepository
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.RecapAvailability
import org.lerchenflo.schneaggchatv3mp.games.domain.RecapPartner
import org.lerchenflo.schneaggchatv3mp.games.domain.RecapRepository
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagRepository
import org.lerchenflo.schneaggchatv3mp.utilities.ui.UiText

data class RecapState(
    val isLoading: Boolean = true,
    val error: UiText? = null,
    val recap: RecapUi? = null,
)

sealed interface RecapAction {
    data object OnRetryClick : RecapAction
}

class RecapViewModel(
    private val recapRepository: RecapRepository,
    private val userRepository: UserRepository,
    private val chatRepository: ChatRepository,
    private val tagRepository: TagRepository,
): ViewModel() {

    private val _state = MutableStateFlow(RecapState())
    val state = _state.asStateFlow()

    init {
        loadRecap()
    }

    fun onAction(action: RecapAction) {
        when (action) {
            RecapAction.OnRetryClick -> loadRecap()
        }
    }

    private fun loadRecap() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            recapRepository.getRecap(year = RecapAvailability.recapYear())
                .onSuccess { recap ->
                    val recapUi = recap.toRecapUi(
                        profilePicturePaths = profilePicturePathsOf(recap.topPartners),
                        tagCatalog = tagRepository.getAllTagsFlow().first(),
                    )
                    _state.update { it.copy(isLoading = false, recap = recapUi) }
                }
                .onError { error ->
                    val uiText = error.message?.takeIf { it.isNotBlank() }?.let { UiText.DynamicString(it) }
                        ?: errorCodeToUiText(error.errorCode)
                    _state.update {
                        it.copy(isLoading = false, error = uiText)
                    }
                }
        }
    }

    /** Local picture files by partner id; partners that are not on this device are left out. */
    private suspend fun profilePicturePathsOf(partners: List<RecapPartner>): Map<String, String> =
        partners.mapNotNull { partner ->
            val path = if (partner.group) {
                chatRepository.getChatById(partner.id)?.profilePictureUrl
            } else {
                userRepository.getUserById(partner.id)?.profilePictureUrl
            }
            path?.let { partner.id to it }
        }.toMap()
}
