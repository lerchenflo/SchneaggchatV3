package org.lerchenflo.schneaggchatv3mp.games.presentation.recap

import org.lerchenflo.schneaggchatv3mp.games.domain.BiggestEventUi
import org.lerchenflo.schneaggchatv3mp.games.domain.ChatHabitsRecapDto
import org.lerchenflo.schneaggchatv3mp.games.domain.ChatHabitsRecapUi
import org.lerchenflo.schneaggchatv3mp.games.domain.CommonHobbiesDto
import org.lerchenflo.schneaggchatv3mp.games.domain.CommonHobbiesUi
import org.lerchenflo.schneaggchatv3mp.games.domain.EmojiCountUi
import org.lerchenflo.schneaggchatv3mp.games.domain.EventsRecapDto
import org.lerchenflo.schneaggchatv3mp.games.domain.EventsRecapUi
import org.lerchenflo.schneaggchatv3mp.games.domain.FastestReaderUi
import org.lerchenflo.schneaggchatv3mp.games.domain.FavouriteCategoryUi
import org.lerchenflo.schneaggchatv3mp.games.domain.FeedbackRecapDto
import org.lerchenflo.schneaggchatv3mp.games.domain.FeedbackRecapUi
import org.lerchenflo.schneaggchatv3mp.games.domain.FeedbackTopEntryUi
import org.lerchenflo.schneaggchatv3mp.games.domain.FeedbackVotesUi
import org.lerchenflo.schneaggchatv3mp.games.domain.GlobalRecapDto
import org.lerchenflo.schneaggchatv3mp.games.domain.GlobalRecapUi
import org.lerchenflo.schneaggchatv3mp.games.domain.MonologueUi
import org.lerchenflo.schneaggchatv3mp.games.domain.NamedCountDto
import org.lerchenflo.schneaggchatv3mp.games.domain.NamedCountUi
import org.lerchenflo.schneaggchatv3mp.games.domain.StarterPartnerUi
import org.lerchenflo.schneaggchatv3mp.games.domain.TextCountDto
import org.lerchenflo.schneaggchatv3mp.games.domain.TextCountUi
import org.lerchenflo.schneaggchatv3mp.games.domain.WakeRecapDto
import org.lerchenflo.schneaggchatv3mp.games.domain.WakeRecapUi
import org.lerchenflo.schneaggchatv3mp.tags.domain.Tag
import org.lerchenflo.schneaggchatv3mp.utilities.format.millisToString

// Mappers from the /recap topics to their UI models (pure, no local data needed; topics with tags get the tag catalog passed in).

private const val RECAP_DATE_FORMAT = "dd.MM.yyyy"

fun TextCountDto.toUi(): TextCountUi = TextCountUi(text = text, count = count)

fun NamedCountDto.toUi(): NamedCountUi = NamedCountUi(name = name, group = group, count = count)

fun recapDate(millis: Long): String = millisToString(millis, RECAP_DATE_FORMAT)

fun FeedbackRecapDto.toUi(): FeedbackRecapUi = FeedbackRecapUi(
    bugsThisYear = bugsReportedThisYear,
    bugsAllTime = bugsReportedAllTime,
    ideasThisYear = featuresRequestedThisYear,
    ideasAllTime = featuresRequestedAllTime,
    ideasPlanned = myEntriesByStatus["PLANNED"] ?: 0L,
    ideasImplemented = myEntriesByStatus["IMPLEMENTED"] ?: 0L,
    bugsConfirmed = myEntriesByStatus["CONFIRMED"] ?: 0L,
    bugsFixed = myEntriesByStatus["FIXED"] ?: 0L,
    topEntry = topEntry?.let {
        FeedbackTopEntryUi(title = it.title, isBug = it.type == "BUG", status = it.status, upVotes = it.upVotes)
    },
    votesCast = votesCast.toVotesUi(),
    votesReceived = votesReceived.toVotesUi(),
    commentsThisYear = commentsWrittenThisYear,
    commentsAllTime = commentsWrittenAllTime,
    devRepliesThisYear = devRepliesReceivedThisYear,
    devRepliesAllTime = devRepliesReceivedAllTime,
)

private fun Map<String, Long>.toVotesUi(): FeedbackVotesUi = FeedbackVotesUi(
    up = this["UP"] ?: 0L,
    down = this["DOWN"] ?: 0L,
    didntKnow = this["DIDNT_KNOW"] ?: 0L,
    notNeeded = this["NOT_NEEDED"] ?: 0L,
)

fun ChatHabitsRecapDto.toUi(): ChatHabitsRecapUi = ChatHabitsRecapUi(
    medianReadMillis = medianReadMillis,
    medianReplyMillis = medianReplyMillis,
    fastestReader = fastestReader?.let { FastestReaderUi(name = it.name, medianMillis = it.medianMillis) },
    longestMonologue = longestMonologue?.let {
        MonologueUi(messageCount = it.messageCount, partnerName = it.partnerName, startedAtFormatted = recapDate(it.startedAt))
    },
    conversations = conversations,
    conversationsStartedByMe = conversationsStartedByMe,
    starterPerPartner = starterPerPartner
        .filter { it.conversations > 0 }
        .map { StarterPartnerUi(name = it.name, conversations = it.conversations, startedByMe = it.startedByMe) },
    topOpener = topOpener?.toUi(),
    topEmojiTyped = topEmojiTyped.take(5).map { EmojiCountUi(it.emoji, it.count) },
)

fun WakeRecapDto.toUi(): WakeRecapUi = WakeRecapUi(
    sentThisYear = wakesSentThisYear,
    sentAllTime = wakesSentAllTime,
    mostWoken = mostWoken?.toUi(),
    topReason = topReason?.toUi(),
    receivedThisYear = wakesReceivedThisYear,
    receivedAllTime = wakesReceivedAllTime,
    topWaker = topWaker?.toUi(),
    groupWakesThisYear = groupWakesThisYear,
)

/** A favourite category that is not in [catalog] (deleted, or not synced yet) is left out. */
fun EventsRecapDto.toUi(catalog: List<Tag>): EventsRecapUi = EventsRecapUi(
    createdThisYear = eventsCreatedThisYear,
    createdAllTime = eventsCreatedAllTime,
    joinedThisYear = eventsJoinedThisYear,
    joinedAllTime = eventsJoinedAllTime,
    biggestEvent = biggestEvent?.let {
        BiggestEventUi(title = it.title, goingCount = it.goingCount, dateFormatted = recapDate(it.startDate))
    },
    topBuddy = topBuddy?.toUi(),
    favouriteCategory = favouriteCategory?.let { favourite ->
        catalog.firstOrNull { it.id == favourite.categoryId }
            ?.let { FavouriteCategoryUi(names = it.names, count = favourite.count) }
    },
    guestsThisYear = guestsThisYear,
)

/** [CommonHobbiesUi.count] stays the server's number, also when [catalog] misses some of the tags. */
fun CommonHobbiesDto.toUi(catalog: List<Tag>): CommonHobbiesUi = CommonHobbiesUi(
    friendName = name,
    count = count,
    tagNames = tagIds.mapNotNull { tagId -> catalog.firstOrNull { it.id == tagId }?.names },
)

fun GlobalRecapDto.toUi(): GlobalRecapUi = GlobalRecapUi(
    newUsersThisYear = newUsersThisYear,
    newUsersLastYear = newUsersLastYear,
    growthPercent = newUsersGrowthPercent,
)
