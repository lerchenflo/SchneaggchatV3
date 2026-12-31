package org.lerchenflo.schneaggchatv3mp.games.data.live

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonClassDiscriminator
import org.lerchenflo.schneaggchatv3mp.games.domain.live.PushSide
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerEvent
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerMode
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerStanding
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerStatus
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerStep
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerStepKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.FEWEST_LANES
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.LANDING_SAFE_MS
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.LANES
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.MOST_LANES
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.ObjectKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.PROTECTED_MS
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.PUSH_POINTS
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerItem
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerObject
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerScene
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerSection
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerSpeed
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.SLIME_POINTS

/** New parts of the track come far ahead, what lies this far behind their begin is long passed by everybody. */
private const val KEPT_BEHIND_NEW_TRACK = 520.0

/** Snail Rush, server to app. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("t")
sealed interface RunnerFrame {
    @Serializable
    @SerialName("start")
    data class Start(
        val startsAt: Long,
        val endsAt: Long? = null,
        val mode: RunnerMode,
        val speed: RunnerSpeed,
        val lanes: Int = LANES,
        val pushing: Boolean = true,
        val runners: List<RunnerDto> = emptyList(),
        val sections: List<RunnerSectionDto> = emptyList(),
        val objects: List<RunnerObjectDto> = emptyList(),
    ) : RunnerFrame

    @Serializable
    @SerialName("track")
    data class Track(val from: Double, val sections: List<RunnerSectionDto> = emptyList(), val objects: List<RunnerObjectDto> = emptyList()) : RunnerFrame

    @Serializable
    @SerialName("moved")
    data class Moved(val userId: String, val number: Int, val at: Long, val kind: RunnerStepKind, val lane: Int) : RunnerFrame

    /** Unchanged [lives] and [points]: a shield took it. */
    @Serializable
    @SerialName("hit")
    data class Hit(
        val userId: String,
        val at: Long,
        val id: Int? = null,
        val lives: Int,
        val points: Int,
        val protectedUntil: Long,
        val epoch: Int,
        val isOut: Boolean = false,
    ) : RunnerFrame

    @Serializable
    @SerialName("slipped")
    data class Slipped(val userId: String, val at: Long, val id: Int, val lane: Int) : RunnerFrame

    @Serializable
    @SerialName("collected")
    data class Collected(val userId: String, val coins: Int, val points: Int) : RunnerFrame

    /** [until] null: held until it is used. */
    @Serializable
    @SerialName("took")
    data class Took(val userId: String, val id: Int, val item: RunnerItem, val until: Long? = null) : RunnerFrame

    @Serializable
    @SerialName("push")
    data class Push(
        val fromId: String,
        val toId: String? = null,
        val side: PushSide,
        val at: Long,
        val toLane: Int? = null,
        val epoch: Int? = null,
        val isHit: Boolean = false,
        val isBlocked: Boolean = false,
        val pushSafeUntil: Long? = null,
    ) : RunnerFrame

    @Serializable
    @SerialName("thrown")
    data class Thrown(val userId: String, @SerialName("object") val slime: RunnerObjectDto) : RunnerFrame

    /** Only to who sent the move. */
    @Serializable
    @SerialName("moveRefused")
    data class MoveRefused(val number: Int, val lane: Int, val epoch: Int) : RunnerFrame

    /** The running match for who joins or comes back, and for everybody when somebody took a seat. */
    @Serializable
    @SerialName("snapshot")
    data class Snapshot(
        val startsAt: Long,
        val endsAt: Long? = null,
        val mode: RunnerMode,
        val speed: RunnerSpeed,
        val lanes: Int = LANES,
        val pushing: Boolean = true,
        val runners: List<RunnerDto> = emptyList(),
        val sections: List<RunnerSectionDto> = emptyList(),
        val objects: List<RunnerObjectDto> = emptyList(),
        val epoch: Int = 0,
    ) : RunnerFrame

    @Serializable
    @SerialName("matchEnd")
    data class MatchEnd(val winnerIds: List<String> = emptyList(), val standings: List<RunnerStandingDto> = emptyList()) : RunnerFrame
}

@Serializable
data class RunnerDto(
    val userId: String,
    val lane: Int,
    val lives: Int = 0,
    val points: Int = 0,
    val metresFrom: Int = 0,
    val coins: Int = 0,
    val stumbles: List<Long> = emptyList(),
    val protectedUntil: Long? = null,
    val pushSafeUntil: Long? = null,
    val shieldUntil: Long? = null,
    val magnetUntil: Long? = null,
    val highJumpUntil: Long? = null,
    val flyUntil: Long? = null,
    val doubleUntil: Long? = null,
    val held: RunnerItem? = null,
    val outAt: Long? = null,
    val lastMove: RunnerStepDto? = null,
)

@Serializable
data class RunnerStepDto(val number: Int, val at: Long, val kind: RunnerStepKind, val lane: Int)

@Serializable
data class RunnerSectionDto(val from: Double, val scene: RunnerScene)

@Serializable
data class RunnerObjectDto(
    val id: Int,
    val kind: ObjectKind,
    val lane: Int,
    val at: Double,
    val length: Double? = null,
    val height: Double? = null,
    val speed: Double? = null,
    val item: RunnerItem? = null,
    val by: String? = null,
    val look: Int = 0,
)

@Serializable
data class RunnerStandingDto(
    val userId: String,
    val place: Int,
    val points: Int = 0,
    val coins: Int = 0,
    val pushes: Int = 0,
    val metres: Int = 0,
    val lives: Int = 0,
)

/** App to server. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("t")
sealed interface RunnerInput {
    @Serializable
    @SerialName("move")
    data class Move(val number: Int, val epoch: Int, val at: Long, val kind: RunnerStepKind, val lane: Int) : RunnerInput

    @Serializable
    @SerialName("hit")
    data class Hit(val epoch: Int, val at: Long, val id: Int) : RunnerInput

    @Serializable
    @SerialName("slip")
    data class Slip(val epoch: Int, val at: Long, val id: Int) : RunnerInput

    @Serializable
    @SerialName("coins")
    data class Coins(val ids: List<Int>) : RunnerInput

    @Serializable
    @SerialName("take")
    data class Take(val id: Int) : RunnerInput

    @Serializable
    @SerialName("push")
    data class Push(val side: PushSide, val at: Long, val targetId: String?) : RunnerInput

    @Serializable
    @SerialName("use")
    data class Use(val at: Long) : RunnerInput
}

fun RunnerMove.toInput(): RunnerInput = when (this) {
    is RunnerMove.Step -> RunnerInput.Move(step.number, epoch, step.at, step.kind, step.lane)
    is RunnerMove.Crash -> RunnerInput.Hit(epoch, at, thingId)
    is RunnerMove.Slip -> RunnerInput.Slip(epoch, at, thingId)
    is RunnerMove.CollectCoins -> RunnerInput.Coins(coinIds)
    is RunnerMove.TakeItem -> RunnerInput.Take(itemId)
    is RunnerMove.Push -> RunnerInput.Push(side, at, targetId)
    is RunnerMove.ThrowSlime -> RunnerInput.Use(at)
}

fun RunnerMatch?.after(frame: RunnerFrame): RunnerMatch {
    val before = this ?: RunnerMatch()
    return when (frame) {
        is RunnerFrame.Start -> RunnerMatch(
            startsAt = frame.startsAt,
            endsAt = frame.endsAt,
            mode = frame.mode,
            speed = frame.speed,
            lanes = frame.lanes.coerceIn(FEWEST_LANES, MOST_LANES),
            hasPushing = frame.pushing,
            runners = frame.runners.map { it.toStatus() },
            sections = frame.sections.map { it.toSection() },
            objects = frame.objects.map { it.toObject() },
        )
        is RunnerFrame.Snapshot -> RunnerMatch(
            startsAt = frame.startsAt,
            endsAt = frame.endsAt,
            mode = frame.mode,
            speed = frame.speed,
            lanes = frame.lanes.coerceIn(FEWEST_LANES, MOST_LANES),
            hasPushing = frame.pushing,
            runners = frame.runners.map { it.toStatus() },
            sections = frame.sections.map { it.toSection() },
            objects = frame.objects.map { it.toObject() },
            epoch = frame.epoch,
            events = before.events + RunnerEvent.Renewed,
        )
        is RunnerFrame.Track -> before.withTrack(frame)
        is RunnerFrame.Moved -> before.afterEvent(RunnerEvent.Stepped(frame.userId, RunnerStep(frame.number, frame.at, frame.kind, frame.lane)))
        is RunnerFrame.Hit -> before.withHit(frame)
        is RunnerFrame.Slipped -> before.withSlip(frame)
        is RunnerFrame.Collected -> before.withStatus(frame.userId) { it.copy(coins = frame.coins, points = frame.points) }
        is RunnerFrame.Took -> before.withStatus(frame.userId) { it.with(frame.item, frame.until) }.afterEvent(RunnerEvent.Took(frame.userId, frame.item))
        is RunnerFrame.Push -> before.withPush(frame)
        is RunnerFrame.Thrown -> before.withStatus(frame.userId) { it.copy(held = null) }.withSlime(frame)
        is RunnerFrame.MoveRefused -> before.afterEvent(RunnerEvent.StepRefused(frame.number, frame.lane, frame.epoch))
        is RunnerFrame.MatchEnd -> before.copy(end = RunnerEnd(frame.winnerIds, frame.standings.map { it.toStanding() }))
    }
}

private fun RunnerMatch.afterEvent(event: RunnerEvent) = copy(events = events + event)

private fun RunnerMatch.withStatus(userId: String, change: (RunnerStatus) -> RunnerStatus) =
    copy(runners = runners.map { if (it.userId == userId) change(it) else it })

private fun RunnerMatch.withTrack(frame: RunnerFrame.Track): RunnerMatch {
    val passed = frame.from - KEPT_BEHIND_NEW_TRACK
    return copy(
        sections = sections + frame.sections.map { it.toSection() },
        objects = objects.filter { it.at + (it.length ?: 0.0) > passed } + frame.objects.map { it.toObject() },
    )
}

private fun RunnerMatch.withHit(frame: RunnerFrame.Hit): RunnerMatch {
    val before = statusOf(frame.userId)
    val isSaved = !frame.isOut && before?.lives == frame.lives && before.points == frame.points && before.shieldUntil >= frame.at
    return withStatus(frame.userId) {
        it.copy(
            lives = frame.lives,
            points = frame.points,
            protectedUntil = frame.protectedUntil,
            shieldUntil = if (isSaved) 0 else it.shieldUntil,
            outAt = frame.at.takeIf { frame.isOut },
        )
    }.afterEvent(RunnerEvent.Crashed(frame.userId, frame.at, frame.id, frame.epoch, isSaved, frame.isOut))
}

private fun RunnerMatch.withSlip(frame: RunnerFrame.Slipped): RunnerMatch {
    val thrower = objects.find { it.id == frame.id }?.by?.takeIf { it != frame.userId }
    val scored = if (thrower == null) this else withStatus(thrower) { it.earning(SLIME_POINTS, frame.at) }
    return scored.afterEvent(RunnerEvent.Slipped(frame.userId, frame.at, frame.id, frame.lane))
}

private fun RunnerMatch.withPush(frame: RunnerFrame.Push): RunnerMatch {
    val event = RunnerEvent.Pushed(frame.fromId, frame.toId, frame.side, frame.at, frame.toLane, frame.epoch, frame.isHit, frame.isBlocked)
    if (frame.toId == null) return afterEvent(event)
    return withStatus(frame.fromId) {
        val earning = if (frame.isBlocked) it else it.earning(PUSH_POINTS, frame.at)
        earning.copy(held = it.held.takeIf { item -> item != RunnerItem.STRONG_PUSH })
    }.withStatus(frame.toId) {
        val safe = it.copy(pushSafeUntil = frame.pushSafeUntil ?: it.pushSafeUntil)
        if (frame.isBlocked) safe.copy(shieldUntil = 0, protectedUntil = frame.at + PROTECTED_MS) else safe
    }.afterEvent(event)
}

private fun RunnerMatch.withSlime(frame: RunnerFrame.Thrown): RunnerMatch {
    val slime = frame.slime.toObject()
    return copy(objects = objects + slime).afterEvent(RunnerEvent.Threw(frame.userId, slime))
}

/** The server tells the points only with the coins. */
private fun RunnerStatus.earning(points: Int, at: Long) = copy(points = this.points + if (at < doubleUntil) 2 * points else points)

private fun RunnerStatus.with(item: RunnerItem, until: Long?): RunnerStatus = when (item) {
    RunnerItem.MAGNET -> copy(magnetUntil = until ?: 0)
    RunnerItem.SHIELD -> copy(shieldUntil = until ?: 0)
    RunnerItem.HIGH_JUMP -> copy(highJumpUntil = until ?: 0)
    RunnerItem.PROPELLER -> copy(flyUntil = until ?: 0, protectedUntil = maxOf(protectedUntil, (until ?: 0) + LANDING_SAFE_MS))
    RunnerItem.DOUBLE_POINTS -> copy(doubleUntil = until ?: 0)
    RunnerItem.SLIME, RunnerItem.STRONG_PUSH -> copy(held = item)
}

private fun RunnerDto.toStatus() = RunnerStatus(
    userId = userId,
    lane = lane,
    lives = lives,
    points = points,
    metresFrom = metresFrom,
    coins = coins,
    stumbles = stumbles,
    protectedUntil = protectedUntil ?: 0,
    pushSafeUntil = pushSafeUntil ?: 0,
    shieldUntil = shieldUntil ?: 0,
    magnetUntil = magnetUntil ?: 0,
    highJumpUntil = highJumpUntil ?: 0,
    flyUntil = flyUntil ?: 0,
    doubleUntil = doubleUntil ?: 0,
    held = held,
    outAt = outAt,
    lastStep = lastMove?.let { RunnerStep(it.number, it.at, it.kind, it.lane) },
)

private fun RunnerSectionDto.toSection() = RunnerSection(from, scene)

private fun RunnerObjectDto.toObject() = RunnerObject(id, kind, lane, at, length, height, speed, item, by, look)

private fun RunnerStandingDto.toStanding() = RunnerStanding(userId, place, points, coins, pushes, metres, lives)
