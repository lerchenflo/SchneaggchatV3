@file:OptIn(ExperimentalTime::class)

package org.lerchenflo.schneaggchatv3mp.chat.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.NetworkFriendshipStatus
import org.lerchenflo.schneaggchatv3mp.tags.domain.UserTag
import kotlin.time.ExperimentalTime

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey(autoGenerate = false)
    var id: String = "",

    var updatedAt: Long,
    // Null: the server hides this user's picture from the own user (their privacy setting)
    val profilePicUpdatedAt: Long?,

    var name: String = "",
    var nickName: String? = null,

    var description: String? = null,

    var status: String? = null,

    val profilePictureUrl: String,

    var locationLat: Double? = null,

    var locationLong: Double? = null,

    var locationDate: Long? = null,

    // Optional telemetry, all shown when available. Speed/heading are only ever populated when
    // the location-owner has "Advanced location sharing" enabled; altitude/battery/distance are
    // sent whenever location sharing is on at all.
    var locationSpeed: Double? = null, // meters/second
    var locationHeading: Double? = null, // degrees, 0-360
    var locationAltitude: Double? = null, // meters above sea level
    var locationBattery: Int? = null, // percent, 0-100
    var locationDistance24h: Double? = null, // meters traveled in the last 24h


    // friend stuff
    var frienshipStatus: NetworkFriendshipStatus?, //Current status of the friendship
    val requesterId: String?, //Who requested the friendship

    var locationShared: Boolean = false,

    // Per-friend advanced-location settings (what we share TOWARDS this friend)
    var shareSpeedHeading: Boolean = false,
    var snailTrail: Boolean = false,

    // A friend: may they wake the own user. The own user: the master switch
    var wakeupEnabled: Boolean = false,
    // The other direction: may the own user wake this friend
    val canWakeThisFriend: Boolean = true,


    // Epoch millis this friend was last seen online, null if unknown/never. Synced like any
    // other user field (via UserChange) - unrelated to live "online right now" presence, which
    // is never persisted (see UserLocalDataSource.onlineFriendIdsFlow).
    var lastSeen: Long? = null,

    var birthDate: String? = null,

    // Optional phone number, shared with accepted friends
    var phoneNumber: String? = null,

    var email: String? = null,
    var emailVerifiedAt: Long?,


    var createdAt: Long?,

    // Empty when none, or hidden from the own user by their tag privacy setting
    val tags: List<UserTag> = emptyList(),
    )