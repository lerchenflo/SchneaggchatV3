package org.lerchenflo.schneaggchatv3mp.games.data.live

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonClassDiscriminator
import org.lerchenflo.schneaggchatv3mp.games.domain.live.FallenTower
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TowerBar
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TowerBlock
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TowerDrop
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TowerDropped
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TowerEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TowerFall
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TowerMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TowerStanding
import org.lerchenflo.schneaggchatv3mp.games.domain.towerstack.BlockArea
import org.lerchenflo.schneaggchatv3mp.games.domain.towerstack.SlideAxis

/** Stack Tower, server to app. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("t")
sealed interface TowerFrame {
    @Serializable
    @SerialName("towerStart")
    data class TowerStart(val tower: Int, val towers: Int, val order: List<String> = emptyList(), val blocks: List<TowerBlockDto> = emptyList()) : TowerFrame

    @Serializable
    @SerialName("bar")
    data class Bar(val tower: Int, val bar: TowerBarDto) : TowerFrame

    @Serializable
    @SerialName("placed")
    data class Placed(val tower: Int, val turn: Int, val block: TowerBlockDto, val droppedPosition: Float) : TowerFrame

    @Serializable
    @SerialName("fallen")
    data class Fallen(
        val tower: Int,
        val turn: Int,
        val userId: String,
        val droppedPosition: Float,
        val height: Int = 0,
        val isTooSlow: Boolean = false,
        val standings: List<TowerStandingDto> = emptyList(),
        val nextAt: Long? = null,
    ) : TowerFrame

    /** The running match for who joins or comes back. */
    @Serializable
    @SerialName("snapshot")
    data class Snapshot(
        val tower: Int,
        val towers: Int,
        val order: List<String> = emptyList(),
        val blocks: List<TowerBlockDto> = emptyList(),
        val bar: TowerBarDto? = null,
        val standings: List<TowerStandingDto> = emptyList(),
        val lastFall: Fallen? = null,
    ) : TowerFrame

    @Serializable
    @SerialName("matchEnd")
    data class MatchEnd(
        val winnerIds: List<String> = emptyList(),
        val standings: List<TowerStandingDto> = emptyList(),
        val towers: List<FallenTowerDto> = emptyList(),
    ) : TowerFrame
}

/** Stack Tower, app to server. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("t")
sealed interface TowerInput {
    @Serializable
    @SerialName("drop")
    data class Drop(val turn: Int, val slideMillis: Long) : TowerInput
}

@Serializable
data class TowerBlockDto(val userId: String? = null, val x: Float, val z: Float, val width: Float, val depth: Float, val isPerfect: Boolean = false)

@Serializable
data class TowerBarDto(
    val turn: Int,
    val userId: String,
    val axis: SlideAxis,
    val width: Float,
    val depth: Float,
    val speed: Float,
    val fromEnd: Boolean = false,
    val startsAt: Long,
    val endsAt: Long,
)

@Serializable
data class TowerStandingDto(val userId: String, val place: Int, val falls: Int = 0, val perfects: Int = 0, val blocks: Int = 0)

@Serializable
data class FallenTowerDto(val height: Int, val blamedId: String)

fun TowerMatch?.after(frame: TowerFrame): TowerMatch {
    val before = this ?: TowerMatch()
    return when (frame) {
        is TowerFrame.TowerStart -> TowerMatch(
            tower = frame.tower,
            towers = frame.towers,
            order = frame.order,
            blocks = frame.blocks.map { it.toBlock() },
            // The first tower of a rematch comes right after the end of the last match
            standings = if (before.end == null) before.standings else emptyList(),
        )
        is TowerFrame.Bar -> before.copy(bar = frame.bar.toBar())
        is TowerFrame.Placed -> before.copy(
            blocks = before.blocks + frame.block.toBlock(),
            bar = null,
            lastDropped = before.dropped(frame.turn, frame.droppedPosition),
        )
        is TowerFrame.Fallen -> before.copy(
            bar = null,
            lastDropped = before.dropped(frame.turn, frame.droppedPosition),
            fall = frame.toFall(),
            standings = frame.standings.map { it.toStanding() },
        )
        is TowerFrame.Snapshot -> TowerMatch(
            tower = frame.tower,
            towers = frame.towers,
            order = frame.order,
            blocks = frame.blocks.map { it.toBlock() },
            bar = frame.bar?.toBar(),
            fall = frame.lastFall?.takeIf { frame.bar == null && it.tower == frame.tower }?.toFall(),
            standings = frame.standings.map { it.toStanding() },
        )
        is TowerFrame.MatchEnd -> before.copy(
            end = TowerEnd(frame.winnerIds, frame.standings.map { it.toStanding() }, frame.towers.map { FallenTower(it.height, it.blamedId) }),
        )
    }
}

fun TowerDrop.toInput(): TowerInput = TowerInput.Drop(turn = turn, slideMillis = slideMillis)

private fun TowerMatch.dropped(turn: Int, position: Float): TowerDropped? {
    val dropped = bar ?: return null
    val below = blocks.lastOrNull() ?: return null
    return TowerDropped(turn, dropped.userId, dropped.axis, below.area.with(dropped.axis, position))
}

private fun TowerBlockDto.toBlock() = TowerBlock(userId, BlockArea(x = x, z = z, width = width, depth = depth), isPerfect)

private fun TowerBarDto.toBar() = TowerBar(
    turn = turn,
    userId = userId,
    axis = axis,
    size = if (axis == SlideAxis.X) width else depth,
    speed = speed,
    fromEnd = fromEnd,
    startsAt = startsAt,
    endsAt = endsAt,
)

private fun TowerStandingDto.toStanding() = TowerStanding(userId, place, falls, perfects, blocks)

private fun TowerFrame.Fallen.toFall() = TowerFall(userId, height, isTooSlow, nextAt)
