package org.lerchenflo.schneaggchatv3mp.settings.presentation.notificationareas

import androidx.compose.runtime.Stable
import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.LatLong
import org.lerchenflo.schneaggchatv3mp.settings.domain.AreaFeature
import org.lerchenflo.schneaggchatv3mp.settings.domain.MapStyleSetting
import org.lerchenflo.schneaggchatv3mp.settings.domain.NotificationAreaLimits
import org.lerchenflo.schneaggchatv3mp.settings.domain.withPointRemoved

@Stable
data class NotificationAreaEditorState(
    val isNew: Boolean = true,
    val isLoading: Boolean = true,
    val mapStyle: MapStyleSetting? = null,
    val locationPermissionGranted: Boolean = false,
    /** The simplified outline, closed implicitly; empty until drawn. */
    val outline: List<LatLong> = emptyList(),
    /** The next finger stroke draws the outline; the map does not move meanwhile. */
    val isDrawing: Boolean = false,
    /** The last stroke made no area (too small, or a line): draw again. */
    val showDrawAgainHint: Boolean = false,
    val selectedPointIndex: Int? = null,
    val name: String = "",
    val features: Set<AreaFeature> = AreaFeature.entries.toSet(),
    /** Kept from the edited area; a new one starts on. */
    val enabled: Boolean = true,
    val isSaving: Boolean = false,
    /** An edited area's outline the camera fits to once, after loading. */
    val cameraFit: List<LatLong>? = null,
) {
    val hasOutline: Boolean get() = outline.size >= NotificationAreaLimits.MIN_POINTS
    val canSave: Boolean get() = hasOutline && !isDrawing && !isSaving
    val canRemoveSelectedPoint: Boolean
        get() = selectedPointIndex?.let { outline.withPointRemoved(it) } != null
}

sealed interface NotificationAreaEditorAction {
    data object OnBackClick : NotificationAreaEditorAction
    /** Start drawing (again): the next stroke replaces the outline. */
    data object OnDrawClick : NotificationAreaEditorAction
    data object OnDrawCancel : NotificationAreaEditorAction
    /** One finger stroke, as drawn; the ViewModel simplifies it. */
    data class OnOutlineDrawn(val points: List<LatLong>) : NotificationAreaEditorAction
    data class OnPointSelect(val index: Int) : NotificationAreaEditorAction
    data class OnPointMove(val index: Int, val position: LatLong) : NotificationAreaEditorAction
    data object OnRemovePointClick : NotificationAreaEditorAction
    data class OnNameChange(val name: String) : NotificationAreaEditorAction
    data class OnFeatureToggle(val feature: AreaFeature) : NotificationAreaEditorAction
    data object OnSaveClick : NotificationAreaEditorAction
    data object OnCameraFitHandled : NotificationAreaEditorAction
}
