package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage

import androidx.compose.runtime.Composable
import androidx.compose.runtime.RememberObserver
import androidx.compose.runtime.remember
import io.github.erkko68.filament.Engine
import io.github.erkko68.filament.Filament

/** The connection to the graphics chip, null when this device can't show 3D. Closed after everything made with it. */
@Composable
internal fun rememberStageEngine(): Engine? = remember { StageEngine() }.engine

private class StageEngine : RememberObserver {
    // Missing native code is an Error, not an Exception, and should end in a note as well
    val engine: Engine? = runCatching {
        Filament.init()
        Engine.create()
    }.getOrNull()

    override fun onRemembered() = Unit
    override fun onForgotten() = close()
    override fun onAbandoned() = close()

    private fun close() {
        engine?.let { Engine.destroy(it) }
    }
}
