package org.lerchenflo.schneaggchatv3mp.settings.presentation.notificationsettings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.lerchenflo.taptarget.tapTarget
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.lerchenflo.schneaggchatv3mp.app.theme.warningColors
import org.lerchenflo.schneaggchatv3mp.settings.domain.PublicEventPush
import org.lerchenflo.schneaggchatv3mp.settings.presentation.uiElements.SettingsDivider
import org.lerchenflo.schneaggchatv3mp.settings.presentation.uiElements.SettingsOption
import org.lerchenflo.schneaggchatv3mp.settings.presentation.usersettings.WakeSettingsDialog
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ActivityTitle
import org.lerchenflo.schneaggchatv3mp.sharedUi.scrollBottomSpace
import org.lerchenflo.schneaggchatv3mp.utilities.device.AppVersion
import org.lerchenflo.schneaggchatv3mp.utilities.device.PermissionState
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.cancel
import schneaggchatv3mp.composeapp.generated.resources.notification_areas_row_info
import schneaggchatv3mp.composeapp.generated.resources.notification_areas_title
import schneaggchatv3mp.composeapp.generated.resources.notification_group_general
import schneaggchatv3mp.composeapp.generated.resources.notification_permission_permanently_denied_message
import schneaggchatv3mp.composeapp.generated.resources.notification_permission_required_title
import schneaggchatv3mp.composeapp.generated.resources.notifications
import schneaggchatv3mp.composeapp.generated.resources.notifications_disabled
import schneaggchatv3mp.composeapp.generated.resources.notifications_enabled
import schneaggchatv3mp.composeapp.generated.resources.open_settings
import schneaggchatv3mp.composeapp.generated.resources.privacy_setup_areas_button
import schneaggchatv3mp.composeapp.generated.resources.public_event_push
import schneaggchatv3mp.composeapp.generated.resources.public_event_push_all
import schneaggchatv3mp.composeapp.generated.resources.public_event_push_area_hint
import schneaggchatv3mp.composeapp.generated.resources.public_event_push_hobbies
import schneaggchatv3mp.composeapp.generated.resources.public_event_push_info
import schneaggchatv3mp.composeapp.generated.resources.public_event_push_off
import schneaggchatv3mp.composeapp.generated.resources.wake_fullscreen_allow
import schneaggchatv3mp.composeapp.generated.resources.wake_fullscreen_missing
import schneaggchatv3mp.composeapp.generated.resources.wake_fullscreen_missing_info
import schneaggchatv3mp.composeapp.generated.resources.wake_settings
import schneaggchatv3mp.composeapp.generated.resources.wake_settings_info

@Composable
fun NotificationSettings(
    modifier: Modifier = Modifier.fillMaxWidth(),
    viewModel: NotificationSettingsViewModel,
    onBackClick: () -> Unit,
    onNotificationAreasClick: () -> Unit,
) {
    var showWakeSettingsDialog by rememberSaveable { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.checkNotificationPermission()
                viewModel.checkFullScreenIntentPermission()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.checkNotificationPermission()
    }

    Column {
        ActivityTitle(
            title = stringResource(Res.string.notifications),
            onBackClick = onBackClick,
            backButtonModifier = Modifier.tapTarget("notification_settings_back_button")
        )

        HorizontalDivider(Modifier, DividerDefaults.Thickness, DividerDefaults.color)

        Column(
            modifier = modifier
                .verticalScroll(rememberScrollState())
                .scrollBottomSpace()
        ) {
            // Group 1: General Notifications
            SettingsDivider(
                title = stringResource(Res.string.notification_group_general),
                showTopDivider = false
            )

            NotificationPermissionRow(
                permissionState = viewModel.notificationPermissionState,
                onRequestPermission = viewModel::requestNotificationPermission,
            )

            HorizontalDivider(Modifier, DividerDefaults.Thickness, DividerDefaults.color)

            // Push for a new public event, synced because the server sends it
            PublicEventPushChoice(
                selected = viewModel.publicEventPush,
                onSelect = viewModel::updatePublicEventPush,
                showAreaHint = !viewModel.hasActiveEventArea,
                onSetUpAreasClick = onNotificationAreasClick,
            )

            // Where new events (and radar alerts) come from
            SettingsOption(
                icon = Icons.Default.Map,
                text = stringResource(Res.string.notification_areas_title),
                subtext = stringResource(Res.string.notification_areas_row_info),
                onClick = onNotificationAreasClick,
            )

            HorizontalDivider(Modifier, DividerDefaults.Thickness, DividerDefaults.color)

            // Group 2: Wake-ups (Android only)
            if (koinInject<AppVersion>().isAndroid()) {
                SettingsDivider(
                    title = stringResource(Res.string.wake_settings)
                )

                SettingsOption(
                    icon = Icons.Default.Alarm,
                    text = stringResource(Res.string.wake_settings),
                    subtext = stringResource(Res.string.wake_settings_info),
                    onClick = { showWakeSettingsDialog = true },
                    modifier = Modifier.tapTarget("settings_notifications_wake")
                )

                // The permission is only asked when wake is turned on; this row catches users who
                // declined then, or turned wake on before the prompt existed
                if (viewModel.wakeEnabledGlobal && viewModel.fullScreenIntentPermissionState != PermissionState.GRANTED) {
                    SettingsOption(
                        icon = Icons.Rounded.Warning,
                        text = stringResource(Res.string.wake_fullscreen_missing),
                        subtext = stringResource(Res.string.wake_fullscreen_missing_info),
                        onClick = { viewModel.requestFullScreenIntentPermission() },
                        rightSideIcon = {
                            TextButton(onClick = { viewModel.requestFullScreenIntentPermission() }) {
                                Text(text = stringResource(Res.string.wake_fullscreen_allow))
                            }
                        },
                    )
                }

                HorizontalDivider(Modifier, DividerDefaults.Thickness, DividerDefaults.color)
            }
        }
    }

    if (showWakeSettingsDialog) {
        WakeSettingsDialog(
            wakeEnabledGlobal = viewModel.wakeEnabledGlobal,
            friends = viewModel.friends,
            onSave = { global, friendDrafts ->
                viewModel.saveWakeSettings(global, friendDrafts)
            },
            onDismiss = { showWakeSettingsDialog = false }
        )
    }

    if (viewModel.showOpenSettingsDialog) {
        NotificationPermissionDeniedDialog(
            onOpenSettings = viewModel::openAppSettings,
            onDismiss = viewModel::dismissOpenSettingsDialog,
        )
    }
}

/** Notifications on or off (the system permission); a tap asks for it while it is missing. */
@Composable
internal fun NotificationPermissionRow(permissionState: PermissionState, onRequestPermission: () -> Unit) {
    val isPermissionGranted = permissionState == PermissionState.GRANTED
    SettingsOption(
        icon = Icons.Default.Notifications,
        text = stringResource(Res.string.notifications),
        subtext = if (isPermissionGranted) {
            stringResource(Res.string.notifications_enabled)
        } else {
            stringResource(Res.string.notifications_disabled)
        },
        onClick = onRequestPermission,
        rightSideIcon = {
            if (isPermissionGranted) {
                Icon(
                    imageVector = Icons.Outlined.Verified,
                    contentDescription = "Notifications enabled",
                    modifier = Modifier.size(30.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Warning,
                    contentDescription = "Notifications disabled",
                    tint = MaterialTheme.warningColors.warning,
                    modifier = Modifier
                        .size(30.dp)
                        .clickable(onClick = onRequestPermission)
                )
            }
        }
    )
}

/** The permission was declined for good: only the system settings can turn it on now. */
@Composable
internal fun NotificationPermissionDeniedDialog(onOpenSettings: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = stringResource(Res.string.notification_permission_required_title))
        },
        text = {
            Text(text = stringResource(Res.string.notification_permission_permanently_denied_message))
        },
        confirmButton = {
            TextButton(onClick = onOpenSettings) {
                Text(text = stringResource(Res.string.open_settings))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(Res.string.cancel))
            }
        }
    )
}

/**
 * Off / only hobby matches / all new public events, as one radio group (settings and setup card).
 * With [showAreaHint] (no area for events) "All nearby" explains that it needs an area.
 */
@Composable
internal fun PublicEventPushChoice(
    selected: PublicEventPush,
    onSelect: (PublicEventPush) -> Unit,
    showAreaHint: Boolean,
    onSetUpAreasClick: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp).selectableGroup()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(imageVector = Icons.Default.Event, contentDescription = null)
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(text = stringResource(Res.string.public_event_push), style = MaterialTheme.typography.titleMedium)
                Text(
                    text = stringResource(Res.string.public_event_push_info),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        PublicEventPush.entries.forEach { option ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .selectable(selected = option == selected, role = Role.RadioButton, onClick = { onSelect(option) })
                    .padding(start = 40.dp)
            ) {
                RadioButton(selected = option == selected, onClick = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(option.label()), style = MaterialTheme.typography.bodyLarge)
            }
        }
        if (selected == PublicEventPush.ALL && showAreaHint) {
            Text(
                text = stringResource(Res.string.public_event_push_area_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 40.dp, top = 4.dp),
            )
            TextButton(onClick = onSetUpAreasClick, modifier = Modifier.padding(start = 28.dp)) {
                Text(text = stringResource(Res.string.privacy_setup_areas_button))
            }
        }
    }
}

private fun PublicEventPush.label(): StringResource = when (this) {
    PublicEventPush.OFF -> Res.string.public_event_push_off
    PublicEventPush.HOBBIES -> Res.string.public_event_push_hobbies
    PublicEventPush.ALL -> Res.string.public_event_push_all
}
