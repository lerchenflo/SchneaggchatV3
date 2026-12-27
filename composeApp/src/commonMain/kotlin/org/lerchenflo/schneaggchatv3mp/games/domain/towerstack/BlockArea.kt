package org.lerchenflo.schneaggchatv3mp.games.domain.towerstack

import kotlinx.serialization.Serializable

/** The field the tower stands on is a square, this long on both sides. */
const val TOWER_FIELD_SIZE = 300f

/** Of the block on the ground, on both sides. */
const val TOWER_GROUND_SIZE = 80f

/** The two directions bars slide in, in turn. */
enum class SlideAxis {
    X, Z;

    companion object {
        /** [height]: how many blocks are stacked already, without the ground. */
        fun atHeight(height: Int): SlideAxis = if (height % 2 == 0) X else Z
    }
}

/** What a block covers, seen from above: [x] and [z] are its lower edges, [width] goes along x and [depth] along z. */
@Serializable
data class BlockArea(val x: Float, val z: Float, val width: Float, val depth: Float) {
    val centerX: Float get() = x + width / 2
    val centerZ: Float get() = z + depth / 2

    fun startOn(axis: SlideAxis): Float = if (axis == SlideAxis.X) x else z

    fun sizeOn(axis: SlideAxis): Float = if (axis == SlideAxis.X) width else depth

    fun endOn(axis: SlideAxis): Float = startOn(axis) + sizeOn(axis)

    /** The same on the other axis. */
    fun with(axis: SlideAxis, start: Float, size: Float = sizeOn(axis)): BlockArea = when (axis) {
        SlideAxis.X -> copy(x = start, width = size)
        SlideAxis.Z -> copy(z = start, depth = size)
    }

    /** What of this block hangs over beside [placed], when it slid on [axis]. Null: nothing. */
    fun overhangBeside(placed: BlockArea, axis: SlideAxis): BlockArea? = when {
        startOn(axis) < placed.startOn(axis) -> with(axis, startOn(axis), placed.startOn(axis) - startOn(axis))
        endOn(axis) > placed.endOn(axis) -> with(axis, placed.endOn(axis), endOn(axis) - placed.endOn(axis))
        else -> null
    }

    companion object {
        val GROUND = BlockArea(
            x = (TOWER_FIELD_SIZE - TOWER_GROUND_SIZE) / 2,
            z = (TOWER_FIELD_SIZE - TOWER_GROUND_SIZE) / 2,
            width = TOWER_GROUND_SIZE,
            depth = TOWER_GROUND_SIZE,
        )
    }
}
