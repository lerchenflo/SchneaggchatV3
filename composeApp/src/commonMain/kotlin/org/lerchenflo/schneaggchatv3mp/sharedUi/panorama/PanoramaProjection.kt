package org.lerchenflo.schneaggchatv3mp.sharedUi.panorama

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.VertexMode
import androidx.compose.ui.graphics.Vertices
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/** Mesh resolution: fine enough that the straight texture mapping per triangle shows no bends. */
private const val LONGITUDE_SEGMENTS = 48
private const val LATITUDE_SEGMENTS = 24

/** Points closer to the camera plane than this (or behind it) are not drawn. */
private const val NEAR_PLANE = 0.05f

/** How much of the camera's forward must be level to know which way it faced. */
private const val MIN_LEVEL_FORWARD = 0.01f

internal const val DEGREES_TO_RADIANS = (PI / 180.0).toFloat()

/** How far the camera is from the picture plane, in pixels: something at an angle is drawn tan(angle) times this from the centre. */
internal fun focalLength(verticalFovDegrees: Float, viewportHeight: Float): Float =
    (viewportHeight / 2f) / tan(verticalFovDegrees * DEGREES_TO_RADIANS / 2f)

/**
 * A 360° equirectangular image (2:1, horizontal centre = camera direction, top = straight up)
 * laid on a sphere around the viewer. [project] turns it into the triangles a perspective camera
 * looking in a direction sees, with texture coordinates in image pixels for an image shader.
 * [cameraRotation] as for [PanoramaView]: with it the horizon is level, also when the camera was tilted.
 */
internal class PanoramaMesh(imageWidth: Int, imageHeight: Int, cameraRotation: List<Double>? = null) {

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
        cameraRotation?.let(::upInPhoto)?.let { up -> level(directions, up) }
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

/**
 * Where straight up is in a photo (unit vector: x right, y up, z forward), from its camera's [rotation]: axis times
 * angle in radians, from the world (east, north, up) to the camera (right, down, forward). Null unless it is three finite numbers.
 * Keywords: rotation, axis, angle, up, tilt, camera, horizon
 */
private fun upInPhoto(rotation: List<Double>): FloatArray? {
    if (rotation.size != 3 || rotation.any { !it.isFinite() }) return null
    val angle = sqrt(rotation.sumOf { it * it })
    val (axisX, axisY, axisZ) = if (angle == 0.0) rotation else rotation.map { it / angle }
    val sinAngle = sin(angle)
    val rest = 1 - cos(angle)
    return floatArrayOf(
        (axisX * axisZ * rest + axisY * sinAngle).toFloat(),
        (axisX * sinAngle - axisY * axisZ * rest).toFloat(),
        (cos(angle) + axisZ * axisZ * rest).toFloat(),
    )
}

/**
 * Turns all [directions] (x right, y up, z forward, 3 floats each) in place, so that [up] points straight up. The photo's centre
 * keeps its compass direction. Nothing changes for a camera that looked straight up or down, its centre has none.
 * Keywords: level, straighten, horizon, tilt, panorama, rotate, directions
 */
private fun level(directions: FloatArray, up: FloatArray) {
    val (upX, upY, upZ) = up
    val forwardLength = sqrt(1 - upZ * upZ)
    if (!(forwardLength > MIN_LEVEL_FORWARD)) return

    // Forward without its part along up, and right at a right angle to both
    val forwardX = -upX * upZ / forwardLength
    val forwardY = -upY * upZ / forwardLength
    val forwardZ = forwardLength
    val rightX = upY * forwardZ - upZ * forwardY
    val rightY = upZ * forwardX - upX * forwardZ
    val rightZ = upX * forwardY - upY * forwardX
    for (index in directions.indices step 3) {
        val x = directions[index]
        val y = directions[index + 1]
        val z = directions[index + 2]
        directions[index] = x * rightX + y * rightY + z * rightZ
        directions[index + 1] = x * upX + y * upY + z * upZ
        directions[index + 2] = x * forwardX + y * forwardY + z * forwardZ
    }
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
