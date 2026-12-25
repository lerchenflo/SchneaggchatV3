package org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles

/** SIMPLE is for vehicles that are far away or that there are many of. */
internal enum class Detail { FULL, SIMPLE }

/** Every other one, always with both ends. */
internal fun <T> List<T>.thinnedFor(detail: Detail): List<T> =
    if (detail == Detail.FULL) this else filterIndexed { index, _ -> index % 2 == 0 || index == lastIndex }
