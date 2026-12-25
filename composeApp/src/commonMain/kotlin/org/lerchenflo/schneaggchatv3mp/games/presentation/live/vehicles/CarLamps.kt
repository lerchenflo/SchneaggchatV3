package org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles

import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshBuilder
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.cage.CageSurface
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.cage.Skin
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.cage.Spot
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.cage.band

private const val SCAN_STEP = 0.004f
private const val BAND_STEPS = 14
private const val LINE_LIFT = 0.05f
private const val LENS_LIFT = 0.04f

/** Of the height of a lamp. */
private const val LENS_SHARE = 0.26f
private val LensPlaces = listOf(0.3f, 0.56f)

/** The room of one lamp on the right side, seen against [look]. */
private class LampRoom(private val surface: CageSurface, private val skin: Skin, private val isFront: Boolean) {
    private val places = surface.placesOf(skin).filter { it.x > 0f }
    val inner = places.minOf { it.x }
    val outer = places.maxOf { it.x }
    private val low = places.minOf { it.y }
    private val high = places.maxOf { it.y }

    fun acrossAt(share: Float): Float = inner + (outer - inner) * share

    fun spot(x: Float, y: Float): Spot? = if (isFront) surface.fromFront(x, y, skin) else surface.fromBehind(x, y, skin)

    /** From its lower to its upper edge at [x]. */
    fun heightsAt(x: Float): ClosedFloatingPointRange<Float>? {
        val steps = ((high - low) / SCAN_STEP).toInt()
        val inside = (0..steps).map { low + it * SCAN_STEP }.filter { spot(x, it) != null }
        return if (inside.isEmpty()) null else inside.first()..inside.last()
    }

    /** Along the lamp at a share of its height. */
    fun line(shares: ClosedFloatingPointRange<Float>, height: Float): List<Spot> = (0..BAND_STEPS).mapNotNull { step ->
        val x = acrossAt(shares.start + (shares.endInclusive - shares.start) * step / BAND_STEPS)
        heightsAt(x)?.let { spot(x, it.start + (it.endInclusive - it.start) * height) }
    }
}

/** Behind the clear cover: a light line under the upper edge and two small lenses that look ahead. */
internal fun MeshBuilder.frontLamps(surface: CageSurface, detail: Detail) {
    val room = LampRoom(surface, CarSkins.LampHousing, isFront = true)
    bothSides(room.line(0.05f..0.95f, height = 0.95f).calmed()) { line, _ -> band(line, width = 0.012f, lift = LINE_LIFT, skin = CarSkins.LampRing) }
    bothSides(room.line(0.78f..0.96f, height = 0.55f)) { line, side -> band(line, width = 0.012f, lift = LINE_LIFT, skin = indicatorOn(side)) }
    for (share in LensPlaces) {
        val x = room.acrossAt(share)
        val heights = room.heightsAt(x) ?: continue
        val spot = room.spot(x, heights.start + (heights.endInclusive - heights.start) * 0.45f) ?: continue
        val radius = (heights.endInclusive - heights.start) * LENS_SHARE
        for (side in Sides) projector(spot.lifted(LENS_LIFT).copy(x = side * x), radius, detail.sides / 2)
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

internal fun MeshBuilder.rearLamps(surface: CageSurface, form: CarForm) {
    val room = LampRoom(surface, CarSkins.RearLampDark, isFront = false)
    for (height in listOf(0.36f, 0.66f)) {
        bothSides(room.line(0.08f..0.78f, height)) { line, _ -> band(line.asReversed(), width = 0.014f, lift = 0.004f, skin = CarSkins.RearLampBright) }
    }
    bothSides(room.line(0.82f..0.94f, height = 0.5f)) { line, side -> band(line, width = 0.03f, lift = 0.004f, skin = indicatorOn(side)) }
    if (form.hasLightBar) {
        val y = (form.rear.heights[3] + form.rear.heights[4]) / 2
        val line = (-BAND_STEPS..BAND_STEPS).mapNotNull { surface.fromBehind(it * room.inner * 1.02f / BAND_STEPS, y) }
        band(line, width = 0.018f, lift = 0.004f, skin = CarSkins.RearLampBright)
    }
}

private fun indicatorOn(side: Float) = if (side < 0f) CarSkins.LeftIndicator else CarSkins.RightIndicator

internal val Sides = listOf(-1f, 1f)

/** The same on the left, found on the right. */
internal fun bothSides(right: List<Spot>, draw: (line: List<Spot>, side: Float) -> Unit) {
    draw(right, 1f)
    draw(right.map { Spot(it.place.copy(x = -it.place.x), it.out.copy(x = -it.out.x)) }, -1f)
}
