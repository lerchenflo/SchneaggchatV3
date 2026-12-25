package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

internal actual val canStageCastShadows: Boolean = true

/** For the dark theme or another text size the whole screen is built anew. */
internal actual val engineRest: Duration = 5.seconds
