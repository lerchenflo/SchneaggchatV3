package org.lerchenflo.schneaggchatv3mp.games.presentation.live.rodeo

import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RODEO_ON_FOOT
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RODEO_ON_HORSE
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RodeoAttack
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RodeoMove
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggrodeo.SchneaggRodeoAction
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggrodeo.SchneaggRodeoFrame
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggrodeo.SchneaggRodeoState
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggrodeo.engine.RodeoLevel
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggrodeo.engine.SchneaggRodeoEngine
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggrodeo.withRunOf
import kotlin.math.min
import kotlin.math.roundToInt

private const val SNAILS_PER_FLOCK = 3
/** The engine takes no longer frames. */
private const val STEP_SECONDS = 0.05f
/** The app was in the background: a match can't be paused, so the horse ran on without its rider's help. */
private const val MAX_CATCH_UP_SECONDS = 30f

/** The own run of an online match: the engine of the solo game, and the ravens the others send. */
internal class OnlineRodeoRun(private val level: GameDifficulty) {
    private val engine = SchneaggRodeoEngine().also { it.reset(RodeoLevel.of(level)) }
    private var snailsSeen = 0
    private var snailsLassoed = 0
    private val waiting = ArrayDeque<RodeoRavenFlight>()
    private var flight: RodeoRavenFlight? = null
    private val knownAttackIds = mutableSetOf<Int>()
    private val struckAttackIds = mutableSetOf<Int>()

    var worldWidth: Float by engine::worldWidth

    val distance: Float get() = engine.distance

    /** The ravens have the cowboy, also while they are still carrying him off. */
    val isLost: Boolean get() = engine.isCaught || engine.isEnding

    /** The picture of the ending is over as well. */
    val isOver: Boolean get() = engine.isCaught

    val flocksEarned: Int get() = if (isLost) 0 else snailsLassoed / SNAILS_PER_FLOCK

    /** The next ones on their way to the own rider, also while they have to wait for him. */
    val nextAttack: RodeoAttack? get() = (flight ?: waiting.firstOrNull())?.attack

    fun hasStruck(attackId: Int): Boolean = attackId in struckAttackIds

    fun receive(attack: RodeoAttack, isFromAhead: Boolean) {
        if (knownAttackIds.add(attack.id)) waiting += RodeoRavenFlight(attack, isFromAhead)
    }

    fun steer(action: SchneaggRodeoAction) {
        when (action) {
            SchneaggRodeoAction.OnJumpPressed -> engine.jumpPressed()
            SchneaggRodeoAction.OnJumpReleased -> engine.jumpReleased()
            SchneaggRodeoAction.OnDivePressed -> engine.divePressed()
            SchneaggRodeoAction.OnDiveReleased -> engine.diveReleased()
            SchneaggRodeoAction.OnLassoClick -> engine.lassoPressed()
            SchneaggRodeoAction.OnSuperJumpClick -> engine.superJumpPressed()
            SchneaggRodeoAction.OnRocketClick -> engine.rocketPressed()
            SchneaggRodeoAction.OnCarriageClick -> engine.carriagePressed()
            else -> Unit
        }
    }

    /** Returns the attacks that reached the rider in this time. */
    fun step(seconds: Float): List<RodeoAttack> {
        val struck = mutableListOf<RodeoAttack>()
        var left = min(seconds, MAX_CATCH_UP_SECONDS)
        while (left > 0f && !isOver) {
            val dt = min(left, STEP_SECONDS)
            engine.step(dt)
            countSnails()
            stepFlight(dt)?.let { struck += it }
            left -= dt
        }
        return struck
    }

    /** Caught ones get spent again, so only what is added counts. */
    private fun countSnails() {
        val snails = engine.snailsCaught
        snailsLassoed += (snails - snailsSeen).coerceAtLeast(0)
        snailsSeen = snails
    }

    /** One flock after the other, and only while they can do something. */
    private fun stepFlight(dt: Float): RodeoAttack? {
        if (!engine.canRavensCloseIn) return null
        val current = flight ?: waiting.removeFirstOrNull()?.also { flight = it } ?: return null
        current.step(dt)
        if (!current.hasArrived) return null
        flight = null
        engine.letRavensCloseIn(current.attack.strength.toFloat())
        struckAttackIds += current.attack.id
        return current.attack
    }

    fun state(): SchneaggRodeoState = SchneaggRodeoState(level = level, isPlaying = true, isGameOver = isOver).withRunOf(engine)

    fun frame(others: RodeoRiderTracks, nameOf: (String) -> String?): SchneaggRodeoFrame {
        val frame = engine.toFrame()
        return frame.copy(
            ravens = frame.ravens + flight?.ui(worldWidth).orEmpty(),
            wildHorses = frame.wildHorses + others.ui(distance, worldWidth, nameOf),
        )
    }

    fun report() = RodeoMove.Ride(
        score = engine.score,
        distance = engine.distance.roundToInt(),
        height = engine.toFrame().horse.height.roundToInt().coerceAtLeast(0),
        ride = engine.rideKind?.name ?: if (engine.isOnFoot) RODEO_ON_FOOT else RODEO_ON_HORSE,
        wounds = engine.cowboyWounds,
        ravenGap = engine.ravenGap.roundToInt().coerceAtLeast(0),
    )

    fun fallOut() = RodeoMove.FallOut(score = engine.score, seconds = engine.runTimeSeconds.toInt())
}
