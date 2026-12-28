package org.lerchenflo.schneaggchatv3mp.games.domain.live

/** Owner of land nobody has claimed. */
const val IO_NO_OWNER = -1

enum class IoTile(val code: Char, val blocks: Boolean = false) {
    VOID('.', blocks = true),
    GRASS('g'),
    MOUNTAIN('m', blocks = true),
    WATER('w', blocks = true),
    FOREST('f'),
    HILL('h'),
    FIELD('e'),
    HOUSE('H'),
    LANDMARK('L');

    companion object {
        /** A tile this app version doesn't know is drawn and driven on like grass. */
        fun ofCode(code: Char): IoTile = entries.find { it.code == code } ?: GRASS
    }
}

/** Tile that belongs to no [IoRegion]. */
const val IO_NO_REGION = -1

/**
 * An area of the board. The team that owns more than half of it gets [points] again and again.
 * [centerX] and [centerY]: in the middle of one of its tiles, in tile units.
 */
data class IoRegion(val id: Int, val points: Int, val centerX: Double, val centerY: Double)

/** The square board of a round, row by row: a tile's index is y * [size] + x. [regionIds]: [IoRegion] of every tile. */
class IoMap(
    val size: Int,
    val radius: Double,
    val tiles: List<IoTile>,
    val regionIds: List<Int>,
    val regions: List<IoRegion>,
) {

    /** Middle of the board in tile units, also the middle of the zone. */
    val center: Double get() = size / 2.0

    fun tileAt(x: Double, y: Double): IoTile {
        val column = x.toInt()
        val row = y.toInt()
        if (x < 0 || y < 0 || column >= size || row >= size) return IoTile.VOID
        return tiles[row * size + column]
    }
}

/** One snail of the match. [standIn]: a bot steers it while its player is away. */
data class IoSlot(
    val slot: Int,
    val userId: String?,
    val bot: Boolean,
    val standIn: Boolean,
    val team: Int,
)

/** What lies on the board and is picked up by driving over it. */
enum class IoExtra(
    /** The others work by themselves. */
    val isUsedByTap: Boolean,
) {
    /** Survives one cut, only the trail is gone. */
    EXTRA_LIFE(isUsedByTap = false),

    /** Faster for a few seconds. */
    BOOST(isUsedByTap = true),

    /** Sees further for a few seconds. */
    LANTERN(isUsedByTap = true),
}

data class IoPickup(val id: Int, val extra: IoExtra, val tileIndex: Int)

/** A snail carries one at a time. [expiresAt]: gone then, even unused. */
data class IoHeldExtra(val slot: Int, val extra: IoExtra, val expiresAt: Long)

/** [extra] works for this snail right now. */
data class IoEffect(val slot: Int, val extra: IoExtra)

/** Uses the extra the own snail carries. */
data object IoUseExtra : LiveMove

/** The zone shrinks from [fromRadius] to [toRadius] between these two server times. */
data class IoZoneStep(val startAt: Long, val endAt: Long, val fromRadius: Double, val toRadius: Double)

/** What the client needs to move the own snail before the server's answer is there. */
data class IoTuning(
    val tickMillis: Long,
    /** Tiles per second. */
    val speed: Double,
    /** Radians per second. */
    val turnRate: Double,
    val boostFactor: Double,
    val hillFactor: Double,
    val respawnMillis: Long,
)

/** [x] and [y] in tile units, [angle] in radians (0 = right, pi/2 = down). */
data class IoSnail(
    val slot: Int,
    val x: Double,
    val y: Double,
    val angle: Double,
    val isProtected: Boolean,
    val isBoosted: Boolean,
)

data class IoScore(val points: Int, val kills: Int)

enum class IoFeedType {
    TRAIL_CUT,

    /** Somebody closed a loop around the snail. */
    ENCLOSED,

    /** A cut that only cost the trail. */
    EXTRA_SAVED,
    SELF_CRASH,
    ZONE_DEATH,
    ZONE_WARNING,
    ZONE_PHASE,
    REGION_TAKEN,
    TEAM_OUT,
    NEW_HOME,
    RESPAWN,

    /** The player of a snail that is out goes on with the bot of this slot; the old slot is in [IoFeedEvent.by]. */
    BOT_TAKEN,
}

/** [id] counts up within a round. */
data class IoFeedEvent(val id: Long, val type: IoFeedType, val slot: Int?, val by: Int?, val team: Int?)

data class IoPlayerResult(
    val slot: Int,
    val userId: String?,
    val points: Int,
    val kills: Int,
    val landTiles: Int,
    /** Null when the server didn't say. */
    val team: Int? = null,
)

/** [isAlive]: still in the game when the round ended. */
data class IoTeamResult(val team: Int, val score: Int, val isAlive: Boolean, val roundsWon: Int)

/** Result of a round or of the whole match. [winnerTeam] null: a draw. */
data class IoResult(
    val winnerTeam: Int?,
    val players: List<IoPlayerResult>,
    val teams: List<IoTeamResult>,
    /** When the next round starts; null after the last one. */
    val nextAt: Long? = null,
) {
    /** Somebody had as many points as the winner or more, but was already out. */
    val isWonByStayingAlive: Boolean
        get() {
            val winner = teams.find { it.team == winnerTeam } ?: return false
            return teams.any { !it.isAlive && it.team != winner.team && it.score >= winner.score }
        }
}

/** A line of the final list. Everyone of a team shares its [place]. */
data class IoPlacedPlayer(val place: Int, val result: IoPlayerResult)

/** Owner slot of every tile, [IO_NO_OWNER] = nobody. Never changed in place: new land is a new object. */
class IoLand(private val owners: ByteArray) {

    val size: Int get() = owners.size

    operator fun get(index: Int): Int = owners[index].toInt()

    /** [runs]: owner slot, first index, length. Parts outside the board are ignored. */
    fun with(runs: List<List<Int>>): IoLand {
        if (runs.isEmpty()) return this
        val changed = owners.copyOf()
        runs.forEach { run ->
            if (run.size < 3) return@forEach
            val (owner, start, length) = run
            for (index in start until start + length) {
                if (index in changed.indices) changed[index] = owner.toByte()
            }
        }
        return IoLand(changed)
    }

    companion object {
        fun empty(tileCount: Int) = IoLand(ByteArray(tileCount) { IO_NO_OWNER.toByte() })
    }
}

/** What a round starts with and what never changes in it, except who steers a snail ([slots]). */
data class IoRound(
    val round: Int,
    val startsAt: Long,
    val endsAt: Long,
    /** Until then nobody can die. */
    val protectionUntil: Long,
    val map: IoMap,
    val slots: List<IoSlot>,
    /** Empty: no zone. */
    val zone: List<IoZoneStep>,
    val tuning: IoTuning,
    /** 1: the match is this one round. */
    val roundsToWin: Int = 1,
) {
    /** Null without a zone. Before it shrinks for the first time it already lies around the whole board, so nobody is surprised by it. */
    fun zoneRadiusAt(serverTime: Long): Double? {
        val step = zone.lastOrNull { it.startAt <= serverTime } ?: return zone.firstOrNull()?.fromRadius
        if (serverTime >= step.endAt) return step.toRadius
        val progress = (serverTime - step.startAt).toDouble() / (step.endAt - step.startAt)
        return step.fromRadius + (step.toRadius - step.fromRadius) * progress
    }

    /** Where the zone stops after the running or the coming step; null once it doesn't shrink anymore. */
    fun nextZoneRadiusAt(serverTime: Long): Double? = zone.firstOrNull { serverTime < it.endAt }?.toRadius
}

/** Schneagg.io. A new object with every tick of the server (15 per second). */
data class IoMatch(
    /** Null only when the user came back into a lobby whose match is already over. */
    val round: IoRound?,
    val tick: Long = 0,
    /** The living snails. */
    val snails: List<IoSnail> = emptyList(),
    val land: IoLand = IoLand.empty(0),
    /** Tile indexes behind each snail since it left its land, by slot. */
    val trails: Map<Int, List<Int>> = emptyMap(),
    val scores: Map<Int, IoScore> = emptyMap(),
    /** Team by region id, only regions somebody holds. */
    val regionOwners: Map<Int, Int> = emptyMap(),
    val pickups: List<IoPickup> = emptyList(),
    val held: List<IoHeldExtra> = emptyList(),
    val effects: List<IoEffect> = emptyList(),
    /** The newest events, oldest first. */
    val feed: List<IoFeedEvent> = emptyList(),
    val roundResult: IoResult? = null,
    val end: IoResult? = null,
) : LiveMatch {

    /** By slot, null for a bot. */
    val userIds: Map<Int, String?>
        get() = round?.slots?.associate { it.slot to it.userId } ?: (end ?: roundResult)?.players.orEmpty().associate { it.slot to it.userId }

    fun slotOf(userId: String): IoSlot? = round?.slots?.find { it.userId == userId }

    fun snail(slot: Int): IoSnail? = snails.find { it.slot == slot }

    /** How much of the land that can be owned at all belongs to the [team], from 0 to 1. */
    fun landShare(team: Int): Float {
        val slots = round?.slots.orEmpty().filter { it.team == team }.map { it.slot }.toSet()
        val claimable = round?.map?.tiles.orEmpty().count { !it.blocks }
        val owned = (0 until land.size).count { land[it] in slots }
        return if (claimable == 0) 0f else owned.toFloat() / claimable
    }

    fun winners(result: IoResult): List<IoPlayerResult> =
        if (result.winnerTeam == null) emptyList() else result.players.filter { teamOf(it, result) == result.winnerTeam }

    /** Whoever opens the app again after the end only gets the result and no round. Then a slot is a team, as long as nobody plays together. */
    private fun teamOf(player: IoPlayerResult, result: IoResult): Int? {
        if (round != null) return round.slots.find { it.slot == player.slot }?.team
        return player.team ?: player.slot.takeIf { result.teams.size == result.players.size }
    }

    /** The players of a [result], best first: the winner can have fewer points than others, when those were out. */
    fun placed(result: IoResult): List<IoPlacedPlayer> {
        val bestTeamsFirst = result.teams
            .sortedWith(compareByDescending<IoTeamResult> { it.team == result.winnerTeam }.thenByDescending { it.roundsWon }.thenByDescending { it.score })
            .map { it.team }
        return result.players
            .map { IoPlacedPlayer(place = bestTeamsFirst.indexOf(teamOf(it, result)) + 1, result = it) }
            .sortedWith(compareBy<IoPlacedPlayer> { it.place }.thenByDescending { it.result.points }.thenByDescending { it.result.landTiles })
    }
}
