package org.lerchenflo.schneaggchatv3mp.games.data.remote.dto

import org.lerchenflo.schneaggchatv3mp.games.domain.Recap
import org.lerchenflo.schneaggchatv3mp.games.domain.RecapAccount
import org.lerchenflo.schneaggchatv3mp.games.domain.RecapBetaTester
import org.lerchenflo.schneaggchatv3mp.games.domain.RecapBetaTesterRow
import org.lerchenflo.schneaggchatv3mp.games.domain.RecapBiggestEvent
import org.lerchenflo.schneaggchatv3mp.games.domain.RecapCategoryCount
import org.lerchenflo.schneaggchatv3mp.games.domain.RecapChatHabits
import org.lerchenflo.schneaggchatv3mp.games.domain.RecapCommonHobbies
import org.lerchenflo.schneaggchatv3mp.games.domain.RecapDayCount
import org.lerchenflo.schneaggchatv3mp.games.domain.RecapDurationDayCount
import org.lerchenflo.schneaggchatv3mp.games.domain.RecapDurationMonthCount
import org.lerchenflo.schneaggchatv3mp.games.domain.RecapEmojiCount
import org.lerchenflo.schneaggchatv3mp.games.domain.RecapEvents
import org.lerchenflo.schneaggchatv3mp.games.domain.RecapFastestReader
import org.lerchenflo.schneaggchatv3mp.games.domain.RecapFeedback
import org.lerchenflo.schneaggchatv3mp.games.domain.RecapFeedbackTopEntry
import org.lerchenflo.schneaggchatv3mp.games.domain.RecapGamesLeaderboard
import org.lerchenflo.schneaggchatv3mp.games.domain.RecapGamesLeaderboardRow
import org.lerchenflo.schneaggchatv3mp.games.domain.RecapGlobal
import org.lerchenflo.schneaggchatv3mp.games.domain.RecapGroupActivity
import org.lerchenflo.schneaggchatv3mp.games.domain.RecapGroups
import org.lerchenflo.schneaggchatv3mp.games.domain.RecapLeaderboard
import org.lerchenflo.schneaggchatv3mp.games.domain.RecapLeaderboardRow
import org.lerchenflo.schneaggchatv3mp.games.domain.RecapLongestMessage
import org.lerchenflo.schneaggchatv3mp.games.domain.RecapMap
import org.lerchenflo.schneaggchatv3mp.games.domain.RecapMapLeaderboard
import org.lerchenflo.schneaggchatv3mp.games.domain.RecapMapLeaderboardRow
import org.lerchenflo.schneaggchatv3mp.games.domain.RecapMessaging
import org.lerchenflo.schneaggchatv3mp.games.domain.RecapMonologue
import org.lerchenflo.schneaggchatv3mp.games.domain.RecapMonthCount
import org.lerchenflo.schneaggchatv3mp.games.domain.RecapMostReactedMessage
import org.lerchenflo.schneaggchatv3mp.games.domain.RecapNamedCount
import org.lerchenflo.schneaggchatv3mp.games.domain.RecapPartner
import org.lerchenflo.schneaggchatv3mp.games.domain.RecapPasswordReset
import org.lerchenflo.schneaggchatv3mp.games.domain.RecapPolls
import org.lerchenflo.schneaggchatv3mp.games.domain.RecapReactions
import org.lerchenflo.schneaggchatv3mp.games.domain.RecapSocial
import org.lerchenflo.schneaggchatv3mp.games.domain.RecapStarterPartner
import org.lerchenflo.schneaggchatv3mp.games.domain.RecapTextCount
import org.lerchenflo.schneaggchatv3mp.games.domain.RecapUsageTime
import org.lerchenflo.schneaggchatv3mp.games.domain.RecapWake

fun RecapResponse.toRecap(): Recap = Recap(
    year = year,
    generatedAt = generatedAt,
    account = account.toDomain(),
    messaging = messaging.toDomain(),
    reactions = reactions.toDomain(),
    polls = polls.toDomain(),
    social = social.toDomain(),
    topPartners = topPartners.map { it.toDomain() },
    globalLeaderboard = globalLeaderboard.toDomain(),
    groups = groups.toDomain(),
    map = map.toDomain(),
    gamesLeaderboard = gamesLeaderboard.toDomain(),
    betaTester = betaTester.toDomain(),
    passwordResets = passwordResets.toDomain(),
    usageTime = usageTime.toDomain(),
    feedback = feedback.toDomain(),
    chatHabits = chatHabits.toDomain(),
    wakes = wakes.toDomain(),
    events = events.toDomain(),
    commonHobbies = commonHobbies.map { it.toDomain() },
    global = global.toDomain(),
)

private fun TextCountDto.toDomain(): RecapTextCount = RecapTextCount(
    text = text,
    count = count,
)

private fun NamedCountDto.toDomain(): RecapNamedCount = RecapNamedCount(
    id = id,
    name = name,
    group = group,
    count = count,
)

private fun AccountRecapDto.toDomain(): RecapAccount = RecapAccount(
    userId = userId,
    username = username,
    memberSince = memberSince,
    accountAgeDays = accountAgeDays,
    emailVerified = emailVerified,
    loginCountThisYear = loginCountThisYear,
    loginCountAllTime = loginCountAllTime,
    friendRequestsSentThisYear = friendRequestsSentThisYear,
    friendRequestsSentAllTime = friendRequestsSentAllTime,
)

private fun MessagingRecapDto.toDomain(): RecapMessaging = RecapMessaging(
    messagesSentThisYear = messagesSentThisYear,
    messagesReceivedThisYear = messagesReceivedThisYear,
    messagesSentAllTime = messagesSentAllTime,
    messagesReceivedAllTime = messagesReceivedAllTime,
    sentByType = sentByType,
    totalCharactersTypedThisYear = totalCharactersTypedThisYear,
    totalWordsTypedThisYear = totalWordsTypedThisYear,
    averageMessageLength = averageMessageLength,
    longestMessage = longestMessage?.toDomain(),
    busiestDay = busiestDay?.toDomain(),
    busiestHourOfDay = busiestHourOfDay,
    mostActiveMonth = mostActiveMonth?.toDomain(),
    perMonth = perMonth.map { it.toDomain() },
    longestStreakDays = longestStreakDays,
    firstMessageEverAt = firstMessageEverAt,
)

private fun LongestMessageRecapDto.toDomain(): RecapLongestMessage = RecapLongestMessage(
    content = content,
    length = length,
    sentAt = sentAt,
    toId = toId,
    toName = toName,
    group = group,
)

private fun DayCountDto.toDomain(): RecapDayCount = RecapDayCount(
    date = date,
    count = count,
)

private fun MonthCountDto.toDomain(): RecapMonthCount = RecapMonthCount(
    month = month,
    count = count,
)

private fun ReactionsRecapDto.toDomain(): RecapReactions = RecapReactions(
    reactionsGivenThisYear = reactionsGivenThisYear,
    reactionsReceivedThisYear = reactionsReceivedThisYear,
    reactionsGivenAllTime = reactionsGivenAllTime,
    reactionsReceivedAllTime = reactionsReceivedAllTime,
    topEmojiGiven = topEmojiGiven.map { it.toDomain() },
    topEmojiReceived = topEmojiReceived.map { it.toDomain() },
    mostReactedMessage = mostReactedMessage?.toDomain(),
)

private fun EmojiCountDto.toDomain(): RecapEmojiCount = RecapEmojiCount(
    emoji = emoji,
    count = count,
)

private fun MostReactedMessageDto.toDomain(): RecapMostReactedMessage = RecapMostReactedMessage(
    content = content,
    reactionCount = reactionCount,
    sentAt = sentAt,
)

private fun PollsRecapDto.toDomain(): RecapPolls = RecapPolls(
    pollsCreated = pollsCreated,
    pollVotesCast = pollVotesCast,
)

private fun SocialRecapDto.toDomain(): RecapSocial = RecapSocial(
    friendsCount = friendsCount,
    pendingRequestsReceived = pendingRequestsReceived,
    pendingRequestsSent = pendingRequestsSent,
    newFriendsThisYear = newFriendsThisYear,
)

private fun PartnerRecapDto.toDomain(): RecapPartner = RecapPartner(
    id = id,
    name = name,
    group = group,
    messagesExchanged = messagesExchanged,
    messagesFromMe = messagesFromMe,
    messagesFromThem = messagesFromThem,
)

private fun LeaderboardRowDto.toDomain(): RecapLeaderboardRow = RecapLeaderboardRow(
    rank = rank,
    userId = userId,
    username = username,
    messageCount = messageCount,
)

private fun LeaderboardRecapDto.toDomain(): RecapLeaderboard = RecapLeaderboard(
    top = top.map { it.toDomain() },
    myRank = myRank,
    myMessageCount = myMessageCount,
)

private fun GroupActivityDto.toDomain(): RecapGroupActivity = RecapGroupActivity(
    groupId = groupId,
    groupName = groupName,
    messageCount = messageCount,
)

private fun GroupsRecapDto.toDomain(): RecapGroups = RecapGroups(
    memberOfCount = memberOfCount,
    createdCount = createdCount,
    mostActiveGroup = mostActiveGroup?.toDomain(),
)

private fun MapRecapDto.toDomain(): RecapMap = RecapMap(
    entriesCreatedThisYear = entriesCreatedThisYear,
    entriesCreatedAllTime = entriesCreatedAllTime,
    entriesEditedThisYear = entriesEditedThisYear,
    entriesEditedAllTime = entriesEditedAllTime,
    leaderboard = leaderboard.toDomain(),
)

private fun MapLeaderboardRowDto.toDomain(): RecapMapLeaderboardRow = RecapMapLeaderboardRow(
    rank = rank,
    userId = userId,
    username = username,
    contributionCount = contributionCount,
)

private fun MapLeaderboardRecapDto.toDomain(): RecapMapLeaderboard = RecapMapLeaderboard(
    top = top.map { it.toDomain() },
    myRank = myRank,
    myContributionCount = myContributionCount,
)

private fun GamesLeaderboardRowDto.toDomain(): RecapGamesLeaderboardRow = RecapGamesLeaderboardRow(
    rank = rank,
    userId = userId,
    username = username,
    points = points,
    boardsPlayed = boardsPlayed,
    gamesPlayed = gamesPlayed,
)

private fun GamesLeaderboardRecapDto.toDomain(): RecapGamesLeaderboard = RecapGamesLeaderboard(
    top = top.map { it.toDomain() },
    myRank = myRank,
    myPoints = myPoints,
    myBoardsPlayed = myBoardsPlayed,
    myGamesPlayed = myGamesPlayed,
)

private fun BetaTesterRowDto.toDomain(): RecapBetaTesterRow = RecapBetaTesterRow(
    rank = rank,
    userId = userId,
    username = username,
    exceptionCount = exceptionCount,
)

private fun BetaTesterRecapDto.toDomain(): RecapBetaTester = RecapBetaTester(
    all = all.map { it.toDomain() },
    myRank = myRank,
    myExceptionCount = myExceptionCount,
    myTopException = myTopException?.toDomain(),
    myTopEndpoint = myTopEndpoint?.toDomain(),
    myFirstExceptionAt = myFirstExceptionAt,
    myPushFailuresThisYear = myPushFailuresThisYear,
    myPushFailuresAllTime = myPushFailuresAllTime,
)

private fun PasswordResetRecapDto.toDomain(): RecapPasswordReset = RecapPasswordReset(
    passwordResetEmailsSentThisYear = passwordResetEmailsSentThisYear,
    passwordResetEmailsSentAllTime = passwordResetEmailsSentAllTime,
    failedLoginsThisYear = failedLoginsThisYear,
    failedLoginsAllTime = failedLoginsAllTime,
)

private fun FeedbackRecapDto.toDomain(): RecapFeedback = RecapFeedback(
    bugsReportedThisYear = bugsReportedThisYear,
    bugsReportedAllTime = bugsReportedAllTime,
    featuresRequestedThisYear = featuresRequestedThisYear,
    featuresRequestedAllTime = featuresRequestedAllTime,
    myEntriesByStatus = myEntriesByStatus,
    votesCast = votesCast,
    votesReceived = votesReceived,
    topEntry = topEntry?.toDomain(),
    commentsWrittenThisYear = commentsWrittenThisYear,
    commentsWrittenAllTime = commentsWrittenAllTime,
    devRepliesReceivedThisYear = devRepliesReceivedThisYear,
    devRepliesReceivedAllTime = devRepliesReceivedAllTime,
)

private fun FeedbackTopEntryDto.toDomain(): RecapFeedbackTopEntry = RecapFeedbackTopEntry(
    id = id,
    type = type,
    title = title,
    status = status,
    upVotes = upVotes,
)

private fun ChatHabitsRecapDto.toDomain(): RecapChatHabits = RecapChatHabits(
    medianReadMillis = medianReadMillis,
    readSampleCount = readSampleCount,
    fastestReader = fastestReader?.toDomain(),
    medianReplyMillis = medianReplyMillis,
    replySampleCount = replySampleCount,
    conversations = conversations,
    conversationsStartedByMe = conversationsStartedByMe,
    starterPerPartner = starterPerPartner.map { it.toDomain() },
    topOpener = topOpener?.toDomain(),
    longestMonologue = longestMonologue?.toDomain(),
    topEmojiTyped = topEmojiTyped.map { it.toDomain() },
)

private fun FastestReaderDto.toDomain(): RecapFastestReader = RecapFastestReader(
    id = id,
    name = name,
    medianMillis = medianMillis,
    sampleCount = sampleCount,
)

private fun StarterPartnerDto.toDomain(): RecapStarterPartner = RecapStarterPartner(
    id = id,
    name = name,
    conversations = conversations,
    startedByMe = startedByMe,
)

private fun MonologueDto.toDomain(): RecapMonologue = RecapMonologue(
    messageCount = messageCount,
    partnerId = partnerId,
    partnerName = partnerName,
    startedAt = startedAt,
)

private fun WakeRecapDto.toDomain(): RecapWake = RecapWake(
    wakesSentThisYear = wakesSentThisYear,
    wakesSentAllTime = wakesSentAllTime,
    mostWoken = mostWoken?.toDomain(),
    topReason = topReason?.toDomain(),
    wakesReceivedThisYear = wakesReceivedThisYear,
    wakesReceivedAllTime = wakesReceivedAllTime,
    topWaker = topWaker?.toDomain(),
    groupWakesThisYear = groupWakesThisYear,
)

private fun EventsRecapDto.toDomain(): RecapEvents = RecapEvents(
    eventsCreatedThisYear = eventsCreatedThisYear,
    eventsCreatedAllTime = eventsCreatedAllTime,
    eventsJoinedThisYear = eventsJoinedThisYear,
    eventsJoinedAllTime = eventsJoinedAllTime,
    biggestEvent = biggestEvent?.toDomain(),
    topBuddy = topBuddy?.toDomain(),
    favouriteCategory = favouriteCategory?.toDomain(),
    guestsThisYear = guestsThisYear,
)

private fun BiggestEventDto.toDomain(): RecapBiggestEvent = RecapBiggestEvent(
    title = title,
    goingCount = goingCount,
    startDate = startDate,
)

private fun CategoryCountDto.toDomain(): RecapCategoryCount = RecapCategoryCount(
    categoryId = categoryId,
    count = count,
)

private fun CommonHobbiesDto.toDomain(): RecapCommonHobbies = RecapCommonHobbies(
    id = id,
    name = name,
    count = count,
    tagIds = tagIds,
)

private fun GlobalRecapDto.toDomain(): RecapGlobal = RecapGlobal(
    newUsersThisYear = newUsersThisYear,
    newUsersLastYear = newUsersLastYear,
    newUsersGrowthPercent = newUsersGrowthPercent,
)

private fun DurationDayCountDto.toDomain(): RecapDurationDayCount = RecapDurationDayCount(
    date = date,
    millis = millis,
)

private fun DurationMonthCountDto.toDomain(): RecapDurationMonthCount = RecapDurationMonthCount(
    month = month,
    millis = millis,
)

private fun UsageTimeRecapDto.toDomain(): RecapUsageTime = RecapUsageTime(
    totalMillisThisYear = totalMillisThisYear,
    totalMillisAllTime = totalMillisAllTime,
    sessionCountThisYear = sessionCountThisYear,
    averageSessionMillis = averageSessionMillis,
    longestSessionMillis = longestSessionMillis,
    longestSessionAt = longestSessionAt,
    busiestDay = busiestDay?.toDomain(),
    busiestHourOfDay = busiestHourOfDay,
    perMonth = perMonth.map { it.toDomain() },
    trackingSince = trackingSince,
)
