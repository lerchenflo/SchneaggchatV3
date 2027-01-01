package org.lerchenflo.schneaggchatv3mp.sharedUi.panorama

import androidx.compose.animation.core.animate
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.toSize
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.tan

/** Of the longer side of the view, so an upright phone sees much too; more would bend the edges a lot. */
private const val MAX_FIELD_OF_VIEW = 110f
private const val MIN_FIELD_OF_VIEW = 35f

/** Stops just before straight up / down, where turning left and right would spin around one point. */
private const val MAX_PITCH = 85f

private const val MOUSE_WHEEL_ZOOM = 1.1f

/** How far from exactly 2:1 an image may be and still count as a full panorama (rounding of thumbnails). */
private const val PANORAMA_SHAPE_TOLERANCE = 0.02f

/**
 * Where a [PanoramaView] looks: [yawDegrees] clockwise from the image centre (0 until < 360),
 * [pitchDegrees] up from the horizon, and how much it shows:
 * it starts zoomed out completely (user, 2026-12-22).
 */
@Stable
class PanoramaViewState {
    var yawDegrees by mutableFloatStateOf(0f)
        private set
    var pitchDegrees by mutableFloatStateOf(0f)
        private set
    /** From edge to edge of the longer side of the view. */
    var fieldOfViewDegrees by mutableFloatStateOf(MAX_FIELD_OF_VIEW)
        private set

    fun turnBy(yawDelta: Float, pitchDelta: Float) {
        yawDegrees = normalizedDegrees(yawDegrees + yawDelta)
        pitchDegrees = (pitchDegrees + pitchDelta).coerceIn(-MAX_PITCH, MAX_PITCH)
    }

    /** The spot of the photo that was under the finger at [from] stays under it at [to]. */
    fun drag(from: Offset, to: Offset, viewport: Size) {
        val focalLength = focalLength(verticalFieldOfView(viewport.width, viewport.height), viewport.height)
        fun degreesFromCenter(distance: Float) = atan(distance / focalLength) / DEGREES_TO_RADIANS
        turnBy(
            yawDelta = degreesFromCenter(from.x - viewport.width / 2) - degreesFromCenter(to.x - viewport.width / 2),
            pitchDelta = degreesFromCenter(to.y - viewport.height / 2) - degreesFromCenter(from.y - viewport.height / 2),
        )
    }

    /** [factor] above 1 zooms in, like spreading two fingers. */
    fun zoomBy(factor: Float) {
        fieldOfViewDegrees = (fieldOfViewDegrees / factor).coerceIn(MIN_FIELD_OF_VIEW, MAX_FIELD_OF_VIEW)
    }

    /** The field of view from the top to the bottom edge of a view of [width] x [height]. */
    fun verticalFieldOfView(width: Float, height: Float): Float {
        if (height >= width) return fieldOfViewDegrees
        val halfWidthTangent = tan(fieldOfViewDegrees / 2 * DEGREES_TO_RADIANS)
        return 2 * atan(halfWidthTangent * height / width) / DEGREES_TO_RADIANS
    }

    /** Turns the shorter way round until the view faces [targetYawDegrees]. */
    suspend fun animateYawTo(targetYawDegrees: Float) {
        val start = yawDegrees
        val turn = shortestTurn(from = start, to = targetYawDegrees)
        animate(initialValue = 0f, targetValue = 1f) { fraction, _ ->
            yawDegrees = normalizedDegrees(start + turn * fraction)
        }
    }
}

@Composable
fun rememberPanoramaViewState(): PanoramaViewState = remember { PanoramaViewState() }

/** Whether [image] has the 2:1 shape of a full 360° panorama; anything else must be shown flat. */
fun isPanoramaShaped(image: ImageBitmap): Boolean =
    abs(image.width - 2f * image.height) <= image.width * PANORAMA_SHAPE_TOLERANCE

/**
 * Look-around view of a 360° equirectangular [image] (see [isPanoramaShaped]): drag turns the
 * view, pinch and mouse wheel zoom. Drawn on the GPU as a textured sphere ([PanoramaMesh]).
 * [cameraRotation] makes the horizon level when the camera was tilted: axis times angle in radians, from the world
 * (east, north, up) to the camera (right, down, forward). Null shows the photo as it is.
 * Keywords: panorama, 360, photo, look around, sphere, horizon, tilt
 */
@Composable
fun PanoramaView(
    image: ImageBitmap,
    state: PanoramaViewState,
    modifier: Modifier = Modifier,
    cameraRotation: List<Double>? = null,
) {
    val mesh = remember(image, cameraRotation) { PanoramaMesh(image.width, image.height, cameraRotation) }
    val paint = remember(image) {
        Paint().apply {
            shader = ImageShader(image, TileMode.Clamp, TileMode.Clamp)
            filterQuality = FilterQuality.Medium
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .panoramaGestures(state)
    ) {
        val vertices = mesh.project(state.yawDegrees, state.pitchDegrees, state.verticalFieldOfView(size.width, size.height), size)
        drawIntoCanvas { it.drawVertices(vertices, BlendMode.Modulate, paint) }
    }
}

private fun Modifier.panoramaGestures(state: PanoramaViewState): Modifier = this
    .pointerInput(state) {
        detectTransformGestures { centroid, pan, zoom, _ ->
            if (size.height == 0) return@detectTransformGestures
            state.drag(from = centroid, to = centroid + pan, viewport = size.toSize())
            state.zoomBy(zoom)
        }
    }
    .pointerInput(state) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent()
                if (event.type != PointerEventType.Scroll) continue
                val scrollY = event.changes.firstOrNull()?.scrollDelta?.y ?: continue
                if (scrollY == 0f) continue
                state.zoomBy(if (scrollY < 0f) MOUSE_WHEEL_ZOOM else 1f / MOUSE_WHEEL_ZOOM)
                event.changes.forEach { it.consume() }
            }
        }
    }

private fun normalizedDegrees(degrees: Float): Float = ((degrees % 360f) + 360f) % 360f

/** Signed turn between -180 and 180 degrees. */
private fun shortestTurn(from: Float, to: Float): Float = ((to - from) % 360f + 540f) % 360f - 180f
