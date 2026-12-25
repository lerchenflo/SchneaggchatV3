package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage

import androidx.compose.runtime.Composable
import androidx.compose.runtime.RememberObserver
import androidx.compose.runtime.remember
import io.github.erkko68.filament.Engine
import io.github.erkko68.filament.Filament
import io.github.erkko68.filament.Material
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

/** When the screen is built anew, e.g. for the dark theme, the next one borrows it right after the last one gave it back. */
private val KEPT_AFTER_LAST_USE = 5.seconds

/** The compiled materials (files/games/runner), made from the .mat files next to this package. */
internal class StageMaterialFiles(val world: ByteArray, val picture: ByteArray, val sky: ByteArray)

/**
 * The connection to the graphics chip with the materials. The chip has to learn them before the first picture, which
 * takes seconds on some devices, so there is only one for everybody. Has to be used from the main thread.
 */
internal class StageEngine private constructor(
    val filament: Engine,
    val worldMaterial: Material,
    val pictureMaterial: Material,
    val skyMaterial: Material,
) {
    /** The graphics chip knows the materials, a new picture is there at once. */
    var isWarm = false

    private fun close() {
        listOf(worldMaterial, pictureMaterial, skyMaterial).forEach(filament::destroy)
        Engine.destroy(filament)
    }

    companion object {
        private val scope = MainScope()
        private var shared: StageEngine? = null
        private var borrowers = 0
        private var closing: Job? = null

        /** Null when this device can't show 3D. Otherwise it has to be given back. */
        fun borrowOrNull(files: StageMaterialFiles): StageEngine? {
            val engine = shared ?: openOrNull(files) ?: return null
            closing?.cancel()
            shared = engine
            borrowers++
            return engine
        }

        fun giveBack() {
            borrowers--
            if (borrowers > 0) return
            closing = scope.launch {
                delay(KEPT_AFTER_LAST_USE)
                shared?.close()
                shared = null
            }
        }

        // Missing native code is an Error, not an Exception, and should end in a note as well
        private fun openOrNull(files: StageMaterialFiles): StageEngine? = runCatching {
            Filament.init()
            Engine.create()
        }.getOrNull()?.let { it.withMaterialsOrNull(files) }

        private fun Engine.withMaterialsOrNull(files: StageMaterialFiles): StageEngine? {
            val materials = listOf(files.world, files.picture, files.sky).map { Material.Builder().payload(it).build(this) }
            val (world, picture, sky) = materials
            if (world != null && picture != null && sky != null) return StageEngine(this, world, picture, sky)
            materials.filterNotNull().forEach(::destroy)
            Engine.destroy(this)
            return null
        }
    }
}

/** Null when this device can't show 3D. */
@Composable
internal fun rememberStageEngine(files: StageMaterialFiles): StageEngine? = remember(files) { BorrowedStageEngine(files) }.engine

private class BorrowedStageEngine(files: StageMaterialFiles) : RememberObserver {
    val engine: StageEngine? = StageEngine.borrowOrNull(files)

    override fun onRemembered() = Unit
    override fun onForgotten() = giveBack()
    override fun onAbandoned() = giveBack()

    private fun giveBack() {
        if (engine != null) StageEngine.giveBack()
    }
}
