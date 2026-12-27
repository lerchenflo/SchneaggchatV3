package org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles

import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.cage.Cage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.cage.SHARP
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.cage.SOFT
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.cage.Skin
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

// The cage has 15 cross sections (stations) along the car: 0 is the front corner, 1 to 5 stand over the front wheel, 6 to 8 at
// the front door, 9 to 13 over the rear wheel, 14 is the rear corner.
private const val LAST_STATION = 14
private const val FRONT_ARCH = 1
private const val REAR_ARCH = 9
private const val ARCH_STATIONS = 4
private const val DOOR_FRONT = 6
private const val DOOR_REAR = 8

/** Where the sections over a wheel are, as shares of the arch. */
private val ArchPlaces = listOf(-1f, -ARCH_TO_DOOR, 0f, ARCH_TO_DOOR, 1f)

// Lines along the flank: sill, skirt, hollow, upper end of the arches, crease, shoulder
private const val SILL = 0
private const val SKIRT = 1
private const val HOLLOW = 2
private const val ARCH_LINE = 3
private const val CREASE = 4
private const val SHOULDER = 5
private val FlankHeights = listOf(0f, 0.15f, 0.36f, 0.6f, 0.8f, 1f)
private val FlankWidths = listOf(0.945f, 0.985f, 0.938f, 0.966f, 1f, 0.948f)

/** Nearly flat doors. */
private val StraightWidths = listOf(0.955f, 0.985f, 0.98f, 0.988f, 1f, 0.965f)

// Lines over the car, from the shoulder to the middle: shoulder, lower edge of the windows, their upper edge, edge of the
// windscreen, two over the roof, the middle
private const val BELT = 1
private const val WINDOW_TOP = 2
private const val SCREEN_EDGE = 3
private const val MIDDLE = 6
private val DeckWidths = listOf(1f, 0.87f, 0.72f, 0.58f, 0.4f, 0.2f, 0f)

/** Between the height of the shoulder and that of the middle. */
private val DeckRise = listOf(0f, 0.55f, 0.9f, 1f, 1f, 1f, 1f)
private val FlatDeckRise = listOf(0f, 0.85f, 1f, 1f, 1f, 1f, 1f)

/** What the creases of the bonnet add to that, they lead from the lamps to the windscreen. */
private val BonnetFolds = listOf(0f, 0f, 0f, 0.008f, -0.004f, 0f, 0f)

/** The lines of the front and the rear up from the road, and the columns from the middle to the corner. */
private val EndColumns = DeckWidths.asReversed().map { it.coerceAtMost(1f) }

/** Under doors that stand upright, their lower edge is as wide as the roof. */
private val DoorColumns = listOf(0f, 0.28f, 0.56f, 0.78f, 0.92f, 0.98f, 1f)

/** With wide lamps that lie back, their outer end leans inwards. */
private val WideLampColumns = listOf(0f, 0.18f, 0.35f, 0.52f, 0.74f, 0.965f, 1f)
private val WideLampTops = listOf(0f, 0.18f, 0.37f, 0.53f, 0.73f, 0.92f, 1f)
private const val INTAKE = 1
private const val BUMPER = 2
private const val LAMPS = 3
private const val EDGE = 5
private const val CORNER = 6
private const val CORNER_CURVE = 2.4f

/** The column up to which the lower air intake reaches. It gets narrower towards its upper edge. */
private const val MOUTH = 3
private val MouthWidths = listOf(1f, 1.12f, 1.02f, 0.84f, 1f, 1f)

/** The lamps end this far in front of the arch, whatever form a car has. */
private const val LAMP_TO_ARCH = 0.1f
private const val LIP = 0.022f
private const val ARCH_DEPTH = 0.26f
private const val FLARE = 0.012f
private const val HARD = SOFT + 2

/** Around the cabin of an open car. */
private const val CAP = 0.05f
private const val CAP_DEPTH = 0.14f

/** Areas of the cage that get a frame and sink in, see [CarBody]. They become something else then. */
internal object CarAreas {
    private fun area() = Skin(CarSkins.Lacquer.finish, CarSkins.Lacquer.color)
    val Windscreen = area()
    val RearWindow = area()
    val SideWindow = area()
    val SideVent = area()
    val Headlight = area()
    val RearLamp = area()
    val LampPanel = area()
    val Grille = area()
    val Intake = area()
    val SideIntake = area()
    val PlateBay = area()
    val Diffuser = area()
}

/** The right half of a car's body as a coarse cage. */
internal class CarCage(private val form: CarForm) {
    val cage = Cage()
    private val half = form.width / 2
    private val arch = form.wheel.radius + form.archGap
    private val cabin = form.cabin
    private val stations = cabin.stations
    private val flankWidths = if (form.hasHardEdges) StraightWidths else FlankWidths
    private val deckRise = if (form.hasHardEdges) FlatDeckRise else DeckRise

    /** How much the windows and the roof are bent around the driver, as a share. */
    private val bend = if (form.hasHardEdges) 0.45f else 1f

    /** Along the car, for everything above the arches. */
    private val along = FloatArray(LAST_STATION + 1) { station ->
        when (station) {
            0 -> cornerOf(form.front, FRONT_END, EDGE).z
            in FRONT_ARCH..FRONT_ARCH + ARCH_STATIONS -> form.frontAxle + ArchPlaces[station - FRONT_ARCH] * arch
            DOOR_FRONT -> form.doorGaps.first
            DOOR_REAR -> form.doorGaps.second
            in REAR_ARCH..REAR_ARCH + ARCH_STATIONS -> form.rearAxle + ArchPlaces[station - REAR_ARCH] * arch
            LAST_STATION -> cornerOf(form.rear, REAR_END, EDGE).z
            else -> (form.doorGaps.first + form.doorGaps.second) / 2
        }
    }
    private val front = List(CORNER + 1) { column -> List(EDGE + 1) { line -> cage.point(endPoint(form.front, FRONT_END, column, line)) } }
    private val rear = List(CORNER + 1) { column -> List(EDGE + 1) { line -> cage.point(endPoint(form.rear, REAR_END, column, line)) } }
    private val flank = List(LAST_STATION + 1) { station ->
        List(SHOULDER + 1) { line ->
            when (station) {
                0 -> front[CORNER][line]
                LAST_STATION -> rear[CORNER][line]
                else -> cage.point(flankPoint(station, line))
            }
        }
    }
    private val top = List(LAST_STATION + 1) { station ->
        List(MIDDLE + 1) { line ->
            when {
                line == 0 -> flank[station][SHOULDER]
                station == 0 -> front[CORNER - line][EDGE]
                station == LAST_STATION -> rear[CORNER - line][EDGE]
                else -> cage.point(topPoint(station, line))
            }
        }
    }

    init {
        coverFlank()
        coverTop()
        if (cabin.isOpen) capOpening()
        coverFront()
        coverRear()
        for (first in listOf(FRONT_ARCH, REAR_ARCH)) lineArch(first)
        lineUnderside()
        creases()
        seams()
    }

    // ── Where the points are ──

    /** The corner may only lie so far back that the lamps still look ahead and stay clear of the wheel. */
    private fun cornerBack(end: EndForm, side: Float, line: Int): Float {
        val tip = side * form.length / 2
        val axle = if (side == FRONT_END) form.frontAxle else form.rearAxle
        val room = abs(tip - axle) - arch - LAMP_TO_ARCH - end.backs[line]
        return end.cornerBack.coerceAtMost(room)
    }

    private fun cornerOf(end: EndForm, side: Float, line: Int): Point3 = endPoint(end, side, CORNER, line)

    private fun endPoint(end: EndForm, side: Float, column: Int, line: Int): Point3 {
        val isUnderDoors = side == REAR_END && line == EDGE && form.hasUprightRear
        val columns = when {
            isUnderDoors -> DoorColumns
            side == FRONT_END && form.hasRoundLamps -> if (line > LAMPS) WideLampTops else WideLampColumns
            else -> EndColumns
        }
        val across = columns[column] * if (side == FRONT_END && column == MOUTH && form.grille == GrilleForm.WIDE_MOUTH) MouthWidths[line] else 1f
        val rise = if (line >= LAMPS) end.rise * across * across else 0f
        val back = end.backs[line] + cornerBack(end, side, line) * across.pow(CORNER_CURVE)
        return Point3(across * half * end.cornerShare * flankWidths[line], end.heights[line] + rise, side * (form.length / 2 - back))
    }

    private fun flankPoint(station: Int, line: Int): Point3 {
        val axle = axleAt(station)
        val z = along[station]
        val shoulder = form.shoulder.at(z)
        val width = half * form.plan.at(z) * flankWidths[line] + if (axle != null && line in SKIRT..CREASE) FLARE else 0f
        if (axle != null && line <= ARCH_LINE) return archPoint(axle, station, line, width)
        val height = if (line == CREASE) creaseHeight(shoulder) else form.sill + (shoulder - form.sill) * FlankHeights[line]
        return Point3(width, height, z)
    }

    private fun axleAt(station: Int): Float? = when (station) {
        in FRONT_ARCH..FRONT_ARCH + ARCH_STATIONS -> form.frontAxle
        in REAR_ARCH..REAR_ARCH + ARCH_STATIONS -> form.rearAxle
        else -> null
    }

    private fun placeInArch(station: Int): Int = if (station < REAR_ARCH) station - FRONT_ARCH else station - REAR_ARCH

    /** It runs calmly over the wheels. */
    private fun creaseHeight(shoulder: Float) = maxOf(shoulder - CREASE_UNDER_SHOULDER, form.wheel.radius + arch + CREASE_OVER_ARCH).coerceAtMost(shoulder - CREASE_OVER_ARCH)

    /** Around the wheel: 0 is in front of it, half a turn behind it. Its ends go straight down to the sill. */
    private fun archAngle(place: Int, line: Int): Float {
        val degrees = when (place) {
            0 -> ArchEndDegrees[line]
            ARCH_STATIONS -> 180f - ArchEndDegrees[line]
            else -> ArchTopDegrees[place - 1]
        }
        return degrees * RADIANS
    }

    private fun archPoint(axle: Float, station: Int, line: Int, width: Float): Point3 {
        val place = placeInArch(station)
        val isEnd = place == 0 || place == ARCH_STATIONS
        if (isEnd && line <= SKIRT) return Point3(width, form.sill + (form.shoulder.at(axle) - form.sill) * FlankHeights[line], axle + if (place == 0) -arch else arch)
        val angle = archAngle(place, line)
        return Point3(width, form.wheel.radius + arch * sin(angle), axle - arch * cos(angle))
    }

    private fun topPoint(station: Int, line: Int): Point3 = when {
        cabin.screenTop != null && station in stations.frontBase until stations.frontTop && line != BELT -> lowScreenPoint(cabin.screenTop, station, line)
        station < stations.frontBase || station > stations.rearBase -> deckPoint(station, line)
        line == BELT -> beltPoint(station)
        station <= stations.frontTop -> between(basePoint(FRONT_END, line), roofPoint(stations.frontTop, line), share(station, stations.frontBase, stations.frontTop), SCREEN_BULGE)
        station < stations.rearTop -> roofPoint(station, line)
        else -> between(roofPoint(stations.rearTop, line), basePoint(REAR_END, line), share(station, stations.rearTop, stations.rearBase), SCREEN_BULGE)
    }

    /** The windscreen under a high roof, narrower than the car. It ends one station before the roof begins. */
    private fun lowScreenPoint(end: Pair<Float, Float>, station: Int, line: Int): Point3 {
        val across = LowScreenWidths[line]
        val low = basePoint(FRONT_END, line).copy(x = half * cabin.baseShare * across)
        val high = Point3(half * cabin.topShare * across, end.second, end.first + bow(FRONT_END, ROOF_BOW) * across * across)
        return between(low, high, share(station, stations.frontBase, stations.frontTop - 1), SCREEN_BULGE)
    }

    private fun share(station: Int, from: Int, to: Int): Float = (station - from).toFloat() / (to - from)

    private fun between(one: Point3, other: Point3, share: Float, bulge: Float): Point3 =
        (one + (other - one) * share).let { it.copy(y = it.y + bulge * 4 * share * (1 - share)) }

    /** Bonnet or boot. */
    private fun deckPoint(station: Int, line: Int): Point3 {
        val z = if (station < stations.frontBase) along[station] else {
            val edge = rear[0][EDGE].let { cage.points[it].z }
            cabin.rearBase + (edge - cabin.rearBase) * share(station, stations.rearBase, LAST_STATION)
        }
        val side = form.shoulder.at(z)
        val x = half * form.plan.at(z) * flankWidths[SHOULDER] * DeckWidths[line]
        return Point3(x, side + (form.deck.at(z) - side) * deckRise[line] + if (station < stations.frontBase) BonnetFolds[line] else 0f, z)
    }

    private fun beltPoint(station: Int): Point3 {
        val z = when (station) {
            stations.frontBase -> cabin.frontBase + bow(FRONT_END, BASE_BOW)
            stations.rearBase -> cabin.rearBase - bow(REAR_END, BASE_BOW)
            else -> along[station]
        }
        return Point3(half * form.plan.at(z) * cabin.baseShare, beltHeight(z), z)
    }

    /** The lower edge of the side windows is a straight line. */
    private fun beltHeight(z: Float): Float {
        val from = cabin.frontBase + bow(FRONT_END, BASE_BOW)
        val to = cabin.rearBase - bow(REAR_END, BASE_BOW)
        val line = form.shoulder.at(from) + (form.shoulder.at(to) - form.shoulder.at(from)) * ((z - from) / (to - from)).coerceIn(0f, 1f)
        return maxOf(line, form.shoulder.at(z)) + BELT_LIFT
    }

    /** Lower edge of the windscreen or the rear window, bent around the driver. */
    private fun basePoint(side: Float, line: Int): Point3 {
        val across = ScreenWidths[line]
        val z = if (side == FRONT_END) cabin.frontBase else cabin.rearBase
        return Point3(half * cabin.baseShare * across, form.deck.at(z) + BELT_LIFT * across, z - side * bow(side, BASE_BOW) * across * across)
    }

    /** A steep rear is hardly bent, or its corners would stand out like fins. */
    private fun bow(side: Float, most: Float) = if (side == REAR_END) (most * bend).coerceAtMost((cabin.rearBase - cabin.rearTop) / 2) else most * bend

    private fun roofPoint(station: Int, line: Int): Point3 {
        val across = RoofWidths[line]
        val z = roofPlace(station)
        val bow = when (station) {
            stations.frontTop -> bow(FRONT_END, ROOF_BOW)
            stations.rearTop -> -bow(REAR_END, ROOF_BOW)
            else -> 0f
        }
        val drop = cabin.roofDrop * across.pow(3) + if (line == WINDOW_TOP) WINDOW_DROP else 0f
        val roof = Point3(half * cabin.topShare * across, cabin.roof.at(z) - drop, z + bow * across * across)
        return if (line == WINDOW_TOP && cabin.screenTop != null) roof.copy(y = cabin.screenTop.second) else roof
    }

    /** The post behind the front door stands upright, the other stations are spread evenly. */
    private fun roofPlace(station: Int): Float {
        val post = form.doorGaps.second + POST_LEAN
        val hasPost = DOOR_REAR in stations.frontTop + 1 until stations.rearTop && post in cabin.frontTop + POST_ROOM..cabin.rearTop - POST_ROOM
        return when {
            !hasPost -> cabin.frontTop + (cabin.rearTop - cabin.frontTop) * share(station, stations.frontTop, stations.rearTop)
            station <= DOOR_REAR -> cabin.frontTop + (post - cabin.frontTop) * share(station, stations.frontTop, DOOR_REAR)
            else -> post + (cabin.rearTop - post) * share(station, DOOR_REAR, stations.rearTop)
        }
    }

    // ── Faces, counterclockwise seen from outside ──

    private val skirt: Skin get() = if (form.hasPaintedSkirts) CarSkins.Lacquer else CarSkins.Plastic

    private fun coverFlank() {
        for (station in 0 until LAST_STATION) for (line in 0 until SHOULDER) {
            if (line < ARCH_LINE && isOverWheel(station)) continue
            val skin = when {
                line == SILL -> skirt
                station < FRONT_ARCH || station >= REAR_ARCH + ARCH_STATIONS -> skinAtEnd(line)
                form.hasSideVents && station == DOOR_FRONT - 1 && line == ARCH_LINE - 1 -> CarAreas.SideVent
                else -> CarSkins.Lacquer
            }
            cage.face(flank[station][line], flank[station][line + 1], flank[station + 1][line + 1], flank[station + 1][line], skin)
        }
    }

    private fun isOverWheel(station: Int) = station in FRONT_ARCH until FRONT_ARCH + ARCH_STATIONS || station in REAR_ARCH until REAR_ARCH + ARCH_STATIONS

    private fun coverTop() {
        for (station in 0 until LAST_STATION) for (line in 0 until MIDDLE) {
            if (cabin.isOpen && isOverSeats(station, line)) continue
            cage.face(top[station][line + 1], top[station + 1][line + 1], top[station + 1][line], top[station][line], skinOnTop(station, line))
        }
    }

    private fun skinOnTop(station: Int, line: Int): Skin = when {
        line >= SCREEN_EDGE && station in stations.frontBase until stations.screenEnd -> CarAreas.Windscreen
        line >= SCREEN_EDGE && station in stations.rearTop until stations.rearBase && !cabin.isClosedBehind -> CarAreas.RearWindow
        line != BELT -> CarSkins.Lacquer
        station == stations.frontBase -> CarSkins.Trim
        station in stations.frontBase until stations.lastWindow -> CarAreas.SideWindow
        else -> CarSkins.Lacquer
    }

    /** Only the windscreen and its posts stay when the roof is open. */
    private fun isOverSeats(station: Int, line: Int): Boolean =
        line >= BELT && station in (if (line == BELT) stations.frontBase + 1 else stations.frontTop) until stations.rearBase

    /** The edge around the open cabin: a narrow frame, and from there down to the inside of the doors. */
    private fun capOpening() {
        val sides = (stations.frontBase + 1..stations.rearBase).map { top[it][BELT] }
        val behind = (BELT + 1..MIDDLE).map { top[stations.rearBase][it] }
        val edge = sides + behind
        val inside = edge.mapIndexed { index, point -> cage.point(cage.points[point] + Point3(if (index < sides.size) -CAP else 0f, 0f, if (index >= sides.lastIndex) -CAP else 0f)) }
        val low = inside.map { cage.point(cage.points[it] - Point3(0f, CAP_DEPTH, 0f)) }
        for (index in 0 until edge.lastIndex) {
            cage.face(inside[index], inside[index + 1], edge[index + 1], edge[index], CarSkins.Plastic)
            cage.face(low[index], low[index + 1], inside[index + 1], inside[index], CarSkins.Plastic)
        }
        for (line in listOf(edge, inside)) cage.crease(line.toIntArray(), SHARP)
    }

    private val CabinStations.screenEnd: Int get() = if (cabin.screenTop == null) frontTop else frontTop - 1

    private fun coverFront() = forEndFaces { column, line ->
        val skin = when {
            line == SILL -> skirt
            line == LAMPS && column in form.front.lampsFrom until form.front.lampsUntil -> CarAreas.Headlight
            column < MOUTH && isInMouth(line) -> CarAreas.Intake
            column < form.front.lampsFrom && isInGrille(line) -> CarAreas.Grille
            line == INTAKE && column in MOUTH + 1 until (if (form.hasSoftEnds) CORNER - 1 else CORNER) -> CarAreas.SideIntake
            else -> skinAtEnd(line)
        }
        cage.face(front[column][line], front[column][line + 1], front[column + 1][line + 1], front[column + 1][line], skin)
    }

    /** Of the front, the rear and the short pieces from there to the wheels. */
    private fun skinAtEnd(line: Int): Skin = if (form.hasPlasticBumpers && line < LAMPS) CarSkins.Plastic else CarSkins.Lacquer

    private fun isInMouth(line: Int) = line == INTAKE || line == BUMPER && form.grille == GrilleForm.WIDE_MOUTH

    private fun isInGrille(line: Int) = when (form.grille) {
        GrilleForm.SLIM -> line == LAMPS
        GrilleForm.TALL -> line == LAMPS || line == BUMPER
        GrilleForm.WIDE_MOUTH, GrilleForm.LOW_MOUTH -> false
    }

    private fun coverRear() = forEndFaces { column, line ->
        val skin = when {
            line == SILL -> if (column < 4) CarAreas.Diffuser else skirt
            line == LAMPS && column in form.rear.lampsFrom until form.rear.lampsUntil -> CarAreas.RearLamp
            line == LAMPS && form.hasLightBar -> CarAreas.LampPanel
            line == BUMPER && column < 2 && !form.hasPlasticBumpers -> CarAreas.PlateBay
            else -> skinAtEnd(line)
        }
        cage.face(rear[column][line], rear[column + 1][line], rear[column + 1][line + 1], rear[column][line + 1], skin)
    }

    private fun forEndFaces(cover: (column: Int, line: Int) -> Unit) {
        for (column in 0 until CORNER) for (line in 0 until EDGE) cover(column, line)
    }

    /** From the front over the wheel to the rear. */
    private fun archEdge(first: Int): IntArray {
        val last = first + ARCH_STATIONS
        return (List(ARCH_LINE) { flank[first][it] } + List(ARCH_STATIONS + 1) { flank[first + it][ARCH_LINE] } + List(ARCH_LINE) { flank[last][ARCH_LINE - 1 - it] }).toIntArray()
    }

    /** The edge of an arch is folded inwards, behind it is the dark room of the wheel. */
    private fun lineArch(first: Int) {
        val edge = archEdge(first)
        val fold = inwards(edge, LIP)
        val inside = inwards(edge, ARCH_DEPTH)
        val lip = if (form.hasCladding) CarSkins.Plastic else CarSkins.Lacquer
        for (index in 0 until edge.lastIndex) {
            cage.face(edge[index], edge[index + 1], fold[index + 1], fold[index], lip)
            cage.face(fold[index], fold[index + 1], inside[index + 1], inside[index], CarSkins.Dark)
        }
        cage.crease(edge, SOFT + 1)
        cage.crease(fold, SHARP)
    }

    private fun inwards(edge: IntArray, by: Float) = IntArray(edge.size) { index -> cage.point(cage.points[edge[index]].let { it.copy(x = it.x - by) }) }

    /** Only its rim can be seen. */
    private fun lineUnderside() {
        fun under(point: Int, x: Float, z: Float) = cage.point(cage.points[point] + Point3(x, UNDER_RISE, z))
        val corners = listOf(under(flank.first()[SILL], -UNDER, UNDER), under(flank.last()[SILL], -UNDER, -UNDER))
        val sides = listOf(corners[0]) + flank.drop(1).dropLast(1).map { under(it[SILL], -UNDER, 0f) } + corners[1]
        for (station in 0 until LAST_STATION) if (!isOverWheel(station)) cage.face(flank[station][SILL], flank[station + 1][SILL], sides[station + 1], sides[station], CarSkins.Dark)
        val fronts = front.dropLast(1).map { under(it[SILL], 0f, UNDER) } + corners[0]
        val rears = rear.dropLast(1).map { under(it[SILL], 0f, -UNDER) } + corners[1]
        for (column in 0 until CORNER) {
            cage.face(front[column][SILL], front[column + 1][SILL], fronts[column + 1], fronts[column], CarSkins.Dark)
            cage.face(rear[column + 1][SILL], rear[column][SILL], rears[column], rears[column + 1], CarSkins.Dark)
        }
    }

    // ── Edges and gaps ──

    private fun creases() {
        fun flankLine(line: Int, stations: IntRange) = stations.map { flank[it][line] }.toIntArray()
        fun topLine(line: Int, stations: IntRange) = stations.map { top[it][line] }.toIntArray()
        val whole = 0..LAST_STATION
        cage.crease(flankLine(CREASE, whole), if (form.hasSoftEnds) SOFT else SOFT + 2)
        cage.crease(flankLine(SHOULDER, 0..stations.frontBase), SOFT)
        for (doors in listOf(0..FRONT_ARCH, FRONT_ARCH + ARCH_STATIONS..REAR_ARCH, REAR_ARCH + ARCH_STATIONS..LAST_STATION)) {
            cage.crease(flankLine(SILL, doors), SHARP)
            cage.crease(flankLine(SKIRT, doors), SHARP)
            cage.crease(flankLine(HOLLOW, doors), SOFT)
        }
        cage.crease(topLine(BELT, stations.frontBase..stations.rearBase), SOFT)
        cage.crease(topLine(SCREEN_EDGE, 0..stations.frontBase), SOFT + 1)
        if (form.hasHardEdges) hardEdges()
        if (cabin.isClosedBehind) {
            // A box, not a loaf
            cage.crease(topLine(SCREEN_EDGE, stations.frontTop..stations.rearTop), SOFT + 1)
            cage.crease((BELT..MIDDLE).map { top[stations.rearTop][it] }.toIntArray(), SOFT + 1)
        }
        for (line in 0 until MIDDLE) cage.crease(top[stations.frontBase][line + 1], top[stations.frontBase][line], if (line < BELT) 0 else SOFT)
        for (end in listOf(front, rear)) {
            for (line in listOf(SILL, INTAKE)) cage.crease(end.map { it[line] }.toIntArray(), SHARP)
            cage.crease(end.map { it[BUMPER] }.toIntArray(), SOFT)
            if (!form.hasSoftEnds) cage.crease(end.map { it[EDGE] }.toIntArray(), SOFT + 1)
            if (form.hasSoftEnds && end === rear) cage.crease(end.map { it[BUMPER] }.toIntArray(), SOFT + 1)
        }
    }

    /** Along the shoulder and the roof, around its ends, and down the four corners of the car. */
    private fun hardEdges() {
        val lines = listOf(flank.map { it[SHOULDER] }, top.map { it[SCREEN_EDGE] }, front.last(), rear.last(), front.map { it[EDGE] }, rear.map { it[EDGE] }) +
            listOf(stations.frontTop, stations.rearTop).map { top[it].drop(BELT + 1) }
        for (line in lines) cage.crease(line.toIntArray(), HARD)
    }

    private fun seams() {
        val doorEnd = if (form.hasRearDoors) REAR_ARCH + 1 else DOOR_REAR
        // The front doors of a van reach over the wheel
        val doorLines = if (stations.frontBase > FRONT_ARCH + ARCH_STATIONS - 1) listOf(DOOR_FRONT, DOOR_REAR) else listOf(DOOR_REAR)
        for (station in doorLines) cage.seam((List(SHOULDER) { flank[station][it + 1] } + top[station][BELT]).toIntArray())
        if (form.hasRearDoors) cage.seam(intArrayOf(flank[doorEnd][ARCH_LINE], flank[doorEnd][CREASE], flank[doorEnd][SHOULDER], top[doorEnd][BELT]))
        cage.seam((DOOR_FRONT..if (form.hasRearDoors) REAR_ARCH else DOOR_REAR).map { flank[it][SKIRT] }.toIntArray())
        // Bonnet, boot and the end of the bumpers
        cage.seam(((CORNER - BELT downTo 0).map { front[it][EDGE] }).toIntArray())
        cage.seam((0..stations.frontBase).map { top[it][BELT] }.toIntArray())
        cage.seam(intArrayOf(flank[0][LAMPS], flank[FRONT_ARCH][ARCH_LINE]))
        cage.seam(intArrayOf(flank[REAR_ARCH + ARCH_STATIONS][ARCH_LINE], flank[LAST_STATION][LAMPS]))
        cage.seam((0..CORNER).map { rear[it][LAMPS] }.toIntArray())
        if (cabin.isClosedBehind) cage.seam(((LAMPS..EDGE).map { rear[0][it] } + (LAST_STATION - 1 downTo stations.rearTop).map { top[it][MIDDLE] }).toIntArray())
    }

    private companion object {
        const val FRONT_END = -1f
        const val REAR_END = 1f
        const val RADIANS = 0.017453293f

        /** At the ends of an arch, for each line of the flank up to its top. */
        val ArchEndDegrees = listOf(0f, 0f, 10f, 40f)
        val ArchTopDegrees = listOf(68f, 90f, 112f)
        const val CREASE_UNDER_SHOULDER = 0.1f
        const val CREASE_OVER_ARCH = 0.022f
        val ScreenWidths = listOf(0f, 0f, 0.93f, 0.86f, 0.58f, 0.29f, 0f)
        val LowScreenWidths = listOf(0f, 0f, 0.96f, 0.76f, 0.5f, 0.25f, 0f)
        val RoofWidths = listOf(0f, 0f, 1.06f, 1f, 0.68f, 0.34f, 0f)
        const val SCREEN_BULGE = 0.015f
        const val BASE_BOW = 0.16f
        const val ROOF_BOW = 0.07f
        const val POST_ROOM = 0.12f
        const val WINDOW_DROP = 0.045f
        const val BELT_LIFT = 0.015f
        const val UNDER = 0.12f
        const val UNDER_RISE = 0.01f
    }
}
