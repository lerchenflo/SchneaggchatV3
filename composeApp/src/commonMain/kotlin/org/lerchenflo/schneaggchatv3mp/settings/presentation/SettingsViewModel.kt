package org.lerchenflo.schneaggchatv3mp.settings.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import org.lerchenflo.schneaggchatv3mp.settings.domain.SettingsRepository
import org.lerchenflo.schneaggchatv3mp.settings.domain.isPrivacySetupHighlighted
import org.lerchenflo.schneaggchatv3mp.utilities.device.AppVersion

class SettingsViewModel(
    appVersion: AppVersion,
    settingsRepository: SettingsRepository,
): ViewModel() {

    // Shown in the version text at the bottom of the settings screen
    val versionName: String = appVersion.getVersionName()
    val versionCode: String = appVersion.getVersionCode()

    /** The user hasn't finished the privacy setup with its newest cards yet (D4): its entry card shows. */
    val isPrivacySetupHighlighted: StateFlow<Boolean> = settingsRepository.getPrivacySetupSeenVersionFlow()
        .map(::isPrivacySetupHighlighted)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
}
