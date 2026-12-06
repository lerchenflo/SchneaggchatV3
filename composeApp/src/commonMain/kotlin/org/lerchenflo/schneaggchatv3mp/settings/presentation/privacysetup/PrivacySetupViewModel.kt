package org.lerchenflo.schneaggchatv3mp.settings.presentation.privacysetup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lerchenflo.schneaggchatv3mp.app.ApplicationScope
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.app.domain.ErrorChannel
import org.lerchenflo.schneaggchatv3mp.app.domain.Logger
import org.lerchenflo.schneaggchatv3mp.app.domain.reportErrorTo
import org.lerchenflo.schneaggchatv3mp.app.domain.reportFirstErrorTo
import org.lerchenflo.schneaggchatv3mp.app.launchOnMain
import org.lerchenflo.schneaggchatv3mp.app.navigation.Navigator
import org.lerchenflo.schneaggchatv3mp.app.navigation.Route
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserRepository
import org.lerchenflo.schneaggchatv3mp.settings.domain.LocationSharingDraft
import org.lerchenflo.schneaggchatv3mp.settings.domain.ProfilePicVisibility
import org.lerchenflo.schneaggchatv3mp.settings.domain.PublicEventPush
import org.lerchenflo.schneaggchatv3mp.settings.domain.SettingsRepository
import org.lerchenflo.schneaggchatv3mp.settings.domain.WakeSettingsDraft
import org.lerchenflo.schneaggchatv3mp.settings.domain.currentPrivacySetupVersion
import org.lerchenflo.schneaggchatv3mp.settings.domain.newPrivacySetupCardsSince
import org.lerchenflo.schneaggchatv3mp.settings.domain.privacySetupCards
import org.lerchenflo.schneaggchatv3mp.settings.domain.saveLocationSharing
import org.lerchenflo.schneaggchatv3mp.settings.domain.saveWakeSettings
import org.lerchenflo.schneaggchatv3mp.utilities.device.AppVersion
import org.lerchenflo.schneaggchatv3mp.utilities.device.PermissionManager
import org.lerchenflo.schneaggchatv3mp.utilities.device.PermissionState
import org.lerchenflo.schneaggchatv3mp.settings.domain.hasActiveEventArea

class PrivacySetupViewModel(
    private val errorChannel: ErrorChannel,
    private val userRepository: UserRepository,
    private val settingsRepository: SettingsRepository,
    private val permissionManager: PermissionManager,
    private val navigator: Navigator,
    private val applicationScope: ApplicationScope,
    private val loggingRepository: Logger,
    appVersion: AppVersion,
) : ViewModel() {

    private val _state = MutableStateFlow(
        PrivacySetupState(
            cards = privacySetupCards(isMobile = appVersion.isMobile()),
            showWake = appVersion.isAndroid(),
        )
    )
    val state = _state.asStateFlow()

    // What the server has (or is being sent) for the drafts that are saved when a card is left;
    // a draft equal to it has nothing to save
    private var savedLocationSharing: LocationSharingDraft? = null
    private var savedWake: WakeSettingsDraft? = null

    init {
        loadNewCards()
        loadSharingDrafts()
        observeLocalSettings()
        checkNotificationPermission()
    }

    fun onAction(action: PrivacySetupAction) {
        when (action) {
            PrivacySetupAction.OnBackClick -> leave()
            PrivacySetupAction.OnFinishClick -> finish()
            is PrivacySetupAction.OnLocationSharingChange -> changeLocationSharing(action.draft)
            PrivacySetupAction.OnLocationCardLeave -> saveLocationSharingIfChanged()
            is PrivacySetupAction.OnMapSightingPushChange ->
                viewModelScope.launch { settingsRepository.setMapSightingPush(action.enabled) }
            PrivacySetupAction.OnNotificationAreasClick ->
                viewModelScope.launch { navigator.navigate(Route.NotificationAreas) }
            is PrivacySetupAction.OnProfilePicVisibilitySelect -> saveProfilePicVisibility(action.visibility)
            PrivacySetupAction.OnNotificationPermissionClick -> requestNotificationPermission()
            PrivacySetupAction.OnOpenAppSettingsClick -> openAppSettings()
            PrivacySetupAction.OnOpenSettingsDialogDismiss -> _state.update { it.copy(showOpenSettingsDialog = false) }
            PrivacySetupAction.OnPermissionsRecheck -> checkNotificationPermission()
            is PrivacySetupAction.OnWakeChange -> changeWake(action.draft)
            PrivacySetupAction.OnNotificationsCardLeave -> saveWakeIfChanged()
            is PrivacySetupAction.OnPublicEventPushSelect ->
                viewModelScope.launch { settingsRepository.setPublicEventPush(action.value) }
            is PrivacySetupAction.OnSaveReceivedImagesChange ->
                viewModelScope.launch { settingsRepository.setSaveReceivedImagesToGallery(action.enabled) }
        }
    }

    /** Fallback for a card that was still open when the screen went away. */
    override fun onCleared() {
        saveLocationSharingIfChanged()
        saveWakeIfChanged()
        super.onCleared()
    }

    private fun loadNewCards() {
        viewModelScope.launch {
            val seenVersion = settingsRepository.getPrivacySetupSeenVersionFlow().first()
            _state.update { it.copy(newCards = newPrivacySetupCardsSince(seenVersion)) }
        }
    }

    /**
     * The location and wake drafts are built once from the first values. Later emissions only
     * refresh the friends list, so a draft the user is editing is never overwritten.
     */
    private fun loadSharingDrafts() {
        viewModelScope.launch {
            val ownId = SessionCache.requireLoggedIn()?.userId ?: return@launch
            combine(userRepository.getUserByIdFlow(ownId), userRepository.getFriendsFlow("")) { ownUser, friends ->
                ownUser to friends
            }
                .catch { exception ->
                    loggingRepository.logWarning("Problem loading the privacy setup: ${exception.message}")
                }
                .collect { (ownUser, friends) ->
                    if (savedLocationSharing == null || savedWake == null) {
                        val locationSharing = LocationSharingDraft.from(ownUser?.locationShared ?: false, friends)
                        val wake = WakeSettingsDraft.from(ownUser?.wakeupEnabled ?: false, friends)
                        savedLocationSharing = locationSharing
                        savedWake = wake
                        _state.update {
                            it.copy(isLoading = false, friends = friends, locationSharing = locationSharing, wake = wake)
                        }
                    } else {
                        _state.update { it.copy(friends = friends) }
                    }
                }
        }
    }

    private fun observeLocalSettings() {
        viewModelScope.launch {
            settingsRepository.getMapSightingPushFlow().collect { value -> _state.update { it.copy(mapSightingPush = value) } }
        }
        viewModelScope.launch {
            settingsRepository.getNotificationAreasFlow().collect { areas ->
                _state.update { it.copy(notificationAreaCount = areas.size, hasActiveEventArea = areas.hasActiveEventArea()) }
            }
        }
        viewModelScope.launch {
            settingsRepository.getProfilePicVisibilityFlow().collect { value -> _state.update { it.copy(profilePicVisibility = value) } }
        }
        viewModelScope.launch {
            settingsRepository.getPublicEventPushFlow().collect { value -> _state.update { it.copy(publicEventPush = value) } }
        }
        viewModelScope.launch {
            settingsRepository.getSaveReceivedImagesToGalleryFlow().collect { value ->
                _state.update { it.copy(saveReceivedImages = value) }
            }
        }
    }

    /** The global switch saves right away, the per-friend switches when the card is left (D11). */
    private fun changeLocationSharing(draft: LocationSharingDraft) {
        _state.update { it.copy(locationSharing = draft) }
        if (draft.globalShare != savedLocationSharing?.globalShare) saveLocationSharing(draft)
    }

    private fun saveLocationSharingIfChanged() {
        val draft = _state.value.locationSharing
        if (savedLocationSharing != null && draft != savedLocationSharing) saveLocationSharing(draft)
    }

    private fun saveLocationSharing(draft: LocationSharingDraft) {
        val wasGlobalShared = savedLocationSharing?.globalShare ?: return
        savedLocationSharing = draft
        val friends = _state.value.friends

        // The server writes outlive the screen; the permission prompt belongs to it
        val writes = applicationScope.launchOnMain {
            userRepository.saveLocationSharing(wasGlobalShared, draft.globalShare, draft.friends, friends)
                .reportFirstErrorTo(errorChannel)
        }
        if (draft.globalShare && !wasGlobalShared) {
            viewModelScope.launch {
                writes.join()
                permissionManager.requestLocationPermission()
            }
        }
    }

    /** Like location sharing: the global switch right away, the per-friend switches on card leave. */
    private fun changeWake(draft: WakeSettingsDraft) {
        _state.update { it.copy(wake = draft) }
        if (draft.global != savedWake?.global) saveWake(draft)
    }

    private fun saveWakeIfChanged() {
        val draft = _state.value.wake
        if (savedWake != null && draft != savedWake) saveWake(draft)
    }

    private fun saveWake(draft: WakeSettingsDraft) {
        val wasGlobal = savedWake?.global ?: return
        savedWake = draft
        val friends = _state.value.friends

        val writes = applicationScope.launchOnMain {
            userRepository.saveWakeSettings(wasGlobal, draft.global, draft.friends, friends).reportFirstErrorTo(errorChannel)
        }
        if (draft.global && !wasGlobal) {
            viewModelScope.launch {
                writes.join()
                if (permissionManager.checkFullScreenIntentPermission() != PermissionState.GRANTED) {
                    permissionManager.requestFullScreenIntentPermission()
                }
            }
        }
    }

    /** Saved on the server; on failure the error popup shows and the old value stays. */
    private fun saveProfilePicVisibility(visibility: ProfilePicVisibility) {
        if (visibility == _state.value.profilePicVisibility) return
        applicationScope.launchOnMain {
            settingsRepository.setProfilePicVisibility(visibility).reportErrorTo(errorChannel)
        }
    }

    private fun checkNotificationPermission() {
        viewModelScope.launch {
            val permission = permissionManager.checkNotificationPermission()
            _state.update { it.copy(notificationPermission = permission) }
        }
    }

    private fun requestNotificationPermission() {
        if (_state.value.notificationPermission == PermissionState.GRANTED) return
        viewModelScope.launch {
            val result = permissionManager.requestNotificationPermission(openSettings = false)
            _state.update {
                it.copy(notificationPermission = result, showOpenSettingsDialog = result != PermissionState.GRANTED)
            }
        }
    }

    private fun openAppSettings() {
        _state.update { it.copy(showOpenSettingsDialog = false) }
        viewModelScope.launch { permissionManager.requestNotificationPermission(openSettings = true) }
    }

    /** Only finishing hides the settings card (D4); leaving halfway keeps it. */
    private fun finish() {
        viewModelScope.launch {
            settingsRepository.setPrivacySetupSeenVersion(currentPrivacySetupVersion)
            leave()
        }
    }

    /** Saves the drafts of the open card before leaving. */
    private fun leave() {
        saveLocationSharingIfChanged()
        saveWakeIfChanged()
        viewModelScope.launch { navigator.navigateBack() }
    }
}
