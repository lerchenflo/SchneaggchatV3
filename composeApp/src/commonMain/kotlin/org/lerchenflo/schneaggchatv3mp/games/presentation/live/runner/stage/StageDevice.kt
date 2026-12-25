package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage

import kotlin.time.Duration

/** False where shadows turn the whole picture black. */
internal expect val canStageCastShadows: Boolean

/** How long the engine waits for its next use after the last one. */
internal expect val engineRest: Duration
