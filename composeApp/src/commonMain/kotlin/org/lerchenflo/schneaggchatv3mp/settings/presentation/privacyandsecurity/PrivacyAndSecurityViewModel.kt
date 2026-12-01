@file:OptIn(ExperimentalTime::class)

package org.lerchenflo.schneaggchatv3mp.settings.presentation.privacyandsecurity

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.lerchenflo.schneaggchatv3mp.app.ApplicationScope
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.app.domain.DataSyncCoordinator
import org.lerchenflo.schneaggchatv3mp.app.domain.ErrorChannel
import org.lerchenflo.schneaggchatv3mp.app.domain.Logger
import org.lerchenflo.schneaggchatv3mp.app.domain.SessionTerminator
import org.lerchenflo.schneaggchatv3mp.app.domain.isSuccess
import org.lerchenflo.schneaggchatv3mp.app.domain.onSuccess
import org.lerchenflo.schneaggchatv3mp.app.domain.reportErrorTo
import org.lerchenflo.schneaggchatv3mp.app.domain.reportFirstErrorTo
import org.lerchenflo.schneaggchatv3mp.app.launchOnMain
import org.lerchenflo.schneaggchatv3mp.app.navigation.Navigator
import org.lerchenflo.schneaggchatv3mp.app.navigation.Route
import org.lerchenflo.schneaggchatv3mp.chat.domain.User
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserRepository
import org.lerchenflo.schneaggchatv3mp.login.domain.AuthRepository
import org.lerchenflo.schneaggchatv3mp.settings.domain.ProfilePicVisibility
import org.lerchenflo.schneaggchatv3mp.settings.domain.SettingsRepository
import org.lerchenflo.schneaggchatv3mp.settings.presentation.schneaggmapsettings.FriendShareDraft
import org.lerchenflo.schneaggchatv3mp.utilities.device.PermissionManager
import org.lerchenflo.schneaggchatv3mp.utilities.ui.SnackbarManager
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.password_changed_successfully
import schneaggchatv3mp.composeapp.generated.resources.verification_email_sent
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

class PrivacyAndSecurityViewModel(
    private val errorChannel: ErrorChannel,
    private val dataSyncCoordinator: DataSyncCoordinator,
    private val userRepository: UserRepository,
    private val authRepository: AuthRepository,
    private val sessionTerminator: SessionTerminator,
    private val settingsRepository: SettingsRepository,
    private val navigator: Navigator,
    private val loggingRepository: Logger,
    private val permissionManager: PermissionManager,
    private val applicationScope: ApplicationScope,
) : ViewModel() {

    var lastEmailVerificationTime: Instant = Instant.DISTANT_PAST

    var shareLocationGlobal by mutableStateOf(false)
        private set

    var friends by mutableStateOf<List<User>>(emptyList())
        private set

    var isChangingPassword by mutableStateOf(false)
        private set

    var profilePicVisibility by mutableStateOf(ProfilePicVisibility.DEFAULT)
        private set

    var hobbyVisibility by mutableStateOf(ProfilePicVisibility.HOBBIES_DEFAULT)
        private set

    init {
        viewModelScope.launch { // Global location sharing status
            val ownId = SessionCache.requireLoggedIn()?.userId ?: return@launch

            userRepository.getUserByIdFlow(ownId)
                .catch { exception ->
                    loggingRepository.logWarning("Problem getting own user for location sharing: ${exception.message}")
                }
                .collect { value ->
                    shareLocationGlobal = value?.locationShared ?: false
                }
        }

        viewModelScope.launch {
            settingsRepository.getHobbyVisibilityFlow().collect { value -> hobbyVisibility = value }
        }
        viewModelScope.launch {
            settingsRepository.getProfilePicVisibilityFlow().collect { value ->
                profilePicVisibility = value
            }
        }

        viewModelScope.launch { // Friends for per-friend location sharing
            userRepository.getFriendsFlow("")
                .catch { exception ->
                    loggingRepository.logWarning("Problem getting friends for privacy settings: ${exception.message}")
                }
                .collect { value ->
                    friends = value
                }
        }
    }

    fun changePassword(oldPassword: String, newPassword: String, onFinished: (Boolean) -> Unit) {
        applicationScope.launchOnMain {
            // Guard set synchronously, before any suspend call, so a second
            // near-simultaneous tap can't slip through while this coroutine is
            // still suspended inside changePassword() below.
            if (isChangingPassword) return@launchOnMain
            isChangingPassword = true

            try {
                val success = authRepository.changePassword(oldPassword, newPassword).reportErrorTo(errorChannel).isSuccess
                if (success) {
                    SnackbarManager.showMessage(getString(Res.string.password_changed_successfully))
                }
                onFinished(success)
            } finally {
                isChangingPassword = false
            }
        }
    }

    /** Saves on the server first; on failure the error popup shows and the old value stays. */
    fun saveProfilePicVisibility(visibility: ProfilePicVisibility) {
        if (visibility == profilePicVisibility) return
        applicationScope.launchOnMain {
            settingsRepository.setProfilePicVisibility(visibility).reportErrorTo(errorChannel)
        }
    }

    /** Saves on the server first; on failure the error popup shows and the old value stays. */
    fun saveHobbyVisibility(visibility: ProfilePicVisibility) {
        if (visibility == hobbyVisibility) return
        applicationScope.launchOnMain {
            settingsRepository.setHobbyVisibility(visibility).reportErrorTo(errorChannel)
        }
    }

    fun sendEmailVerify() {
        if (lastEmailVerificationTime.plus(2.minutes) > Clock.System.now()) {
            return
        }

        lastEmailVerificationTime = Clock.System.now()
        applicationScope.launchOnMain {
            authRepository.sendEmailVerify().reportErrorTo(errorChannel).onSuccess {
                SnackbarManager.showMessage(getString(Res.string.verification_email_sent))
            }
        }
    }

    fun changeEmail(newEmail: String) {
        val userId = SessionCache.requireLoggedIn()?.userId ?: return

        applicationScope.launchOnMain {
            userRepository.changeUserDetails(newEmail = newEmail, userId = userId).reportErrorTo(errorChannel)
            dataSyncCoordinator.dataSync(reason = "emailChanged")
        }
    }

    fun saveLocationSharing(newGlobalShare: Boolean, friendDrafts: List<FriendShareDraft>) {
        val wasGlobalShared = shareLocationGlobal

        // The server writes outlive the screen; the permission prompt belongs to it and is
        // dropped when the screen is gone
        val writes = applicationScope.launchOnMain {
            when {
                newGlobalShare && !wasGlobalShared -> {
                    friendDrafts.map { draft ->
                        userRepository.setLocationSharing(draft.friendId, share = true, draft.shareSpeedHeading, draft.snailTrail)
                    }.reportFirstErrorTo(errorChannel)
                }
                !newGlobalShare && wasGlobalShared -> {
                    userRepository.disableLocationSharingForAllFriends().reportErrorTo(errorChannel)
                }
                else -> {
                    friendDrafts.mapNotNull { draft ->
                        val friend = friends.find { it.id == draft.friendId } ?: return@mapNotNull null
                        val changed = friend.locationShared != draft.share ||
                                friend.shareSpeedHeading != draft.shareSpeedHeading ||
                                friend.snailTrail != draft.snailTrail
                        if (changed) {
                            userRepository.setLocationSharing(draft.friendId, draft.share, draft.shareSpeedHeading, draft.snailTrail)
                        } else {
                            null
                        }
                    }.reportFirstErrorTo(errorChannel)
                }
            }
        }

        if (newGlobalShare) {
            viewModelScope.launch {
                writes.join()
                permissionManager.requestLocationPermission()
            }
        }
    }

    suspend fun getServerUrl(): String {
        return settingsRepository.getServerUrl()
    }

    fun logout() {
        applicationScope.launchOnMain {
            sessionTerminator.logout()
            navigator.navigate(Route.Login, navigationOptions = Navigator.NavigationOptions(exitAllPreviousScreens = true))
        }
    }

    private var isLoggingOutAllDevices = false

    fun logoutAllDevices() {
        if (isLoggingOutAllDevices) return
        isLoggingOutAllDevices = true
        applicationScope.launchOnMain {
            try {
                sessionTerminator.logoutAllDevices().reportErrorTo(errorChannel).onSuccess {
                    navigator.navigate(Route.Login, navigationOptions = Navigator.NavigationOptions(exitAllPreviousScreens = true))
                }
            } finally {
                isLoggingOutAllDevices = false
            }
        }
    }
}
