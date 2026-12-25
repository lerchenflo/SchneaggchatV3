package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage

import io.github.erkko68.filament.Engine
import io.github.erkko68.filament.Fence

/** The first fence waits for older work, the second for a picture that may have been left out because of that. */
private const val FENCES_UNTIL_FINISHED = 3

/**
 * Knows when the first picture is really finished. Drawing only hands the work over: the graphics chip may still have
 * to learn the materials, and shows black in the meantime.
 */
internal class FinishedPictures(private val engine: Engine) {
    private var fence: Fence? = null
    private var passed = 0

    val hasAny: Boolean get() = passed >= FENCES_UNTIL_FINISHED

    /** To be called for every picture, before it is drawn. */
    fun check() {
        if (hasAny) return
        val waiting = fence
        if (waiting != null) {
            if (waiting.wait(Fence.Mode.DONT_FLUSH, timeout = 0) == Fence.FenceStatus.TIMEOUT_EXPIRED) return
            engine.destroy(waiting)
            passed++
        }
        fence = if (hasAny) null else engine.createFence()
    }

    fun close() {
        fence?.let(engine::destroy)
        fence = null
    }
}
