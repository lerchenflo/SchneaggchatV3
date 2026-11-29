package org.lerchenflo.schneaggchatv3mp.hobbies.domain

import org.lerchenflo.schneaggchatv3mp.settings.domain.LanguageSetting

/** A hobby's name in each language. Only [english] is always set; an admin fills the others later. */
data class HobbyNames(
    val english: String,
    val german: String?,
    val italian: String?,
    val vori: String?,
) {
    /**
     * Name for [language], falling back when it has no translation: Vori to German and then
     * English, German and Italian to English. Resolve [LanguageSetting.SYSTEM] before calling,
     * it gets English.
     */
    fun nameFor(language: LanguageSetting): String = when (language) {
        LanguageSetting.VORI -> vori ?: german ?: english
        LanguageSetting.GERMAN -> german ?: english
        LanguageSetting.ITALIAN -> italian ?: english
        LanguageSetting.ENGLISH, LanguageSetting.SYSTEM -> english
    }
}

/**
 * One entry of the server's hobby catalog: a category (no [parentId]) or a hobby below one.
 * Categories double as event types. [id] is opaque: an English slug for seeded entries, any
 * other string for hobbies users created.
 */
data class Hobby(
    val id: String,
    val parentId: String?,
    val names: HobbyNames,
    /** Categories only: offered in the hobby picker and filters. Null on hobbies. */
    val forHobbies: Boolean?,
    /** Categories only: offered as an event type. Null on hobbies. */
    val forEvents: Boolean?,
) {
    val isCategory: Boolean get() = parentId == null
}
