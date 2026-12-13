package org.lerchenflo.schneaggchatv3mp.settings.presentation.notificationareas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.LatLong
import org.lerchenflo.schneaggchatv3mp.settings.domain.AreaFeature
import org.lerchenflo.schneaggchatv3mp.settings.domain.AreaFeatureStatus
import org.lerchenflo.schneaggchatv3mp.settings.domain.NotificationArea
import org.lerchenflo.schneaggchatv3mp.settings.domain.NotificationAreaLimits
import org.lerchenflo.schneaggchatv3mp.sharedUi.ScrollBottomSpace
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ActivityTitle
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.delete
import schneaggchatv3mp.composeapp.generated.resources.edit
import schneaggchatv3mp.composeapp.generated.resources.notification_areas_add
import schneaggchatv3mp.composeapp.generated.resources.notification_areas_feature_events
import schneaggchatv3mp.composeapp.generated.resources.notification_areas_feature_radar
import schneaggchatv3mp.composeapp.generated.resources.notification_areas_intro
import schneaggchatv3mp.composeapp.generated.resources.notification_areas_limit_reached
import schneaggchatv3mp.composeapp.generated.resources.notification_areas_open_map_settings
import schneaggchatv3mp.composeapp.generated.resources.notification_areas_open_notification_settings
import schneaggchatv3mp.composeapp.generated.resources.notification_areas_privacy
import schneaggchatv3mp.composeapp.generated.resources.notification_areas_status_events
import schneaggchatv3mp.composeapp.generated.resources.notification_areas_status_everywhere
import schneaggchatv3mp.composeapp.generated.resources.notification_areas_status_only
import schneaggchatv3mp.composeapp.generated.resources.notification_areas_status_paused
import schneaggchatv3mp.composeapp.generated.resources.notification_areas_status_push_off
import schneaggchatv3mp.composeapp.generated.resources.notification_areas_status_radar
import schneaggchatv3mp.composeapp.generated.resources.notification_areas_title
import schneaggchatv3mp.composeapp.generated.resources.notification_areas_unnamed
import schneaggchatv3mp.composeapp.generated.resources.notification_areas_unnamed_count

@Composable
fun NotificationAreasRoot(
    viewModel: NotificationAreasViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    NotificationAreasScreen(state = state, onAction = viewModel::onAction)
}

@Composable
fun NotificationAreasScreen(
    state: NotificationAreasState,
    onAction: (NotificationAreasAction) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        ActivityTitle(
            title = stringResource(Res.string.notification_areas_title),
            onBackClick = { onAction(NotificationAreasAction.OnBackClick) },
        )
        HorizontalDivider()

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = ScrollBottomSpace),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(
                    text = stringResource(Res.string.notification_areas_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            itemsIndexed(state.areas, key = { _, area -> area.id }) { index, area ->
                AreaCard(area = area, number = index + 1, onAction = onAction)
            }
            item {
                AddAreaButton(canAdd = state.canAddArea, onClick = { onAction(NotificationAreasAction.OnAddAreaClick) })
            }
            item {
                FeatureStatusCard(state = state, onSettingsClick = { onAction(NotificationAreasAction.OnPushSettingsClick(it)) })
            }
            item { PrivacyNote() }
        }
    }
}

/** One area: name (or "Area N"), on/off switch, feature ticks, edit and delete. */
@Composable
private fun AreaCard(
    area: NotificationArea,
    number: Int,
    onAction: (NotificationAreasAction) -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = area.name?.takeIf { it.isNotBlank() } ?: stringResource(Res.string.notification_areas_unnamed, number),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                Switch(
                    checked = area.enabled,
                    onCheckedChange = { onAction(NotificationAreasAction.OnEnabledChange(area.id, it)) },
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AreaFeature.entries.forEach { feature ->
                    val ticked = feature in area.features
                    FilterChip(
                        selected = ticked,
                        // The last ticked feature stays: an area always counts for something
                        enabled = !ticked || area.features.size > 1,
                        onClick = { onAction(NotificationAreasAction.OnFeatureToggle(area.id, feature)) },
                        label = { Text(stringResource(feature.label())) },
                        leadingIcon = if (ticked) {
                            { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) }
                        } else null,
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                IconButton(onClick = { onAction(NotificationAreasAction.OnEditAreaClick(area.id)) }) {
                    Icon(Icons.Default.Edit, contentDescription = stringResource(Res.string.edit))
                }
                IconButton(onClick = { onAction(NotificationAreasAction.OnDeleteClick(area.id)) }) {
                    Icon(Icons.Default.Delete, contentDescription = stringResource(Res.string.delete))
                }
            }
        }
    }
}

@Composable
private fun AddAreaButton(canAdd: Boolean, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        FilledTonalButton(onClick = onClick, enabled = canAdd) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(Res.string.notification_areas_add))
        }
        if (!canAdd) {
            Text(
                text = stringResource(Res.string.notification_areas_limit_reached, NotificationAreaLimits.MAX_AREAS),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Where each feature's pushes come from now, with a way to its global switch when that is off. */
@Composable
private fun FeatureStatusCard(state: NotificationAreasState, onSettingsClick: (AreaFeature) -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FeatureStatusLine(Res.string.notification_areas_status_radar, state.radarStatus, state.radarPushOn)
            if (!state.radarPushOn) {
                TextButton(onClick = { onSettingsClick(AreaFeature.RADAR) }) {
                    Text(stringResource(Res.string.notification_areas_open_map_settings))
                }
            }
            FeatureStatusLine(Res.string.notification_areas_status_events, state.eventsStatus, state.eventPushOn)
            if (!state.eventPushOn) {
                TextButton(onClick = { onSettingsClick(AreaFeature.EVENTS) }) {
                    Text(stringResource(Res.string.notification_areas_open_notification_settings))
                }
            }
        }
    }
}

@Composable
private fun FeatureStatusLine(line: StringResource, status: AreaFeatureStatus, pushOn: Boolean) {
    val where = when {
        !pushOn -> stringResource(Res.string.notification_areas_status_push_off)
        status is AreaFeatureStatus.Everywhere -> stringResource(Res.string.notification_areas_status_everywhere)
        status is AreaFeatureStatus.Paused -> stringResource(Res.string.notification_areas_status_paused)
        status is AreaFeatureStatus.Areas -> stringResource(Res.string.notification_areas_status_only, areaList(status))
        else -> ""
    }
    Text(text = stringResource(line, where), style = MaterialTheme.typography.bodyMedium)
}

/** "Home, School, 2 unnamed areas" */
@Composable
private fun areaList(status: AreaFeatureStatus.Areas): String {
    val unnamed = if (status.unnamedCount > 0) {
        listOf(pluralStringResource(Res.plurals.notification_areas_unnamed_count, status.unnamedCount, status.unnamedCount))
    } else emptyList()
    return (status.names + unnamed).joinToString(", ")
}

@Composable
private fun PrivacyNote() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            Icons.Default.Lock,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = stringResource(Res.string.notification_areas_privacy),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** The chip label of a feature, shared with the area editor. */
internal fun AreaFeature.label(): StringResource = when (this) {
    AreaFeature.RADAR -> Res.string.notification_areas_feature_radar
    AreaFeature.EVENTS -> Res.string.notification_areas_feature_events
}

@Preview(showBackground = true)
@Composable
private fun NotificationAreasScreenPreview() {
    val square = listOf(LatLong(47.4, 9.7), LatLong(47.4, 9.8), LatLong(47.5, 9.8), LatLong(47.5, 9.7))
    SchneaggchatTheme {
        NotificationAreasScreen(
            state = NotificationAreasState(
                areas = listOf(
                    NotificationArea("1", "Dornbirn", square, enabled = true, features = setOf(AreaFeature.RADAR, AreaFeature.EVENTS)),
                    NotificationArea("2", null, square, enabled = true, features = setOf(AreaFeature.EVENTS)),
                    NotificationArea("3", "Holiday", square, enabled = false, features = setOf(AreaFeature.RADAR)),
                ),
                radarPushOn = false,
            ),
            onAction = {},
        )
    }
}
