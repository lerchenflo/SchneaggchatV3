package org.lerchenflo.schneaggchatv3mp.games.data.live

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonClassDiscriminator
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazePosition
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SnailMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SnailTrack

/** Walking in Schneaggman and Salt!, app to server. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("t")
sealed interface SnailInput {
    @Serializable
    @SerialName("move")
    data class Move(val x: Float, val y: Float, val put: Int) : SnailInput
}

/** Whole numbers are the middle of a tile. */
@Serializable
data class SnailAtDto(val id: Int, val x: Float, val y: Float)

fun SnailMove.toInput(): SnailInput = SnailInput.Move(x, y, put)

internal fun trackAt(x: Float, y: Float) = SnailTrack(MazePosition(x, y))

internal fun Map<Int, SnailTrack>.with(snails: List<SnailAtDto>, at: Long): Map<Int, SnailTrack> =
    this + snails.associate { snail -> snail.id to (this[snail.id]?.with(at, snail.x, snail.y) ?: trackAt(snail.x, snail.y)) }
