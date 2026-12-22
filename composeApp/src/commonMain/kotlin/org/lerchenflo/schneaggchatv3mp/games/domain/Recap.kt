package org.lerchenflo.schneaggchatv3mp.games.domain

/** The yearly recap of the logged-in user. Pure server numbers, the names of tags come from the local catalog. */
data class Recap(
    val year: Int,
    val generatedAt: Long,
    val account: RecapAccount,
    val messaging: RecapMessaging,
    val reactions: RecapReactions,
    val polls: RecapPolls,
    val social: RecapSocial,
    val topPartners: List<RecapPartner>,
    val globalLeaderboard: RecapLeaderboard,
    val groups: RecapGroups,
    val map: RecapMap,
    /** Public global games ranking, all games together. */
    val gamesLeaderboard: RecapGamesLeaderboard,
    val betaTester: RecapBetaTester,
    val passwordResets: RecapPasswordReset,
    val usageTime: RecapUsageTime,
    val feedback: RecapFeedback,
    val chatHabits: RecapChatHabits,
    val wakes: RecapWake,
    val events: RecapEvents,
    val commonHobbies: List<RecapCommonHobbies>,
    val global: RecapGlobal,
)

/** A text with how often it came up: a word, an opener, a wake reason, an exception class. */
data class RecapTextCount(val text: String, val count: Long)

/** A user or group (resolved name) with a count. */
data class RecapNamedCount(val id: String, val name: String, val group: Boolean, val count: Long)

data class RecapAccount(
    val userId: String,
    val username: String,
    val memberSince: Long,
    val accountAgeDays: Int,
    val emailVerified: Boolean,
    val loginCountThisYear: Long, //Note: These are actual logins with username and password, this doesnt tell how often the app was opened
    val loginCountAllTime: Long,
    val friendRequestsSentThisYear: Long,
    val friendRequestsSentAllTime: Long,
)

data class RecapMessaging(
    val messagesSentThisYear: Long,
    val messagesReceivedThisYear: Long,
    val messagesSentAllTime: Long,
    val messagesReceivedAllTime: Long,
    val sentByType: Map<String, Long>,
    val totalCharactersTypedThisYear: Long,
    val totalWordsTypedThisYear: Long,
    val averageMessageLength: Double,
    val longestMessage: RecapLongestMessage?,
    val busiestDay: RecapDayCount?,
    val busiestHourOfDay: Int?,
    val mostActiveMonth: RecapMonthCount?,
    val perMonth: List<RecapMonthCount>,
    val longestStreakDays: Int,
    val firstMessageEverAt: Long?,
)

data class RecapLongestMessage(
    val content: String,
    val length: Int,
    val sentAt: Long,
    val toId: String,
    val toName: String,
    val group: Boolean,
)

data class RecapDayCount(val date: String, val count: Long)

data class RecapMonthCount(val month: Int, val count: Long)

data class RecapReactions(
    val reactionsGivenThisYear: Long,
    val reactionsReceivedThisYear: Long,
    val reactionsGivenAllTime: Long,
    val reactionsReceivedAllTime: Long,
    val topEmojiGiven: List<RecapEmojiCount>,
    val topEmojiReceived: List<RecapEmojiCount>,
    val mostReactedMessage: RecapMostReactedMessage?,
)

data class RecapEmojiCount(val emoji: String, val count: Long)

data class RecapMostReactedMessage(val content: String, val reactionCount: Int, val sentAt: Long)

data class RecapPolls(
    val pollsCreated: Long,
    val pollVotesCast: Long,
)

data class RecapSocial(
    val friendsCount: Int,
    val pendingRequestsReceived: Int,
    val pendingRequestsSent: Int,
    val newFriendsThisYear: Int,
)

data class RecapPartner(
    val id: String,
    val name: String,
    val group: Boolean,
    val messagesExchanged: Long,
    val messagesFromMe: Long,
    val messagesFromThem: Long,
)

data class RecapLeaderboardRow(
    val rank: Int,
    val userId: String,
    val username: String,
    val messageCount: Long,
)

data class RecapLeaderboard(
    val top: List<RecapLeaderboardRow>,
    val myRank: Int?,
    val myMessageCount: Long,
)

data class RecapGroupActivity(
    val groupId: String,
    val groupName: String,
    val messageCount: Long,
)

data class RecapGroups(
    val memberOfCount: Int,
    val createdCount: Int,
    val mostActiveGroup: RecapGroupActivity?,
)

data class RecapMap(
    val entriesCreatedThisYear: Long,
    val entriesCreatedAllTime: Long,
    val entriesEditedThisYear: Long,
    val entriesEditedAllTime: Long,
    val leaderboard: RecapMapLeaderboard,
)

data class RecapMapLeaderboardRow(
    val rank: Int,
    val userId: String,
    val username: String,
    val contributionCount: Long,
)

data class RecapMapLeaderboard(
    val top: List<RecapMapLeaderboardRow>,
    val myRank: Int?,
    val myContributionCount: Long,
)

data class RecapGamesLeaderboardRow(
    val rank: Int,
    val userId: String,
    val username: String,
    val points: Long,
    val boardsPlayed: Int,
    val gamesPlayed: Int,
)

data class RecapGamesLeaderboard(
    val top: List<RecapGamesLeaderboardRow>,
    val myRank: Int?,
    val myPoints: Long,
    val myBoardsPlayed: Int,
    val myGamesPlayed: Int,
)

data class RecapBetaTesterRow(
    val rank: Int,
    val userId: String,
    val username: String,
    val exceptionCount: Long,
)

// Failed server-side push deliveries do not count as exceptions (the server moved them out).
// Top exception / endpoint / first exception can be null even with exceptions: older rows lack them.
data class RecapBetaTester(
    val all: List<RecapBetaTesterRow>,
    val myRank: Int?,
    val myExceptionCount: Long,
    val myTopException: RecapTextCount?,
    val myTopEndpoint: RecapTextCount?,
    val myFirstExceptionAt: Long?,
    val myPushFailuresThisYear: Long,
    val myPushFailuresAllTime: Long,
)

// Failed logins = this username with a wrong password; anyone knowing the username can cause one.
data class RecapPasswordReset(
    val passwordResetEmailsSentThisYear: Long,
    val passwordResetEmailsSentAllTime: Long,
    val failedLoginsThisYear: Long,
    val failedLoginsAllTime: Long,
)

/**
 * The requester on the feedback board. [myEntriesByStatus] holds REQUESTED / PLANNED / IMPLEMENTED
 * (features) and OPEN / CONFIRMED / FIXED (bugs); the vote maps UP / DOWN / DIDNT_KNOW / NOT_NEEDED.
 */
data class RecapFeedback(
    val bugsReportedThisYear: Long,
    val bugsReportedAllTime: Long,
    val featuresRequestedThisYear: Long,
    val featuresRequestedAllTime: Long,
    val myEntriesByStatus: Map<String, Long>,
    val votesCast: Map<String, Long>,
    val votesReceived: Map<String, Long>,
    val topEntry: RecapFeedbackTopEntry?,
    val commentsWrittenThisYear: Long,
    val commentsWrittenAllTime: Long,
    val devRepliesReceivedThisYear: Long,
    val devRepliesReceivedAllTime: Long,
)

/** Own entry with the most upvotes from others; [type] is FEATURE or BUG. */
data class RecapFeedbackTopEntry(
    val id: String,
    val type: String,
    val title: String,
    val status: String,
    val upVotes: Long,
)

/**
 * Direct chats only (no groups, no system messages), except [topEmojiTyped] (emoji typed in
 * message text, all chats, at most 5). A conversation starts with a chat's first message or a
 * message 6 h or more after the previous one.
 */
data class RecapChatHabits(
    val medianReadMillis: Long?,
    val readSampleCount: Long,
    val fastestReader: RecapFastestReader?,
    val medianReplyMillis: Long?,
    val replySampleCount: Long,
    val conversations: Long,
    val conversationsStartedByMe: Long,
    val starterPerPartner: List<RecapStarterPartner>,
    val topOpener: RecapTextCount?,
    val longestMonologue: RecapMonologue?,
    val topEmojiTyped: List<RecapEmojiCount>,
)

data class RecapFastestReader(val id: String, val name: String, val medianMillis: Long, val sampleCount: Long)

data class RecapStarterPartner(val id: String, val name: String, val conversations: Long, val startedByMe: Long)

/** Longest run of own messages in one chat without a reply in between. */
data class RecapMonologue(val messageCount: Int, val partnerId: String, val partnerName: String, val startedAt: Long)

/** Wakes; [groupWakesThisYear] counts wakes others sent to the requester's groups (whether the phone rang is unknown). */
data class RecapWake(
    val wakesSentThisYear: Long,
    val wakesSentAllTime: Long,
    val mostWoken: RecapNamedCount?,
    val topReason: RecapTextCount?,
    val wakesReceivedThisYear: Long,
    val wakesReceivedAllTime: Long,
    val topWaker: RecapNamedCount?,
    val groupWakesThisYear: Long,
)

/**
 * Events that started in the recap season. Joined = accepted events of other users, own events only
 * count as created. [guestsThisYear] sums the people going to the own events, the requester excluded.
 */
data class RecapEvents(
    val eventsCreatedThisYear: Long,
    val eventsCreatedAllTime: Long,
    val eventsJoinedThisYear: Long,
    val eventsJoinedAllTime: Long,
    val biggestEvent: RecapBiggestEvent?,
    val topBuddy: RecapNamedCount?,
    val favouriteCategory: RecapCategoryCount?,
    val guestsThisYear: Long,
)

data class RecapBiggestEvent(val title: String, val goingCount: Long, val startDate: Long)

/** [categoryId] is an event category of the tag catalog, its name comes from the local catalog. */
data class RecapCategoryCount(val categoryId: String, val count: Long)

/**
 * A friend and the tags they have in common with the requester, by the rule of the profile's
 * "in common" section ([org.lerchenflo.schneaggchatv3mp.tags.domain.isInCommon]). The state of now,
 * not of the recap season: tags have no history. Their names come from the local catalog.
 */
data class RecapCommonHobbies(val id: String, val name: String, val count: Long, val tagIds: List<String>)

/**
 * Numbers of the whole app, the same for every user. [newUsersGrowthPercent] compares the recap
 * season with the one before it: negative when fewer joined, null when nobody joined last season.
 */
data class RecapGlobal(
    val newUsersThisYear: Long,
    val newUsersLastYear: Long,
    val newUsersGrowthPercent: Int?,
)

data class RecapDurationDayCount(val date: String, val millis: Long)

data class RecapDurationMonthCount(val month: Int, val millis: Long)

// Time connected over the WebSocket. Every session counts on its own: two devices online at the
// same time add up (not merged server-side). Logging only started mid-2026, see trackingSince.
data class RecapUsageTime(
    val totalMillisThisYear: Long,
    val totalMillisAllTime: Long,
    val sessionCountThisYear: Long,
    val averageSessionMillis: Long,
    val longestSessionMillis: Long,
    val longestSessionAt: Long?,
    val busiestDay: RecapDurationDayCount?,
    val busiestHourOfDay: Int?,
    val perMonth: List<RecapDurationMonthCount>,
    val trackingSince: Long?,
)
