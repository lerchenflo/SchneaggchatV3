package org.lerchenflo.schneaggchatv3mp.utilities.device

import kotlinx.coroutines.flow.Flow
import org.lerchenflo.schneaggchatv3mp.datasource.preferences.Preferencemanager
import org.lerchenflo.schneaggchatv3mp.settings.domain.LanguageSetting

class LanguageService(
    private val preferenceManager: Preferencemanager,
    private val languageManager: LanguageManager
) {
    
    /**
     * Get the current language setting as a Flow
     */
    fun getCurrentLanguageFlow(): Flow<LanguageSetting> {
        return preferenceManager.getLanguageFlow()
    }
    
    /**
     * Get the current language setting (one-time read)
     */
    suspend fun getCurrentLanguage(): LanguageSetting {
        return preferenceManager.getLanguageSetting()
    }

    fun getSystemLanguage(): String {
        return languageManager.getSystemLanguage()
    }

    /**
     * Resolves the system's current language string (e.g. "DE", "EN")
     * into a LanguageSetting.
     */
    fun getSystemLanguageSetting(): LanguageSetting {
        return LanguageSetting.fromIsoCode(getSystemLanguage())
    }

    /**
     * The language the app's texts actually show (never [LanguageSetting.SYSTEM]): the saved
     * setting, or the system language when it follows the system. Composables use
     * [org.lerchenflo.schneaggchatv3mp.sharedUi.text.currentAppLanguage].
     */
    suspend fun getAppLanguage(): LanguageSetting {
        return getCurrentLanguage().resolve(systemLanguageTag = getSystemLanguage())
    }
    
    /**
     * Apply a new language setting
     * This will save the preference and apply the platform-specific language changes
     */
    suspend fun applyLanguage(language: LanguageSetting) {
        languageManager.applyLanguage(language)
    }

}

interface LanguageManager {
    suspend fun applyLanguage(language: LanguageSetting)

    fun getSystemLanguage(): String

}
