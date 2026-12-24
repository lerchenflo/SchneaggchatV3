package org.lerchenflo.schneaggchatv3mp.games.data.live

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonClassDiscriminator
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoCard
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoColor
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoEvent
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoEventKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoHand
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoSeat
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoStanding
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoTable

/** Schneaggo, server to app. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("t")
sealed interface SchneaggoFrame {
    @Serializable
    @SerialName("state")
    data class State(
        val step: Int,
        val round: Int = 1,
        val rounds: Int = 1,
        val phase: SchneaggoPhase,
        val phaseEndsAt: Long,
        val seats: List<SchneaggoSeatDto>,
        val currentSeat: Int? = null,
        val isClockwise: Boolean = true,
        val topCard: SchneaggoCardDto,
        val color: SchneaggoColorDto,
        val drawSum: Int = 0,
        val lastMove: SchneaggoEventDto? = null,
        val roundWinnerSeat: Int? = null,
        val roundPoints: Int? = null,
    ) : SchneaggoFrame

    /** Only for its owner, after every [State] with the same step. */
    @Serializable
    @SerialName("hand")
    data class Hand(
        val step: Int,
        val cards: List<SchneaggoCardDto> = emptyList(),
        val playable: Set<Int> = emptySet(),
        val throwable: Set<Int> = emptySet(),
        val canDraw: Boolean = false,
        val canPass: Boolean = false,
        val canCall: Boolean = false,
    ) : SchneaggoFrame

    @Serializable
    @SerialName("matchEnd")
    data class MatchEnd(val places: List<SchneaggoPlaceDto> = emptyList()) : SchneaggoFrame
}

/** Schneaggo, app to server. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("t")
sealed interface SchneaggoInput {
    @Serializable
    @SerialName("play")
    data class Play(val step: Int, val cardId: Int, val color: SchneaggoColorDto? = null, val targetSeat: Int? = null, @EncodeDefault(EncodeDefault.Mode.NEVER) val dropX: Float? = null, @EncodeDefault(EncodeDefault.Mode.NEVER) val dropY: Float? = null) : SchneaggoInput

    @Serializable
    @SerialName("throwIn")
    data class ThrowIn(val step: Int, val cardId: Int, @EncodeDefault(EncodeDefault.Mode.NEVER) val dropX: Float? = null, @EncodeDefault(EncodeDefault.Mode.NEVER) val dropY: Float? = null) : SchneaggoInput

    @Serializable
    @SerialName("draw")
    data class Draw(val step: Int) : SchneaggoInput

    @Serializable
    @SerialName("pass")
    data class Pass(val step: Int) : SchneaggoInput

    @Serializable
    @SerialName("call")
    data object Call : SchneaggoInput

    @Serializable
    @SerialName("catch")
    data class Catch(val seat: Int) : SchneaggoInput

    @Serializable
    @SerialName("back")
    data object Back : SchneaggoInput
}

/** The server still has the names of the first colors. */
@Serializable
enum class SchneaggoColorDto(val color: SchneaggoColor) {
    ORANGE(SchneaggoColor.RED),
    TEAL(SchneaggoColor.GREEN),
    PURPLE(SchneaggoColor.BLUE),
    PINK(SchneaggoColor.PINK),
}

@Serializable
data class SchneaggoCardDto(val id: Int, val color: SchneaggoColorDto? = null, val kind: SchneaggoKind, val number: Int? = null)

@Serializable
data class SchneaggoSeatDto(
    val seat: Int,
    val userId: String,
    val cardCount: Int = 0,
    val points: Int = 0,
    val goneSince: Long? = null,
    val isAway: Boolean = false,
    val hasCalled: Boolean = false,
    val isCatchable: Boolean = false,
)

@Serializable
data class SchneaggoEventDto(
    val seat: Int,
    val kind: SchneaggoEventKind,
    val card: SchneaggoCardDto? = null,
    val drawnCount: Int = 0,
    val targetSeat: Int? = null,
    val dropX: Float? = null,
    val dropY: Float? = null,
)

@Serializable
data class SchneaggoPlaceDto(val userId: String, val place: Int, val points: Int = 0)

fun SchneaggoMatch?.after(frame: SchneaggoFrame): SchneaggoMatch {
    val before = this ?: SchneaggoMatch()
    return when (frame) {
        // The hand of the step before stays until the new one is there, it just can't be played from
        is SchneaggoFrame.State -> before.copy(table = frame.toTable(), end = null)
        is SchneaggoFrame.Hand -> before.copy(hand = frame.toHand())
        is SchneaggoFrame.MatchEnd -> before.copy(end = SchneaggoEnd(frame.places.map { SchneaggoStanding(it.userId, it.place, it.points) }))
    }
}

fun SchneaggoMove.toInput(): SchneaggoInput = when (this) {
    is SchneaggoMove.Play -> SchneaggoInput.Play(step, card.id, color?.toDto(), targetSeat, dropX = spot?.x, dropY = spot?.y)
    is SchneaggoMove.ThrowIn -> SchneaggoInput.ThrowIn(step, card.id, dropX = spot?.x, dropY = spot?.y)
    is SchneaggoMove.Draw -> SchneaggoInput.Draw(step)
    is SchneaggoMove.Pass -> SchneaggoInput.Pass(step)
    SchneaggoMove.Call -> SchneaggoInput.Call
    is SchneaggoMove.Catch -> SchneaggoInput.Catch(seat)
    SchneaggoMove.ComeBack -> SchneaggoInput.Back
}

private fun SchneaggoFrame.State.toTable() = SchneaggoTable(
    step = step,
    round = round,
    rounds = rounds,
    phase = phase,
    phaseEndsAt = phaseEndsAt,
    seats = seats.map { it.toSeat() },
    currentSeat = currentSeat,
    isClockwise = isClockwise,
    topCard = topCard.toCard(),
    color = color.color,
    drawSum = drawSum,
    lastEvent = lastMove?.toEvent(),
    roundWinnerSeat = roundWinnerSeat,
    roundPoints = roundPoints ?: 0,
)

private fun SchneaggoFrame.Hand.toHand(): SchneaggoHand {
    val ownCards = cards.map { it.toCard() }
    return SchneaggoHand(
        step = step,
        cards = ownCards,
        playable = ownCards.filter { it.id in playable }.toSet(),
        throwable = ownCards.filter { it.id in throwable }.toSet(),
        canDraw = canDraw,
        canPass = canPass,
        canCall = canCall,
    )
}

private fun SchneaggoSeatDto.toSeat() = SchneaggoSeat(
    seat = seat,
    userId = userId,
    cardCount = cardCount,
    points = points,
    isConnected = goneSince == null,
    isAway = isAway,
    hasCalled = hasCalled,
    isCatchable = isCatchable,
)

private fun SchneaggoEventDto.toEvent() = SchneaggoEvent(seat, kind, card?.toCard(), drawnCount, targetSeat, cardSpotOf(dropX, dropY))

private fun SchneaggoCardDto.toCard() = SchneaggoCard(id, color?.color, kind, number)

private fun SchneaggoColor.toDto() = SchneaggoColorDto.entries.first { it.color == this }
