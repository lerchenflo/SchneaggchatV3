package org.lerchenflo.schneaggchatv3mp.games.data.live

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonClassDiscriminator
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ElementsBoxPlace
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ElementsDeath
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ElementsEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ElementsLevelName
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ElementsLevelResult
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ElementsMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ElementsMode
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ElementsMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ElementsPlayer
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ElementsProgress
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ElementsSample
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ElementsStage
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ElementsStageEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ElementsTeamResult
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.ElementsElement
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.ElementsLevel
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.ElementsRun

/** Fire & Water, server to app. All but the ends of a level and the match count for one start of a level, its epoch. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("t")
sealed interface ElementsFrame {
    @Serializable
    @SerialName("level")
    data class Level(
        val epoch: Int,
        val number: Int,
        val levels: Int,
        val startsAt: Long,
        val level: ElementsLevelDto,
        val figures: List<ElementsFigureDto> = emptyList(),
        val targetSeconds: Int = 0,
        val mode: ElementsMode = ElementsMode.TOGETHER,
        val team: Int = 0,
        val isRespawning: Boolean = false,
        /** So far, for who comes back. */
        val penaltyMillis: Long = 0,
        val progress: List<ElementsProgressDto> = emptyList(),
    ) : ElementsFrame

    /** With all of the team's world, after coming back. */
    @Serializable
    @SerialName("snapshot")
    data class Snapshot(
        val level: Level,
        val machines: List<Machine> = emptyList(),
        val activeIds: Set<String> = emptySet(),
        val taken: List<Taken> = emptyList(),
        val boxes: List<ElementsBoxDto> = emptyList(),
        val figures: List<ElementsPlaceDto> = emptyList(),
        val deaths: Int = 0,
        val stoneIds: Set<String> = emptySet(),
        val again: Set<String> = emptySet(),
        val giveUp: Set<String> = emptySet(),
        val levelEnd: LevelEnd? = null,
    ) : ElementsFrame

    /** Rivals have a level and an epoch of their own: [number] and [team] tell whether they can be shown. */
    @Serializable
    @SerialName("moved")
    data class Moved(val epoch: Int, val team: Int = 0, val number: Int = 0, val figures: List<ElementsPlaceDto> = emptyList()) : ElementsFrame

    @Serializable
    @SerialName("machine")
    data class Machine(val epoch: Int, val id: String, val from: Double, val to: Double, val startedAt: Long) : ElementsFrame

    @Serializable
    @SerialName("switches")
    data class Switches(val epoch: Int, val activeIds: Set<String> = emptySet()) : ElementsFrame

    @Serializable
    @SerialName("taken")
    data class Taken(val epoch: Int, val id: Int, val userId: String) : ElementsFrame

    @Serializable
    @SerialName("died")
    data class Died(val epoch: Int, val userId: String, val at: Long = 0, val x: Double, val y: Double, val penaltyMillis: Long = 0) : ElementsFrame

    /** The same level once more, under a new [epoch]. */
    @Serializable
    @SerialName("restart")
    data class Restart(val epoch: Int, val startsAt: Long, val deaths: Int = 0) : ElementsFrame

    @Serializable
    @SerialName("stones")
    data class Stones(val epoch: Int, val userIds: Set<String> = emptySet()) : ElementsFrame

    @Serializable
    @SerialName("wishes")
    data class Wishes(val epoch: Int, val again: Set<String> = emptySet(), val giveUp: Set<String> = emptySet()) : ElementsFrame

    @Serializable
    @SerialName("progress")
    data class Progress(val teams: List<ElementsProgressDto> = emptyList()) : ElementsFrame

    @Serializable
    @SerialName("levelEnd")
    data class LevelEnd(val epoch: Int, val stars: Int, val millis: Long, val gems: Int = 0, val nextAt: Long? = null) : ElementsFrame

    @Serializable
    @SerialName("matchEnd")
    data class MatchEnd(
        val winnerIds: Set<String> = emptySet(),
        val levels: List<ElementsLevelResultDto> = emptyList(),
        val teams: List<ElementsTeamResultDto> = emptyList(),
    ) : ElementsFrame
}

@Serializable
data class ElementsLevelDto(val name: ElementsNameDto, val rows: List<String>, val machines: List<String> = emptyList())

@Serializable
data class ElementsNameDto(val en: String, val de: String = en, val it: String = en)

@Serializable
data class ElementsFigureDto(val userId: String, val element: ElementsElement, val team: Int = 0)

@Serializable
data class ElementsBoxDto(val id: String, val x: Double, val y: Double)

@Serializable
data class ElementsPlaceDto(
    val userId: String,
    val at: Long,
    val x: Double,
    val y: Double,
    val vx: Double = 0.0,
    val vy: Double = 0.0,
    val isGrounded: Boolean = true,
    val onLift: String? = null,
    val box: ElementsBoxDto? = null,
)

@Serializable
data class ElementsProgressDto(val team: Int, val number: Int, val stars: Int = 0)

@Serializable
data class ElementsLevelResultDto(val number: Int, val stars: Int = 0, val millis: Long = 0, val deaths: Int = 0)

@Serializable
data class ElementsTeamResultDto(val team: Int, val userIds: List<String> = emptyList(), val levels: Int = 0, val stars: Int = 0)

/** Fire & Water, app to server. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("t")
sealed interface ElementsLiveInput {
    @Serializable
    @SerialName("moves")
    data class Moves(
        val epoch: Int,
        val at: Long,
        val x: Double,
        val y: Double,
        val vx: Double,
        val vy: Double,
        val isGrounded: Boolean,
        val onLift: String?,
        val box: ElementsBoxDto?,
    ) : ElementsLiveInput

    @Serializable
    @SerialName("gem")
    data class Gem(val epoch: Int, val id: Int) : ElementsLiveInput

    @Serializable
    @SerialName("lever")
    data class Lever(val epoch: Int, val id: String, val at: Long, val isOn: Boolean) : ElementsLiveInput

    @Serializable
    @SerialName("died")
    data class Died(val epoch: Int, val at: Long, val cause: String) : ElementsLiveInput

    @Serializable
    @SerialName("door")
    data class Door(val epoch: Int, val isInside: Boolean) : ElementsLiveInput

    @Serializable
    @SerialName("again")
    data class Again(val epoch: Int, val isWanted: Boolean) : ElementsLiveInput

    @Serializable
    @SerialName("giveUp")
    data class GiveUp(val epoch: Int, val isWanted: Boolean) : ElementsLiveInput
}

fun ElementsMatch?.after(frame: ElementsFrame): ElementsMatch {
    val before = this ?: ElementsMatch()
    return when (frame) {
        is ElementsFrame.Level -> frame.toMatch()
        is ElementsFrame.Snapshot -> frame.toMatch().goingOnFrom(before)
        is ElementsFrame.Moved -> before.withMoved(frame)
        is ElementsFrame.Machine -> before.inEpoch(frame.epoch) { copy(runs = runs + (frame.id to frame.toRun())) }
        is ElementsFrame.Switches -> before.inEpoch(frame.epoch) { copy(activeSwitchIds = frame.activeIds) }
        is ElementsFrame.Taken -> before.inEpoch(frame.epoch) { copy(takenGems = takenGems + (frame.id to frame.userId)) }
        is ElementsFrame.Died -> before.inEpoch(frame.epoch) { withDeath(frame) }
        is ElementsFrame.Restart -> before.restarted(frame)
        is ElementsFrame.Stones -> before.inEpoch(frame.epoch) { copy(stoneIds = frame.userIds) }
        is ElementsFrame.Wishes -> before.inEpoch(frame.epoch) { copy(wantAgainIds = frame.again, giveUpIds = frame.giveUp) }
        is ElementsFrame.Progress -> before.copy(progress = frame.teams.map { it.toProgress() })
        is ElementsFrame.LevelEnd -> before.inEpoch(frame.epoch) { copy(stageEnd = frame.toStageEnd()) }
        is ElementsFrame.MatchEnd -> before.copy(end = frame.toEnd())
    }
}

fun ElementsMove.toInput(): ElementsLiveInput = when (this) {
    is ElementsMove.Move -> ElementsLiveInput.Moves(
        epoch = epoch,
        at = sample.at,
        x = sample.x,
        y = sample.y,
        vx = sample.speedX,
        vy = sample.speedY,
        isGrounded = sample.isGrounded,
        onLift = sample.liftId,
        box = sample.box?.let { ElementsBoxDto(it.id, it.x, it.y) },
    )
    is ElementsMove.TakeGem -> ElementsLiveInput.Gem(epoch, gem)
    is ElementsMove.TurnLever -> ElementsLiveInput.Lever(epoch, leverId, at, isOn)
    is ElementsMove.Die -> ElementsLiveInput.Died(epoch, at, cause)
    is ElementsMove.AtDoor -> ElementsLiveInput.Door(epoch, isInside)
    is ElementsMove.WantAgain -> ElementsLiveInput.Again(epoch, isWanted)
    is ElementsMove.GiveUp -> ElementsLiveInput.GiveUp(epoch, isWanted)
}

/** Somebody else may have taken over a seat: for everybody who already plays nothing jumps. */
private fun ElementsMatch.goingOnFrom(before: ElementsMatch): ElementsMatch {
    val known = before.stage
    val isSameStart = stage != null && known != null && stage.epoch == known.epoch && stage.startsAt == known.startsAt
    return if (isSameStart) copy(stage = stage.copy(level = known.level), samples = samples + before.samples) else this
}

/** Something from before the last start comes too late. */
private fun ElementsMatch.inEpoch(epoch: Int, change: ElementsMatch.() -> ElementsMatch): ElementsMatch = if (stage?.epoch == epoch) change() else this

private fun ElementsMatch.withMoved(frame: ElementsFrame.Moved): ElementsMatch {
    val running = stage ?: return this
    val isInSight = if (frame.team == running.team) frame.epoch == running.epoch else frame.number == running.number
    if (!isInSight) return this
    val samples = frame.figures.associate { it.userId to it.toSample() }
    // The lifts of the rivals are somewhere else than the own ones
    return withSamples(if (frame.team == running.team) samples else samples.mapValues { (_, sample) -> sample.copy(liftId = null) })
}

private fun ElementsMatch.withDeath(frame: ElementsFrame.Died): ElementsMatch = copy(
    lastDeath = ElementsDeath(frame.epoch, frame.userId, frame.at, frame.x, frame.y, frame.penaltyMillis),
    penaltyMillis = penaltyMillis + frame.penaltyMillis,
)

/** Who wants to give up still does, a new start changes nothing about that. */
private fun ElementsMatch.restarted(frame: ElementsFrame.Restart): ElementsMatch = ElementsMatch(
    mode = mode,
    stage = stage?.copy(epoch = frame.epoch, startsAt = frame.startsAt),
    deaths = frame.deaths,
    stoneIds = stoneIds,
    giveUpIds = giveUpIds,
    progress = progress,
)

private fun ElementsFrame.Level.toMatch() = ElementsMatch(
    mode = mode,
    stage = ElementsStage(
        epoch = epoch,
        number = number,
        count = levels,
        startsAt = startsAt,
        name = ElementsLevelName(en = level.name.en, de = level.name.de, it = level.name.it),
        level = ElementsLevel.of(level.rows, level.machines),
        targetSeconds = targetSeconds,
        players = figures.map { ElementsPlayer(it.userId, it.element, it.team) },
        team = team,
        isRespawning = isRespawning,
    ),
    penaltyMillis = penaltyMillis,
    progress = progress.map { it.toProgress() },
)

private fun ElementsFrame.Snapshot.toMatch(): ElementsMatch = level.toMatch().copy(
    runs = machines.associate { it.id to it.toRun() },
    activeSwitchIds = activeIds,
    takenGems = taken.associate { it.id to it.userId },
    boxes = boxes.map { it.toPlace() },
    samples = figures.associate { it.userId to listOf(it.toSample()) },
    deaths = deaths,
    stoneIds = stoneIds,
    wantAgainIds = again,
    giveUpIds = giveUp,
    stageEnd = levelEnd?.toStageEnd(),
)

private fun ElementsPlaceDto.toSample() = ElementsSample(at, x, y, vx, vy, isGrounded, onLift, box?.toPlace())

private fun ElementsBoxDto.toPlace() = ElementsBoxPlace(id, x, y)

private fun ElementsFrame.Machine.toRun() = ElementsRun(from, to, startedAt.toDouble())

private fun ElementsProgressDto.toProgress() = ElementsProgress(team, number, stars)

private fun ElementsFrame.LevelEnd.toStageEnd() = ElementsStageEnd(stars, millis, gems, nextAt)

private fun ElementsFrame.MatchEnd.toEnd() = ElementsEnd(
    winnerIds = winnerIds,
    levels = levels.map { ElementsLevelResult(it.number, it.stars, it.millis, it.deaths) },
    teams = teams.map { ElementsTeamResult(it.team, it.userIds, it.levels, it.stars) },
)
