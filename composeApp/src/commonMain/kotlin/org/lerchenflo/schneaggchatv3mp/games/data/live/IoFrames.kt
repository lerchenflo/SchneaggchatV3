package org.lerchenflo.schneaggchatv3mp.games.data.live

import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.math.hypot
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonClassDiscriminator
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IO_NO_REGION
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoEffect
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoExtra
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoFeedEvent
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoFeedType
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoHeldExtra
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoLand
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoMap
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoPickup
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoPlayerResult
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoRegion
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoResult
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoRound
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoScore
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoSlot
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoSnail
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoTeamResult
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoTile
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoTuning
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoZoneStep

private const val MAX_FEED_EVENTS = 6

private const val FLAG_PROTECTED = 1
private const val FLAG_BOOSTED = 2

/** 255 on the wire. */
private const val NO_REGION_BYTE: Byte = -1

/** Schneagg.io, server to app. Rows are plain number lists to keep the 15 ticks per second small. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("t")
sealed interface IoFrame {
    @Serializable
    @SerialName("roundStart")
    data class RoundStart(
        val round: Int = 1,
        val startsAt: Long,
        val protectionUntil: Long = 0,
        val endsAt: Long,
        val map: MapDto,
        val slots: List<SlotDto>,
        val zone: List<ZoneStepDto> = emptyList(),
        val tuning: TuningDto,
        val roundsToWin: Int = 1,
    ) : IoFrame

    /** After [RoundStart] for everyone who comes into a running round. */
    @Serializable
    @SerialName("snapshot")
    data class Snapshot(
        val tick: Long,
        val owners: List<List<Int>> = emptyList(),
        val trails: List<List<Int>> = emptyList(),
        val snails: List<List<Double>> = emptyList(),
        val scores: List<List<Int>> = emptyList(),
        val regionOwners: List<List<Int>> = emptyList(),
        val pickups: List<PickupDto> = emptyList(),
        val held: List<HeldExtraDto> = emptyList(),
        val effects: List<EffectDto> = emptyList(),
    ) : IoFrame

    /** Null lists haven't changed. */
    @Serializable
    @SerialName("tick")
    data class Tick(
        val tick: Long,
        val snails: List<List<Double>> = emptyList(),
        val trailAdd: List<List<Int>> = emptyList(),
        val trailClear: List<Int> = emptyList(),
        val own: List<List<Int>> = emptyList(),
        val scores: List<List<Int>>? = null,
        val regionOwners: List<List<Int>> = emptyList(),
        val slots: List<SlotDto>? = null,
        val pickups: List<PickupDto>? = null,
        val held: List<HeldExtraDto>? = null,
        val effects: List<EffectDto>? = null,
        val feed: List<FeedEventDto> = emptyList(),
    ) : IoFrame

    @Serializable
    @SerialName("roundEnd")
    data class RoundEnd(
        val winnerTeam: Int? = null,
        val results: List<PlayerResultDto> = emptyList(),
        val teamResults: List<TeamResultDto> = emptyList(),
        val nextAt: Long? = null,
    ) : IoFrame

    @Serializable
    @SerialName("matchEnd")
    data class MatchEnd(
        val winnerTeam: Int? = null,
        val results: List<PlayerResultDto> = emptyList(),
        val teamResults: List<TeamResultDto> = emptyList(),
    ) : IoFrame
}

/** Schneagg.io, app to server. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("t")
sealed interface IoInput {
    @Serializable
    @SerialName("steer")
    data class Steer(
        val angle: Double,
        // An older server gets neither of the two, a newer one refuses one without the other
        @EncodeDefault(EncodeDefault.Mode.NEVER) val x: Double? = null,
        @EncodeDefault(EncodeDefault.Mode.NEVER) val y: Double? = null,
    ) : IoInput

    @Serializable
    @SerialName("useExtra")
    data object UseExtra : IoInput
}

@Serializable
data class MapDto(
    val size: Int,
    val radius: Double,
    /** One letter per tile. */
    val tiles: String,
    /** Base64, one byte per tile. */
    val regionIds: String = "",
    val regions: List<RegionDto> = emptyList(),
)

@Serializable
data class RegionDto(val id: Int, val points: Int = 0)

@Serializable
data class SlotDto(
    val slot: Int,
    val userId: String? = null,
    val bot: Boolean = false,
    val standIn: Boolean = false,
    val team: Int,
    val shade: Int = 0,
)

@Serializable
data class ZoneStepDto(val startAt: Long, val endAt: Long, val fromRadius: Double, val toRadius: Double)

@Serializable
data class TuningDto(
    val tickMillis: Double,
    val speed: Double,
    val turnRate: Double,
    val boostFactor: Double = 1.0,
    val hillFactor: Double = 1.0,
    val respawnMs: Long = 0,
)

/** [type]: name of an [IoExtra], as in the two below. [idx]: tile index. */
@Serializable
data class PickupDto(val id: Int, val type: String, val idx: Int)

@Serializable
data class HeldExtraDto(val slot: Int, val type: String, val expiresAt: Long)

@Serializable
data class EffectDto(val slot: Int, val type: String)

@Serializable
data class FeedEventDto(val e: String, val slot: Int? = null, val by: Int? = null, val team: Int? = null)

@Serializable
data class PlayerResultDto(
    val slot: Int,
    val userId: String? = null,
    val team: Int? = null,
    val points: Int = 0,
    val kills: Int = 0,
    val landTiles: Int = 0,
)

@Serializable
data class TeamResultDto(val team: Int, val score: Int = 0, val alive: Boolean = true, val roundsWon: Int = 0)

/** The match after [frame]; frames about a round this device knows nothing of change nothing. */
fun IoMatch?.after(frame: IoFrame): IoMatch? = when (frame) {
    is IoFrame.RoundStart -> frame.toMatch()
    is IoFrame.Snapshot -> this?.copy(
        tick = frame.tick,
        snails = frame.snails.mapNotNull { it.toSnail() },
        land = IoLand.empty(land.size).with(frame.owners),
        trails = emptyMap<Int, List<Int>>().withAdded(frame.trails),
        scores = frame.scores.toScores(),
        regionOwners = emptyMap<Int, Int>().withChangedOwners(frame.regionOwners),
        pickups = frame.pickups.mapNotNull { it.toPickup() },
        held = frame.held.mapNotNull { it.toHeldExtra() },
        effects = frame.effects.mapNotNull { it.toEffect() },
    )
    is IoFrame.Tick -> this?.afterTick(frame)
    is IoFrame.RoundEnd -> this?.copy(roundResult = resultOf(frame.winnerTeam, frame.results, frame.teamResults, frame.nextAt))
    is IoFrame.MatchEnd ->
        (this ?: IoMatch(round = null)).copy(end = resultOf(frame.winnerTeam, frame.results, frame.teamResults))
}

private fun IoMatch.afterTick(frame: IoFrame.Tick): IoMatch {
    val firstFeedId = (feed.lastOrNull()?.id ?: 0) + 1
    val newEvents = frame.feed.mapNotNull { it.toEventOrNull() }
        .mapIndexed { index, event -> event.copy(id = firstFeedId + index) }
    return copy(
        round = if (frame.slots == null) round else round?.withChangedSlots(frame.slots),
        tick = frame.tick,
        snails = frame.snails.mapNotNull { it.toSnail() },
        land = land.with(frame.own),
        // Cleared first: a snail that closed its area can already be out again
        trails = (trails - frame.trailClear.toSet()).withAdded(frame.trailAdd),
        scores = if (frame.scores == null) scores else scores + frame.scores.toScores(),
        regionOwners = regionOwners.withChangedOwners(frame.regionOwners),
        pickups = frame.pickups?.mapNotNull { it.toPickup() } ?: pickups,
        held = frame.held?.mapNotNull { it.toHeldExtra() } ?: held,
        effects = frame.effects?.mapNotNull { it.toEffect() } ?: effects,
        feed = if (newEvents.isEmpty()) feed else (feed + newEvents).takeLast(MAX_FEED_EVENTS),
    )
}

private fun IoRound.withChangedSlots(changed: List<SlotDto>): IoRound {
    val bySlot = changed.associateBy { it.slot }
    return copy(slots = slots.map { bySlot[it.slot]?.toSlot() ?: it })
}

private fun IoFrame.RoundStart.toMatch() = IoMatch(
    round = IoRound(
        round = round,
        startsAt = startsAt,
        endsAt = endsAt,
        protectionUntil = protectionUntil,
        map = map.toMap(),
        slots = slots.map { it.toSlot() },
        zone = zone.map { IoZoneStep(it.startAt, it.endAt, it.fromRadius, it.toRadius) },
        tuning = IoTuning(
            tickMillis = tuning.tickMillis.toLong(),
            speed = tuning.speed,
            turnRate = tuning.turnRate,
            boostFactor = tuning.boostFactor,
            hillFactor = tuning.hillFactor,
            respawnMillis = tuning.respawnMs,
        ),
        roundsToWin = roundsToWin,
    ),
    land = IoLand.empty(map.size * map.size),
)

@OptIn(ExperimentalEncodingApi::class)
private fun MapDto.toMap(): IoMap {
    val bytes = Base64.decode(regionIds)
    val idByTile = List(tiles.length) { index -> bytes.getOrNull(index)?.takeIf { it != NO_REGION_BYTE }?.toInt() ?: IO_NO_REGION }
    val tilesByRegion = idByTile.indices.groupBy { idByTile[it] }
    return IoMap(
        size = size,
        radius = radius,
        tiles = tiles.map(IoTile::ofCode),
        regionIds = idByTile,
        regions = regions.mapNotNull { region -> tilesByRegion[region.id]?.let { region.toRegion(it, size) } },
    )
}

/** The middle of a bent area can lie outside of it, so its nearest tile counts as the center. */
private fun RegionDto.toRegion(tiles: List<Int>, mapSize: Int): IoRegion {
    val middleColumn = tiles.map { it % mapSize }.average()
    val middleRow = tiles.map { it / mapSize }.average()
    val center = tiles.minBy { hypot(it % mapSize - middleColumn, it / mapSize - middleRow) }
    return IoRegion(id = id, points = points, centerX = center % mapSize + 0.5, centerY = center / mapSize + 0.5)
}

private fun SlotDto.toSlot() = IoSlot(slot, userId, bot, standIn, team, shade)

/** Row: slot, x, y, angle, flags. */
private fun List<Double>.toSnail(): IoSnail? {
    if (size < 4) return null
    val flags = getOrNull(4)?.toInt() ?: 0
    return IoSnail(
        slot = this[0].toInt(),
        x = this[1],
        y = this[2],
        angle = this[3],
        isProtected = flags and FLAG_PROTECTED != 0,
        isBoosted = flags and FLAG_BOOSTED != 0,
    )
}

/** Rows: slot, then tile indexes. */
private fun Map<Int, List<Int>>.withAdded(rows: List<List<Int>>): Map<Int, List<Int>> {
    if (rows.isEmpty()) return this
    val changed = toMutableMap()
    rows.forEach { row ->
        val slot = row.firstOrNull() ?: return@forEach
        changed[slot] = changed[slot].orEmpty() + row.drop(1)
    }
    return changed
}

/** Rows: region id, team; -1 when nobody holds it anymore. */
private fun Map<Int, Int>.withChangedOwners(rows: List<List<Int>>): Map<Int, Int> {
    if (rows.isEmpty()) return this
    val changed = rows.filter { it.size >= 2 }.associate { (regionId, team) -> regionId to team }
    return (this + changed).filterValues { it >= 0 }
}

/** Rows: slot, points, kills. */
private fun List<List<Int>>.toScores(): Map<Int, IoScore> =
    filter { it.size >= 3 }.associate { (slot, points, kills) -> slot to IoScore(points, kills) }

/** Null for an extra this app version doesn't know. */
private fun extraOf(type: String): IoExtra? = IoExtra.entries.find { it.name == type }

private fun PickupDto.toPickup(): IoPickup? = extraOf(type)?.let { IoPickup(id = id, extra = it, tileIndex = idx) }

private fun HeldExtraDto.toHeldExtra(): IoHeldExtra? = extraOf(type)?.let { IoHeldExtra(slot = slot, extra = it, expiresAt = expiresAt) }

private fun EffectDto.toEffect(): IoEffect? = extraOf(type)?.let { IoEffect(slot = slot, extra = it) }

/** Null for an event this app version doesn't know. */
private fun FeedEventDto.toEventOrNull(): IoFeedEvent? =
    IoFeedType.entries.find { it.name == e }?.let { IoFeedEvent(id = 0, type = it, slot = slot, by = by, team = team) }

private fun resultOf(winnerTeam: Int?, players: List<PlayerResultDto>, teams: List<TeamResultDto>, nextAt: Long? = null) = IoResult(
    winnerTeam = winnerTeam,
    players = players.map { IoPlayerResult(it.slot, it.userId, it.points, it.kills, it.landTiles, it.team) },
    teams = teams.map { IoTeamResult(it.team, it.score, it.alive, it.roundsWon) },
    nextAt = nextAt,
)
