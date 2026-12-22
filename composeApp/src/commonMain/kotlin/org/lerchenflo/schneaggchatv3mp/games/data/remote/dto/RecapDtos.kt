package org.lerchenflo.schneaggchatv3mp.games.data.remote.dto

import kotlinx.serialization.Serializable

// The /recap response of the server. What the numbers mean: see the domain models in games/domain/Recap.kt.

@Serializable
data class RecapResponse(
    val year: Int,
    val generatedAt: Long,
    val account: AccountRecapDto,
    val messaging: MessagingRecapDto,
    val reactions: ReactionsRecapDto,
    val polls: PollsRecapDto,
    val social: SocialRecapDto,
    val topPartners: List<PartnerRecapDto>,
    val globalLeaderboard: LeaderboardRecapDto,
    val groups: GroupsRecapDto,
    val map: MapRecapDto,
    // Public global games ranking (all games together); defaulted for servers that still send per-board `games`
    val gamesLeaderboard: GamesLeaderboardRecapDto = GamesLeaderboardRecapDto(),
    val betaTester: BetaTesterRecapDto = BetaTesterRecapDto(),
    val passwordResets: PasswordResetRecapDto = PasswordResetRecapDto(),
    val usageTime: UsageTimeRecapDto = UsageTimeRecapDto(),
    // Defaulted so a recap from a server without these topics still deserializes
    val feedback: FeedbackRecapDto = FeedbackRecapDto(),
    val chatHabits: ChatHabitsRecapDto = ChatHabitsRecapDto(),
    val wakes: WakeRecapDto = WakeRecapDto(),
    val events: EventsRecapDto = EventsRecapDto(),
    val commonHobbies: List<CommonHobbiesDto> = emptyList(),
    val global: GlobalRecapDto = GlobalRecapDto(),
)

@Serializable
data class TextCountDto(val text: String, val count: Long)

@Serializable
data class NamedCountDto(val id: String, val name: String, val group: Boolean, val count: Long)

@Serializable
data class AccountRecapDto(
    val userId: String,
    val username: String,
    val memberSince: Long,
    val accountAgeDays: Int,
    val emailVerified: Boolean,
    val loginCountThisYear: Long,
    val loginCountAllTime: Long,
    val friendRequestsSentThisYear: Long,
    val friendRequestsSentAllTime: Long,
)

@Serializable
data class MessagingRecapDto(
    val messagesSentThisYear: Long,
    val messagesReceivedThisYear: Long,
    val messagesSentAllTime: Long,
    val messagesReceivedAllTime: Long,
    val sentByType: Map<String, Long> = emptyMap(),
    val totalCharactersTypedThisYear: Long,
    val totalWordsTypedThisYear: Long,
    val averageMessageLength: Double,
    val longestMessage: LongestMessageRecapDto? = null,
    val busiestDay: DayCountDto? = null,
    val busiestHourOfDay: Int? = null,
    val mostActiveMonth: MonthCountDto? = null,
    val perMonth: List<MonthCountDto> = emptyList(),
    val longestStreakDays: Int,
    val firstMessageEverAt: Long? = null,
)

@Serializable
data class LongestMessageRecapDto(
    val content: String,
    val length: Int,
    val sentAt: Long,
    val toId: String,
    val toName: String,
    val group: Boolean,
)

@Serializable
data class DayCountDto(val date: String, val count: Long)

@Serializable
data class MonthCountDto(val month: Int, val count: Long)

@Serializable
data class ReactionsRecapDto(
    val reactionsGivenThisYear: Long,
    val reactionsReceivedThisYear: Long,
    val reactionsGivenAllTime: Long,
    val reactionsReceivedAllTime: Long,
    val topEmojiGiven: List<EmojiCountDto> = emptyList(),
    val topEmojiReceived: List<EmojiCountDto> = emptyList(),
    val mostReactedMessage: MostReactedMessageDto? = null,
)

@Serializable
data class EmojiCountDto(val emoji: String, val count: Long)

@Serializable
data class MostReactedMessageDto(val content: String, val reactionCount: Int, val sentAt: Long)

@Serializable
data class PollsRecapDto(
    val pollsCreated: Long,
    val pollVotesCast: Long,
)

@Serializable
data class SocialRecapDto(
    val friendsCount: Int,
    val pendingRequestsReceived: Int,
    val pendingRequestsSent: Int,
    val newFriendsThisYear: Int,
)

@Serializable
data class PartnerRecapDto(
    val id: String,
    val name: String,
    val group: Boolean,
    val messagesExchanged: Long,
    val messagesFromMe: Long,
    val messagesFromThem: Long,
)

@Serializable
data class LeaderboardRowDto(
    val rank: Int,
    val userId: String,
    val username: String,
    val messageCount: Long,
)

@Serializable
data class LeaderboardRecapDto(
    val top: List<LeaderboardRowDto> = emptyList(),
    val myRank: Int? = null,
    val myMessageCount: Long,
)

@Serializable
data class GroupActivityDto(
    val groupId: String,
    val groupName: String,
    val messageCount: Long,
)

@Serializable
data class GroupsRecapDto(
    val memberOfCount: Int,
    val createdCount: Int,
    val mostActiveGroup: GroupActivityDto? = null,
)

@Serializable
data class MapRecapDto(
    val entriesCreatedThisYear: Long,
    val entriesCreatedAllTime: Long,
    val entriesEditedThisYear: Long,
    val entriesEditedAllTime: Long,
    // Defaulted so a recap from a server without the map leaderboard still deserializes.
    val leaderboard: MapLeaderboardRecapDto = MapLeaderboardRecapDto(),
)

@Serializable
data class MapLeaderboardRowDto(
    val rank: Int,
    val userId: String,
    val username: String,
    val contributionCount: Long,
)

@Serializable
data class MapLeaderboardRecapDto(
    val top: List<MapLeaderboardRowDto> = emptyList(),
    val myRank: Int? = null,
    val myContributionCount: Long = 0,
)

@Serializable
data class GamesLeaderboardRowDto(
    val rank: Int,
    val userId: String,
    val username: String,
    val points: Long,
    val boardsPlayed: Int = 0,
    val gamesPlayed: Int = 0,
)

@Serializable
data class GamesLeaderboardRecapDto(
    val top: List<GamesLeaderboardRowDto> = emptyList(),
    val myRank: Int? = null,
    val myPoints: Long = 0,
    val myBoardsPlayed: Int = 0,
    val myGamesPlayed: Int = 0,
)

@Serializable
data class BetaTesterRowDto(
    val rank: Int,
    val userId: String,
    val username: String,
    val exceptionCount: Long,
)

@Serializable
data class BetaTesterRecapDto(
    val all: List<BetaTesterRowDto> = emptyList(),
    val myRank: Int? = null,
    val myExceptionCount: Long = 0,
    val myTopException: TextCountDto? = null,
    val myTopEndpoint: TextCountDto? = null,
    val myFirstExceptionAt: Long? = null,
    val myPushFailuresThisYear: Long = 0,
    val myPushFailuresAllTime: Long = 0,
)

@Serializable
data class PasswordResetRecapDto(
    val passwordResetEmailsSentThisYear: Long = 0,
    val passwordResetEmailsSentAllTime: Long = 0,
    val failedLoginsThisYear: Long = 0,
    val failedLoginsAllTime: Long = 0,
)

@Serializable
data class FeedbackRecapDto(
    val bugsReportedThisYear: Long = 0,
    val bugsReportedAllTime: Long = 0,
    val featuresRequestedThisYear: Long = 0,
    val featuresRequestedAllTime: Long = 0,
    val myEntriesByStatus: Map<String, Long> = emptyMap(),
    val votesCast: Map<String, Long> = emptyMap(),
    val votesReceived: Map<String, Long> = emptyMap(),
    val topEntry: FeedbackTopEntryDto? = null,
    val commentsWrittenThisYear: Long = 0,
    val commentsWrittenAllTime: Long = 0,
    val devRepliesReceivedThisYear: Long = 0,
    val devRepliesReceivedAllTime: Long = 0,
)

@Serializable
data class FeedbackTopEntryDto(
    val id: String,
    val type: String,
    val title: String,
    val status: String,
    val upVotes: Long,
)

@Serializable
data class ChatHabitsRecapDto(
    val medianReadMillis: Long? = null,
    val readSampleCount: Long = 0,
    val fastestReader: FastestReaderDto? = null,
    val medianReplyMillis: Long? = null,
    val replySampleCount: Long = 0,
    val conversations: Long = 0,
    val conversationsStartedByMe: Long = 0,
    val starterPerPartner: List<StarterPartnerDto> = emptyList(),
    val topOpener: TextCountDto? = null,
    val longestMonologue: MonologueDto? = null,
    val topEmojiTyped: List<EmojiCountDto> = emptyList(),
)

@Serializable
data class FastestReaderDto(val id: String, val name: String, val medianMillis: Long, val sampleCount: Long)

@Serializable
data class StarterPartnerDto(val id: String, val name: String, val conversations: Long, val startedByMe: Long)

@Serializable
data class MonologueDto(val messageCount: Int, val partnerId: String, val partnerName: String, val startedAt: Long)

@Serializable
data class WakeRecapDto(
    val wakesSentThisYear: Long = 0,
    val wakesSentAllTime: Long = 0,
    val mostWoken: NamedCountDto? = null,
    val topReason: TextCountDto? = null,
    val wakesReceivedThisYear: Long = 0,
    val wakesReceivedAllTime: Long = 0,
    val topWaker: NamedCountDto? = null,
    val groupWakesThisYear: Long = 0,
)

@Serializable
data class EventsRecapDto(
    val eventsCreatedThisYear: Long = 0,
    val eventsCreatedAllTime: Long = 0,
    val eventsJoinedThisYear: Long = 0,
    val eventsJoinedAllTime: Long = 0,
    val biggestEvent: BiggestEventDto? = null,
    val topBuddy: NamedCountDto? = null,
    val favouriteCategory: CategoryCountDto? = null,
    val guestsThisYear: Long = 0,
)

@Serializable
data class BiggestEventDto(val title: String, val goingCount: Long, val startDate: Long)

@Serializable
data class CategoryCountDto(val categoryId: String, val count: Long)

@Serializable
data class CommonHobbiesDto(val id: String, val name: String, val count: Long, val tagIds: List<String> = emptyList())

@Serializable
data class GlobalRecapDto(
    val newUsersThisYear: Long = 0,
    val newUsersLastYear: Long = 0,
    val newUsersGrowthPercent: Int? = null,
)

@Serializable
data class DurationDayCountDto(val date: String, val millis: Long)

@Serializable
data class DurationMonthCountDto(val month: Int, val millis: Long)

@Serializable
data class UsageTimeRecapDto(
    val totalMillisThisYear: Long = 0,
    val totalMillisAllTime: Long = 0,
    val sessionCountThisYear: Long = 0,
    val averageSessionMillis: Long = 0,
    val longestSessionMillis: Long = 0,
    val longestSessionAt: Long? = null,
    val busiestDay: DurationDayCountDto? = null,
    val busiestHourOfDay: Int? = null,
    val perMonth: List<DurationMonthCountDto> = emptyList(),
    val trackingSince: Long? = null,
)
