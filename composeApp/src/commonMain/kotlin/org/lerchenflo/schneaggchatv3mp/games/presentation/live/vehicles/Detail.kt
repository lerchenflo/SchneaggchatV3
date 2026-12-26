package org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles

/**
 * How finely a vehicle is made. MEDIUM is for the others in the race, SIMPLE for what is far away or what there are many of.
 *
 * @param divisions how often its body is divided.
 * @param sides of round things.
 */
internal enum class Detail(val divisions: Int, val sides: Int) { FULL(divisions = 2, sides = 44), MEDIUM(divisions = 1, sides = 18), SIMPLE(divisions = 1, sides = 14) }

/** Every other one, always with both ends. */
internal fun <T> List<T>.thinnedFor(detail: Detail): List<T> =
    if (detail == Detail.FULL) this else filterIndexed { index, _ -> index % 2 == 0 || index == lastIndex }
