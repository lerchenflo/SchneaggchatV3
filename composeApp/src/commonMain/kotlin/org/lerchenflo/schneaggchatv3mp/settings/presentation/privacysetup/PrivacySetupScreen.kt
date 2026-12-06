package org.lerchenflo.schneaggchatv3mp.settings.presentation.privacysetup

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EditLocationAlt
import androidx.compose.material.icons.filled.Interests
import androidx.compose.material.icons.filled.LocalPolice
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.settings.domain.PrivacySetupCard
import org.lerchenflo.schneaggchatv3mp.settings.domain.privacySetupCards
import org.lerchenflo.schneaggchatv3mp.settings.presentation.notificationsettings.NotificationPermissionDeniedDialog
import org.lerchenflo.schneaggchatv3mp.settings.presentation.notificationsettings.NotificationPermissionRow
import org.lerchenflo.schneaggchatv3mp.settings.presentation.notificationsettings.PublicEventPushChoice
import org.lerchenflo.schneaggchatv3mp.settings.presentation.schneaggmapsettings.LocationSharingContent
import org.lerchenflo.schneaggchatv3mp.settings.presentation.uiElements.SettingsSwitch
import org.lerchenflo.schneaggchatv3mp.settings.presentation.usersettings.WakeSettingsContent
import org.lerchenflo.schneaggchatv3mp.sharedUi.CardContainerScope
import org.lerchenflo.schneaggchatv3mp.sharedUi.SwipeableCardView
import org.lerchenflo.schneaggchatv3mp.sharedUi.popups.VisibilityOptions
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.map_sighting_push
import schneaggchatv3mp.composeapp.generated.resources.map_sighting_push_info
import schneaggchatv3mp.composeapp.generated.resources.notification_areas_intro
import schneaggchatv3mp.composeapp.generated.resources.notification_areas_privacy
import schneaggchatv3mp.composeapp.generated.resources.privacy_setup_areas_button
import schneaggchatv3mp.composeapp.generated.resources.privacy_setup_areas_count
import schneaggchatv3mp.composeapp.generated.resources.privacy_setup_areas_none
import schneaggchatv3mp.composeapp.generated.resources.privacy_setup_areas_title
import schneaggchatv3mp.composeapp.generated.resources.privacy_setup_finish_description
import schneaggchatv3mp.composeapp.generated.resources.privacy_setup_finish_title
import schneaggchatv3mp.composeapp.generated.resources.privacy_setup_gallery_title
import schneaggchatv3mp.composeapp.generated.resources.privacy_setup_intro_description
import schneaggchatv3mp.composeapp.generated.resources.privacy_setup_intro_title
import schneaggchatv3mp.composeapp.generated.resources.privacy_setup_location_description
import schneaggchatv3mp.composeapp.generated.resources.privacy_setup_location_title
import schneaggchatv3mp.composeapp.generated.resources.privacy_setup_new
import schneaggchatv3mp.composeapp.generated.resources.privacy_setup_notifications_description
import schneaggchatv3mp.composeapp.generated.resources.privacy_setup_notifications_title
import schneaggchatv3mp.composeapp.generated.resources.privacy_setup_picture_title
import schneaggchatv3mp.composeapp.generated.resources.privacy_setup_radar_title
import schneaggchatv3mp.composeapp.generated.resources.privacy_setup_tags_description
import schneaggchatv3mp.composeapp.generated.resources.privacy_setup_tags_title
import schneaggchatv3mp.composeapp.generated.resources.profile_pic_visibility_info
import schneaggchatv3mp.composeapp.generated.resources.save_received_images_to_gallery
import schneaggchatv3mp.composeapp.generated.resources.save_received_images_to_gallery_info

/**
 * @param tagsCard the content of the tags card (own tags + "Add tag"), handed in by the app's
 * navigation because it belongs to the tags feature
 */
@Composable
fun PrivacySetupRoot(
    tagsCard: @Composable () -> Unit,
    viewModel: PrivacySetupViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    // Permissions can only change in the system settings, so look again when the app comes back
    LifecycleResumeEffect(Unit) {
        viewModel.onAction(PrivacySetupAction.OnPermissionsRecheck)
        onPauseOrDispose { }
    }

    PrivacySetupScreen(state = state, onAction = viewModel::onAction, tagsCard = tagsCard)
}

/** One step per setting, like the sign-up; the steps are [PrivacySetupState.cards] in order. */
@Composable
fun PrivacySetupScreen(
    state: PrivacySetupState,
    onAction: (PrivacySetupAction) -> Unit,
    tagsCard: @Composable () -> Unit = {},
    modifier: Modifier = Modifier.fillMaxSize(),
) {
    SwipeableCardView(
        onFinished = { onAction(PrivacySetupAction.OnFinishClick) },
        onBack = { onAction(PrivacySetupAction.OnBackClick) },
        finishEnabled = true,
        backEnabled = true,
        modifier = modifier,
    ) {
        state.cards.forEach { card ->
            SetupCard(card = card, state = state, onAction = onAction, tagsCard = tagsCard)
        }
    }

    if (state.showOpenSettingsDialog) {
        NotificationPermissionDeniedDialog(
            onOpenSettings = { onAction(PrivacySetupAction.OnOpenAppSettingsClick) },
            onDismiss = { onAction(PrivacySetupAction.OnOpenSettingsDialogDismiss) },
        )
    }
}

// Non-restartable: SwipeableCardView collects its steps by call order, so a card function must
// never recompose or skip on its own, only as part of the whole content block
@Composable
@NonRestartableComposable
private fun CardContainerScope.SetupCard(
    card: PrivacySetupCard,
    state: PrivacySetupState,
    onAction: (PrivacySetupAction) -> Unit,
    tagsCard: @Composable () -> Unit,
) {
    val isNew = card in state.newCards
    when (card) {
        PrivacySetupCard.INTRO -> CardItem(
            title = stringResource(Res.string.privacy_setup_intro_title),
            description = stringResource(Res.string.privacy_setup_intro_description),
            icon = Icons.Default.PrivacyTip,
            verticalAlignment = Alignment.CenterVertically,
        ) {}

        PrivacySetupCard.TAGS -> SettingCard(
            isNew = isNew,
            title = stringResource(Res.string.privacy_setup_tags_title),
            description = stringResource(Res.string.privacy_setup_tags_description),
            icon = Icons.Default.Interests,
            content = tagsCard,
        )

        PrivacySetupCard.LOCATION_SHARING -> SettingCard(
            isNew = isNew,
            title = stringResource(Res.string.privacy_setup_location_title),
            description = stringResource(Res.string.privacy_setup_location_description),
            icon = Icons.Default.LocationOn,
        ) {
            OnCardLeave { onAction(PrivacySetupAction.OnLocationCardLeave) }
            LocationSharingContent(
                draft = state.locationSharing,
                friends = state.friends,
                onDraftChange = { onAction(PrivacySetupAction.OnLocationSharingChange(it)) },
            )
        }

        PrivacySetupCard.MAP_SIGHTING_PUSH -> SettingCard(
            isNew = isNew,
            title = stringResource(Res.string.privacy_setup_radar_title),
            description = stringResource(Res.string.map_sighting_push_info),
            icon = Icons.Default.LocalPolice,
        ) {
            SettingsSwitch(
                modifier = Modifier.fillMaxWidth(),
                titletext = stringResource(Res.string.map_sighting_push),
                infotext = null,
                switchchecked = state.mapSightingPush,
                onSwitchChange = { onAction(PrivacySetupAction.OnMapSightingPushChange(it)) },
                icon = null,
            )
        }

        PrivacySetupCard.NOTIFICATION_AREAS -> SettingCard(
            isNew = isNew,
            title = stringResource(Res.string.privacy_setup_areas_title),
            description = stringResource(Res.string.notification_areas_intro),
            icon = Icons.Default.EditLocationAlt,
        ) {
            NotificationAreasContent(
                areaCount = state.notificationAreaCount,
                onSetUpClick = { onAction(PrivacySetupAction.OnNotificationAreasClick) },
            )
        }

        PrivacySetupCard.PROFILE_PIC_VISIBILITY -> SettingCard(
            isNew = isNew,
            title = stringResource(Res.string.privacy_setup_picture_title),
            description = stringResource(Res.string.profile_pic_visibility_info),
            icon = Icons.Default.AccountCircle,
        ) {
            VisibilityOptions(
                selected = state.profilePicVisibility,
                onSelect = { onAction(PrivacySetupAction.OnProfilePicVisibilitySelect(it)) },
            )
        }

        PrivacySetupCard.NOTIFICATIONS -> SettingCard(
            isNew = isNew,
            title = stringResource(Res.string.privacy_setup_notifications_title),
            description = stringResource(Res.string.privacy_setup_notifications_description),
            icon = Icons.Default.Notifications,
        ) {
            NotificationPermissionRow(
                permissionState = state.notificationPermission,
                onRequestPermission = { onAction(PrivacySetupAction.OnNotificationPermissionClick) },
            )
            // Above wake: its friend list can be long
            PublicEventPushChoice(
                selected = state.publicEventPush,
                onSelect = { onAction(PrivacySetupAction.OnPublicEventPushSelect(it)) },
                showAreaHint = !state.hasActiveEventArea,
                onSetUpAreasClick = { onAction(PrivacySetupAction.OnNotificationAreasClick) },
            )
            if (state.showWake) {
                OnCardLeave { onAction(PrivacySetupAction.OnNotificationsCardLeave) }
                WakeSettingsContent(
                    draft = state.wake,
                    friends = state.friends,
                    onDraftChange = { onAction(PrivacySetupAction.OnWakeChange(it)) },
                )
            }
        }

        PrivacySetupCard.SAVE_RECEIVED_IMAGES -> SettingCard(
            isNew = isNew,
            title = stringResource(Res.string.privacy_setup_gallery_title),
            description = stringResource(Res.string.save_received_images_to_gallery_info),
            icon = Icons.Default.PhotoLibrary,
        ) {
            SettingsSwitch(
                modifier = Modifier.fillMaxWidth(),
                titletext = stringResource(Res.string.save_received_images_to_gallery),
                infotext = null,
                switchchecked = state.saveReceivedImages,
                onSwitchChange = { onAction(PrivacySetupAction.OnSaveReceivedImagesChange(it)) },
                icon = null,
            )
        }

        PrivacySetupCard.FINISH -> CardItem(
            title = stringResource(Res.string.privacy_setup_finish_title),
            description = stringResource(Res.string.privacy_setup_finish_description),
            icon = Icons.Default.CheckCircle,
            verticalAlignment = Alignment.CenterVertically,
        ) {}
    }
}

/** A setting step: the "New" chip when the card was added since the last visit, then the setting. */
@Composable
@NonRestartableComposable
private fun CardContainerScope.SettingCard(
    isNew: Boolean,
    title: String,
    description: String,
    icon: ImageVector,
    content: @Composable () -> Unit,
) {
    CardItem(title = title, description = description, icon = icon) {
        if (isNew) {
            PrivacySetupNewChip(modifier = Modifier.padding(bottom = 16.dp))
        }
        content()
    }
}

/** Marks a card or the settings entry the user has not seen yet. */
@Composable
internal fun PrivacySetupNewChip(modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier,
    ) {
        Text(
            text = stringResource(Res.string.privacy_setup_new),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun NotificationAreasContent(areaCount: Int, onSetUpClick: () -> Unit) {
    Text(
        text = if (areaCount == 0) {
            stringResource(Res.string.privacy_setup_areas_none)
        } else {
            pluralStringResource(Res.plurals.privacy_setup_areas_count, areaCount, areaCount)
        },
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurface,
    )
    Spacer(modifier = Modifier.height(16.dp))
    FilledTonalButton(onClick = onSetUpClick) {
        Icon(imageVector = Icons.Default.Map, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = stringResource(Res.string.privacy_setup_areas_button))
    }
    Spacer(modifier = Modifier.height(16.dp))
    Text(
        text = stringResource(Res.string.notification_areas_privacy),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/**
 * Calls [onLeave] when the card leaves the screen (next or previous step, or the setup closes);
 * the card's per-friend switches are saved then (D11).
 */
@Composable
private fun OnCardLeave(onLeave: () -> Unit) {
    val currentOnLeave by rememberUpdatedState(onLeave)
    DisposableEffect(Unit) {
        onDispose { currentOnLeave() }
    }
}

@Preview
@Composable
private fun PrivacySetupScreenPreview() {
    SchneaggchatTheme {
        PrivacySetupScreen(
            state = PrivacySetupState(
                cards = privacySetupCards(isMobile = true),
                newCards = setOf(PrivacySetupCard.NOTIFICATION_AREAS),
                isLoading = false,
                notificationAreaCount = 2,
            ),
            onAction = {},
        )
    }
}
