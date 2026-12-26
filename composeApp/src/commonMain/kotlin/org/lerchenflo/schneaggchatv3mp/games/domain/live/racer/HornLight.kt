package org.lerchenflo.schneaggchatv3mp.games.domain.live.racer

/** A short tap is seen as well. */
private const val FLASH_AT_LEAST_MILLIS = 160L

/** The light horn of one car, it shines as long as its button is held. [goesOutAfter]: without news for so long nobody holds it any more. */
internal class HornLight(private val goesOutAfter: Long = Long.MAX_VALUE) {
    private var isHeld = false
    private var heardAt = 0L
    private var litSince: Long? = null

    /** True when it goes on with that. */
    fun switch(isOn: Boolean, now: Long): Boolean {
        val goesOn = isOn && !isHeldAt(now)
        if (goesOn) litSince = now
        if (isOn) heardAt = now
        isHeld = isOn
        return goesOn
    }

    fun isLit(now: Long): Boolean = isHeldAt(now) || litSince.let { it != null && now - it in 0 until FLASH_AT_LEAST_MILLIS }

    private fun isHeldAt(now: Long): Boolean = isHeld && now - heardAt < goesOutAfter
}
