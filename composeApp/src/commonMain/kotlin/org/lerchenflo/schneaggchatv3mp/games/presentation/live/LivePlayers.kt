package org.lerchenflo.schneaggchatv3mp.games.presentation.live

import androidx.compose.runtime.Composable
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentityName
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentityRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGamesRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.computerNumberOf
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_io_bot

/** Name and picture by user id of everyone in the lobby and of the match's players, also those who have left and the computer players. */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun LiveGamesRepository.observePlayers(
    identities: UserIdentityRepository,
    playerIds: (LiveMatch?) -> List<String>,
): Flow<Map<String, UserIdentity>> =
    combine(lobby, match) { lobby, match -> (lobby?.members.orEmpty().map { it.userId } + lobby?.party?.wins.orEmpty().keys + playerIds(match)).toSet() }
        .distinctUntilChanged()
        .flatMapLatest { userIds ->
            val (computerIds, personIds) = userIds.partition { computerNumberOf(it) != null }
            val computers = computerIds.associateWith { computerIdentity(it) }
            identities.observeUsers(personIds).map { it + computers }
        }

/** Computer players have no account that could be looked up. */
private suspend fun computerIdentity(userId: String) =
    UserIdentity(userId = userId, name = UserIdentityName.Known("${getString(Res.string.live_io_bot)} ${computerNumberOf(userId)}"))

internal val UserIdentity.isComputer: Boolean get() = computerNumberOf(userId) != null

/** For the computer players that have no id, only a number. */
@Composable
internal fun botName(number: Int): String = "${stringResource(Res.string.live_io_bot)} $number"
