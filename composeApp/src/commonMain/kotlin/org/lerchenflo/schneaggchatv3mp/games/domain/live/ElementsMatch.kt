package org.lerchenflo.schneaggchatv3mp.games.domain.live

import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.ElementsElement
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.ElementsLevel
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.ElementsRun

/** Enough to show the others a moment late, also when several come at once. */
private const val KEPT_SAMPLES = 12

enum class ElementsMode { TOGETHER, RACE }

/** In the languages of the app. */
data class ElementsLevelName(val en: String, val de: String, val it: String)

data class ElementsPlayer(val userId: String, val element: ElementsElement, val team: Int)

/** One start of a level: a new [epoch] every time, also after somebody died. */
data class ElementsStage(
    val epoch: Int,
    val number: Int,
    val count: Int,
    val startsAt: Long,
    val name: ElementsLevelName,
    val level: ElementsLevel,
    val targetSeconds: Int,
    val players: List<ElementsPlayer>,
    /** The team whose world this is: the own one, for who watches the one they look at. */
    val team: Int,
    /** Who dies goes back to the start alone, instead of all together. */
    val isRespawning: Boolean,
) {
    val ownTeam: List<ElementsPlayer> get() = players.filter { it.team == team }
    val rivals: List<ElementsPlayer> get() = players.filter { it.team != team }
}

data class ElementsBoxPlace(val id: String, val x: Double, val y: Double)

/** Where a figure was [at] a time. [liftId]: what it stood on. [box]: the one it pushed last, while that moves. */
data class ElementsSample(
    val at: Long,
    val x: Double,
    val y: Double,
    val speedX: Double,
    val speedY: Double,
    val isGrounded: Boolean,
    val liftId: String? = null,
    val box: ElementsBoxPlace? = null,
)

/** [penaltyMillis]: what it adds to the time. */
data class ElementsDeath(val epoch: Int, val userId: String, val at: Long, val x: Double, val y: Double, val penaltyMillis: Long)

/** How far a team is, in the race: [number] levels are done. */
data class ElementsProgress(val team: Int, val number: Int, val stars: Int)

data class ElementsStageEnd(val stars: Int, val millis: Long, val gems: Int, val nextAt: Long?)

data class ElementsLevelResult(val number: Int, val stars: Int, val millis: Long, val deaths: Int)

data class ElementsTeamResult(val team: Int, val userIds: List<String>, val levels: Int, val stars: Int)

data class ElementsEnd(val winnerIds: Set<String>, val levels: List<ElementsLevelResult>, val teams: List<ElementsTeamResult>)

/** What a player does in Fire & Water. All of it counts only in the running [epoch]. */
sealed interface ElementsMove : LiveMove {
    val epoch: Int

    data class Move(override val epoch: Int, val sample: ElementsSample) : ElementsMove
    data class TakeGem(override val epoch: Int, val gem: Int) : ElementsMove
    data class TurnLever(override val epoch: Int, val leverId: String, val at: Long, val isOn: Boolean) : ElementsMove
    data class Die(override val epoch: Int, val at: Long, val cause: String) : ElementsMove
    data class AtDoor(override val epoch: Int, val isInside: Boolean) : ElementsMove
    data class WantAgain(override val epoch: Int, val isWanted: Boolean) : ElementsMove
    data class GiveUp(override val epoch: Int, val isWanted: Boolean) : ElementsMove
}

/** Fire & Water: every figure of a team has to reach its own door, each through its own element. */
data class ElementsMatch(
    val mode: ElementsMode = ElementsMode.TOGETHER,
    /** Null only when the user came back into a lobby whose match is already over. */
    val stage: ElementsStage? = null,
    /** Everybody's last places, the oldest first. */
    val samples: Map<String, List<ElementsSample>> = emptyMap(),
    /** By the mover's id. */
    val runs: Map<String, ElementsRun> = emptyMap(),
    val activeSwitchIds: Set<String> = emptySet(),
    /** Gem to who has it. */
    val takenGems: Map<Int, String> = emptyMap(),
    /** Where boxes were when the user came back into a running level. */
    val boxes: List<ElementsBoxPlace> = emptyList(),
    val lastDeath: ElementsDeath? = null,
    /** What all deaths of this start have added to the time. */
    val penaltyMillis: Long = 0,
    /** Of the running level. */
    val deaths: Int = 0,
    /** Gone for so long that their figure is a stone now. */
    val stoneIds: Set<String> = emptySet(),
    val wantAgainIds: Set<String> = emptySet(),
    val giveUpIds: Set<String> = emptySet(),
    val progress: List<ElementsProgress> = emptyList(),
    val stageEnd: ElementsStageEnd? = null,
    /** Set when the match is over. */
    val end: ElementsEnd? = null,
) : LiveMatch {
    fun withSamples(added: Map<String, ElementsSample>): ElementsMatch =
        copy(samples = samples + added.mapValues { (userId, sample) -> (samples[userId].orEmpty() + sample).takeLast(KEPT_SAMPLES) })
}
