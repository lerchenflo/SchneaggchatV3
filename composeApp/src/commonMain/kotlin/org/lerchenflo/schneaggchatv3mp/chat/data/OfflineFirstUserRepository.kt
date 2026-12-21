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
import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.UserResponse
import org.lerchenflo.schneaggchatv3mp.datasource.network.util.MediaDownloadThrottle
import org.lerchenflo.schneaggchatv3mp.datasource.network.util.trackConnectivity
import org.lerchenflo.schneaggchatv3mp.offlinequeue.domain.OfflineQueue
import org.lerchenflo.schneaggchatv3mp.offlinequeue.domain.QueuedAction
import org.lerchenflo.schneaggchatv3mp.offlinequeue.domain.QueuedActionSender
import org.lerchenflo.schneaggchatv3mp.utilities.media.PictureManager
import org.lerchenflo.schneaggchatv3mp.utilities.media.versionedPictureName

/**
 * [UserRepository] on top of the local [UserLocalDataSource] and the server via [UserRemoteDataSource].
 * [syncUsers] and the answers of user changes store the user rows through [UserResponseWriter], the
 * same writer the socket `UserChange` uses.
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
     * The user changes below store their answer outside DataSyncCoordinator's dataSyncLock. This
     * lock makes them wait for a running [syncUsers], whose older rows would otherwise replace the
     * answer. Lock order is always dataSyncLock -> this lock, and nothing inside [syncUsers] or
     * [storeAnswer] takes it again (a Mutex is not reentrant).
     */
    private val userSyncLock = Mutex()

    /**
     * Execute a useridsync
     */
    override suspend fun syncUsers(): EmptyDataResult<DataError> {
        return userSyncLock.withLock {

            SessionCache.requireLoggedIn() ?: return DataResult.Success(Unit)

            val localusers = userLocalDataSource.getuserchangeid()

            val userSyncResponse = userRemoteDataSource.userIdSync(localusers.map { (id, changedate) -> IdTimeStamp(id, changedate) }).trackConnectivity()

            when (userSyncResponse) {
                is DataResult.Error<*> -> {
                    loggingRepository.logWarning("userid sync error: ${userSyncResponse.error}")
                }
                is DataResult.Success<UserSyncResponse> -> storeRows(userSyncResponse.data)
            }

            userSyncResponse.asEmptyDataResult()
        }
    }

    /** Stores the changed rows, removes the deleted ones and loads new profile pictures. Call under [userSyncLock]. */
    private suspend fun storeRows(rows: UserSyncResponse) {
        val changedPictureIds = rows.updatedUsers.filter { userResponseWriter.write(it) }.map { it.id }
        rows.deletedUsers.forEach { userResponseWriter.delete(it) }
        getProfilePicturesForUserIds(changedPictureIds)
    }

    // ─── Answers of user changes ──────────────────────────────────────────────

    /** Stores what a change answered with: the rows a sync would bring, without a second request. */
    private suspend fun storeAnswer(rows: UserSyncResponse) {
        userSyncLock.withLock {
            SessionCache.requireLoggedIn() ?: return
            storeRows(rows)
        }
    }

    private suspend fun storeAnswer(row: UserResponse) =
        storeAnswer(UserSyncResponse(updatedUsers = listOf(row), deletedUsers = emptyList()))

    /**
     * Stores the row of another user. A 409 only says that this user changed at the same moment, the
     * change itself can be saved: one sync brings the real state instead of an error. Not for the own
     * row, there a 409 is a taken username or e-mail.
     */
    private suspend fun DataResult<UserResponse, DataError>.storeOtherUser(): EmptyDataResult<DataError> {
        if (this is DataResult.Error && error is DataError.Conflict) {
            syncUsers()
            return DataResult.Success(Unit)
        }
        return onSuccess { storeAnswer(it) }.asEmptyDataResult()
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
                    pictureManager.savePictureToStorage(picture.data, savefilename)
                    // A new stored value per download, so every screen shows the changed picture
                    userLocalDataSource.updateUserProfilePicUrl(userId, versionedPictureName(savefilename))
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
        // Stored before the queue removes the action, else the screen falls back to the old state for a moment
        return if (step.approve) userRemoteDataSource.sendFriendRequest(step.userId).storeOtherUser()
            else userRemoteDataSource.denyFriendRequest(step.userId).onSuccess { storeAnswer(it) }.asEmptyDataResult()
    }


    override suspend fun removeFriend(friendId: String): EmptyDataResult<DataError> =
        userRemoteDataSource.removeFriend(friendId).trackConnectivity()
            .onSuccess { storeAnswer(it) }
            .asEmptyDataResult()


    override suspend fun changeUsername(newUsername: String): EmptyDataResult<DataError> =
        userRemoteDataSource.changeUsername(newUsername).trackConnectivity()
            .onSuccess { storeAnswer(it) }
            .asEmptyDataResult()

    override suspend fun changeProfilePic(newPic: ByteArray): EmptyDataResult<DataError> =
        userRemoteDataSource.changeProfilePic(newPic).trackConnectivity()
            .onSuccess { storeAnswer(it) }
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
        ): EmptyDataResult<DataError> {
        val result = userRemoteDataSource.changeProfile(
            userId = userId,
            newStatus = newStatus,
            newDescription = newDescription,
            newEmail = newEmail,
            newBirthDate = newBirthDate,
            newNickName = newNickName,
            newPhoneNumber = newPhoneNumber,
        ).trackConnectivity()
        return if (userId == SessionCache.requireLoggedIn()?.userId) {
            result.onSuccess { storeAnswer(it) }.asEmptyDataResult()
        } else {
            result.storeOtherUser()
        }
    }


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
            .onSuccess { storeAnswer(it) }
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
            .storeOtherUser()

    /** Master switch: while off nobody can wake us, whatever the per-friend toggles say. */
    override suspend fun setWakeGlobal(enabled: Boolean): EmptyDataResult<DataError> =
        userRemoteDataSource.setWakeGlobal(enabled).trackConnectivity()
            .onSuccess { storeAnswer(it) }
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
