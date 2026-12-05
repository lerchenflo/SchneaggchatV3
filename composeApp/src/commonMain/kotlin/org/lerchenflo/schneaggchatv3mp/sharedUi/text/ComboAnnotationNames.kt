package org.lerchenflo.schneaggchatv3mp.sharedUi.text

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import org.lerchenflo.schneaggchatv3mp.app.ApplicationScope
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentityName
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentityRepository
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserRepository
import org.lerchenflo.schneaggchatv3mp.chat.domain.observeOwnTagIds
import org.lerchenflo.schneaggchatv3mp.events.domain.EventRepository
import org.lerchenflo.schneaggchatv3mp.feedback.domain.FeedbackRepository
import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.MapRepository
import org.lerchenflo.schneaggchatv3mp.tags.domain.Tag
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagGroupKind
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagRepository

/** How long the tables stay collected after the last text using them is gone (e.g. rotation). */
private const val STOP_TIMEOUT_MILLIS = 5_000L

/**
 * Names the inline annotations of [ComboText] resolve to (entity id -> name), kept once for the
 * whole app. Every text bubble and chat row reads them, so collecting the tables per text would
 * rebuild every visible text on each write - the users table changes with every presence update.
 * Each map only emits when a name actually changes.
 */
class ComboAnnotationNames(
    mapRepository: MapRepository,
    private val userIdentityRepository: UserIdentityRepository,
    userRepository: UserRepository,
    eventRepository: EventRepository,
    feedbackRepository: FeedbackRepository,
    tagRepository: TagRepository,
    applicationScope: ApplicationScope,
) {
    val locationNames: StateFlow<Map<String, String>> = mapRepository.getAllMapEntriesFlow()
        .map { entries -> entries.associate { it.id to it.name } }
        .shareNames(applicationScope)

    /** Every user this device knows, through the one name path (own nickname first). */
    val userNames: StateFlow<Map<String, UserIdentityName>> = userIdentityRepository.observeKnownNames()
        .distinctUntilChanged()
        .stateIn(applicationScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyMap())

    /** Friends come right after the screen's own context in the `@` suggestions. */
    val friendIds: StateFlow<Set<String>> = userRepository.getFriendsFlow(searchTerm = "")
        .map { friends -> friends.mapTo(mutableSetOf()) { it.id } }
        .distinctUntilChanged()
        .stateIn(applicationScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptySet())

    /** The own tags: a `@tag` mention of one of them is highlighted like the own name. */
    val ownTagIds: StateFlow<Set<String>> = userRepository.observeOwnTagIds(SessionCache.ownUserIdFlow)
        .stateIn(applicationScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptySet())

    /** Mentioned users this device has no name for: looked up in the background, then [userNames] has them. */
    fun lookUpUsers(userIds: Set<String>) = userIdentityRepository.prefetch(userIds)

    val eventNames: StateFlow<Map<String, String>> = eventRepository.getAllEventsFlow()
        .map { events -> events.associate { it.id to it.title } }
        .shareNames(applicationScope)

    /** Features and bugs of the feedback board (the global sync keeps the whole board stored). */
    val feedbackNames: StateFlow<Map<String, String>> = feedbackRepository.getEntriesFlow()
        .map { entries -> entries.associate { it.id to it.title } }
        .shareNames(applicationScope)

    /**
     * Tags that can be mentioned (`@tag`): single tags of normal groups, like the event tags (no
     * categories, never relationship, gender or looking for).
     */
    val mentionableTags: StateFlow<List<Tag>> = tagRepository.getAllTagsFlow()
        .map { tags ->
            val kindOfGroup = tags.filter { it.isCategory }.associate { it.id to (it.group?.kind ?: TagGroupKind.NORMAL) }
            tags.filter { !it.isCategory && kindOfGroup[it.parentId] == TagGroupKind.NORMAL }
        }
        .distinctUntilChanged()
        .stateIn(applicationScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    private fun Flow<Map<String, String>>.shareNames(scope: ApplicationScope): StateFlow<Map<String, String>> =
        distinctUntilChanged()
            .stateIn(scope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyMap())
}
