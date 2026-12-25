package org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.Finish
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.MeshBuilder
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.MeshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.meshShape

private val Gap = Color(0xFF08090A)
private val DarkGlass = Color(0xFF0A0E13)
private val Steel = Color(0xFF2A2D31)
private val Bare = Color(0xFFA9AEB4)
private val WarmWhite = Color(0xFFFFF6E3)
private val LampRed = Color(0xFFD80F16)
private val Orange = Color(0xFFFF8A00)
private val Shares = listOf(0f, 0.03f, 0.1f, 0.25f, 0.45f, 0.65f, 0.85f, 0.95f, 0.98f, 1f)
private val Ways = List(57) { it / 56f }

internal val HeavyWheel = WheelForm(radius = 0.5f, width = 0.32f, spokes = 10, rimShare = 0.6f)
internal const val HEAVY_WIDTH = 2.5f
internal const val TRUCK_LENGTH = 11f
internal const val COACH_LENGTH = 12.5f
private const val CAB_LENGTH = 2.3f
private const val CARGO_FLOOR = 1.12f
internal val TruckAxles = listOf(-4.2f, 2.9f, 4.1f)
internal val CoachAxles = listOf(-3.7f, 2.6f, 3.8f)

private fun boxHull(width: Float, front: Profile, rear: Profile, low: Float, high: Float, corners: Float): Hull {
    val roundEdge = Profile(0f to 0.96f, 0.06f to 1f, 0.9f to 0.99f, 0.97f to 0.965f, 1f to 0.92f)
    return Hull(corners, corners, { width / 2 * roundEdge.at(it) }, front::at, rear::at, { low }, { high })
}

private fun plain(brightness: Float) = { _: Point3 -> Color(brightness, brightness, brightness) }

/** A cab with a long box behind it. */
internal fun truckShape(): MeshShape = meshShape {
    val nose = -TRUCK_LENGTH / 2
    val cab = boxHull(
        HEAVY_WIDTH * 0.98f,
        front = Profile(0f to nose + 0.1f, 0.2f to nose, 0.42f to nose + 0.03f, 0.75f to nose + 0.24f, 1f to nose + 0.55f),
        rear = Profile(0f to nose + CAB_LENGTH, 1f to nose + CAB_LENGTH), low = 0.45f, high = 3.05f, corners = 11f,
    )
    hullSkin(cab, Ways, Shares, crown = 0.05f, color = plain(1f))
    windscreen(cab, 0.46f..0.8f)
    patches(cab, cab.wayAlong(nose + 0.55f)..cab.wayAlong(nose + 1.6f), 0.48f..0.78f, Finish.GLASS, DarkGlass)
    faceOfHeavy(cab, lamps = 0.1f..0.18f, grille = 0.2f..0.38f)
    // The wind goes over the box
    box(Point3(0f, 3f, nose + 1.45f), 2f, 0.5f, 1.5f, Color.White, glow = Finish.PAINT.mark, topShare = 0.86f)
    val boxFront = nose + CAB_LENGTH + 0.3f
    val tail = TRUCK_LENGTH / 2
    val cargo = boxHull(HEAVY_WIDTH, Profile(0f to boxFront), Profile(0f to tail), low = CARGO_FLOOR, high = 3.6f, corners = 40f)
    hullSkin(cargo, Ways, Shares, crown = 0.01f, color = plain(1f))
    for (height in listOf(CARGO_FLOOR, 3.56f)) box(Point3(0f, height, (boxFront + tail) / 2), HEAVY_WIDTH + 0.03f, 0.07f, tail - boxFront + 0.03f, Bare, glow = Finish.CHROME.mark)
    chassis(from = nose + 1.2f, to = tail - 0.1f)
    for (side in listOf(-1f, 1f)) {
        box(Point3(side * 1.12f, 0.42f, -0.55f), 0.12f, 0.6f, 4.6f, Steel)
        ellipsoid(Point3(side * 1.42f, 2.15f, nose + 0.3f), Point3(0.1f, 0.3f, 0.12f), Steel, glow = Finish.GLASS.mark)
    }
    // Two doors with bars and hinges
    val back = tail + 0.012f
    box(Point3(0f, CARGO_FLOOR + 0.08f, back), 0.02f, 2.3f, 0.02f, Gap)
    for (x in listOf(-0.75f, -0.28f, 0.28f, 0.75f)) tube(Point3(x, CARGO_FLOOR + 0.1f, back + 0.02f), Point3(x, 3.5f, back + 0.02f), 0.018f, 0.018f, Bare, sides = 6, glow = Finish.CHROME.mark)
    rearOfHeavy(z = tail, height = 0.72f)
}

/** Large dark windows all around. */
internal fun coachShape(): MeshShape = meshShape {
    val nose = -COACH_LENGTH / 2
    val tail = COACH_LENGTH / 2
    val hull = boxHull(
        HEAVY_WIDTH,
        front = Profile(0f to nose + 0.12f, 0.12f to nose, 0.35f to nose + 0.04f, 0.8f to nose + 0.3f, 1f to nose + 0.6f),
        rear = Profile(0f to tail - 0.1f, 0.3f to tail, 0.8f to tail - 0.08f, 1f to tail - 0.3f), low = 0.4f, high = 3.35f, corners = 9f,
    )
    val arch = HeavyWheel.radius * 1.12f
    hullSkin(hull, (Ways + hull.waysOver(CoachAxles, arch)).distinct().sorted(), Shares, crown = 0.06f, color = plain(1f)) { hull.startOver(it, CoachAxles, HeavyWheel.radius, arch) }
    box(Point3(0f, 0.36f, 0f), 1.7f, 0.9f, COACH_LENGTH * 0.86f, Gap)
    windscreen(hull, 0.3f..0.88f)
    val pane = 1.42f
    patches(hull, hull.wayAlong(nose + 0.8f)..hull.wayAlong(tail - 0.5f), 0.46f..0.87f, Finish.GLASS, Gap, columns = 40, corners = 14f)
    repeat(((COACH_LENGTH - 1.4f) / pane).toInt()) { number ->
        val from = nose + 0.85f + number * pane
        patches(hull, hull.wayAlong(from)..hull.wayAlong(from + pane - 0.06f), 0.48f..0.85f, Finish.GLASS, DarkGlass, lift = 0.016f, corners = 14f)
    }
    patch(hull, acrossRear(hull.wayAcrossRear(0.84f)), 0.55f..0.86f, Finish.GLASS, DarkGlass, columns = 16)
    faceOfHeavy(hull, lamps = 0.1f..0.17f, grille = 0.04f..0.08f)
    // Luggage doors
    for (number in 0..3) hull.wayAlong(-2.2f + number * 1.2f).let { patches(hull, it - 0.0008f..it + 0.0008f, 0.04f..0.24f, Finish.DULL, Gap, columns = 3, corners = 30f) }
    patches(hull, hull.wayAlong(nose + 0.7f)..hull.wayAlong(tail - 0.4f), 0.3f..0.32f, Finish.CHROME, Bare, columns = 30, rows = 3, corners = 30f)
    for (side in listOf(-1f, 1f)) ellipsoid(Point3(side * 1.4f, 2.5f, nose + 0.1f), Point3(0.1f, 0.26f, 0.12f), Steel, glow = Finish.GLASS.mark)
    rearOfHeavy(z = tail - 0.02f, height = 0.75f)
}

private fun MeshBuilder.windscreen(hull: Hull, shares: ClosedFloatingPointRange<Float>) =
    patch(hull, acrossFront(hull.wayAcross(0.93f)), shares, Finish.GLASS, DarkGlass, lift = 0.012f, columns = 40, rows = 9, corners = 12f)

private fun MeshBuilder.faceOfHeavy(hull: Hull, lamps: ClosedFloatingPointRange<Float>, grille: ClosedFloatingPointRange<Float>) {
    patch(hull, acrossFront(hull.wayAcross(0.66f)), grille, Finish.GLASS, Gap, columns = 16)
    patches(hull, hull.wayAcross(0.6f)..hull.wayAcross(0.95f), lamps, Finish.GLASS, Gap, corners = 5f)
    val middle = (lamps.start + lamps.endInclusive) / 2
    val half = (lamps.endInclusive - lamps.start) * 0.3f
    patches(hull, hull.wayAcross(0.64f)..hull.wayAcross(0.86f), middle - half..middle + half, Finish.HEADLIGHT, WarmWhite, lift = 0.018f, corners = 4f)
    patches(hull, hull.wayAcross(0.88f)..hull.wayAcross(0.94f), middle - half..middle + half, Finish.LEFT_INDICATOR, Orange, lift = 0.018f)
}

private fun MeshBuilder.rearOfHeavy(z: Float, height: Float) {
    box(Point3(0f, height - 0.18f, z - 0.1f), HEAVY_WIDTH * 0.94f, 0.34f, 0.16f, Steel)
    for (side in listOf(-1f, 1f)) {
        box(Point3(side * 0.95f, height - 0.09f, z - 0.01f), 0.4f, 0.16f, 0.04f, LampRed, glow = Finish.REAR_LIGHT.mark)
        box(Point3(side * 0.66f, height - 0.09f, z - 0.01f), 0.14f, 0.16f, 0.04f, Orange, glow = (if (side < 0) Finish.LEFT_INDICATOR else Finish.RIGHT_INDICATOR).mark)
    }
}

private fun MeshBuilder.chassis(from: Float, to: Float) {
    box(Point3(0f, 0.62f, (from + to) / 2), 1f, 0.5f, to - from, Steel)
    for (axle in TruckAxles) box(Point3(0f, 0.45f, axle), 1.6f, 0.12f, 0.12f, Steel)
}
