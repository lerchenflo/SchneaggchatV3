package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage

import platform.Foundation.NSProcessInfo

/** The simulator's Metal can't read the shadows' depth picture. */
internal actual val canStageCastShadows: Boolean = NSProcessInfo.processInfo.environment["SIMULATOR_DEVICE_NAME"] == null
