package org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles

import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Finish
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshBuilder
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.cage.Cage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.cage.CageSurface
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.cage.SOFT
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.cage.Skin
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.cage.Spot
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.cage.band
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.cage.block
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.cage.boxCorners
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.cage.cageSkin
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.cage.divided
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.cage.roundedBlock
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt

private const val MIRROR_BEHIND_SCREEN = 0.4f
private const val PLATE_WIDTH = 0.5f
private const val PLATE_HEIGHT = 0.11f

/** The bars of the grille stand in front of its floor. */
private const val BARS_LIFT = 0.03f

/** What is put onto the body. */
internal fun MeshBuilder.carParts(form: CarForm, surface: CageSurface, detail: Detail) {
    plates(form, surface)
    exhausts(form, surface, detail)
    for (side in Sides) mirror(form, side, detail)
    if (form.hasRails) for (side in Sides) rail(form, side)
    if (form.hasPlasticBumpers) sideStrip(form, surface)
    when (form.spoiler) {
        SpoilerForm.NONE -> Unit
        SpoilerForm.LIP -> lipSpoiler(form, detail)
        SpoilerForm.HOOP -> hoopWing(form, detail)
    }
    if (detail == Detail.SIMPLE) return
    if (form.cabin.isOpen) screenFrame(form)
    if (form.hasBrakeDucts) brakeDucts(form, surface, detail)
    if (form.hasBonnetScoop) bonnetScoop(surface, detail)
    if (form.hasSoftEnds) fuelLid(form, surface)
    calipers(form)
    handles(form, surface)
    posts(form, surface)
    grille(form, surface)
    diffuser(form, surface)
    onTheGlass(form, surface)
}

/** Without a number. */
private fun MeshBuilder.plates(form: CarForm, surface: CageSurface) {
    fun plate(y: Float, side: Float, spotAt: (x: Float, y: Float) -> Spot?) {
        val corners = listOf(-1f, 0f, 1f).flatMap { x -> listOf(-1f, 1f).mapNotNull { spotAt(x * PLATE_WIDTH / 2, y + it * PLATE_HEIGHT / 2) } }
        val z = corners.maxOfOrNull { it.place.z * side } ?: return
        block(Point3(0f, y, (z + 0.012f) * side), PLATE_WIDTH + 0.02f, PLATE_HEIGHT + 0.02f, 0.016f, CarSkins.Plastic, divisions = 0)
        block(Point3(0f, y, (z + 0.016f) * side), PLATE_WIDTH, PLATE_HEIGHT, 0.016f, CarSkins.NumberPlate, divisions = 0)
    }
    // Under a low mouth, so that air gets in
    val front = if (form.grille == GrilleForm.LOW_MOUTH) form.front.heights[1] - 0.01f else form.front.heights[2]
    plate(front, side = -1f) { x, y -> surface.fromFront(x, y)?.let { Spot(it.place - Point3(0f, 0f, BARS_LIFT), it.out) } }
    plate((form.rear.heights[2] + form.rear.heights[3]) / 2, side = 1f, surface::fromBehind)
}

private fun MeshBuilder.exhausts(form: CarForm, surface: CageSurface, detail: Detail) {
    val y = form.rear.heights[0] + (form.rear.heights[1] - form.rear.heights[0]) * 0.55f
    val x = form.width * 0.33f
    val spot = surface.fromBehind(x, y) ?: return
    val sides = detail.sides / 2
    for (side in Sides.take(form.exhausts)) {
        val end = spot.place.copy(x = side * x) + Point3(0f, 0f, 0.02f)
        tube(end + Point3(0f, 0f, -0.12f), end, form.exhaustRadius, form.exhaustRadius + 0.003f, CarSkins.Chrome.color, sides = sides, glow = CarSkins.Chrome.finish.mark)
        tube(end + Point3(0f, 0f, -0.02f), end + Point3(0f, 0f, 0.002f), form.exhaustRadius - 0.005f, form.exhaustRadius - 0.005f, CarSkins.Dark.color, sides = sides, glow = CarSkins.Dark.finish.mark)
    }
}

private fun MeshBuilder.mirror(form: CarForm, side: Float, detail: Detail) {
    val z = form.cabin.frontBase + MIRROR_BEHIND_SCREEN
    val x = form.width / 2 * form.plan.at(z)
    // Without a rear window one needs bigger ones
    val height = if (form.cabin.isClosedBehind) 0.26f else 0.12f
    val y = form.shoulder.at(z) + 0.045f + height / 2
    val middle = Point3(side * (x + 0.07f), y, z)
    val skin = if (form.hasPlasticBumpers) CarSkins.Plastic else CarSkins.Lacquer
    // Narrower in front, where the air comes from
    val corners = boxCorners(middle, 0.18f, height, 0.12f).mapIndexed { index, corner ->
        if (index % 4 < 2) corner else Point3(middle.x + (corner.x - middle.x) * 0.72f, middle.y + (corner.y - middle.y) * 0.62f, corner.z)
    }
    cageSkin(roundedBlock(corners, skin, rear = CarSkins.Mirror).divided(detail.divisions))
    mirrorFoot(from = Point3(side * form.width / 2 * form.plan.at(z) * form.cabin.baseShare, form.shoulder.at(z) + 0.02f, z), to = middle + Point3(-side * 0.03f, 0.015f - height / 2, 0f), if (form.hasSoftEnds) CarSkins.Lacquer else CarSkins.Trim, detail.divisions)
}

/** From the lower corner of the side window up to the mirror. */
private fun MeshBuilder.mirrorFoot(from: Point3, to: Point3, skin: Skin, divisions: Int) {
    val corners = boxCorners((from + to) * 0.5f, 0f, 0.05f, 0.08f).mapIndexed { index, corner ->
        val isLeft = index % 4 == 0 || index % 4 == 3
        val end = if (isLeft == (from.x < to.x)) from else to
        Point3(end.x, corner.y + end.y - (from.y + to.y) / 2, corner.z)
    }
    cageSkin(roundedBlock(corners, skin).divided(divisions))
}

private fun MeshBuilder.handles(form: CarForm, surface: CageSurface) {
    val ends = if (form.hasRearDoors) listOf(form.doorGaps.second, form.rearAxle - 0.12f) else listOf(form.doorGaps.second)
    for (end in ends) {
        val z = end - 0.17f
        val shoulder = form.shoulder.at(z)
        val y = form.sill + (shoulder - form.sill) * 0.83f
        val line = (-3..3).mapNotNull { surface.fromRight(z + it * 0.028f, y) }
        bothSides(line) { spots, _ -> band(spots, width = 0.036f, lift = 0.0015f, skin = CarSkins.Dark) }
        val middle = surface.fromRight(z, y) ?: continue
        for (side in Sides) block(middle.lifted(0.012f).let { it.copy(x = it.x * side) }, 0.022f, 0.024f, 0.17f, CarSkins.Lacquer)
    }
}

/** Against scratches, from one wheel to the other. */
private fun MeshBuilder.sideStrip(form: CarForm, surface: CageSurface) {
    val arch = form.wheel.radius + form.archGap + 0.05f
    val from = form.frontAxle + arch
    val to = form.rearAxle - arch
    val line = (0..STRIP_STEPS).mapNotNull { step ->
        val z = from + (to - from) * step / STRIP_STEPS
        surface.fromRight(z, form.sill + (form.shoulder.at(z) - form.sill) * STRIP_HEIGHT)
    }
    bothSides(line) { spots, _ -> band(spots, width = 0.085f, lift = 0.008f, skin = CarSkins.Plastic) }
}

private const val STRIP_STEPS = 16
private const val STRIP_HEIGHT = 0.4f

private fun MeshBuilder.grille(form: CarForm, surface: CageSurface) {
    val front = form.front.heights
    fun bars(from: Float, to: Float, count: Int, halfWidth: Float, skin: Skin = CarSkins.Trim) = repeat(count) { number ->
        val y = from + (to - from) * (number + 1) / (count + 1)
        val line = (-8..8).mapNotNull { surface.fromFront(it * halfWidth / 8, y, CarSkins.Dark) }
        band(line, width = 0.012f, lift = BARS_LIFT, skin = skin)
    }
    when (form.grille) {
        GrilleForm.WIDE_MOUTH -> bars(front[1], front[3], count = 6, halfWidth = form.width * 0.24f)
        GrilleForm.SLIM -> bars(front[3], front[4], count = 3, halfWidth = form.width * 0.23f)
        GrilleForm.LOW_MOUTH -> bars(front[1], front[2], count = 8, halfWidth = form.width * 0.185f, skin = CarSkins.Mirror)
        GrilleForm.TALL -> bars(front[2], front[4], count = 7, halfWidth = form.width * 0.23f)
    }
}

/** On one side only, over the turbocharger. */
private fun MeshBuilder.bonnetScoop(surface: CageSurface, detail: Detail) {
    val spot = surface.fromAbove(-0.3f, -1.42f) ?: return
    val behind = surface.fromAbove(-0.3f, -1.12f) ?: return
    val low = 0.02f
    fun corners(half: Float, front: Point3, rise: Float, rear: Point3) = listOf(
        Point3(rear.x - half * 0.6f, rear.y - low, rear.z), Point3(rear.x + half * 0.6f, rear.y - low, rear.z), Point3(front.x + half, front.y - low, front.z), Point3(front.x - half, front.y - low, front.z),
        Point3(rear.x - half * 0.6f, rear.y, rear.z), Point3(rear.x + half * 0.6f, rear.y, rear.z), Point3(front.x + half, front.y + rise, front.z), Point3(front.x - half, front.y + rise, front.z),
    )
    cageSkin(roundedBlock(corners(0.15f, spot.place, 0.055f, behind.place), CarSkins.Lacquer).divided(detail.divisions))
    cageSkin(roundedBlock(corners(0.115f, spot.place - Point3(0f, 0f, 0.012f), 0.034f, behind.place - Point3(0f, 0.02f, 0f)), CarSkins.Dark).divided(1))
}

/** The gap around its lid, on the right side above the rear wheel. */
private fun MeshBuilder.fuelLid(form: CarForm, surface: CageSurface) {
    val z = form.rearAxle + 0.3f
    val y = form.shoulder.at(z) - 0.14f
    val outline = (0..LID_STEPS).mapNotNull { step ->
        val angle = 2 * PI.toFloat() * step / LID_STEPS
        // Between a circle and a square
        fun reach(share: Float) = sign(share) * sqrt(abs(share))
        surface.fromRight(z + 0.075f * reach(cos(angle)), y + 0.075f * reach(sin(angle)))
    }
    band(outline, width = SEAM_WIDTH, lift = SEAM_LIFT, skin = CarSkins.Dark)
}

private const val LID_STEPS = 32

private fun MeshBuilder.brakeDucts(form: CarForm, surface: CageSurface, detail: Detail) {
    val spot = surface.fromRight(form.rearAxle - form.wheel.radius - 0.13f, form.sill + 0.24f) ?: return
    bothSides(listOf(spot)) { spots, _ ->
        fun disc(radius: Float, lift: Float, skin: Skin) =
            tube(spots.single().lifted(-0.02f), spots.single().lifted(lift), radius, radius, skin.color, sides = detail.sides / 2, glow = skin.finish.mark)
        disc(0.062f, 0.016f, CarSkins.Lacquer)
        disc(0.05f, 0.018f, CarSkins.Dark)
    }
}

/** Fins under the rear bumper. */
private fun MeshBuilder.diffuser(form: CarForm, surface: CageSurface) {
    val heights = form.rear.heights
    val y = (heights[0] + heights[1]) / 2
    for (x in listOf(0.1f, 0.3f)) {
        val spot = surface.fromBehind(x, y) ?: continue
        for (side in Sides) block(spot.place.copy(x = side * x) + Point3(0f, 0.01f, 0.01f), 0.012f, (heights[1] - heights[0]) * 0.8f, 0.09f, CarSkins.Plastic, divisions = 1)
    }
}

/** They sit on the brake discs and don't turn with them. */
private fun MeshBuilder.calipers(form: CarForm) {
    val wheel = form.wheel
    val out = wheel.radius * wheel.rimShare * 0.66f
    for ((axle, angle) in listOf(form.frontAxle to 0.35f, form.rearAxle to PI.toFloat() - 0.35f)) for (side in Sides) {
        val middle = Point3(side * (form.track() / 2 + wheel.width * 0.09f), wheel.radius + sin(angle) * out, axle + cos(angle) * out)
        block(middle, wheel.width * 0.24f, 0.17f, 0.085f, Skin(Finish.GLASS, wheel.caliper), divisions = 1)
    }
}

/** Black, between the windows of the doors. */
private fun MeshBuilder.posts(form: CarForm, surface: CageSurface) {
    val ends = listOf(form.doorGaps.second) + if (form.hasRearDoors) listOf(form.rearDoorEnd) else emptyList()
    for (end in ends) {
        val from = form.shoulder.at(end)
        val to = form.cabin.roof.at(end)
        val line = (0..POST_STEPS).mapNotNull { step ->
            val share = step.toFloat() / POST_STEPS
            surface.fromRight(end + POST_LEAN * share, from + (to - from) * share, CarSkins.Pane)
        }
        bothSides(line) { spots, _ -> band(spots, width = 0.075f, lift = 0.004f, skin = CarSkins.WindowFrame) }
    }
}

private const val POST_STEPS = 24

/** Wipers, the upper brake light and the aerial. */
private fun MeshBuilder.onTheGlass(form: CarForm, surface: CageSurface) {
    val cabin = form.cabin
    for (from in listOf(-0.5f, 0.06f)) {
        val line = (0..8).mapNotNull { step ->
            val x = from + step * 0.056f
            surface.fromAbove(x, cabin.frontBase + 0.1f + step * 0.006f)
        }
        band(line, width = 0.02f, lift = 0.012f, skin = CarSkins.Dark)
    }
    if (cabin.isClosedBehind || cabin.isOpen) return
    val onBoot = form.rear.heights[4] + 0.03f
    val brake = (-4..4).mapNotNull { if (form.hasRoundLamps) surface.fromBehind(it * 0.045f, onBoot) else surface.fromAbove(it * 0.035f, cabin.rearTop + 0.05f) }
    if (form.hasRoundLamps) {
        band(brake.asReversed(), width = 0.036f, lift = 0.003f, skin = CarSkins.Trim)
        rearWiper(form, surface)
    }
    band(brake.asReversed(), width = 0.018f, lift = 0.005f, skin = CarSkins.RearLampBright)
    surface.fromAbove(0f, cabin.rearTop - 0.14f)?.let { aerial(it) }
}

private fun MeshBuilder.rearWiper(form: CarForm, surface: CageSurface) {
    val line = (0..8).mapNotNull { step -> surface.fromAbove(0.02f + step * 0.05f, form.cabin.rearBase - 0.13f - step * 0.022f) }
    band(line, width = 0.02f, lift = 0.012f, skin = CarSkins.Dark)
}

/** The windscreen of an open car, seen from behind it is only glass. */
private fun MeshBuilder.screenFrame(form: CarForm) {
    val cabin = form.cabin
    val half = form.width / 2
    fun pipe(from: Point3, to: Point3) = tube(from, to, 0.024f, 0.024f, CarSkins.Trim.color, sides = 8, glow = CarSkins.Trim.finish.mark)
    fun onRoof(across: Float) = Point3(half * cabin.topShare * across, cabin.roof.at(cabin.frontTop) - cabin.roofDrop * abs(across * across * across) - 0.01f, cabin.frontTop + 0.03f * across * across)
    for (step in -FRAME_STEPS until FRAME_STEPS) pipe(onRoof(step.toFloat() / FRAME_STEPS), onRoof((step + 1f) / FRAME_STEPS))
    for (side in Sides) {
        val foot = Point3(side * half * cabin.baseShare * 0.92f, form.shoulder.at(cabin.frontBase) + 0.02f, cabin.frontBase + 0.07f)
        pipe(foot, onRoof(side) - Point3(0f, 0.01f, 0f))
    }
}

private const val FRAME_STEPS = 6

private fun MeshBuilder.aerial(spot: Spot) {
    val corners = boxCorners(spot.place + Point3(0f, 0.014f, 0f), 0.034f, 0.036f, 0.14f).mapIndexed { index, corner ->
        if (index < 4) corner else Point3(corner.x * 0.4f, corner.y, if (index < 6) corner.z - 0.01f else corner.z + 0.1f)
    }
    cageSkin(roundedBlock(corners, CarSkins.Lacquer).divided(1))
}

/** Black rubber on two feet, it rises towards the rear. */
private fun MeshBuilder.lipSpoiler(form: CarForm, detail: Detail) {
    val z = form.length / 2 - LIP_BEFORE_REAR
    val boot = form.deck.at(z)
    val width = form.width * form.plan.at(z) * 0.8f
    val wing = boxCorners(Point3(0f, boot + LIP_HEIGHT, z), width, 0.045f, 0.22f).mapIndexed { index, corner ->
        if (index % 4 < 2) corner + Point3(0f, 0.035f, 0f) else corner
    }
    cageSkin(roundedBlock(wing, CarSkins.Plastic).divided(detail.divisions))
    for (side in Sides) block(Point3(side * (width / 2 - 0.1f), boot + LIP_HEIGHT / 2 - 0.01f, z), 0.07f, LIP_HEIGHT + 0.03f, 0.15f, CarSkins.Plastic, divisions = 1)
}

private const val LIP_HEIGHT = 0.08f
private const val LIP_BEFORE_REAR = 0.17f

/** In the color of the car: it grows out of the fenders and runs over the boot in one curve. */
private fun MeshBuilder.hoopWing(form: CarForm, detail: Detail) {
    val end = form.length / 2
    val foot = form.shoulder.at(end - 0.45f) - 0.06f
    // Across, up, along, how deep and how thick it is there
    val right = listOf(
        HoopPart(0f, HOOP_HEIGHT, end - 0.03f, 0.24f, 0.034f),
        HoopPart(0.4f, HOOP_HEIGHT - 0.015f, end - 0.035f, 0.24f, 0.034f),
        HoopPart(0.61f, HOOP_HEIGHT - 0.05f, end - 0.06f, 0.25f, 0.04f),
        HoopPart(0.68f, HOOP_HEIGHT - 0.14f, end - 0.12f, 0.26f, 0.045f),
        HoopPart(0.7f, foot + 0.12f, end - 0.29f, 0.33f, 0.055f),
        HoopPart(0.715f, foot, end - 0.42f, 0.5f, 0.08f),
    )
    val parts = right.drop(1).asReversed().map { it.copy(across = -it.across) } + right
    val cage = Cage()
    val rings = parts.mapIndexed { index, part ->
        val before = parts[maxOf(index - 1, 0)]
        val after = parts[minOf(index + 1, parts.lastIndex)]
        val ahead = Point3(after.across - before.across, after.up - before.up, 0f).normalized()
        val out = Point3(-ahead.y, ahead.x, 0f)
        HoopOutline.map { (back, up) -> cage.point(Point3(part.across, part.up, part.along + back * part.depth) + out * (up * part.thickness)) }
    }
    for ((one, next) in rings.zipWithNext()) for (edge in HoopOutline.indices) {
        val other = (edge + 1) % HoopOutline.size
        cage.face(one[edge], next[edge], next[other], one[other], CarSkins.Lacquer)
    }
    cageSkin(cage.divided(detail.divisions))
}

private data class HoopPart(val across: Float, val up: Float, val along: Float, val depth: Float, val thickness: Float)

/** Shares of its depth and thickness, thickest in front. */
private val HoopOutline = listOf(-0.5f to -0.35f, -0.5f to 0.35f, -0.2f to 0.6f, 0.5f to 0.4f, 0.5f to 0.1f, -0.2f to -0.6f)

/** Above the road. */
private const val HOOP_HEIGHT = 1.25f

private fun MeshBuilder.rail(form: CarForm, side: Float) {
    val x = side * form.width / 2 * (form.cabin.topShare - 0.01f)
    val from = form.cabin.frontTop + 0.15f
    val to = form.cabin.rearTop - 0.1f
    fun at(step: Int) = (from + (to - from) * step / RAIL_STEPS).let { Point3(x, form.cabin.roof.at(it) - form.cabin.roofDrop + 0.05f, it) }
    repeat(RAIL_STEPS) { step -> tube(at(step), at(step + 1), 0.016f, 0.016f, CarSkins.Chrome.color, sides = 8, glow = CarSkins.Chrome.finish.mark) }
}

private const val RAIL_STEPS = 6
