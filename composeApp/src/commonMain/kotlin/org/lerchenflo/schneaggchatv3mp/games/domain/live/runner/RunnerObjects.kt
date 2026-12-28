package org.lerchenflo.schneaggchatv3mp.games.domain.live.runner

/**
 * BLOCK: dodge. LOW: jump. HIGH: duck. RAMP: up to the PLATFORM behind it. SLIME: slip.
 * Only a high jump gets over a BLOCK or a HIGH. Whoever comes down on one of the three from above stands on it.
 */
enum class ObjectKind { BLOCK, LOW, HIGH, RAMP, PLATFORM, COIN, ITEM, SLIME }

/** SLIME and STRONG_PUSH are held until they are used, the others work at once. DOUBLE_POINTS only lies on the track where points decide. */
enum class RunnerItem { MAGNET, SHIELD, HIGH_JUMP, SLIME, STRONG_PUSH, PROPELLER, DOUBLE_POINTS }

enum class RunnerScene { MEADOW, VILLAGE, TUNNEL, FOREST, SNOW }

/** The scenery from [from] on. */
data class RunnerSection(val from: Double, val scene: RunnerScene)

/**
 * [at] is where it begins, [height] how far a coin or item is above the ground. With a [speed] it comes
 * towards the runners and is at [at] in the moment the pack is there. [by] threw it. [look] picks the figure.
 */
data class RunnerObject(
    val id: Int,
    val kind: ObjectKind,
    val lane: Int,
    val at: Double,
    val length: Double? = null,
    val height: Double? = null,
    val speed: Double? = null,
    val item: RunnerItem? = null,
    val by: String? = null,
    val look: Int = 0,
) {
    fun placeAt(millis: Long, pace: RunnerPace): Double = if (speed == null) at else at + speed * (pace.secondsAt(at) - millis / 1000.0)
}
