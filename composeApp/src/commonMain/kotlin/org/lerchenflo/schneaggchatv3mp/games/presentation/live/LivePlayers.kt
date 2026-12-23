package org.lerchenflo.schneaggchatv3mp.games.presentation.live

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentityRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobby

/** Names and pictures of everyone in the [lobby] and in the match, also of players who have left already. */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun UserIdentityRepository.observeLivePlayers(
    lobby: Flow<LiveLobby?>,
    matchPlayerIds: Flow<List<String>>,
): Flow<Map<String, UserIdentity>> =
    combine(lobby, matchPlayerIds) { current, playerIds -> (current?.members.orEmpty().map { it.userId } + playerIds).toSet() }
        .distinctUntilChanged()
        .flatMapLatest { observeUsers(it) }
