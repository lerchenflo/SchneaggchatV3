package org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles

/** What a car is built from, in meters. z = 0 is its middle, the front is at -[length] / 2. */
internal data class CarForm(
    val length: Float,
    val width: Float,
    /** Lower edge of the doors. */
    val sill: Float,
    val wheel: WheelForm,
    val frontAxle: Float,
    val rearAxle: Float,
    /** Height of the bonnet, the lower edge of the windows and the boot, from the front to the rear. */
    val shoulder: Profile,
    val cabin: CabinForm,
    /** How far the front lies back at each share of its height. */
    val nose: Profile,
    val tail: Profile,
    val frontCorners: Float = 4f,
    val rearCorners: Float = 4.4f,
    /** Where the gaps beside the doors are. */
    val doorGaps: List<Float>,
    val headlights: LampForm,
    val rearLights: LampForm,
    val hasLightBar: Boolean = false,
    val hasRails: Boolean = false,
    val hasSpoiler: Boolean = false,
    /** Dark plastic around the lower edge, as on cars for bad roads. */
    val hasCladding: Boolean = false,
    val exhausts: Int = 1,
)

/** The upper part with the windows. */
internal data class CabinForm(
    val frontBase: Float,
    val frontTop: Float,
    val rearTop: Float,
    val rearBase: Float,
    val roof: Profile,
    /** Half of the width, as a share of the car's. */
    val baseShare: Float = 0.92f,
    val topShare: Float = 0.7f,
    /** The side windows from front to rear, as places on the lower edge of the cabin. */
    val windows: List<ClosedFloatingPointRange<Float>>,
)

/** [across]: how near to the middle it begins, as a share of the half width. [along]: how far it reaches around the corner. */
internal data class LampForm(val across: Float, val along: Float, val shares: ClosedFloatingPointRange<Float>)
