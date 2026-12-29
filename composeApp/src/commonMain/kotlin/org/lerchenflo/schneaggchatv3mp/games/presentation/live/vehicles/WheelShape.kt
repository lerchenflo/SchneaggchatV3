package org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshBuilder
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.meshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Finish
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.cage.Cage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.cage.SOFT
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.cage.Skin
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.cage.cageSkin
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.cage.divided
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val BOLTS = 5
private const val HUB = 0.2f

private val Rubber = Skin(Finish.DULL, Color(0xFF131416))
private val Groove = Skin(Finish.DULL, Color(0xFF060607))
private val Barrel = Skin(Finish.CHROME, Color(0xFF3A3E43))
private val Disc = Skin(Finish.CHROME, Color(0xFFA7ABB0))
private val DiscHat = Skin(Finish.DULL, Color(0xFF2B2D30))

/** [spokes] stand alone or in pairs. */
internal class WheelForm(
    val radius: Float,
    val width: Float,
    val spokes: Int = 5,
    val isDoubleSpoke: Boolean = false,
    /** 1 is a normal one. */
    val spokeWidth: Float = 1f,
    /** Of the whole radius. */
    val rimShare: Float = 0.72f,
    val rim: Color = Color(0xFFB4B9BF),
    val caliper: Color = Color(0xFF3B3E42),
    /** Of pressed steel with holes around the hub, then [spokes] is their number. */
    val isSteel: Boolean = false,
)

/** Two wheels [track] apart, around the middle between them, so that they can turn as one thing. */
internal fun axleShape(form: WheelForm, track: Float, detail: Detail = Detail.FULL): MeshShape = meshShape { axle(form, track, detail) }

internal fun MeshBuilder.axle(form: WheelForm, track: Float, detail: Detail) = Sides.forEach { side -> wheelAt(form, side * track / 2, side, detail) }

/**
 * The two wheels of a front axle [track] apart, [at] is where they are along the vehicle. Each is a thing of its own, so that it can be steered.
 * Keywords: wheel, front, steer, axle, mesh, turn
 */
internal fun steeredWheels(form: WheelForm, track: Float, at: Float, detail: Detail): List<VehicleAxle<MeshShape>> = Sides.map { side ->
    VehicleAxle(meshShape { wheelAt(form, x = 0f, side, detail) }, at, form.radius, x = side * track / 2, isSteered = true)
}

/**
 * One wheel with its middle at [x], [side] is where its outer side is: 1 to the right.
 * Keywords: wheel, mesh, side, detail, tire
 */
private fun MeshBuilder.wheelAt(form: WheelForm, x: Float, side: Float, detail: Detail) =
    if (detail == Detail.SIMPLE) simpleWheel(form, x, side, detail.sides) else wheel(form, x, side, detail)

private fun MeshBuilder.simpleWheel(form: WheelForm, x: Float, side: Float, sides: Int) {
    val half = form.width / 2
    val rim = form.radius * form.rimShare
    tube(Point3(x - side * half, 0f, 0f), Point3(x + side * half, 0f, 0f), form.radius, form.radius, Rubber.color, sides = sides)
    tube(Point3(x, 0f, 0f), Point3(x + side * (half + 0.004f), 0f, 0f), rim, rim, form.rim, sides = sides, glow = Finish.CHROME.mark)
    tube(Point3(x, 0f, 0f), Point3(x + side * (half + 0.008f), 0f, 0f), rim * 0.4f, rim * 0.4f, Groove.color, sides = sides / 2)
}

private fun MeshBuilder.wheel(form: WheelForm, x: Float, side: Float, detail: Detail) {
    val half = form.width / 2
    val radius = form.radius
    val rim = radius * form.rimShare
    val metal = Skin(Finish.CHROME, form.rim)
    fun ring(skin: Skin, vararg profile: Pair<Float, Float>) = turned(x, side, detail.sides, skin, profile.toList())
    if (detail == Detail.FULL) tire(form, ::ring) else smoothTire(form, ::ring)
    // The edge of the rim, the well behind it, the brake
    ring(metal, half * 0.97f to rim * 1.005f, half * 1f to rim * 0.995f, half * 0.99f to rim * 0.97f, half * 0.9f to rim * 0.945f)
    ring(Barrel, half * 0.9f to rim * 0.945f, half * 0.3f to rim * 0.9f, -half * 0.5f to rim * 0.9f)
    ring(Groove, -half * 0.5f to rim * 0.9f, -half * 0.5f to 0.001f)
    ring(Disc, -half * 0.05f to rim * 0.8f, 0f to rim * 0.79f, 0f to rim * 0.42f)
    ring(DiscHat, 0f to rim * 0.42f, half * 0.2f to rim * 0.4f, half * 0.22f to 0.001f)
    // Hub with its cap
    ring(metal, half * 0.2f to rim * HUB * 1.25f, half * 0.52f to rim * HUB * 1.2f, half * 0.6f to rim * HUB, half * 0.6f to rim * 0.1f)
    ring(Skin(Finish.GLASS, Color(0xFF0B0C0E)), half * 0.6f to rim * 0.1f, half * 0.68f to rim * 0.085f, half * 0.7f to 0.001f)
    if (form.isSteel) steel(form, x, side, metal, detail) else repeat(form.spokes) { number ->
        val angle = number * TURN / form.spokes
        if (form.isDoubleSpoke) Sides.forEach { twin -> spoke(form, x, side, metal, angle, lean = twin * TURN / form.spokes * 0.17f, wide = 0.6f, detail.divisions - 1) } else spoke(form, x, side, metal, angle, lean = 0f, wide = form.spokeWidth, detail.divisions - 1)
    }
    if (detail == Detail.FULL) repeat(BOLTS) { number ->
        val angle = (number + 0.5f) * TURN / BOLTS
        val at = Point3(x + side * half * 0.56f, cos(angle) * rim * 0.15f, sin(angle) * rim * 0.15f)
        tube(at, at + Point3(side * 0.012f, 0f, 0f), 0.009f, 0.008f, Barrel.color, sides = 6, glow = Finish.CHROME.mark)
    }
}

/** A closed dish. Its holes are only dark spots on it. */
private fun MeshBuilder.steel(form: WheelForm, x: Float, side: Float, metal: Skin, detail: Detail) {
    val half = form.width / 2
    val rim = form.radius * form.rimShare
    turned(x, side, detail.sides, metal, listOf(half * 0.7f to rim * 0.95f, half * 0.5f to rim * 0.82f, half * 0.66f to rim * 0.62f, half * 0.62f to rim * 0.45f, half * 0.45f to rim * 0.3f, half * 0.5f to 0.001f))
    repeat(form.spokes) { number ->
        val angle = number * TURN / form.spokes
        val at = Point3(x + side * half * 0.6f, cos(angle) * rim * 0.72f, sin(angle) * rim * 0.72f)
        ellipsoid(at, Point3(0.012f, rim * 0.085f, rim * 0.085f), Groove.color, rings = 6, sides = 10, glow = Groove.finish.mark)
    }
}

private fun smoothTire(form: WheelForm, ring: (Skin, Array<out Pair<Float, Float>>) -> Unit) {
    val half = form.width / 2
    val radius = form.radius
    ring(Rubber, arrayOf(-half to radius * 0.9f, -half * 0.8f to radius, half * 0.8f to radius, half to radius * 0.93f, half to radius * form.rimShare))
}

/** Grooves around the tread, a round shoulder, a side that bulges out and sinks again before the rim. */
private fun tire(form: WheelForm, ring: (Skin, Array<out Pair<Float, Float>>) -> Unit) {
    val half = form.width / 2
    val radius = form.radius
    val rim = radius * form.rimShare
    val wall = radius - rim
    fun rubber(vararg profile: Pair<Float, Float>) = ring(Rubber, profile)
    rubber(-half * 0.9f to rim, -half to rim + wall * 0.5f, -half * 0.9f to radius * 0.985f, -half * 0.78f to radius)
    val treads = listOf(-0.78f, -0.42f, -0.36f, -0.03f, 0.03f, 0.36f, 0.42f, 0.78f)
    treads.chunked(2).forEach { (from, to) -> rubber(half * from to radius, half * to to radius) }
    treads.drop(1).dropLast(1).chunked(2).forEach { (from, to) -> ring(Groove, arrayOf(half * from to radius, half * from to radius - 0.008f, half * to to radius - 0.008f, half * to to radius)) }
    rubber(
        half * 0.78f to radius, half * 0.88f to radius * 0.992f, half * 0.95f to radius - wall * 0.14f, half * 0.985f to radius - wall * 0.24f,
        half * 0.97f to radius - wall * 0.27f, half * 1.01f to radius - wall * 0.5f, half * 1.01f to radius - wall * 0.72f, half * 0.97f to rim * 1.005f,
    )
}

/** Turns a profile around the axle. Each point of it is how far out and how far from the middle it is. */
private fun MeshBuilder.turned(x: Float, side: Float, sides: Int, skin: Skin, profile: List<Pair<Float, Float>>) =
    skin(sides, profile.size, isClosed = true, glow = skin.finish.mark, color = { skin.color }) { column, row ->
        val angle = column * TURN / sides
        val (out, radius) = profile[row]
        Point3(x + side * out, cos(angle) * radius, side * sin(angle) * radius)
    }

/** From the hub outwards it first runs inside of the wheel and then comes up to the rim. */
private fun MeshBuilder.spoke(form: WheelForm, x: Float, side: Float, metal: Skin, angle: Float, lean: Float, wide: Float, divisions: Int) {
    val half = form.width / 2
    val rim = form.radius * form.rimShare
    val pitch = rim * wide * 1.15f / form.spokes
    fun at(out: Float, along: Float, aside: Float, turn: Float) = Point3(
        x + side * half * out,
        cos(turn) * along - sin(turn) * aside,
        side * (sin(turn) * along + cos(turn) * aside),
    )
    val cage = Cage()
    val sections = SpokeSections.map { (share, out, width) ->
        val turn = angle + lean * share
        val foot = pitch * width / 2
        listOf(at(out - 0.4f, rim * share, -foot * 1.15f, turn), at(out, rim * share, -foot * 0.75f, turn), at(out, rim * share, foot * 0.75f, turn), at(out - 0.4f, rim * share, foot * 1.15f, turn)).map(cage::point)
    }
    sections.zipWithNext { near, far ->
        for (line in 0 until near.lastIndex) cage.face(far[line], far[line + 1], near[line + 1], near[line], metal)
        for (line in 1..2) cage.crease(near[line], far[line], SOFT)
    }
    cageSkin(cage.divided(divisions))
}

/** How far from the hub, how far out, how wide. */
private val SpokeSections = listOf(Triple(HUB * 0.9f, 0.55f, 1.15f), Triple(0.42f, 0.6f, 0.95f), Triple(0.72f, 0.76f, 0.95f), Triple(0.98f, 0.95f, 1.25f))
private const val TURN = 2 * PI.toFloat()
