package org.lerchenflo.schneaggchatv3mp.games.data.live

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonClassDiscriminator
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RODEO_ON_HORSE
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RodeoAttack
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RodeoEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RodeoMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RodeoMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RodeoRaceMode
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RodeoRider
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RodeoStanding

/** Schneagg Rodeo online, server to app. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("t")
sealed interface RodeoLiveFrame {
    @Serializable
    @SerialName("start")
    data class Start(
        val startsAt: Long,
        val endsAt: Long,
        val mode: RodeoRaceMode = RodeoRaceMode.LAST_RIDER,
        val level: GameDifficulty = GameDifficulty.MEDIUM,
        val isAttackOn: Boolean = true,
        val riders: List<RodeoRiderDto> = emptyList(),
    ) : RodeoLiveFrame

    /** Only who changed, without who is out. */
    @Serializable
    @SerialName("riders")
    data class Riders(val riders: List<RodeoRiderDto> = emptyList()) : RodeoLiveFrame

    @Serializable
    @SerialName("attacked")
    data class Attacked(val id: Int, val fromId: String, val toId: String, val strength: Int) : RodeoLiveFrame

    /** Only for the owner. */
    @Serializable
    @SerialName("charges")
    data class Charges(val charges: Int) : RodeoLiveFrame

    @Serializable
    @SerialName("out")
    data class Out(val userId: String, val score: Int = 0) : RodeoLiveFrame

    /** The running match for who joins or comes back. */
    @Serializable
    @SerialName("snapshot")
    data class Snapshot(
        val startsAt: Long,
        val endsAt: Long,
        val mode: RodeoRaceMode = RodeoRaceMode.LAST_RIDER,
        val level: GameDifficulty = GameDifficulty.MEDIUM,
        val isAttackOn: Boolean = true,
        val riders: List<RodeoRiderDto> = emptyList(),
        val charges: Int = 0,
        val pending: List<RodeoAttackDto> = emptyList(),
    ) : RodeoLiveFrame

    @Serializable
    @SerialName("matchEnd")
    data class MatchEnd(val winnerIds: List<String> = emptyList(), val standings: List<RodeoStandingDto> = emptyList()) : RodeoLiveFrame
}

/** Schneagg Rodeo online, app to server. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("t")
sealed interface RodeoLiveInput {
    @Serializable
    @SerialName("ride")
    data class Ride(val score: Int, val distance: Int, val height: Int, val ride: String, val wounds: Int, val gap: Int) : RodeoLiveInput

    @Serializable
    @SerialName("charge")
    data class Charge(val number: Int) : RodeoLiveInput

    @Serializable
    @SerialName("attack")
    data class Attack(val targetId: String? = null) : RodeoLiveInput

    @Serializable
    @SerialName("struck")
    data class Struck(val id: Int) : RodeoLiveInput

    @Serializable
    @SerialName("out")
    data class Out(val score: Int, val seconds: Int) : RodeoLiveInput
}

@Serializable
data class RodeoRiderDto(
    val userId: String,
    val score: Int = 0,
    val distance: Int = 0,
    val height: Int = 0,
    val ride: String = RODEO_ON_HORSE,
    val wounds: Int = 0,
    val isOut: Boolean = false,
    val outAt: Long? = null,
)

@Serializable
data class RodeoAttackDto(val id: Int, val fromId: String, val toId: String, val strength: Int)

@Serializable
data class RodeoStandingDto(val userId: String, val place: Int, val score: Int = 0, val seconds: Int = 0, val sent: Int = 0, val received: Int = 0)

fun RodeoMatch?.after(frame: RodeoLiveFrame, ownUserId: String, serverNow: Long): RodeoMatch {
    val before = this ?: RodeoMatch()
    return when (frame) {
        is RodeoLiveFrame.Start -> RodeoMatch(
            startsAt = frame.startsAt,
            endsAt = frame.endsAt,
            mode = frame.mode,
            level = frame.level,
            isAttackOn = frame.isAttackOn,
            riders = frame.riders.map { it.toRider() },
        )
        is RodeoLiveFrame.Riders -> {
            val news = frame.riders.associateBy { it.userId }
            before.copy(riders = before.riders.map { rider -> news[rider.userId]?.toRider()?.copy(isOut = rider.isOut, outAt = rider.outAt) ?: rider })
        }
        is RodeoLiveFrame.Attacked ->
            if (frame.toId == ownUserId) before.copy(pending = before.pending + RodeoAttack(frame.id, frame.fromId, frame.toId, frame.strength)) else before
        is RodeoLiveFrame.Charges -> before.copy(charges = frame.charges)
        is RodeoLiveFrame.Out -> before.copy(
            riders = before.riders.map { if (it.userId == frame.userId) it.copy(score = frame.score, isOut = true, outAt = serverNow) else it },
        )
        is RodeoLiveFrame.Snapshot -> before.copy(
            startsAt = frame.startsAt,
            endsAt = frame.endsAt,
            mode = frame.mode,
            level = frame.level,
            isAttackOn = frame.isAttackOn,
            riders = frame.riders.map { it.toRider() },
            charges = frame.charges,
            pending = frame.pending.map { RodeoAttack(it.id, it.fromId, it.toId, it.strength) },
            end = null,
        )
        is RodeoLiveFrame.MatchEnd -> before.copy(
            end = RodeoEnd(
                winnerIds = frame.winnerIds.toSet(),
                standings = frame.standings.map { RodeoStanding(it.userId, it.place, it.score, it.seconds, it.sent, it.received) },
            ),
        )
    }
}

fun RodeoMove.toInput(): RodeoLiveInput = when (this) {
    is RodeoMove.Ride -> RodeoLiveInput.Ride(score, distance, height, ride, wounds, ravenGap)
    is RodeoMove.EarnCharge -> RodeoLiveInput.Charge(number)
    is RodeoMove.SendRavens -> RodeoLiveInput.Attack(targetId)
    is RodeoMove.Struck -> RodeoLiveInput.Struck(attackId)
    is RodeoMove.FallOut -> RodeoLiveInput.Out(score, seconds)
}

private fun RodeoRiderDto.toRider() = RodeoRider(userId, score, distance, height, ride, wounds, isOut, outAt)
