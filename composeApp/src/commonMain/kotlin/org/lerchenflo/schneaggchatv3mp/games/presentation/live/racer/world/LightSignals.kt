package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

private const val FLASH_MILLIS = 130L
private const val FLASH_EVERY_MILLIS = 230L
private const val FLASHES = 2
private const val BLINK_MILLIS = 340L

/** Twice shortly after each other. [since]: when the driver flashed the lights, null: never. */
internal fun isFlashing(now: Long, since: Long?): Boolean {
    val passed = now - (since ?: return false)
    return passed in 0 until FLASHES * FLASH_EVERY_MILLIS && passed % FLASH_EVERY_MILLIS < FLASH_MILLIS
}

/** [passed]: since the indicator was switched on, it begins with light. */
internal fun isBlinkOn(passed: Long): Boolean = passed / BLINK_MILLIS % 2 == 0L
