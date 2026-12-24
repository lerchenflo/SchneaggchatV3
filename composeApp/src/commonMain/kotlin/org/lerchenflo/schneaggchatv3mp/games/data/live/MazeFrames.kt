package org.lerchenflo.schneaggchatv3mp.games.data.live

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonClassDiscriminator
import org.lerchenflo.schneaggchatv3mp.games.domain.live.Maze
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazeActor
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazeEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazeMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazeRoundEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazeRoundReason
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazeScore
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazeStanding
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SnailPut
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SnailTrack

/** Schneaggman, server to app. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("t")
sealed interface MazeFrame {
    @Serializable
    @SerialName("roundStart")
    data class RoundStart(
        val round: Int,
        val rounds: Int = 1,
        val startsAt: Long,
        val endsAt: Long,
        val columns: Int,
        val maze: List<String>,
        val lives: Int = 0,
        val actors: List<MazeActorDto> = emptyList(),
        val scores: List<MazeScoreDto> = emptyList(),
    ) : MazeFrame

    @Serializable
    @SerialName("positions")
    data class Positions(val at: Long, val snails: List<SnailAtDto> = emptyList()) : MazeFrame

    /** Only to who plays there. */
    @Serializable
    @SerialName("put")
    data class Put(val number: Int, val x: Float, val y: Float, val at: Long) : MazeFrame

    @Serializable
    @SerialName("eaten")
    data class Eaten(val id: Int, val tile: Int, val isBig: Boolean = false, val dotsLeft: Int = 0) : MazeFrame

    @Serializable
    @SerialName("power")
    data class Power(val until: Long) : MazeFrame

    /** [byId] null: they left. */
    @Serializable
    @SerialName("caught")
    data class Caught(val id: Int, val byId: Int? = null, val livesLeft: Int = 0, val backAt: Long? = null) : MazeFrame

    @Serializable
    @SerialName("ghostEaten")
    data class GhostEaten(val id: Int, val byId: Int, val backAt: Long) : MazeFrame

    /** The computer plays on for somebody who left. */
    @Serializable
    @SerialName("replaced")
    data class Replaced(val id: Int) : MazeFrame

    @Serializable
    @SerialName("roundEnd")
    data class RoundEnd(
        val round: Int,
        val winner: MazeSide,
        val reason: MazeRoundReason,
        val scores: List<MazeScoreDto> = emptyList(),
        val nextAt: Long? = null,
    ) : MazeFrame

    /** The running match for who joins or comes back. */
    @Serializable
    @SerialName("snapshot")
    data class Snapshot(
        val round: Int,
        val rounds: Int = 1,
        val startsAt: Long,
        val endsAt: Long,
        val columns: Int,
        val maze: List<String>,
        val lives: Int = 0,
        val actors: List<MazeActorDto> = emptyList(),
        val scores: List<MazeScoreDto> = emptyList(),
        val powerUntil: Long? = null,
        val livesById: Map<Int, Int> = emptyMap(),
        val outIds: Set<Int> = emptySet(),
        val backAtById: Map<Int, Long> = emptyMap(),
        val lastRoundEnd: RoundEnd? = null,
    ) : MazeFrame

    @Serializable
    @SerialName("matchEnd")
    data class MatchEnd(val winnerIds: List<String> = emptyList(), val standings: List<MazeStandingDto> = emptyList()) : MazeFrame
}

@Serializable
enum class MazeSide { RUNNERS, GHOSTS }

@Serializable
data class MazeActorDto(val id: Int, val userId: String? = null, val isRunner: Boolean = false, val x: Float, val y: Float)

@Serializable
data class MazeScoreDto(val userId: String, val points: Int = 0, val gained: Int = 0)

@Serializable
data class MazeStandingDto(val userId: String, val place: Int, val points: Int = 0, val dots: Int = 0, val catches: Int = 0)

fun MazeMatch?.after(frame: MazeFrame): MazeMatch {
    val before = this ?: MazeMatch()
    return when (frame) {
        is MazeFrame.RoundStart -> {
            val maze = Maze(frame.columns, frame.maze)
            MazeMatch(
                round = frame.round,
                rounds = frame.rounds,
                startsAt = frame.startsAt,
                endsAt = frame.endsAt,
                maze = maze,
                dots = maze.tilesWith(Maze.DOT),
                bigDots = maze.tilesWith(Maze.BIG_DOT),
                actors = frame.actors.map { it.toActor() },
                tracks = frame.actors.toTracks(),
                lives = frame.actors.filter { it.isRunner }.associate { it.id to frame.lives },
                scores = frame.scores.map { it.toScore() },
            )
        }
        is MazeFrame.Positions -> before.copy(tracks = before.tracks.with(frame.snails, frame.at))
        is MazeFrame.Put -> before.copy(ownPut = SnailPut(frame.number, frame.x, frame.y, frame.at))
        is MazeFrame.Eaten -> before.copy(dots = before.dots - frame.tile, bigDots = before.bigDots - frame.tile)
        is MazeFrame.Power -> before.copy(powerUntil = frame.until)
        is MazeFrame.Caught -> before.copy(
            lives = before.lives + (frame.id to frame.livesLeft),
            tracks = before.tracks - frame.id,
            backAt = frame.backAt?.let { before.backAt + (frame.id to it) } ?: before.backAt,
            outIds = if (frame.backAt == null) before.outIds + frame.id else before.outIds,
        )
        is MazeFrame.GhostEaten -> before.copy(tracks = before.tracks - frame.id, backAt = before.backAt + (frame.id to frame.backAt))
        is MazeFrame.Replaced -> before.copy(actors = before.actors.map { if (it.id == frame.id) it.copy(userId = null) else it })
        is MazeFrame.RoundEnd -> before.copy(roundEnd = frame.toRoundEnd(), scores = frame.scores.map { it.toScore() })
        is MazeFrame.Snapshot -> {
            val maze = Maze(frame.columns, frame.maze)
            MazeMatch(
                round = frame.round,
                rounds = frame.rounds,
                startsAt = frame.startsAt,
                endsAt = frame.endsAt,
                maze = maze,
                dots = maze.tilesWith(Maze.DOT),
                bigDots = maze.tilesWith(Maze.BIG_DOT),
                actors = frame.actors.map { it.toActor() },
                tracks = frame.actors.toTracks(),
                powerUntil = frame.powerUntil ?: 0,
                lives = frame.livesById,
                backAt = frame.backAtById,
                outIds = frame.outIds,
                scores = (frame.lastRoundEnd?.scores ?: frame.scores).map { it.toScore() },
                roundEnd = frame.lastRoundEnd?.takeIf { it.round == frame.round }?.toRoundEnd(),
            )
        }
        is MazeFrame.MatchEnd -> before.copy(
            end = MazeEnd(frame.winnerIds, frame.standings.map { MazeStanding(it.userId, it.place, it.points, it.dots, it.catches) }),
        )
    }
}

private fun MazeActorDto.toActor() = MazeActor(id, userId, isRunner)

private fun List<MazeActorDto>.toTracks(): Map<Int, SnailTrack> = associate { it.id to trackAt(it.x, it.y) }

private fun MazeScoreDto.toScore() = MazeScore(userId, points, gained)

private fun MazeFrame.RoundEnd.toRoundEnd() = MazeRoundEnd(hasRunnersWon = winner == MazeSide.RUNNERS, reason = reason, nextAt = nextAt)
