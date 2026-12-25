package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world

import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.ParticleLook
import kotlin.math.PI
import kotlin.math.sin

internal val Stars = ParticleLook(life = 0.75f, gravity = 14f, spin = 9f, aside = 6f, slowestUp = 2f, fastestUp = 8f, sizeAt = { 1.3f * (1f - it) })

/** From wheels that are pressed down. */
internal val Sparks = ParticleLook(life = 0.3f, gravity = 12f, spin = 20f, aside = 2f, slowestUp = 0.6f, fastestUp = 2.8f, sizeAt = { 0.45f * (1f - it) })

/** Swells a bit and slowly becomes nothing. */
internal val Dust = ParticleLook(life = 0.5f, gravity = -1f, spin = 2f, aside = 2.2f, slowestUp = 0.2f, fastestUp = 1.1f, sizeAt = { sin(PI.toFloat() * (0.25f + 0.75f * it)) })

internal val Confetti = ParticleLook(life = 1.6f, gravity = 7f, spin = 7f, aside = 3.2f, slowestUp = 3f, fastestUp = 7.5f, sizeAt = { minOf(1f, 3f * (1f - it)) })
