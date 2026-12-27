package org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles

import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshBuilder
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.meshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.cage.Cage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.cage.CageSurface
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.cage.Skin
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.cage.band
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.cage.cageSkin
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.cage.divided
import kotlin.math.abs

private const val LAMP_FRAME = 0.008f
internal const val SEAM_WIDTH = 0.007f
internal const val SEAM_LIFT = 0.003f

/** As a share of the width at the wheels. */
private const val TIRES_REACH = 0.97f

/** Everything of a car but its wheels and its [glass]. White lacquer gets the color of the car. */
internal class CarMeshes(val body: MeshShape, val glass: MeshShape?)

/** Not into a [Detail.SIMPLE] car, but into the others somebody can look. */
internal fun carMeshes(form: CarForm, detail: Detail): CarMeshes {
    if (detail == Detail.SIMPLE) return CarMeshes(body = meshShape { car(form, detail) }, glass = null)
    val shell = shellOf(form, detail)
    return CarMeshes(
        body = meshShape {
            car(form, detail, shell, isDrawn = { it !== CarSkins.Pane })
            interior(form, detail)
        },
        glass = meshShape {
            cageSkin(shell, isDrawn = { it === CarSkins.Pane })
            cageSkin(lampCover(form, detail), isDrawn = { it === CarSkins.LampCover })
        },
    )
}

private fun shellOf(form: CarForm, detail: Detail): Cage = carBody(form).divided(detail.divisions).fittedTo(form)

/** Clear and flush with the body, over the lamps. */
private fun lampCover(form: CarForm, detail: Detail): Cage {
    val closed = CarCage(form).cage.mirrored().apply { sink(CarAreas.Headlight, LAMP_FRAME, depth = 0.002f, rim = CarSkins.Trim, floor = CarSkins.LampCover, corners = form.lampCorners) }
    return closed.around(CarSkins.LampCover, rings = 3).divided(detail.divisions).fittedTo(form)
}

internal fun MeshBuilder.car(form: CarForm, detail: Detail, body: Cage = shellOf(form, detail), isDrawn: (Skin) -> Boolean = { true }) {
    cageSkin(body, isDrawn) { shadeAt(it, form) }
    wheelRooms(form)
    val surface = CageSurface(body)
    if (detail != Detail.SIMPLE) body.seams.forEach { band(surface.spotsOn(it), SEAM_WIDTH, SEAM_LIFT, CarSkins.Dark) }
    frontLamps(surface, form, detail)
    rearLamps(surface, form, detail)
    carParts(form, surface, detail)
}

/** From the middle of one wheel to the other: the tires end where the body does. */
internal fun CarForm.track(): Float = width * minOf(plan.at(frontAxle), plan.at(rearAxle)) * TIRES_REACH - wheel.width

/** With all openings: windows, lamps, air intakes. */
internal fun carBody(form: CarForm): Cage = CarCage(form).cage.mirrored().apply {
    window(CarAreas.Windscreen, frame = 0.03f)
    window(CarAreas.RearWindow, frame = 0.03f)
    window(CarAreas.SideWindow, frame = 0.02f)
    sink(CarAreas.Headlight, width = LAMP_FRAME, depth = 0.004f, rim = CarSkins.Trim, corners = form.lampCorners)
    sink(CarAreas.Headlight, width = 0.012f, depth = form.lampDepth, rim = form.lampWall, floor = form.lampFloor, corners = form.lampCorners)
    sink(CarAreas.RearLamp, width = 0.012f, depth = 0.014f, rim = CarSkins.Trim, corners = form.lampCorners)
    sink(CarAreas.RearLamp, width = 0.02f, depth = -0.008f, rim = if (form.hasRoundLamps) CarSkins.RearLampPanel else CarSkins.RearLampBright, floor = form.rearLampFloor, corners = form.lampCorners)
    sink(CarAreas.LampPanel, width = 0.012f, depth = 0.014f, rim = CarSkins.Trim, floor = CarSkins.Trim)
    opening(CarAreas.Grille, frame = 0.014f, depth = 0.05f)
    opening(CarAreas.Intake, frame = 0.02f, depth = 0.09f)
    opening(CarAreas.SideIntake, frame = 0.02f, depth = 0.06f)
    opening(CarAreas.SideVent, frame = 0.02f, depth = 0.05f)
    sink(CarAreas.PlateBay, width = 0.03f, depth = if (form.hasSoftEnds) 0.05f else 0.025f, rim = CarSkins.Lacquer, floor = CarSkins.Lacquer, corners = 1)
    sink(CarAreas.Diffuser, width = 0.03f, depth = 0.05f, rim = CarSkins.Plastic, floor = CarSkins.Plastic)
}

private fun Cage.window(area: Skin, frame: Float) = sink(area, width = frame, depth = 0.006f, rim = CarSkins.WindowFrame, floor = CarSkins.Pane, corners = 1)

/** A dark hole with an edge that goes inwards. */
private fun Cage.opening(area: Skin, frame: Float, depth: Float) {
    sink(area, width = frame, depth = depth * 0.3f, rim = CarSkins.Trim, corners = 1)
    sink(area, width = 0.004f, depth = depth, rim = CarSkins.Dark, floor = CarSkins.Dark, corners = 1)
}

/** Dividing makes a body a bit smaller than its cage. */
internal fun Cage.fittedTo(form: CarForm): Cage {
    val widest = points.maxOf { abs(it.x) }
    val front = points.minOf { it.z }
    val rear = points.maxOf { it.z }
    val wide = form.width / 2 / widest
    return moved { point ->
        val end = if (point.z < form.frontAxle) front / form.frontAxle else if (point.z > form.rearAxle) rear / form.rearAxle else return@moved point.copy(x = point.x * wide)
        val axle = if (point.z < form.frontAxle) form.frontAxle else form.rearAxle
        val stretch = (form.length / 2 / abs(axle) - 1f) / (end - 1f)
        Point3(point.x * wide, point.y, axle + (point.z - axle) * stretch)
    }
}

/** Light hardly gets to the lower parts. */
private fun shadeAt(point: Point3, form: CarForm): Float = 0.6f + 0.4f * ((point.y - form.sill) / 0.4f).coerceIn(0f, 1f)

/** The dark inside behind the wheels, and the floor. */
private fun MeshBuilder.wheelRooms(form: CarForm) {
    val inside = form.width - 0.62f
    val arch = form.wheel.radius + form.archGap
    val skin = CarSkins.Dark
    for (axle in listOf(form.frontAxle, form.rearAxle)) box(Point3(0f, form.sill, axle), inside, form.wheel.radius + arch - form.sill, arch * 2.1f, skin.color, glow = skin.finish.mark)
    box(Point3(0f, form.sill + 0.012f, 0f), form.width - 0.2f, 0.02f, form.rearAxle - form.frontAxle - arch * 2, skin.color, glow = skin.finish.mark)
    fun floor(y: Float, from: Float, to: Float) = box(Point3(0f, y + 0.02f, (from + to) / 2), form.width * 0.6f, 0.02f, to - from, skin.color, glow = skin.finish.mark)
    floor(form.front.heights.first(), from = -form.length / 2 + 0.12f, to = form.frontAxle - arch)
    floor(form.rear.heights.first(), from = form.rearAxle + arch, to = form.length / 2 - form.rear.backs.first() - 0.12f)
}
