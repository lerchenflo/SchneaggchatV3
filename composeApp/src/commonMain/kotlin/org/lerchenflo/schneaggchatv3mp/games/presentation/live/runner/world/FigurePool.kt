package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world

import io.github.erkko68.filament.MaterialInstance
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.RunnerStage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageMesh
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageThing

/** Figures of one shape, as many as are seen at once. */
internal class FigurePool(
    private val stage: RunnerStage,
    private val mesh: StageMesh,
    private val castsShadow: Boolean = true,
    private val paint: MaterialInstance = stage.matte,
) {
    private val free = ArrayDeque<StageThing>()

    fun take(): StageThing = (free.removeLastOrNull() ?: stage.add(mesh, paint, castsShadow)).also { it.isShown = true }

    fun giveBack(figure: StageThing) {
        figure.isShown = false
        free.addLast(figure)
    }
}
