package org.lerchenflo.schneaggchatv3mp.sharedUi.panorama

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.VertexMode
import androidx.compose.ui.graphics.Vertices
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

/** Mesh resolution: fine enough that the straight texture mapping per triangle shows no bends. */
private const val LONGITUDE_SEGMENTS = 48
private const val LATITUDE_SEGMENTS = 24

/** Points closer to the camera plane than this (or behind it) are not drawn. */
private const val NEAR_PLANE = 0.05f

internal const val DEGREES_TO_RADIANS = (PI / 180.0).toFloat()

/** How far the camera is from the picture plane, in pixels: something at an angle is drawn tan(angle) times this from the centre. */
internal fun focalLength(verticalFovDegrees: Float, viewportHeight: Float): Float =
    (viewportHeight / 2f) / tan(verticalFovDegrees * DEGREES_TO_RADIANS / 2f)

/**
 * A 360° equirectangular image (2:1, horizontal centre = camera direction, top = straight up)
 * laid on a sphere around the viewer. [project] turns it into the triangles a perspective camera
 * looking in a direction sees, with texture coordinates in image pixels for an image shader.
 */
internal class PanoramaMesh(imageWidth: Int, imageHeight: Int) {

    private val vertexCount = (LONGITUDE_SEGMENTS + 1) * (LATITUDE_SEGMENTS + 1)

    /** Unit direction (x right, y up, z forward) of every vertex, 3 floats each. */
    private val directions = FloatArray(vertexCount * 3)

    private val textureCoordinates: List<Offset>

    // Texture-mapped triangles need a colour per vertex on Android; white times the image keeps the image as it is
    private val vertexColors = List(vertexCount) { Color.White }

    init {
        val coordinates = ArrayList<Offset>(vertexCount)
        for (row in 0..LATITUDE_SEGMENTS) {
            val v = row.toFloat() / LATITUDE_SEGMENTS
            val latitude = (0.5f - v) * PI.toFloat()
            for (column in 0..LONGITUDE_SEGMENTS) {
                val u = column.toFloat() / LONGITUDE_SEGMENTS
                val longitude = (u - 0.5f) * 2f * PI.toFloat()
                val index = vertexIndex(row, column) * 3
                directions[index] = cos(latitude) * sin(longitude)
                directions[index + 1] = sin(latitude)
                directions[index + 2] = cos(latitude) * cos(longitude)
                coordinates += Offset(u * imageWidth, v * imageHeight)
            }
        }
        textureCoordinates = coordinates
    }

    /**
     * The visible triangles for a camera turned [yawDegrees] to the right of the image centre and
     * [pitchDegrees] up, with [verticalFovDegrees] from the top to the bottom edge of [viewport].
     */
    fun project(yawDegrees: Float, pitchDegrees: Float, verticalFovDegrees: Float, viewport: Size): Vertices {
        val yaw = yawDegrees * DEGREES_TO_RADIANS
        val pitch = pitchDegrees * DEGREES_TO_RADIANS
        val focalLength = focalLength(verticalFovDegrees, viewport.height)
        val camera = CameraRotation(cos(yaw), sin(yaw), cos(pitch), sin(pitch))

        val positions = ArrayList<Offset>(vertexCount)
        val isVisible = BooleanArray(vertexCount)
        for (vertex in 0 until vertexCount) {
            val (x, y, z) = camera.rotate(directions, vertex * 3)
            isVisible[vertex] = z > NEAR_PLANE
            positions += if (isVisible[vertex]) {
                Offset(viewport.width / 2f + focalLength * x / z, viewport.height / 2f - focalLength * y / z)
            } else {
                Offset.Zero
            }
        }

        return Vertices(
            vertexMode = VertexMode.Triangles,
            positions = positions,
            textureCoordinates = textureCoordinates,
            colors = vertexColors,
            indices = visibleTriangleIndices(isVisible),
        )
    }

    private fun visibleTriangleIndices(isVisible: BooleanArray): List<Int> {
        val indices = ArrayList<Int>(LONGITUDE_SEGMENTS * LATITUDE_SEGMENTS * 6)
        fun addTriangle(a: Int, b: Int, c: Int) {
            if (isVisible[a] && isVisible[b] && isVisible[c]) indices.apply { add(a); add(b); add(c) }
        }
        for (row in 0 until LATITUDE_SEGMENTS) {
            for (column in 0 until LONGITUDE_SEGMENTS) {
                val topLeft = vertexIndex(row, column)
                val topRight = vertexIndex(row, column + 1)
                val bottomLeft = vertexIndex(row + 1, column)
                val bottomRight = vertexIndex(row + 1, column + 1)
                addTriangle(topLeft, bottomLeft, topRight)
                addTriangle(topRight, bottomLeft, bottomRight)
            }
        }
        return indices
    }

    private fun vertexIndex(row: Int, column: Int) = row * (LONGITUDE_SEGMENTS + 1) + column
}

/** Turns world directions into camera space: first the yaw around the vertical axis, then the pitch. */
private class CameraRotation(
    private val cosYaw: Float,
    private val sinYaw: Float,
    private val cosPitch: Float,
    private val sinPitch: Float,
) {
    fun rotate(directions: FloatArray, offset: Int): Triple<Float, Float, Float> {
        val x = directions[offset]
        val y = directions[offset + 1]
        val z = directions[offset + 2]
        val yawedX = x * cosYaw - z * sinYaw
        val yawedZ = x * sinYaw + z * cosYaw
        return Triple(
            yawedX,
            y * cosPitch - yawedZ * sinPitch,
            y * sinPitch + yawedZ * cosPitch,
        )
    }
}
