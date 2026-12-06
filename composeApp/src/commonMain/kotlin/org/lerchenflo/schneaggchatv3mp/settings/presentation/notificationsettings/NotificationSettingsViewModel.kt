@file:OptIn(ExperimentalTime::class)

package org.lerchenflo.schneaggchatv3mp.settings.presentation.notificationsettings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import org.lerchenflo.schneaggchatv3mp.settings.domain.PublicEventPush
import org.lerchenflo.schneaggchatv3mp.app.ApplicationScope
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.app.domain.ErrorChannel
import org.lerchenflo.schneaggchatv3mp.app.domain.Logger
import org.lerchenflo.schneaggchatv3mp.app.domain.reportFirstErrorTo
import org.lerchenflo.schneaggchatv3mp.app.launchOnMain
import org.lerchenflo.schneaggchatv3mp.app.navigation.Navigator
import org.lerchenflo.schneaggchatv3mp.chat.domain.User
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserRepository
import org.lerchenflo.schneaggchatv3mp.settings.presentation.usersettings.WakePermissionDraft
import org.lerchenflo.schneaggchatv3mp.utilities.device.PermissionManager
import org.lerchenflo.schneaggchatv3mp.utilities.device.PermissionState
import kotlin.time.ExperimentalTime
import org.lerchenflo.schneaggchatv3mp.settings.domain.SettingsRepository

class NotificationSettingsViewModel(
    private val errorChannel: ErrorChannel,
    private val userRepository: UserRepository,
    private val navigator: Navigator,
    private val loggingRepository: Logger,
    private val permissionManager: PermissionManager,
    private val applicationScope: ApplicationScope,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    var notificationPermissionState by mutableStateOf(PermissionState.NOT_DETERMINED)
        private set

    var wakeEnabledGlobal by mutableStateOf(false)
        private set

    /** Android 14+: whether a wake may open the alarm screen on a locked phone. */
    var fullScreenIntentPermissionState by mutableStateOf(PermissionState.GRANTED)
        private set

    var friends by mutableStateOf<List<User>>(emptyList())
        private set

    /** Which new public events push: off, only hobby matches, or all. */
    var publicEventPush by mutableStateOf(PublicEventPush.DEFAULT)
        private set

    init {
        viewModelScope.launch {
            settingsRepository.getPublicEventPushFlow().collect { value -> publicEventPush = value }
        }

        checkNotificationPermission()
        checkFullScreenIntentPermission()

        viewModelScope.launch { // Global wake status
            val ownId = SessionCache.requireLoggedIn()?.userId ?: return@launch

            userRepository.getUserByIdFlow(ownId)
                .catch { exception ->
                    loggingRepository.logWarning("Problem getting own user for wake settings: ${exception.message}")
                }
                .collect { value ->
                    wakeEnabledGlobal = value?.wakeupEnabled ?: false
                }
        }

        viewModelScope.launch { // Friends for per-friend wake sharing
            userRepository.getFriendsFlow("")
                .catch { exception ->
                    loggingRepository.logWarning("Problem getting friends for notification settings: ${exception.message}")
                }
                .collect { value ->
                    friends = value
                }
        }
    }

    var showOpenSettingsDialog by mutableStateOf(false)
        private set

    /** Saved locally at once, the server follows (it decides which event pushes go out). */
    fun updatePublicEventPush(value: PublicEventPush) {
        viewModelScope.launch { settingsRepository.setPublicEventPush(value) }
    }

    fun checkNotificationPermission() {
        viewModelScope.launch {
            notificationPermissionState = permissionManager.checkNotificationPermission()
        }
    }

    /** Also called on resume: the permission can only be changed in the system settings. */
    fun checkFullScreenIntentPermission() {
        viewModelScope.launch {
            fullScreenIntentPermissionState = permissionManager.checkFullScreenIntentPermission()
        }
    }

    /** Opens the system settings page; the check on resume picks up the new state. */
    fun requestFullScreenIntentPermission() {
        viewModelScope.launch { permissionManager.requestFullScreenIntentPermission() }
    }

    fun requestNotificationPermission() {
        viewModelScope.launch {
            if (notificationPermissionState == PermissionState.GRANTED) {
                return@launch
            }

            val result = permissionManager.requestNotificationPermission(openSettings = false)
            notificationPermissionState = result
            if (result != PermissionState.GRANTED) {
                showOpenSettingsDialog = true
            }
        }
    }

    fun openAppSettings() {
        showOpenSettingsDialog = false
        viewModelScope.launch {
            permissionManager.requestNotificationPermission(openSettings = true)
        }
    }

    fun dismissOpenSettingsDialog() {
        showOpenSettingsDialog = false
    }

    fun saveWakeSettings(newGlobal: Boolean, friendDrafts: List<WakePermissionDraft>) {
        val wasGlobal = wakeEnabledGlobal
        val currentByFriendId = friends.associate { it.id to it.wakeupEnabled }

        // The server writes outlive the screen; the permission prompt belongs to it and is
        // dropped when the screen is gone
        val writes = applicationScope.launchOnMain {
            val globalResult = if (newGlobal != wasGlobal) userRepository.setWakeGlobal(newGlobal) else null

            val friendResults = friendDrafts.mapNotNull { draft ->
                if (currentByFriendId[draft.friendId] != draft.allowWake) {
                    userRepository.setWakePermission(draft.friendId, draft.allowWake)
                } else {
                    null
                }
            }

            (listOfNotNull(globalResult) + friendResults).reportFirstErrorTo(errorChannel)
        }

        if (newGlobal && !wasGlobal) {
            viewModelScope.launch {
                writes.join()
                requestFullScreenIntentPermissionIfNeeded()
            }
        }
    }

    private suspend fun requestFullScreenIntentPermissionIfNeeded() {
        if (permissionManager.checkFullScreenIntentPermission() != PermissionState.GRANTED) {
            permissionManager.requestFullScreenIntentPermission()
        }
    }
}
