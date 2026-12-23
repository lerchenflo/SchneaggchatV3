package org.lerchenflo.schneaggchatv3mp.games.data.live

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonClassDiscriminator
import org.lerchenflo.schneaggchatv3mp.games.domain.live.Maze
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazeDirection
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazeStep
import org.lerchenflo.schneaggchatv3mp.games.domain.live.OTHERS_LATE_MILLIS
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SALT_TRAIL_MILLIS
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SaltEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SaltMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SaltMeeting
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SaltMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SaltPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SaltPlayer
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SaltSabotage
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SaltSaid
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SaltStanding
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SaltTask
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SaltTrail
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SaltVote
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SaltVoteEnd

/** The running and the next one, and what the others are still shown doing, see [OTHERS_LATE_MILLIS]. */
private const val STEPS_KEPT = 4

/** Salt!, server to app. Everybody gets only what they can see and know. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("t")
sealed interface SaltFrame {
    @Serializable
    @SerialName("start")
    data class Start(
        val startsAt: Long,
        val columns: Int,
        val map: List<String>,
        val players: List<SaltPlayerDto>,
        val isImpostor: Boolean = false,
        val partnerIds: Set<Int> = emptySet(),
        val tasks: List<SaltTaskDto> = emptyList(),
        val done: Int = 0,
        val total: Int = 0,
        val saltAt: Long? = null,
        val sabotageAt: Long? = null,
        val bellLeft: Int = 0,
    ) : SaltFrame

    @Serializable
    @SerialName("steps")
    data class Steps(val steps: List<MazeStepDto> = emptyList()) : SaltFrame

    @Serializable
    @SerialName("gone")
    data class Gone(val ids: Set<Int> = emptySet()) : SaltFrame

    @Serializable
    @SerialName("busy")
    data class Busy(val id: Int, val station: Int? = null) : SaltFrame

    @Serializable
    @SerialName("puddle")
    data class Puddle(val id: Int, val tile: Int) : SaltFrame

    @Serializable
    @SerialName("progress")
    data class Progress(val done: Int, val total: Int) : SaltFrame

    @Serializable
    @SerialName("taskDone")
    data class TaskDone(val station: Int) : SaltFrame

    @Serializable
    @SerialName("salted")
    data class Salted(val id: Int, val byId: Int? = null) : SaltFrame

    @Serializable
    @SerialName("saltAt")
    data class SaltAt(val at: Long) : SaltFrame

    @Serializable
    @SerialName("sabotage")
    data class Sabotage(val kind: SaltSabotage, val until: Long, val nextAt: Long? = null) : SaltFrame

    @Serializable
    @SerialName("meeting")
    data class Meeting(val byId: Int, val puddleOfId: Int? = null, val endsAt: Long, val outIds: Set<Int> = emptySet()) : SaltFrame

    @Serializable
    @SerialName("said")
    data class Said(val id: Int, val text: String) : SaltFrame

    @Serializable
    @SerialName("voted")
    data class Voted(val id: Int) : SaltFrame

    @Serializable
    @SerialName("voteEnd")
    data class VoteEnd(val votes: List<SaltVoteDto> = emptyList(), val outId: Int? = null, val wasImpostor: Boolean? = null, val nextAt: Long = 0) : SaltFrame

    /** Slime that came into sight only now; the rest is known from the steps. */
    @Serializable
    @SerialName("trails")
    data class Trails(val pieces: List<SaltTrailDto> = emptyList()) : SaltFrame

    /** Everybody is back at the start after a meeting. */
    @Serializable
    @SerialName("back")
    data class Back(
        val startsAt: Long,
        val players: List<SaltTileDto> = emptyList(),
        val outIds: Set<Int> = emptySet(),
        val saltAt: Long? = null,
        val bellLeft: Int = 0,
    ) : SaltFrame

    /** The running match for who joins or comes back. */
    @Serializable
    @SerialName("snapshot")
    data class Snapshot(
        val phase: SaltPhase = SaltPhase.PLAY,
        val startsAt: Long = 0,
        val columns: Int,
        val map: List<String>,
        val players: List<SaltPlayerDto>,
        val isImpostor: Boolean = false,
        val partnerIds: Set<Int> = emptySet(),
        val tasks: List<SaltTaskDto> = emptyList(),
        val done: Int = 0,
        val total: Int = 0,
        val saltAt: Long? = null,
        val sabotageAt: Long? = null,
        val bellLeft: Int = 0,
        val steps: List<MazeStepDto> = emptyList(),
        val trails: List<SaltTrailDto> = emptyList(),
        val busy: List<Busy> = emptyList(),
        val aliveIds: Set<Int> = emptySet(),
        val puddles: List<Puddle> = emptyList(),
        val meeting: Meeting? = null,
        val said: List<Said> = emptyList(),
        val votedIds: Set<Int> = emptySet(),
        val voteEnd: VoteEnd? = null,
        val sabotage: Sabotage? = null,
    ) : SaltFrame

    @Serializable
    @SerialName("matchEnd")
    data class MatchEnd(
        val winner: SaltSide,
        val impostorIds: List<String> = emptyList(),
        val winnerIds: List<String> = emptyList(),
        val standings: List<SaltStandingDto> = emptyList(),
    ) : SaltFrame
}

/** Salt!, app to server. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("t")
sealed interface SaltInput {
    @Serializable
    @SerialName("walk")
    data class Walk(val direction: MazeDirection?) : SaltInput

    @Serializable
    @SerialName("taskStart")
    data class TaskStart(val station: Int) : SaltInput

    @Serializable
    @SerialName("taskDone")
    data class TaskDone(val station: Int) : SaltInput

    @Serializable
    @SerialName("salt")
    data class Salt(val id: Int) : SaltInput

    @Serializable
    @SerialName("report")
    data object Report : SaltInput

    @Serializable
    @SerialName("bell")
    data object Bell : SaltInput

    @Serializable
    @SerialName("sabotage")
    data class Sabotage(val kind: SaltSabotage) : SaltInput

    @Serializable
    @SerialName("say")
    data class Say(val text: String) : SaltInput

    @Serializable
    @SerialName("vote")
    data class Vote(val id: Int?) : SaltInput
}

@Serializable
enum class SaltSide { SNAILS, IMPOSTORS }

@Serializable
data class SaltPlayerDto(val id: Int, val userId: String, val tile: Int? = null)

@Serializable
data class SaltTileDto(val id: Int, val tile: Int)

@Serializable
data class SaltTrailDto(val id: Int, val tile: Int, val to: Int, val at: Long)

@Serializable
data class SaltTaskDto(val station: Int, val isDone: Boolean = false)

@Serializable
data class SaltVoteDto(val id: Int, val forId: Int? = null)

@Serializable
data class SaltStandingDto(val userId: String, val place: Int, val tasks: Int = 0, val salted: Int = 0, val isImpostor: Boolean = false)

fun SaltMatch?.after(frame: SaltFrame): SaltMatch {
    val before = this ?: SaltMatch()
    return when (frame) {
        is SaltFrame.Start -> SaltMatch(
            startsAt = frame.startsAt,
            map = Maze(frame.columns, frame.map),
            players = frame.players.map { it.toPlayer() },
            isImpostor = frame.isImpostor,
            partnerIds = frame.partnerIds,
            tasks = frame.tasks.map { SaltTask(it.station, it.isDone) },
            done = frame.done,
            total = frame.total,
            saltAt = frame.saltAt ?: 0,
            sabotageAt = frame.sabotageAt ?: 0,
            bellsLeft = frame.bellLeft,
        )
        is SaltFrame.Steps -> before.copy(
            steps = before.steps + frame.steps.groupBy { it.id }.mapValues { (id, new) ->
                val known = if (id in before.hiddenIds) emptyList() else before.steps[id].orEmpty()
                (known + new.map { it.toSaltStep() }).takeLast(STEPS_KEPT)
            },
            hiddenIds = before.hiddenIds - frame.steps.map { it.id }.toSet(),
        ).withTrails(frame.steps.filter { it.from != it.to && it.id !in before.outIds }.map { SaltTrail(it.id, it.from, it.to, it.at) })
        is SaltFrame.Trails -> before.withTrails(frame.pieces.map { it.toTrail() })
        is SaltFrame.Gone -> before.copy(hiddenIds = before.hiddenIds + frame.ids, busyAt = before.busyAt - frame.ids)
        is SaltFrame.Busy -> before.copy(busyAt = frame.station?.let { before.busyAt + (frame.id to it) } ?: (before.busyAt - frame.id))
        is SaltFrame.Puddle -> before.copy(puddles = before.puddles + (frame.id to frame.tile))
        is SaltFrame.Progress -> before.copy(done = frame.done, total = frame.total)
        is SaltFrame.TaskDone -> before.copy(tasks = before.tasks.map { if (it.station == frame.station) it.copy(isDone = true) else it })
        is SaltFrame.Salted -> before.copy(outIds = before.outIds + frame.id, busyAt = before.busyAt - frame.id)
        is SaltFrame.SaltAt -> before.copy(saltAt = frame.at)
        is SaltFrame.Sabotage -> before.copy(sabotage = frame.kind, sabotageUntil = frame.until, sabotageAt = frame.nextAt ?: before.sabotageAt)
        is SaltFrame.Meeting -> before.copy(phase = SaltPhase.MEETING, meeting = frame.toMeeting(), outIds = frame.outIds, busyAt = emptyMap())
        is SaltFrame.Said -> before.withMeeting { copy(said = said + SaltSaid(frame.id, frame.text)) }
        is SaltFrame.Voted -> before.withMeeting { copy(votedIds = votedIds + frame.id) }
        is SaltFrame.VoteEnd -> before.withMeeting { copy(voteEnd = frame.toVoteEnd()) }.copy(phase = SaltPhase.RESULT)
        is SaltFrame.Back -> before.copy(
            phase = SaltPhase.PLAY,
            startsAt = frame.startsAt,
            players = before.players.map { player -> player.copy(startTile = frame.players.find { it.id == player.id }?.tile ?: player.startTile) },
            steps = emptyMap(),
            trails = emptyList(),
            hiddenIds = emptySet(),
            busyAt = emptyMap(),
            puddles = emptyMap(),
            outIds = frame.outIds,
            saltAt = frame.saltAt ?: before.saltAt,
            bellsLeft = frame.bellLeft,
            meeting = null,
        )
        is SaltFrame.Snapshot -> frame.toMatch()
        is SaltFrame.MatchEnd -> before.copy(
            end = SaltEnd(
                haveSnailsWon = frame.winner == SaltSide.SNAILS,
                impostorIds = frame.impostorIds,
                winnerIds = frame.winnerIds,
                standings = frame.standings.map { SaltStanding(it.userId, it.place, it.tasks, it.salted, it.isImpostor) },
            ),
        )
    }
}

fun SaltMove.toInput(): SaltInput = when (this) {
    is SaltMove.Walk -> SaltInput.Walk(direction)
    is SaltMove.StartTask -> SaltInput.TaskStart(station)
    is SaltMove.FinishTask -> SaltInput.TaskDone(station)
    is SaltMove.Salt -> SaltInput.Salt(id)
    SaltMove.Report -> SaltInput.Report
    SaltMove.RingBell -> SaltInput.Bell
    is SaltMove.Sabotage -> SaltInput.Sabotage(kind)
    is SaltMove.Say -> SaltInput.Say(text)
    is SaltMove.Vote -> SaltInput.Vote(id)
}

/** Dried up slime goes. */
private fun SaltMatch.withTrails(new: List<SaltTrail>): SaltMatch {
    val newest = new.maxOfOrNull { it.at } ?: return this
    return copy(trails = (trails + new).filter { it.at > newest - SALT_TRAIL_MILLIS })
}

/** The tile is missing for who is out of sight, see [SaltMatch.hiddenIds]. */
private fun SaltPlayerDto.toPlayer() = SaltPlayer(id, userId, startTile = tile ?: 0)

private fun SaltTrailDto.toTrail() = SaltTrail(id, tile, to, at)

private fun SaltMatch.withMeeting(change: SaltMeeting.() -> SaltMeeting): SaltMatch = copy(meeting = meeting?.change())

private fun MazeStepDto.toSaltStep() = MazeStep(from, to, at, millis, isWrap)

private fun SaltFrame.Meeting.toMeeting() = SaltMeeting(byId = byId, puddleOfId = puddleOfId, endsAt = endsAt)

private fun SaltFrame.VoteEnd.toVoteEnd() = SaltVoteEnd(votes.map { SaltVote(it.id, it.forId) }, outId, wasImpostor == true, nextAt)

private fun SaltFrame.Snapshot.toMatch() = SaltMatch(
    phase = phase,
    startsAt = startsAt,
    map = Maze(columns, map),
    players = players.map { it.toPlayer() },
    isImpostor = isImpostor,
    partnerIds = partnerIds,
    tasks = tasks.map { SaltTask(it.station, it.isDone) },
    done = done,
    total = total,
    saltAt = saltAt ?: 0,
    sabotageAt = sabotageAt ?: 0,
    bellsLeft = bellLeft,
    steps = steps.groupBy({ it.id }, { it.toSaltStep() }),
    trails = trails.map { it.toTrail() },
    hiddenIds = players.filter { it.tile == null }.map { it.id }.toSet(),
    busyAt = busy.mapNotNull { busy -> busy.station?.let { busy.id to it } }.toMap(),
    puddles = puddles.associate { it.id to it.tile },
    outIds = players.map { it.id }.toSet() - aliveIds,
    sabotage = sabotage?.kind,
    sabotageUntil = sabotage?.until ?: 0,
    meeting = meeting?.toMeeting()?.copy(said = said.map { SaltSaid(it.id, it.text) }, votedIds = votedIds, voteEnd = voteEnd?.toVoteEnd()),
)
