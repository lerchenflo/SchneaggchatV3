package org.lerchenflo.schneaggchatv3mp.games.presentation.live.rodeo

import org.lerchenflo.schneaggchatv3mp.games.domain.live.RodeoRider
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggrodeo.RodeoHorsePose
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggrodeo.RodeoWildHorseUi
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggrodeo.engine.GALLOP_STRIDE
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggrodeo.engine.HORSE_X
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggrodeo.engine.gallopRock
import kotlin.math.abs
import kotlin.math.min

/** Without news a rider goes on at the last pace for this long. */
private const val MAX_GUESS_SECONDS = 0.6f
private const val MAX_PACE = 400f
/** Shares of the way to where the rider has to be that are made up per second. */
private const val DISTANCE_CATCH_UP = 6f
private const val HEIGHT_CATCH_UP = 12f
/** Farther apart than this there is nothing to smooth. */
private const val JUMP_DISTANCE = 300f
private const val HORSE_LENGTH = 30f
/** Closer to another horse, the names would lie on top of each other. */
private const val MIN_NAME_DISTANCE = 14f

/** Where the others ride, moving evenly between the few updates of the server. */
internal class RodeoRiderTracks {
    private val tracks = mutableMapOf<String, Track>()

    fun update(riders: List<RodeoRider>) {
        tracks.keys.retainAll(riders.filterNot { it.isOut }.map { it.userId }.toSet())
        riders.filterNot { it.isOut }.forEach { rider ->
            val track = tracks[rider.userId]
            if (track == null) tracks[rider.userId] = Track(rider) else track.update(rider)
        }
    }

    fun step(dt: Float) = tracks.values.forEach { it.step(dt) }

    /** Those in the picture, half transparent; [nameOf] stands above them where there is room for it. */
    fun ui(ownDistance: Float, worldWidth: Float, nameOf: (String) -> String?): List<RodeoWildHorseUi> {
        val takenPlaces = mutableListOf(HORSE_X)
        return tracks.values.mapNotNull { track ->
            val x = HORSE_X + track.distance - ownDistance
            if (x < -HORSE_LENGTH || x > worldWidth) return@mapNotNull null
            val hasRoom = takenPlaces.none { abs(it - x) < MIN_NAME_DISTANCE }
            if (hasRoom) takenPlaces += x
            track.ui(x, if (hasRoom) nameOf(track.rider.userId) else null)
        }
    }

    private class Track(var rider: RodeoRider) {
        var distance = rider.distance.toFloat()
        private var height = rider.height.toFloat()
        private var pace = 0f
        private var secondsSinceNews = 0f
        private var gaitPhase = 0f

        fun update(news: RodeoRider) {
            if (news == rider) return
            if (secondsSinceNews > 0f) pace = ((news.distance - rider.distance) / secondsSinceNews).coerceIn(0f, MAX_PACE)
            rider = news
            secondsSinceNews = 0f
        }

        fun step(dt: Float) {
            secondsSinceNews += dt
            val target = rider.distance + pace * min(secondsSinceNews, MAX_GUESS_SECONDS)
            val before = distance
            distance = if (abs(target - distance) > JUMP_DISTANCE) target else distance + (target - distance) * min(1f, DISTANCE_CATCH_UP * dt)
            height += (rider.height - height) * min(1f, HEIGHT_CATCH_UP * dt)
            gaitPhase += (distance - before).coerceAtLeast(0f) * GALLOP_STRIDE
        }

        fun ui(x: Float, name: String?): RodeoWildHorseUi {
            val isInTheAir = height > 1f
            return RodeoWildHorseUi(
                x = x,
                pose = RodeoHorsePose(
                    height = height,
                    gaitPhase = gaitPhase,
                    airborne = isInTheAir,
                    riderLean = if (isInTheAir) 1f else 0f,
                    pitchDegrees = if (isInTheAir) 0f else gallopRock(gaitPhase),
                    pivotX = 12f,
                    pivotY = 12f,
                    hindLegScale = 1f,
                    frontLegFold = 0f,
                    hatLift = 0f,
                    glow = 0f,
                    riderId = rider.userId,
                    ghost = true,
                ),
                friendName = name,
                lassoable = false,
            )
        }
    }
}
