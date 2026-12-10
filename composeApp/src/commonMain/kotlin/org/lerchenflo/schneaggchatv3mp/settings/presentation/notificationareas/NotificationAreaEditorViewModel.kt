@file:OptIn(ExperimentalUuidApi::class)

package org.lerchenflo.schneaggchatv3mp.settings.presentation.notificationareas

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lerchenflo.schneaggchatv3mp.app.domain.ErrorChannel
import org.lerchenflo.schneaggchatv3mp.app.domain.onSuccess
import org.lerchenflo.schneaggchatv3mp.app.domain.reportErrorTo
import org.lerchenflo.schneaggchatv3mp.app.navigation.Navigator
import org.lerchenflo.schneaggchatv3mp.app.navigation.Route
import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.LatLong
import org.lerchenflo.schneaggchatv3mp.settings.domain.NotificationArea
import org.lerchenflo.schneaggchatv3mp.settings.domain.NotificationAreaLimits
import org.lerchenflo.schneaggchatv3mp.settings.domain.SettingsRepository
import org.lerchenflo.schneaggchatv3mp.settings.domain.simplifyOutline
import org.lerchenflo.schneaggchatv3mp.settings.domain.toggled
import org.lerchenflo.schneaggchatv3mp.settings.domain.withPointRemoved
import org.lerchenflo.schneaggchatv3mp.settings.domain.withSaved
import org.lerchenflo.schneaggchatv3mp.utilities.device.PermissionState
import org.lerchenflo.schneaggchatv3mp.utilities.location.LocationService
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

class NotificationAreaEditorViewModel(
    private val route: Route.NotificationAreaEditor,
    private val settingsRepository: SettingsRepository,
    private val locationService: LocationService,
    private val errorChannel: ErrorChannel,
    private val navigator: Navigator,
) : ViewModel() {

    private val _state = MutableStateFlow(NotificationAreaEditorState())
    val state = _state.asStateFlow()

    init {
        loadArea()
        observeMapStyle()
        viewModelScope.launch {
            val granted = locationService.checkLocationPermission() == PermissionState.GRANTED
            _state.update { it.copy(locationPermissionGranted = granted) }
        }
    }

    fun onAction(action: NotificationAreaEditorAction) {
        when (action) {
            NotificationAreaEditorAction.OnBackClick -> viewModelScope.launch { navigator.navigateBack() }
            NotificationAreaEditorAction.OnDrawClick -> _state.update {
                it.copy(isDrawing = true, showDrawAgainHint = false, selectedPointIndex = null)
            }
            NotificationAreaEditorAction.OnDrawCancel -> _state.update { it.copy(isDrawing = false, showDrawAgainHint = false) }
            is NotificationAreaEditorAction.OnOutlineDrawn -> onOutlineDrawn(action.points)
            is NotificationAreaEditorAction.OnPointSelect -> _state.update {
                it.copy(selectedPointIndex = action.index.takeIf { index -> index != it.selectedPointIndex })
            }
            is NotificationAreaEditorAction.OnPointMove -> movePoint(action.index, action.position)
            NotificationAreaEditorAction.OnRemovePointClick -> removeSelectedPoint()
            is NotificationAreaEditorAction.OnNameChange -> _state.update {
                it.copy(name = action.name.take(NotificationAreaLimits.NAME_MAX_LENGTH))
            }
            is NotificationAreaEditorAction.OnFeatureToggle -> _state.update { it.copy(features = it.features.toggled(action.feature)) }
            NotificationAreaEditorAction.OnSaveClick -> save()
            NotificationAreaEditorAction.OnCameraFitHandled -> _state.update { it.copy(cameraFit = null) }
        }
    }

    /** An edited area fills the editor; a new one (or one deleted meanwhile) starts drawing. */
    private fun loadArea() {
        viewModelScope.launch {
            val area = route.areaId?.let { id -> settingsRepository.getNotificationAreasFlow().first().firstOrNull { it.id == id } }
            _state.update {
                if (area == null) {
                    it.copy(isLoading = false, isNew = true)
                } else {
                    it.copy(
                        isLoading = false,
                        isNew = false,
                        outline = area.polygon,
                        name = area.name.orEmpty(),
                        features = area.features,
                        enabled = area.enabled,
                        cameraFit = area.polygon,
                    )
                }
            }
        }
    }

    private fun observeMapStyle() {
        settingsRepository.getMapStyleSettingFlow()
            .onEach { style -> _state.update { it.copy(mapStyle = style) } }
            .launchIn(viewModelScope)
    }

    /** A stroke that makes an area replaces the outline; any other keeps drawing with a hint. */
    private fun onOutlineDrawn(points: List<LatLong>) {
        val outline = simplifyOutline(points)
        _state.update {
            if (outline == null) {
                it.copy(showDrawAgainHint = true)
            } else {
                it.copy(outline = outline, isDrawing = false, showDrawAgainHint = false, selectedPointIndex = null)
            }
        }
    }

    private fun movePoint(index: Int, position: LatLong) {
        _state.update { state ->
            if (index !in state.outline.indices) return@update state
            state.copy(outline = state.outline.toMutableList().apply { set(index, position) }, selectedPointIndex = index)
        }
    }

    private fun removeSelectedPoint() {
        _state.update { state ->
            val outline = state.selectedPointIndex?.let { state.outline.withPointRemoved(it) } ?: return@update state
            state.copy(outline = outline, selectedPointIndex = null)
        }
    }

    /** Sends the whole list with this area saved in it; back to the list once the server has it. */
    private fun save() {
        val state = _state.value
        if (!state.canSave) return
        val area = NotificationArea(
            id = route.areaId ?: Uuid.random().toString(),
            name = state.name.trim().ifBlank { null },
            polygon = state.outline,
            enabled = state.enabled,
            features = state.features,
        )
        _state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val areas = settingsRepository.getNotificationAreasFlow().first()
            settingsRepository.setNotificationAreas(areas.withSaved(area))
                .reportErrorTo(errorChannel)
                .onSuccess { navigator.navigateBack() }
            _state.update { it.copy(isSaving = false) }
        }
    }
}
