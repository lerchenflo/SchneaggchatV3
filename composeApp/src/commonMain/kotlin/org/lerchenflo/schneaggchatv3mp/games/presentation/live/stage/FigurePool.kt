package org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage

import io.github.erkko68.filament.MaterialInstance

/** Figures of one shape, as many as are seen at once. */
internal class FigurePool(
    private val stage: RunnerStage,
    private val mesh: StageMesh,
    private val castsShadow: Boolean = true,
    private val paint: MaterialInstance = stage.matte,
    private val litAs: LitThings = LitThings.VEHICLES,
) {
    private val free = ArrayDeque<StageThing>()

    /**
     * A figure that nobody uses right now, or a new one. It is shown already.
     * Keywords: figure, take, pool, reuse, show
     */
    fun take(): StageThing = (free.removeLastOrNull() ?: stage.add(mesh, paint, castsShadow, litAs)).also { it.isShown = true }

    /**
     * Hides a [figure] and keeps it for the next one who needs it.
     * Keywords: figure, give back, pool, reuse, hide
     */
    fun giveBack(figure: StageThing) {
        figure.isShown = false
        free.addLast(figure)
    }
}
