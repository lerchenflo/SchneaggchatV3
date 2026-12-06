package org.lerchenflo.schneaggchatv3mp.settings.presentation.notificationareas

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.lerchenflo.schneaggchatv3mp.app.ApplicationScope
import org.lerchenflo.schneaggchatv3mp.app.domain.ErrorChannel
import org.lerchenflo.schneaggchatv3mp.app.domain.onSuccess
import org.lerchenflo.schneaggchatv3mp.app.domain.reportErrorTo
import org.lerchenflo.schneaggchatv3mp.app.launchOnMain
import org.lerchenflo.schneaggchatv3mp.app.navigation.Navigator
import org.lerchenflo.schneaggchatv3mp.app.navigation.Route
import org.lerchenflo.schneaggchatv3mp.settings.domain.AreaFeature
import org.lerchenflo.schneaggchatv3mp.settings.domain.NotificationArea
import org.lerchenflo.schneaggchatv3mp.settings.domain.NotificationAreaLimits
import org.lerchenflo.schneaggchatv3mp.settings.domain.PublicEventPush
import org.lerchenflo.schneaggchatv3mp.settings.domain.SettingsRepository
import org.lerchenflo.schneaggchatv3mp.settings.domain.withFeatureToggled
import org.lerchenflo.schneaggchatv3mp.utilities.ui.SnackbarManager
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.notification_areas_deleted
import schneaggchatv3mp.composeapp.generated.resources.undo

class NotificationAreasViewModel(
    private val settingsRepository: SettingsRepository,
    private val errorChannel: ErrorChannel,
    private val navigator: Navigator,
    private val applicationScope: ApplicationScope,
) : ViewModel() {

    private val _state = MutableStateFlow(NotificationAreasState())
    val state = _state.asStateFlow()

    /** Saves not answered yet: while one runs, the list shown is ahead of the stored one. */
    private var savesInFlight = 0

    init {
        observeAreas()
        observeGlobalPushes()
    }

    fun onAction(action: NotificationAreasAction) {
        when (action) {
            NotificationAreasAction.OnBackClick -> viewModelScope.launch { navigator.navigateBack() }
            is NotificationAreasAction.OnPushSettingsClick -> openPushSettings(action.feature)
            NotificationAreasAction.OnAddAreaClick -> openEditor(areaId = null)
            is NotificationAreasAction.OnEditAreaClick -> openEditor(action.areaId)
            is NotificationAreasAction.OnEnabledChange -> updateArea(action.areaId) { it.copy(enabled = action.enabled) }
            is NotificationAreasAction.OnFeatureToggle -> updateArea(action.areaId) { it.withFeatureToggled(action.feature) }
            is NotificationAreasAction.OnDeleteClick -> deleteArea(action.areaId)
        }
    }

    private fun openEditor(areaId: String?) {
        viewModelScope.launch { navigator.navigate(Route.NotificationAreaEditor(areaId)) }
    }

    /**
     * The radar switch lives in the Schneaggmap settings, the event push choice in the notification
     * settings. An older copy of that screen leaves the back stack, so the two never pile up.
     */
    private fun openPushSettings(feature: AreaFeature) {
        val route = when (feature) {
            AreaFeature.RADAR -> Route.SchneaggmapSettings
            AreaFeature.EVENTS -> Route.NotificationSettings
        }
        viewModelScope.launch {
            navigator.navigate(route, Navigator.NavigationOptions(removeAllScreensByClass = listOf(route::class)))
        }
    }

    private fun observeAreas() {
        settingsRepository.getNotificationAreasFlow()
            .onEach { areas -> if (savesInFlight == 0) _state.update { it.copy(areas = areas) } }
            .launchIn(viewModelScope)
    }

    private fun observeGlobalPushes() {
        combine(
            settingsRepository.getMapSightingPushFlow(),
            settingsRepository.getPublicEventPushFlow(),
        ) { radarPushOn, eventPush -> radarPushOn to (eventPush != PublicEventPush.OFF) }
            .onEach { (radarPushOn, eventPushOn) -> _state.update { it.copy(radarPushOn = radarPushOn, eventPushOn = eventPushOn) } }
            .launchIn(viewModelScope)
    }

    private fun updateArea(areaId: String, change: (NotificationArea) -> NotificationArea) {
        save(_state.value.areas.map { if (it.id == areaId) change(it) else it })
    }

    private fun deleteArea(areaId: String) {
        val areas = _state.value.areas
        val index = areas.indexOfFirst { it.id == areaId }
        if (index < 0) return
        val deleted = areas[index]
        save(areas - deleted) {
            SnackbarManager.showMessage(
                message = getString(Res.string.notification_areas_deleted),
                action = SnackbarManager.SnackbarAction(label = getString(Res.string.undo)) { restore(deleted, index) },
            )
        }
    }

    /**
     * Shows [areas] at once and saves the full list. Saves run one after another (repository lock)
     * and each carries every change before it, so the last one wins. After the last answer the
     * stored list is shown again: a failed save so goes back, with its error.
     */
    private fun save(areas: List<NotificationArea>, onSaved: suspend () -> Unit = {}) {
        _state.update { it.copy(areas = areas) }
        savesInFlight++
        viewModelScope.launch {
            val result = settingsRepository.setNotificationAreas(areas)
            savesInFlight--
            result.reportErrorTo(errorChannel).onSuccess { onSaved() }
            if (savesInFlight == 0) {
                val stored = settingsRepository.getNotificationAreasFlow().first()
                _state.update { it.copy(areas = stored) }
            }
        }
    }

    /** Undo of a delete: puts the area back at its place. The screen may be gone by then, so app scope. */
    private fun restore(area: NotificationArea, index: Int) {
        applicationScope.launchOnMain {
            val areas = settingsRepository.getNotificationAreasFlow().first()
            if (areas.any { it.id == area.id } || areas.size >= NotificationAreaLimits.MAX_AREAS) return@launchOnMain
            val restored = areas.toMutableList().apply { add(index.coerceAtMost(size), area) }
            settingsRepository.setNotificationAreas(restored).reportErrorTo(errorChannel)
        }
    }
}
