package org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles

import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshBuilder
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.cage.CageSurface
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.cage.Skin
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.cage.Spot
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.cage.band
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

private const val SCAN_STEP = 0.004f
private const val BAND_STEPS = 14
private const val LINE_LIFT = 0.05f
private const val LENS_LIFT = 0.04f

/** Of the height of a lamp. */
private const val LENS_SHARE = 0.26f
private val LensPlaces = listOf(0.3f, 0.56f)

private const val INDICATOR_SHARE = 0.86f
private const val INDICATOR_UNTIL = 0.97f

/** The room of one lamp on the right side, seen against [look]. */
private class LampRoom(private val surface: CageSurface, private val skin: Skin, private val isFront: Boolean) {
    private val places = surface.placesOf(skin).filter { it.x > 0f }
    val inner = places.minOf { it.x }
    val outer = places.maxOf { it.x }
    private val low = places.minOf { it.y }
    private val high = places.maxOf { it.y }

    val isUpright: Boolean get() = high - low > outer - inner

    fun acrossAt(share: Float): Float = inner + (outer - inner) * share

    fun spot(x: Float, y: Float): Spot? = if (isFront) surface.fromFront(x, y, skin) else surface.fromBehind(x, y, skin)

    /** From its lower to its upper edge at [x]. */
    fun heightsAt(x: Float): ClosedFloatingPointRange<Float>? {
        val steps = ((high - low) / SCAN_STEP).toInt()
        val inside = (0..steps).map { low + it * SCAN_STEP }.filter { spot(x, it) != null }
        return if (inside.isEmpty()) null else inside.first()..inside.last()
    }

    fun heightAt(x: Float): Float = heightsAt(x)?.let { it.endInclusive - it.start } ?: 0f

    /** Along the lamp at a share of its height. */
    fun line(shares: ClosedFloatingPointRange<Float>, height: Float): List<Spot> = (0..BAND_STEPS).mapNotNull { step ->
        val x = acrossAt(shares.start + (shares.endInclusive - shares.start) * step / BAND_STEPS)
        heightsAt(x)?.let { spot(x, it.start + (it.endInclusive - it.start) * height) }
    }
}

/** What is seen behind the lights in a front lamp. */
internal val CarForm.lampFloor: Skin get() = when {
    hasOldLamps -> CarSkins.LampMirror
    hasRoundLamps -> CarSkins.LampBowl
    else -> CarSkins.LampHousing
}

internal val CarForm.rearLampFloor: Skin get() = if (hasRoundLamps) CarSkins.RearLampPanel else CarSkins.RearLampDark

/** The sides of the room behind the clear cover. */
internal val CarForm.lampWall: Skin get() = if (hasRoundLamps) CarSkins.LampMirror else CarSkins.LampWall
internal val CarForm.lampDepth: Float get() = if (hasRoundLamps) 0.095f else 0.075f

/** For how many divisions the corners of the lamps stay sharp. */
internal val CarForm.lampCorners: Int get() = if (hasRoundLamps) 0 else 1

/** Behind the clear cover: a light line under the upper edge and two small lenses that look ahead, or one big light. */
internal fun MeshBuilder.frontLamps(surface: CageSurface, form: CarForm, detail: Detail) {
    val room = LampRoom(surface, form.lampFloor, isFront = true)
    if (form.hasOldLamps) return oldLamps(room, detail)
    if (form.hasRoundLamps) return roundFrontLamps(room, surface, form, detail)
    bothSides(room.line(0.05f..0.95f, height = 0.95f).calmed()) { line, _ -> band(line, width = 0.012f, lift = LINE_LIFT, skin = CarSkins.LampRing) }
    indicators(room, from = 0.68f, lift = LINE_LIFT)
    for (share in LensPlaces) {
        val x = room.acrossAt(share)
        val heights = room.heightsAt(x) ?: continue
        val spot = room.spot(x, heights.start + (heights.endInclusive - heights.start) * 0.45f) ?: continue
        val radius = (heights.endInclusive - heights.start) * LENS_SHARE
        for (side in Sides) projector(spot.lifted(LENS_LIFT).copy(x = side * x), radius, detail.sides / 2)
    }
}

private const val OLD_LIGHT_AT = 0.36f
private const val OLD_LIGHT_SHARE = 0.42f

private fun MeshBuilder.oldLamps(room: LampRoom, detail: Detail) {
    indicators(room, from = 0.72f, lift = LINE_LIFT, until = 0.9f)
    val x = room.acrossAt(OLD_LIGHT_AT)
    val heights = room.heightsAt(x) ?: return
    val spot = room.spot(x, (heights.start + heights.endInclusive) / 2) ?: return
    val radius = (heights.endInclusive - heights.start) * OLD_LIGHT_SHARE
    for (side in Sides) {
        val behind = spot.lifted(LENS_LIFT).copy(x = side * x)
        tube(behind + Point3(0f, 0f, 0.06f), behind, radius * 0.7f, radius, CarSkins.Chrome.color, sides = detail.sides / 2, glow = CarSkins.Chrome.finish.mark)
        ellipsoid(behind, Point3(radius * 0.94f, radius * 0.94f, 0.02f), CarSkins.Lens.color, rings = detail.sides / 4, sides = detail.sides / 2, glow = CarSkins.Lens.finish.mark)
    }
}

/** The outline of a lamp has corners, a light line runs smoothly past them. */
private fun List<Spot>.calmed(): List<Spot> = mapIndexed { index, spot ->
    val near = subList(maxOf(index - 1, 0), minOf(index + 2, size))
    Spot(near.fold(Point3.Zero) { sum, other -> sum + other.place } * (1f / near.size), spot.out)
}

/** A lens in a dark barrel with a thin bright ring. */
private fun MeshBuilder.projector(behind: Point3, radius: Float, sides: Int) {
    fun ahead(by: Float) = behind + Point3(0f, 0f, -by)
    tube(ahead(-0.06f), ahead(0.012f), radius * 1.2f, radius * 1.2f, CarSkins.Chrome.color, sides = sides, glow = CarSkins.Chrome.finish.mark)
    tube(ahead(0.01f), ahead(0.0135f), radius * 1.08f, radius * 1.02f, CarSkins.Dark.color, sides = sides, glow = CarSkins.Dark.finish.mark)
    ellipsoid(ahead(0.012f), Point3(radius * 0.8f, radius * 0.8f, 0.01f), CarSkins.Lens.color, rings = sides / 2, sides = sides, glow = CarSkins.Lens.finish.mark)
}

internal fun MeshBuilder.rearLamps(surface: CageSurface, form: CarForm, detail: Detail) {
    val room = LampRoom(surface, form.rearLampFloor, isFront = false)
    if (room.isUpright) return uprightRearLamps(room)
    if (form.hasRoundLamps) return roundRearLamps(room, detail)
    for (height in listOf(0.36f, 0.66f)) {
        bothSides(room.line(0.08f..0.68f, height)) { line, _ -> band(line.asReversed(), width = 0.014f, lift = 0.004f, skin = CarSkins.RearLampBright) }
    }
    indicators(room, from = 0.7f, lift = 0.004f)
    if (form.hasLightBar) {
        val y = (form.rear.heights[3] + form.rear.heights[4]) / 2
        val line = (-BAND_STEPS..BAND_STEPS).mapNotNull { surface.fromBehind(it * room.inner * 1.02f / BAND_STEPS, y) }
        band(line, width = 0.018f, lift = 0.004f, skin = CarSkins.RearLampBright)
    }
}

private const val INDICATOR_LIFT = 0.004f

/** The inner light is a big mirror with a bulb, beside it are two lenses in barrels. */
private fun MeshBuilder.roundFrontLamps(room: LampRoom, surface: CageSurface, form: CarForm, detail: Detail) {
    for ((share, size) in listOf(0.28f to 0.58f, 0.6f to 0.43f, 0.84f to 0.37f)) roundLamp(room, share, size, height = 0.52f) { spots, radius ->
        for (spot in spots) {
            // They look ahead, although the lamp lies back
            val light = Spot(spot.place, (spot.out + Point3(0f, 0f, -1.4f)).normalized())
            if (share < 0.5f) mirrorLight(light, radius, detail) else lensLight(light, radius, detail)
        }
    }
    bumperIndicators(surface, form, detail)
    sideIndicators(surface, form)
}

/** How far the lights stand out of the floor of the lamp. */
private const val LIGHT_LIFT = 0.052f

/** A hollow mirror, its middle shines when the light is on. */
private fun MeshBuilder.mirrorLight(light: Spot, radius: Float, detail: Detail) {
    fun hollow(from: Float, to: Float, skin: Skin) = turned(light, detail, skin, (0..HOLLOW_STEPS).map { step ->
        val out = from + (to - from) * step / HOLLOW_STEPS
        radius * out to LIGHT_LIFT - HOLLOW_DEPTH * (1f - out * out)
    })
    hollow(0f, 0.42f, CarSkins.LitMirror)
    hollow(0.42f, 0.92f, CarSkins.Chrome)
    barrel(light, radius, detail)
    val bulb = light.lifted(LIGHT_LIFT - HOLLOW_DEPTH * 0.45f)
    ellipsoid(bulb, Point3(radius * 0.15f, radius * 0.15f, radius * 0.22f), CarSkins.Lens.color, rings = 8, sides = detail.sides / 2, glow = CarSkins.Lens.finish.mark)
}

private const val HOLLOW_STEPS = 6
private const val HOLLOW_DEPTH = 0.03f

/** A dome of glass behind a black ring. */
private fun MeshBuilder.lensLight(light: Spot, radius: Float, detail: Detail) {
    turned(light, detail, CarSkins.CoatedLens, (0..HOLLOW_STEPS).map { step ->
        val out = step.toFloat() / HOLLOW_STEPS
        radius * 0.68f * out to LIGHT_LIFT - 0.012f + radius * 0.3f * sqrt(1f - out * out)
    })
    turned(light, detail, CarSkins.LampHousing, listOf(radius * 0.66f to LIGHT_LIFT - 0.012f, radius * 0.92f to LIGHT_LIFT))
    barrel(light, radius, detail)
}

/** The shining ring around a light, and its outside down to the floor of the lamp. */
private fun MeshBuilder.barrel(light: Spot, radius: Float, detail: Detail) {
    val ring = (0..HOLLOW_STEPS).map { step ->
        val turn = PI.toFloat() * step / HOLLOW_STEPS
        radius * (0.97f - 0.05f * cos(turn)) to LIGHT_LIFT + radius * 0.06f * sin(turn)
    }
    turned(light, detail, CarSkins.Chrome, ring)
    turned(light, detail, CarSkins.LampMirror, listOf(radius * 1.02f to LIGHT_LIFT, radius * 1.06f to -0.03f))
}

/** A round surface seen from the front of [middle]: radius and height above it, from the middle to the outside. */
private fun MeshBuilder.turned(middle: Spot, detail: Detail, skin: Skin, profile: List<Pair<Float, Float>>) {
    val across = Point3.Up.cross(middle.out).normalized()
    val up = middle.out.cross(across)
    skin(columns = detail.sides, rows = profile.size, isClosed = true, glow = skin.finish.mark, color = { skin.color }) { column, row ->
        val (radius, height) = profile[row]
        val angle = 2 * PI.toFloat() * column / detail.sides
        middle.lifted(height) + (across * sin(angle) + up * cos(angle)) * radius
    }
}

/** Orange in the middle of a clear cover with round ends. */
private fun MeshBuilder.bumperIndicators(surface: CageSurface, form: CarForm, detail: Detail) {
    val y = (form.front.heights[2] + form.front.heights[3]) / 2
    val line = (0..BAND_STEPS).mapNotNull { step -> surface.fromFront(form.width / 2 * (0.6f + 0.18f * step / BAND_STEPS), y) }
    bothSides(line) { spots, side ->
        fun pill(height: Float, lift: Float, skin: Skin) {
            band(spots, height, lift, skin)
            for (end in listOf(spots.first(), spots.last())) tube(end.lifted(lift - 0.004f), end.lifted(lift), height / 2, height / 2, skin.color, sides = detail.sides / 2, glow = skin.finish.mark)
        }
        pill(height = 0.076f, lift = INDICATOR_LIFT, skin = CarSkins.Trim)
        pill(height = 0.058f, lift = INDICATOR_LIFT * 2, skin = CarSkins.ReversingLamp)
        band(spots.drop(1).dropLast(4), width = 0.05f, lift = INDICATOR_LIFT * 3, skin = if (side < 0f) CarSkins.LeftIndicator else CarSkins.RightIndicator)
    }
}

/** Small ones on the fenders, they blink too. */
private fun MeshBuilder.sideIndicators(surface: CageSurface, form: CarForm) {
    val line = (0..4).mapNotNull { surface.fromRight(form.frontAxle - form.wheel.radius - 0.24f + it * 0.022f, form.front.heights[3] + 0.02f) }
    bothSides(line) { spots, side -> band(spots, width = 0.04f, lift = INDICATOR_LIFT, skin = if (side < 0f) CarSkins.LeftIndicator else CarSkins.RightIndicator) }
}

/** From the side inwards: the indicator, two red ones and the light for driving backwards. */
private fun MeshBuilder.roundRearLamps(room: LampRoom, detail: Detail) {
    val red = CarSkins.RearLampBright
    val skins = listOf(0.14f to { _: Float -> CarSkins.ReversingLamp }, 0.38f to { _ -> red }, 0.62f to { _ -> red }, 0.86f to { side -> if (side < 0f) CarSkins.LeftIndicator else CarSkins.RightIndicator })
    for ((share, skinOn) in skins) roundLamp(room, share, size = 0.4f) { spots, radius ->
        for (spot in spots) {
            disc(spot, 0f, 0.007f, radius, CarSkins.Trim, detail)
            disc(spot, 0.004f, 0.012f, radius * 0.93f, skinOn(spot.place.x), detail)
        }
    }
}

/** The same place on both sides. [size] is the radius and [height] the middle, both as a share of the height of the lamp there. */
private fun roundLamp(room: LampRoom, share: Float, size: Float, height: Float = 0.5f, draw: (spots: List<Spot>, radius: Float) -> Unit) {
    val x = room.acrossAt(share)
    val heights = room.heightsAt(x) ?: return
    val spot = room.spot(x, heights.start + (heights.endInclusive - heights.start) * height) ?: return
    draw(Sides.map { side -> Spot(spot.place.copy(x = side * x), spot.out.copy(x = side * spot.out.x)) }, (heights.endInclusive - heights.start) * size)
}

/** It lies in the surface of the car, between two heights above it, and is a bit narrower at its front. */
private fun MeshBuilder.disc(spot: Spot, from: Float, to: Float, radius: Float, skin: Skin, detail: Detail) =
    tube(spot.lifted(from), spot.lifted(to), radius, radius * 0.9f, skin.color, sides = detail.sides / 2, glow = skin.finish.mark)

/** On a van: the brake light below, the indicator above it. */
private fun MeshBuilder.uprightRearLamps(room: LampRoom) {
    val height = room.heightAt(room.acrossAt(0.5f))
    fun part(at: Float, share: Float, skinOn: (side: Float) -> Skin) = bothSides(room.line(0.14f..0.86f, at)) { line, side ->
        band(line.asReversed(), width = height * share, lift = 0.004f, skin = skinOn(side))
    }
    part(at = 0.3f, share = 0.4f) { CarSkins.RearLampBright }
    part(at = 0.74f, share = 0.28f) { side -> if (side < 0f) CarSkins.LeftIndicator else CarSkins.RightIndicator }
}

/** The outer end of the lamp from its lower to its upper edge, so that it is seen from far away. */
private fun MeshBuilder.indicators(room: LampRoom, from: Float, lift: Float, until: Float = INDICATOR_UNTIL) {
    val height = room.heightAt(room.acrossAt((from + 1f) / 2)) * INDICATOR_SHARE
    bothSides(room.line(from..until, height = 0.5f)) { line, side ->
        band(line, width = height, lift = lift, skin = if (side < 0f) CarSkins.LeftIndicator else CarSkins.RightIndicator)
    }
}

internal val Sides = listOf(-1f, 1f)

/** The same on the left, found on the right. */
internal fun bothSides(right: List<Spot>, draw: (line: List<Spot>, side: Float) -> Unit) {
    draw(right, 1f)
    draw(right.map { Spot(it.place.copy(x = -it.place.x), it.out.copy(x = -it.out.x)) }, -1f)
}
