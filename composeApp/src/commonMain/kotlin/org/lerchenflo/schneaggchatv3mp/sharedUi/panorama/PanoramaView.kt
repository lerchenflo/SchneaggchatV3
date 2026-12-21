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
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.abs

private const val DEFAULT_VERTICAL_FOV = 75f
private const val MIN_VERTICAL_FOV = 30f
private const val MAX_VERTICAL_FOV = 100f

/** Stops just before straight up / down, where turning left and right would spin around one point. */
private const val MAX_PITCH = 85f

private const val MOUSE_WHEEL_ZOOM = 1.1f

/** How far from exactly 2:1 an image may be and still count as a full panorama (rounding of thumbnails). */
private const val PANORAMA_SHAPE_TOLERANCE = 0.02f

/**
 * Where a [PanoramaView] looks: [yawDegrees] clockwise from the image centre (0 until < 360),
 * [pitchDegrees] up from the horizon, and the vertical field of view.
 */
@Stable
class PanoramaViewState {
    var yawDegrees by mutableFloatStateOf(0f)
        private set
    var pitchDegrees by mutableFloatStateOf(0f)
        private set
    var verticalFovDegrees by mutableFloatStateOf(DEFAULT_VERTICAL_FOV)
        private set

    fun turnBy(yawDelta: Float, pitchDelta: Float) {
        yawDegrees = normalizedDegrees(yawDegrees + yawDelta)
        pitchDegrees = (pitchDegrees + pitchDelta).coerceIn(-MAX_PITCH, MAX_PITCH)
    }

    /** [factor] above 1 zooms in, like spreading two fingers. */
    fun zoomBy(factor: Float) {
        verticalFovDegrees = (verticalFovDegrees / factor).coerceIn(MIN_VERTICAL_FOV, MAX_VERTICAL_FOV)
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
 * view, pinch and mouse wheel zoom. Drawn on the GPU as a textured sphere.
 */
@Composable
fun PanoramaView(
    image: ImageBitmap,
    state: PanoramaViewState,
    modifier: Modifier = Modifier,
) {
    val mesh = remember(image) { PanoramaMesh(image.width, image.height) }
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
        val vertices = mesh.project(state.yawDegrees, state.pitchDegrees, state.verticalFovDegrees, size)
        drawIntoCanvas { it.drawVertices(vertices, BlendMode.Modulate, paint) }
    }
}

private fun Modifier.panoramaGestures(state: PanoramaViewState): Modifier = this
    .pointerInput(state) {
        detectTransformGestures { _, pan, zoom, _ ->
            if (size.height == 0) return@detectTransformGestures
            // The photo follows the finger: dragging right looks further left
            val degreesPerPixel = state.verticalFovDegrees / size.height
            state.turnBy(yawDelta = -pan.x * degreesPerPixel, pitchDelta = pan.y * degreesPerPixel)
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
