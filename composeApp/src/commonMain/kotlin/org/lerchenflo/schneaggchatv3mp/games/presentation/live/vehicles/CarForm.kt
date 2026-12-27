package org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles

/** What a car is built from, in meters. z = 0 is its middle, the front is at -[length] / 2. */
internal class CarForm(
    val length: Float,
    val width: Float,
    /** Lower edge of the doors above the road. */
    val sill: Float,
    val wheel: WheelForm,
    val frontAxle: Float,
    val rearAxle: Float,
    /** Between the tire and the body. */
    val archGap: Float = 0.035f,
    /** Upper edge of the flanks, from the front to the rear. */
    val shoulder: Profile,
    /** Bonnet and boot along the middle. */
    val deck: Profile,
    /** How wide the flanks are along the car, as a share of the whole width. */
    val plan: Profile,
    /** The gaps in front of and behind the front doors. */
    val doorGaps: Pair<Float, Float>,
    val hasRearDoors: Boolean = true,
    val cabin: CabinForm,
    val front: EndForm,
    val rear: EndForm,
    val grille: GrilleForm,
    val hasLightBar: Boolean = false,
    val hasRails: Boolean = false,
    val spoiler: SpoilerForm = SpoilerForm.NONE,
    /** Behind the front wheels. */
    val hasSideVents: Boolean = false,
    /** Dark plastic around the lower edge, as on cars for bad roads. */
    val hasCladding: Boolean = false,
    val exhausts: Int = 2,
    val exhaustRadius: Float = 0.047f,
    /** One big round light in front of a mirror, as cars had them before the light lines. */
    val hasOldLamps: Boolean = false,
    /** Wide ones with three round lights in front, four of them in a black oval at the rear, and the indicators in the bumper. */
    val hasRoundLamps: Boolean = false,
    /** Painted down to the lowest edge. */
    val hasPaintedSkirts: Boolean = false,
    /** A round one in front of the rear wheels. */
    val hasBrakeDucts: Boolean = false,
    /** Where air goes into the bonnet. */
    val hasBonnetScoop: Boolean = false,
    /** Round corners, nowhere an edge from the side to the front or the rear. */
    val hasSoftEnds: Boolean = false,
    /** Black ones that are not painted, and a strip of the same along the doors. */
    val hasPlasticBumpers: Boolean = false,
    /** Folded sheet metal as in the eighties and nineties, not pressed into one round shape. */
    val hasHardEdges: Boolean = false,
)

/** The gap behind the rear doors, it meets the arch of the wheel. */
internal val CarForm.rearDoorEnd: Float get() = rearAxle - ARCH_TO_DOOR * (wheel.radius + archGap)

/** With doors or a flap from the roof down to the lamps, and no boot. */
internal val CarForm.hasUprightRear: Boolean get() = cabin.isClosedBehind || hasHardEdges && cabin.stations.rearBase == CabinStations().rearBase

/** As a share of the arch. */
internal const val ARCH_TO_DOOR = 0.52f

/** How much further back the posts behind the doors are at the roof. */
internal const val POST_LEAN = 0.05f

/**
 * The upper part with the windows. The stations count the cross sections of the cage from the front to the rear, see [CarCage].
 */
internal class CabinForm(
    val frontBase: Float,
    val frontTop: Float,
    val rearTop: Float,
    val rearBase: Float,
    /** Its height along the middle. */
    val roof: Profile,
    /** Half of the width, as a share of the car's. */
    val baseShare: Float = 0.9f,
    val topShare: Float = 0.68f,
    /** How much lower the roof is above the windows than in the middle. */
    val roofDrop: Float = 0.05f,
    val stations: CabinStations = CabinStations(),
    /** Of a high roof: where the windscreen ends along the car and above the road, from there on it is painted. The side windows end at that height too. */
    val screenTop: Pair<Float, Float>? = null,
    /** Two closed doors at the rear, as on a van. */
    val isClosedBehind: Boolean = false,
    /** Without a roof and side windows, that is folded behind the seats. */
    val isOpen: Boolean = false,
)

internal class CabinStations(val frontBase: Int = 5, val frontTop: Int = 7, val rearTop: Int = 12, val rearBase: Int = 14, val lastWindow: Int = 12)

/** The front or the rear as lines above each other: the lowest edge, two around the air intake, two around the lamps, the upper edge. */
internal class EndForm(
    val heights: List<Float>,
    /** How far each line lies back from the foremost or rearmost point. */
    val backs: List<Float>,
    /** How much further back the corner is than the middle. */
    val cornerBack: Float,
    /** Where the corner is, as a share of the half width. */
    val cornerShare: Float,
    /** How much the lamps and the edge above them rise towards the sides. */
    val rise: Float = 0f,
    /** The number of the column where the lamps begin, counted from the middle. */
    val lampsFrom: Int = 3,
    /** The one where they end, the last one is the corner of the car. */
    val lampsUntil: Int = 6,
)

/** On the boot: LIP is a small black one, HOOP a big one in the color of the car that stands high above it. */
internal enum class SpoilerForm { NONE, LIP, HOOP }

/** SLIM lies between the lamps, TALL reaches down from there, WIDE_MOUTH is one large opening below them, LOW_MOUTH a flat one far down. */
internal enum class GrilleForm { SLIM, TALL, WIDE_MOUTH, LOW_MOUTH }
