package org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Finish
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshBuilder
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.meshShape

private val Gap = Color(0xFF08090A)
private val DarkGlass = Color(0xFF0A0E13)
private val Steel = Color(0xFF2A2D31)
private val Bare = Color(0xFFA9AEB4)
private val WarmWhite = Color(0xFFFFF6E3)
private val LampRed = Color(0xFFD80F16)
private val Orange = Color(0xFFFF8A00)
private val Shares = listOf(0f, 0.03f, 0.1f, 0.25f, 0.45f, 0.65f, 0.85f, 0.95f, 0.98f, 1f)
private val Ways = List(57) { it / 56f }
private val BoxWays = listOf(0f, 0.04f, 0.06f, 0.075f, 0.09f, 0.11f, 0.5f, 0.89f, 0.91f, 0.925f, 0.94f, 0.96f, 1f)
private val BoxShares = listOf(0f, 0.02f, 0.5f, 0.97f, 1f)

internal val HeavyWheel = WheelForm(radius = 0.5f, width = 0.32f, spokes = 10, rimShare = 0.6f)
internal const val HEAVY_WIDTH = 2.5f
internal const val TRUCK_LENGTH = 11f
internal const val TRUCK_HEIGHT = 3.6f
internal const val COACH_LENGTH = 12.5f
internal const val COACH_HEIGHT = 3.35f
private const val CAB_LENGTH = 2.3f
private const val CARGO_FLOOR = 1.12f
private const val DEFLECTOR = 0.55f
internal val TruckAxles = listOf(-4.2f, 2.9f, 4.1f)

private const val DECK_WIDTH = 2.36f
private const val DECK_THICKNESS = 0.12f
private const val DECK_RIM = 0.16f
private const val DECK_RIBS = 14
private const val ROOM_UNDER_DECK = 0.14f
private val Deck = Color(0xFF6E757D)
private val DeckRib = Color(0xFF4A5057)
private val DeckArrow = Color(0xFFFFB020)
internal val TrailerAxles = listOf(2.1f, 3.3f)
internal val CoachAxles = listOf(-3.7f, 2.6f, 3.8f)

private fun boxHull(width: Float, front: Profile, rear: Profile, low: Float, high: Float, corners: Float, detail: Detail): Hull {
    val roundEdge = Profile(0f to 0.96f, 0.06f to 1f, 0.9f to 0.99f, 0.97f to 0.965f, 1f to 0.92f)
    return Hull(corners, corners, { width / 2 * roundEdge.at(it) }, front::at, rear::at, { low }, { high }, detail)
}

private fun plain(brightness: Float) = { _: Point3 -> Color(brightness, brightness, brightness) }

/** A cab with a long box behind it. */
internal fun truckShape(detail: Detail = Detail.FULL): MeshShape = meshShape { truck(TRUCK_HEIGHT, detail) }

/** [isFlat]: the cab is as high as the box, so that the roof is one plane. */
internal fun MeshBuilder.truck(height: Float, detail: Detail, isFlat: Boolean = false) {
    val nose = -TRUCK_LENGTH / 2
    val cabHeight = if (isFlat) height else height - DEFLECTOR
    cab(nose, cabHeight, detail)
    if (!isFlat) box(Point3(0f, cabHeight - 0.05f, nose + 1.45f), 2f, 0.5f, 1.5f, Color.White, glow = Finish.PAINT.mark, topShare = 0.86f)
    cargo(from = nose + CAB_LENGTH + 0.3f, height, detail)
    chassis(from = nose + 1.2f, TruckAxles)
    for (side in listOf(-1f, 1f)) box(Point3(side * 1.12f, 0.42f, -0.55f), 0.12f, 0.6f, 4.6f, Steel)
}

/** Follows a truck. */
internal fun MeshBuilder.trailer(height: Float, detail: Detail) {
    cargo(from = -TRUCK_LENGTH / 2 + 0.1f, height, detail)
    chassis(from = -TRUCK_LENGTH / 2 + 0.4f, TrailerAxles)
    for (side in listOf(-1f, 1f)) box(Point3(side * 0.8f, 0.2f, -3f), 0.14f, 0.9f, 0.14f, Steel)
}

private fun MeshBuilder.cab(nose: Float, height: Float, detail: Detail) {
    val hull = boxHull(
        HEAVY_WIDTH * 0.98f,
        front = Profile(0f to nose + 0.1f, 0.2f to nose, 0.42f to nose + 0.03f, 0.75f to nose + 0.24f, 1f to nose + 0.55f),
        rear = Profile(0f to nose + CAB_LENGTH, 1f to nose + CAB_LENGTH), low = 0.45f, high = height, corners = 11f, detail,
    )
    hullSkin(hull, Ways.thinnedFor(detail), Shares.thinnedFor(detail), crown = 0.03f, color = plain(1f))
    windscreen(hull, 0.46f..0.8f)
    patches(hull, hull.wayAlong(nose + 0.55f)..hull.wayAlong(nose + 1.6f), 0.48f..0.78f, Finish.GLASS, DarkGlass)
    faceOfHeavy(hull, lamps = 0.1f..0.18f, grille = 0.2f..0.38f)
    for (side in listOf(-1f, 1f)) box(Point3(side * 1.42f, 1.85f, nose + 0.3f), 0.16f, 0.6f, 0.2f, Steel, glow = Finish.GLASS.mark, topShare = 0.8f)
}

/** The box with its doors, up to the rear end. */
private fun MeshBuilder.cargo(from: Float, height: Float, detail: Detail) {
    val tail = TRUCK_LENGTH / 2
    val hull = boxHull(HEAVY_WIDTH, Profile(0f to from), Profile(0f to tail), low = CARGO_FLOOR, high = height, corners = 40f, detail)
    hullSkin(hull, BoxWays, BoxShares, crown = 0f, color = plain(1f))
    for (edge in listOf(CARGO_FLOOR, height - 0.04f)) box(Point3(0f, edge, (from + tail) / 2), HEAVY_WIDTH + 0.03f, 0.07f, tail - from + 0.03f, Bare, glow = Finish.CHROME.mark)
    val back = tail + 0.012f
    val doors = height - CARGO_FLOOR - 0.16f
    box(Point3(0f, CARGO_FLOOR + 0.08f, back), 0.02f, doors, 0.02f, Gap)
    for (x in listOf(-0.75f, -0.28f, 0.28f, 0.75f)) box(Point3(x, CARGO_FLOOR + 0.1f, back + 0.02f), 0.035f, doors, 0.03f, Bare, glow = Finish.CHROME.mark)
    rearOfHeavy(z = tail, height = 0.72f)
}

/** Where the wheels of a [rampTruck] are, under the high part of its ramp. */
internal fun rampTruckAxles(length: Float) = listOf(1.35f - length / 2, length / 2 - 4.5f, length / 2 - 3.3f)

/**
 * Its whole back is a ramp to drive up: from the ground at the rear end to [height] over the cab. [length] and [height] are up to the game,
 * as long as the cab fits below.
 */
internal fun MeshBuilder.rampTruck(length: Float, height: Float, detail: Detail) {
    val nose = -length / 2
    val tail = length / 2
    fun onRamp(x: Float, share: Float, lift: Float = 0f) = Point3(x, height * share + lift, tail - length * share)
    val cabEnd = 1f - (CAB_LENGTH + 0.1f) / length
    cab(nose + 0.1f, height * cabEnd - DECK_THICKNESS - ROOM_UNDER_DECK, detail)
    chassis(from = nose + 1.2f, rampTruckAxles(length), to = tail - 2.9f)
    ramp(::onRamp)
    rampFrame(cabEnd, ::onRamp)
    rampLamps(::onRamp)
}

private fun MeshBuilder.ramp(onRamp: (x: Float, share: Float, lift: Float) -> Point3) {
    val half = DECK_WIDTH / 2
    quad(onRamp(-half, 0f, 0f), onRamp(half, 0f, 0f), onRamp(half, 1f, 0f), onRamp(-half, 1f, 0f), Deck)
    quad(onRamp(half, 0.03f, -DECK_THICKNESS), onRamp(-half, 0.03f, -DECK_THICKNESS), onRamp(-half, 1f, -DECK_THICKNESS), onRamp(half, 1f, -DECK_THICKNESS), Gap)
    repeat(DECK_RIBS) { number ->
        val share = (number + 0.5f) / DECK_RIBS
        quad(onRamp(-half, share, 0.008f), onRamp(half, share, 0.008f), onRamp(half, share + 0.012f, 0.008f), onRamp(-half, share + 0.012f, 0.008f), DeckRib)
    }
    for (share in listOf(0.14f, 0.38f, 0.62f)) for (side in listOf(-1f, 1f)) {
        val outer = side * half * 0.72f
        val (left, right) = if (side < 0) outer to 0f else 0f to outer
        val (leftAt, rightAt) = if (side < 0) share to share + 0.1f else share + 0.1f to share
        quad(onRamp(left, leftAt, 0.016f), onRamp(right, rightAt, 0.016f), onRamp(right, rightAt + 0.07f, 0.016f), onRamp(left, leftAt + 0.07f, 0.016f), DeckArrow, Finish.HEADLIGHT.mark)
    }
}

/** What carries the ramp: a painted beam along each edge, and posts down to the frame. */
private fun MeshBuilder.rampFrame(cabEnd: Float, onRamp: (x: Float, share: Float, lift: Float) -> Point3) {
    for (side in listOf(-1f, 1f)) {
        val out = side * (DECK_WIDTH / 2 + 0.05f)
        val rim = listOf(onRamp(out, 0f, 0f), onRamp(out, 1f, -DECK_RIM), onRamp(out, 1f, DECK_RIM / 2), onRamp(out, 0f, DECK_RIM / 2))
        val inner = rim.map { Point3(it.x - side * 0.05f, it.y, it.z) }
        quadFacing(side, rim, Finish.PAINT)
        quadFacing(-side, inner, Finish.PAINT)
        quadFacing(side, listOf(rim[3], rim[2], inner[2], inner[3]), Finish.PAINT)
        val base = 0.78f
        val first = onRamp(out, 0.3f, 0f)
        tube(Point3(out, base, first.z), Point3(out, base, onRamp(out, cabEnd, 0f).z), 0.07f, 0.07f, Steel, sides = 6)
        val posts = listOf(0.32f, 0.44f, 0.56f, 0.68f, cabEnd)
        posts.forEach { share -> onRamp(out, share, -0.1f).let { tube(Point3(out, base, it.z), it, 0.05f, 0.05f, Steel, sides = 6) } }
        posts.zipWithNext { share, next -> tube(Point3(out, base, onRamp(out, share, 0f).z), onRamp(out, next, -0.1f), 0.035f, 0.035f, Steel, sides = 6) }
    }
}

/** [corners] of a flat surface along a side of the vehicle, seen from the right with [side] 1 and from the left with -1. */
private fun MeshBuilder.quadFacing(side: Float, corners: List<Point3>, finish: Finish) =
    (if (side > 0) corners else corners.reversed()).let { (a, b, c, d) -> quad(a, b, c, d, Color.White, finish.mark) }

private fun MeshBuilder.rampLamps(onRamp: (x: Float, share: Float, lift: Float) -> Point3) {
    for (side in listOf(-1f, 1f)) {
        val out = side * (DECK_WIDTH / 2 + 0.05f)
        onRamp(out, 0.09f, 0f).let {
            box(Point3(it.x, 0f, it.z), 0.08f, it.y, 0.08f, Steel)
            box(it, 0.12f, 0.3f, 0.08f, LampRed, glow = Finish.REAR_LIGHT.mark)
        }
        box(onRamp(out, 0.99f, 0.02f), 0.12f, 0.3f, 0.12f, Orange, glow = (if (side < 0) Finish.LEFT_INDICATOR else Finish.RIGHT_INDICATOR).mark)
    }
}

/** Large dark windows all around. */
internal fun coachShape(detail: Detail = Detail.FULL): MeshShape = meshShape { coach(COACH_LENGTH, COACH_HEIGHT, CoachAxles, detail) }

internal fun MeshBuilder.coach(length: Float, height: Float, axles: List<Float>, detail: Detail) {
    val nose = -length / 2
    val tail = length / 2
    val hull = boxHull(
        HEAVY_WIDTH,
        front = Profile(0f to nose + 0.12f, 0.12f to nose, 0.35f to nose + 0.04f, 0.8f to nose + 0.3f, 1f to nose + 0.6f),
        rear = Profile(0f to tail - 0.1f, 0.3f to tail, 0.8f to tail - 0.08f, 1f to tail - 0.3f), low = 0.4f, high = height, corners = 9f, detail,
    )
    val arch = HeavyWheel.radius * 1.12f
    hullSkin(hull, (Ways.thinnedFor(detail) + hull.waysOver(axles, arch)).distinct().sorted(), Shares.thinnedFor(detail), crown = 0.02f, color = plain(1f)) { hull.startOver(it, axles, HeavyWheel.radius, arch) }
    box(Point3(0f, 0.36f, 0f), 1.7f, 0.9f, length * 0.86f, Gap)
    windscreen(hull, 0.3f..0.88f)
    val pane = 1.42f
    patches(hull, hull.wayAlong(nose + 0.8f)..hull.wayAlong(tail - 0.5f), 0.46f..0.87f, Finish.GLASS, Gap, columns = 40, corners = 14f)
    repeat(((length - 1.4f) / pane).toInt()) { number ->
        val from = nose + 0.85f + number * pane
        patches(hull, hull.wayAlong(from)..hull.wayAlong(from + pane - 0.06f), 0.48f..0.85f, Finish.GLASS, DarkGlass, lift = 0.016f, corners = 14f)
    }
    patch(hull, acrossRear(hull.wayAcrossRear(0.84f)), 0.55f..0.86f, Finish.GLASS, DarkGlass, columns = 16)
    faceOfHeavy(hull, lamps = 0.1f..0.17f, grille = 0.04f..0.08f)
    // Luggage doors
    if (detail == Detail.FULL) for (number in 0..3) hull.wayAlong(-2.2f + number * 1.2f).let { patches(hull, it - 0.0008f..it + 0.0008f, 0.04f..0.24f, Finish.DULL, Gap, columns = 3, corners = 30f) }
    patches(hull, hull.wayAlong(nose + 0.7f)..hull.wayAlong(tail - 0.4f), 0.3f..0.32f, Finish.CHROME, Bare, columns = 30, rows = 3, corners = 30f)
    for (side in listOf(-1f, 1f)) box(Point3(side * 1.4f, height - 1.1f, nose + 0.1f), 0.16f, 0.5f, 0.2f, Steel, glow = Finish.GLASS.mark, topShare = 0.8f)
    rearOfHeavy(z = tail - 0.02f, height = 0.75f)
}

private fun MeshBuilder.windscreen(hull: Hull, shares: ClosedFloatingPointRange<Float>) =
    patch(hull, acrossFront(hull.wayAcross(0.93f)), shares, Finish.GLASS, DarkGlass, lift = 0.012f, columns = 40, rows = 9, corners = 12f)

private fun MeshBuilder.faceOfHeavy(hull: Hull, lamps: ClosedFloatingPointRange<Float>, grille: ClosedFloatingPointRange<Float>) {
    patch(hull, acrossFront(hull.wayAcross(0.66f)), grille, Finish.GLASS, Gap, columns = 16)
    patches(hull, hull.wayAcross(0.6f)..hull.wayAcross(0.95f), lamps, Finish.GLASS, Gap, corners = 5f)
    val middle = (lamps.start + lamps.endInclusive) / 2
    val half = (lamps.endInclusive - lamps.start) * 0.3f
    patches(hull, hull.wayAcross(0.64f)..hull.wayAcross(0.84f), middle - half..middle + half, Finish.HEADLIGHT, WarmWhite, lift = 0.018f, corners = 4f)
    // Around the corner, so somebody beside it sees it as well
    patches(hull, hull.wayAcross(0.86f)..hull.wayAcross(0.995f), lamps, Finish.LEFT_INDICATOR, Orange, lift = 0.02f)
}

private fun MeshBuilder.rearOfHeavy(z: Float, height: Float) {
    box(Point3(0f, height - 0.18f, z - 0.1f), HEAVY_WIDTH * 0.94f, 0.34f, 0.16f, Steel)
    for (side in listOf(-1f, 1f)) {
        box(Point3(side * 0.72f, height - 0.09f, z - 0.01f), 0.4f, 0.16f, 0.04f, LampRed, glow = Finish.REAR_LIGHT.mark)
        box(Point3(side * 1.06f, height - 0.09f, z - 0.01f), 0.24f, 0.16f, 0.04f, Orange, glow = (if (side < 0) Finish.LEFT_INDICATOR else Finish.RIGHT_INDICATOR).mark)
    }
}

private fun MeshBuilder.chassis(from: Float, axles: List<Float>, to: Float = TRUCK_LENGTH / 2 - 0.1f) {
    box(Point3(0f, 0.62f, (from + to) / 2), 1f, 0.5f, to - from, Steel)
    for (axle in axles) box(Point3(0f, 0.45f, axle), 1.6f, 0.12f, 0.12f, Steel)
}
