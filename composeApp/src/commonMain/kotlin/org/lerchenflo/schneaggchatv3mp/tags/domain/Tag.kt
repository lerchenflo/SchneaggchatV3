package org.lerchenflo.schneaggchatv3mp.tags.domain

import org.lerchenflo.schneaggchatv3mp.settings.domain.LanguageSetting
import org.lerchenflo.schneaggchatv3mp.settings.domain.ProfilePicVisibility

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

    /**
     * The German name to show next to the Vori one (user, 2026-12-15: there are several Vori words
     * for the same thing). Null in other languages and when both names are the same.
     */
    fun germanHintFor(language: LanguageSetting): String? =
        german?.takeIf { language == LanguageSetting.VORI && !it.equals(nameFor(language), ignoreCase = true) }

    /** The names a search in [language] looks at: the shown one, its German hint and English. */
    fun searchableNames(language: LanguageSetting): List<String> =
        listOfNotNull(nameFor(language), germanHintFor(language), english)
}

/**
 * One entry of the server's tag catalog: a group (= category, no [parentId], with its [group]
 * rules) or a tag below one. Groups double as event types. [id] is opaque: an English slug for
 * seeded entries, any other string for tags users created.
 */
data class Tag(
    val id: String,
    val parentId: String?,
    val names: TagNames,
    /** Groups only: their rules. Null on tags. */
    val group: TagGroupRules?,
) {
    val isCategory: Boolean get() = parentId == null
}

/** What a group's tags are about (user, 2026-12-03); the fixed kinds have their own screens. */
enum class TagGroupKind { NORMAL, RELATIONSHIP, LOOKING_FOR, GENDER }

/** Seed id of the relationship entry "Single": no partner can be linked to it. */
const val RELATIONSHIP_SINGLE_ID = "single"

/** How many tags of one group a user may have. */
enum class TagSelection { ONE, MANY }

/**
 * A group's rules, set by an admin (user, 2026-12-03). Relationship, looking for and gender are
 * fixed lists: no levels, no own tags, never for events.
 */
data class TagGroupRules(
    val kind: TagGroupKind,
    val selection: TagSelection,
    /** Tags here have a level (then required) or none at all. */
    val levels: Boolean,
    /** Users may add own tags here ("Add X"). */
    val userCreatable: Boolean,
    /** Who sees the group when the user hasn't chosen. */
    val defaultVisibility: ProfilePicVisibility,
    /** Offered on profiles, in the tag picker and in filters (not for event-only groups). */
    val forProfile: Boolean,
    /** Offered as an event type and for event tags. */
    val forEvents: Boolean,
)
