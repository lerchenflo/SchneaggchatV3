package org.lerchenflo.schneaggchatv3mp.chat.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.lerchenflo.schneaggchatv3mp.USERPROFILEPICTURE_FILE_NAME
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.domain.DataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.EmptyDataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.Logger
import org.lerchenflo.schneaggchatv3mp.app.domain.asEmptyDataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.map
import org.lerchenflo.schneaggchatv3mp.app.domain.onSuccess
import org.lerchenflo.schneaggchatv3mp.chat.data.local.UserLocalDataSource
import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.UserEntity
import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.toEntity
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.UserRemoteDataSource
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.dto.UserSyncResponse
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.dto.toAvailableUser
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.dto.toWakeResult
import org.lerchenflo.schneaggchatv3mp.chat.domain.AvailableUser
import org.lerchenflo.schneaggchatv3mp.chat.domain.FriendshipStatus
import org.lerchenflo.schneaggchatv3mp.chat.domain.SnailTrailPoint
import org.lerchenflo.schneaggchatv3mp.chat.domain.User
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserRepository
import org.lerchenflo.schneaggchatv3mp.chat.domain.WakeResult
import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.IdTimeStamp
import org.lerchenflo.schneaggchatv3mp.datasource.network.util.MediaDownloadThrottle
import org.lerchenflo.schneaggchatv3mp.datasource.network.util.trackConnectivity
import org.lerchenflo.schneaggchatv3mp.offlinequeue.domain.OfflineQueue
import org.lerchenflo.schneaggchatv3mp.offlinequeue.domain.QueuedAction
import org.lerchenflo.schneaggchatv3mp.offlinequeue.domain.QueuedActionSender
import org.lerchenflo.schneaggchatv3mp.utilities.media.PictureManager

/**
 * [UserRepository] on top of the local [UserLocalDataSource] and the server via [UserRemoteDataSource].
 * [syncUsers] stores the user rows through [UserResponseWriter], the same writer the socket
 * `UserChange` uses.
 */
class OfflineFirstUserRepository(
    private val userLocalDataSource: UserLocalDataSource,
    private val userResponseWriter: UserResponseWriter,
    private val userRemoteDataSource: UserRemoteDataSource,
    private val pictureManager: PictureManager,
    private val loggingRepository: Logger,
    private val mediaDownloadThrottle: MediaDownloadThrottle,
    private val offlineQueue: OfflineQueue,
) : UserRepository, QueuedActionSender {

    // ─── Reads ────────────────────────────────────────────────────────────────
    // With the own friend request steps that still wait for the connection laid over them

    override fun getUserByIdFlow(userId: String): Flow<User?> = combine(
        userLocalDataSource.getUserFlow(userId),
        offlineQueue.waitingFriendRequestsFlow(),
        SessionCache.ownUserIdFlow,
    ) { user, waiting, ownUserId -> user?.withWaitingFriendRequestOf(waiting, ownUserId) }

    override suspend fun getUserById(userId: String): User? =
        userLocalDataSource.getUserById(userId)
            ?.withWaitingFriendRequestOf(offlineQueue.waitingFriendRequestsFlow().first(), SessionCache.ownUserIdFlow.first())

    override fun getAllUsersFlow(searchTerm: String): Flow<List<User>> =
        userLocalDataSource.getAllUsersFlow(searchTerm).withWaitingFriendRequests(offlineQueue)

    override suspend fun getFriends(searchTerm: String): List<User> {
        return userLocalDataSource.getAllUsers().filter {
            it.name.contains(searchTerm, ignoreCase = true) // like getFriendsFlow's SQL LIKE
                    && it.friendshipStatus == FriendshipStatus.ACCEPTED
        }
    }

    override fun getFriendsFlow(searchTerm: String): Flow<List<User>> {
        return userLocalDataSource.getAllUsersFlow(searchTerm).map { users ->
            users.filter {
                it.friendshipStatus == FriendshipStatus.ACCEPTED
            }
        }
    }

    override fun getSnailTrailFlow(userId: String): Flow<List<SnailTrailPoint>> {
        return userLocalDataSource.getSnailTrailFlow(userId)
    }

    override val onlineFriendIdsFlow: StateFlow<Set<String>>
        get() = userLocalDataSource.onlineFriendIdsFlow

    // ─── User sync ────────────────────────────────────────────────────────────

    /**
     * The user mutations below run their own [syncUsers] outside DataSyncCoordinator's dataSyncLock,
     * so a full sync and a mutation's sync could otherwise run /users/sync at the same
     * time. This lock makes the second one wait. Lock order is always dataSyncLock -> this lock,
     * and nothing inside [syncUsers] calls [syncUsers] again (a Mutex is not reentrant).
     */
    private val userSyncLock = Mutex()

    /**
     * Execute a useridsync
     */
    override suspend fun syncUsers() {
        userSyncLock.withLock {

            SessionCache.requireLoggedIn() ?: return

            val localusers = userLocalDataSource.getuserchangeid()

            val userSyncResponse = userRemoteDataSource.userIdSync(localusers.map { (id, changedate) -> IdTimeStamp(id, changedate) }).trackConnectivity()

            val profilePicsToGet = emptyList<String>().toMutableList()

            when (userSyncResponse) {
                is DataResult.Error<*> -> {
                    loggingRepository.logWarning("userid sync error: ${userSyncResponse.error}")
                }
                is DataResult.Success<UserSyncResponse> -> {
                    userSyncResponse.data.updatedUsers.forEach { newUser ->
                        if (userResponseWriter.write(newUser)) {
                            profilePicsToGet += newUser.id
                        }
                    }

                    //Delete all non existing users
                    userSyncResponse.data.deletedUsers.forEach { userId ->
                        userResponseWriter.delete(userId)
                    }
                }
            }
            //println("profilepics to get count: ${profilePicsToGet.size}")

            if (profilePicsToGet.isNotEmpty()) {
                getProfilePicturesForUserIds(profilePicsToGet)
            }
        }
    }

    /**
     * Get the profile pics for all passed user ids from the server
     */
    override suspend fun getProfilePicturesForUserIds(userIds: List<String>){
        userIds.forEach { userId ->
            val savefilename = userId + USERPROFILEPICTURE_FILE_NAME
            when (val picture = mediaDownloadThrottle.download { userRemoteDataSource.getProfilePicForUserId(userId) }.trackConnectivity()) {
                is DataResult.Error<*> -> {loggingRepository.logWarning("Profilepic error for userid $userId")}
                is DataResult.Success<ByteArray> -> {
                    val filepath = pictureManager.savePictureToStorage(picture.data, savefilename)

                    userLocalDataSource.updateUserProfilePicUrl(userId, filepath)
                }
            }
        }
    }

    /**
     * Get missing profile pics (On ios after update installation, there are no more pictures).
     * User part of the MEDIA job in DataSyncCoordinator.dataSync (was AppRepository.getMissingPics).
     */
    override suspend fun fetchMissingProfilePictures() {
        // Check user profile pics
        val users = userLocalDataSource.getAllUsers()
        // A hidden picture (null timestamp) is never asked for: the server would only refuse it
        val missingPpUserIds = users.filter { user ->
            user.profilePicUpdatedAt != null && !pictureManager.checkImageExists(user.profilePictureUrl)
        }.map { it.id }

        if (missingPpUserIds.isNotEmpty()) {
            getProfilePicturesForUserIds(missingPpUserIds)
        }
    }


    override suspend fun getProfilePictureBytes(userId: String): DataResult<ByteArray, DataError> =
        userRemoteDataSource.getProfilePicForUserId(userId).trackConnectivity()


    // ─── Friends / profile ────────────────────────────────────────────────────

    /**
     * Get all availavble users from the server
     * @param searchTerm the searchterm which the user entered
     */
    override suspend fun getAvailableUsers(searchTerm: String, tagFilterIds: List<String>): DataResult<List<AvailableUser>, DataError> =
        userRemoteDataSource.getAvailableUsers(searchTerm, tagIds = tagFilterIds).trackConnectivity()
            .map { users -> users.map { it.toAvailableUser() } }

    /**
     * Send or accept friend request from / to an userid
     */
    /** Through the offline queue: shows at once, and without internet it is sent when the connection is back. */
    override suspend fun sendFriendRequest(friendId: String): EmptyDataResult<DataError> =
        offlineQueue.submit(friendRequestStep(friendId, approve = true)).asEmptyDataResult()

    /** Declines a friend request from [friendId] or takes back the own one; through the offline queue. */
    override suspend fun denyFriendRequest(friendId: String): EmptyDataResult<DataError> =
        offlineQueue.submit(friendRequestStep(friendId, approve = false)).asEmptyDataResult()

    private suspend fun friendRequestStep(userId: String, approve: Boolean) = QueuedAction.FriendRequest(
        userId = userId,
        userName = userLocalDataSource.getUserById(userId)?.displayName.orEmpty(),
        approve = approve,
    )

    // ─── Offline queue sender ─────────────────────────────────────────────────

    override fun handles(action: QueuedAction): Boolean = action is QueuedAction.FriendRequest

    override suspend fun send(action: QueuedAction): EmptyDataResult<DataError> {
        val step = action as? QueuedAction.FriendRequest
            ?: return DataResult.Error(DataError.BadRequest(debugInfo = "Not a friend request: $action"))
        val result = if (step.approve) userRemoteDataSource.sendFriendRequest(step.userId)
            else userRemoteDataSource.denyFriendRequest(step.userId)
        // Own sync instead of the full dataSync; can go once SchneaggchatV3server/Todo.md confirms the socket push.
        return result.onSuccess { syncUsers() }.asEmptyDataResult()
    }


    override suspend fun removeFriend(friendId: String): EmptyDataResult<DataError> =
        userRemoteDataSource.removeFriend(friendId).trackConnectivity()
            // Own sync instead of the full dataSync; can go once SchneaggchatV3server/Todo.md confirms the socket push.
            .onSuccess {
                syncUsers()
            }
            .asEmptyDataResult()


    override suspend fun changeUsername(newUsername: String): EmptyDataResult<DataError> =
        userRemoteDataSource.changeUsername(newUsername).trackConnectivity()
            // Own sync instead of the full dataSync; can go once SchneaggchatV3server/Todo.md confirms the socket push.
            .onSuccess {
                syncUsers()
            }
            .asEmptyDataResult()

    override suspend fun changeProfilePic(newPic: ByteArray): EmptyDataResult<DataError> =
        userRemoteDataSource.changeProfilePic(newPic).trackConnectivity()
            // Own sync instead of the full dataSync; can go once SchneaggchatV3server/Todo.md confirms the socket push.
            .onSuccess {
                syncUsers()
            }
            .asEmptyDataResult()

    /**
     * Change status and description. if userid = self then only status, else only description
     */
    override suspend fun changeUserDetails(
        userId: String,
        newStatus: String?,
        newDescription: String?,
        newEmail: String?,
        newBirthDate: String?,
        newNickName: String?,
        newPhoneNumber: String?,
        ): EmptyDataResult<DataError> =
        userRemoteDataSource.changeProfile(
            userId = userId,
            newStatus = newStatus,
            newDescription = newDescription,
            newEmail = newEmail,
            newBirthDate = newBirthDate,
            newNickName = newNickName,
            newPhoneNumber = newPhoneNumber,
        ).trackConnectivity()
            .asEmptyDataResult()


    // ─── Location sharing ─────────────────────────────────────────────────────

    // Location data itself is now pushed/pulled over the WebSocket (see GlobalViewModel's
    // location-tracking job and SocketConnectionMessage's LocationUpdate/FriendLocationChange/
    // FriendLocationsSnapshot handling), not via HTTP.

    /** Per-friend toggle: what we share with this specific friend (location, speed/heading, snail trail). */
    override suspend fun setLocationSharing(
        friendId: String,
        share: Boolean,
        shareSpeedHeading: Boolean,
        snailTrail: Boolean,
    ): EmptyDataResult<DataError> =
        userRemoteDataSource.shareLocation(friendId, share, shareSpeedHeading, snailTrail).trackConnectivity()
            // Optimistically reflect the new value locally so UI updates immediately;
            // the next /users/sync or UserChange socket push reconciles the authoritative value.
            .onSuccess {
                userLocalDataSource.getUserById(friendId)?.let { friend ->
                    userLocalDataSource.upsertUser(friend.copy(
                        locationShared = share,
                        shareSpeedHeading = shareSpeedHeading,
                        snailTrail = snailTrail,
                    ).toEntity())
                }
            }
            .asEmptyDataResult()

    /**
     * Disables location sharing towards every friend. User.locationShared is derived
     * server-side from whether any friend has share=true, so this is the real way to turn
     * sharing off entirely (there's no standalone global switch to write to anymore).
     */
    override suspend fun disableLocationSharingForAllFriends(): EmptyDataResult<DataError> {
        getFriends("").forEach { friend ->
            val result = setLocationSharing(friend.id, share = false, friend.shareSpeedHeading, friend.snailTrail)
            if (result is DataResult.Error) return result
        }
        return DataResult.Success(Unit)
    }

    // ─── Wake ─────────────────────────────────────────────────────────────────

    /**
     * Per-friend toggle: may this friend wake us. Stored on the friend's local row as
     * [UserEntity.wakeupEnabled] - on our own row that same column is the master switch instead.
     */
    override suspend fun setWakePermission(friendId: String, allowWake: Boolean): EmptyDataResult<DataError> =
        userRemoteDataSource.setWakePermission(friendId, allowWake).trackConnectivity()
            // Optimistic local write, reconciled by the next /users/sync or UserChange push.
            .onSuccess {
                userLocalDataSource.getUserById(friendId)?.let { friend ->
                    userLocalDataSource.upsertUser(friend.copy(wakeupEnabled = allowWake).toEntity())
                }
            }
            .asEmptyDataResult()

    /** Master switch: while off nobody can wake us, whatever the per-friend toggles say. */
    override suspend fun setWakeGlobal(enabled: Boolean): EmptyDataResult<DataError> =
        userRemoteDataSource.setWakeGlobal(enabled).trackConnectivity()
            .onSuccess {
                SessionCache.requireLoggedIn()?.userId?.let { ownId ->
                    userLocalDataSource.getUserById(ownId)?.let { own ->
                        userLocalDataSource.upsertUser(own.copy(wakeupEnabled = enabled).toEntity())
                    }
                }
            }
            .asEmptyDataResult()


    /**
     * Ask the server to wake a friend or a group. A successful response can still report that
     * nobody was reachable - see WakeOutcome. Errors are passed through rather than flattened,
     * because the caller needs to tell "not friends" (403) apart from a plain network failure.
     */
    override suspend fun sendWake(chatId: String, reason: String): DataResult<WakeResult, DataError> {
        return userRemoteDataSource.sendWake(chatId, reason).trackConnectivity().map { it.toWakeResult() }
    }
}

/** The own friend request steps that still wait for the connection, by user id. */
private fun OfflineQueue.waitingFriendRequestsFlow(): Flow<Map<String, QueuedAction.FriendRequest>> =
    waitingActions.map { actions -> actions.filterIsInstance<QueuedAction.FriendRequest>().associateBy { it.userId } }

private fun User.withWaitingFriendRequestOf(waiting: Map<String, QueuedAction.FriendRequest>, ownUserId: String?): User {
    val step = waiting[id] ?: return this
    return if (ownUserId == null) this else withWaitingFriendRequest(ownUserId, step.approve)
}

/** Every user with the own waiting friend request step laid over it (the chat list's pending requests use it too). */
internal fun Flow<List<User>>.withWaitingFriendRequests(offlineQueue: OfflineQueue): Flow<List<User>> =
    combine(this, offlineQueue.waitingFriendRequestsFlow(), SessionCache.ownUserIdFlow) { users, waiting, ownUserId ->
        if (waiting.isEmpty()) users else users.map { it.withWaitingFriendRequestOf(waiting, ownUserId) }
    }
