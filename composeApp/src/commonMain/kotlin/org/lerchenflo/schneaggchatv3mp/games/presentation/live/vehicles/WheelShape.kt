package org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Finish
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshBuilder
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.meshShape
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val Rubber = Color(0xFF17181A)
private val Tread = Color(0xFF222427)
private val InsideRim = Color(0xFF0C0D0E)
private val Disc = Color(0xFF8A8D92)
private const val SIDES = 28
private const val SIMPLE_SIDES = 12

internal data class WheelForm(val radius: Float, val width: Float, val spokes: Int = 5, val rimShare: Float = 0.7f, val rim: Color = Color(0xFFC9CDD2))

/** Two wheels [track] apart, around the middle between them, so that they can turn as one thing. */
internal fun axleShape(form: WheelForm, track: Float, detail: Detail = Detail.FULL): MeshShape = meshShape { axle(form, track, detail) }

internal fun MeshBuilder.axle(form: WheelForm, track: Float, detail: Detail) = listOf(-1f, 1f).forEach { side ->
    val x = side * track / 2
    if (detail == Detail.FULL) wheel(form, x, side) else simpleWheel(form, x, side)
}

private fun MeshBuilder.simpleWheel(form: WheelForm, x: Float, side: Float) {
    val half = form.width / 2
    val rim = form.radius * form.rimShare
    tube(Point3(x - side * half, 0f, 0f), Point3(x + side * half, 0f, 0f), form.radius, form.radius, Rubber, sides = SIMPLE_SIDES)
    tube(Point3(x, 0f, 0f), Point3(x + side * (half + 0.012f), 0f, 0f), rim, rim, form.rim, sides = SIMPLE_SIDES, glow = Finish.CHROME.mark)
    tube(Point3(x, 0f, 0f), Point3(x + side * (half + 0.02f), 0f, 0f), rim * 0.4f, rim * 0.4f, InsideRim, sides = SIMPLE_SIDES / 2)
}

private fun MeshBuilder.wheel(form: WheelForm, x: Float, side: Float) {
    val half = form.width / 2
    val rim = form.radius * form.rimShare
    fun ring(finish: Finish, color: Color, vararg profile: Pair<Float, Float>) = skin(SIDES, profile.size, isClosed = true, glow = finish.mark, color = { color }) { column, row ->
        val angle = column * 2 * PI.toFloat() / SIDES
        val (out, radius) = profile[row]
        Point3(x + side * out, cos(angle) * radius, side * sin(angle) * radius)
    }
    val radius = form.radius
    ring(Finish.DULL, Rubber, -half to rim * 0.8f, -half to radius * 0.9f, -half * 0.86f to radius)
    ring(Finish.DULL, Tread, -half * 0.86f to radius, half * 0.86f to radius)
    ring(Finish.DULL, Rubber, half * 0.86f to radius, half * 0.98f to radius * 0.95f, half to (radius + rim) / 2, half * 0.94f to rim)
    ring(Finish.CHROME, form.rim, half * 0.94f to rim, half * 0.97f to rim * 0.97f, half * 0.9f to rim * 0.92f, half * 0.55f to rim * 0.9f)
    ring(Finish.DULL, InsideRim, half * 0.55f to rim * 0.9f, half * 0.1f to rim * 0.88f, half * 0.1f to 0.001f)
    ring(Finish.CHROME, Disc, half * 0.2f to rim * 0.68f, half * 0.24f to rim * 0.66f, half * 0.24f to rim * 0.3f)
    repeat(form.spokes) { spoke(x, side, angle = it * 2 * PI.toFloat() / form.spokes, half, rim, form) }
    ring(Finish.CHROME, form.rim, half * 0.6f to rim * 0.24f, half * 0.86f to rim * 0.2f, half * 0.9f to rim * 0.1f, half * 0.9f to 0.001f)
}

/** Flat in front, with flanks, a bit further out at the rim than at the hub. */
private fun MeshBuilder.spoke(x: Float, side: Float, angle: Float, half: Float, rim: Float, form: WheelForm) {
    val wide = rim * 1.05f / form.spokes
    fun at(out: Float, along: Float, aside: Float) = Point3(
        x + side * out,
        cos(angle) * along - sin(angle) * aside,
        side * (sin(angle) * along + cos(angle) * aside),
    )
    val hub = rim * 0.12f
    val end = rim * 0.95f
    fun face(a: Point3, b: Point3, c: Point3, d: Point3) = quad(a, d, c, b, form.rim, Finish.CHROME.mark)
    face(at(half * 0.86f, hub, -wide / 2), at(half * 0.86f, hub, wide / 2), at(half * 0.92f, end, wide * 0.42f), at(half * 0.92f, end, -wide * 0.42f))
    face(at(half * 0.4f, hub, -wide / 2), at(half * 0.86f, hub, -wide / 2), at(half * 0.92f, end, -wide * 0.42f), at(half * 0.5f, end, -wide * 0.42f))
    face(at(half * 0.86f, hub, wide / 2), at(half * 0.4f, hub, wide / 2), at(half * 0.5f, end, wide * 0.42f), at(half * 0.92f, end, wide * 0.42f))
}
