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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.maxLength
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.lerchenflo.schneaggchatv3mp.app.navigation.Route
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.LatLong
import org.lerchenflo.schneaggchatv3mp.settings.domain.AreaFeature
import org.lerchenflo.schneaggchatv3mp.settings.domain.NotificationAreaLimits
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.BackButton
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.rememberSyncedTextFieldState
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.cancel
import schneaggchatv3mp.composeapp.generated.resources.notification_area_editor_draw
import schneaggchatv3mp.composeapp.generated.resources.notification_area_editor_draw_again_hint
import schneaggchatv3mp.composeapp.generated.resources.notification_area_editor_drawing_hint
import schneaggchatv3mp.composeapp.generated.resources.notification_area_editor_edit_hint
import schneaggchatv3mp.composeapp.generated.resources.notification_area_editor_edit_title
import schneaggchatv3mp.composeapp.generated.resources.notification_area_editor_name
import schneaggchatv3mp.composeapp.generated.resources.notification_area_editor_new_title
import schneaggchatv3mp.composeapp.generated.resources.notification_area_editor_redraw
import schneaggchatv3mp.composeapp.generated.resources.notification_area_editor_remove_point
import schneaggchatv3mp.composeapp.generated.resources.notification_area_editor_start_hint
import schneaggchatv3mp.composeapp.generated.resources.notification_areas_feature_events
import schneaggchatv3mp.composeapp.generated.resources.notification_areas_feature_radar
import schneaggchatv3mp.composeapp.generated.resources.save

@Composable
fun NotificationAreaEditorRoot(route: Route.NotificationAreaEditor) {
    val viewModel = koinViewModel<NotificationAreaEditorViewModel> { parametersOf(route) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    NotificationAreaEditorScreen(state = state, onAction = viewModel::onAction)
}

@Composable
fun NotificationAreaEditorScreen(
    state: NotificationAreaEditorState,
    onAction: (NotificationAreaEditorAction) -> Unit,
) {
    NotificationAreaEditorMap(
        state = state,
        onAction = onAction,
        modifier = Modifier.fillMaxSize(),
        topContent = { EditorTopBar(isNew = state.isNew, onBackClick = { onAction(NotificationAreaEditorAction.OnBackClick) }) },
        bottomContent = { EditorPanel(state = state, onAction = onAction) },
    )
}

@Composable
private fun EditorTopBar(isNew: Boolean, onBackClick: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.statusBarsPadding().padding(4.dp)) {
            BackButton(onBackClick = onBackClick, contentPadding = PaddingValues(0.dp))
            Text(
                text = stringResource(if (isNew) Res.string.notification_area_editor_new_title else Res.string.notification_area_editor_edit_title),
                style = MaterialTheme.typography.titleLarge,
            )
        }
    }
}

/** Under the map: what to do next, and once there is an outline its name, ticks and save. */
@Composable
private fun EditorPanel(
    state: NotificationAreaEditorState,
    onAction: (NotificationAreaEditorAction) -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth().padding(8.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(text = stringResource(panelHint(state)), style = MaterialTheme.typography.bodyMedium)
            when {
                state.isDrawing -> if (state.hasOutline) {
                    TextButton(onClick = { onAction(NotificationAreaEditorAction.OnDrawCancel) }) {
                        Text(stringResource(Res.string.cancel))
                    }
                }
                !state.hasOutline -> DrawButton(onClick = { onAction(NotificationAreaEditorAction.OnDrawClick) })
                else -> AreaDetails(state = state, onAction = onAction)
            }
        }
    }
}

private fun panelHint(state: NotificationAreaEditorState): StringResource = when {
    state.isDrawing && state.showDrawAgainHint -> Res.string.notification_area_editor_draw_again_hint
    state.isDrawing -> Res.string.notification_area_editor_drawing_hint
    !state.hasOutline -> Res.string.notification_area_editor_start_hint
    else -> Res.string.notification_area_editor_edit_hint
}

@Composable
private fun DrawButton(onClick: () -> Unit) {
    Button(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.Default.Draw, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(stringResource(Res.string.notification_area_editor_draw))
    }
}

@Composable
private fun AreaDetails(
    state: NotificationAreaEditorState,
    onAction: (NotificationAreaEditorAction) -> Unit,
) {
    val nameState = rememberSyncedTextFieldState(state.name) { onAction(NotificationAreaEditorAction.OnNameChange(it)) }
    OutlinedTextField(
        state = nameState,
        label = { Text(stringResource(Res.string.notification_area_editor_name)) },
        inputTransformation = InputTransformation.maxLength(NotificationAreaLimits.NAME_MAX_LENGTH),
        lineLimits = TextFieldLineLimits.SingleLine,
        modifier = Modifier.fillMaxWidth(),
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AreaFeature.entries.forEach { feature ->
            val ticked = feature in state.features
            FilterChip(
                selected = ticked,
                // The last ticked feature stays: an area always counts for something
                enabled = !ticked || state.features.size > 1,
                onClick = { onAction(NotificationAreaEditorAction.OnFeatureToggle(feature)) },
                label = { Text(stringResource(feature.label())) },
                leadingIcon = if (ticked) {
                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) }
                } else null,
            )
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick = { onAction(NotificationAreaEditorAction.OnDrawClick) }) {
            Text(stringResource(Res.string.notification_area_editor_redraw))
        }
        if (state.selectedPointIndex != null) {
            FilledTonalButton(
                onClick = { onAction(NotificationAreaEditorAction.OnRemovePointClick) },
                enabled = state.canRemoveSelectedPoint,
            ) {
                Text(stringResource(Res.string.notification_area_editor_remove_point))
            }
        }
        Spacer(modifier = Modifier.weight(1f))
        Button(onClick = { onAction(NotificationAreaEditorAction.OnSaveClick) }, enabled = state.canSave) {
            Text(stringResource(Res.string.save))
        }
    }
}

private fun AreaFeature.label(): StringResource = when (this) {
    AreaFeature.RADAR -> Res.string.notification_areas_feature_radar
    AreaFeature.EVENTS -> Res.string.notification_areas_feature_events
}

@Preview(showBackground = true)
@Composable
private fun NotificationAreaEditorScreenPreview() {
    SchneaggchatTheme {
        // The map needs a style and a device; the preview shows the panel of a drawn area
        Column {
            EditorTopBar(isNew = false, onBackClick = {})
            EditorPanel(
                state = NotificationAreaEditorState(
                    isNew = false,
                    isLoading = false,
                    outline = listOf(LatLong(47.4, 9.7), LatLong(47.4, 9.8), LatLong(47.5, 9.8), LatLong(47.5, 9.7)),
                    selectedPointIndex = 2,
                    name = "Dornbirn",
                    features = setOf(AreaFeature.RADAR),
                ),
                onAction = {},
            )
        }
    }
}
