package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world

import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.ObjectKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerObject
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.laneX
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.RunnerStage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageCamera
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.shareBetween

private const val CROWD_SIZE = 64
private const val CROWDS = 3
/** Behind the runner coins would fly right past the camera, so they get smaller there until they are gone. */
private const val SHRINK_BEHIND = 0.4f
private const val SHOWN_BEHIND = 1.4f
private const val SHOWN_AHEAD = 120.0
private const val STRIDE = 4.0
private const val TURNS_PER_SECOND = 3.2f

/** Those next to each other are turned a bit further, a wave runs through the row. */
private const val TURN_PER_METER = 0.25f

/** All coins in sight, drawn as a few crowds. */
internal class CoinsView(stage: RunnerStage) {
    private val mesh = stage.mesh(coinShape())
    private val crowds = List(CROWDS) { stage.addCrowd(mesh, CROWD_SIZE).also { it.thing.isShown = true } }
    private val flight = CoinFlight(stage, mesh)
    private val taken = HashSet<Int>()
    private val shown = ArrayList<RunnerObject>()

    private var objects: List<RunnerObject> = emptyList()
    private var middle = Double.NEGATIVE_INFINITY

    /** Taken by the followed runner: it flies to the number of coins at the edge of the screen. */
    fun take(coin: RunnerObject) {
        taken += coin.id
        shown.remove(coin)
        flight.start(coin.shownAt())
    }

    fun show(all: List<RunnerObject>, distance: Double, now: Long, seconds: Float, camera: StageCamera) {
        flight.show(seconds, camera)
        if (all !== objects || distance - middle >= STRIDE) {
            objects = all
            middle = distance
            shown.clear()
            all.filterTo(shown) { it.kind == ObjectKind.COIN && it.id !in taken && it.at - distance in -SHOWN_BEHIND.toDouble()..SHOWN_AHEAD }
        }
        val turn = now / 1000f * TURNS_PER_SECOND
        crowds.forEachIndexed { number, crowd ->
            for (index in 0 until CROWD_SIZE) {
                val coin = shown.getOrNull(number * CROWD_SIZE + index)
                if (coin == null) {
                    crowd.hide(index)
                } else {
                    val at = coin.at.toFloat()
                    crowd.place(
                        index, toWorldX(laneX(coin.lane)), coin.shownHeight(), -at,
                        turn = turn + at * TURN_PER_METER,
                        scale = 1f - shareBetween((distance - coin.at).toFloat(), SHRINK_BEHIND, SHOWN_BEHIND),
                    )
                }
            }
            crowd.commit()
        }
    }
}

private fun RunnerObject.shownHeight() = (height ?: 0.0).toFloat() + 0.1f

private fun RunnerObject.shownAt() = Point3(toWorldX(laneX(lane)), shownHeight(), toWorldZ(at))
