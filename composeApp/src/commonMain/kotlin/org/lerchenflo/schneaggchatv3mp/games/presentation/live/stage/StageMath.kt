package org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage

import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** Meters: x to the right, y up, z towards the viewer. The track runs towards -z. */
internal data class Point3(val x: Float, val y: Float, val z: Float) {
    operator fun plus(other: Point3) = Point3(x + other.x, y + other.y, z + other.z)
    operator fun minus(other: Point3) = Point3(x - other.x, y - other.y, z - other.z)
    operator fun times(factor: Float) = Point3(x * factor, y * factor, z * factor)

    fun cross(other: Point3) = Point3(
        x = y * other.z - z * other.y,
        y = z * other.x - x * other.z,
        z = x * other.y - y * other.x,
    )

    fun dot(other: Point3): Float = x * other.x + y * other.y + z * other.z

    val length: Float get() = sqrt(x * x + y * y + z * z)

    fun normalized(): Point3 = length.let { if (it == 0f) this else this * (1f / it) }

    companion object {
        val Zero = Point3(0f, 0f, 0f)
        val Up = Point3(0f, 1f, 0f)
    }
}

internal const val MATRIX_SIZE = 16

/**
 * Writes the matrix of a thing at a place into [matrix] (column by column, from [offset] on), so moving things
 * creates no new objects. Angles in radians: [turn] around y, then [pitch] around x, then [roll] around z.
 */
internal fun writePose(
    matrix: FloatArray,
    x: Float,
    y: Float,
    z: Float,
    turn: Float = 0f,
    pitch: Float = 0f,
    roll: Float = 0f,
    scaleX: Float = 1f,
    scaleY: Float = scaleX,
    scaleZ: Float = scaleX,
    offset: Int = 0,
) {
    val ct = cos(turn)
    val st = sin(turn)
    val cp = cos(pitch)
    val sp = sin(pitch)
    val cr = cos(roll)
    val sr = sin(roll)
    matrix[offset] = (ct * cr + st * sp * sr) * scaleX
    matrix[offset + 1] = cp * sr * scaleX
    matrix[offset + 2] = (-st * cr + ct * sp * sr) * scaleX
    matrix[offset + 3] = 0f
    matrix[offset + 4] = (-ct * sr + st * sp * cr) * scaleY
    matrix[offset + 5] = cp * cr * scaleY
    matrix[offset + 6] = (st * sr + ct * sp * cr) * scaleY
    matrix[offset + 7] = 0f
    matrix[offset + 8] = st * cp * scaleZ
    matrix[offset + 9] = -sp * scaleZ
    matrix[offset + 10] = ct * cp * scaleZ
    matrix[offset + 11] = 0f
    matrix[offset + 12] = x
    matrix[offset + 13] = y
    matrix[offset + 14] = z
    matrix[offset + 15] = 1f
}
