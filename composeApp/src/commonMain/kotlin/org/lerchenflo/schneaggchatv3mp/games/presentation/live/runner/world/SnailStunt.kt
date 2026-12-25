package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** What turns a snail or its board all the way around for a moment. */
internal enum class StuntKind(val seconds: Float, val height: Float) {
    /** After a crash: over the head, the board flies its own way. */
    SOMERSAULT(0.62f, 0.9f),

    /** Pushed: around to the side, the board comes after. */
    SIDE_ROLL(0.56f, 0.8f),

    /** In a jump: the board rolls over below the snail. */
    KICK_FLIP(0.46f, 0.24f),

    /** In a jump: the board turns flat below the snail. */
    SHOVE_IT(0.46f, 0.2f),

    /** In a high jump: the snail turns around, and the board does everything at once. */
    BIG_SPIN(0.8f, 0.3f),
}

private val JumpTricks = setOf(StuntKind.KICK_FLIP, StuntKind.SHOVE_IT, StuntKind.BIG_SPIN)

/** The middle of a snail over its board, it turns around this point. */
private const val MIDDLE_HEIGHT = 0.5f
private const val BOARD_HIGHER = 1.5f
private const val FULL_TURN = 2 * PI.toFloat()

/** Where a stunt has the snail and the board at the moment, besides everything else they do. */
internal class StuntPose {
    private var kind: StuntKind? = null
    private var side = 0
    private var startedAt = 0L

    var snailX = 0f
        private set
    var snailY = 0f
        private set
    var snailZ = 0f
        private set
    var snailPitch = 0f
        private set
    var snailRoll = 0f
        private set
    var snailTurn = 0f
        private set
    var boardY = 0f
        private set
    var boardTurn = 0f
        private set
    var boardPitch = 0f
        private set
    var boardRoll = 0f
        private set

    /** [side]: where it goes to, -1 to the left, 1 to the right. */
    fun start(kind: StuntKind, side: Int, now: Long) {
        // A crash or a push is shown to its end, also when the runner already jumps again
        if (kind in JumpTricks && this.kind != null && this.kind !in JumpTricks) return
        this.kind = kind
        this.side = side
        startedAt = now
    }

    /** On the ground nobody does tricks any more. */
    fun land() {
        if (kind in JumpTricks) rest()
    }

    fun update(now: Long) {
        val running = kind
        val share = if (running == null) 1f else (now - startedAt) / 1000f / running.seconds
        if (running == null || share >= 1f) return rest()
        val turned = turnedAt(share.coerceAtLeast(0f)) * FULL_TURN
        val lift = 4 * share * (1 - share) * running.height
        snailPitch = if (running == StuntKind.SOMERSAULT) -turned else 0f
        snailRoll = if (running == StuntKind.SIDE_ROLL) -side * turned else 0f
        // Turning around the middle instead of the feet
        snailX = MIDDLE_HEIGHT * sin(snailRoll)
        snailZ = -MIDDLE_HEIGHT * sin(snailPitch)
        snailY = lift + MIDDLE_HEIGHT * (1 - cos(snailPitch + snailRoll))
        boardY = if (running == StuntKind.SOMERSAULT) lift * BOARD_HIGHER else 0f
        boardPitch = if (running == StuntKind.SOMERSAULT) turned else 0f
        snailTurn = if (running == StuntKind.BIG_SPIN) turned else 0f
        boardTurn = if (running == StuntKind.SHOVE_IT || running == StuntKind.BIG_SPIN) turned else 0f
        boardRoll = if (running == StuntKind.KICK_FLIP || running == StuntKind.BIG_SPIN) turned else 0f
    }

    private fun turnedAt(share: Float): Float = share * share * (3 - 2 * share)

    private fun rest() {
        kind = null
        snailX = 0f
        snailY = 0f
        snailZ = 0f
        snailPitch = 0f
        snailRoll = 0f
        snailTurn = 0f
        boardY = 0f
        boardTurn = 0f
        boardPitch = 0f
        boardRoll = 0f
    }
}
