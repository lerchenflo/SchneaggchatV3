package org.lerchenflo.schneaggchatv3mp.games.presentation.recap

import org.lerchenflo.schneaggchatv3mp.games.domain.RecapBadge
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagNames
import org.lerchenflo.schneaggchatv3mp.utilities.ui.UiText

// The recap as the pages show it: formatted and enriched with local data.

data class RecapUi(
    val year: Int,
    val username: String,
    val memberSinceFormatted: String,
    val accountAgeDays: Int,
    val loginCountThisYear: Long,
    val friendRequestsSentThisYear: Long,

    val messagesSent: Long,
    val messagesReceived: Long,
    val messagesSentAllTime: Long,
    val messagesReceivedAllTime: Long,
    val sentByType: List<MessageTypeCountUi>,
    val charactersTyped: Long,
    val wordsTyped: Long,
    val averageMessageLength: Int,
    val longestMessage: LongestMessageUi?,
    val busiestDayFormatted: String?,
    val busiestDayCount: Long,
    val busiestHourOfDay: Int?,
    val mostActiveMonth: MonthCountUi?,
    val perMonth: List<MonthCountUi>,
    val longestStreakDays: Int,
    val firstMessageEverFormatted: String?,

    val reactionsGiven: Long,
    val reactionsReceived: Long,
    val topEmojiGiven: List<EmojiCountUi>,
    val topEmojiReceived: List<EmojiCountUi>,
    val mostReactedMessage: MostReactedMessageUi?,

    val pollsCreated: Long,
    val pollVotesCast: Long,

    val friendsCount: Int,
    val newFriendsThisYear: Int,

    val topPartners: List<RecapPartnerUi>,

    val leaderboardTop: List<RankedRowUi>,
    val myRank: Int?,
    val myLeaderboardMessageCount: Long,

    val groupsMemberOf: Int,
    val groupsCreated: Int,
    val mostActiveGroup: GroupActivityUi?,

    val mapEntriesCreated: Long,
    val mapEntriesEdited: Long,
    val mapEntriesCreatedAllTime: Long,
    val mapLeaderboardTop: List<RankedRowUi>,
    val myMapRank: Int?,
    val myMapContributions: Long,

    val gamesLeaderboardTop: List<RankedRowUi>,
    val myGamesRank: Int?,
    val myGamesPoints: Long,
    val myGamesPlayed: Int,

    val betaTesterRows: List<RankedRowUi>,
    val myBetaTesterRank: Int?,
    val myExceptionCount: Long,
    val myTopException: TextCountUi?,
    val myTopEndpoint: TextCountUi?,
    val myFirstExceptionFormatted: String?,
    val myPushFailuresThisYear: Long,
    val myPushFailuresAllTime: Long,

    val passwordResetEmailsSentThisYear: Long,
    val passwordResetEmailsSentAllTime: Long,
    val failedLoginsThisYear: Long,
    val failedLoginsAllTime: Long,

    val usageMillisThisYear: Long,
    val usageSessionCount: Long,
    val usageAverageSessionMillis: Long,
    val usageLongestSessionMillis: Long,
    val usageBusiestDayFormatted: String?,
    val usageBusiestDayMillis: Long,
    val usageBusiestHourOfDay: Int?,
    // MonthCountUi.count holds online minutes here
    val usagePerMonth: List<MonthCountUi>,
    val usagePeakMonth: MonthCountUi?,
    val usageTrackingSinceMonth: UiText?,
    val usageTrackingSinceYear: Int?,

    val feedback: FeedbackRecapUi,
    val chatHabits: ChatHabitsRecapUi,
    val wakes: WakeRecapUi,
    val events: EventsRecapUi,
    val commonHobbies: List<CommonHobbiesUi>,
    val global: GlobalRecapUi,
    val badges: List<RecapBadge>,
)

data class MessageTypeCountUi(
    val label: UiText,
    val count: Long,
)

data class MonthCountUi(
    val month: Int,
    val monthName: UiText,
    val count: Long,
)

data class EmojiCountUi(
    val emoji: String,
    val count: Long,
)

data class LongestMessageUi(
    val preview: String,
    val length: Int,
    val toName: String,
)

data class MostReactedMessageUi(
    val preview: String,
    val reactionCount: Int,
)

data class RecapPartnerUi(
    val name: String,
    val group: Boolean,
    val messagesExchanged: Long,
    val messagesFromMe: Long,
    val messagesFromThem: Long,
    val profilePictureFilePath: String,
)

/** One row of any recap ranking (messages, map changes, exceptions) - [count] is the ranked metric. */
data class RankedRowUi(
    val rank: Int,
    val username: String,
    val count: Long,
    val isMe: Boolean,
)

data class GroupActivityUi(
    val name: String,
    val messageCount: Long,
)

data class TextCountUi(
    val text: String,
    val count: Long,
)

data class NamedCountUi(
    val name: String,
    val group: Boolean,
    val count: Long,
)

data class FeedbackRecapUi(
    val bugsThisYear: Long,
    val bugsAllTime: Long,
    val ideasThisYear: Long,
    val ideasAllTime: Long,
    val ideasPlanned: Long,
    val ideasImplemented: Long,
    val bugsConfirmed: Long,
    val bugsFixed: Long,
    val topEntry: FeedbackTopEntryUi?,
    val votesCast: FeedbackVotesUi,
    val votesReceived: FeedbackVotesUi,
    val commentsThisYear: Long,
    val commentsAllTime: Long,
    val devRepliesThisYear: Long,
    val devRepliesAllTime: Long,
) {
    val reportedThisYear: Long get() = bugsThisYear + ideasThisYear
    val reportedAllTime: Long get() = bugsAllTime + ideasAllTime
    val hasVotesOrComments: Boolean
        get() = votesCast.total > 0 || votesReceived.total > 0 || commentsAllTime > 0 || devRepliesAllTime > 0
}

data class FeedbackTopEntryUi(
    val title: String,
    val isBug: Boolean,
    // Server status name (REQUESTED, PLANNED, IMPLEMENTED, OPEN, CONFIRMED, FIXED)
    val status: String,
    val upVotes: Long,
)

data class FeedbackVotesUi(
    val up: Long,
    val down: Long,
    val didntKnow: Long,
    val notNeeded: Long,
) {
    val total: Long get() = up + down + didntKnow + notNeeded
}

data class ChatHabitsRecapUi(
    val medianReadMillis: Long?,
    val medianReplyMillis: Long?,
    val fastestReader: FastestReaderUi?,
    val longestMonologue: MonologueUi?,
    val conversations: Long,
    val conversationsStartedByMe: Long,
    val starterPerPartner: List<StarterPartnerUi>,
    val topOpener: TextCountUi?,
    val topEmojiTyped: List<EmojiCountUi>,
) {
    val startedByMePercent: Int?
        get() = if (conversations > 0) (conversationsStartedByMe * 100 / conversations).toInt() else null
    val hasSpeed: Boolean
        get() = medianReplyMillis != null || medianReadMillis != null || fastestReader != null || longestMonologue != null
}

data class FastestReaderUi(
    val name: String,
    val medianMillis: Long,
)

data class MonologueUi(
    val messageCount: Int,
    val partnerName: String,
    val startedAtFormatted: String,
)

data class StarterPartnerUi(
    val name: String,
    val conversations: Long,
    val startedByMe: Long,
)

data class WakeRecapUi(
    val sentThisYear: Long,
    val sentAllTime: Long,
    val mostWoken: NamedCountUi?,
    val topReason: TextCountUi?,
    val receivedThisYear: Long,
    val receivedAllTime: Long,
    val topWaker: NamedCountUi?,
    val groupWakesThisYear: Long,
) {
    val hasThisYear: Boolean get() = sentThisYear > 0 || receivedThisYear > 0 || groupWakesThisYear > 0
}

data class EventsRecapUi(
    val createdThisYear: Long,
    val createdAllTime: Long,
    val joinedThisYear: Long,
    val joinedAllTime: Long,
    val biggestEvent: BiggestEventUi?,
    val topBuddy: NamedCountUi?,
    val favouriteCategory: FavouriteCategoryUi?,
    val guestsThisYear: Long,
) {
    val totalThisYear: Long get() = createdThisYear + joinedThisYear
}

data class BiggestEventUi(
    val title: String,
    val goingCount: Long,
    val dateFormatted: String,
)

data class FavouriteCategoryUi(
    val names: TagNames,
    val count: Long,
)

data class CommonHobbiesUi(
    val friendName: String,
    val count: Long,
    val tagNames: List<TagNames>,
)

data class GlobalRecapUi(
    val newUsersThisYear: Long,
    val newUsersLastYear: Long,
    val growthPercent: Int?,
)
