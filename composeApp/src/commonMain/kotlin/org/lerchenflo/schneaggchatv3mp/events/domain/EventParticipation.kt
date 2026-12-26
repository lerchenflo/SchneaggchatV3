package org.lerchenflo.schneaggchatv3mp.events.domain

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.QuestionMark
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.serialization.Serializable
import org.jetbrains.compose.resources.StringResource
import org.lerchenflo.schneaggchatv3mp.chat.domain.Chat
import org.lerchenflo.schneaggchatv3mp.chat.domain.MembershipState
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.event_participation_accepted
import schneaggchatv3mp.composeapp.generated.resources.event_participation_dismissed
import schneaggchatv3mp.composeapp.generated.resources.event_participation_maybe
import schneaggchatv3mp.composeapp.generated.resources.event_participation_seen
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days

@Serializable
enum class EventParticipationStatus {
    SEEN,
    ACCEPTED,
    /** Not decided yet; the answer wall asks again shortly before the sign-up deadline or start ([maybeEndsAt]). */
    MAYBE,
    DISMISSED,
}

/** A Maybe invite comes back to the answer wall this long before the sign-up deadline or start, for the final answer (user, 2026-12-11/12). */
val MAYBE_COMES_BACK_BEFORE_START: Duration = 2.days

/**
 * How one user responded to an event. At most one entry per user in [Event.participations];
 * [updatedAt] is always the server's timestamp.
 */
@Serializable
data class EventParticipation(
    val userId: String,
    val status: EventParticipationStatus,
    val updatedAt: Long,
)

fun Event.participationOf(userId: String): EventParticipation? =
    participations.firstOrNull { it.userId == userId }

/**
 * Lays [ownUserId]'s answer that still waits for the connection over the server's state, so every
 * screen shows it at once. Opening the event never hides an answer the server already has.
 * A waiting join ([joinsGroup]) counts as joined, see [isJoinedBy].
 */
fun Event.withWaitingAnswer(ownUserId: String, status: EventParticipationStatus, answeredAt: Long, joinsGroup: Boolean): Event {
    if (status == EventParticipationStatus.SEEN && participationOf(ownUserId) != null) return this
    return copy(
        participations = participations.filterNot { it.userId == ownUserId } +
            EventParticipation(userId = ownUserId, status = status, updatedAt = answeredAt),
        ownJoinWaiting = joinsGroup,
    )
}

/** True while [userId] has not opened this event yet. The creator never counts as unseen. */
fun Event.isUnseenBy(userId: String): Boolean =
    creatorId != userId && participationOf(userId) == null



/**
 * Everyone going, creator included. The creator is added unconditionally because events created
 * before participations existed carry no entry for them, and a creator can not un-accept their own
 * event anyway.
 */
fun Event.goingUserIds(): List<String> =
    (listOf(creatorId) + participations.filter { it.status == EventParticipationStatus.ACCEPTED }.map { it.userId })
        .distinct()

/**
 * True when [Event.maxUsers] is reached and [userId] is not going yet, so joining would fail. Same
 * count as the server: for an event with a group it counts the group members, which joining and
 * accepting keep in step with the going users.
 */
fun Event.isFullFor(userId: String?): Boolean {
    val max = maxUsers ?: return false
    val going = goingUserIds()
    return userId !in going && going.size >= max
}

/**
 * The creator counts as going whatever their stored entry says - see [goingUserIds] - so the other
 * buckets never list them, or they would show up twice.
 */
fun Event.userIdsWithStatus(status: EventParticipationStatus): List<String> =
    participations.filter { it.status == status && it.userId != creatorId }.map { it.userId }

/** Every user the event shows a name or picture for: the creator, the invited users and everyone who answered. */
fun Event.shownUserIds(): Set<String> =
    (listOf(creatorId) + invitedUsers + participations.map { it.userId }).toSet()

/**
 * Who gets an invite when [creatorId] picks this whole group: every member, friend or not (user,
 * 2026-12-26). Never the creator, and nobody they blocked.
 */
fun Chat.invitableMemberIds(creatorId: String, blockedUserIds: Set<String>): Set<String> =
    members.mapTo(mutableSetOf()) { it.userId } - creatorId - blockedUserIds

/** Invited users who have not responded at all yet - not even opened the event. Never the creator. */
fun Event.unansweredUserIds(): List<String> =
    invitedUsers.filter { it != creatorId && participationOf(it) == null }.distinct()

/**
 * True while [userId] still owes an answer to their invite (answer wall): invited, not the creator,
 * neither going nor not interested - opening the event is no answer - and not full for them, since
 * joining would fail; it comes back when a spot frees up. A Maybe counts as answered until
 * [maybeEndsAt]; after the sign-up deadline nobody can join anymore. The caller drops ended events.
 */
fun Event.needsAnswerFrom(userId: String, nowMillis: Long): Boolean {
    return !(creatorId == userId || userId !in invitedUsers || isSignupClosed(nowMillis) || isFullFor(userId)) && when (statusOf(userId)) {
        EventParticipationStatus.ACCEPTED, EventParticipationStatus.DISMISSED -> false
        EventParticipationStatus.MAYBE -> !canAnswerMaybe(nowMillis)
        EventParticipationStatus.SEEN, null -> true
    }
}

/**
 * From this moment a Maybe counts as unanswered again, and Maybe is no longer offered: 2 days before
 * the sign-up deadline, where Maybes are resolved, or before the start without one.
 */
fun Event.maybeEndsAt(): Long = (signupDeadline ?: startDate) - MAYBE_COMES_BACK_BEFORE_START.inWholeMilliseconds

fun Event.canAnswerMaybe(nowMillis: Long): Boolean = nowMillis < maybeEndsAt()

/**
 * True when [ownUserId] is an active member of the event's group chat. Group membership - not the
 * participation status - decides "joined": a user can accept a group event without joining its
 * chat, and a legacy member has no entry. A join that waits for the connection counts too.
 */
fun Event.isJoinedBy(ownUserId: String?, chats: List<Chat>): Boolean {
    if (ownJoinWaiting) return true
    if (chatId == null || ownUserId == null) return false
    val chat = chats.firstOrNull { it.id == chatId } ?: return false
    return chat.membershipState == MembershipState.ACTIVE && chat.members.any { it.userId == ownUserId }
}

/** True once sign-up is over: nobody can join or say Maybe anymore, and only people going still see the event. */
fun Event.isSignupClosed(nowMillis: Long): Boolean = signupDeadline != null && signupDeadline <= nowMillis

/**
 * After the sign-up deadline only the creator and the people going see the event (the server removes it
 * for the rest). A Maybe keeps it until the server resolved them, up to a minute later, so it does not
 * vanish and come back for those who get a spot.
 */
fun Event.isVisibleTo(userId: String?, nowMillis: Long): Boolean {
    if (!isSignupClosed(nowMillis)) return true
    val status = userId?.let { statusOf(it) }
    return status == EventParticipationStatus.ACCEPTED || status == EventParticipationStatus.MAYBE
}

/** Own status as the UI should read it, with the creator's permanent ACCEPTED applied. */
fun Event.statusOf(userId: String): EventParticipationStatus? =
    if (creatorId == userId) EventParticipationStatus.ACCEPTED else participationOf(userId)?.status

fun EventParticipationStatus.icon(): ImageVector = when (this) {
    EventParticipationStatus.SEEN -> Icons.Default.Visibility
    EventParticipationStatus.ACCEPTED -> Icons.Default.CheckCircle
    EventParticipationStatus.MAYBE -> Icons.Default.QuestionMark
    EventParticipationStatus.DISMISSED -> Icons.Default.RemoveCircleOutline
}

fun EventParticipationStatus.labelRes(): StringResource = when (this) {
    EventParticipationStatus.SEEN -> Res.string.event_participation_seen
    EventParticipationStatus.ACCEPTED -> Res.string.event_participation_accepted
    EventParticipationStatus.MAYBE -> Res.string.event_participation_maybe
    EventParticipationStatus.DISMISSED -> Res.string.event_participation_dismissed
}
