package org.lerchenflo.schneaggchatv3mp.settings.presentation.privacysetup

import org.lerchenflo.schneaggchatv3mp.chat.domain.User
import org.lerchenflo.schneaggchatv3mp.settings.domain.LocationSharingDraft
import org.lerchenflo.schneaggchatv3mp.settings.domain.PrivacySetupCard
import org.lerchenflo.schneaggchatv3mp.settings.domain.ProfilePicVisibility
import org.lerchenflo.schneaggchatv3mp.settings.domain.PublicEventPush
import org.lerchenflo.schneaggchatv3mp.settings.domain.WakeSettingsDraft
import org.lerchenflo.schneaggchatv3mp.utilities.device.PermissionState

/**
 * The privacy setup (`plans/PRIVACY_SETUP_PLAN.md`): one card per setting, every change saved at
 * once (D3), except the per-friend switches of location sharing and wake, which are saved when the
 * user leaves their card (D11).
 */
data class PrivacySetupState(
    val cards: List<PrivacySetupCard> = emptyList(),
    /** Cards added since the user last finished the setup, marked "New". */
    val newCards: Set<PrivacySetupCard> = emptySet(),
    val isLoading: Boolean = true,
    val friends: List<User> = emptyList(),
    val locationSharing: LocationSharingDraft = LocationSharingDraft(globalShare = false, advanced = false, friends = emptyList()),
    val mapSightingPush: Boolean = false,
    val notificationAreaCount: Int = 0,
    /** False: "All nearby" gets only hobby matches, so the choice shows a hint to draw an area. */
    val hasActiveEventArea: Boolean = true,
    val profilePicVisibility: ProfilePicVisibility = ProfilePicVisibility.DEFAULT,
    val notificationPermission: PermissionState = PermissionState.NOT_DETERMINED,
    /** The notification permission was declined for good: offer the system settings. */
    val showOpenSettingsDialog: Boolean = false,
    /** Wake exists on Android only. */
    val showWake: Boolean = false,
    val wake: WakeSettingsDraft = WakeSettingsDraft(global = false, friends = emptyList()),
    val publicEventPush: PublicEventPush = PublicEventPush.DEFAULT,
    val saveReceivedImages: Boolean = true,
)

sealed interface PrivacySetupAction {
    data object OnBackClick : PrivacySetupAction
    data object OnFinishClick : PrivacySetupAction
    data class OnLocationSharingChange(val draft: LocationSharingDraft) : PrivacySetupAction
    data object OnLocationCardLeave : PrivacySetupAction
    data class OnMapSightingPushChange(val enabled: Boolean) : PrivacySetupAction
    data object OnNotificationAreasClick : PrivacySetupAction
    data class OnProfilePicVisibilitySelect(val visibility: ProfilePicVisibility) : PrivacySetupAction
    data object OnNotificationPermissionClick : PrivacySetupAction
    data object OnOpenAppSettingsClick : PrivacySetupAction
    data object OnOpenSettingsDialogDismiss : PrivacySetupAction
    /** On resume: permissions can only change in the system settings. */
    data object OnPermissionsRecheck : PrivacySetupAction
    data class OnWakeChange(val draft: WakeSettingsDraft) : PrivacySetupAction
    data object OnNotificationsCardLeave : PrivacySetupAction
    data class OnPublicEventPushSelect(val value: PublicEventPush) : PrivacySetupAction
    data class OnSaveReceivedImagesChange(val enabled: Boolean) : PrivacySetupAction
}
