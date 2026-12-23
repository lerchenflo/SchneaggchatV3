package org.lerchenflo.schneaggchatv3mp.games.presentation.live

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentityRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGamesRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveMatch

/** Name and picture by user id of everyone in the lobby and of the match's players, also those who have left. */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun LiveGamesRepository.observePlayers(
    identities: UserIdentityRepository,
    playerIds: (LiveMatch?) -> List<String>,
): Flow<Map<String, UserIdentity>> =
    combine(lobby, match) { lobby, match -> (lobby?.members.orEmpty().map { it.userId } + playerIds(match)).toSet() }
        .distinctUntilChanged()
        .flatMapLatest { identities.observeUsers(it) }
