package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage

import kotlin.time.Duration

internal actual val canStageCastShadows: Boolean = true

/** Without a window its thread soon ends, and no other one may close the engine. */
internal actual val engineRest: Duration = Duration.ZERO
