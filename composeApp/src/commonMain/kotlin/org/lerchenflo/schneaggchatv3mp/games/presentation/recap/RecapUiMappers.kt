package org.lerchenflo.schneaggchatv3mp.games.presentation.recap

import org.lerchenflo.schneaggchatv3mp.games.domain.Recap
import org.lerchenflo.schneaggchatv3mp.games.domain.RecapChatHabits
import org.lerchenflo.schneaggchatv3mp.games.domain.RecapCommonHobbies
import org.lerchenflo.schneaggchatv3mp.games.domain.RecapEvents
import org.lerchenflo.schneaggchatv3mp.games.domain.RecapFeedback
import org.lerchenflo.schneaggchatv3mp.games.domain.RecapGlobal
import org.lerchenflo.schneaggchatv3mp.games.domain.RecapNamedCount
import org.lerchenflo.schneaggchatv3mp.games.domain.RecapTextCount
import org.lerchenflo.schneaggchatv3mp.games.domain.RecapWake
import org.lerchenflo.schneaggchatv3mp.games.domain.earnedBadges
import org.lerchenflo.schneaggchatv3mp.tags.domain.Tag
import org.lerchenflo.schneaggchatv3mp.utilities.format.iso8601DateFormatter
import org.lerchenflo.schneaggchatv3mp.utilities.format.millisToString
import org.lerchenflo.schneaggchatv3mp.utilities.ui.UiText
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.month_april
import schneaggchatv3mp.composeapp.generated.resources.month_august
import schneaggchatv3mp.composeapp.generated.resources.month_december
import schneaggchatv3mp.composeapp.generated.resources.month_february
import schneaggchatv3mp.composeapp.generated.resources.month_january
import schneaggchatv3mp.composeapp.generated.resources.month_july
import schneaggchatv3mp.composeapp.generated.resources.month_june
import schneaggchatv3mp.composeapp.generated.resources.month_march
import schneaggchatv3mp.composeapp.generated.resources.month_may
import schneaggchatv3mp.composeapp.generated.resources.month_november
import schneaggchatv3mp.composeapp.generated.resources.month_october
import schneaggchatv3mp.composeapp.generated.resources.month_september
import schneaggchatv3mp.composeapp.generated.resources.recap_type_audio
import schneaggchatv3mp.composeapp.generated.resources.recap_type_image
import schneaggchatv3mp.composeapp.generated.resources.recap_type_poll
import schneaggchatv3mp.composeapp.generated.resources.recap_type_text
import kotlin.math.roundToInt

// Mappers from the recap to its UI models (pure: local data like pictures and the tag catalog is passed in).

private const val RECAP_DATE_FORMAT = "dd.MM.yyyy"

/**
 * The whole recap for the pages. [profilePicturePaths] holds the local picture file by the id of a top
 * partner (user or group), [tagCatalog] the names of hobbies and event categories.
 */
fun Recap.toRecapUi(profilePicturePaths: Map<String, String>, tagCatalog: List<Tag>): RecapUi {
    val partners = topPartners.map { partner ->
        RecapPartnerUi(
            name = partner.name,
            group = partner.group,
            messagesExchanged = partner.messagesExchanged,
            messagesFromMe = partner.messagesFromMe,
            messagesFromThem = partner.messagesFromThem,
            profilePictureFilePath = profilePicturePaths[partner.id] ?: ""
        )
    }

    val monthCounts = (1..12).map { month ->
        MonthCountUi(
            month = month,
            monthName = monthName(month),
            count = messaging.perMonth.find { it.month == month }?.count ?: 0L
        )
    }

    val usageMonths = (1..12).map { month ->
        MonthCountUi(
            month = month,
            monthName = monthName(month),
            count = (usageTime.perMonth.find { it.month == month }?.millis ?: 0L) / 60_000L
        )
    }

    return RecapUi(
        year = year,
        username = account.username,
        memberSinceFormatted = millisToString(account.memberSince, "dd.MM.yyyy"),
        accountAgeDays = account.accountAgeDays,
        loginCountThisYear = account.loginCountThisYear,
        friendRequestsSentThisYear = account.friendRequestsSentThisYear,

        messagesSent = messaging.messagesSentThisYear,
        messagesReceived = messaging.messagesReceivedThisYear,
        messagesSentAllTime = messaging.messagesSentAllTime,
        messagesReceivedAllTime = messaging.messagesReceivedAllTime,
        sentByType = messaging.sentByType.entries
            .sortedByDescending { it.value }
            .mapNotNull { (type, count) ->
                messageTypeLabel(type)?.let { MessageTypeCountUi(it, count) }
            },
        charactersTyped = messaging.totalCharactersTypedThisYear,
        wordsTyped = messaging.totalWordsTypedThisYear,
        averageMessageLength = messaging.averageMessageLength.roundToInt(),
        longestMessage = messaging.longestMessage?.let {
            LongestMessageUi(
                preview = it.content.take(120),
                length = it.length,
                toName = it.toName
            )
        },
        // Server sends ISO yyyy-MM-dd; fall back to the raw value if it ever fails to parse
        busiestDayFormatted = messaging.busiestDay?.date?.let { iso ->
            iso8601DateFormatter(iso).ifEmpty { iso }
        },
        busiestDayCount = messaging.busiestDay?.count ?: 0L,
        busiestHourOfDay = messaging.busiestHourOfDay,
        mostActiveMonth = messaging.mostActiveMonth?.let { peak ->
            MonthCountUi(peak.month, monthName(peak.month), peak.count)
        },
        perMonth = monthCounts,
        longestStreakDays = messaging.longestStreakDays,
        firstMessageEverFormatted = messaging.firstMessageEverAt?.let {
            millisToString(it, "dd.MM.yyyy")
        },

        reactionsGiven = reactions.reactionsGivenThisYear,
        reactionsReceived = reactions.reactionsReceivedThisYear,
        topEmojiGiven = reactions.topEmojiGiven.take(5).map { EmojiCountUi(it.emoji, it.count) },
        topEmojiReceived = reactions.topEmojiReceived.take(5).map { EmojiCountUi(it.emoji, it.count) },
        mostReactedMessage = reactions.mostReactedMessage?.let {
            MostReactedMessageUi(preview = it.content.take(120), reactionCount = it.reactionCount)
        },

        pollsCreated = polls.pollsCreated,
        pollVotesCast = polls.pollVotesCast,

        friendsCount = social.friendsCount,
        newFriendsThisYear = social.newFriendsThisYear,

        topPartners = partners,

        leaderboardTop = globalLeaderboard.top.take(5).map {
            RankedRowUi(
                rank = it.rank,
                username = it.username,
                count = it.messageCount,
                isMe = it.userId == account.userId
            )
        },
        myRank = globalLeaderboard.myRank,
        myLeaderboardMessageCount = globalLeaderboard.myMessageCount,

        groupsMemberOf = groups.memberOfCount,
        groupsCreated = groups.createdCount,
        mostActiveGroup = groups.mostActiveGroup?.let {
            GroupActivityUi(name = it.groupName, messageCount = it.messageCount)
        },

        mapEntriesCreated = map.entriesCreatedThisYear,
        mapEntriesEdited = map.entriesEditedThisYear,
        mapEntriesCreatedAllTime = map.entriesCreatedAllTime,
        mapLeaderboardTop = map.leaderboard.top.take(5).map {
            RankedRowUi(
                rank = it.rank,
                username = it.username,
                count = it.contributionCount,
                isMe = it.userId == account.userId
            )
        },
        myMapRank = map.leaderboard.myRank,
        myMapContributions = map.leaderboard.myContributionCount,

        gamesLeaderboardTop = gamesLeaderboard.top.take(5).map {
            RankedRowUi(
                rank = it.rank,
                username = it.username,
                count = it.points,
                isMe = it.userId == account.userId
            )
        },
        myGamesRank = gamesLeaderboard.myRank,
        myGamesPoints = gamesLeaderboard.myPoints,
        myGamesPlayed = gamesLeaderboard.myGamesPlayed,

        betaTesterRows = betaTester.all.map {
            RankedRowUi(
                rank = it.rank,
                username = it.username,
                count = it.exceptionCount,
                isMe = it.userId == account.userId
            )
        },
        myBetaTesterRank = betaTester.myRank,
        myExceptionCount = betaTester.myExceptionCount,
        myTopException = betaTester.myTopException?.toUi(),
        myTopEndpoint = betaTester.myTopEndpoint?.toUi(),
        myFirstExceptionFormatted = betaTester.myFirstExceptionAt?.let { recapDate(it) },
        myPushFailuresThisYear = betaTester.myPushFailuresThisYear,
        myPushFailuresAllTime = betaTester.myPushFailuresAllTime,

        passwordResetEmailsSentThisYear = passwordResets.passwordResetEmailsSentThisYear,
        passwordResetEmailsSentAllTime = passwordResets.passwordResetEmailsSentAllTime,
        failedLoginsThisYear = passwordResets.failedLoginsThisYear,
        failedLoginsAllTime = passwordResets.failedLoginsAllTime,

        usageMillisThisYear = usageTime.totalMillisThisYear,
        usageSessionCount = usageTime.sessionCountThisYear,
        usageAverageSessionMillis = usageTime.averageSessionMillis,
        usageLongestSessionMillis = usageTime.longestSessionMillis,
        usageBusiestDayFormatted = usageTime.busiestDay?.date?.let { iso ->
            iso8601DateFormatter(iso).ifEmpty { iso }
        },
        usageBusiestDayMillis = usageTime.busiestDay?.millis ?: 0L,
        usageBusiestHourOfDay = usageTime.busiestHourOfDay,
        usagePerMonth = usageMonths,
        usagePeakMonth = usageMonths.filter { it.count > 0 }.maxByOrNull { it.count },
        usageTrackingSinceMonth = usageTime.trackingSince?.let { monthName(millisToString(it, "MM").toInt()) },
        usageTrackingSinceYear = usageTime.trackingSince?.let { millisToString(it, "yyyy").toInt() },

        feedback = feedback.toUi(),
        chatHabits = chatHabits.toUi(),
        wakes = wakes.toUi(),
        events = events.toUi(tagCatalog),
        commonHobbies = commonHobbies.map { it.toUi(tagCatalog) },
        global = global.toUi(),
        badges = earnedBadges(),
    )
}

private fun messageTypeLabel(type: String): UiText? = when (type) {
    "TEXT" -> UiText.StringResourceText(Res.string.recap_type_text)
    "IMAGE" -> UiText.StringResourceText(Res.string.recap_type_image)
    "AUDIO" -> UiText.StringResourceText(Res.string.recap_type_audio)
    "POLL" -> UiText.StringResourceText(Res.string.recap_type_poll)
    else -> null
}

private fun monthName(month: Int): UiText {
    val resource = when (month) {
        1 -> Res.string.month_january
        2 -> Res.string.month_february
        3 -> Res.string.month_march
        4 -> Res.string.month_april
        5 -> Res.string.month_may
        6 -> Res.string.month_june
        7 -> Res.string.month_july
        8 -> Res.string.month_august
        9 -> Res.string.month_september
        10 -> Res.string.month_october
        11 -> Res.string.month_november
        else -> Res.string.month_december
    }
    return UiText.StringResourceText(resource)
}

fun RecapTextCount.toUi(): TextCountUi = TextCountUi(text = text, count = count)

fun RecapNamedCount.toUi(): NamedCountUi = NamedCountUi(name = name, group = group, count = count)

fun recapDate(millis: Long): String = millisToString(millis, RECAP_DATE_FORMAT)

fun RecapFeedback.toUi(): FeedbackRecapUi = FeedbackRecapUi(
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

fun RecapChatHabits.toUi(): ChatHabitsRecapUi = ChatHabitsRecapUi(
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

fun RecapWake.toUi(): WakeRecapUi = WakeRecapUi(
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
fun RecapEvents.toUi(catalog: List<Tag>): EventsRecapUi = EventsRecapUi(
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
fun RecapCommonHobbies.toUi(catalog: List<Tag>): CommonHobbiesUi = CommonHobbiesUi(
    friendName = name,
    count = count,
    tagNames = tagIds.mapNotNull { tagId -> catalog.firstOrNull { it.id == tagId }?.names },
)

fun RecapGlobal.toUi(): GlobalRecapUi = GlobalRecapUi(
    newUsersThisYear = newUsersThisYear,
    newUsersLastYear = newUsersLastYear,
    growthPercent = newUsersGrowthPercent,
)
