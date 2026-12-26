package org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles

import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshBuilder
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.meshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.cage.Cage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.cage.Skin
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.cage.block
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.cage.boxCorners
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.cage.cageSkin
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.cage.divided
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.cage.roundedBlock
import androidx.compose.ui.graphics.Color
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val HIP_UNDER_SHOULDER = 0.28f

/** From the seat to the roof. */
private const val HEADROOM = 0.8f
private const val LINING_THICKNESS = 0.025f
private const val SEAT_WIDTH = 0.48f
private const val FOLDED_LENGTH = 0.36f
private const val WHEEL_RADIUS = 0.17f
private const val WHEEL_STEPS = 16

/** Where people sit, for everything that is seen through the glass. */
private class Cabin(form: CarForm) {
    val seat = form.width * 0.19f
    val frontBack = form.doorGaps.second - 0.06f
    val hip = minOf(form.shoulder.at(frontBack) - HIP_UNDER_SHOULDER, form.cabin.roof.at(frontBack) - form.cabin.roofDrop - HEADROOM)
    val rearBack = minOf(form.rearAxle - 0.2f, form.cabin.rearTop + 0.25f, form.cabin.rearBase - 0.32f)
    val hasBench = rearBack - frontBack > 0.55f
    val inside = form.width * form.cabin.baseShare - 0.12f
    val driverHip = Point3(-seat, hip, frontBack)
    val wheel = driverHip + Point3(0f, 0.33f, -0.56f)
}

/** Seats, a dashboard and a driver. */
internal fun MeshBuilder.interior(form: CarForm, detail: Detail) {
    val cabin = Cabin(form)
    val divisions = detail.divisions
    front(form, cabin, detail)
    driver(cabin.driverHip, detail)
    if (form.cabin.isClosedBehind) return partition(form, cabin)
    if (form.cabin.isOpen) foldedRoof(form, cabin, divisions)
    if (cabin.hasBench) for (side in Sides) seat(Point3(side * cabin.seat, cabin.hip + 0.05f, cabin.rearBack), SEAT_WIDTH + 0.1f, divisions)
    val shelfFrom = (if (cabin.hasBench) cabin.rearBack else cabin.frontBack) + 0.1f
    val shelfTo = form.cabin.rearBase - 0.22f
    if (shelfTo - shelfFrom > 0.15f) {
        val y = form.shoulder.at(shelfTo) - 0.06f
        block(Point3(0f, y, (shelfFrom + shelfTo) / 2), cabin.inside * 0.9f, 0.04f, shelfTo - shelfFrom, CarSkins.Dashboard, divisions = 1)
    }
}

private fun MeshBuilder.front(form: CarForm, cabin: Cabin, detail: Detail) {
    lining(form)
    dashboard(form, cabin, detail)
    for (side in Sides) seat(Point3(side * cabin.seat, cabin.hip, cabin.frontBack), SEAT_WIDTH, detail.divisions)
}

/** A thick roll of fabric in front of the boot. */
private fun MeshBuilder.foldedRoof(form: CarForm, cabin: Cabin, divisions: Int) {
    val z = form.cabin.rearBase - FOLDED_LENGTH / 2
    block(Point3(0f, form.shoulder.at(z) + 0.02f, z), cabin.inside + 0.06f, 0.17f, FOLDED_LENGTH, CarSkins.Fabric, divisions)
}

/** Between the seats and the load. */
private fun MeshBuilder.partition(form: CarForm, cabin: Cabin) {
    val z = cabin.frontBack + 0.25f
    val top = form.cabin.roof.at(z) - form.cabin.roofDrop - 0.03f
    block(Point3(0f, (form.sill + top) / 2, z), minOf(cabin.inside, form.width * form.cabin.topShare - 0.1f), top - form.sill, 0.04f, CarSkins.Lining, divisions = 1)
}

/** Roof, pillars and doors from the inside. */
private fun MeshBuilder.lining(form: CarForm) {
    val shell: Cage = carBody(form).divided(1).fittedTo(form)
    val along = form.cabin.frontBase + 0.1f..form.cabin.rearBase - 0.05f
    cageSkin(
        shell.lining(LINING_THICKNESS, CarSkins.Lining) { face ->
            (face.skin === CarSkins.Lacquer || face.skin === CarSkins.Trim) && face.corners.all { shell.points[it].z in along && shell.points[it].y > form.sill }
        },
    )
}

private fun MeshBuilder.dashboard(form: CarForm, cabin: Cabin, detail: Detail) {
    val from = form.cabin.frontBase + 0.06f
    val top = form.shoulder.at(from) - 0.01f
    block(Point3(0f, top - 0.14f, from + 0.33f), cabin.inside, 0.28f, 0.66f, CarSkins.Dashboard, detail.divisions)
    block(Point3(-cabin.seat, top + 0.01f, from + 0.55f), 0.36f, 0.1f, 0.16f, CarSkins.Dashboard, detail.divisions)
    block(Point3(0.02f, top + 0.02f, from + 0.665f), 0.26f, 0.14f, 0.012f, CarSkins.Screen, divisions = 1)
    if (detail == Detail.FULL) steeringWheel(cabin.wheel)
}

internal fun MeshBuilder.steeringWheel(middle: Point3) {
    // It leans towards the driver
    fun at(step: Int): Point3 {
        val angle = step * 2 * PI.toFloat() / WHEEL_STEPS
        return middle + Point3(cos(angle) * WHEEL_RADIUS, sin(angle) * WHEEL_RADIUS * 0.92f, -sin(angle) * WHEEL_RADIUS * 0.4f)
    }
    repeat(WHEEL_STEPS) { tube(at(it), at(it + 1), 0.015f, 0.015f, CarSkins.Dark.color, sides = 6) }
    for (step in listOf(0, WHEEL_STEPS / 2, WHEEL_STEPS * 3 / 4)) tube(middle, at(step), 0.018f, 0.012f, CarSkins.Dashboard.color, sides = 5)
}

/** [hip]: where the backrest begins. */
private fun MeshBuilder.seat(hip: Point3, width: Float, divisions: Int) {
    block(hip + Point3(0f, -0.04f, -0.24f), width, 0.16f, 0.5f, CarSkins.Seat, divisions)
    leaning(hip + Point3(0f, 0.27f, 0f), width, height = 0.56f, thickness = 0.13f, by = 0.1f, CarSkins.Seat, divisions)
    for (side in Sides) leaning(hip + Point3(side * (width / 2 - 0.03f), 0.24f, -0.03f), 0.07f, height = 0.44f, thickness = 0.16f, by = 0.08f, CarSkins.SeatEdge, divisions)
    leaning(hip + Point3(0f, 0.63f, 0.05f), 0.24f, height = 0.17f, thickness = 0.09f, by = 0.02f, CarSkins.Seat, divisions)
}

private fun MeshBuilder.leaning(middle: Point3, width: Float, height: Float, thickness: Float, by: Float, skin: Skin, divisions: Int) {
    val corners = boxCorners(middle, width, height, thickness).mapIndexed { index, corner -> if (index < 4) corner else corner + Point3(0f, 0f, by) }
    cageSkin(roundedBlock(corners, skin).divided(divisions))
}

/** The visor is a dark window in it. */
private fun MeshBuilder.helmet(middle: Point3, sides: Int) {
    val rings = sides * 3 / 4
    fun colorAt(place: Point3): Color {
        val from = place - middle
        val isVisor = from.z < -0.045f && from.y in -0.025f..0.045f
        return if (isVisor) CarSkins.Trim.color else CarSkins.Helmet.color
    }
    skin(sides, rings + 1, isClosed = true, glow = CarSkins.Helmet.finish.mark, color = ::colorAt) { column, row ->
        val around = column * 2 * PI.toFloat() / sides
        val up = (row.toFloat() / rings - 0.5f) * PI.toFloat()
        middle + Point3(sin(around) * cos(up) * 0.108f, sin(up) * 0.12f, cos(around) * cos(up) * 0.128f)
    }
}

internal fun MeshBuilder.driver(hip: Point3, detail: Detail) {
    torso(hip, detail)
    arms(hip, detail)
}

private fun MeshBuilder.torso(hip: Point3, detail: Detail) {
    leaning(hip + Point3(0f, 0.25f, -0.13f), 0.42f, height = 0.46f, thickness = 0.2f, by = 0.07f, CarSkins.Overall, detail.divisions)
    helmet(hip + Point3(0f, 0.55f, -0.11f), sides = detail.sides * 3 / 4)
}

private fun MeshBuilder.arms(hip: Point3, detail: Detail) {
    for (side in Sides) {
        val shoulder = hip + Point3(side * 0.2f, 0.42f, -0.1f)
        val hand = hip + Point3(side * 0.13f, 0.36f, -0.54f)
        val elbow = (shoulder + hand) * 0.5f + Point3(side * 0.07f, -0.1f, 0f)
        tube(shoulder, elbow, 0.055f, 0.045f, CarSkins.Overall.color, sides = detail.sides / 5)
        tube(elbow, hand, 0.045f, 0.035f, CarSkins.Overall.color, sides = detail.sides / 5)
    }
}

private const val AIRBAG_RADIUS = 0.25f
private const val AIRBAG_DEPTH = 0.15f
private const val AIRBAG_STEPS = 28

/** The front of a car from inside, in parts that move in a crash. [torso] and [arms] turn around [hip], the [airbag] around its middle. */
internal class CrashCabin<Mesh>(val room: Mesh, val torso: Mesh, val arms: Mesh, val airbag: Mesh, val hip: Point3, val wheel: Point3) {
    val airbagDepth: Float get() = AIRBAG_DEPTH

    fun <Other> map(change: (Mesh) -> Other) = CrashCabin(change(room), change(torso), change(arms), change(airbag), hip, wheel)
}

/** The same for every closed car. */
internal fun crashCabinShapes(form: CarForm = Estate): CrashCabin<MeshShape> {
    val cabin = Cabin(form)
    return CrashCabin(
        room = meshShape { front(form, cabin, Detail.FULL) },
        torso = meshShape { torso(Point3.Zero, Detail.FULL) },
        arms = meshShape { arms(Point3.Zero, Detail.FULL) },
        airbag = meshShape { airbag() },
        hip = cabin.driverHip,
        wheel = cabin.wheel,
    )
}

private fun MeshBuilder.airbag() = skin(AIRBAG_STEPS, AIRBAG_STEPS / 2 + 1, isClosed = true, glow = CarSkins.Airbag.finish.mark, color = { CarSkins.Airbag.color }) { column, row ->
    val around = column * 2 * PI.toFloat() / AIRBAG_STEPS
    val up = (row * 2f / AIRBAG_STEPS - 0.5f) * PI.toFloat()
    Point3(sin(around) * cos(up) * AIRBAG_RADIUS, sin(up) * AIRBAG_RADIUS, cos(around) * cos(up) * AIRBAG_DEPTH)
}
