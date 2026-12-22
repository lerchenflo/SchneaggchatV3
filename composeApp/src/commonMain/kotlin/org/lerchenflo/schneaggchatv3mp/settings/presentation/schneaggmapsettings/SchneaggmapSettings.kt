package org.lerchenflo.schneaggchatv3mp.settings.presentation.schneaggmapsettings

import schneaggchatv3mp.composeapp.generated.resources.map_data_title
import schneaggchatv3mp.composeapp.generated.resources.map_data_info
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.MapDataDialog
import androidx.compose.material.icons.filled.Info
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.settings.presentation.SharedSettingsViewmodel
import org.lerchenflo.schneaggchatv3mp.settings.presentation.uiElements.SettingsDivider
import org.lerchenflo.schneaggchatv3mp.settings.presentation.uiElements.SettingsOption
import org.lerchenflo.schneaggchatv3mp.settings.presentation.uiElements.SettingsSwitch
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ActivityTitle
import org.lerchenflo.schneaggchatv3mp.sharedUi.scrollBottomSpace
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.map_sighting_push
import schneaggchatv3mp.composeapp.generated.resources.map_sighting_push_info
import schneaggchatv3mp.composeapp.generated.resources.merge_map_locations
import schneaggchatv3mp.composeapp.generated.resources.merge_map_locations_info
import schneaggchatv3mp.composeapp.generated.resources.merge_map_users
import schneaggchatv3mp.composeapp.generated.resources.merge_map_users_info
import schneaggchatv3mp.composeapp.generated.resources.notification_areas_row_info
import schneaggchatv3mp.composeapp.generated.resources.notification_areas_title
import schneaggchatv3mp.composeapp.generated.resources.schneaggmap_group_display
import schneaggchatv3mp.composeapp.generated.resources.schneaggmap_group_sharing
import schneaggchatv3mp.composeapp.generated.resources.schneaggmap_map_style
import schneaggchatv3mp.composeapp.generated.resources.schneaggmap_settings
import schneaggchatv3mp.composeapp.generated.resources.share_location_global
import schneaggchatv3mp.composeapp.generated.resources.share_location_global_info
import schneaggchatv3mp.composeapp.generated.resources.sort_map_users_by_pinned
import schneaggchatv3mp.composeapp.generated.resources.sort_map_users_by_pinned_info

@Composable
fun SchneaggmapSettings(
    modifier: Modifier = Modifier
        .fillMaxWidth(),
    schneaggmapSettingsViewModel: SchneaggmapSettingsViewModel,
    sharedSettingsViewmodel: SharedSettingsViewmodel,
    onBackClick: () -> Unit,
    onNotificationAreasClick: () -> Unit,
) {
    var locationSharingDialogShown by remember { mutableStateOf(false) }
    var mapDataDialogShown by remember { mutableStateOf(false) }

    Column {
        ActivityTitle(
            title = stringResource(Res.string.schneaggmap_settings),
            onBackClick = onBackClick
        )
        HorizontalDivider(Modifier, DividerDefaults.Thickness, DividerDefaults.color)

        Column(
            modifier = modifier
                .verticalScroll(rememberScrollState())
                .scrollBottomSpace()
        ) {

            SettingsDivider(
                title = stringResource(Res.string.schneaggmap_group_sharing),
                showTopDivider = false
            )

            // Opens a popup with the global switch + a per-friend toggle for each friend,
            // instead of toggling instantly on tap.
            SettingsOption(
                icon = if (schneaggmapSettingsViewModel.shareLocationGlobal) Icons.Default.LocationOn else Icons.Default.LocationOff,
                text = stringResource(Res.string.share_location_global),
                subtext = stringResource(Res.string.share_location_global_info),
                onClick = { locationSharingDialogShown = true },
                rightSideIcon = {
                    if (schneaggmapSettingsViewModel.shareLocationGlobal) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            )

            SettingsDivider(
                title = stringResource(Res.string.schneaggmap_group_display)
            )

            // Merge map locations when zooming (local preference only)
            SettingsSwitch(
                titletext = stringResource(Res.string.merge_map_locations),
                infotext = stringResource(Res.string.merge_map_locations_info),
                switchchecked = schneaggmapSettingsViewModel.mergeMapLocations,
                onSwitchChange = { schneaggmapSettingsViewModel.updateMergeMapLocations(it) },
                icon = Icons.Default.Place
            )

            HorizontalDivider(Modifier, DividerDefaults.Thickness, DividerDefaults.color)

            // Merge nearby friend markers when zooming (local preference only)
            SettingsSwitch(
                titletext = stringResource(Res.string.merge_map_users),
                infotext = stringResource(Res.string.merge_map_users_info),
                switchchecked = schneaggmapSettingsViewModel.mergeMapUsers,
                onSwitchChange = { schneaggmapSettingsViewModel.updateMergeMapUsers(it) },
                icon = Icons.Default.Group
            )

            HorizontalDivider(Modifier, DividerDefaults.Thickness, DividerDefaults.color)

            // Pinned friends first in the friends bar at the bottom of the map
            SettingsSwitch(
                titletext = stringResource(Res.string.sort_map_users_by_pinned),
                infotext = stringResource(Res.string.sort_map_users_by_pinned_info),
                switchchecked = schneaggmapSettingsViewModel.sortMapUsersByPinned,
                onSwitchChange = { schneaggmapSettingsViewModel.updateSortMapUsersByPinned(it) },
                icon = Icons.Default.PushPin
            )

            HorizontalDivider(Modifier, DividerDefaults.Thickness, DividerDefaults.color)

            // Push when police or a mobile radar is seen, synced because the server sends it
            SettingsSwitch(
                titletext = stringResource(Res.string.map_sighting_push),
                infotext = stringResource(Res.string.map_sighting_push_info),
                switchchecked = schneaggmapSettingsViewModel.mapSightingPush,
                onSwitchChange = { schneaggmapSettingsViewModel.updateMapSightingPush(it) },
                icon = Icons.Default.NotificationsActive
            )

            // Where radar alerts (and new events) come from
            SettingsOption(
                icon = Icons.Default.Map,
                text = stringResource(Res.string.notification_areas_title),
                subtext = stringResource(Res.string.notification_areas_row_info),
                onClick = onNotificationAreasClick,
            )

            HorizontalDivider(Modifier, DividerDefaults.Thickness, DividerDefaults.color)

            // Base map style, picked from a dropdown anchored to this option
            var mapStyleDropdownShown by remember { mutableStateOf(false) }
            Box {
                SettingsOption(
                    icon = Icons.Default.Layers,
                    text = stringResource(Res.string.schneaggmap_map_style),
                    subtext = schneaggmapSettingsViewModel.mapStyle.toUiText().asString(),
                    onClick = { mapStyleDropdownShown = true }
                )

                DropdownMenu(
                    expanded = mapStyleDropdownShown,
                    onDismissRequest = { mapStyleDropdownShown = false },
                ) {
                    MapStyleDropdownContent(
                        selectedStyle = schneaggmapSettingsViewModel.mapStyle,
                        onStyleClick = {
                            schneaggmapSettingsViewModel.updateMapStyle(it)
                            mapStyleDropdownShown = false
                        },
                    )
                }
            }

            HorizontalDivider(Modifier, DividerDefaults.Thickness, DividerDefaults.color)

            // The licence links the plain notice on the maps can't have
            SettingsOption(
                icon = Icons.Default.Info,
                text = stringResource(Res.string.map_data_title),
                subtext = stringResource(Res.string.map_data_info),
                onClick = { mapDataDialogShown = true },
            )

            HorizontalDivider(Modifier, DividerDefaults.Thickness, DividerDefaults.color)
        }
    }

    if (mapDataDialogShown) MapDataDialog(onDismiss = { mapDataDialogShown = false })

    if (locationSharingDialogShown) {
        LocationSharingDialog(
            shareLocationGlobal = schneaggmapSettingsViewModel.shareLocationGlobal,
            friends = schneaggmapSettingsViewModel.friends,
            onSave = { global, friendDrafts -> schneaggmapSettingsViewModel.saveLocationSharing(global, friendDrafts) },
            onDismiss = { locationSharingDialogShown = false }
        )
    }
}
