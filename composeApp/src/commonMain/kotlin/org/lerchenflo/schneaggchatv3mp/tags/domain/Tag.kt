package org.lerchenflo.schneaggchatv3mp.tags.domain

import org.lerchenflo.schneaggchatv3mp.settings.domain.LanguageSetting

/** A tag's name in each language. Only [english] is always set; an admin fills the others later. */
data class TagNames(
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
 * One entry of the server's tag catalog: a category (no [parentId]) or a tag below one.
 * Categories double as event types. [id] is opaque: an English slug for seeded entries, any
 * other string for tags users created.
 */
data class Tag(
    val id: String,
    val parentId: String?,
    val names: TagNames,
    /** Categories only: offered in the tag picker and filters. Null on tags. */
    val forTags: Boolean?,
    /** Categories only: offered as an event type. Null on tags. */
    val forEvents: Boolean?,
) {
    val isCategory: Boolean get() = parentId == null
}
