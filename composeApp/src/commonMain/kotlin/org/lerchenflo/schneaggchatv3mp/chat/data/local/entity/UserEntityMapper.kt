package org.lerchenflo.schneaggchatv3mp.chat.data.local.entity

import org.lerchenflo.schneaggchatv3mp.chat.data.remote.dto.toFriendshipStatus
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.dto.toNetworkFriendshipStatus
import org.lerchenflo.schneaggchatv3mp.chat.domain.User
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserLocation

fun UserEntity.toUser(): User = User(
    id = this.id,
    lastChanged = this.updatedAt,
    name = this.name,
    nickName = this.nickName,
    description = this.description,
    status = this.status,
    location = run {
        val lat = this.locationLat
        val long = this.locationLong
        val date = this.locationDate
        if (lat != null && long != null && date != null) UserLocation(
            lat = lat,
            long = long,
            date = date,
            speed = this.locationSpeed,
            heading = this.locationHeading,
            altitude = this.locationAltitude,
            batteryLevel = this.locationBattery,
            distanceTraveled24h = this.locationDistance24h,
        ) else null
    },
    locationShared = this.locationShared,
    shareSpeedHeading = this.shareSpeedHeading,
    snailTrail = this.snailTrail,
    wakeupEnabled = this.wakeupEnabled,
    canWakeThisFriend = this.canWakeThisFriend,
    requesterId = this.requesterId,
    lastSeen = this.lastSeen,
    birthDate = this.birthDate,
    phoneNumber = this.phoneNumber,
    email = this.email,
    emailVerifiedAt = this.emailVerifiedAt,
    createdAt = this.createdAt,
    friendshipStatus = this.frienshipStatus?.toFriendshipStatus(),
    profilePictureUrl = this.profilePictureUrl,
    profilePicUpdatedAt = this.profilePicUpdatedAt,
    tags = this.tags,
)

/** Convert domain User back to UserEntity (for persistence) */
fun User.toEntity(): UserEntity = UserEntity(
    id = this.id,
    updatedAt = this.lastChanged,
    name = this.name,
    nickName = this.nickName,
    description = this.description,
    status = this.status,
    locationLat = this.location?.lat,
    locationLong = this.location?.long,
    locationDate = this.location?.date,
    locationSpeed = this.location?.speed,
    locationHeading = this.location?.heading,
    locationAltitude = this.location?.altitude,
    locationBattery = this.location?.batteryLevel,
    locationDistance24h = this.location?.distanceTraveled24h,
    locationShared = this.locationShared,
    shareSpeedHeading = this.shareSpeedHeading,
    snailTrail = this.snailTrail,
    wakeupEnabled = this.wakeupEnabled,
    canWakeThisFriend = this.canWakeThisFriend,
    requesterId = this.requesterId,
    lastSeen = this.lastSeen,
    birthDate = this.birthDate,
    phoneNumber = this.phoneNumber,
    email = this.email,
    emailVerifiedAt = this.emailVerifiedAt,
    frienshipStatus = this.friendshipStatus?.toNetworkFriendshipStatus(),
    createdAt = this.createdAt,
    profilePictureUrl = this.profilePictureUrl,
    profilePicUpdatedAt = this.profilePicUpdatedAt,
    tags = this.tags,
)