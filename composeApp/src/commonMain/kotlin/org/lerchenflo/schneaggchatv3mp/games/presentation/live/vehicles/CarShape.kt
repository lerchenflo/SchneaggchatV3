package org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Finish
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshBuilder
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.meshShape
import kotlin.math.abs

private val Plastic = Color(0xFF15171A)
private val Gap = Color(0xFF08090A)
private val DarkGlass = Color(0xFF0A0E13)
private val InsideLight = Color(0xFF262B31)
private val Chrome = Color(0xFFDDE1E6)
private val Plate = Color(0xFFBFC3C7)
private val WarmWhite = Color(0xFFFFF6E3)
private val LampRed = Color(0xFFD80F16)
private val LampDark = Color(0xFF5A070B)
private val Orange = Color(0xFFFF8A00)

/** How much wider than the wheel its arch is. */
private const val ARCH = 1.14f
private const val DOOR_GAP = 0.007f

/** How high on the body the arches of the wheels are. */
private const val WHEEL_SHARE = 0.35f

private val BodyShares = listOf(0f, 0.05f, 0.14f, 0.28f, 0.42f, 0.56f, 0.68f, 0.745f, 0.785f, 0.86f, 0.93f, 0.97f, 1f)
/** Close enough together that the skin doesn't come through the panes, which are curved. */
private val CabinShares = listOf(0f, 0.08f, 0.16f, 0.24f, 0.32f, 0.4f, 0.48f, 0.56f, 0.64f, 0.72f, 0.8f, 0.87f, 0.93f, 0.97f, 1f)
private const val PANE_ROWS = 15
private const val PANE_LIFT = 0.012f

/** Widest in the middle, with an edge along the doors above that and a round shoulder. */
private val BodyWidth = Profile(0f to 0.93f, 0.14f to 0.975f, 0.5f to 1f, 0.74f to 0.997f, 0.79f to 0.978f, 0.93f to 0.962f, 1f to 0.925f)

/** Everything of a car but its wheels. White paint gets the color from the lacquer. */
internal fun carShape(form: CarForm, detail: Detail = Detail.FULL): MeshShape = meshShape { car(form, detail) }

internal fun MeshBuilder.car(form: CarForm, detail: Detail) {
    val body = form.bodyHull(detail)
    val cabin = form.cabinHull(detail)
    lowerPart(form, body)
    upperPart(form, cabin)
    front(form, body)
    rear(form, body)
    extras(form, body, cabin)
    if (detail == Detail.FULL) doors(form, body)
}

/** From the middle of one wheel to the other: they stay inside of the body, which is narrower towards its ends. */
internal fun CarForm.track(): Float {
    val hull = bodyHull(Detail.SIMPLE)
    val halfWidth = listOf(frontAxle, rearAxle).minOf { abs(hull.at(hull.wayAlong(it), WHEEL_SHARE).x) }
    return 2 * halfWidth - wheel.width - 0.05f
}

private fun CarForm.bodyHull(detail: Detail) = Hull(
    frontCorners = frontCorners,
    rearCorners = rearCorners,
    halfWidth = { width / 2 * BodyWidth.at(it) },
    front = { -length / 2 + nose.at(it) },
    rear = { length / 2 - tail.at(it) },
    lower = { sill },
    upper = shoulder::at,
    detail = detail,
)

private fun CarForm.cabinHull(detail: Detail): Hull {
    val roundEdge = Profile(0f to cabin.baseShare, 0.45f to cabin.baseShare * 0.55f + cabin.topShare * 0.45f + 0.012f, 0.86f to cabin.topShare + 0.035f, 0.95f to cabin.topShare + 0.005f, 1f to cabin.topShare - 0.045f)
    val windscreen = Profile(0f to cabin.frontBase, 0.5f to cabin.frontBase * 0.53f + cabin.frontTop * 0.47f, 1f to cabin.frontTop)
    val rearWindow = Profile(0f to cabin.rearBase, 0.5f to cabin.rearBase * 0.55f + cabin.rearTop * 0.45f, 1f to cabin.rearTop)
    return Hull(
        frontCorners = 5f,
        rearCorners = 5f,
        halfWidth = { width / 2 * roundEdge.at(it) },
        front = windscreen::at,
        rear = rearWindow::at,
        lower = { shoulder.at(it) - 0.02f },
        upper = cabin.roof::at,
        detail = detail,
    )
}

/** Light hardly gets to the lower parts. */
private fun shadedPaint(sill: Float): (Point3) -> Color = { point ->
    val light = 0.62f + 0.38f * ((point.y - sill) / 0.4f).coerceIn(0f, 1f)
    Color(light, light, light)
}

private fun MeshBuilder.lowerPart(form: CarForm, hull: Hull) {
    val arch = form.wheel.radius * ARCH
    val axles = listOf(form.frontAxle, form.rearAxle)
    val ways = (List(29) { it / 28f }.thinnedFor(hull.detail) + List(5) { hull.wayAcross(0.5f + it * 0.12f) } + List(5) { hull.wayAcrossRear(0.98f - it * 0.12f) } + hull.waysOver(axles, arch)).distinct().sorted()
    hullSkin(hull, ways, BodyShares.thinnedFor(hull.detail), crown = 0.045f, color = shadedPaint(form.sill)) { hull.startOver(it, axles, form.wheel.radius, arch) }
    // The dark inside behind the wheels
    val inside = form.track() - form.wheel.width - 0.02f
    box(Point3(0f, form.sill - 0.02f, (form.frontAxle + form.rearAxle) / 2), inside, form.shoulder.at(form.frontAxle) - form.sill - 0.1f, form.rearAxle - form.frontAxle + arch * 2.1f, Gap, topShare = 0.9f)
    box(Point3(0f, form.sill + 0.01f, 0f), form.width * 0.7f, 0.02f, form.length * 0.86f, Gap)
}

private fun MeshBuilder.upperPart(form: CarForm, hull: Hull) {
    val ways = (List(33) { it / 32f }.thinnedFor(hull.detail) + List(4) { hull.wayAcross(0.7f + it * 0.09f) } + List(4) { hull.wayAcrossRear(0.97f - it * 0.09f) }).distinct().sorted()
    hullSkin(hull, ways, CabinShares.thinnedFor(hull.detail), crown = 0.035f, color = { Color.White })
    val pane = 0.05f..0.875f
    patch(hull, acrossFront(hull.wayAcross(0.9f)), 0.03f..0.9f, Finish.GLASS, DarkGlass, lift = PANE_LIFT, columns = 34, rows = PANE_ROWS, corners = 12f)
    patch(hull, acrossRear(hull.wayAcrossRear(0.86f)), 0.12f..0.87f, Finish.GLASS, DarkGlass, lift = PANE_LIFT, columns = 30, rows = PANE_ROWS, corners = 9f)
    if (hull.detail == Detail.FULL) seats(hull)
    val windows = form.cabin.windows
    // The posts between the windows are dark, so all of them look like one
    patches(hull, hull.wayAlong(windows.first().start)..hull.wayAlong(windows.last().endInclusive), pane, Finish.GLASS, Gap, columns = 40, rows = 9, corners = 9f)
    windows.forEach { patches(hull, hull.wayAlong(it.start + 0.03f)..hull.wayAlong(it.endInclusive - 0.03f), 0.09f..0.84f, Finish.GLASS, DarkGlass, lift = 0.013f, columns = 18, rows = 9, corners = 10f) }
}

/** What can be guessed of the inside: the backs of the seats behind the panes. */
private fun MeshBuilder.seats(hull: Hull) {
    patches(hull, hull.wayAcrossRear(0.62f)..hull.wayAcrossRear(0.2f), 0.13f..0.42f, Finish.GLASS, InsideLight, lift = PANE_LIFT + 0.004f, corners = 3.5f)
    patches(hull, hull.wayAcrossRear(0.5f)..hull.wayAcrossRear(0.32f), 0.4f..0.58f, Finish.GLASS, InsideLight, lift = PANE_LIFT + 0.004f, corners = 3f)
    patches(hull, hull.wayAcross(0.28f)..hull.wayAcross(0.58f), 0.24f..0.6f, Finish.GLASS, InsideLight, lift = PANE_LIFT + 0.004f, corners = 3f)
}

private fun MeshBuilder.front(form: CarForm, hull: Hull) {
    val lamp = form.headlights
    val lampWays = hull.wayAcross(lamp.across)..hull.wayAlong(-form.length / 2 + lamp.along)
    val height = lamp.shares.endInclusive - lamp.shares.start
    patches(hull, lampWays, lamp.shares, Finish.GLASS, Gap, columns = 20, corners = 5f)
    fun inLamp(from: Float, to: Float) = lampWays.start + (lampWays.endInclusive - lampWays.start) * from..lampWays.start + (lampWays.endInclusive - lampWays.start) * to
    // A bright line above two lenses
    patches(hull, inLamp(0.06f, 0.9f), lamp.shares.endInclusive - height * 0.34f..lamp.shares.endInclusive - height * 0.12f, Finish.HEADLIGHT, WarmWhite, lift = 0.014f, columns = 18, corners = 9f)
    for (lens in listOf(0.16f..0.36f, 0.42f..0.62f)) {
        patches(hull, inLamp(lens.start, lens.endInclusive), lamp.shares.start + height * 0.12f..lamp.shares.start + height * 0.56f, Finish.HEADLIGHT, WarmWhite, lift = 0.014f, corners = 2.4f)
    }
    val between = hull.wayAcross(lamp.across - 0.08f)
    patch(hull, acrossFront(between), lamp.shares.start - 0.1f..lamp.shares.endInclusive - 0.06f, Finish.GLASS, Gap, columns = 16, corners = 6f)
    repeat(3) { slat ->
        val share = lamp.shares.start - 0.06f + slat * (height + 0.02f) / 3
        patch(hull, acrossFront(between * 0.94f), share..share + 0.014f, Finish.CHROME, Chrome, lift = 0.012f, columns = 14, rows = 3)
    }
    patch(hull, acrossFront(hull.wayAcross(0.62f)), 0.1f..0.32f, Finish.DULL, Gap, columns = 16, corners = 6f)
    patches(hull, hull.wayAcross(0.72f)..hull.wayAcross(0.93f), 0.12f..0.36f, Finish.DULL, Gap, corners = 4f)
    patches(hull, hull.wayAlong(-form.length / 2 + lamp.along * 0.75f)..lampWays.endInclusive, lamp.shares.start + height * 0.1f..lamp.shares.start + height * 0.45f, Finish.LEFT_INDICATOR, Orange, lift = 0.014f)
    patch(hull, acrossFront(hull.wayAcross(0.28f)), 0.34f..0.45f, Finish.DULL, Plate, lift = 0.022f, corners = 14f)
}

private fun MeshBuilder.rear(form: CarForm, hull: Hull) {
    val lamp = form.rearLights
    val inner = hull.wayAcrossRear(lamp.across)
    val outer = hull.wayAlong(form.length / 2 - lamp.along)
    val height = lamp.shares.endInclusive - lamp.shares.start
    patches(hull, outer..inner, lamp.shares, Finish.REAR_LIGHT, LampDark, columns = 14, corners = 6f)
    patches(hull, outer + (inner - outer) * 0.05f..inner - (inner - outer) * 0.06f, lamp.shares.start + height * 0.52f..lamp.shares.endInclusive - height * 0.14f, Finish.REAR_LIGHT, LampRed, lift = 0.014f, columns = 14)
    patches(hull, outer + (inner - outer) * 0.3f..inner - (inner - outer) * 0.12f, lamp.shares.start + height * 0.12f..lamp.shares.start + height * 0.4f, Finish.REAR_LIGHT, LampRed, lift = 0.014f)
    if (form.hasLightBar) patch(hull, acrossRear(inner), lamp.shares.start + height * 0.52f..lamp.shares.endInclusive - height * 0.14f, Finish.REAR_LIGHT, LampRed, lift = 0.012f, columns = 16)
    patches(hull, outer..outer + (inner - outer) * 0.3f, lamp.shares.start + height * 0.1f..lamp.shares.start + height * 0.42f, Finish.LEFT_INDICATOR, Orange, lift = 0.016f)
    // Boot lid, number plate without a number, dark apron
    patch(hull, acrossRear(hull.wayAcrossRear(0.8f)), lamp.shares.start - 0.13f..lamp.shares.start - 0.118f, Finish.DULL, Gap, columns = 14, rows = 3)
    patch(hull, acrossRear(hull.wayAcrossRear(0.36f)), lamp.shares.start - 0.1f..lamp.shares.endInclusive - 0.06f, Finish.DULL, Gap, corners = 8f)
    patch(hull, acrossRear(hull.wayAcrossRear(0.3f)), lamp.shares.start - 0.07f..lamp.shares.start + 0.05f, Finish.DULL, Plate, lift = 0.012f, corners = 14f)
    patch(hull, acrossRear(hull.wayAcrossRear(0.84f)), 0f..0.17f, Finish.DULL, Plastic, lift = 0.01f, columns = 16)
    val pipes = if (form.exhausts == 1) listOf(-0.62f) else listOf(-0.64f, 0.64f)
    val pipeEnd = hull.at(hull.wayAcrossRear(0.62f), 0.1f).z + 0.03f
    for (x in pipes) tube(Point3(x * form.width / 2, form.sill + 0.06f, pipeEnd - 0.3f), Point3(x * form.width / 2, form.sill + 0.06f, pipeEnd), 0.042f, 0.046f, Chrome, sides = 12, glow = Finish.CHROME.mark)
}

private fun MeshBuilder.doors(form: CarForm, hull: Hull) {
    form.doorGaps.forEach { z ->
        val way = hull.wayAlong(z)
        patches(hull, way - DOOR_GAP / form.length..way + DOOR_GAP / form.length, 0.12f..0.97f, Finish.DULL, Gap, columns = 3, rows = 12, corners = 30f)
    }
    form.doorGaps.drop(1).forEach { z ->
        patches(hull, hull.wayAlong(z - 0.27f)..hull.wayAlong(z - 0.08f), 0.8f..0.845f, Finish.PAINT, Color.White, lift = 0.03f, corners = 4f)
        patches(hull, hull.wayAlong(z - 0.29f)..hull.wayAlong(z - 0.06f), 0.785f..0.86f, Finish.DULL, Gap, corners = 4f)
    }
    val skirt = if (form.hasCladding) 0.2f else 0.07f
    val arch = form.wheel.radius * ARCH
    patches(hull, hull.wayAlong(form.frontAxle + arch)..hull.wayAlong(form.rearAxle - arch), 0f..skirt, Finish.DULL, Plastic, lift = 0.012f, corners = 20f)
}

private fun MeshBuilder.extras(form: CarForm, body: Hull, cabin: Hull) {
    val mirrorZ = form.cabin.frontBase + 0.5f
    val mirrorY = form.shoulder.at(mirrorZ) + 0.09f
    for (side in listOf(-1f, 1f)) {
        val x = side * (form.width / 2 + 0.09f)
        ellipsoid(Point3(x, mirrorY, mirrorZ), Point3(0.12f, 0.07f, 0.065f), Color.White, glow = Finish.PAINT.mark)
        box(Point3(x, mirrorY - 0.055f, mirrorZ + 0.05f), 0.17f, 0.11f, 0.05f, Gap, glow = Finish.GLASS.mark)
        tube(Point3(side * form.width / 2 * 0.9f, mirrorY - 0.07f, mirrorZ), Point3(x, mirrorY - 0.05f, mirrorZ), 0.022f, 0.022f, Gap, sides = 6)
        if (form.hasRails) rail(form, side)
    }
    if (form.hasSpoiler) spoiler(form, body)
    patch(cabin, acrossRear(cabin.wayAcrossRear(0.2f)), 0.9f..0.925f, Finish.REAR_LIGHT, LampRed, lift = 0.01f, rows = 3)
    // Between bonnet and windscreen
    patch(body, acrossFront(body.wayAcross(0.86f)), 0.985f..0.995f, Finish.DULL, Gap, columns = 16, rows = 3)
}

private fun MeshBuilder.rail(form: CarForm, side: Float) {
    val x = side * form.width / 2 * (form.cabin.topShare - 0.02f)
    val from = form.cabin.frontTop + 0.15f
    val to = form.cabin.rearTop - 0.1f
    val steps = 6
    repeat(steps) { step ->
        val near = from + (to - from) * step / steps
        val far = from + (to - from) * (step + 1) / steps
        tube(Point3(x, form.cabin.roof.at(near) + 0.055f, near), Point3(x, form.cabin.roof.at(far) + 0.055f, far), 0.018f, 0.018f, Chrome, sides = 8, glow = Finish.CHROME.mark)
    }
}

/** A short lip that the air tears off at. */
private fun MeshBuilder.spoiler(form: CarForm, hull: Hull) = patch(hull, acrossRear(hull.wayAcrossRear(0.9f)), 0.965f..1.02f, Finish.PAINT, Color.White, lift = 0.05f, columns = 24, corners = 6f)
