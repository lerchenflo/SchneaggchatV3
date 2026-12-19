package org.lerchenflo.schneaggchatv3mp.settings.domain

import org.lerchenflo.schneaggchatv3mp.app.domain.isNewVersionHigher

/**
 * The cards of the privacy setup (`plans/PRIVACY_SETUP_PLAN.md`), in the order they show.
 * [mobileOnly] cards are hidden on desktop (no notification permission, no wake, no gallery).
 */
enum class PrivacySetupCard(val mobileOnly: Boolean = false) {
    INTRO,
    TAGS,
    LOCATION_SHARING,
    MAP_SIGHTING_PUSH,
    NOTIFICATION_AREAS,
    PROFILE_PIC_VISIBILITY,
    NOTIFICATIONS(mobileOnly = true),
    SAVE_RECEIVED_IMAGES(mobileOnly = true),
    FINISH,
}

/** An app version that added setup cards. */
data class PrivacySetupRevision(val version: String, val addedCards: Set<PrivacySetupCard>)

/**
 * Every version that added setup cards, oldest first. Adding a card later: a new
 * [PrivacySetupCard] and a new entry with the version it ships in, which brings the settings card
 * back for everyone who finished the setup before.
 */
val PRIVACY_SETUP_REVISIONS: List<PrivacySetupRevision> = listOf(
    PrivacySetupRevision(
        version = "3.1.0",
        addedCards = PrivacySetupCard.entries.toSet() - PrivacySetupCard.INTRO - PrivacySetupCard.FINISH,
    ),
)

/** The version stored when the user finishes the setup. */
val currentPrivacySetupVersion: String get() = PRIVACY_SETUP_REVISIONS.last().version

/**
 * True while the user has not finished the setup since its newest cards came ([seenVersion] = the
 * version stored when they last finished it on any device, null = never); the settings show its card
 * that long. A device with a newer app may have finished it at a version this build doesn't know.
 */
fun isPrivacySetupHighlighted(seenVersion: String?): Boolean =
    seenVersion == null || isNewVersionHigher(currentVersion = seenVersion, newVersion = currentPrivacySetupVersion)

/**
 * Cards added since the user last finished the setup, marked "New" inside it. Empty when they never
 * finished it (everything is new then, so nothing needs a mark) or when they saw the newest version.
 */
fun newPrivacySetupCardsSince(seenVersion: String?): Set<PrivacySetupCard> {
    val seenIndex = PRIVACY_SETUP_REVISIONS.indexOfFirst { it.version == seenVersion }
    if (seenIndex < 0) return emptySet()
    return PRIVACY_SETUP_REVISIONS.drop(seenIndex + 1).flatMapTo(mutableSetOf()) { it.addedCards }
}

/** The cards this device shows, in order. */
fun privacySetupCards(isMobile: Boolean): List<PrivacySetupCard> =
    PrivacySetupCard.entries.filter { isMobile || !it.mobileOnly }
