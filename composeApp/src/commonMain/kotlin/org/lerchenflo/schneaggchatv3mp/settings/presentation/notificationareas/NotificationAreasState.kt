package org.lerchenflo.schneaggchatv3mp.settings.presentation.notificationareas

import androidx.compose.runtime.Stable
import org.lerchenflo.schneaggchatv3mp.settings.domain.AreaFeature
import org.lerchenflo.schneaggchatv3mp.settings.domain.AreaFeatureStatus
import org.lerchenflo.schneaggchatv3mp.settings.domain.NotificationArea
import org.lerchenflo.schneaggchatv3mp.settings.domain.NotificationAreaLimits
import org.lerchenflo.schneaggchatv3mp.settings.domain.statusFor

@Stable
data class NotificationAreasState(
    val areas: List<NotificationArea> = emptyList(),
    /** The global switches: off means no push of that feature, whatever the areas say. */
    val radarPushOn: Boolean = true,
    val eventPushOn: Boolean = true,
) {
    val canAddArea: Boolean get() = areas.size < NotificationAreaLimits.MAX_AREAS
    val radarStatus: AreaFeatureStatus get() = areas.statusFor(AreaFeature.RADAR)
    val eventsStatus: AreaFeatureStatus get() = areas.statusFor(AreaFeature.EVENTS)
}

sealed interface NotificationAreasAction {
    data object OnBackClick : NotificationAreasAction
    data object OnAddAreaClick : NotificationAreasAction
    data class OnEditAreaClick(val areaId: String) : NotificationAreasAction
    data class OnEnabledChange(val areaId: String, val enabled: Boolean) : NotificationAreasAction
    data class OnFeatureToggle(val areaId: String, val feature: AreaFeature) : NotificationAreasAction
    data class OnDeleteClick(val areaId: String) : NotificationAreasAction
    /** Opens the settings screen with [feature]'s global switch, when that switch is off. */
    data class OnPushSettingsClick(val feature: AreaFeature) : NotificationAreasAction
}
